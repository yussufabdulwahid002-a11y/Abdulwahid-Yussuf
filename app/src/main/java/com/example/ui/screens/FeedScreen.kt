package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Post
import com.example.model.PostComment
import com.example.model.PublicProfile
import com.example.model.Story
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.UshaMediaSurface
import com.example.ui.components.UshaWordmark
import com.example.ui.components.VerifiedBlueBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.UshaBorder
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaMagenta
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaObsidian
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurface
import com.example.ui.theme.UshaSurfaceElevated
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    currentUserId: String,
    postsState: UiState<List<Post>>,
    storiesState: UiState<List<Story>>,
    profilesState: UiState<List<PublicProfile>>,
    followingIds: Set<String>,
    likedPostIds: Set<String>,
    activeStory: Story?,
    activeCommentsPost: Post?,
    activeComments: List<PostComment>,
    onToggleLike: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onCloseComments: () -> Unit,
    onSubmitComment: (String) -> Unit,
    onOpenStory: (Story) -> Unit,
    onCloseStory: () -> Unit,
    onCreateStoryClick: () -> Unit,
    onOpenStudioClick: () -> Unit,
    onOpenAiClick: () -> Unit,
    onToggleFollow: (PublicProfile) -> Unit,
    onMessageCreator: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId != currentUserId }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UshaWordmark()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(UshaPurpleDeep, UshaMagenta))
                                )
                                .clickable(onClick = onOpenAiClick)
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("feed_usha_ai_pill")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Open USHA AI",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.usha_ai_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 24-Hour Stories Row
            item {
                Column(modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)) {
                    Text(
                        text = stringResource(R.string.stories_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = UshaMuted,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(70.dp)
                                    .clickable(onClick = onCreateStoryClick)
                                    .testTag("add_story_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(UshaSurfaceElevated)
                                        .border(1.5.dp, UshaPurple, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.add_story),
                                        tint = UshaLavender,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.add_story),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        items(stories, key = { it.id }) { story ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(70.dp)
                                    .clickable { onOpenStory(story) }
                                    .testTag("story_item_${story.id}")
                            ) {
                                CreatorAvatar(
                                    displayName = story.authorName,
                                    avatarUrl = story.authorAvatarUrl,
                                    size = 58.dp,
                                    hasStoryRing = true
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = story.authorName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (story.authorBlueVerified) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                        VerifiedBlueBadge(isVerified = true, size = 12.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Discover Creators Strip (if other community users exist)
            if (profiles.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "Discover Creators",
                            style = MaterialTheme.typography.labelLarge,
                            color = UshaMuted,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(profiles, key = { it.userId }) { creator ->
                                val isFollowing = creator.userId in followingIds
                                CreatorDiscoveryCard(
                                    creator = creator,
                                    isFollowing = isFollowing,
                                    onToggleFollow = { onToggleFollow(creator) },
                                    onMessage = { onMessageCreator(creator) }
                                )
                            }
                        }
                    }
                }
            }

            // Feed Content
            when (postsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = UshaPurple)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = UshaSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                                .border(1.dp, UshaBorder, RoundedCornerShape(20.dp))
                        ) {
                            Text(
                                text = postsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val feedPosts = postsState.data
                    if (feedPosts.isEmpty()) {
                        item {
                            EmptyFeedCard(onOpenStudioClick = onOpenStudioClick)
                        }
                    } else {
                        items(feedPosts, key = { it.id }) { post ->
                            val isLiked = post.id in likedPostIds
                            val authorProfile = profiles.firstOrNull { it.userId == post.authorId }
                            val isFollowingAuthor = post.authorId in followingIds
                            FeedPostCard(
                                post = post,
                                isSelf = post.authorId == currentUserId,
                                isLiked = isLiked,
                                isFollowingAuthor = isFollowingAuthor,
                                onToggleLike = { onToggleLike(post) },
                                onOpenComments = { onOpenComments(post) },
                                onFollowClick = {
                                    if (authorProfile != null) {
                                        onToggleFollow(authorProfile)
                                    } else {
                                        onToggleFollow(
                                            PublicProfile(
                                                userId = post.authorId,
                                                handle = post.authorHandle,
                                                displayName = post.authorName,
                                                avatarUrl = post.authorAvatarUrl,
                                                followersCount = post.authorFollowersCount
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 24-Hour Story Viewer Overlay
        if (activeStory != null) {
            StoryViewerOverlay(
                story = activeStory,
                onClose = onCloseStory
            )
        }

        // Comments Bottom Sheet
        if (activeCommentsPost != null) {
            CommentsModalSheet(
                post = activeCommentsPost,
                comments = activeComments,
                onDismiss = onCloseComments,
                onSubmit = onSubmitComment
            )
        }
    }
}

@Composable
private fun CreatorDiscoveryCard(
    creator: PublicProfile,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onMessage: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = UshaSurface,
        modifier = Modifier
            .width(172.dp)
            .border(1.dp, UshaBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(14.dp)
        ) {
            CreatorAvatar(
                displayName = creator.displayName,
                avatarUrl = creator.avatarUrl,
                size = 54.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = creator.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (creator.hasBlueVerificationBadge) {
                    Spacer(modifier = Modifier.width(4.dp))
                    VerifiedBlueBadge(isVerified = true, size = 15.dp)
                }
            }
            Text(
                text = "${creator.handle} • ${formatCompactCount(creator.followersCount)}",
                style = MaterialTheme.typography.labelSmall,
                color = UshaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onToggleFollow,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) UshaSurfaceElevated else UshaPurple
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("follow_button_${creator.userId}")
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = onMessage,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("dm_creator_${creator.userId}")
                ) {
                    Text("Chat", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun FeedPostCard(
    post: Post,
    isSelf: Boolean,
    isLiked: Boolean,
    isFollowingAuthor: Boolean,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onFollowClick: () -> Unit
) {
    val likeColor by animateColorAsState(
        targetValue = if (isLiked) UshaMagenta else UshaMuted,
        animationSpec = spring(),
        label = "likeTint"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = UshaSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .border(1.dp, UshaBorder, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CreatorAvatar(
                    displayName = post.authorName,
                    avatarUrl = post.authorAvatarUrl,
                    size = 42.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.authorBlueVerified) {
                            Spacer(modifier = Modifier.width(5.dp))
                            VerifiedBlueBadge(isVerified = true, size = 16.dp)
                        }
                    }
                    Text(
                        text = "${post.authorHandle} • ${formatRelativeTime(post.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = UshaMuted
                    )
                }
                if (!isSelf) {
                    TextButton(
                        onClick = onFollowClick,
                        modifier = Modifier.testTag("post_follow_${post.id}")
                    ) {
                        Text(
                            text = if (isFollowingAuthor) "Following" else "Follow",
                            color = if (isFollowingAuthor) UshaMuted else UshaPurple
                        )
                    }
                }
            }

            if (post.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!post.mediaUri.isNullOrBlank() || !post.assetKey.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                UshaMediaSurface(
                    mediaUri = post.mediaUri,
                    assetKey = post.assetKey,
                    mediaType = post.resolvedMediaType,
                    caption = post.caption,
                    durationLabel = post.durationLabel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = UshaBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLike)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("like_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like post",
                        tint = likeColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.likesCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = likeColor
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenComments)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("comment_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = UshaMuted,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.commentsCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = UshaMuted
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (!post.category.isNullOrBlank()) {
                    Text(
                        text = "#${post.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = UshaLavender
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFeedCard(onOpenStudioClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = UshaSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp)
            .border(1.dp, UshaBorder, RoundedCornerShape(24.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(UshaPurpleDeep, UshaMagenta))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.empty_feed_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_feed_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = UshaMuted
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onOpenStudioClick,
                modifier = Modifier.testTag("empty_feed_studio_button")
            ) {
                Text("Open Creator Studio")
            }
        }
    }
}

@Composable
private fun StoryViewerOverlay(
    story: Story,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val remainingHours = ((story.expiresAtEpochMs - System.currentTimeMillis()) / 3_600_000L).coerceIn(1L, 24L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UshaObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        UshaMediaSurface(
            mediaUri = story.mediaUri,
            assetKey = story.assetKey ?: "auth_hero",
            mediaType = com.example.model.PostMediaType.PHOTO,
            caption = story.caption,
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            LinearProgressIndicator(
                progress = { 0.72f },
                color = UshaPurple,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CreatorAvatar(
                    displayName = story.authorName,
                    avatarUrl = story.authorAvatarUrl,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = story.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        if (story.authorBlueVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            VerifiedBlueBadge(isVerified = true, size = 15.dp)
                        }
                    }
                    Text(
                        text = "${remainingHours}h left • 24h Story",
                        style = MaterialTheme.typography.labelSmall,
                        color = UshaLavender
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_story_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close story",
                        tint = Color.White
                    )
                }
            }
        }

        if (story.caption.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = story.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsModalSheet(
    post: Post,
    comments: List<PostComment>,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = UshaSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Comments on ${post.authorName}'s post",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (comments.isEmpty()) {
                Text(
                    text = "No comments yet. Start the conversation!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UshaMuted,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Row(verticalAlignment = Alignment.Top) {
                            CreatorAvatar(
                                displayName = comment.authorName,
                                avatarUrl = comment.authorAvatarUrl,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (comment.authorBlueVerified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBlueBadge(isVerified = true, size = 14.dp)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatRelativeTime(comment.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = UshaMuted
                                    )
                                }
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(300) },
                    placeholder = { Text("Add a comment...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSubmit(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(UshaPurple)
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send comment",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
