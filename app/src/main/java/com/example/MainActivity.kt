package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.LocalSoundEngine
import com.example.audio.SoundEngine
import com.example.data.AppRegistryRepository
import com.example.data.PreferencesRepository
import com.example.data.SystemStatusRepository
import com.example.ui.LauncherApp
import com.example.ui.LauncherViewModel
import com.example.ui.theme.StillTheme

class MainActivity : ComponentActivity() {

    private lateinit var soundEngine: SoundEngine

    private val viewModel: LauncherViewModel by viewModels {
        val appContext = applicationContext
        LauncherViewModel.Factory(
            appRegistry = AppRegistryRepository(appContext),
            preferencesRepo = PreferencesRepository(appContext),
            systemStatusRepo = SystemStatusRepository(appContext),
        )
    }

    private val defaultLauncherRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultLauncherStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        soundEngine = SoundEngine(applicationContext)

        val lightBarColor = Color.parseColor("#F3F3F0")
        val darkBarColor = Color.parseColor("#101012")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(lightBarColor, lightBarColor),
            navigationBarStyle = SystemBarStyle.light(lightBarColor, lightBarColor),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.settings.soundEffectsEnabled) {
                soundEngine.enabled = state.settings.soundEffectsEnabled
            }

            LaunchedEffect(state.settings.darkMode) {
                if (state.settings.darkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(darkBarColor),
                        navigationBarStyle = SystemBarStyle.dark(darkBarColor),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(lightBarColor, lightBarColor),
                        navigationBarStyle = SystemBarStyle.light(lightBarColor, lightBarColor),
                    )
                }
            }

            CompositionLocalProvider(LocalSoundEngine provides soundEngine) {
                StillTheme(darkMode = state.settings.darkMode) {
                    LauncherApp(
                        state = state,
                        viewModel = viewModel,
                        onRequestDefaultLauncher = {
                            runCatching {
                                defaultLauncherRequest.launch(viewModel.createDefaultLauncherIntent())
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDefaultLauncherStatus()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::soundEngine.isInitialized) {
            soundEngine.release()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.dismissOverlay()
            viewModel.exitReorderMode()
            viewModel.closeDrawer()
        }
    }
}
