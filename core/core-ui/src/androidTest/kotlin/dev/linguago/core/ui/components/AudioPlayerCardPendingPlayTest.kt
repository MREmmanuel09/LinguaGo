package dev.linguago.core.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Encolado de Play mientras el motor de voz carga. */
@RunWith(AndroidJUnit4::class)
class AudioPlayerCardPendingPlayTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pulsar_play_mientras_carga_reproduce_al_quedar_listo() {
        val loading = mutableStateOf(true)
        var plays = 0

        compose.setContent {
            LinguaTheme {
                AudioPlayerCard(
                    title = "Hello",
                    playing = false,
                    enabled = false,
                    onPlay = { plays += 1 },
                    loading = loading.value,
                )
            }
        }

        compose
            .onNodeWithContentDescription("Preparando voz, se reproducirá al estar lista")
            .assertIsDisplayed()
            .performClick()

        compose.runOnIdle { assertEquals(0, plays) }

        loading.value = false

        compose.runOnIdle { assertEquals(1, plays) }
    }
}
