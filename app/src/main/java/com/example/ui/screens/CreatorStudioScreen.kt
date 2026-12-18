package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PostMediaType
import com.example.ui.components.UshaMediaSurface
import com.example.ui.theme.UshaBorder
import com.example.ui.theme.UshaErrorRed
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaMagenta
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurface
import com.example.ui.theme.UshaSurfaceElevated
import com.example.viewmodel.StudioIdeaState

enum class StudioMode(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    REEL("Reel"),
    STORY("24h Story")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorStudioScreen(
    initialMode: StudioMode = StudioMode.PHOTO,
    studioIdeaState: StudioIdeaState,
    onGenerateIdea: (String, PostMediaType) -> Unit,
    onClearIdea: () -> Unit,
    onPublishPost: (
        mediaType: PostMediaType,
        caption: String,
        mediaUri: String?,
        assetKey: String?,
        category: String?,
        durationLabel: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onPublishStory: (
        caption: String,
        mediaUri: String?,
        assetKey: String?,
        accentTheme: String,
        onSuccess: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var caption by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Creative") }
    var durationLabel by remember { mutableStateOf("0:30") }
    var selectedMediaUri by remember { mutableStateOf<String?>(null) }
    var selectedAssetKey by remember { mutableStateOf<String?>("post_neon") }
    var aiTopic by remember { mutableStateOf("") }
    var isPublishing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedMediaUri = uri.toString()
                selectedAssetKey = null
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Studio Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, UshaBorder, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_banner_1796953716728),
                    contentDescription = "USHA Creator Studio Stage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Black.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.35f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.creator_studio_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Craft Photos, Videos, Reels & 24h Stories powered by USHA AI",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UshaLavender
                    )
                }
            }

            // Content Type Selector
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioMode.entries.forEach { item ->
                    val icon = when (item) {
                        StudioMode.PHOTO -> Icons.Rounded.PhotoCamera
                        StudioMode.VIDEO -> Icons.Rounded.Videocam
                        StudioMode.REEL -> Icons.Rounded.Movie
                        StudioMode.STORY -> Icons.Rounded.HistoryEdu
                    }
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        label = { Text(item.label) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = UshaPurpleDeep,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("studio_mode_${item.name.lowercase()}")
                    )
                }
            }

            // Media Preview + Android Photo Picker
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = UshaSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, UshaBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UshaMediaSurface(
                        mediaUri = selectedMediaUri,
                        assetKey = selectedAssetKey,
                        mediaType = when (mode) {
                            StudioMode.VIDEO -> PostMediaType.VIDEO
                            StudioMode.REEL -> PostMediaType.REEL
                            else -> PostMediaType.PHOTO
                        },
                        caption = caption,
                        durationLabel = if (mode == StudioMode.VIDEO || mode == StudioMode.REEL) durationLabel else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val visualType = when (mode) {
                                    StudioMode.PHOTO, StudioMode.STORY -> ActivityResultContracts.PickVisualMedia.ImageOnly
                                    StudioMode.VIDEO, StudioMode.REEL -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                }
                                photoPickerLauncher.launch(PickVisualMediaRequest(visualType))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_pick_media_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Media")
                        }

                        OutlinedButton(
                            onClick = {
                                selectedMediaUri = null
                                selectedAssetKey = when (selectedAssetKey) {
                                    "post_neon" -> "studio_banner"
                                    "studio_banner" -> "auth_hero"
                                    else -> "post_neon"
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_cycle_backdrop_button")
                        ) {
                            Text("Cycle Backdrop")
                        }
                    }

                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it.take(if (mode == StudioMode.STORY) 240 else 500) },
                        label = { Text(if (mode == StudioMode.STORY) "Story caption" else "Caption & story") },
                        placeholder = { Text("Share what you're creating today...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_caption_input")
                    )

                    if (mode != StudioMode.STORY) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = { category = it.take(40) },
                                label = { Text("Category") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_category_input")
                            )
                            if (mode == StudioMode.VIDEO || mode == StudioMode.REEL) {
                                OutlinedTextField(
                                    value = durationLabel,
                                    onValueChange = { durationLabel = it.take(12) },
                                    label = { Text("Duration") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .width(120.dp)
                                        .testTag("studio_duration_input")
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isPublishing) return@Button
                            isPublishing = true
                            if (mode == StudioMode.STORY) {
                                onPublishStory(
                                    caption.ifBlank { "New 24h moment on USHA" },
                                    selectedMediaUri,
                                    selectedAssetKey,
                                    "ELECTRIC_VIOLET"
                                ) {
                                    isPublishing = false
                                    caption = ""
                                }
                            } else {
                                val postType = when (mode) {
                                    StudioMode.PHOTO -> PostMediaType.PHOTO
                                    StudioMode.VIDEO -> PostMediaType.VIDEO
                                    StudioMode.REEL -> PostMediaType.REEL
                                    StudioMode.STORY -> PostMediaType.PHOTO
                                }
                                onPublishPost(
                                    postType,
                                    caption.ifBlank { "Created in USHA Creator Studio" },
                                    selectedMediaUri,
                                    selectedAssetKey,
                                    category.ifBlank { "General" },
                                    if (postType == PostMediaType.PHOTO) null else durationLabel
                                ) {
                                    isPublishing = false
                                    caption = ""
                                }
                            }
                        },
                        enabled = !isPublishing,
                        colors = ButtonDefaults.buttonColors(containerColor = UshaPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_publish_button")
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Publish ${mode.label} to USHA", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            // USHA AI Creative Copilot inside Creator Studio
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = UshaSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, UshaPurple.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = UshaLavender
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "USHA AI Creative Copilot",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Enter any topic to generate a hook, ready-to-post caption, hashtags, and shot plan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UshaMuted
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = aiTopic,
                            onValueChange = { aiTopic = it.take(140) },
                            placeholder = { Text("e.g., Midnight Tokyo neon walk") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_ai_topic_input")
                        )
                        Button(
                            onClick = {
                                val targetType = if (mode == StudioMode.REEL) PostMediaType.REEL else PostMediaType.PHOTO
                                onGenerateIdea(aiTopic, targetType)
                            },
                            enabled = aiTopic.isNotBlank() && studioIdeaState !is StudioIdeaState.Loading,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("studio_ai_generate_button")
                        ) {
                            Text("Inspire")
                        }
                    }

                    when (studioIdeaState) {
                        is StudioIdeaState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = UshaPurple, strokeWidth = 2.dp)
                                Text("USHA AI is crafting your concept...", color = UshaLavender)
                            }
                        }
                        is StudioIdeaState.Error -> {
                            Text(
                                text = studioIdeaState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = UshaErrorRed
                            )
                        }
                        is StudioIdeaState.Ready -> {
                            val idea = studioIdeaState.idea
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = UshaSurfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Hook: ${idea.hook}", style = MaterialTheme.typography.titleMedium, color = UshaLavender)
                                    Text(idea.caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(idea.hashtags.joinToString(" "), style = MaterialTheme.typography.labelLarge, color = UshaPurple)
                                    idea.shotPlan.forEachIndexed { idx, step ->
                                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium, color = UshaMuted)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                caption = "${idea.hook}\n\n${idea.caption}\n\n${idea.hashtags.joinToString(" ")}"
                                                onClearIdea()
                                            },
                                            modifier = Modifier.testTag("studio_apply_ai_caption")
                                        ) {
                                            Text("Use Caption")
                                        }
                                        OutlinedButton(onClick = onClearIdea) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                        }
                        is StudioIdeaState.Idle -> Unit
                    }
                }
            }
        }
    }
}
