package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CallSession
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.FollowingRecord
import com.example.model.LiveChatMessage
import com.example.model.LiveRoom
import com.example.model.LiveStatus
import com.example.model.Post
import com.example.model.PostComment
import com.example.model.PostMediaType
import com.example.model.PublicProfile
import com.example.model.Story
import com.example.model.UshaAiMessage
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UshaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing USHA.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val publicPath = "public_profiles/$uid"
        val privatePath = "users/$uid/private/info"
        return try {
            val user = auth.currentUser ?: error("Missing authenticated user")
            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val rawName = user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "USHA Creator"
                val displayName = rawName.take(60)
                val cleanSlug = rawName.lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "creator" }
                    .take(20)
                val handle = "@${cleanSlug}_${uid.take(4)}"
                val payload = mapOf(
                    "userId" to uid,
                    "handle" to handle.take(36),
                    "displayName" to displayName,
                    "bio" to "Sharing moments on USHA ✨",
                    "avatarUrl" to user.photoUrl?.toString()?.take(1000),
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "postsCount" to 0L,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                publicRef.set(payload).await()
            }

            val privateRef = db.collection("users").document(uid).collection("private").document("info")
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "").take(254),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$publicPath / $privatePath")
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<PublicProfile?> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "public_profiles/$uid"
        emitAll(
            db.collection("public_profiles").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePublicProfiles(uid: String): Flow<List<PublicProfile>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFollowingIds(uid: String): Flow<Set<String>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.targetUserId }
                        .toSet()
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "public_profiles/$uid"
        return try {
            requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
            val normalizedHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }.take(36)
            require(normalizedHandle.length >= 2) { "Handle must be at least 2 characters" }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "handle" to normalizedHandle,
                "bio" to bio.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarUrl.isNullOrBlank()) {
                updates["avatarUrl"] = avatarUrl.take(1000)
            }
            db.collection("public_profiles").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        targetProfile: PublicProfile,
        myProfile: PublicProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val followPath = "users/$uid/following/${targetProfile.userId}"
        return try {
            requireUserId()
            require(targetProfile.userId.isNotBlank()) { "Target user ID missing" }
            val followRef = db.collection("users").document(uid)
                .collection("following").document(targetProfile.userId)
            val targetRef = db.collection("public_profiles").document(targetProfile.userId)
            val myRef = db.collection("public_profiles").document(uid)

            if (currentlyFollowing) {
                followRef.delete().await()
                if (targetProfile.followersCount > 0) {
                    targetRef.update(
                        mapOf(
                            "followersCount" to FieldValue.increment(-1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (myProfile.followingCount > 0 && targetProfile.userId != uid) {
                    myRef.update(
                        mapOf(
                            "followingCount" to FieldValue.increment(-1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "targetUserId" to targetProfile.userId,
                    "targetName" to targetProfile.displayName.take(60),
                    "targetHandle" to targetProfile.handle.take(36),
                    "targetAvatarUrl" to targetProfile.avatarUrl?.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                followRef.set(payload).await()
                targetRef.update(
                    mapOf(
                        "followersCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (targetProfile.userId != uid) {
                    myRef.update(
                        mapOf(
                            "followingCount" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, followPath)
            Result.failure(e)
        }
    }

    fun observePublicPosts(uid: String): Flow<List<Post>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun getLikedPostIds(postIds: List<String>): Set<String> {
        val uid = auth.currentUser?.uid ?: return emptySet()
        val liked = mutableSetOf<String>()
        for (postId in postIds.take(30)) {
            try {
                val snap = db.collection("posts").document(postId)
                    .collection("likes").document(uid).get().await()
                if (snap.exists()) liked.add(postId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore individual check errors silently on prefetch
            }
        }
        return liked
    }

    suspend fun createPost(
        author: PublicProfile,
        mediaType: PostMediaType,
        caption: String,
        mediaUri: String?,
        assetKey: String?,
        category: String?,
        durationLabel: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "posts"
        return try {
            requireUserId()
            val docRef = db.collection("posts").document()
            path = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "USHA Creator" }.take(60),
                "authorHandle" to author.handle.ifBlank { "@creator" }.take(36),
                "authorAvatarUrl" to author.avatarUrl?.take(1000),
                "authorFollowersCount" to author.followersCount,
                "mediaType" to mediaType.name,
                "caption" to caption.trim().take(500),
                "mediaUri" to mediaUri?.take(1200),
                "assetKey" to assetKey?.take(80),
                "category" to category?.trim()?.take(40),
                "durationLabel" to durationLabel?.trim()?.take(24),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()

            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "postsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "posts/${post.id}/likes/$uid"
        return try {
            requireUserId()
            require(post.id.isNotBlank()) { "Post ID missing" }
            val postRef = db.collection("posts").document(post.id)
            val likeRef = postRef.collection("likes").document(uid)
            if (currentlyLiked) {
                likeRef.delete().await()
                if (post.likesCount > 0) {
                    postRef.update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val payload = mapOf(
                    "postId" to post.id,
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                likeRef.set(payload).await()
                postRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePostComments(uid: String, postId: String): Flow<List<PostComment>> = flow {
        require(uid.isNotBlank() && postId.isNotBlank()) { "UID and PostId required" }
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addPostComment(postId: String, author: PublicProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "posts/$postId/comments"
        return try {
            requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path
            val payload = mapOf(
                "postId" to postId,
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "USHA Creator" }.take(60),
                "authorHandle" to author.handle.ifBlank { "@creator" }.take(36),
                "authorAvatarUrl" to author.avatarUrl?.take(1000),
                "authorFollowersCount" to author.followersCount,
                "text" to cleanText,
                "postVisibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commentRef.set(payload).await()
            postRef.update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeActiveStories(uid: String): Flow<List<Story>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "stories"
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtEpochMs > now }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createStory(
        author: PublicProfile,
        caption: String,
        mediaUri: String?,
        assetKey: String?,
        accentTheme: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "stories"
        return try {
            requireUserId()
            val docRef = db.collection("stories").document()
            path = docRef.path
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "USHA Creator" }.take(60),
                "authorHandle" to author.handle.ifBlank { "@creator" }.take(36),
                "authorAvatarUrl" to author.avatarUrl?.take(1000),
                "authorFollowersCount" to author.followersCount,
                "caption" to caption.trim().take(240),
                "mediaUri" to mediaUri?.take(1200),
                "assetKey" to assetKey?.take(80),
                "accentTheme" to accentTheme.take(40),
                "visibility" to "PUBLIC",
                "expiresAtEpochMs" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeLiveRooms(uid: String): Flow<List<LiveRoom>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "live_rooms"
        emitAll(
            db.collection("live_rooms")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<LiveRoom> { it.resolvedStatus == LiveStatus.LIVE }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun startLiveRoom(host: PublicProfile, title: String, topic: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "live_rooms"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Broadcast title is required" }
            val docRef = db.collection("live_rooms").document()
            path = docRef.path
            val payload = mapOf(
                "hostId" to uid,
                "hostName" to host.displayName.ifBlank { "USHA Creator" }.take(60),
                "hostHandle" to host.handle.ifBlank { "@creator" }.take(36),
                "hostAvatarUrl" to host.avatarUrl?.take(1000),
                "hostFollowersCount" to host.followersCount,
                "title" to cleanTitle,
                "topic" to topic.trim().ifBlank { "General" }.take(40),
                "status" to LiveStatus.LIVE.name,
                "viewerCount" to 1L,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveViewerCount(roomId: String, delta: Long): Result<Unit> {
        val path = "live_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("live_rooms").document(roomId).update(
                mapOf(
                    "viewerCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endLiveRoom(roomId: String): Result<Unit> {
        val path = "live_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("live_rooms").document(roomId).update(
                mapOf(
                    "status" to LiveStatus.ENDED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLiveComments(uid: String, roomId: String): Flow<List<LiveChatMessage>> = flow {
        require(uid.isNotBlank() && roomId.isNotBlank()) { "UID and RoomId required" }
        val path = "live_rooms/$roomId/comments"
        emitAll(
            db.collection("live_rooms").document(roomId).collection("comments")
                .whereEqualTo("roomVisibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendLiveComment(roomId: String, sender: PublicProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "live_rooms/$roomId/comments"
        return try {
            requireUserId()
            val cleanText = text.trim().take(240)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val docRef = db.collection("live_rooms").document(roomId).collection("comments").document()
            path = docRef.path
            val payload = mapOf(
                "roomId" to roomId,
                "senderId" to uid,
                "senderName" to sender.displayName.ifBlank { "USHA Viewer" }.take(60),
                "senderHandle" to sender.handle.ifBlank { "@viewer" }.take(36),
                "text" to cleanText,
                "roomVisibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeChats(uid: String): Flow<List<ChatThread>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun openOrCreateChat(peer: PublicProfile): Result<ChatThread> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val members = if (peer.userId == uid) listOf(uid) else listOf(uid, peer.userId).sorted()
        val chatId = members.joinToString("_").replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(128)
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val ref = db.collection("chats").document(chatId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "memberUids" to members,
                    "peerTitle" to peer.displayName.ifBlank { "USHA Friend" }.take(60),
                    "peerHandle" to peer.handle.ifBlank { "@friend" }.take(36),
                    "peerAvatarUrl" to peer.avatarUrl?.take(1000),
                    "peerFollowersCount" to peer.followersCount,
                    "lastMessage" to "Say hi on USHA!",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                val created = ref.get().await().toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(created ?: ChatThread(id = chatId, memberUids = members, peerTitle = peer.displayName, peerHandle = peer.handle))
            } else {
                val existing = snap.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(existing ?: ChatThread(id = chatId, memberUids = members, peerTitle = peer.displayName, peerHandle = peer.handle))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeChatMessages(uid: String, chatId: String): Flow<List<ChatMessage>> = flow {
        require(uid.isNotBlank() && chatId.isNotBlank()) { "UID and ChatId required" }
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendChatMessage(
        chatId: String,
        memberUids: List<String>,
        senderName: String,
        text: String,
        messageType: String = "TEXT"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "chats/$chatId/messages"
        return try {
            requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            path = msgRef.path
            val payload = mapOf(
                "chatId" to chatId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Me" }.take(60),
                "memberUids" to memberUids,
                "text" to cleanText,
                "messageType" to messageType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()
            chatRef.update(
                mapOf(
                    "lastMessage" to cleanText.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCallHistory(uid: String): Flow<List<CallSession>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "calls"
        emitAll(
            db.collection("calls")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun startCallSession(
        caller: PublicProfile,
        callee: PublicProfile,
        callType: CallType
    ): Result<CallSession> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "calls"
        return try {
            requireUserId()
            val members = if (callee.userId == uid) listOf(uid) else listOf(uid, callee.userId)
            val docRef = db.collection("calls").document()
            path = docRef.path
            val payload = mapOf(
                "callerId" to uid,
                "callerName" to caller.displayName.ifBlank { "USHA User" }.take(60),
                "calleeId" to callee.userId,
                "calleeName" to callee.displayName.ifBlank { "Friend" }.take(60),
                "callType" to callType.name,
                "status" to CallStatus.ACTIVE.name,
                "memberUids" to members,
                "durationSeconds" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(
                created ?: CallSession(
                    id = docRef.id,
                    callerId = uid,
                    callerName = caller.displayName,
                    calleeId = callee.userId,
                    calleeName = callee.displayName,
                    callType = callType.name,
                    status = CallStatus.ACTIVE.name,
                    memberUids = members
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun endCallSession(callId: String, durationSeconds: Long): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to CallStatus.ENDED.name,
                    "durationSeconds" to durationSeconds.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAiMessages(uid: String): Flow<List<UshaAiMessage>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/ai_messages"
        emitAll(
            db.collection("users").document(uid).collection("ai_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UshaAiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveAiMessage(role: String, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        var path = "users/$uid/ai_messages"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("ai_messages").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "role" to role,
                "text" to text.take(8000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
