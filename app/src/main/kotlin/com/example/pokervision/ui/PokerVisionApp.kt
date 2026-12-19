package com.example.pokervision.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.pokervision.data.ThemeMode
import com.example.pokervision.ml.DetectorProvider
import com.example.pokervision.model.TrainerMode

/** Маршруты навигации приложения (строковые, без сериализации). */
object Routes {
    const val HOME = "home"
    const val CAMERA = "camera"
    const val TRAINER = "trainer"
    const val COLLECT = "collect"
    const val WINNER = "winner"
    const val REFERENCE = "reference"
    const val PROGRESS = "progress"
}

/** Корневой Composable: NavHost с Home, Камерой, тремя тренажёрами, Справочником и Прогрессом. */
@Composable
fun PokerVisionApp(
    cameraViewModel: MainViewModel,
    progressViewModel: ProgressViewModel,
    trainerViewModel: TrainerViewModel,
    collectViewModel: CollectViewModel,
    winnerViewModel: WinnerViewModel,
    homeViewModel: HomeViewModel,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onCycleTheme: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Переключение вкладок тренажёра не копит экраны: «назад» всегда ведёт к хабу/Home.
    fun openTrainerMode(mode: TrainerMode) {
        val route = when (mode) {
            TrainerMode.GUESS -> Routes.TRAINER
            TrainerMode.COLLECT -> Routes.COLLECT
            TrainerMode.WINNER -> Routes.WINNER
        }
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(Routes.TRAINER) { inclusive = false }
            launchSingleTop = true
        }
    }

    // При возврате на Home плашка фактов переключается на следующий факт.
    LaunchedEffect(currentRoute) {
        if (currentRoute == Routes.HOME) {
            homeViewModel.onHomeVisible()
        }
    }

    // Непрозрачный фон текущей темы под NavHost: при crossfade между экранами не просвечивает окно.
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(220)) +
                    slideInHorizontally(animationSpec = tween(220)) { width -> width / 16 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(160))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(160)) +
                    slideOutHorizontally(animationSpec = tween(200)) { width -> width / 16 }
            },
        ) {
            composable(Routes.HOME) {
                val stats by progressViewModel.stats.collectAsStateWithLifecycle()
                val factIndex by homeViewModel.factIndex.collectAsStateWithLifecycle()
                HomeScreen(
                    stats = stats,
                    onOpenTrainer = { navController.navigate(Routes.TRAINER) },
                    onOpenCamera = {
                        cameraViewModel.reset()
                        navController.navigate(Routes.CAMERA)
                    },
                    onOpenReference = { navController.navigate(Routes.REFERENCE) },
                    onOpenProgress = { navController.navigate(Routes.PROGRESS) },
                    themeMode = themeMode,
                    onCycleTheme = onCycleTheme,
                    factIndex = factIndex,
                    onNextFact = homeViewModel::nextFact,
                )
            }

            composable(Routes.CAMERA) {
                val uiState by cameraViewModel.uiState.collectAsStateWithLifecycle()
                MainScreen(
                    uiState = uiState,
                    detectorModeLabel = DetectorProvider.modeLabel(),
                    onPhotoCaptured = cameraViewModel::onImageCaptured,
                    onCaptureError = cameraViewModel::onCaptureError,
                    onReset = cameraViewModel::reset,
                    onAnalyzeFrame = cameraViewModel::detectLiveFrame,
                    onBack = {
                        cameraViewModel.reset()
                        navController.popBackStack()
                    },
                    onReplaceCard = cameraViewModel::replaceCard,
                    onRemoveCard = cameraViewModel::removeCard,
                )
            }

            composable(Routes.TRAINER) {
                val trainerState by trainerViewModel.uiState.collectAsStateWithLifecycle()
                val stats by progressViewModel.stats.collectAsStateWithLifecycle()
                TrainerScreen(
                    state = trainerState,
                    stats = stats,
                    onAnswer = trainerViewModel::answer,
                    onNextDeal = trainerViewModel::nextDeal,
                    onBack = { navController.popBackStack() },
                    onOpenCollect = { openTrainerMode(TrainerMode.COLLECT) },
                    onOpenWinner = { openTrainerMode(TrainerMode.WINNER) },
                )
            }

            composable(Routes.COLLECT) {
                val collectState by collectViewModel.uiState.collectAsStateWithLifecycle()
                val stats by progressViewModel.stats.collectAsStateWithLifecycle()
                CollectScreen(
                    state = collectState,
                    onStableCards = collectViewModel::onStableCards,
                    onNextTask = collectViewModel::nextTask,
                    onAnalyzeFrame = cameraViewModel::detectLiveFrame,
                    onBack = { navController.popBackStack() },
                    onOpenGuess = { openTrainerMode(TrainerMode.GUESS) },
                    stats = stats,
                    onOpenWinner = { openTrainerMode(TrainerMode.WINNER) },
                )
            }

            composable(Routes.WINNER) {
                val winnerState by winnerViewModel.uiState.collectAsStateWithLifecycle()
                val stats by progressViewModel.stats.collectAsStateWithLifecycle()
                WinnerScreen(
                    state = winnerState,
                    stats = stats,
                    onAnswer = winnerViewModel::answer,
                    onNextDeal = winnerViewModel::nextDeal,
                    onBack = { navController.popBackStack() },
                    onOpenGuess = { openTrainerMode(TrainerMode.GUESS) },
                    onOpenCollect = { openTrainerMode(TrainerMode.COLLECT) },
                )
            }

            composable(Routes.REFERENCE) {
                val stats by progressViewModel.stats.collectAsStateWithLifecycle()
                ReferenceScreen(
                    onBack = { navController.popBackStack() },
                    stats = stats,
                )
            }

            composable(Routes.PROGRESS) {
                val stats by progressViewModel.stats.collectAsStateWithLifecycle()
                ProgressScreen(
                    stats = stats,
                    onBack = { navController.popBackStack() },
                    onReset = progressViewModel::reset,
                    onOpenTrainer = { navController.navigate(Routes.TRAINER) },
                )
            }
        }
    }
}
