package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AiRole
import com.example.model.CallSession
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.PublicProfile
import com.example.model.UshaAiMessage
import com.example.ui.components.CameraPreviewSurface
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.VerifiedBlueBadge
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.UshaBorder
import com.example.ui.theme.UshaErrorRed
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaLiveCrimson
import com.example.ui.theme.UshaMagenta
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaObsidian
import com.example.ui.theme.UshaOnlineEmerald
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurface
import com.example.ui.theme.UshaSurfaceElevated
import com.example.viewmodel.AiStreamState
import com.example.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectScreen(
    currentUserId: String,
    initialAiMode: Boolean = true,
    aiMessagesState: UiState<List<UshaAiMessage>>,
    aiStreamState: AiStreamState,
    chatsState: UiState<List<ChatThread>>,
    profilesState: UiState<List<PublicProfile>>,
    callHistoryState: UiState<List<CallSession>>,
    activeChatThread: ChatThread?,
    activeChatMessages: List<ChatMessage>,
    activeCallSession: CallSession?,
    callElapsedSeconds: Long,
    onAskAi: (String) -> Unit,
    onOpenChatWithCreator: (PublicProfile) -> Unit,
    onOpenChatThread: (ChatThread) -> Unit,
    onCloseChatThread: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onStartCall: (PublicProfile, CallType) -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialAiMode) { mutableStateOf(if (initialAiMode) 0 else 1) }
    val context = LocalContext.current
    var pendingCallTarget by remember { mutableStateOf<Pair<PublicProfile, CallType>?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val callPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true
        pendingCallTarget?.let { (peer, type) ->
            onStartCall(peer, type)
            pendingCallTarget = null
        }
    }

    fun launchCall(peer: PublicProfile, type: CallType) {
        pendingCallTarget = peer to type
        val perms = if (type == CallType.VIDEO) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        callPermLauncher.launch(perms)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("connect_tab_ai")
                ) {
                    Text(stringResource(R.string.usha_ai_title))
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("connect_tab_messages")
                ) {
                    Text("Messages & Calls")
                }
            }

            if (selectedTab == 0) {
                UshaAiChatPane(
                    aiMessagesState = aiMessagesState,
                    aiStreamState = aiStreamState,
                    onAskAi = onAskAi,
                    modifier = Modifier.weight(1f)
                )
            } else {
                MessagesAndCallsPane(
                    currentUserId = currentUserId,
                    chatsState = chatsState,
                    profilesState = profilesState,
                    callHistoryState = callHistoryState,
                    onOpenChatWithCreator = onOpenChatWithCreator,
                    onOpenChatThread = onOpenChatThread,
                    onStartCall = ::launchCall,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (activeChatThread != null) {
            val peerProfile = (profilesState as? UiState.Success)?.data?.firstOrNull {
                it.userId in activeChatThread.memberUids && it.userId != currentUserId
            } ?: PublicProfile(
                userId = activeChatThread.memberUids.firstOrNull { it != currentUserId } ?: currentUserId,
                handle = activeChatThread.peerHandle,
                displayName = activeChatThread.peerTitle,
                avatarUrl = activeChatThread.peerAvatarUrl,
                followersCount = activeChatThread.peerFollowersCount
            )
            ChatThreadOverlay(
                currentUserId = currentUserId,
                thread = activeChatThread,
                messages = activeChatMessages,
                onBack = onCloseChatThread,
                onSendMessage = onSendChatMessage,
                onVoiceCall = { launchCall(peerProfile, CallType.VOICE) },
                onVideoCall = { launchCall(peerProfile, CallType.VIDEO) }
            )
        }

        if (activeCallSession != null) {
            ActiveCallOverlay(
                session = activeCallSession,
                elapsedSeconds = callElapsedSeconds,
                hasCameraPermission = hasCameraPermission,
                onEndCall = onEndCall
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UshaAiChatPane(
    aiMessagesState: UiState<List<UshaAiMessage>>,
    aiStreamState: AiStreamState,
    onAskAi: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var prompt by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = (aiMessagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, aiStreamState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && aiStreamState is AiStreamState.Idle) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = UshaSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, UshaPurple.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(UshaPurpleDeep, UshaMagenta))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(stringResource(R.string.usha_ai_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(stringResource(R.string.usha_ai_subtitle), style = MaterialTheme.typography.labelSmall, color = UshaLavender)
                                }
                            }
                            Text(
                                text = "Ask USHA AI anything — viral Reel hooks, 24h Story scripts, USHA Live talking points, or growth tips to reach 1M+ followers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UshaMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Write 3 viral Reel hooks",
                                    "Plan a 24h Story sequence",
                                    "How to hit 1M followers on USHA"
                                ).forEach { suggestion ->
                                    AssistChip(
                                        onClick = { onAskAi(suggestion) },
                                        label = { Text(suggestion) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.resolvedRole == AiRole.USER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isUser) UshaPurpleDeep else UshaSurfaceElevated,
                        modifier = Modifier.widthIn(max = 520.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            when (aiStreamState) {
                is AiStreamState.Loading -> {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = UshaPurple, strokeWidth = 2.dp)
                            Text("USHA AI is thinking...", style = MaterialTheme.typography.bodyMedium, color = UshaLavender)
                        }
                    }
                }
                is AiStreamState.Streaming -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = UshaSurfaceElevated,
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Text(
                                text = aiStreamState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                is AiStreamState.Error -> {
                    item {
                        Text(
                            text = aiStreamState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = UshaErrorRed,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
                is AiStreamState.Idle -> Unit
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it.take(1000) },
                placeholder = { Text("Ask USHA AI...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("usha_ai_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (prompt.isNotBlank() && aiStreamState !is AiStreamState.Loading) {
                        onAskAi(prompt)
                        prompt = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(UshaPurple)
                    .testTag("usha_ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to USHA AI", tint = Color.White)
            }
        }
    }
}

@Composable
private fun MessagesAndCallsPane(
    currentUserId: String,
    chatsState: UiState<List<ChatThread>>,
    profilesState: UiState<List<PublicProfile>>,
    callHistoryState: UiState<List<CallSession>>,
    onOpenChatWithCreator: (PublicProfile) -> Unit,
    onOpenChatThread: (ChatThread) -> Unit,
    onStartCall: (PublicProfile, CallType) -> Unit,
    modifier: Modifier = Modifier
) {
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val threads = (chatsState as? UiState.Success)?.data.orEmpty()
    val calls = (callHistoryState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Start a Chat or Call",
                style = MaterialTheme.typography.titleMedium,
                color = UshaLavender
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (profiles.isEmpty()) {
                Text(
                    text = "Creators who sign into USHA appear here for instant messaging, voice calls, and video calls.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UshaMuted
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(profiles, key = { it.userId }) { peer ->
                        val label = if (peer.userId == currentUserId) "${peer.displayName} (Notes)" else peer.displayName
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = UshaSurface,
                            modifier = Modifier
                                .width(185.dp)
                                .border(1.dp, UshaBorder, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                CreatorAvatar(displayName = peer.displayName, avatarUrl = peer.avatarUrl, size = 46.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    if (peer.hasBlueVerificationBadge) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBlueBadge(isVerified = true, size = 14.dp)
                                    }
                                }
                                Text(peer.handle, style = MaterialTheme.typography.labelSmall, color = UshaMuted)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = { onOpenChatWithCreator(peer) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(UshaSurfaceElevated)
                                            .testTag("chat_peer_${peer.userId}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Message", tint = UshaLavender, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onStartCall(peer, CallType.VOICE) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(UshaPurpleDeep)
                                            .testTag("voice_call_peer_${peer.userId}")
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.voice_call), tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onStartCall(peer, CallType.VIDEO) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(UshaMagenta)
                                            .testTag("video_call_peer_${peer.userId}")
                                    ) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.video_call), tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Direct Messages",
                style = MaterialTheme.typography.titleMedium,
                color = UshaLavender
            )
        }

        if (threads.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UshaSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, UshaBorder, RoundedCornerShape(18.dp))
                ) {
                    Text(
                        text = "No conversations yet. Tap any creator above to start chatting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UshaMuted,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(threads, key = { it.id }) { thread ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UshaSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, UshaBorder, RoundedCornerShape(18.dp))
                        .clickable { onOpenChatThread(thread) }
                        .testTag("chat_thread_${thread.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        CreatorAvatar(displayName = thread.peerTitle, avatarUrl = thread.peerAvatarUrl, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(thread.peerTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                if (thread.peerBlueVerified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    VerifiedBlueBadge(isVerified = true, size = 14.dp)
                                }
                            }
                            Text(thread.lastMessage, style = MaterialTheme.typography.bodyMedium, color = UshaMuted, maxLines = 1)
                        }
                        Text(formatRelativeTime(thread.updatedAt), style = MaterialTheme.typography.labelSmall, color = UshaMuted)
                    }
                }
            }
        }

        if (calls.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Voice & Video Calls",
                    style = MaterialTheme.typography.titleMedium,
                    color = UshaLavender
                )
            }
            items(calls.take(6), key = { it.id }) { call ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = UshaSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, UshaBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = if (call.resolvedCallType == CallType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Call,
                            contentDescription = null,
                            tint = UshaLavender
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${call.calleeName} • ${call.resolvedCallType.name}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Duration: ${call.durationSeconds}s • ${call.resolvedStatus.name}", style = MaterialTheme.typography.labelSmall, color = UshaMuted)
                        }
                        Text(formatRelativeTime(call.createdAt), style = MaterialTheme.typography.labelSmall, color = UshaMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadOverlay(
    currentUserId: String,
    thread: ChatThread,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit
) {
    BackHandler(onBack = onBack)
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UshaObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Surface(color = UshaSurface) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                CreatorAvatar(displayName = thread.peerTitle, avatarUrl = thread.peerAvatarUrl, size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(thread.peerTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(thread.peerHandle, style = MaterialTheme.typography.labelSmall, color = UshaLavender)
                }
                IconButton(onClick = onVoiceCall, modifier = Modifier.testTag("chat_voice_call_button")) {
                    Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.voice_call), tint = UshaLavender)
                }
                IconButton(onClick = onVideoCall, modifier = Modifier.testTag("chat_video_call_button")) {
                    Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.video_call), tint = UshaLavender)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isMine) UshaPurpleDeep else UshaSurfaceElevated
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = { Text("Message ${thread.peerTitle}...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(draft)
                        draft = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(UshaPurple)
                    .testTag("send_chat_message_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ActiveCallOverlay(
    session: CallSession,
    elapsedSeconds: Long,
    hasCameraPermission: Boolean,
    onEndCall: () -> Unit
) {
    BackHandler(onBack = onEndCall)
    var isMuted by remember { mutableStateOf(false) }
    var isCameraOff by remember { mutableStateOf(session.resolvedCallType == CallType.VOICE) }
    val mins = elapsedSeconds / 60L
    val secs = elapsedSeconds % 60L
    val formatted = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(UshaObsidian, UshaPurpleDeep.copy(alpha = 0.6f), UshaObsidian))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (session.resolvedCallType == CallType.VIDEO && !isCameraOff && hasCameraPermission) {
            CameraPreviewSurface(
                useFrontCamera = true,
                modifier = Modifier.fillMaxSize()
            ) {}
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = RoundedCornerShape(999.dp), color = UshaOnlineEmerald.copy(alpha = 0.25f)) {
                    Text(
                        text = "${session.resolvedCallType.name} CALL • $formatted",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                CreatorAvatar(displayName = session.calleeName, avatarUrl = null, size = 96.dp, hasStoryRing = true)
                Spacer(modifier = Modifier.height(16.dp))
                Text(session.calleeName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Connected on USHA", style = MaterialTheme.typography.bodyMedium, color = UshaLavender)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(if (isMuted) UshaPurple else UshaSurfaceElevated)
                        .testTag("call_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Toggle mute",
                        tint = Color.White
                    )
                }

                if (session.resolvedCallType == CallType.VIDEO) {
                    IconButton(
                        onClick = { isCameraOff = !isCameraOff },
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(if (isCameraOff) UshaPurple else UshaSurfaceElevated)
                            .testTag("call_camera_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isCameraOff) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                            contentDescription = "Toggle camera",
                            tint = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(UshaLiveCrimson)
                        .testTag("end_call_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}
