package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PostMediaType {
    PHOTO,
    VIDEO,
    REEL;

    companion object {
        fun fromRaw(raw: String?): PostMediaType =
            entries.firstOrNull { it.name == raw } ?: PHOTO
    }
}

enum class LiveStatus {
    LIVE,
    ENDED;

    companion object {
        fun fromRaw(raw: String?): LiveStatus =
            entries.firstOrNull { it.name == raw } ?: ENDED
    }
}

enum class CallType {
    VOICE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String?): CallType =
            entries.firstOrNull { it.name == raw } ?: VOICE
    }
}

enum class CallStatus {
    RINGING,
    ACTIVE,
    ENDED;

    companion object {
        fun fromRaw(raw: String?): CallStatus =
            entries.firstOrNull { it.name == raw } ?: ENDED
    }
}

enum class AiRole {
    USER,
    MODEL;

    companion object {
        fun fromRaw(raw: String?): AiRole =
            entries.firstOrNull { it.name == raw } ?: MODEL
    }
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String? = null,
    val avatarUrl: String? = null,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val hasBlueVerificationBadge: Boolean
        get() = followersCount >= 1_000_000L
}

@Keep
@IgnoreExtraProperties
data class FollowingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val targetHandle: String = "",
    val targetAvatarUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String? = null,
    val authorFollowersCount: Long = 0L,
    val mediaType: String = PostMediaType.PHOTO.name,
    val caption: String = "",
    val mediaUri: String? = null,
    val assetKey: String? = null,
    val category: String? = null,
    val durationLabel: String? = null,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val resolvedMediaType: PostMediaType
        get() = PostMediaType.fromRaw(mediaType)

    @get:Exclude
    val authorBlueVerified: Boolean
        get() = authorFollowersCount >= 1_000_000L
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String? = null,
    val authorFollowersCount: Long = 0L,
    val text: String = "",
    val postVisibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val authorBlueVerified: Boolean
        get() = authorFollowersCount >= 1_000_000L
}

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String? = null,
    val authorFollowersCount: Long = 0L,
    val caption: String = "",
    val mediaUri: String? = null,
    val assetKey: String? = null,
    val accentTheme: String = "ELECTRIC_VIOLET",
    val visibility: String = "PUBLIC",
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val authorBlueVerified: Boolean
        get() = authorFollowersCount >= 1_000_000L
}

@Keep
@IgnoreExtraProperties
data class LiveRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostHandle: String = "",
    val hostAvatarUrl: String? = null,
    val hostFollowersCount: Long = 0L,
    val title: String = "",
    val topic: String = "",
    val status: String = LiveStatus.LIVE.name,
    val viewerCount: Long = 1L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val resolvedStatus: LiveStatus
        get() = LiveStatus.fromRaw(status)

    @get:Exclude
    val hostBlueVerified: Boolean
        get() = hostFollowersCount >= 1_000_000L
}

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val text: String = "",
    val roomVisibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val peerTitle: String = "",
    val peerHandle: String = "",
    val peerAvatarUrl: String? = null,
    val peerFollowersCount: Long = 0L,
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val peerBlueVerified: Boolean
        get() = peerFollowersCount >= 1_000_000L
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "TEXT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val callType: String = CallType.VOICE.name,
    val status: String = CallStatus.RINGING.name,
    val memberUids: List<String> = emptyList(),
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val resolvedCallType: CallType
        get() = CallType.fromRaw(callType)

    @get:Exclude
    val resolvedStatus: CallStatus
        get() = CallStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class UshaAiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = AiRole.USER.name,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val resolvedRole: AiRole
        get() = AiRole.fromRaw(role)
}
