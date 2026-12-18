package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.UshaAiRepository
import com.example.data.UshaRepository
import com.example.data.signOut
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.LiveScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.StudioMode
import com.example.ui.theme.UshaLavender
import com.example.ui.theme.UshaMuted
import com.example.ui.theme.UshaObsidian
import com.example.ui.theme.UshaPurple
import com.example.ui.theme.UshaPurpleDeep
import com.example.ui.theme.UshaSurface
import com.example.ui.theme.UshaTheme
import com.example.viewmodel.UshaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class UshaTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FEED(R.string.nav_feed, Icons.Rounded.Home, Icons.Outlined.Home),
    REELS(R.string.nav_reels, Icons.Rounded.Movie, Icons.Outlined.Movie),
    STUDIO(R.string.nav_studio, Icons.Rounded.AddBox, Icons.Outlined.AddBox),
    LIVE(R.string.nav_live, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
    CONNECT(R.string.nav_connect, Icons.Rounded.Forum, Icons.Outlined.Forum),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(UshaObsidian.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(UshaSurface.toArgb())
        )

        setContent {
            UshaTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            UshaMainShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun UshaMainShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: UshaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                UshaViewModel(
                    repository = UshaRepository(db),
                    aiRepository = UshaAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    var selectedTab by remember { mutableStateOf(UshaTab.FEED) }
    var studioMode by remember { mutableStateOf(StudioMode.PHOTO) }
    var connectAiMode by remember { mutableStateOf(true) }

    if (selectedTab != UshaTab.FEED) {
        BackHandler { selectedTab = UshaTab.FEED }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val postsState by viewModel.posts.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val activeCommentsPost by viewModel.activeCommentsPost.collectAsStateWithLifecycle()
    val activePostComments by viewModel.activePostComments.collectAsStateWithLifecycle()
    val storiesState by viewModel.stories.collectAsStateWithLifecycle()
    val activeStory by viewModel.activeStory.collectAsStateWithLifecycle()
    val liveRoomsState by viewModel.liveRooms.collectAsStateWithLifecycle()
    val activeLiveRoom by viewModel.activeLiveRoom.collectAsStateWithLifecycle()
    val activeLiveMessages by viewModel.activeLiveMessages.collectAsStateWithLifecycle()
    val chatsState by viewModel.chats.collectAsStateWithLifecycle()
    val callHistoryState by viewModel.callHistory.collectAsStateWithLifecycle()
    val activeChatThread by viewModel.activeChatThread.collectAsStateWithLifecycle()
    val activeChatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val activeCallSession by viewModel.activeCallSession.collectAsStateWithLifecycle()
    val callElapsedSeconds by viewModel.callElapsedSeconds.collectAsStateWithLifecycle()
    val aiMessagesState by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiStreamState by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val studioIdeaState by viewModel.studioIdeaState.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(UshaObsidian)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = UshaObsidian,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = UshaSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        UshaTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = UshaLavender,
                                    indicatorColor = UshaPurpleDeep,
                                    unselectedIconColor = UshaMuted,
                                    unselectedTextColor = UshaMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = UshaSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        UshaTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = UshaLavender,
                                    indicatorColor = UshaPurpleDeep,
                                    unselectedIconColor = UshaMuted,
                                    unselectedTextColor = UshaMuted
                                ),
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        UshaTab.FEED -> FeedScreen(
                            currentUserId = currentUserId,
                            postsState = postsState,
                            storiesState = storiesState,
                            profilesState = publicProfilesState,
                            followingIds = followingIds,
                            likedPostIds = likedPostIds,
                            activeStory = activeStory,
                            activeCommentsPost = activeCommentsPost,
                            activeComments = activePostComments,
                            onToggleLike = viewModel::toggleLike,
                            onOpenComments = viewModel::openComments,
                            onCloseComments = viewModel::closeComments,
                            onSubmitComment = viewModel::submitComment,
                            onOpenStory = viewModel::openStory,
                            onCloseStory = viewModel::closeStory,
                            onCreateStoryClick = {
                                studioMode = StudioMode.STORY
                                selectedTab = UshaTab.STUDIO
                            },
                            onOpenStudioClick = {
                                studioMode = StudioMode.PHOTO
                                selectedTab = UshaTab.STUDIO
                            },
                            onOpenAiClick = {
                                connectAiMode = true
                                selectedTab = UshaTab.CONNECT
                            },
                            onToggleFollow = viewModel::toggleFollow,
                            onMessageCreator = { creator ->
                                connectAiMode = false
                                selectedTab = UshaTab.CONNECT
                                viewModel.openChatWithCreator(creator)
                            }
                        )
                        UshaTab.REELS -> ReelsScreen(
                            postsState = postsState,
                            likedPostIds = likedPostIds,
                            onToggleLike = viewModel::toggleLike,
                            onOpenComments = viewModel::openComments,
                            onCreateReelClick = {
                                studioMode = StudioMode.REEL
                                selectedTab = UshaTab.STUDIO
                            }
                        )
                        UshaTab.STUDIO -> CreatorStudioScreen(
                            initialMode = studioMode,
                            studioIdeaState = studioIdeaState,
                            onGenerateIdea = viewModel::generateStudioBlueprint,
                            onClearIdea = viewModel::clearStudioIdea,
                            onPublishPost = { mediaType, caption, uri, assetKey, category, duration, done ->
                                viewModel.publishPost(mediaType, caption, uri, assetKey, category, duration) {
                                    done()
                                    selectedTab = if (mediaType.name == "REEL") UshaTab.REELS else UshaTab.FEED
                                }
                            },
                            onPublishStory = { caption, uri, assetKey, accent, done ->
                                viewModel.publishStory(caption, uri, assetKey, accent) {
                                    done()
                                    selectedTab = UshaTab.FEED
                                }
                            }
                        )
                        UshaTab.LIVE -> LiveScreen(
                            currentUserId = currentUserId,
                            liveRoomsState = liveRoomsState,
                            activeLiveRoom = activeLiveRoom,
                            activeLiveMessages = activeLiveMessages,
                            onStartLive = viewModel::startLiveBroadcast,
                            onJoinLive = { room -> viewModel.openLiveRoom(room, incrementViewer = true) },
                            onLeaveLive = viewModel::leaveLiveRoom,
                            onEndLive = viewModel::endLiveBroadcast,
                            onSendLiveMessage = viewModel::sendLiveMessage
                        )
                        UshaTab.CONNECT -> ConnectScreen(
                            currentUserId = currentUserId,
                            initialAiMode = connectAiMode,
                            aiMessagesState = aiMessagesState,
                            aiStreamState = aiStreamState,
                            chatsState = chatsState,
                            profilesState = publicProfilesState,
                            callHistoryState = callHistoryState,
                            activeChatThread = activeChatThread,
                            activeChatMessages = activeChatMessages,
                            activeCallSession = activeCallSession,
                            callElapsedSeconds = callElapsedSeconds,
                            onAskAi = viewModel::askUshaAi,
                            onOpenChatWithCreator = viewModel::openChatWithCreator,
                            onOpenChatThread = viewModel::openChatThread,
                            onCloseChatThread = viewModel::closeChatThread,
                            onSendChatMessage = viewModel::sendChatMessage,
                            onStartCall = viewModel::startCall,
                            onEndCall = viewModel::endActiveCall
                        )
                        UshaTab.PROFILE -> ProfileScreen(
                            currentUserId = currentUserId,
                            myProfileState = myProfileState,
                            postsState = postsState,
                            onUpdateProfile = viewModel::updateProfile,
                            onSignOutClick = {
                                signOut(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}
