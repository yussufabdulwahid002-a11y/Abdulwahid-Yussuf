package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Post
import com.example.model.PublicProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.UshaMediaSurface
import com.example.ui.components.VerifiedBlueBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.UshaBorder
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaSurface
import com.example.ui.theme.UshaSurfaceElevated
import com.example.ui.theme.UshaVerifiedBlue
import com.example.viewmodel.UiState

@Composable
fun ProfileScreen(
    currentUserId: String,
    myProfileState: UiState<PublicProfile?>,
    postsState: UiState<List<Post>>,
    onUpdateProfile: (displayName: String, handle: String, bio: String, avatarUrl: String?) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val profile = (myProfileState as? UiState.Success)?.data
    val myPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.authorId == currentUserId }

    Box(modifier = modifier.fillMaxSize()) {
        when (myProfileState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = UshaPurple,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Error -> {
                Text(
                    text = myProfileState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }
            is UiState.Success -> {
                val activeProfile = profile ?: PublicProfile(
                    userId = currentUserId,
                    handle = "@usha_${currentUserId.take(4)}",
                    displayName = "USHA Creator"
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = UshaSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, UshaBorder, RoundedCornerShape(24.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CreatorAvatar(
                                        displayName = activeProfile.displayName,
                                        avatarUrl = activeProfile.avatarUrl,
                                        size = 72.dp,
                                        hasStoryRing = true
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = activeProfile.displayName,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = Color.White
                                            )
                                            if (activeProfile.hasBlueVerificationBadge) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                VerifiedBlueBadge(isVerified = true, size = 20.dp)
                                            }
                                        }
                                        Text(
                                            text = activeProfile.handle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = UshaLavender
                                        )
                                        if (!activeProfile.bio.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = activeProfile.bio,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = UshaMuted
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    StatBlock("Followers", formatCompactCount(activeProfile.followersCount))
                                    StatBlock("Following", formatCompactCount(activeProfile.followingCount))
                                    StatBlock("Posts", formatCompactCount(activeProfile.postsCount))
                                }

                                // 1M+ Follower Blue Verification Milestone
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = UshaSurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Verified,
                                                contentDescription = null,
                                                tint = UshaVerifiedBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (activeProfile.hasBlueVerificationBadge) {
                                                    "Blue Verification Badge Active (1M+ Followers)"
                                                } else {
                                                    "Blue Verification Badge • 1M Followers Goal"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White
                                            )
                                        }
                                        val progress = (activeProfile.followersCount / 1_000_000f).coerceIn(0.01f, 1f)
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = UshaVerifiedBlue,
                                            trackColor = UshaBorder,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { showEditDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("edit_profile_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit Profile")
                                    }
                                    OutlinedButton(
                                        onClick = onSignOutClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sign_out_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.sign_out))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Your USHA Posts & Reels (${myPosts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = UshaLavender
                        )
                    }

                    if (myPosts.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = UshaSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, UshaBorder, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = "You haven't published any posts or Reels yet. Head to Creator Studio to share your first creation!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UshaMuted,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(myPosts, key = { it.id }) { post ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = UshaSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, UshaBorder, RoundedCornerShape(20.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "${post.resolvedMediaType.name} • ${formatCompactCount(post.likesCount)} likes • ${formatCompactCount(post.commentsCount)} comments",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = UshaLavender
                                    )
                                    if (post.caption.isNotBlank()) {
                                        Text(post.caption, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    }
                                    if (!post.mediaUri.isNullOrBlank() || !post.assetKey.isNullOrBlank()) {
                                        UshaMediaSurface(
                                            mediaUri = post.mediaUri,
                                            assetKey = post.assetKey,
                                            mediaType = post.resolvedMediaType,
                                            caption = post.caption,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(170.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showEditDialog) {
                    EditProfileDialog(
                        profile = activeProfile,
                        onDismiss = { showEditDialog = false },
                        onSave = { name, handle, bio, avatar ->
                            onUpdateProfile(name, handle, bio, avatar)
                            showEditDialog = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = UshaMuted)
    }
}

@Composable
private fun EditProfileDialog(
    profile: PublicProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio.orEmpty()) }
    var avatarUrl by remember { mutableStateOf(profile.avatarUrl) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) avatarUrl = uri.toString() }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UshaSurface,
        title = { Text("Edit Creator Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreatorAvatar(displayName = displayName, avatarUrl = avatarUrl, size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Text("Change Avatar")
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Display Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.take(36) },
                    label = { Text("Handle") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(240) },
                    label = { Text("Bio") },
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (displayName.isNotBlank() && handle.isNotBlank()) {
                        onSave(displayName, handle, bio, avatarUrl)
                    }
                },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
