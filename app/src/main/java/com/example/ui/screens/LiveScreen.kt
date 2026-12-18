package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.LiveChatMessage
import com.example.model.LiveRoom
import com.example.model.LiveStatus
import com.example.ui.components.CameraPreviewSurface
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.VerifiedBlueBadge
import com.example.ui.theme.UshaBorder
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaLiveCrimson
import com.example.ui.theme.UshaMagenta
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaObsidian
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurface
import com.example.ui.theme.UshaSurfaceElevated
import com.example.viewmodel.UiState

@Composable
fun LiveScreen(
    currentUserId: String,
    liveRoomsState: UiState<List<LiveRoom>>,
    activeLiveRoom: LiveRoom?,
    activeLiveMessages: List<LiveChatMessage>,
    onStartLive: (title: String, topic: String) -> Unit,
    onJoinLive: (LiveRoom) -> Unit,
    onLeaveLive: () -> Unit,
    onEndLive: (String) -> Unit,
    onSendLiveMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var streamTitle by remember { mutableStateOf("") }
    var streamTopic by remember { mutableStateOf("Music & Vibes") }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val livePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true
        onStartLive(
            streamTitle.ifBlank { "Live on USHA" },
            streamTopic.ifBlank { "Community" }
        )
        streamTitle = ""
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.usha_live_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Go live with your audience or join real-time creator broadcasts worldwide.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UshaMuted
                )
            }

            // Go Live Studio Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = UshaSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, UshaPurple.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(UshaLiveCrimson),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LiveTv,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Start a USHA Live Broadcast",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Stream live video & chat directly with followers",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UshaMuted
                                )
                            }
                        }

                        OutlinedTextField(
                            value = streamTitle,
                            onValueChange = { streamTitle = it.take(120) },
                            label = { Text("Broadcast title") },
                            placeholder = { Text("Late night Q&A with fans") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_title_input")
                        )
                        OutlinedTextField(
                            value = streamTopic,
                            onValueChange = { streamTopic = it.take(40) },
                            label = { Text("Topic") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_topic_input")
                        )

                        Button(
                            onClick = {
                                livePermLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = UshaLiveCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("go_live_button")
                        ) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.go_live), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Active & Recent Broadcasts",
                    style = MaterialTheme.typography.titleMedium,
                    color = UshaLavender
                )
            }

            when (liveRoomsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = UshaPurple)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(liveRoomsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val rooms = liveRoomsState.data
                    if (rooms.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = UshaSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, UshaBorder, RoundedCornerShape(20.dp))
                            ) {
                                Text(
                                    text = "No broadcasts live right now. Tap Go Live above to launch the first USHA Live stage!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UshaMuted,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(rooms, key = { it.id }) { room ->
                            LiveRoomCard(
                                room = room,
                                onJoin = { onJoinLive(room) }
                            )
                        }
                    }
                }
            }
        }

        if (activeLiveRoom != null) {
            LiveStageOverlay(
                room = activeLiveRoom,
                isHost = activeLiveRoom.hostId == currentUserId,
                hasCameraPermission = hasCameraPermission,
                messages = activeLiveMessages,
                onSendMessage = onSendLiveMessage,
                onLeave = onLeaveLive,
                onEndLive = { onEndLive(activeLiveRoom.id) }
            )
        }
    }
}

@Composable
private fun LiveRoomCard(
    room: LiveRoom,
    onJoin: () -> Unit
) {
    val isLive = room.resolvedStatus == LiveStatus.LIVE
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = UshaSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isLive) UshaLiveCrimson.copy(alpha = 0.6f) else UshaBorder, RoundedCornerShape(20.dp))
            .clickable(enabled = isLive, onClick = onJoin)
            .testTag("live_room_card_${room.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            CreatorAvatar(
                displayName = room.hostName,
                avatarUrl = room.hostAvatarUrl,
                size = 50.dp,
                hasStoryRing = isLive
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = room.hostName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (room.hostBlueVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBlueBadge(isVerified = true, size = 15.dp)
                    }
                }
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Text(
                    text = "${room.topic} • ${room.viewerCount} watching",
                    style = MaterialTheme.typography.labelSmall,
                    color = UshaMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isLive) UshaLiveCrimson else UshaSurfaceElevated
            ) {
                Text(
                    text = if (isLive) "LIVE" else "ENDED",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveStageOverlay(
    room: LiveRoom,
    isHost: Boolean,
    hasCameraPermission: Boolean,
    messages: List<LiveChatMessage>,
    onSendMessage: (String) -> Unit,
    onLeave: () -> Unit,
    onEndLive: () -> Unit
) {
    BackHandler(onBack = onLeave)
    var chatDraft by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UshaObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (isHost && hasCameraPermission) {
            CameraPreviewSurface(
                useFrontCamera = true,
                modifier = Modifier.fillMaxSize()
            ) {
                LiveBackdropFallback()
            }
        } else {
            LiveBackdropFallback()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent, Color.Black.copy(alpha = 0.9f))
                    )
                )
        )

        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            CreatorAvatar(
                displayName = room.hostName,
                avatarUrl = room.hostAvatarUrl,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(room.hostName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (room.hostBlueVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBlueBadge(isVerified = true, size = 15.dp)
                    }
                }
                Text(room.title, style = MaterialTheme.typography.labelSmall, color = UshaLavender)
            }
            Surface(shape = RoundedCornerShape(999.dp), color = UshaLiveCrimson) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${room.viewerCount}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isHost) {
                Button(
                    onClick = onEndLive,
                    colors = ButtonDefaults.buttonColors(containerColor = UshaLiveCrimson),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("end_live_button")
                ) {
                    Text(stringResource(R.string.end_live), style = MaterialTheme.typography.labelSmall)
                }
            } else {
                IconButton(
                    onClick = onLeave,
                    modifier = Modifier.testTag("leave_live_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Leave live", tint = Color.White)
                }
            }
        }

        // Live Chat Bottom Area
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                            Text(
                                text = "${msg.senderName}: ",
                                style = MaterialTheme.typography.labelLarge,
                                color = UshaLavender
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = chatDraft,
                    onValueChange = { chatDraft = it.take(240) },
                    placeholder = { Text("Say something to the live chat...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_chat_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (chatDraft.isNotBlank()) {
                            onSendMessage(chatDraft)
                            chatDraft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(UshaPurpleDeep, UshaMagenta)))
                        .testTag("send_live_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send live message", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LiveBackdropFallback() {
    Image(
        painter = painterResource(id = R.drawable.img_studio_banner_1796953716728),
        contentDescription = "USHA Live stage",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}
