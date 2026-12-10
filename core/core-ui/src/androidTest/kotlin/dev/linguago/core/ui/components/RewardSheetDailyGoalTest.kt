package dev.linguago.core.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.linguago.core.ui.theme.LinguaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Bucle de hábito del cierre: racha, meta diaria y celebración (ADR-068). */
@RunWith(AndroidJUnit4::class)
class RewardSheetDailyGoalTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun muestra_racha_y_meta_completada() {
        compose.setContent {
            LinguaTheme {
                RewardSheet(
                    xpEarned = 30,
                    percentage = 100,
                    passed = true,
                    streakDays = 3,
                    dailyXp = 70,
                    dailyXpGoal = 50,
                    onContinue = {},
                )
            }
        }

        compose.onNodeWithText("3 días de racha").assertIsDisplayed()
        compose.onNodeWithText("Meta diaria: 70 / 50 XP").assertIsDisplayed()
        compose.onNodeWithText("¡Meta diaria completada!").assertIsDisplayed()
    }

    @Test
    fun muestra_las_tarjetas_pendientes_de_repaso() {
        compose.setContent {
            LinguaTheme {
                RewardSheet(
                    xpEarned = 30,
                    percentage = 100,
                    passed = true,
                    dailyXp = 20,
                    dailyXpGoal = 50,
                    dueReviewCount = 3,
                    onContinue = {},
                )
            }
        }

        compose.onNodeWithText("Tienes 3 tarjetas listas para repasar").assertIsDisplayed()
    }

    @Test
    fun sin_alcanzar_la_meta_no_hay_celebracion() {
        compose.setContent {
            LinguaTheme {
                RewardSheet(
                    xpEarned = 20,
                    percentage = 100,
                    passed = true,
                    streakDays = 1,
                    dailyXp = 20,
                    dailyXpGoal = 50,
                    onContinue = {},
                )
            }
        }

        compose.onNodeWithText("1 día de racha").assertIsDisplayed()
        compose.onNodeWithText("Meta diaria: 20 / 50 XP").assertIsDisplayed()
        compose.onNodeWithText("¡Meta diaria completada!").assertDoesNotExist()
    }
}
