package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.SpiritualWisdomEngine
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.SanctuaryRepository
import com.example.model.DailyWisdom
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChantsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.SanctuaryScreen
import com.example.ui.screens.WisdomScreen
import com.example.ui.theme.SacredEarthTheme
import com.example.ui.viewmodel.SacredEarthViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_SANCTUARY = "sanctuary"
const val ROUTE_CHANTS = "chants"
const val ROUTE_WISDOM = "wisdom"
const val ROUTE_JOURNAL = "journal"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topDestinations = listOf(
    NavDestination(ROUTE_SANCTUARY, R.string.nav_sanctuary, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(ROUTE_CHANTS, R.string.nav_chants, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavDestination(ROUTE_WISDOM, R.string.nav_wisdom, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavDestination(ROUTE_JOURNAL, R.string.nav_journal, Icons.Rounded.Book, Icons.Outlined.Book),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SacredEarthTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedSacredEarthApp(
                currentUserId = user.uid,
                defaultDisplayName = user.displayName ?: "Sacred Seeker",
            )
        }
    }
}

@Composable
private fun AuthenticatedSacredEarthApp(
    currentUserId: String,
    defaultDisplayName: String,
) {
    val viewModel: SacredEarthViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SacredEarthViewModel(
                    repository = SanctuaryRepository(db),
                    wisdomEngine = SpiritualWisdomEngine(),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName,
                )
            }
        },
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val journalState by viewModel.journalState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val contemplationState by viewModel.contemplationState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val beatPulse by viewModel.beatPulse.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val deepeningEntryId by viewModel.deepeningEntryId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_SANCTUARY

    var isPlayerExpanded by remember { mutableStateOf(false) }
    var pendingContemplationPrompt by remember { mutableStateOf<String?>(null) }
    var pendingJournalWisdom by remember { mutableStateOf<DailyWisdom?>(null) }

    fun navigateToTab(route: String) {
        if (route != ROUTE_CHANTS) {
            isPlayerExpanded = false
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val favoriteChantIds = (profileState as? UiState.Success)?.data?.favoriteChantIds.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && !isPlayerExpanded) {
                    NavigationBar {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail && !isPlayerExpanded) {
                    NavigationRail {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_SANCTUARY,
                    ) {
                        composable(ROUTE_SANCTUARY) {
                            SanctuaryScreen(
                                profileState = profileState,
                                todaysWisdom = viewModel.todaysWisdom,
                                featuredChant = viewModel.allChants.first(),
                                allChants = viewModel.allChants,
                                onStartChant = { chant ->
                                    viewModel.selectChant(chant, autoPlay = true)
                                    isPlayerExpanded = true
                                    navigateToTab(ROUTE_CHANTS)
                                },
                                onReflectInJournal = { wisdom ->
                                    pendingJournalWisdom = wisdom
                                    navigateToTab(ROUTE_JOURNAL)
                                },
                                onDeepContemplation = { wisdom ->
                                    pendingContemplationPrompt =
                                        "Reflect deeply on '${wisdom.title}': ${wisdom.contemplationPrompt}"
                                    navigateToTab(ROUTE_WISDOM)
                                },
                                onOpenChantsLibrary = {
                                    isPlayerExpanded = false
                                    navigateToTab(ROUTE_CHANTS)
                                },
                            )
                        }

                        composable(ROUTE_CHANTS) {
                            ChantsScreen(
                                allChants = viewModel.allChants,
                                favoriteChantIds = favoriteChantIds,
                                playerState = playerState,
                                beatPulse = beatPulse,
                                isPlayerExpanded = isPlayerExpanded,
                                onOpenPlayer = { chant ->
                                    if (playerState.activeChant.id != chant.id) {
                                        viewModel.selectChant(chant, autoPlay = false)
                                    }
                                    isPlayerExpanded = true
                                },
                                onClosePlayer = { isPlayerExpanded = false },
                                onToggleFavorite = viewModel::toggleFavoriteChant,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSelectDuration = viewModel::selectDuration,
                                onToggleDrum = viewModel::toggleDrum,
                                onToggleDrone = viewModel::toggleDrone,
                                onStepVerse = viewModel::stepVerse,
                                onCompleteSession = viewModel::completeSessionNow,
                            )
                        }

                        composable(ROUTE_WISDOM) {
                            WisdomScreen(
                                todaysWisdom = viewModel.todaysWisdom,
                                allWisdoms = viewModel.allWisdoms,
                                contemplationState = contemplationState,
                                initialPromptFromHome = pendingContemplationPrompt,
                                onConsumeInitialPrompt = { pendingContemplationPrompt = null },
                                onAskContemplation = viewModel::askDeepContemplation,
                                onResetContemplation = viewModel::resetContemplation,
                                onSaveContemplationToJournal = viewModel::saveContemplationToJournal,
                                onReflectWisdomInJournal = { wisdom ->
                                    pendingJournalWisdom = wisdom
                                    navigateToTab(ROUTE_JOURNAL)
                                },
                            )
                        }

                        composable(ROUTE_JOURNAL) {
                            JournalScreen(
                                profileState = profileState,
                                journalState = journalState,
                                logsState = logsState,
                                deepeningEntryId = deepeningEntryId,
                                prefilledWisdom = pendingJournalWisdom,
                                onConsumePrefilledWisdom = { pendingJournalWisdom = null },
                                onSaveEntry = { entryId, title, body, direction, prompt, onSaved ->
                                    viewModel.saveJournalEntry(
                                        entryId = entryId,
                                        title = title,
                                        reflectionText = body,
                                        direction = direction,
                                        wisdomPrompt = prompt,
                                        onSaved = onSaved,
                                    )
                                },
                                onDeleteEntry = viewModel::deleteJournalEntry,
                                onDeepenEntry = viewModel::deepenJournalEntryWithAi,
                                onUpdateProfileFocus = viewModel::updateProfileFocus,
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
