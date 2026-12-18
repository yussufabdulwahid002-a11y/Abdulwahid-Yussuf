package com.example.ui.components

import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.model.PostMediaType
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaMagenta
import com.example.ui.theme.UshaObsidian
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurfaceElevated
import com.example.ui.theme.UshaVerifiedBlue
import com.google.firebase.Timestamp
import java.util.Locale

@Composable
fun UshaWordmark(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    Brush.linearGradient(listOf(UshaPurple, UshaMagenta))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "USHA",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun VerifiedBlueBadge(
    isVerified: Boolean,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    if (isVerified) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = stringResource(R.string.verified_badge_desc),
            tint = UshaVerifiedBlue,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun CreatorAvatar(
    displayName: String,
    avatarUrl: String?,
    size: Dp = 42.dp,
    hasStoryRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringBrush = Brush.linearGradient(
        colors = listOf(UshaPurple, UshaMagenta, UshaLavender)
    )
    val outerModifier = if (hasStoryRing) {
        modifier
            .size(size + 6.dp)
            .clip(CircleShape)
            .border(2.dp, ringBrush, CircleShape)
            .padding(3.dp)
    } else {
        modifier.size(size)
    }

    Box(
        modifier = outerModifier
            .clip(CircleShape)
            .background(UshaSurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            if (avatarUrl == "sample_creator") {
                Image(
                    painter = painterResource(id = R.drawable.img_creator_avatar_1796953718235),
                    contentDescription = "$displayName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = "$displayName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(UshaPurpleDeep, UshaMagenta))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun UshaMediaSurface(
    mediaUri: String?,
    assetKey: String?,
    mediaType: PostMediaType,
    caption: String,
    durationLabel: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F1436), Color(0xFF0E091A))
                )
            )
    ) {
        when {
            !mediaUri.isNullOrBlank() -> {
                AsyncImage(
                    model = mediaUri,
                    contentDescription = caption.ifBlank { "USHA post media" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            assetKey == "post_neon" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_post_neon_1796953717440),
                    contentDescription = caption.ifBlank { "USHA neon scene" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            assetKey == "studio_banner" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_banner_1796953716728),
                    contentDescription = caption.ifBlank { "USHA Studio scene" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            assetKey == "auth_hero" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero_1796953716780),
                    contentDescription = caption.ifBlank { "USHA abstract waves" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(UshaObsidian, UshaPurpleDeep.copy(alpha = 0.7f), UshaMagenta.copy(alpha = 0.45f))
                            )
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (mediaType == PostMediaType.REEL) Icons.Rounded.Movie else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = UshaLavender,
                            modifier = Modifier.size(40.dp)
                        )
                        if (caption.isNotBlank()) {
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (mediaType == PostMediaType.VIDEO || mediaType == PostMediaType.REEL) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = UshaLavender,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = durationLabel?.takeIf { it.isNotBlank() } ?: mediaType.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun CameraPreviewSurface(
    useFrontCamera: Boolean = true,
    modifier: Modifier = Modifier,
    fallbackContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraFailed by remember { mutableStateOf(false) }

    if (cameraFailed) {
        Box(modifier = modifier) { fallbackContent() }
        return
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val future = ProcessCameraProvider.getInstance(context)
        var cameraProvider: ProcessCameraProvider? = null
        future.addListener({
            try {
                cameraProvider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(lifecycleOwner, selector, preview)
            } catch (_: Exception) {
                cameraFailed = true
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                cameraProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val millis = timestamp?.toDate()?.time ?: return "Just now"
    val diffSec = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86400L -> "${diffSec / 3600L}h"
        else -> "${diffSec / 86400L}d"
    }
}
