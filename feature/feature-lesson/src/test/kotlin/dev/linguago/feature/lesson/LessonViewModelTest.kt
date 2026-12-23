package dev.linguago.feature.lesson

import androidx.lifecycle.SavedStateHandle
import dev.linguago.core.audio.EngineReadiness
import dev.linguago.core.audio.RecordingMode
import dev.linguago.core.audio.SpeechCaptureUpdate
import dev.linguago.core.audio.SttEngine
import dev.linguago.core.audio.TranscriptionResult
import dev.linguago.core.audio.TtsEngine
import dev.linguago.core.audio.WordPronunciationPlayer
import dev.linguago.core.audio.WordPronunciationRequest
import dev.linguago.core.common.LinguaError
import dev.linguago.core.common.Result
import dev.linguago.core.content.JapaneseReadingsRepository
import dev.linguago.core.content.LexiconRepository
import dev.linguago.core.domain.coursepack.CoursePackManifest
import dev.linguago.core.domain.coursepack.CoursePackRepository
import dev.linguago.core.domain.hearts.HEARTS_MAX
import dev.linguago.core.domain.hearts.HeartsState
import dev.linguago.core.domain.lexicon.JapaneseReadings
import dev.linguago.core.domain.lexicon.JapaneseReadingsFile
import dev.linguago.core.domain.lexicon.LexSense
import dev.linguago.core.domain.lexicon.LexiconEntry
import dev.linguago.core.domain.lexicon.LexiconIndex
import dev.linguago.core.domain.lexicon.WordForm
import dev.linguago.core.domain.logic.ExerciseGrader
import dev.linguago.core.domain.logic.ReviewRating
import dev.linguago.core.domain.model.Course
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.DailyActivity
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.ExerciseId
import dev.linguago.core.domain.model.GlossaryEntry
import dev.linguago.core.domain.model.GrammarPoint
import dev.linguago.core.domain.model.Language
import dev.linguago.core.domain.model.Lesson
import dev.linguago.core.domain.model.LessonId
import dev.linguago.core.domain.model.LessonProgress
import dev.linguago.core.domain.model.LessonSession
import dev.linguago.core.domain.model.StreakState
import dev.linguago.core.domain.model.SyncSnapshot
import dev.linguago.core.domain.model.WordProgress
import dev.linguago.core.domain.reading.GuidedReadingExercise
import dev.linguago.core.domain.repository.HeartsRepository
import dev.linguago.core.domain.repository.ProgressRepository
import dev.linguago.core.domain.repository.ReviewRepository
import dev.linguago.core.domain.usecase.AnswerOutcome
import dev.linguago.core.domain.usecase.CompleteLessonUseCase
import dev.linguago.core.domain.usecase.ConsumeHeartUseCase
import dev.linguago.core.domain.usecase.ExerciseAnswer
import dev.linguago.core.domain.usecase.ObserveHeartsUseCase
import dev.linguago.core.domain.usecase.RecoverHeartUseCase
import dev.linguago.core.domain.usecase.RegisterAnswerUseCase
import dev.linguago.core.domain.usecase.StartLessonUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

