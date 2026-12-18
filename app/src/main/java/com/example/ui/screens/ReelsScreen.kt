package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Post
import com.example.model.PostMediaType
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.UshaMediaSurface
import com.example.ui.components.VerifiedBlueBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.UshaBorder
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaMagenta
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaObsidian
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurface
import com.example.viewmodel.UiState

@Composable
fun ReelsScreen(
    postsState: UiState<List<Post>>,
    likedPostIds: Set<String>,
    onToggleLike: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onCreateReelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UshaObsidian)
    ) {
        when (postsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = UshaPurple,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Error -> {
                Text(
                    text = postsState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }
            is UiState.Success -> {
                val reels = postsState.data.filter {
                    it.resolvedMediaType == PostMediaType.REEL || it.resolvedMediaType == PostMediaType.VIDEO
                }
                if (reels.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .widthIn(max = 420.dp)
                            .padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(UshaPurpleDeep, UshaMagenta))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "USHA Reels Stage",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Swipeable short-form Reels & creator videos appear here. Launch Creator Studio to drop the first Reel!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UshaMuted
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onCreateReelClick,
                            modifier = Modifier.testTag("empty_reels_create_button")
                        ) {
                            Text("Create a Reel")
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .align(Alignment.Center)
                    ) { page ->
                        val reel = reels[page]
                        val isLiked = reel.id in likedPostIds
                        ReelStagePage(
                            reel = reel,
                            isLiked = isLiked,
                            onToggleLike = { onToggleLike(reel) },
                            onOpenComments = { onOpenComments(reel) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateReelClick,
            containerColor = UshaPurple,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("reels_create_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create Reel"
            )
        }
    }
}

@Composable
private fun ReelStagePage(
    reel: Post,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, UshaBorder, RoundedCornerShape(28.dp))
    ) {
        UshaMediaSurface(
            mediaUri = reel.mediaUri,
            assetKey = reel.assetKey ?: "post_neon",
            mediaType = reel.resolvedMediaType,
            caption = reel.caption,
            durationLabel = reel.durationLabel,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Bottom-left creator metadata
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 86.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CreatorAvatar(
                    displayName = reel.authorName,
                    avatarUrl = reel.authorAvatarUrl,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = reel.authorName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                if (reel.authorBlueVerified) {
                    Spacer(modifier = Modifier.width(5.dp))
                    VerifiedBlueBadge(isVerified = true, size = 16.dp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = reel.authorHandle,
                    style = MaterialTheme.typography.labelSmall,
                    color = UshaLavender
                )
            }

            if (reel.caption.isNotBlank()) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = UshaSurface.copy(alpha = 0.75f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = UshaLavender,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "USHA Original Audio • ${reel.category ?: "Reels"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        // Right-side engagement rail
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 28.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggleLike)
                    .padding(8.dp)
                    .testTag("reel_like_${reel.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like Reel",
                    tint = if (isLiked) UshaMagenta else Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = formatCompactCount(reel.likesCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenComments)
                    .padding(8.dp)
                    .testTag("reel_comments_${reel.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Reel comments",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = formatCompactCount(reel.commentsCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}
