package com.example.pokervision

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pokervision.data.ProgressRepository
import com.example.pokervision.data.ThemeMode
import com.example.pokervision.data.ThemeRepository
import com.example.pokervision.ml.DetectorProvider
import com.example.pokervision.ui.CollectViewModel
import com.example.pokervision.ui.HomeViewModel
import com.example.pokervision.ui.MainViewModel
import com.example.pokervision.ui.PokerVisionApp
import com.example.pokervision.ui.ProgressViewModel
import com.example.pokervision.ui.ThemeViewModel
import com.example.pokervision.ui.TrainerViewModel
import com.example.pokervision.ui.WinnerViewModel
import com.example.pokervision.ui.theme.PokerVisionTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val progressRepository = ProgressRepository(applicationContext)
        val themeRepository = ThemeRepository(applicationContext)

        // ViewModel-ы переживают поворот экрана; детектор выбирается в DetectorProvider.
        val cameraFactory = viewModelFactory {
            initializer {
                MainViewModel(DetectorProvider.create(applicationContext))
            }
        }
        val progressFactory = viewModelFactory {
            initializer { ProgressViewModel(progressRepository) }
        }
        val trainerFactory = viewModelFactory {
            initializer { TrainerViewModel(progressRepository) }
        }
        val collectFactory = viewModelFactory {
            initializer { CollectViewModel(progressRepository) }
        }
        val winnerFactory = viewModelFactory {
            initializer { WinnerViewModel(progressRepository) }
        }
        val homeFactory = viewModelFactory {
            initializer { HomeViewModel() }
        }
        val themeFactory = viewModelFactory {
            initializer { ThemeViewModel(themeRepository) }
        }

        val cameraViewModel: MainViewModel =
            ViewModelProvider(this, cameraFactory)[MainViewModel::class.java]
        val progressViewModel: ProgressViewModel =
            ViewModelProvider(this, progressFactory)[ProgressViewModel::class.java]
        val trainerViewModel: TrainerViewModel =
            ViewModelProvider(this, trainerFactory)[TrainerViewModel::class.java]
        val collectViewModel: CollectViewModel =
            ViewModelProvider(this, collectFactory)[CollectViewModel::class.java]
        val winnerViewModel: WinnerViewModel =
            ViewModelProvider(this, winnerFactory)[WinnerViewModel::class.java]
        val homeViewModel: HomeViewModel =
            ViewModelProvider(this, homeFactory)[HomeViewModel::class.java]
        val themeViewModel: ThemeViewModel =
            ViewModelProvider(this, themeFactory)[ThemeViewModel::class.java]

        setContent {
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            PokerVisionTheme(darkTheme = darkTheme) {
                PokerVisionApp(
                    cameraViewModel = cameraViewModel,
                    progressViewModel = progressViewModel,
                    trainerViewModel = trainerViewModel,
                    collectViewModel = collectViewModel,
                    winnerViewModel = winnerViewModel,
                    homeViewModel = homeViewModel,
                    themeMode = themeMode,
                    onCycleTheme = themeViewModel::cycleTheme,
                )
            }
        }
    }
}
