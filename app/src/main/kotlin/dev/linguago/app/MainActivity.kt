package dev.linguago.app

import android.os.Bundle
import android.os.StrictMode
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import dev.linguago.core.domain.model.ThemeMode
import dev.linguago.core.ui.feedback.FeedbackSettings
import dev.linguago.core.ui.feedback.LocalFeedbackSettings
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.LinguaTokens

/**
 * Única Activity del sistema: toda la navegación es Compose (RFC §2.1).
 * [StartupViewModel] reconcilia el curso activo con el contenido de esta
 * variante antes de decidir el destino inicial (onboarding/home, ADR-083) y
 * entrega el tema y las preferencias sensoriales del primer frame. La
 * composición espera la primera lectura completa (B-07): así el `NavHost` no
 * se reinicia con el valor por defecto al rotar dentro de una lección. En
 * debug activa StrictMode (detectDiskReads + penaltyLog) para vigilar el hilo
 * principal (ADR-020).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy
                    .Builder()
                    .detectDiskReads()
                    .penaltyLog()
                    .build(),
            )
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val startupViewModel: StartupViewModel = hiltViewModel()
            val loaded by startupViewModel.uiState.collectAsState()
            val startup = loaded

            // Sin la primera lectura ni la reconciliación no se monta el
            // NavHost: evitamos el flash de Onboarding y el reinicio de la
            // pila al rotar (B-07).
            if (startup == null) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                if (isSystemInDarkTheme()) {
                                    Color(LinguaTokens.DARK_BG_HEX)
                                } else {
                                    LinguaTokens.Bg
                                },
                            ),
                )
                return@setContent
            }
            val dark =
                when (startup.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            SideEffect {
                WindowCompat
                    .getInsetsController(this@MainActivity.window, this@MainActivity.window.decorView)
                    .apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
            }

            // Se fija el destino inicial tras la reconciliación; los cambios
            // posteriores de curso no reconstruyen el grafo de navegación.
            val startDestination =
                rememberSaveable {
                    if (startup.startCourseId == null) Routes.ONBOARDING else Routes.HOME
                }

            CompositionLocalProvider(
                LocalFeedbackSettings provides
                    FeedbackSettings(
                        soundEffectsEnabled = startup.soundEffectsEnabled,
                        hapticsEnabled = startup.hapticsEnabled,
                    ),
            ) {
                LinguaTheme(themeMode = startup.themeMode) {
                    LinguaApp(startDestination = startDestination)
                }
            }
        }
    }
}