/**
 * Reglas de sesión con fakes en memoria: segunda oportunidad de voz y
 * recuperación de corazones por racha.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `el primer fallo de voz no cuesta corazon ni racha`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = twoVoiceLesson(), hearts = hearts, stt = stt)

        // Un acierto previo deja la racha en 1.
        stt.transcript = "the cat is here"
        viewModel.transcribeSpoken()
        assertEquals(1, viewModel.uiState.value.combo)
        viewModel.advance()

        stt.transcript = "good"
        viewModel.transcribeSpoken()

        val state = viewModel.uiState.value
        assertEquals(5, state.hearts)
        assertEquals(1, state.combo)
        assertTrue(state.result.mistakes.isEmpty())
        assertTrue(state.feedback?.voiceSecondChance == true)
        assertTrue(state.feedback?.retryAvailable == true)
    }

    @Test
    fun `el segundo fallo de voz aplica la penalizacion estandar`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = twoVoiceLesson(), hearts = hearts, stt = stt)
        stt.transcript = "good"
        viewModel.transcribeSpoken()
        viewModel.retry()

        viewModel.transcribeSpoken()

        val state = viewModel.uiState.value
        assertEquals(4, state.hearts)
        assertEquals(0, state.combo)
        assertEquals(1, state.result.mistakes.size)
        assertFalse(state.feedback?.voiceSecondChance == true)
    }

    @Test
    fun `cuatro aciertos seguidos recuperan un corazon`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val targets = listOf("one cat", "two cats", "three cats", "four cats")
        val viewModel =
            viewModel(
                lesson =
                    lessonWith(
                        *targets
                            .mapIndexed { index, target -> speakRepeat("e$index", target) }
                            .toTypedArray(),
                    ),
                hearts = hearts,
                stt = stt,
            )

        targets.dropLast(1).forEach { target ->
            stt.transcript = target
            viewModel.transcribeSpoken()
            viewModel.advance()
        }
        stt.transcript = targets.last()
        viewModel.transcribeSpoken()

        val state = viewModel.uiState.value
        assertEquals(4, state.combo)
        assertEquals(6, state.hearts)
        assertEquals(1, state.heartRecoveredPulse)
    }

    @Test
    fun `con errores la revision de mistakes es obligatoria`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "good morning")), hearts = hearts, stt = stt)
        stt.transcript = "good"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        viewModel.advance()

        val state = viewModel.uiState.value
        assertTrue(state.result.showMistakeReview)
        assertFalse(state.result.finished)

        // La X de salida cancela, no cierra con resultados.
        viewModel.cancelMistakeReview()
        assertTrue(viewModel.uiState.value.result.lessonCancelled)
        assertFalse(viewModel.uiState.value.result.finished)
    }

    @Test
    fun `una leccion por debajo del setenta por ciento no se completa`() {
        val hearts = FakeHearts(initial = 10)
        val stt = FakeSttEngine()
        val complete = CompleteLessonFake()
        val viewModel =
            viewModel(
                lesson = lessonWith(speakRepeat("e1", "one"), speakRepeat("e2", "two")),
                hearts = hearts,
                stt = stt,
                complete = complete,
            )

        // Falla ambos ejercicios en la ronda inicial.
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        viewModel.advance()
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        viewModel.advance()
        assertTrue(viewModel.uiState.value.result.showMistakeReview)

        // Corrige los dos en la revisión: 0 aciertos + 2 corregidos = 50 %.
        viewModel.retryMistakes()
        stt.transcript = "one"
        viewModel.transcribeSpoken()
        viewModel.advance()
        stt.transcript = "two"
        viewModel.transcribeSpoken()
        viewModel.advance()

        val state = viewModel.uiState.value
        assertTrue(state.result.finished)
        assertFalse(state.result.passed)
        assertEquals(0, complete.calls)
    }

    @Test
    fun `la revision re-encola el fallo, muestra el acierto y congela corazones`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "good morning")), hearts = hearts, stt = stt)

        // Falla los dos intentos de la ronda inicial y entra a la revisión.
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        assertEquals(4, viewModel.uiState.value.hearts)
        viewModel.advance()
        viewModel.retryMistakes()

        // Vuelve a fallar en la revisión: se re-encola y no se cobra corazón.
        viewModel.transcribeSpoken()

        val afterFail = viewModel.uiState.value
        assertEquals(2, afterFail.exercises.size)
        assertEquals(4, afterFail.hearts)
        assertNotNull(afterFail.feedback)

        // El ítem re-encolado se acierta: feedback verde visible y corazones iguales.
        viewModel.advance()
        stt.transcript = "good morning"
        viewModel.transcribeSpoken()

        val afterCorrect = viewModel.uiState.value
        assertNotNull(afterCorrect.feedback)
        assertTrue(afterCorrect.feedback?.isCorrect == true)
        assertEquals(4, afterCorrect.hearts)
    }

    @Test
    fun `una leccion aprobada si se completa`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val complete = CompleteLessonFake()
        val viewModel =
            viewModel(
                lesson = lessonWith(speakRepeat("e1", "one"), speakRepeat("e2", "two")),
                hearts = hearts,
                stt = stt,
                complete = complete,
            )

        stt.transcript = "one"
        viewModel.transcribeSpoken()
        viewModel.advance()
        stt.transcript = "two"
        viewModel.transcribeSpoken()
        viewModel.advance()

        val state = viewModel.uiState.value
        assertTrue(state.result.finished)
        assertTrue(state.result.passed)
        assertEquals(1, complete.calls)
    }

    @Test
    fun `un par incorrecto cuesta un corazon y conserva los aciertos`() =
        runTest(dispatcher) {
            val hearts = FakeHearts(initial = 5)
            val stt = FakeSttEngine()
            val viewModel =
                viewModel(
                    lesson =
                        lessonWith(
                            speakRepeat("e1", "one"),
                            matchPairs("m1", listOf("a" to "1", "b" to "2", "c" to "3")),
                        ),
                    hearts = hearts,
                    stt = stt,
                )
            stt.transcript = "one"
            viewModel.transcribeSpoken()
            assertEquals(1, viewModel.uiState.value.combo)
            viewModel.advance()

            viewModel.selectLeft(0)
            viewModel.selectRight(0)
            assertEquals(mapOf(0 to 0), viewModel.uiState.value.pairs.matched)

            viewModel.selectLeft(2)
            viewModel.selectRight(1)

            assertEquals(4, viewModel.uiState.value.hearts)
            assertEquals(0, viewModel.uiState.value.combo)
            assertEquals(mapOf(0 to 0), viewModel.uiState.value.pairs.matched)
            assertNotNull(viewModel.uiState.value.pairs.wrongPair)

            advanceUntilIdle()

            assertNull(viewModel.uiState.value.pairs.wrongPair)
            assertNull(viewModel.uiState.value.pairs.selectedLeft)
            assertNull(viewModel.uiState.value.pairs.selectedRight)
        }

    @Test
    fun `el cierre expone racha y xp diaria reales`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val progress =
            FakeProgressRepository(
                streak =
                    StreakState(
                        current = 3,
                        longest = 5,
                        lastDate = LocalDate(2026, 12, 9),
                        totalXp = 120,
                    ),
                daily =
                    listOf(
                        DailyActivity(epochDay = 1, xpEarned = 40, lessonsCompleted = 0, reviewsCompleted = 0),
                        DailyActivity(epochDay = 2, xpEarned = 70, lessonsCompleted = 1, reviewsCompleted = 0),
                    ),
            )
        val viewModel =
            viewModel(
                lesson = lessonWith(speakRepeat("e1", "one")),
                hearts = hearts,
                stt = stt,
                progress = progress,
            )

        stt.transcript = "one"
        viewModel.transcribeSpoken()
        viewModel.advance()

        val state = viewModel.uiState.value
        assertTrue(state.result.finished)
        assertEquals(3, state.result.streakDays)
        assertEquals(70, state.result.dailyXp)
    }

    private fun matchPairs(
        id: String,
        pairs: List<Pair<String, String>>,
    ): Exercise.MatchPairs =
        Exercise.MatchPairs(
            id = ExerciseId(id),
            pairs = pairs.map { (left, right) -> Exercise.MatchPair(left = left, right = right) },
        )

    @Test
    fun `reproducir durante la escucha detiene el microfono`() =
        runTest(dispatcher) {
            val hearts = FakeHearts(initial = 5)
            val stt = FakeSttEngine().apply { gate = CompletableDeferred() }
            val tts = FakeTtsEngine()
            val viewModel =
                viewModel(
                    lesson = lessonWith(speakRepeat("e1", "one")),
                    hearts = hearts,
                    stt = stt,
                    tts = tts,
                )

            viewModel.transcribeSpoken()
            assertTrue(viewModel.uiState.value.speech.listening)

            viewModel.playAudio()

            assertFalse(viewModel.uiState.value.speech.listening)
            assertEquals(1, tts.speakCalls)
            stt.gate?.complete(Unit)
        }

    @Test
    fun `la captura corta el tts antes de abrir el microfono`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val tts = FakeTtsEngine()
        val viewModel =
            viewModel(
                lesson = lessonWith(speakRepeat("e1", "one"), freeSpeaking("e2")),
                hearts = hearts,
                stt = stt,
                tts = tts,
            )

        stt.transcript = "one"
        viewModel.transcribeSpoken()
        assertEquals(1, tts.stopCalls)

        viewModel.advance()
        viewModel.startFreeSpeaking()
        assertEquals(2, tts.stopCalls)
    }

    @Test
    fun `tras reintentar produccion oral se puede comprobar`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(freeSpeaking("e1")), hearts = hearts, stt = stt)

        viewModel.updateFreeSpeakingText("Last year I changed jobs because I wanted to learn and grow more")
        viewModel.submitWrittenFreeSpeaking()
        viewModel.rateFreeSpeaking(0, 2)
        viewModel.rateFreeSpeaking(1, 1)
        viewModel.rateFreeSpeaking(2, 1)
        assertTrue(viewModel.uiState.value.canSubmitFreeSpeaking)

        viewModel.retryFreeSpeaking()
        assertFalse(viewModel.uiState.value.canSubmitFreeSpeaking)

        viewModel.updateFreeSpeakingText("Another answer with enough words to be graded fairly by the engine")
        viewModel.submitWrittenFreeSpeaking()
        viewModel.rateFreeSpeaking(0, 2)
        viewModel.rateFreeSpeaking(1, 1)
        viewModel.rateFreeSpeaking(2, 1)
        assertTrue(viewModel.uiState.value.canSubmitFreeSpeaking)
        viewModel.submitFreeSpeaking()
        assertNotNull(viewModel.uiState.value.feedback)
    }

    @Test
    fun `el modo escrito aprueba con metricas minimas`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(freeSpeaking("e1")), hearts = hearts, stt = stt)

        viewModel.setFreeSpeakingInput(FreeSpeakingInput.Written)
        assertEquals(FreeSpeakingInput.Written, viewModel.uiState.value.freeSpeaking.inputMode)

        viewModel.updateFreeSpeakingText("I changed my routine and slept a lot")
        viewModel.submitWrittenFreeSpeaking()
        viewModel.rateFreeSpeaking(0, 2)
        viewModel.rateFreeSpeaking(1, 1)
        viewModel.rateFreeSpeaking(2, 1)

        val heartsBefore = viewModel.uiState.value.hearts
        viewModel.submitFreeSpeaking()

        val state = viewModel.uiState.value
        assertTrue(state.feedback?.isCorrect == true)
        assertEquals(heartsBefore, state.hearts)
        assertNotNull(state.feedback?.softSuccess)
    }

    @Test
    fun `la regeneracion externa no altera los corazones de la sesion`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "one")), hearts = hearts, stt = stt)

        // El repositorio regenera vidas en segundo plano.
        hearts.state.value = hearts.state.value.copy(hearts = 8)
        assertEquals(5, viewModel.uiState.value.hearts)

        // Un fallo real baja exactamente una vida, no salta al valor del repo.
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()

        assertEquals(4, viewModel.uiState.value.hearts)
    }

    @Test
    fun `aciertos mas errores u omisiones suman el total de la leccion`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel =
            viewModel(
                lesson =
                    lessonWith(
                        speakRepeat("e1", "one"),
                        speakRepeat("e2", "two"),
                        speakRepeat("e3", "three"),
                    ),
                hearts = hearts,
                stt = stt,
            )

        stt.transcript = "one"
        viewModel.transcribeSpoken()
        viewModel.advance()
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        viewModel.advance()
        viewModel.skipSpeech()
        viewModel.advance()

        val state = viewModel.uiState.value
        assertEquals(3, state.result.totalExercises)
        assertEquals(1, state.result.correctCount)
        assertTrue(
            LessonScoring.countsConsistent(
                totalExercises = state.result.totalExercises,
                firstTryCorrect = state.result.correctCount,
                missedOrSkipped = LessonScoring.missedOrSkipped(state.result.totalExercises, state.result.correctCount),
            ),
        )
        // Solo el fallo costó una vida; la omisión fue gratis.
        assertEquals(4, state.hearts)
    }

    @Test
    fun `la produccion oral en revision no se auto-omite y abre en escrito`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel =
            viewModel(
                lesson = lessonWith(speakRepeat("e1", "one"), freeSpeaking("e2")),
                hearts = hearts,
                stt = stt,
            )

        viewModel.skipSpeech()
        viewModel.advance()
        assertEquals(1, viewModel.uiState.value.index)

        viewModel.updateFreeSpeakingText("I liked it")
        viewModel.submitWrittenFreeSpeaking()
        viewModel.rateFreeSpeaking(0, 2)
        viewModel.rateFreeSpeaking(1, 2)
        viewModel.rateFreeSpeaking(2, 2)
        viewModel.submitFreeSpeaking()
        viewModel.advance()
        viewModel.retryMistakes()

        val state = viewModel.uiState.value
        assertEquals(0, state.index)
        assertNull(state.feedback)
        assertTrue(state.freeSpeakingWritten)
        // Solo se omitió e1: la producción oral no se auto-omite.
        assertEquals(1, state.result.skippedCount)
    }

    @Test
    fun `editar respuesta conserva el texto escrito`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(freeSpeaking("e1")), hearts = hearts, stt = stt)
        viewModel.setFreeSpeakingInput(FreeSpeakingInput.Written)
        viewModel.updateFreeSpeakingText("I changed my routine and slept a lot")
        viewModel.submitWrittenFreeSpeaking()

        viewModel.retryFreeSpeaking()

        assertEquals("I changed my routine and slept a lot", viewModel.uiState.value.freeSpeaking.writtenText)
        assertNull(viewModel.uiState.value.feedback)
        assertFalse(viewModel.uiState.value.answerLocked)
    }

    @Test
    fun `tres casi con metricas minimas aprueban sin perder corazon`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(freeSpeaking("e1")), hearts = hearts, stt = stt)
        viewModel.setFreeSpeakingInput(FreeSpeakingInput.Written)
        viewModel.updateFreeSpeakingText("I changed my routine and slept a lot")
        viewModel.submitWrittenFreeSpeaking()
        viewModel.rateFreeSpeaking(0, 1)
        viewModel.rateFreeSpeaking(1, 1)
        viewModel.rateFreeSpeaking(2, 1)

        val before = viewModel.uiState.value.hearts
        viewModel.submitFreeSpeaking()

        val state = viewModel.uiState.value
        assertTrue(state.feedback?.isCorrect == true)
        assertEquals(before, state.hearts)
    }

    @Test
    fun `salir antes conserva el repaso sin completar la leccion`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val review = FakeReviewRepository()
        val complete = CompleteLessonFake()
        val viewModel =
            viewModel(
                lesson = lessonWith(speakRepeat("e1", "one")),
                hearts = hearts,
                stt = stt,
                complete = complete,
                review = review,
            )
        stt.transcript = "one"
        viewModel.transcribeSpoken()

        var left = false
        viewModel.leaveEarly { left = true }

        assertEquals(1, review.collectCalls)
        assertEquals(0, complete.calls)
        assertTrue(left)
    }

    @Test
    fun `el ultimo par se completa solo tras la pausa`() =
        runTest(dispatcher) {
            val hearts = FakeHearts(initial = 5)
            val stt = FakeSttEngine()
            val viewModel =
                viewModel(
                    lesson = lessonWith(matchPairs("m1", listOf("a" to "1", "b" to "2", "c" to "3"))),
                    hearts = hearts,
                    stt = stt,
                )

            viewModel.selectLeft(0)
            viewModel.selectRight(0)
            viewModel.selectLeft(1)
            viewModel.selectRight(1)
            assertEquals(2, viewModel.uiState.value.pairs.matched.size)

            advanceTimeBy(350)

            assertEquals(3, viewModel.uiState.value.pairs.matched.size)
        }

    @Test
    fun `completar todos los pares muestra el feedback verde tras la pausa`() =
        runTest(dispatcher) {
            val hearts = FakeHearts(initial = 5)
            val stt = FakeSttEngine()
            val viewModel =
                viewModel(
                    lesson = lessonWith(matchPairs("m1", listOf("a" to "1", "b" to "2", "c" to "3"))),
                    hearts = hearts,
                    stt = stt,
                )

            viewModel.selectLeft(0)
            viewModel.selectRight(0)
            viewModel.selectLeft(1)
            viewModel.selectRight(1)
            viewModel.selectLeft(2)
            viewModel.selectRight(2)

            // Los tres pares quedan en verde antes del sheet.
            assertEquals(3, viewModel.uiState.value.pairs.matched.size)
            assertNull(viewModel.uiState.value.feedback)

            advanceTimeBy(450)

            val state = viewModel.uiState.value
            assertNotNull(state.feedback)
            assertTrue(state.feedback?.isCorrect == true)
        }

    @Test
    fun `la revision no re-encola dos veces el mismo ejercicio`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "good morning")), hearts = hearts, stt = stt)
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        viewModel.advance()
        viewModel.retryMistakes()

        // Primer fallo en la revisión: se re-encola una vez.
        viewModel.transcribeSpoken()
        assertEquals(2, viewModel.uiState.value.exercises.size)
        viewModel.advance()

        // Segundo fallo en la copia re-encolada: ya no hay bucle, se puede cerrar.
        viewModel.transcribeSpoken()
        assertEquals(2, viewModel.uiState.value.exercises.size)
        viewModel.advance()
        assertTrue(viewModel.uiState.value.result.finished)
    }

    @Test
    fun `no puedo hablar ahora omite sin quitar vidas y silencia la voz`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel =
            viewModel(
                lesson =
                    lessonWith(
                        speakRepeat("e1", "one"),
                        speakRepeat("e2", "two"),
                        multipleChoice("e3"),
                    ),
                hearts = hearts,
                stt = stt,
            )

        viewModel.skipSpeech()

        assertEquals(5, viewModel.uiState.value.hearts)
        assertEquals(0, viewModel.uiState.value.combo)
        assertTrue(viewModel.uiState.value.speech.voiceMutedUntilEpochMs > 0)

        viewModel.advance()

        // e2 (voz) se omite en silencio y queda e3 (opción múltiple).
        assertEquals(2, viewModel.uiState.value.result.skippedCount)
        assertEquals(2, viewModel.uiState.value.index)
        assertNull(viewModel.uiState.value.feedback)
        assertEquals(5, viewModel.uiState.value.hearts)
    }

    @Test
    fun `no puedo hablar ahora en la revision avanza sin tocar corazones`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "good morning")), hearts = hearts, stt = stt)
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()
        viewModel.advance()
        viewModel.retryMistakes()
        val before = viewModel.uiState.value.hearts

        viewModel.skipSpeech()
        assertEquals(before, viewModel.uiState.value.hearts)
        viewModel.advance()

        assertTrue(viewModel.uiState.value.result.finished)
    }

    @Test
    fun `la regeneracion pasiva no sube los corazones durante la leccion`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "one")), hearts = hearts, stt = stt)

        hearts.state.value = hearts.state.value.copy(hearts = 6)

        assertEquals(5, viewModel.uiState.value.hearts)
    }

    @Test
    fun `un fallo no recupera corazones`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(speakRepeat("e1", "one")), hearts = hearts, stt = stt)
        stt.transcript = "zzz"
        viewModel.transcribeSpoken()
        viewModel.retry()
        viewModel.transcribeSpoken()

        assertEquals(4, viewModel.uiState.value.hearts)
        assertEquals(0, viewModel.uiState.value.combo)
    }

    @Test
    fun `una respuesta escrita cercana da segunda oportunidad sin coste`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(translateExercise()), hearts = hearts, stt = stt)

        viewModel.enterTokens("I use to go concerts but now I rarely go to")
        viewModel.submitTokens()

        val state = viewModel.uiState.value
        val feedback = state.feedback
        assertNotNull(feedback)
        assertTrue(feedback?.nearMissSecondChance == true)
        assertEquals(5, state.hearts)
        assertEquals(0, state.combo)
        assertTrue(state.result.mistakes.isEmpty())
        assertNull(feedback?.correctAnswer)
        assertTrue(feedback?.retryAvailable == true)
        val wrong =
            state.tokens.chosenTokens
                .filter { token -> token.id in state.tokens.wrongTokenIds }
                .map { token -> token.text }
        assertEquals(listOf("use", "to"), wrong)
    }

    @Test
    fun `el segundo intento fallido descuenta un corazon`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel = viewModel(lesson = lessonWith(translateExercise()), hearts = hearts, stt = stt)

        viewModel.enterTokens("I use to go concerts but now I rarely go to")
        viewModel.submitTokens()
        viewModel.retry()
        viewModel.submitTokens()

        val state = viewModel.uiState.value
        assertEquals(4, state.hearts)
        assertEquals(1, state.result.mistakes.size)
        assertFalse(state.feedback?.nearMissSecondChance == true)
    }

    @Test
    fun `el diagnostico real sustituye a la nota estatica falsa`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel =
            viewModel(
                lesson =
                    lessonWith(
                        Exercise.ListenType(
                            id = ExerciseId("l1"),
                            transcription = "The encore was the best part of the night",
                            audioText = "The encore was the best part of the night",
                            feedbackOnError =
                                Exercise.FeedbackOnError(
                                    type = Exercise.FeedbackErrorType.SPELLING,
                                    explanation = "Se escribe 'encore' con 'c' y 'night' con 'gh' muda.",
                                ),
                        ),
                    ),
                hearts = hearts,
                stt = stt,
            )

        viewModel.updateTypedText("The encore it's the best part of the night")
        viewModel.submitTypedText()

        val feedback = viewModel.uiState.value.feedback
        assertTrue(feedback?.nearMissSecondChance == true)
        assertEquals("Cambiaste 'was' por 'it's'.", feedback?.nearMissHint)
        // La nota estática de ortografía no se muestra: ya escribió bien esas palabras.
        assertNull(feedback?.diagnostic)
    }

    private fun LessonViewModel.enterTokens(text: String) {
        text.split(' ').filter { word -> word.isNotBlank() }.forEach { word ->
            val token =
                uiState.value.tokens.availableTokens
                    .firstOrNull { candidate -> candidate.text.equals(word, ignoreCase = true) }
            if (token != null) toggleToken(token.id)
        }
    }

    private fun translateExercise(): Exercise.Translate =
        Exercise.Translate(
            id = ExerciseId("t1"),
            sourcePhrase = "Solía ir a conciertos, pero ahora rara vez voy",
            correctTokens = listOf("I", "used", "to", "go", "to", "concerts", "but", "now", "I", "rarely", "go"),
            distractorTokens = listOf("use"),
        )

    private fun freeSpeaking(id: String): Exercise.FreeSpeakingPrompt =
        Exercise.FreeSpeakingPrompt(
            id = ExerciseId(id),
            prompt = "Cuenta una decisión difícil.",
            minTokens = 22,
            conceptClusters = listOf(listOf("changed"), listOf("jobs"), listOf("learn")),
            modelAnswer = "Last year I changed jobs because I wanted to learn and grow in a new team",
            selfAssessmentCriteria = listOf("Fluidez", "Vocabulario", "Ideas conectadas"),
        )

    @Test
    fun `un ejercicio de audio fallado ofrece reintento`() {
        val hearts = FakeHearts(initial = 5)
        val stt = FakeSttEngine()
        val viewModel =
            viewModel(
                lesson =
                    lessonWith(
                        Exercise.ListenChoose(
                            id = ExerciseId("a1"),
                            options = listOf("uno", "dos"),
                            correctIndex = 0,
                            audioText = "one",
                        ),
                    ),
                hearts = hearts,
                stt = stt,
            )

        // La opción incorrecta por contenido: la barajadura cambia el índice.
        val wrongIndex =
            (
                viewModel.uiState.value.exercises
                    .first() as Exercise.ListenChoose
            ).options.indexOf("dos")
        viewModel.pickOption(wrongIndex)
        viewModel.submitSelection()

        val feedback = viewModel.uiState.value.feedback
        assertNotNull(feedback)
        assertTrue(feedback?.retryAvailable == true)

        viewModel.retry()

        assertNull(viewModel.uiState.value.feedback)
        assertFalse(viewModel.uiState.value.answerLocked)
    }

    @Test
    fun `glossTokens usa el lexico cargado y degrada a vacio sin el`() {
        val withoutLexicon =
            viewModel(lesson = lessonWith(multipleChoice("e1")), hearts = FakeHearts(initial = 5), stt = FakeSttEngine())
        assertTrue(withoutLexicon.glossTokens("hello").isEmpty())

        val withLexicon =
            viewModel(
                lesson = lessonWith(multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                lexicon = FakeLexiconRepository(helloLexicon()),
            )

        val token = withLexicon.glossTokens("hello").single()
        assertEquals("hello", token.text)
        assertEquals("həˈloʊ", token.pronunciationLabel)
        assertEquals("en/hello", token.pronunciationKey)
    }

    @Test
    fun `glossTokens propaga pronunciationKey y alternatives del token resuelto`() {
        val viewModel =
            viewModel(
                lesson = lessonWith(multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                lexicon = FakeLexiconRepository(bankLexicon()),
            )

        val token = viewModel.glossTokens("bank").single()

        assertEquals("en/bank-river", token.pronunciationKey)
        assertEquals(listOf("banco"), token.alternatives)
    }

    @Test
    fun `glossTokens memoiza el mismo texto`() {
        val viewModel =
            viewModel(
                lesson = lessonWith(multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                lexicon = FakeLexiconRepository(helloLexicon()),
            )

        val first = viewModel.glossTokens("hello")
        val second = viewModel.glossTokens("hello")

        assertEquals(1, first.size)
        assertSame(first, second)
    }

    @Test
    fun `el glosario de la leccion desambigua el sentido del lexico`() {
        val viewModel =
            viewModel(
                lesson = lessonWithGlossary(listOf(GlossaryEntry(term = "bank", translations = listOf("banco"))), multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                lexicon = FakeLexiconRepository(bankLexicon()),
            )

        val token = viewModel.glossTokens("bank").single()

        // Sin preferencia ganaría la primera entrada (orilla); el glosario
        // curado de la lección selecciona el sentido de «banco».
        assertEquals("en/bank-money", token.pronunciationKey)
        assertEquals(listOf("orilla"), token.alternatives)
    }

    @Test
    fun `las lecturas japonesas se cargan junto al lexico`() {
        val readings =
            JapaneseReadings(
                JapaneseReadingsFile(version = 1, language = "ja", texts = emptyList()),
            )
        val viewModel =
            viewModel(
                lesson = lessonWith(multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                readings = FakeJapaneseReadingsRepository(readings),
            )

        assertSame(readings, viewModel.uiState.value.japaneseReadings)
    }

    /** Índice de juguete con dos entradas homógrafas de «bank» y claves distintas. */
    private fun bankLexicon(): LexiconIndex =
        LexiconIndex(
            listOf(
                LexiconEntry(
                    id = "en-bank-river",
                    language = "en",
                    lemma = "bank",
                    senses = listOf(LexSense(id = "en-bank-river-s1", translations = listOf("orilla"))),
                    forms = listOf(WordForm(surface = "bank", pronunciationKey = "en/bank-river", ipa = "bæŋk")),
                ),
                LexiconEntry(
                    id = "en-bank-money",
                    language = "en",
                    lemma = "bank",
                    senses = listOf(LexSense(id = "en-bank-money-s1", translations = listOf("banco"))),
                    forms = listOf(WordForm(surface = "bank", pronunciationKey = "en/bank-money")),
                ),
            ),
        )

    @Test
    fun `playWord corta el tts de frase y delega en el reproductor de palabras`() {
        val tts = FakeTtsEngine()
        val player = FakeWordPronunciationPlayer()
        val viewModel =
            viewModel(
                lesson = lessonWith(multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                tts = tts,
                player = player,
            )

        viewModel.playWord("hello", "en/hello")

        assertEquals(1, tts.stopCalls)
        assertEquals(listOf("hello"), player.played)
        assertEquals(listOf("en/hello"), player.playedKeys)
    }

    @Test
    fun `playGuidedWord resuelve la clave de pronunciacion del token`() {
        val player = FakeWordPronunciationPlayer()
        val viewModel =
            viewModel(
                lesson = lessonWith(multipleChoice("e1")),
                hearts = FakeHearts(initial = 5),
                stt = FakeSttEngine(),
                lexicon = FakeLexiconRepository(helloLexicon()),
                player = player,
            )

        viewModel.playGuidedWord("hello")

        assertEquals(listOf("hello"), player.played)
        assertEquals(listOf("en/hello"), player.playedKeys)
    }

    private fun helloLexicon(): LexiconIndex =
        LexiconIndex(
            listOf(
                LexiconEntry(
                    id = "en-hello",
                    language = "en",
                    lemma = "hello",
                    senses = listOf(LexSense(id = "en-hello-s1", translations = listOf("hola"))),
                    forms = listOf(WordForm(surface = "hello", pronunciationKey = "en/hello", ipa = "həˈloʊ")),
                ),
            ),
        )

    private fun multipleChoice(id: String): Exercise.MultipleChoice =
        Exercise.MultipleChoice(
            id = ExerciseId(id),
            question = "¿Cuál es el saludo?",
            options = listOf("Hello", "Bye", "Thanks"),
            correctIndex = 0,
        )

    private fun twoVoiceLesson(): Lesson = lessonWith(speakRepeat("e1", "the cat is here"), speakRepeat("e2", "good morning"))

    private fun viewModel(
        lesson: Lesson,
        hearts: FakeHearts,
        stt: FakeSttEngine,
        complete: CompleteLessonFake = CompleteLessonFake(),
        progress: FakeProgressRepository = FakeProgressRepository(),
        tts: FakeTtsEngine = FakeTtsEngine(),
        review: FakeReviewRepository = FakeReviewRepository(),
        lexicon: LexiconRepository = FakeLexiconRepository(),
        readings: JapaneseReadingsRepository = FakeJapaneseReadingsRepository(),
        player: WordPronunciationPlayer = FakeWordPronunciationPlayer(),
    ): LessonViewModel =
        LessonViewModel(
            savedStateHandle =
                SavedStateHandle(
                    mapOf(
                        LessonViewModel.LESSON_COURSE_KEY to "es-en",
                        LessonViewModel.LESSON_ID_KEY to "ls-1",
                    ),
                ),
            startLessonUseCase = StartLessonFake(LessonSession(course = course(), lesson = lesson)),
            registerAnswerUseCase = RegisterAnswerFake(hearts),
            completeLessonUseCase = complete,
            observeHeartsUseCase = ObserveHeartsFake(hearts),
            recoverHeartUseCase = RecoverHeartFake(hearts),
            consumeHeartUseCase = ConsumeHeartFake(hearts),
            ttsEngine = tts,
            sttEngine = stt,
            reviewRepository = review,
            progressRepository = progress,
            heartsRepository = FakeHeartsRepository(hearts),
            coursePackRepository = FakeCoursePackRepository(),
            lexiconRepository = lexicon,
            japaneseReadingsRepository = readings,
            wordPronunciationPlayer = player,
        )

    private fun course(): Course =
        Course(
            id = CourseId("es-en"),
            fromLanguage = Language.SPANISH,
            toLanguage = Language.ENGLISH,
            levels = emptyList(),
        )

    private fun lessonWith(vararg exercises: Exercise): Lesson =
        Lesson(id = LessonId("ls-1"), title = "Saludos", exercises = exercises.toList())

    private fun lessonWithGlossary(
        glossary: List<GlossaryEntry>,
        vararg exercises: Exercise,
    ): Lesson = Lesson(id = LessonId("ls-1"), title = "Saludos", exercises = exercises.toList(), glossary = glossary)

    private fun speakRepeat(
        id: String,
        target: String,
    ): Exercise.SpeakRepeat = Exercise.SpeakRepeat(id = ExerciseId(id), targetPhrase = target, audioText = target)

    /** Tanque de vidas compartido por los fakes del HUD, del cobro y de la recuperación. */
    private class FakeHearts(
        initial: Int,
    ) {
        val state = MutableStateFlow(HeartsState(hearts = initial, lastRegenEpochSecond = 0L))

        fun consume() {
            state.value = state.value.copy(hearts = (state.value.hearts - 1).coerceAtLeast(0))
        }

        fun recover() {
            state.value = state.value.copy(hearts = (state.value.hearts + 1).coerceAtMost(HEARTS_MAX))
        }
    }

    private class FakeHeartsRepository(
        private val hearts: FakeHearts,
    ) : HeartsRepository {
        override fun observe(): Flow<HeartsState> = hearts.state

        override suspend fun current(): Result<HeartsState> = Result.success(hearts.state.value)

        override suspend fun consume(): Result<HeartsState> {
            hearts.consume()
            return Result.success(hearts.state.value)
        }

        override suspend fun refill(): Result<HeartsState> {
            hearts.state.value = hearts.state.value.copy(hearts = HEARTS_MAX)
            return Result.success(hearts.state.value)
        }

        override suspend fun recoverOne(): Result<HeartsState> {
            hearts.recover()
            return Result.success(hearts.state.value)
        }
    }

    private class FakeCoursePackRepository(
        private val packs: List<CoursePackManifest> = emptyList(),
    ) : CoursePackRepository {
        override fun observeActivePackIds(): Flow<Set<String>> = MutableStateFlow(packs.map { pack -> pack.packId }.toSet())

        override suspend fun listInstalledPacks(): Result<List<CoursePackManifest>> = Result.success(packs)

        override suspend fun importPack(jsonText: String): Result<CoursePackManifest> = Result.error(LinguaError.Unknown)

        override suspend fun setActivePacks(packIds: Set<String>): Result<Unit> = Result.success(Unit)

        override suspend fun activeGlossary(): Result<Map<String, List<String>>> =
            Result.success(packs.flatMap { pack -> pack.glossaryEntries }.associate { entry -> entry.term to entry.translations })

        override suspend fun guidedReadings(): Result<List<GuidedReadingExercise>> = Result.success(emptyList())
    }

    private class StartLessonFake(
        private val session: LessonSession,
    ) : StartLessonUseCase {
        override suspend fun invoke(
            courseId: CourseId,
            lessonId: LessonId,
        ): Result<LessonSession> = Result.success(session)
    }

    private class RegisterAnswerFake(
        private val hearts: FakeHearts,
    ) : RegisterAnswerUseCase {
        override suspend fun invoke(
            exercise: Exercise,
            answer: ExerciseAnswer,
            grammarPoints: List<GrammarPoint>,
            consumeHeart: Boolean,
        ): Result<AnswerOutcome> {
            val grading = ExerciseGrader.grade(exercise, answer, grammarPoints)
            if (!grading.isCorrect && consumeHeart) hearts.consume()
            return Result.success(
                AnswerOutcome(
                    grading = grading,
                    hearts = hearts.state.value,
                    lessonCancelled = hearts.state.value.hearts == 0,
                ),
            )
        }
    }

    private class CompleteLessonFake : CompleteLessonUseCase {
        var calls: Int = 0

        override suspend fun invoke(
            lessonId: LessonId,
            xp: Int,
            scorePercent: Int,
        ): Result<Unit> {
            calls += 1
            return Result.success(Unit)
        }
    }

    private class ObserveHeartsFake(
        private val hearts: FakeHearts,
    ) : ObserveHeartsUseCase {
        override fun invoke(): Flow<HeartsState> = hearts.state
    }

    private class RecoverHeartFake(
        private val hearts: FakeHearts,
    ) : RecoverHeartUseCase {
        override suspend fun invoke(): Result<HeartsState> {
            hearts.recover()
            return Result.success(hearts.state.value)
        }
    }

    private class ConsumeHeartFake(
        private val hearts: FakeHearts,
    ) : ConsumeHeartUseCase {
        override suspend fun invoke(): Result<HeartsState> {
            hearts.consume()
            return Result.success(hearts.state.value)
        }
    }

    private class FakeTtsEngine : TtsEngine {
        var stopCalls: Int = 0
        var speakCalls: Int = 0

        override fun stop() {
            stopCalls += 1
        }

        override fun isReadyFor(language: Language): Boolean = true

        override fun readinessFor(language: Language): StateFlow<EngineReadiness> = MutableStateFlow(EngineReadiness.Ready)

        override suspend fun warmUp(language: Language) = Unit

        override suspend fun speak(
            text: String,
            language: Language,
            speed: Float,
        ) {
            speakCalls += 1
        }
    }

    private class FakeSttEngine : SttEngine {
        var transcript: String = ""
        var gate: CompletableDeferred<Unit>? = null

        override fun isReadyFor(language: Language): Boolean = true

        override fun readinessFor(language: Language): StateFlow<EngineReadiness> = MutableStateFlow(EngineReadiness.Ready)

        override suspend fun warmUp(language: Language) = Unit

        override fun observeTranscription(
            language: Language,
            hints: List<String>,
            mode: RecordingMode,
        ): Flow<SpeechCaptureUpdate> = emptyFlow()

        override suspend fun transcribe(
            language: Language,
            hints: List<String>,
        ): TranscriptionResult {
            gate?.await()
            return TranscriptionResult(text = transcript, confidence = 1f)
        }
    }

    private class FakeProgressRepository(
        private val streak: StreakState = StreakState.zero(),
        private val daily: List<DailyActivity> = emptyList(),
    ) : ProgressRepository {
        override fun observeStreak(): Flow<StreakState> = MutableStateFlow(streak)

        override fun observeGems(): Flow<Int> = MutableStateFlow(0)

        override suspend fun applyDailyActivity(today: LocalDate): Result<StreakState> = Result.success(StreakState.zero())

        override suspend fun addXp(amount: Int): Result<StreakState> = Result.success(StreakState.zero())

        override suspend fun markLessonCompleted(
            lessonId: LessonId,
            xp: Int,
            scorePercent: Int,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun markLessonsCompletedByPlacement(lessonIds: List<LessonId>): Result<Int> = Result.success(0)

        override fun observeLessonProgress(): Flow<List<LessonProgress>> = MutableStateFlow(emptyList())

        override fun observeDailyActivity(days: Int): Flow<List<DailyActivity>> = MutableStateFlow(daily)

        override suspend fun recordDailyActivity(
            today: LocalDate,
            xpEarned: Int,
            lessonsCompleted: Int,
            reviewsCompleted: Int,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun recordSpeakingMetrics(
            lessonId: LessonId,
            wpm: Float,
            score: Float,
            passed: Boolean,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun snapshot(): Result<SyncSnapshot> = Result.error(LinguaError.Unknown)

        override suspend fun restore(snapshot: SyncSnapshot): Result<StreakState> = Result.success(StreakState.zero())
    }

    private class FakeReviewRepository : ReviewRepository {
        var collectCalls: Int = 0

        override suspend fun collectFromLesson(
            course: Course,
            lesson: Lesson,
            now: Instant,
        ): Result<Int> {
            collectCalls += 1
            return Result.success(0)
        }

        override fun observeDueCount(courseId: CourseId): Flow<Int> = MutableStateFlow(0)

        override fun observeTotalCount(courseId: CourseId): Flow<Int> = MutableStateFlow(0)

        override suspend fun due(
            courseId: CourseId,
            limit: Int,
        ): Result<List<WordProgress>> = Result.success(emptyList())

        override suspend fun grade(
            courseId: CourseId,
            word: String,
            rating: ReviewRating,
            now: Instant,
        ): Result<WordProgress> = throw UnsupportedOperationException("no usado en la lección")
    }

    private class FakeLexiconRepository(
        private val index: LexiconIndex? = null,
    ) : LexiconRepository {
        override suspend fun indexFor(courseId: String): LexiconIndex? = index
    }

    private class FakeJapaneseReadingsRepository(
        private val readings: JapaneseReadings? = null,
    ) : JapaneseReadingsRepository {
        override suspend fun readingsFor(courseId: String): JapaneseReadings? = readings
    }

    private class FakeWordPronunciationPlayer : WordPronunciationPlayer {
        val played = mutableListOf<String>()
        val playedKeys = mutableListOf<String?>()

        override suspend fun play(request: WordPronunciationRequest): Boolean {
            played += request.text
            playedKeys += request.pronunciationKey
            return true
        }

        override fun stop() = Unit
    }
}
