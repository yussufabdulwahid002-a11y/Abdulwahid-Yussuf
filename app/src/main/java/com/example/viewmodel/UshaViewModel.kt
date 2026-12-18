package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioIdeaResult
import com.example.data.UshaAiRepository
import com.example.data.UshaRepository
import com.example.model.CallSession
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.LiveChatMessage
import com.example.model.LiveRoom
import com.example.model.Post
import com.example.model.PostComment
import com.example.model.PostMediaType
import com.example.model.PublicProfile
import com.example.model.Story
import com.example.model.UshaAiMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface StudioIdeaState {
    data object Idle : StudioIdeaState
    data object Loading : StudioIdeaState
    data class Ready(val idea: StudioIdeaResult) : StudioIdeaState
    data class Error(val message: String) : StudioIdeaState
}

class UshaViewModel(
    private val repository: UshaRepository,
    private val aiRepository: UshaAiRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _activeCommentsPost = MutableStateFlow<Post?>(null)
    val activeCommentsPost: StateFlow<Post?> = _activeCommentsPost.asStateFlow()

    private val _activePostComments = MutableStateFlow<List<PostComment>>(emptyList())
    val activePostComments: StateFlow<List<PostComment>> = _activePostComments.asStateFlow()
    private var commentsJob: Job? = null

    private val _activeStory = MutableStateFlow<Story?>(null)
    val activeStory: StateFlow<Story?> = _activeStory.asStateFlow()

    private val _activeLiveRoom = MutableStateFlow<LiveRoom?>(null)
    val activeLiveRoom: StateFlow<LiveRoom?> = _activeLiveRoom.asStateFlow()

    private val _activeLiveMessages = MutableStateFlow<List<LiveChatMessage>>(emptyList())
    val activeLiveMessages: StateFlow<List<LiveChatMessage>> = _activeLiveMessages.asStateFlow()
    private var liveChatJob: Job? = null

    private val _activeChatThread = MutableStateFlow<ChatThread?>(null)
    val activeChatThread: StateFlow<ChatThread?> = _activeChatThread.asStateFlow()

    private val _activeChatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeChatMessages: StateFlow<List<ChatMessage>> = _activeChatMessages.asStateFlow()
    private var chatMessagesJob: Job? = null

    private val _activeCallSession = MutableStateFlow<CallSession?>(null)
    val activeCallSession: StateFlow<CallSession?> = _activeCallSession.asStateFlow()

    private val _callElapsedSeconds = MutableStateFlow(0L)
    val callElapsedSeconds: StateFlow<Long> = _callElapsedSeconds.asStateFlow()
    private var callTimerJob: Job? = null

    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

    private val _studioIdeaState = MutableStateFlow<StudioIdeaState>(StudioIdeaState.Idle)
    val studioIdeaState: StateFlow<StudioIdeaState> = _studioIdeaState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to sync USHA profile."
            }
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myProfile: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyProfile(currentUserId).toUiStateFlow("profile")

    val publicProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles(currentUserId).toUiStateFlow("creators")

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing following", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val posts: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts(currentUserId)
            .map { list ->
                viewModelScope.launch {
                    val liked = repository.getLikedPostIds(list.map { it.id })
                    _likedPostIds.value = liked
                }
                list
            }
            .toUiStateFlow("posts")

    val stories: StateFlow<UiState<List<Story>>> =
        repository.observeActiveStories(currentUserId).toUiStateFlow("stories")

    val liveRooms: StateFlow<UiState<List<LiveRoom>>> =
        repository.observeLiveRooms(currentUserId).toUiStateFlow("live rooms")

    val chats: StateFlow<UiState<List<ChatThread>>> =
        repository.observeChats(currentUserId).toUiStateFlow("chats")

    val callHistory: StateFlow<UiState<List<CallSession>>> =
        repository.observeCallHistory(currentUserId).toUiStateFlow("calls")

    val aiMessages: StateFlow<UiState<List<UshaAiMessage>>> =
        repository.observeAiMessages(currentUserId).toUiStateFlow("USHA AI history")

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    private fun currentOrFallbackProfile(): PublicProfile {
        val loaded = (myProfile.value as? UiState.Success)?.data
        return loaded ?: PublicProfile(
            userId = currentUserId,
            handle = "@usha_${currentUserId.take(4)}",
            displayName = "USHA Creator"
        )
    }

    fun toggleFollow(target: PublicProfile) {
        val isFollowing = target.userId in followingIds.value
        val mine = currentOrFallbackProfile()
        viewModelScope.launch {
            repository.toggleFollow(target, mine, isFollowing).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to update follow status."
            }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, avatarUrl: String?) {
        viewModelScope.launch {
            repository.updateMyProfile(displayName, handle, bio, avatarUrl)
                .onSuccess { _statusBanner.value = "Profile updated" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update profile." }
        }
    }

    fun publishPost(
        mediaType: PostMediaType,
        caption: String,
        mediaUri: String?,
        assetKey: String?,
        category: String?,
        durationLabel: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val author = currentOrFallbackProfile()
            repository.createPost(author, mediaType, caption, mediaUri, assetKey, category, durationLabel)
                .onSuccess {
                    _statusBanner.value = "${mediaType.name.lowercase().replaceFirstChar { it.uppercase() }} published to USHA!"
                    onSuccess()
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to publish content."
                }
        }
    }

    fun toggleLike(post: Post) {
        val currentlyLiked = post.id in _likedPostIds.value
        _likedPostIds.value = if (currentlyLiked) _likedPostIds.value - post.id else _likedPostIds.value + post.id
        viewModelScope.launch {
            repository.toggleLike(post, currentlyLiked).onFailure {
                _likedPostIds.value = if (currentlyLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
                _statusBanner.value = it.localizedMessage ?: "Failed to update like."
            }
        }
    }

    fun openComments(post: Post) {
        _activeCommentsPost.value = post
        commentsJob?.cancel()
        commentsJob = viewModelScope.launch {
            repository.observePostComments(currentUserId, post.id)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _statusBanner.value = (firestoreError ?: error).localizedMessage ?: "Failed to load comments."
                }
                .collect { _activePostComments.value = it }
        }
    }

    fun closeComments() {
        commentsJob?.cancel()
        commentsJob = null
        _activeCommentsPost.value = null
        _activePostComments.value = emptyList()
    }

    fun submitComment(text: String) {
        val post = _activeCommentsPost.value ?: return
        viewModelScope.launch {
            repository.addPostComment(post.id, currentOrFallbackProfile(), text).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to send comment."
            }
        }
    }

    fun publishStory(
        caption: String,
        mediaUri: String?,
        assetKey: String?,
        accentTheme: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createStory(currentOrFallbackProfile(), caption, mediaUri, assetKey, accentTheme)
                .onSuccess {
                    _statusBanner.value = "24-hour Story shared!"
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to publish story." }
        }
    }

    fun openStory(story: Story) {
        _activeStory.value = story
    }

    fun closeStory() {
        _activeStory.value = null
    }

    fun startLiveBroadcast(title: String, topic: String) {
        viewModelScope.launch {
            val host = currentOrFallbackProfile()
            repository.startLiveRoom(host, title, topic)
                .onSuccess { roomId ->
                    val room = LiveRoom(
                        id = roomId,
                        hostId = currentUserId,
                        hostName = host.displayName,
                        hostHandle = host.handle,
                        hostAvatarUrl = host.avatarUrl,
                        hostFollowersCount = host.followersCount,
                        title = title.trim(),
                        topic = topic.trim().ifBlank { "General" },
                        status = "LIVE",
                        viewerCount = 1L
                    )
                    openLiveRoom(room, incrementViewer = false)
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not start USHA Live." }
        }
    }

    fun openLiveRoom(room: LiveRoom, incrementViewer: Boolean = true) {
        _activeLiveRoom.value = room
        liveChatJob?.cancel()
        if (incrementViewer && room.hostId != currentUserId) {
            viewModelScope.launch { repository.updateLiveViewerCount(room.id, 1L) }
        }
        liveChatJob = viewModelScope.launch {
            repository.observeLiveComments(currentUserId, room.id)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _statusBanner.value = (firestoreError ?: error).localizedMessage ?: "Failed to load live chat."
                }
                .collect { _activeLiveMessages.value = it }
        }
    }

    fun leaveLiveRoom() {
        val room = _activeLiveRoom.value
        liveChatJob?.cancel()
        liveChatJob = null
        _activeLiveRoom.value = null
        _activeLiveMessages.value = emptyList()
        if (room != null && room.hostId != currentUserId && room.viewerCount > 0) {
            viewModelScope.launch { repository.updateLiveViewerCount(room.id, -1L) }
        }
    }

    fun endLiveBroadcast(roomId: String) {
        viewModelScope.launch {
            repository.endLiveRoom(roomId)
                .onSuccess {
                    leaveLiveRoom()
                    _statusBanner.value = "USHA Live stream ended."
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to end stream." }
        }
    }

    fun sendLiveMessage(text: String) {
        val room = _activeLiveRoom.value ?: return
        viewModelScope.launch {
            repository.sendLiveComment(room.id, currentOrFallbackProfile(), text).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to send live comment."
            }
        }
    }

    fun openChatWithCreator(peer: PublicProfile) {
        viewModelScope.launch {
            repository.openOrCreateChat(peer)
                .onSuccess { thread -> openChatThread(thread) }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to open chat." }
        }
    }

    fun openChatThread(thread: ChatThread) {
        _activeChatThread.value = thread
        chatMessagesJob?.cancel()
        chatMessagesJob = viewModelScope.launch {
            repository.observeChatMessages(currentUserId, thread.id)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _statusBanner.value = (firestoreError ?: error).localizedMessage ?: "Failed to load messages."
                }
                .collect { _activeChatMessages.value = it }
        }
    }

    fun closeChatThread() {
        chatMessagesJob?.cancel()
        chatMessagesJob = null
        _activeChatThread.value = null
        _activeChatMessages.value = emptyList()
    }

    fun sendChatMessage(text: String) {
        val thread = _activeChatThread.value ?: return
        val sender = currentOrFallbackProfile()
        viewModelScope.launch {
            repository.sendChatMessage(thread.id, thread.memberUids, sender.displayName, text)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Message failed to send." }
        }
    }

    fun startCall(peer: PublicProfile, callType: CallType) {
        viewModelScope.launch {
            val caller = currentOrFallbackProfile()
            repository.startCallSession(caller, peer, callType)
                .onSuccess { session ->
                    _activeCallSession.value = session
                    _callElapsedSeconds.value = 0L
                    callTimerJob?.cancel()
                    callTimerJob = viewModelScope.launch {
                        while (true) {
                            delay(1000L)
                            _callElapsedSeconds.value += 1L
                        }
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to start call." }
        }
    }

    fun endActiveCall() {
        val session = _activeCallSession.value ?: return
        val elapsed = _callElapsedSeconds.value
        callTimerJob?.cancel()
        callTimerJob = null
        _activeCallSession.value = null
        _callElapsedSeconds.value = 0L
        viewModelScope.launch {
            repository.endCallSession(session.id, elapsed)
            val thread = _activeChatThread.value
            if (thread != null) {
                val label = if (session.resolvedCallType == CallType.VIDEO) "Video call" else "Voice call"
                val sender = currentOrFallbackProfile()
                repository.sendChatMessage(
                    chatId = thread.id,
                    memberUids = thread.memberUids,
                    senderName = sender.displayName,
                    text = "$label ended (${elapsed}s)",
                    messageType = "CALL_LOG"
                )
            }
        }
    }

    fun askUshaAi(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val history = (aiMessages.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _aiStreamState.value = AiStreamState.Loading
            repository.saveAiMessage("USER", cleanPrompt)
            try {
                val reply = aiRepository.streamChatReply(history, cleanPrompt) { partial ->
                    _aiStreamState.value = AiStreamState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    repository.saveAiMessage("MODEL", reply)
                    _aiStreamState.value = AiStreamState.Idle
                } else {
                    _aiStreamState.value = AiStreamState.Error("USHA AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "USHA AI timed out", e)
                _aiStreamState.value = AiStreamState.Error("USHA AI timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "USHA AI request failed", e)
                _aiStreamState.value = AiStreamState.Error(e.localizedMessage ?: "USHA AI request failed.")
            }
        }
    }

    fun generateStudioBlueprint(topic: String, mediaType: PostMediaType) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) return
        viewModelScope.launch {
            _studioIdeaState.value = StudioIdeaState.Loading
            try {
                val idea = aiRepository.generateStudioIdea(cleanTopic, mediaType.name)
                _studioIdeaState.value = StudioIdeaState.Ready(idea)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Studio AI timed out", e)
                _studioIdeaState.value = StudioIdeaState.Error("USHA AI timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio AI failed", e)
                _studioIdeaState.value = StudioIdeaState.Error(e.localizedMessage ?: "Failed to generate idea.")
            }
        }
    }

    fun clearStudioIdea() {
        _studioIdeaState.value = StudioIdeaState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        commentsJob?.cancel()
        liveChatJob?.cancel()
        chatMessagesJob?.cancel()
        callTimerJob?.cancel()
    }

    private companion object {
        const val TAG = "UshaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
