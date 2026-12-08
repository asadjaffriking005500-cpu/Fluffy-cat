package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.FirestoreGameStorage
import com.example.data.GameRepository
import com.example.data.LocalGuestStorage
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SagaMapScreen
import com.example.ui.screens.performSignOut
import com.example.ui.theme.FluffyCatsCandyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FluffyCatsCandyTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            val displayName = user.displayName ?: "Fluffy Player"
            key(uid) {
                GameSessionHost(
                    sessionKey = uid,
                    isGuestMode = false,
                    defaultDisplayName = displayName,
                    onExitSession = {}
                )
            }
        }
        isGuestMode -> {
            key("guest") {
                GameSessionHost(
                    sessionKey = "guest",
                    isGuestMode = true,
                    defaultDisplayName = "Guest Cat",
                    onExitSession = { isGuestMode = false }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onGuestPlay = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun GameSessionHost(
    sessionKey: String,
    isGuestMode: Boolean,
    defaultDisplayName: String,
    onExitSession: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val storage = if (isGuestMode) {
                    LocalGuestStorage(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FirestoreGameStorage(GameRepository(db), sessionKey, defaultDisplayName)
                }
                MainViewModel(storage)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val levelsState by viewModel.levelsState.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val boosterPrompt by viewModel.boosterPrompt.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val navController = rememberNavController()
    val profile = (profileState as? UiState.Success)?.data
        ?: PlayerProfile(userId = sessionKey, displayName = defaultDisplayName)

    val handleExitOrSignOut: () -> Unit = {
        viewModel.clearActiveGame()
        if (isGuestMode) {
            onExitSession()
        } else {
            performSignOut(credentialManager, scope)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = "saga_map"
            ) {
                composable("saga_map") {
                    SagaMapScreen(
                        profileState = profileState,
                        levelsState = levelsState,
                        isGuestMode = isGuestMode,
                        onPlayLevel = { levelNum ->
                            viewModel.startLevel(levelNum)
                            navController.navigate("game/$levelNum")
                        },
                        onToggleSound = viewModel::toggleSound,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onBuyBooster = viewModel::buyBooster,
                        onSignOut = handleExitOrSignOut
                    )
                }

                composable(
                    route = "game/{levelNumber}",
                    arguments = listOf(navArgument("levelNumber") { type = NavType.IntType })
                ) { backStackEntry ->
                    val levelNum = backStackEntry.arguments?.getInt("levelNumber") ?: 1
                    LaunchedEffect(levelNum) {
                        if (gameState == null || gameState?.config?.levelNumber != levelNum) {
                            viewModel.startLevel(levelNum)
                        }
                    }

                    val activeGame = gameState
                    if (activeGame != null) {
                        GameScreen(
                            state = activeGame,
                            profile = profile,
                            isGuestMode = isGuestMode,
                            boosterPrompt = boosterPrompt,
                            onTileTap = viewModel::onTileTapped,
                            onTileSwipe = viewModel::onTileSwiped,
                            onBoosterSelected = viewModel::onBoosterSelected,
                            onCancelBooster = viewModel::cancelActiveBooster,
                            onDismissBoosterPrompt = viewModel::dismissBoosterPrompt,
                            onPause = { viewModel.setPaused(true) },
                            onResume = { viewModel.setPaused(false) },
                            onRestart = { viewModel.startLevel(levelNum) },
                            onNextLevel = { nextLevel ->
                                viewModel.startLevel(nextLevel)
                                navController.navigate("game/$nextLevel") {
                                    popUpTo("saga_map")
                                }
                            },
                            onExitToMap = {
                                viewModel.clearActiveGame()
                                navController.popBackStack("saga_map", inclusive = false)
                            },
                            onToggleSound = viewModel::toggleSound,
                            onToggleHaptics = viewModel::toggleHaptics,
                            onBuyBooster = viewModel::buyBooster,
                            onSignOut = handleExitOrSignOut
                        )
                    }
                }
            }
        }
    }
}
