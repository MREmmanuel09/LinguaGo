package dev.linguago.feature.lesson

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.linguago.core.audio.RecordingMode
import dev.linguago.core.audio.SttEngine
import dev.linguago.core.audio.TtsEngine
import dev.linguago.core.audio.WordPronunciationPlayer
import dev.linguago.core.audio.WordPronunciationRequest
import dev.linguago.core.audio.isWarmingUp
import dev.linguago.core.common.Result
import dev.linguago.core.content.JapaneseReadingsRepository
import dev.linguago.core.content.LexiconRepository
import dev.linguago.core.domain.coursepack.CoursePackRepository
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.hearts.HEARTS_MAX
import dev.linguago.core.domain.lexicon.GlossaryResolver
import dev.linguago.core.domain.lexicon.GlossaryToken
import dev.linguago.core.domain.lexicon.JapaneseReadings
import dev.linguago.core.domain.lexicon.LessonSensePreferences
import dev.linguago.core.domain.lexicon.LexiconIndex
import dev.linguago.core.domain.logic.AnswerKey
import dev.linguago.core.domain.logic.CulturalNoteMatcher
import dev.linguago.core.domain.logic.FreeSpeakingFeedback
import dev.linguago.core.domain.logic.FreeSpeakingHeuristicGrader
import dev.linguago.core.domain.logic.RetryPolicy
import dev.linguago.core.domain.logic.SpokenFreeResponse
import dev.linguago.core.domain.logic.VocabularyExtractor
import dev.linguago.core.domain.logic.withShuffledOptions
import dev.linguago.core.domain.model.Course
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.DEFAULT_DAILY_XP_GOAL
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.GrammarPoint
import dev.linguago.core.domain.model.Language
import dev.linguago.core.domain.model.LessonId
import dev.linguago.core.domain.model.LessonSession
import dev.linguago.core.domain.reading.GuidedReadingExercise
import dev.linguago.core.domain.reading.WordRangeTracker
import dev.linguago.core.domain.repository.HeartsRepository
import dev.linguago.core.domain.repository.ProgressRepository
import dev.linguago.core.domain.repository.ReviewRepository
import dev.linguago.core.domain.usecase.CompleteLessonUseCase
import dev.linguago.core.domain.usecase.ConsumeHeartUseCase
import dev.linguago.core.domain.usecase.ExerciseAnswer
import dev.linguago.core.domain.usecase.ObserveHeartsUseCase
import dev.linguago.core.domain.usecase.RecoverHeartUseCase
import dev.linguago.core.domain.usecase.RegisterAnswerUseCase
import dev.linguago.core.domain.usecase.StartLessonUseCase
import dev.linguago.core.ui.components.GlossedToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/** Feedback de la respuesta evaluada, visible hasta que el usuario avanza. */
@Immutable
data class ExerciseFeedback(
    val isCorrect: Boolean,
    /** Explicación concreta del `feedbackOnError` (ADR-018); `null` en v1. */
    val diagnostic: String? = null,
    /** Modismo de la lección presente en el ejercicio (F2.2), si aplica. */
    val idiom: String? = null,
    val culturalNote: String? = null,
    /** Explicación del acierto, propia o de respaldo (ADR-028). */
    val successExplanation: String? = null,
    /** Respuesta canónica estructurada para revelarla tras calificar. */
    val correctAnswer: AnswerKey? = null,
    /** `true` si el ejercicio admite un reintento pedagógico (ADR-030). */
    val retryAvailable: Boolean = false,
    /** `true` si falló por poco: la UI lo anima a reintentar. */
    val nearMiss: Boolean = false,
    /**
     * `true` cuando el usuario omitió un ejercicio de voz (B-02): el avance es
     * neutro, sin penalización visual, de combo ni de nota.
     */
    val skipped: Boolean = false,
    /** Erratas perdonadas en un dictado aprobado; vacío en el resto. */
    val dictationCorrections: List<WordCorrection> = emptyList(),
    /** Primer fallo de voz: no penaliza y la UI ofrece reintentar. */
    val voiceSecondChance: Boolean = false,
    /** Palabras que el STT no reconoció en una repetición aprobada. */
    val pronunciationTip: List<String> = emptyList(),
    /** Aprobado parcial de producción oral: mensaje ámbar positivo. */
    val softSuccess: String? = null,
    /** Primer intento cercano: segunda oportunidad ámbar sin coste. */
    val nearMissSecondChance: Boolean = false,
    /** Pista concreta de lo que hay que corregir (sin revelar la frase). */
    val nearMissHint: String? = null,
    /** Frase objetivo de la repetición (para resaltar lo que faltó). */
    val speechTarget: String? = null,
    /** Palabras de la frase objetivo que Vosk no reconoció. */
    val missingSpeechWords: List<String> = emptyList(),
    /** Frase objetivo alineada palabra por palabra (verde/ámbar/rojo). */
    val speechTokens: List<SpeechTokenMatch> = emptyList(),
    /** Precisión de la repetición oral (0..100). */
    val speechAccuracyPercent: Int = 0,
)

/** Forma de responder la producción oral (ADR-071). */
enum class FreeSpeakingInput {
    /** Micrófono (Vosk). */
    Voice,

    /** Teclado: mismo analizador sobre el texto escrito. */
    Written,
}

/**
 * Grabación y revisión de una respuesta oral libre (F2.5): energía RMS en
 * vivo, palabras clave detectadas, transcripción final, desglose heurístico
 * y autoevaluación por criterio (0 = aún no, 1 = casi, 2 = sí).
 */
@Immutable
data class FreeSpeakingState(
    val recording: Boolean = false,
    val waveform: List<Float> = emptyList(),
    val liveKeywords: List<String> = emptyList(),
    val partialTranscript: String = "",
    val transcript: String? = null,
    val durationMillis: Long = 0L,
    val breakdown: FreeSpeakingFeedback? = null,
    val grammarLabels: List<String> = emptyList(),
    val selfAssessment: Map<Int, Int> = emptyMap(),
    /** Respuesta escrita cuando el micrófono está silenciado (modo sin voz). */
    val writtenText: String = "",
    /** Epoch (ms) en que empezó la grabación; 0 si no hay toma activa. */
    val startedAtMillis: Long = 0L,
    /** Forma de responder elegida por el usuario (Hablar/Escribir). */
    val inputMode: FreeSpeakingInput = FreeSpeakingInput.Voice,
)

/**
 * Ficha del tablero de tokens con identidad estable aunque su texto se repita
 * en la frase (B-06, D-03). El índice es único durante el ejercicio y evita
 * que tocar una ocurrencia seleccione o deseleccione todas las iguales.
 */
@Immutable
data class IndexedToken(
    val id: Int,
    val text: String,
)

/** Voz y audio del ejercicio actual: TTS, STT, warmup y silencio temporal. */
@Immutable
data class SpeechState(
    /** `true` mientras el TTS suspendido está reproduciendo (ADR-033). */
    val speaking: Boolean = false,
    /** Audio de referencia disponible en el dispositivo (ejercicios listen). */
    val audioAvailable: Boolean = false,
    /** STT del usuario disponible (SpeakRepeat). */
    val speechAvailable: Boolean = false,
    /** Warmup de motores (F2.1): la UI avisa sin bloquear (I3). */
    val audioLoading: Boolean = false,
    val speechLoading: Boolean = false,
    val listening: Boolean = false,
    val recognized: String? = null,
    /** El micrófono queda silenciado hasta este epoch (ms); 0 = activo. */
    val voiceMutedUntilEpochMs: Long = 0L,
)

/** Fichas, cloze y dictado del ejercicio actual. */
@Immutable
data class TokensState(
    // Tablero de tokens (Translate / OrderWords)
    val availableTokens: List<IndexedToken> = emptyList(),
    val chosenTokens: List<IndexedToken> = emptyList(),
    /** Fichas del usuario fuera de la LCS esperada: solo esas se marcan en rojo. */
    val wrongTokenIds: Set<Int> = emptySet(),
    // Cloze (ClozeDragDrop, F2.3): hueco id → opción colocada.
    val clozeFilled: Map<String, String> = emptyMap(),
    /** Texto del dictado, propiedad del ViewModel para poder reintentar. */
    val typedText: String = "",
)

/** Tablero de parejas: piezas, selección y resultado del par. */
@Immutable
data class PairsState(
    // Parejas (MatchPairs): orden de dibujo de las derechas + estado de asocio
    val shuffledRights: List<Int> = emptyList(),
    val selectedLeft: Int? = null,
    val selectedRight: Int? = null,
    val matched: Map<Int, Int> = emptyMap(),
    /** Par izquierda-derecha fallado en el tablero de emparejar (flash transitorio). */
    val wrongPair: Pair<Int, Int>? = null,
)

/** Resultado y cierre de la sesión (ADR-036). */
@Immutable
data class ResultState(
    val earnedXp: Int = 0,
    val finished: Boolean = false,
    /** `true` cuando el jugador se quedó sin vidas y la lección no se guarda. */
    val lessonCancelled: Boolean = false,
    val totalExercises: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    /** Ejercicios de voz omitidos: no cuentan para la nota (B-02). */
    val skippedCount: Int = 0,
    val score: LessonScore = LessonScore(),
    val mistakes: List<Exercise> = emptyList(),
    val showMistakeReview: Boolean = false,
    val correctingMistakes: Boolean = false,
    /** Errores de la ronda inicial corregidos en la revisión (0.5 puntos cada uno). */
    val mistakesCorrected: Int = 0,
    /** Precisión final ponderada de la sesión (0..1). */
    val accuracy: Float = 0f,
    /** `true` si la precisión alcanza el mínimo para marcar la lección. */
    val passed: Boolean = true,
    /** XP ganado hoy (incluye la lección recién aprobada) para el bucle de hábito. */
    val dailyXp: Int = 0,
    /** Meta diaria de XP mostrada en el cierre. */
    val dailyXpGoal: Int = DEFAULT_DAILY_XP_GOAL,
    /** Días de racha activos al cerrar la lección. */
    val streakDays: Int = 0,
    /** Tarjetas vencidas del curso al cerrar (puente al tab Repaso). */
    val dueReviews: Int = 0,
    /** Racha máxima de aciertos de la sesión. */
    val maxCombo: Int = 0,
    /** Palabras practicadas que quedaron programadas para repaso espaciado. */
    val reviewWords: List<String> = emptyList(),
)

/**
 * Estado del motor de lección (ADR-002: FSM). `exercises` nunca cambia
 * durante la sesión; lo mutable es el índice actual, los paneles de
 * respuesta (tokens/parejas) y el feedback. Las vidas son una penalización
 * no bloqueante (ADR-025): a 0 la lección se cancela y no se guarda su XP.
 */
@Immutable
data class LessonUiState(
    val loading: Boolean = true,
    val invalid: Boolean = false,
    val lessonTitle: String = "",
    /** Micro-clase de gramática/reglas construida al abrir la lección (ADR-028). */
    val brief: LessonBriefUi? = null,
    /** `true` mientras se muestra la micro-clase antes de los ejercicios. */
    val briefVisible: Boolean = false,
    /** `true` cuando el alumno ya cerró la micro-clase al menos una vez. */
    val briefSeen: Boolean = false,
    val exercises: List<Exercise> = emptyList(),
    val index: Int = 0,
    /** Aciertos consecutivos de la sesión (ADR-033); no se persiste. */
    val combo: Int = 0,
    val feedback: ExerciseFeedback? = null,
    /** Opción elegida por el usuario para pintar el estado correcto/incorrecto. */
    val selectedOption: Int? = null,
    /** Bloquea los controles de respuesta mientras se muestra el feedback. */
    val answerLocked: Boolean = false,
    /** Evita dobles envíos mientras el grader está en curso. */
    val submitting: Boolean = false,
    /** Reintentos usados en el ejercicio actual (máximo uno, ADR-030); 0 = primer intento. */
    val retryCount: Int = 0,
    /** La vida del ejercicio ya se consumió; los reintentos no cuestan otra. */
    val heartConsumedForExercise: Boolean = false,
    /** El XP del ejercicio ya se otorgó; no se duplica al reintentar. */
    val xpAwardedForExercise: Boolean = false,
    /** Vidas vigentes; se actualizan al responder (ADR-025). */
    val hearts: Int = HEARTS_MAX, // Glosario de apoyo (ADR-036): palabra en idioma meta → traducción de origen.
    val glossary: Map<String, List<String>> = emptyMap(), // Producción oral libre (FreeSpeakingPrompt, F2.5).
    val freeSpeaking: FreeSpeakingState = FreeSpeakingState(),
    /** Léxico preciso del curso cargado desde assets; `null` = se usa el glosario legado. */
    val lexiconIndex: LexiconIndex? = null,
    /** Lecturas japonesas anotadas del curso; `null` = troceo ávido del resolver. */
    val japaneseReadings: JapaneseReadings? = null,
    /** Token efímero: cada incremento pulsa el contador de vidas con el badge +1. */
    val heartRecoveredPulse: Int = 0, // Subestados cohesivos (ADR-074): voz, fichas, parejas y resultado.
    val speech: SpeechState = SpeechState(),
    val tokens: TokensState = TokensState(),
    val pairs: PairsState = PairsState(),
    val result: ResultState = ResultState(),
    // Lectura Guiada Sincronizada (ADR-079): disponible según el nivel.
    val guidedReading: GuidedReadingExercise? = null,
    val guidedReadingVisible: Boolean = false,
    val guidedWordIndex: Int = -1,
    val guidedPlaying: Boolean = false,
    val guidedSpeed: Float = 1f,
    val guidedAnswers: Map<Int, Int> = emptyMap(),
) {
    /** Voz silenciada temporalmente: se omite SpeakRepeat o se escribe la respuesta. */
    val voiceMuted: Boolean
        get() = System.currentTimeMillis() < speech.voiceMutedUntilEpochMs

    /** La producción oral se responde escribiendo (elección o voz silenciada). */
    val freeSpeakingWritten: Boolean
        get() = freeSpeaking.inputMode == FreeSpeakingInput.Written || voiceMuted

    /**
     * Hay una respuesta no vacía (grabada o escrita) y todos los criterios de
     * autoevaluación marcados: única condición para poder comprobar.
     */
    val canSubmitFreeSpeaking: Boolean
        get() {
            val exercise = exercises.getOrNull(index) as? Exercise.FreeSpeakingPrompt ?: return false
            return !freeSpeaking.transcript.isNullOrBlank() &&
                freeSpeaking.selfAssessment.size >= exercise.selfAssessmentCriteria.size
        }
}

/**
 * Motor de aprendizaje (RFC §3.2). Cada respuesta pasa por el
 * SubmitAnswerUseCase (grader puro, sin tocar XP) y el XP de la sesión se
 * acumula en memoria; al final la lección se persiste con
 * CompleteLessonUseCase (racha y XP total), único punto de escritura (ADR-025).
 */
@HiltViewModel
class LessonViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val startLessonUseCase: StartLessonUseCase,
        private val registerAnswerUseCase: RegisterAnswerUseCase,
        private val completeLessonUseCase: CompleteLessonUseCase,
        private val observeHeartsUseCase: ObserveHeartsUseCase,
        private val recoverHeartUseCase: RecoverHeartUseCase,
        private val consumeHeartUseCase: ConsumeHeartUseCase,
        private val heartsRepository: HeartsRepository,
        private val ttsEngine: TtsEngine,
        private val wordPronunciationPlayer: WordPronunciationPlayer,
        private val sttEngine: SttEngine,
        private val reviewRepository: ReviewRepository,
        private val progressRepository: ProgressRepository,
        private val coursePackRepository: CoursePackRepository,
        private val lexiconRepository: LexiconRepository,
        private val japaneseReadingsRepository: JapaneseReadingsRepository,
    ) : ViewModel() {
        private val courseId: String =
            checkNotNull(savedStateHandle[LESSON_COURSE_KEY])
        private val lessonId: String =
            checkNotNull(savedStateHandle[LESSON_ID_KEY])

        private val _uiState = MutableStateFlow(LessonUiState())
        val uiState: StateFlow<LessonUiState> = _uiState.asStateFlow()

        private var targetLanguage: Language? = null
        private var session: LessonSession? = null
        private var freeSpeakingJob: Job? = null
        private var speechJob: Job? = null
        private var freeSpeakingStartedAt = 0L

        /** Tokens ya resueltos por texto; se vacía si cambian índice, lecturas o lección. */
        private val glossCache = LinkedHashMap<String, List<GlossedToken>>()
        private var glossCacheLessonId: String? = null
        private var glossCacheIndex: LexiconIndex? = null
        private var glossCacheReadings: JapaneseReadings? = null

        /** Preferencias de sentido del glosario, memoizadas por lección e índice. */
        private var preferredSensesKey: Pair<String, LexiconIndex>? = null
        private var preferredSenses: Map<String, String> = emptyMap()

        /** Estado mutable de la sesión: vidas, banderas y sets de calificación. */
        private val sessionState = LessonSessionState()
        private var guidedTracker: WordRangeTracker? = null
        private var guidedJob: Job? = null
        private var guidedStartedAt: Long = 0L

        init {
            viewModelScope.launch {
                observeHeartsUseCase().collect { hearts ->
                    _uiState.update { state ->
                        // Con la lección activa no se sobrescriben los corazones:
                        // la regeneración pasiva por tiempo no entra al HUD. Solo
                        // cambian por -1 al fallar o +1 al recuperar por racha.
                        if (sessionState.active) state else state.copy(hearts = hearts.hearts)
                    }
                }
            }
            viewModelScope.launch {
                when (val result = startLessonUseCase(CourseId(courseId), LessonId(lessonId))) {
                    is Result.Success -> startLesson(result.value)
                    is Result.Error -> _uiState.update { it.copy(loading = false, invalid = true) }
                }
            }
        }

        /** El usuario elige una opción de lista (MC / ListenChoose / Kana / Kanji / Partícula). */
        fun pickOption(index: Int) {
            if (_uiState.value.answerLocked) return
            _uiState.update { it.copy(selectedOption = index) }
        }

        /** Valida la opción elegida solo cuando el usuario pulsa “Siguiente” (ADR-036). */
        fun submitSelection() {
            val state = _uiState.value
            if (state.answerLocked || state.feedback != null) return
            val selected = state.selectedOption ?: return
            submitAnswer(ExerciseAnswer.OptionPicked(selected))
        }

        /** Actualiza el dictado sin perderlo al recomponer o reintentar. */
        fun updateTypedText(text: String) {
            if (_uiState.value.answerLocked) return
            _uiState.update { it.copy(tokens = it.tokens.copy(typedText = text)) }
        }

        /** Reproduce el audio del ejercicio actual (escuchar/escribir lo escuchado). */
        fun playAudio() = speakCurrent(NORMAL_PLAYBACK_SPEED)

        /** Reproduce el audio a una velocidad concreta (1.0, 0.75 o 0.50). */
        fun playAudioAtSpeed(speed: Float) = speakCurrent(speed)

        private fun speakCurrent(speed: Float) {
            val language = targetLanguage ?: return
            val audioText =
                _uiState.value.exercises
                    .getOrNull(_uiState.value.index)
                    ?.audioText ?: return
            // Mutex de audio: si el micrófono está capturando, se detiene y
            // limpia antes de reproducir el TTS.
            stopMicForPlayback()
            sessionState.beginPlayback()
            viewModelScope.launch {
                _uiState.update { it.copy(speech = it.speech.copy(speaking = true)) }
                try {
                    ttsEngine.speak(audioText, language, speed)
                } finally {
                    _uiState.update { it.copy(speech = it.speech.copy(speaking = false)) }
                    sessionState.endPlayback()
                }
            }
        }

        /**
         * Exclusión mutua TTS/STT (ADR-076): antes de reproducir, detiene y
         * limpia cualquier captura de micrófono en curso para que Vosk no
         * escuche la voz sintetizada de la app.
         */
        private fun stopMicForPlayback() {
            val state = _uiState.value
            if (state.speech.listening) {
                speechJob?.cancel()
                speechJob = null
                _uiState.update { it.copy(speech = it.speech.copy(listening = false, recognized = null)) }
            }
            if (state.freeSpeaking.recording) {
                freeSpeakingJob?.cancel()
                freeSpeakingJob = null
                _uiState.update {
                    it.copy(freeSpeaking = it.freeSpeaking.copy(recording = false, partialTranscript = ""))
                }
            }
            sessionState.endRecording()
        }

        /**
         * Inicia la captura libre (F2.5): energía RMS y parciales de Vosk
         * actualizan el visualizador y las ideas clave en vivo (ADR-019/020).
         */
        fun startFreeSpeaking() {
            val language = targetLanguage ?: return
            val exercise = currentExercise() as? Exercise.FreeSpeakingPrompt ?: return
            val state = _uiState.value
            val busy = state.freeSpeaking.recording || state.feedback != null
            if (busy || !state.speech.speechAvailable || state.answerLocked) return
            // Sin audio de referencia sonando durante la toma.
            ttsEngine.stop()
            sessionState.beginRecording()
            freeSpeakingStartedAt = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    freeSpeaking =
                        FreeSpeakingState(
                            recording = true,
                            startedAtMillis = freeSpeakingStartedAt,
                        ),
                )
            }
            freeSpeakingJob =
                viewModelScope.launch {
                    var partialTranscript = ""
                    var finalTranscript = ""
                    try {
                        // Toma larga: sin corte por pausas, tope de 3 minutos y
                        // parada manual (ADR-070).
                        sttEngine
                            .observeTranscription(language, mode = RecordingMode.LongForm)
                            .collect { update ->
                                if (update.partialText.isNotBlank()) partialTranscript = update.partialText
                                update.finalText?.let { text -> finalTranscript = text }
                                val keywords =
                                    FreeSpeakingHeuristicGrader.coveredClusterTerms(exercise, partialTranscript)
                                _uiState.update { current ->
                                    current.copy(
                                        freeSpeaking =
                                            current.freeSpeaking.copy(
                                                waveform =
                                                    (current.freeSpeaking.waveform + amplitudeOf(update.rmsDb))
                                                        .takeLast(WAVE_BARS),
                                                liveKeywords = keywords,
                                                partialTranscript = partialTranscript,
                                            ),
                                    )
                                }
                            }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        finalTranscript = partialTranscript
                    }
                    freeSpeakingJob = null
                    sessionState.endRecording()
                    finishFreeSpeaking(
                        transcript = finalTranscript,
                        durationMillis = System.currentTimeMillis() - freeSpeakingStartedAt,
                    )
                }
        }

        /** Detiene la grabación y pasa al paso de revisión con el parcial actual. */
        fun stopFreeSpeaking() {
            val state = _uiState.value
            if (!state.freeSpeaking.recording) return
            freeSpeakingJob?.cancel()
            freeSpeakingJob = null
            finishFreeSpeaking(
                transcript = state.freeSpeaking.partialTranscript,
                durationMillis = System.currentTimeMillis() - freeSpeakingStartedAt,
            )
        }

        /** Autoevaluación de un criterio: 0 = aún no, 1 = casi, 2 = sí. */
        fun rateFreeSpeaking(
            criterion: Int,
            level: Int,
        ) {
            val exercise = currentExercise() as? Exercise.FreeSpeakingPrompt ?: return
            if (criterion !in exercise.selfAssessmentCriteria.indices || level !in 0..MAX_SELF_ASSESSMENT_LEVEL) return
            if (_uiState.value.feedback != null || _uiState.value.answerLocked) return
            _uiState.update { state ->
                val breakdown = state.freeSpeaking.breakdown
                val capped =
                    LessonAnswerRules.cappedSelfAssessmentLevel(
                        requested = level,
                        matchedKeyIdeas = breakdown?.coveredClusters ?: 0,
                        totalKeyIdeas = breakdown?.totalClusters ?: 0,
                        detectedWords = breakdown?.tokenCount ?: 0,
                        minExpectedWords = FreeSpeakingRules.minExpectedWords(exercise.modelAnswer),
                        selfAssessment = state.freeSpeaking.selfAssessment,
                        maxLevel = MAX_SELF_ASSESSMENT_LEVEL,
                    )
                state.copy(
                    freeSpeaking =
                        state.freeSpeaking.copy(
                            selfAssessment = state.freeSpeaking.selfAssessment + (criterion to capped),
                        ),
                )
            }
        }

        /**
         * Reintenta la producción oral desde cero: limpia el feedback y el
         * estado de envío previos (aunque el intento anterior estuviera
         * calificado) para que «Comprobar» vuelva a estar disponible.
         */
        fun retryFreeSpeaking() {
            if (currentExercise() !is Exercise.FreeSpeakingPrompt) return
            _uiState.update {
                it.copy( // Conserva lo escrito: «Editar respuesta» devuelve al campo
                    // con el texto previo en vez de borrarlo.
                    freeSpeaking =
                        FreeSpeakingState(
                            inputMode = it.freeSpeaking.inputMode,
                            writtenText = it.freeSpeaking.writtenText,
                        ),
                    feedback = null,
                    answerLocked = false,
                    submitting = false,
                    retryCount = 0,
                    heartConsumedForExercise = false,
                    xpAwardedForExercise = false,
                )
            }
        }

        /** Cambia entre responder hablando o escribiendo (ADR-071). */
        fun setFreeSpeakingInput(mode: FreeSpeakingInput) {
            if (_uiState.value.feedback != null || _uiState.value.answerLocked) return
            _uiState.update { it.copy(freeSpeaking = it.freeSpeaking.copy(inputMode = mode)) }
        }

        /** Texto de la respuesta escrita (modo sin micrófono). */
        fun updateFreeSpeakingText(text: String) {
            if (_uiState.value.feedback != null || _uiState.value.answerLocked) return
            _uiState.update { it.copy(freeSpeaking = it.freeSpeaking.copy(writtenText = text)) }
        }

        /** Usa la respuesta escrita como transcripción para el desglose. */
        fun submitWrittenFreeSpeaking() {
            if (_uiState.value.feedback != null || _uiState.value.answerLocked) return
            if (currentExercise() !is Exercise.FreeSpeakingPrompt) return
            val text =
                _uiState.value.freeSpeaking.writtenText
                    .trim()
            if (text.isEmpty()) return
            finishFreeSpeaking(transcript = text, durationMillis = 0L)
        }

        /** Evalúa la respuesta oral (autoevaluación incluida) y la envía (F2.5). */
        fun submitFreeSpeaking() {
            val exercise = currentExercise() as? Exercise.FreeSpeakingPrompt ?: return
            val state = _uiState.value
            if (state.feedback != null || state.answerLocked) return
            if (!state.canSubmitFreeSpeaking) return
            val transcript = state.freeSpeaking.transcript ?: return
            val criteria = exercise.selfAssessmentCriteria.size
            val score =
                if (criteria == 0) {
                    null
                } else {
                    state.freeSpeaking.selfAssessment.values
                        .map { level -> level / MAX_SELF_ASSESSMENT_LEVEL.toDouble() }
                        .average()
                }
            val response =
                SpokenFreeResponse(
                    transcript = transcript,
                    durationMillis = state.freeSpeaking.durationMillis,
                    selfAssessmentScore = score,
                )
            val breakdown = publishFreeSpeakingBreakdown(exercise, response)
            // Aprobación calibrada: mínimo de palabras realista (45 % de la
            // respuesta modelo, 6..10), ≥ 1 idea clave y autoevaluación ≥ 1.5.
            val selfScore = FreeSpeakingRules.selfAssessmentScore(state.freeSpeaking.selfAssessment.values)
            val minWords = FreeSpeakingRules.minExpectedWords(exercise.modelAnswer)
            val approved =
                FreeSpeakingRules.isApproved(
                    detectedWords = breakdown.tokenCount,
                    matchedKeyIdeas = breakdown.coveredClusters,
                    selfAssessmentScore = selfScore,
                    minExpectedWords = minWords,
                )
            val justifiedFailure =
                FreeSpeakingRules.isJustifiedFailure(
                    detectedWords = breakdown.tokenCount,
                    matchedKeyIdeas = breakdown.coveredClusters,
                    selfAssessmentScore = selfScore,
                )
            val softSuccess =
                if (approved &&
                    FreeSpeakingRules.isPartialApproval(
                        matchedKeyIdeas = breakdown.coveredClusters,
                        totalKeyIdeas = breakdown.totalClusters,
                    )
                ) {
                    val missing = FreeSpeakingAnalyzer.missingKeyIdeas(exercise.conceptClusters, transcript)
                    if (missing.isNotEmpty()) {
                        "¡Buen trabajo! Para subir de nivel intenta mencionar «${missing.first()}» también."
                    } else {
                        "¡Buen trabajo! Para subir de nivel marca «Sí» en más criterios de autoevaluación."
                    }
                } else {
                    null
                }
            submitAnswer(
                ExerciseAnswer.FreeSpoken(
                    transcript = transcript,
                    durationMillis = state.freeSpeaking.durationMillis,
                    selfAssessmentScore = score,
                ),
                session?.lesson?.grammarPoints.orEmpty(),
                consumeHeart = !approved,
                correctOverride =
                    when {
                        approved -> true
                        justifiedFailure -> false
                        else -> null
                    },
                softSuccessMessage = softSuccess,
            )
        }

        /** Sin micrófono o sin permiso: avanza sin penalización (B-02, I3). */
        fun skipFreeSpeaking() {
            if (_uiState.value.feedback != null || _uiState.value.answerLocked) return
            if (currentExercise() !is Exercise.FreeSpeakingPrompt) return
            muteVoice()
            submitAnswer(
                ExerciseAnswer.FreeSpoken(transcript = "", durationMillis = 0L),
                session?.lesson?.grammarPoints.orEmpty(),
                consumeHeart = false,
                allowRetry = false,
                skipped = true,
            )
        }

        /** Reproduce la respuesta modelo del ejercicio oral (TTS, F2.5). */
        fun playModelAnswer() {
            val language = targetLanguage ?: return
            val exercise = currentExercise() as? Exercise.FreeSpeakingPrompt ?: return
            stopMicForPlayback()
            sessionState.beginPlayback()
            viewModelScope.launch {
                try {
                    ttsEngine.speak(exercise.modelAnswer, language)
                } finally {
                    sessionState.endPlayback()
                }
            }
        }

        private fun finishFreeSpeaking(
            transcript: String,
            durationMillis: Long,
        ) {
            val exercise = currentExercise() as? Exercise.FreeSpeakingPrompt ?: return
            val response =
                SpokenFreeResponse(
                    transcript = transcript,
                    durationMillis = durationMillis,
                )
            val breakdown = evaluateFreeSpeaking(exercise, response)
            _uiState.update {
                it.copy(
                    freeSpeaking =
                        it.freeSpeaking.copy(
                            recording = false,
                            transcript = transcript,
                            durationMillis = durationMillis,
                            breakdown = breakdown,
                            grammarLabels = grammarLabels(breakdown),
                        ),
                )
            }
        }

        private fun publishFreeSpeakingBreakdown(
            exercise: Exercise.FreeSpeakingPrompt,
            response: SpokenFreeResponse,
        ): FreeSpeakingFeedback {
            val raw = evaluateFreeSpeaking(exercise, response)
            // Calibración (ADR-071): ideas clave con tolerancia fonética y
            // etiquetas B1 reconocidas por patrón, sin duplicar las del curso.
            val breakdown =
                raw.copy(
                    coveredClusters =
                        maxOf(
                            raw.coveredClusters,
                            FreeSpeakingAnalyzer.keyIdeasCovered(exercise.conceptClusters, response.transcript),
                        ),
                )
            _uiState.update {
                it.copy(
                    freeSpeaking =
                        it.freeSpeaking.copy(
                            breakdown = breakdown,
                            grammarLabels =
                                (grammarLabels(breakdown) + FreeSpeakingAnalyzer.b1GrammarLabels(response.transcript))
                                    .distinct(),
                        ),
                )
            }
            return breakdown
        }

        private fun evaluateFreeSpeaking(
            exercise: Exercise.FreeSpeakingPrompt,
            response: SpokenFreeResponse,
        ): FreeSpeakingFeedback =
            FreeSpeakingHeuristicGrader.evaluate(
                exercise = exercise,
                grammarPoints = session?.lesson?.grammarPoints.orEmpty(),
                response = response,
                language = session?.course?.toLanguage ?: Language.ENGLISH,
            )

        private fun grammarLabels(feedback: FreeSpeakingFeedback): List<String> {
            val points = session?.lesson?.grammarPoints.orEmpty()
            return feedback.detectedGrammarRefs.mapNotNull { ref ->
                points.firstOrNull { point -> point.id == ref }?.label
            }
        }

        private fun currentExercise(): Exercise? = _uiState.value.exercises.getOrNull(_uiState.value.index)

        private fun amplitudeOf(rmsDb: Float): Float = ((rmsDb - SILENCE_DB) / -SILENCE_DB).coerceIn(0f, 1f)

        /** Escucha (una vez) y evalúa la repetición (SpeakRepeat). */
        fun transcribeSpoken() {
            val language = targetLanguage ?: return
            val state = _uiState.value
            val busy = state.speech.listening || state.feedback != null
            if (busy || !state.speech.speechAvailable || state.answerLocked) return
            // Corta el audio de referencia antes de abrir el micrófono: si
            // siguiera sonando, Vosk lo captaría como habla del usuario.
            ttsEngine.stop()
            sessionState.beginRecording()
            _uiState.update { it.copy(speech = it.speech.copy(listening = true, recognized = null)) }
            // Sesgo del STT hacia la frase objetivo: en repetición reduce las
            // sustituciones del reconocedor (Vosk lo usa como gramática).
            val target = (currentExercise() as? Exercise.SpeakRepeat)?.targetPhrase
            speechJob =
                viewModelScope.launch {
                    try {
                        val result = sttEngine.transcribe(language, hints = listOfNotNull(target))
                        _uiState.update {
                            it.copy(speech = it.speech.copy(listening = false, recognized = result.text.ifBlank { null }))
                        }
                        submitAnswer(ExerciseAnswer.SpokenText(result.text))
                    } finally {
                        sessionState.endRecording()
                    }
                }
        }

        /**
         * Detiene la escucha de SpeakRepeat conservando el audio pendiente: si
         * el motor atiende la parada ordenada, deja que cierre con su
         * `finalResult` y se califique; si no, cancela la captura.
         */
        fun stopSpoken() {
            if (!sttEngine.requestStop()) {
                speechJob?.cancel()
                speechJob = null
                _uiState.update { it.copy(speech = it.speech.copy(listening = false)) }
            }
        }

        /**
         * Sin STT/permiso: avanza sin penalización (B-02, I3). Si ya hubo un
         * primer intento de voz, renunciar a la segunda oportunidad cuesta la
         * penalización estándar.
         */
        fun skipSpeech() {
            val state = _uiState.value
            if (state.speech.listening || state.feedback != null || state.answerLocked) return
            // Silencia la voz 15 minutos: los siguientes ejercicios de voz se
            // omiten solos o pasan a modo escrito (B-02: sin corazón ni combo).
            muteVoice()
            submitAnswer(
                ExerciseAnswer.SpokenText(""),
                consumeHeart = false,
                allowRetry = false,
                skipped = true,
            )
        }

        /** El usuario verifica el tablero de tokens (Translate / OrderWords). */
        fun submitTokens() {
            val tokens =
                _uiState.value.tokens.chosenTokens
                    .map { token -> token.text }
            if (tokens.isNotEmpty()) submitAnswer(ExerciseAnswer.TokenSequence(tokens))
        }

        /** El usuario envía el dictado libre (ListenType). */
        fun submitTypedText() {
            val text = _uiState.value.tokens.typedText
            if (text.isNotBlank()) submitAnswer(ExerciseAnswer.TypedText(text))
        }

        /** El usuario verifica todas las parejas establecidas (MatchPairs / SemanticMatch). */
        fun submitMatchedPairs() {
            val current = _uiState.value.exercises.getOrNull(_uiState.value.index)
            val total =
                when (current) {
                    is Exercise.MatchPairs -> current.pairs.size
                    is Exercise.SemanticMatch -> current.pairs.size
                    else -> 0
                }
            if (total > 0 && _uiState.value.pairs.matched.size == total) {
                submitAnswer(ExerciseAnswer.MatchedPairs(_uiState.value.pairs.matched))
            }
        }

        /** Elige una pieza izquierda; si había una derecha, empareja (ADR-036). */
        fun selectLeft(canonicalLeft: Int) {
            val state = _uiState.value
            if (state.answerLocked || state.pairs.matched.containsKey(canonicalLeft)) return
            val right = state.pairs.selectedRight
            if (right != null) {
                pair(canonicalLeft, right)
            } else {
                _uiState.update { it.copy(pairs = it.pairs.copy(selectedLeft = canonicalLeft, selectedRight = null)) }
            }
        }

        /** Elige una pieza derecha; si había una izquierda, empareja (ADR-036). */
        fun selectRight(canonicalRight: Int) {
            val state = _uiState.value
            if (state.answerLocked || state.pairs.matched.containsValue(canonicalRight)) return
            val left = state.pairs.selectedLeft
            if (left != null) {
                pair(left, canonicalRight)
            } else {
                _uiState.update { it.copy(pairs = it.pairs.copy(selectedRight = canonicalRight, selectedLeft = null)) }
            }
        }

        /**
         * Valida el par en el instante en que se une: si es correcto queda
         * bloqueado y, al completar todos, el ejercicio se envía solo; si no,
         * se marca en rojo un instante y se cobra un corazón sin borrar los
         * pares ya acertados.
         */
        private fun pair(
            left: Int,
            right: Int,
        ) {
            val state = _uiState.value
            if (state.answerLocked || state.pairs.wrongPair != null) return
            if (state.pairs.matched.containsKey(left) || state.pairs.matched.containsValue(right)) return
            if (left == right) {
                _uiState.update {
                    it.copy(
                        pairs =
                            it.pairs.copy(
                                matched = it.pairs.matched + (left to right),
                                selectedLeft = null,
                                selectedRight = null,
                                wrongPair = null,
                            ),
                    )
                }
                val total = matchedPairCount()
                if (_uiState.value.pairs.matched.size >= total) {
                    // Pausa breve para ver cerrarse el último par en verde con
                    // su check antes de abrir el sheet de ¡Correcto!.
                    viewModelScope.launch {
                        delay(CLOSE_MATCH_DELAY_MILLIS)
                        submitMatchedPairs()
                    }
                } else if (total > 1 && _uiState.value.pairs.matched.size == total - 1) {
                    // Queda un único par: se encaja solo tras una pausa breve.
                    viewModelScope.launch {
                        delay(AUTO_COMPLETE_PAIR_MILLIS)
                        val current = _uiState.value
                        if (current.pairs.matched.size != total - 1 ||
                            current.pairs.wrongPair != null ||
                            current.answerLocked
                        ) {
                            return@launch
                        }
                        val left = (0 until total).firstOrNull { it !in current.pairs.matched } ?: return@launch
                        val right =
                            (0 until total).firstOrNull { it !in current.pairs.matched.values } ?: return@launch
                        pair(left, right)
                    }
                }
                return
            }
            _uiState.update {
                it.copy(combo = 0, pairs = it.pairs.copy(wrongPair = left to right, selectedLeft = left, selectedRight = right))
            }
            viewModelScope.launch {
                delay(MISMATCH_FLASH_MILLIS)
                _uiState.update {
                    it.copy(pairs = it.pairs.copy(wrongPair = null, selectedLeft = null, selectedRight = null))
                }
            }
            viewModelScope.launch {
                when (val hearts = consumeHeartUseCase()) {
                    is Result.Success ->
                        _uiState.update {
                            it.copy(hearts = hearts.value.hearts, result = it.result.copy(lessonCancelled = hearts.value.hearts == 0))
                        }
                    is Result.Error -> Unit
                }
            }
        }

        /** Número de pares del ejercicio actual (0 si no es de emparejar). */
        private fun matchedPairCount(): Int =
            when (val exercise = _uiState.value.exercises.getOrNull(_uiState.value.index)) {
                is Exercise.MatchPairs -> exercise.pairs.size
                is Exercise.SemanticMatch -> exercise.pairs.size
                else -> 0
            }

        /** Coloca una opción en el hueco; si estaba en otro, la traslada. */
        fun fillClozeBlank(
            blankId: String,
            option: String,
        ) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state ->
                val previousHolder =
                    state.tokens.clozeFilled.entries
                        .firstOrNull { entry -> entry.value == option }
                        ?.key
                val withoutPrevious = previousHolder?.let { state.tokens.clozeFilled - it } ?: state.tokens.clozeFilled
                state.copy(tokens = state.tokens.copy(clozeFilled = withoutPrevious + (blankId to option)))
            }
        }

        /** Libera un hueco: la opción vuelve al tablero de opciones (F2.3). */
        fun clearClozeBlank(blankId: String) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state -> state.copy(tokens = state.tokens.copy(clozeFilled = state.tokens.clozeFilled - blankId)) }
        }

        /** El usuario verifica el cloze completo (ClozeDragDrop). */
        fun submitCloze() {
            val exercise = _uiState.value.exercises.getOrNull(_uiState.value.index) as? Exercise.ClozeDragDrop
            if (exercise != null && exercise.blanks.isNotEmpty() && _uiState.value.tokens.clozeFilled.size == exercise.blanks.size) {
                submitAnswer(ExerciseAnswer.ClozeFilled(_uiState.value.tokens.clozeFilled))
            }
        }

        /** Toca una ficha concreta del tablero y la alterna (B-06). */
        fun toggleToken(id: Int) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state ->
                val board =
                    TokenBoardRules.toggle(
                        id = id,
                        board = TokenBoard(available = state.tokens.availableTokens, chosen = state.tokens.chosenTokens),
                    )
                state.copy(tokens = state.tokens.copy(chosenTokens = board.chosen, availableTokens = board.available))
            }
        }

        /** Continúa al siguiente ejercicio (o finaliza la lección). */
        fun advance() {
            val state = _uiState.value
            if (state.result.lessonCancelled) return
            if (state.feedback == null) return
            // Tras el primer fallo de voz, «Continuar» renuncia a la segunda
            // oportunidad: se aplica la penalización estándar y se muestra el
            // error final antes de avanzar.
            if (state.feedback.voiceSecondChance) {
                _uiState.update { it.copy(feedback = null, answerLocked = false, submitting = false) }
                submitAnswer(ExerciseAnswer.SpokenText(""), consumeHeart = true, allowRetry = false)
                return
            }
            val nextIndex = state.index + 1
            if (nextIndex < state.exercises.size) {
                _uiState.update { it.copy(index = nextIndex, feedback = null) }
                persistSession(_uiState.value)
                prepareExercise(nextIndex)
            } else if (!state.result.correctingMistakes && state.result.mistakes.isNotEmpty()) {
                _uiState.update { it.copy(feedback = null, result = it.result.copy(showMistakeReview = true)) }
                persistSession(_uiState.value)
            } else {
                finishLesson()
            }
        }

        /** Repite solo los ejercicios fallados antes de cerrar la lección (ADR-036). */
        fun retryMistakes() {
            val state = _uiState.value
            if (state.result.mistakes.isEmpty()) {
                finishLesson()
                return
            }
            sessionState.requeuedMistakes.clear()
            _uiState.update {
                it.copy(
                    exercises = state.result.mistakes,
                    index = 0,
                    feedback = null,
                    selectedOption = null,
                    answerLocked = false,
                    submitting = false,
                    retryCount = 0,
                    heartConsumedForExercise = false,
                    xpAwardedForExercise = false,
                    freeSpeaking = FreeSpeakingState(),
                    result = it.result.copy(correctingMistakes = true, showMistakeReview = false, mistakesCorrected = 0),
                    tokens =
                        it.tokens.copy(
                            typedText = "",
                            availableTokens = emptyList(),
                            chosenTokens = emptyList(),
                            clozeFilled = emptyMap(),
                        ),
                    speech = it.speech.copy(listening = false, recognized = null),
                    pairs = it.pairs.copy(shuffledRights = emptyList(), selectedLeft = null, selectedRight = null, matched = emptyMap()),
                )
            }
            persistSession(_uiState.value)
            prepareExercise(0)
        }

        /**
         * La X de la revisión de errores cancela la lección: la corrección es
         * obligatoria para completarla y no se guarda el XP.
         */
        fun cancelMistakeReview() {
            if (_uiState.value.result.mistakes
                    .isEmpty()
            ) {
                return
            }
            sessionState.end()
            _uiState.update {
                it.copy(result = it.result.copy(showMistakeReview = false, lessonCancelled = true))
            }
        }

        /**
         * Reintenta un ejercicio de escucha/producción sin consumir otra vida
         * (ADR-030). En dictado se conserva el texto para editarlo; en voz se
         * limpia la transcripción anterior.
         */
        fun retry() {
            val state = _uiState.value
            val feedback = state.feedback ?: return
            if (!feedback.retryAvailable || state.retryCount >= RetryPolicy.MAX_RETRIES) return
            val exercise = state.exercises.getOrNull(state.index) ?: return
            _uiState.update { current ->
                current.copy(
                    feedback = null,
                    selectedOption = null,
                    answerLocked = false,
                    submitting = false,
                    retryCount =
                        current.retryCount + 1,
                    freeSpeaking =
                        if (exercise is Exercise.FreeSpeakingPrompt) {
                            FreeSpeakingState()
                        } else {
                            current.freeSpeaking
                        },
                    tokens = current.tokens.copy(wrongTokenIds = emptySet()),
                    speech = current.speech.copy(listening = false, recognized = null),
                )
            }
        }

        /**
         * Renuncia a la segunda oportunidad del aviso cercano: pierde un
         * corazón y ve la respuesta. Re-califica la misma respuesta con el
         * intento ya consumido para reutilizar las reglas estándar.
         */
        fun revealNearMiss() {
            val state = _uiState.value
            if (state.feedback?.nearMissSecondChance != true) return
            val exercise = currentExercise() ?: return
            val answer =
                when (exercise) {
                    is Exercise.Translate,
                    is Exercise.OrderWords,
                    -> ExerciseAnswer.TokenSequence(state.tokens.chosenTokens.map { token -> token.text })
                    is Exercise.ListenType -> ExerciseAnswer.TypedText(state.tokens.typedText)
                    is Exercise.ClozeDragDrop -> ExerciseAnswer.ClozeFilled(state.tokens.clozeFilled)
                    else -> return
                }
            _uiState.update {
                it.copy(feedback = null, answerLocked = false, submitting = false, retryCount = it.retryCount + 1)
            }
            submitAnswer(answer)
        }

        /**
         * Salida anticipada (ADR-072): conserva el repaso espaciado de lo ya
         * practicado si hubo aciertos, sin marcar la lección como completada
         * ni otorgar el bono de cierre. [onLeft] se invoca al terminar.
         */
        fun leaveEarly(onLeft: () -> Unit) {
            viewModelScope.launch {
                if (_uiState.value.result.correctCount > 0) {
                    session?.let { current ->
                        reviewRepository.collectFromLesson(current.course, current.lesson)
                    }
                }
                onLeft()
            }
        }

        /** Cierra la micro-clase y empieza (o retoma) los ejercicios. */
        fun beginLesson() {
            if (_uiState.value.brief == null) return
            _uiState.update { it.copy(briefVisible = false, briefSeen = true) }
        }

        /** Reabre la micro-clase desde la cabecera "Guía" (ADR-028). */
        fun openBrief() {
            val state = _uiState.value
            if (state.brief == null || state.loading) return
            if (state.invalid || state.result.finished || state.result.lessonCancelled) return
            _uiState.update { it.copy(briefVisible = true) }
        }

        private suspend fun startLesson(session: LessonSession) {
            this.session = session
            val language = session.course.toLanguage
            targetLanguage = language
            // Punto de partida explícito de las vidas de la sesión.
            val initialHearts =
                when (val hearts = heartsRepository.current()) {
                    is Result.Success -> hearts.value.hearts
                    is Result.Error -> _uiState.value.hearts
                }
            sessionState.begin(initialHearts)
            val brief = LessonBriefBuilder.build(session.lesson)
            val guidedReading = loadGuidedReading(session)
            // Opciones en orden aleatorio en cada intento: el contenido trae
            // casi siempre la correcta primero (MultipleChoice 100%) y así se
            // aprende la respuesta, no la posición. El correctIndex se remapea
            // en el dominio para no tocar grader ni UI.
            val allExercises = session.lesson.exercises.map { exercise -> exercise.withShuffledOptions() }
            val restoredMistakeIds = savedStateHandle.get<ArrayList<String>>(LESSON_MISTAKES_KEY).orEmpty()
            val restoredMistakes =
                restoredMistakeIds.mapNotNull { id ->
                    allExercises.firstOrNull { exercise -> exercise.id.value == id }
                }
            val restoredCorrecting = savedStateHandle.get<Boolean>(LESSON_CORRECTING_KEY) ?: false
            val restoredCorrected = savedStateHandle.get<Int>(LESSON_CORRECTED_KEY) ?: 0
            val exercises =
                if (restoredCorrecting && restoredMistakes.isNotEmpty()) {
                    restoredMistakes
                } else {
                    allExercises
                }
            val restoredIndex =
                (savedStateHandle.get<Int>(LESSON_INDEX_KEY) ?: 0)
                    .coerceIn(0, (exercises.size - 1).coerceAtLeast(0))
            val restoredCorrect = savedStateHandle.get<Int>(LESSON_CORRECT_KEY) ?: 0
            val restoredIncorrect = savedStateHandle.get<Int>(LESSON_INCORRECT_KEY) ?: 0
            val restoredSkipped = savedStateHandle.get<Int>(LESSON_SKIPPED_KEY) ?: 0
            val restoredXp = savedStateHandle.get<Int>(LESSON_XP_KEY) ?: 0
            val restoredGradedIds = savedStateHandle.get<ArrayList<String>>(LESSON_GRADED_IDS_KEY).orEmpty()
            val resumed =
                savedStateHandle.contains(LESSON_INDEX_KEY) ||
                    savedStateHandle.contains(LESSON_XP_KEY)
            sessionState.gradedExercises.clear()
            sessionState.gradedExercises += restoredGradedIds
            sessionState.gradedExercises += restoredMistakes.map { exercise -> exercise.id.value }
            sessionState.finishing = false
            _uiState.update {
                it.copy(
                    loading = false,
                    lessonTitle = session.lesson.title,
                    brief = brief,
                    briefVisible = !resumed,
                    briefSeen = resumed,
                    exercises = exercises,
                    index = restoredIndex,
                    glossary = glossaryFor(session.course),
                    guidedReading = guidedReading,
                    hearts = sessionState.hearts,
                    result =
                        it.result.copy(
                            earnedXp = restoredXp,
                            totalExercises = allExercises.size,
                            correctCount = restoredCorrect,
                            incorrectCount = restoredIncorrect,
                            skippedCount = restoredSkipped,
                            score =
                                LessonAnswerRules.score(
                                    totalExercises = allExercises.size,
                                    skipped = restoredSkipped,
                                    correct = restoredCorrect,
                                ),
                            mistakes = restoredMistakes,
                            showMistakeReview = false,
                            correctingMistakes =
                                restoredCorrecting && restoredMistakes.isNotEmpty(),
                            mistakesCorrected = restoredCorrected,
                        ),
                    speech =
                        it.speech.copy(
                            audioAvailable = ttsEngine.isReadyFor(language),
                            speechAvailable = sttEngine.isReadyFor(language),
                        ),
                )
            }
            prepareExercise(restoredIndex)
            warmUpVoices()
            // El léxico preciso y sus lecturas japonesas llegan en segundo
            // plano: la lección arranca ya y los enunciados pasan a GlossedText
            // en cuanto ambos están disponibles.
            viewModelScope.launch {
                val index = lexiconRepository.indexFor(courseId)
                val readings = japaneseReadingsRepository.readingsFor(courseId)
                _uiState.update { it.copy(lexiconIndex = index, japaneseReadings = readings) }
            }
            viewModelScope.launch {
                combine(ttsEngine.readinessFor(language), sttEngine.readinessFor(language)) { tts, stt ->
                    tts to stt
                }.collect { (tts, stt) ->
                    _uiState.update { state ->
                        state.copy(
                            speech =
                                state.speech.copy(
                                    audioAvailable = ttsEngine.isReadyFor(language),
                                    speechAvailable = sttEngine.isReadyFor(language),
                                    audioLoading = tts.isWarmingUp,
                                    speechLoading = stt.isWarmingUp,
                                ),
                        )
                    }
                }
            }
        }

        /** Lectura guiada más cercana al nivel de la lección (mayor <= nivel). */
        private suspend fun loadGuidedReading(session: LessonSession): GuidedReadingExercise? {
            val readings =
                when (val loaded = coursePackRepository.guidedReadings()) {
                    is Result.Success -> loaded.value
                    is Result.Error -> emptyList()
                }
            val level = session.lesson.cefrLevel.ordinal
            return readings
                .filter { reading -> reading.cefrLevel.ordinal <= level }
                .maxByOrNull { reading -> reading.cefrLevel.ordinal }
        }

        /** Abre la lectura guiada de la lección si hay una para su nivel. */
        fun openGuidedReading() {
            if (_uiState.value.guidedReading == null) return
            _uiState.update {
                it.copy(guidedReadingVisible = true, guidedAnswers = emptyMap(), guidedWordIndex = -1)
            }
        }

        /** Cierra la lectura guiada deteniendo la voz. */
        fun closeGuidedReading() {
            stopGuidedPlayback()
            wordPronunciationPlayer.stop()
            _uiState.update { it.copy(guidedReadingVisible = false, guidedWordIndex = -1) }
        }

        /**
         * Reproduce o pausa la lectura: el [WordRangeTracker] marca la palabra
         * activa por tiempo mientras el TTS local lee el texto.
         */
        fun toggleGuidedPlayback() {
            if (_uiState.value.guidedPlaying) {
                stopGuidedPlayback()
                return
            }
            val reading = _uiState.value.guidedReading ?: return
            val language = targetLanguage ?: return
            ttsEngine.stop()
            guidedTracker = WordRangeTracker(reading.words).also { tracker -> tracker.reset() }
            guidedStartedAt = System.currentTimeMillis()
            _uiState.update { it.copy(guidedPlaying = true, guidedWordIndex = 0) }
            guidedJob =
                viewModelScope.launch {
                    val ticker =
                        launch {
                            while (isActive) {
                                val elapsed = System.currentTimeMillis() - guidedStartedAt
                                val index = guidedTracker?.onTick(elapsed, _uiState.value.guidedSpeed) ?: -1
                                _uiState.update { it.copy(guidedWordIndex = index) }
                                delay(GUIDED_TICK_MILLIS)
                            }
                        }
                    try {
                        ttsEngine.speak(reading.text, language, speed = _uiState.value.guidedSpeed)
                    } finally {
                        ticker.cancel()
                        guidedJob = null
                        _uiState.update { it.copy(guidedPlaying = false) }
                    }
                }
        }

        /** Cambia la velocidad de lectura (1x, 0.75x, 0.50x). */
        fun setGuidedSpeed(speed: Float) {
            _uiState.update { it.copy(guidedSpeed = speed) }
        }

        /** Responde una pregunta de comprensión de la lectura. */
        fun rateGuidedQuestion(
            question: Int,
            option: Int,
        ) {
            _uiState.update { it.copy(guidedAnswers = it.guidedAnswers + (question to option)) }
        }

        /** Long-press en la lectura: se pausa la voz para consultar el glosario. */
        fun pauseGuidedForGlossary() {
            stopGuidedPlayback()
        }

        /**
         * Reproduce una palabra tocada en la lectura guiada: pausa la lectura
         * en curso (misma ruta que el long-press del glosario) y pronuncia la
         * palabra sin solapar ambas voces.
         */
        fun playGuidedWord(word: String) {
            val language = targetLanguage ?: return
            val spoken = word.trim()
            if (spoken.isEmpty()) return
            pauseGuidedForGlossary()
            // La clave del token resuelto afina la cadena clip → Piper →
            // lexicón → TTS del sistema sin cambiar el texto pronunciado.
            val pronunciationKey = glossTokens(spoken).firstOrNull()?.pronunciationKey
            viewModelScope.launch {
                wordPronunciationPlayer.play(
                    WordPronunciationRequest(
                        language = language,
                        text = spoken,
                        pronunciationKey = pronunciationKey,
                    ),
                )
            }
        }

        private fun stopGuidedPlayback() {
            guidedJob?.cancel()
            guidedJob = null
            ttsEngine.stop()
            guidedTracker?.reset()
            _uiState.update { it.copy(guidedPlaying = false) }
        }

        /**
         * Glosario de la lección más el de los paquetes temáticos activos: los
         * paquetes solo rellenan términos que el curso general no define.
         */
        private suspend fun glossaryFor(course: Course): Map<String, List<String>> {
            val base = LessonGlossary.fromCourse(course)
            val extra =
                when (val packs = coursePackRepository.activeGlossary()) {
                    is Result.Success -> packs.value
                    is Result.Error -> emptyMap()
                }
            if (extra.isEmpty()) return base
            return base + extra.filterKeys { term -> term !in base }
        }

        /**
         * Tokens del glosario preciso para [text], listos para `GlossedText`.
         * Devuelve vacío sin léxico cargado: la UI conserva el glosario legado.
         * El resultado se memoiza por texto (acotado a [GLOSS_CACHE_MAX_ENTRIES])
         * y la caché se invalida al cambiar el índice, las lecturas o la lección.
         */
        fun glossTokens(text: String): List<GlossedToken> {
            val state = _uiState.value
            val index = state.lexiconIndex ?: return emptyList()
            val language = targetLanguage ?: return emptyList()
            val lessonId = session?.lesson?.id?.value
            if (glossCacheIndex !== index ||
                glossCacheReadings !== state.japaneseReadings ||
                glossCacheLessonId != lessonId
            ) {
                glossCache.clear()
                glossCacheIndex = index
                glossCacheReadings = state.japaneseReadings
                glossCacheLessonId = lessonId
            }
            glossCache[text]?.let { cached -> return cached }
            if (glossCache.size >= GLOSS_CACHE_MAX_ENTRIES) glossCache.clear()
            val tokens =
                GlossaryResolver
                    .resolve(
                        source = text,
                        language = language.isoCode,
                        index = index,
                        preferredSenseIds = preferredSenseIdsFor(index),
                        japaneseReadings = state.japaneseReadings,
                    ).tokens
                    .map { token ->
                        GlossedToken(
                            text = token.text,
                            start = token.start,
                            end = token.end,
                            pronunciationLabel = pronunciationLabel(token, language),
                            pronunciationKey = token.pronunciationKey,
                            alternatives = token.alternatives.toList(),
                        )
                    }.toList()
            glossCache[text] = tokens
            return tokens
        }

        /**
         * Etiqueta de pronunciación del token: en japonés une lectura kana y
         * romaji cuando ambos existen y difieren (`わたし · watashi`); en el
         * resto de idiomas conserva la prioridad IPA → lectura → romaji.
         */
        private fun pronunciationLabel(
            token: GlossaryToken,
            language: Language,
        ): String? =
            if (language == Language.JAPANESE) {
                listOfNotNull(token.reading, token.romaji)
                    .distinct()
                    .joinToString(separator = " · ")
                    .ifEmpty { token.ipa }
            } else {
                token.ipa ?: token.reading ?: token.romaji
            }

        /**
         * Preferencias de sentido del glosario de la lección para [index],
         * memoizadas por lección e índice para no recalcularlas en cada texto.
         */
        private fun preferredSenseIdsFor(index: LexiconIndex): Map<String, String> {
            val lesson = session?.lesson ?: return emptyMap()
            val key = lesson.id.value to index
            if (preferredSensesKey == key) return preferredSenses
            val preferred = LessonSensePreferences.preferredSenseIds(lesson, index)
            preferredSensesKey = key
            preferredSenses = preferred
            return preferred
        }

        /**
         * Pronuncia una palabra del glosario: corta antes la frase del TTS para
         * que ambas voces no se solapen.
         */
        fun playWord(
            text: String,
            pronunciationKey: String?,
        ) {
            val language = targetLanguage ?: return
            val spoken = text.trim()
            if (spoken.isEmpty()) return
            ttsEngine.stop()
            viewModelScope.launch {
                wordPronunciationPlayer.play(
                    WordPronunciationRequest(
                        language = language,
                        text = spoken,
                        pronunciationKey = pronunciationKey,
                    ),
                )
            }
        }

        /**
         * Precarga ambos motores en segundo plano (idempotente: el warmup de
         * cada motor sale de inmediato si ya está cargando o listo). Se llama
         * al crear la lección y al abrir la micro-clase «Antes de empezar».
         */
        fun warmUpVoices() {
            val language = targetLanguage ?: return
            viewModelScope.launch { ttsEngine.warmUp(language) }
            viewModelScope.launch { sttEngine.warmUp(language) }
        }

        /** Guarda el avance mínimo para sobrevivir a la muerte del proceso.
         *
         * Además del cursor, se guardan los ejercicios ya calificados y la
         * fase de corrección: al restaurar, un ejercicio que ya se había
         * calificado no vuelve a producir XP ni a mover los contadores, y la
         * revisión de errores sigue en el mismo punto (B-08).
         */
        private fun persistSession(state: LessonUiState) {
            savedStateHandle[LESSON_INDEX_KEY] = state.index
            savedStateHandle[LESSON_XP_KEY] = state.result.earnedXp
            savedStateHandle[LESSON_CORRECT_KEY] = state.result.correctCount
            savedStateHandle[LESSON_INCORRECT_KEY] = state.result.incorrectCount
            savedStateHandle[LESSON_SKIPPED_KEY] = state.result.skippedCount
            savedStateHandle[LESSON_MISTAKES_KEY] =
                ArrayList(state.result.mistakes.map { exercise -> exercise.id.value })
            savedStateHandle[LESSON_GRADED_IDS_KEY] = ArrayList(sessionState.gradedExercises)
            savedStateHandle[LESSON_CORRECTING_KEY] = state.result.correctingMistakes
            savedStateHandle[LESSON_CORRECTED_KEY] = state.result.mistakesCorrected
        }

        private fun clearPersistedSession() {
            savedStateHandle.remove<Int>(LESSON_INDEX_KEY)
            savedStateHandle.remove<Int>(LESSON_XP_KEY)
            savedStateHandle.remove<Int>(LESSON_CORRECT_KEY)
            savedStateHandle.remove<Int>(LESSON_INCORRECT_KEY)
            savedStateHandle.remove<Int>(LESSON_SKIPPED_KEY)
            savedStateHandle.remove<ArrayList<String>>(LESSON_MISTAKES_KEY)
            savedStateHandle.remove<ArrayList<String>>(LESSON_GRADED_IDS_KEY)
            savedStateHandle.remove<Boolean>(LESSON_CORRECTING_KEY)
            savedStateHandle.remove<Int>(LESSON_CORRECTED_KEY)
        }

        /** Prepara los paneles de respuesta del ejercicio `index`. */
        private fun prepareExercise(index: Int) {
            val exercise = _uiState.value.exercises.getOrNull(index) ?: return
            if (exercise is Exercise.SpeakRepeat && isVoiceMuted()) {
                // Micrófono silenciado: se omite en silencio y se sigue.
                _uiState.update { it.copy(result = it.result.copy(skippedCount = it.result.skippedCount + 1)) }
                advanceSilently(index)
                return
            }
            _uiState.update {
                it.copy(
                    feedback = null,
                    selectedOption = null,
                    answerLocked = false,
                    submitting = false,
                    retryCount = 0,
                    heartConsumedForExercise = false,
                    xpAwardedForExercise = false,
                    pairs = it.pairs.copy(selectedRight = null),
                    tokens = it.tokens.copy(typedText = "", wrongTokenIds = emptySet()),
                    speech = it.speech.copy(listening = false, recognized = null),
                )
            }
            when (exercise) {
                is Exercise.Translate ->
                    _uiState.update {
                        it.copy(
                            freeSpeaking = FreeSpeakingState(),
                            tokens =
                                it.tokens.copy(
                                    availableTokens =
                                        (exercise.correctTokens + exercise.distractorTokens)
                                            .shuffled()
                                            .mapIndexed {
                                                index,
                                                text,
                                                ->
                                                IndexedToken(index, text)
                                            },
                                    chosenTokens = emptyList(),
                                    clozeFilled = emptyMap(),
                                ),
                            pairs =
                                it.pairs.copy(
                                    shuffledRights = emptyList(),
                                    matched = emptyMap(),
                                    selectedLeft = null,
                                    selectedRight = null,
                                ),
                        )
                    }
                is Exercise.OrderWords ->
                    _uiState.update {
                        it.copy(
                            freeSpeaking = FreeSpeakingState(),
                            tokens =
                                it.tokens.copy(
                                    availableTokens =
                                        exercise.tokens
                                            .shuffled()
                                            .mapIndexed {
                                                index,
                                                text,
                                                ->
                                                IndexedToken(index, text)
                                            },
                                    chosenTokens = emptyList(),
                                    clozeFilled = emptyMap(),
                                ),
                            pairs =
                                it.pairs.copy(
                                    shuffledRights = emptyList(),
                                    matched = emptyMap(),
                                    selectedLeft = null,
                                    selectedRight = null,
                                ),
                        )
                    }
                is Exercise.MatchPairs -> preparePairs(exercise.pairs.size)
                is Exercise.SemanticMatch -> preparePairs(exercise.pairs.size)
                is Exercise.ClozeDragDrop ->
                    _uiState.update {
                        it.copy(
                            freeSpeaking = FreeSpeakingState(),
                            tokens = it.tokens.copy(availableTokens = emptyList(), chosenTokens = emptyList(), clozeFilled = emptyMap()),
                            pairs =
                                it.pairs.copy(
                                    shuffledRights = emptyList(),
                                    matched = emptyMap(),
                                    selectedLeft = null,
                                    selectedRight = null,
                                ),
                        )
                    }
                else ->
                    _uiState.update {
                        it.copy(
                            freeSpeaking = FreeSpeakingState(),
                            tokens = it.tokens.copy(availableTokens = emptyList(), chosenTokens = emptyList(), clozeFilled = emptyMap()),
                            pairs =
                                it.pairs.copy(
                                    shuffledRights = emptyList(),
                                    matched = emptyMap(),
                                    selectedLeft = null,
                                    selectedRight = null,
                                ),
                            speech = it.speech.copy(listening = false, recognized = null),
                        )
                    }
            }
        }

        private fun isVoiceMuted(): Boolean = System.currentTimeMillis() < _uiState.value.speech.voiceMutedUntilEpochMs

        /**
         * Silencia la voz y limpia la marca al expirar: el estado cambia (no el
         * reloj) para no romper la promesa de inmutabilidad que asume Compose.
         */
        private fun muteVoice() {
            val until = System.currentTimeMillis() + VOICE_MUTE_MILLIS
            _uiState.update { it.copy(speech = it.speech.copy(voiceMutedUntilEpochMs = until)) }
            viewModelScope.launch {
                delay(VOICE_MUTE_MILLIS)
                _uiState.update { state ->
                    if (state.speech.voiceMutedUntilEpochMs == until) {
                        state.copy(speech = state.speech.copy(voiceMutedUntilEpochMs = 0L))
                    } else {
                        state
                    }
                }
            }
        }

        /** Avanza sin feedback tras omitir automáticamente un ejercicio de voz. */
        private fun advanceSilently(index: Int) {
            val state = _uiState.value
            val nextIndex = index + 1
            when {
                nextIndex < state.exercises.size -> {
                    _uiState.update { it.copy(index = nextIndex, feedback = null) }
                    prepareExercise(nextIndex)
                }
                !state.result.correctingMistakes && state.result.mistakes.isNotEmpty() ->
                    _uiState.update { it.copy(feedback = null, result = it.result.copy(showMistakeReview = true)) }
                else -> finishLesson()
            }
        }

        /** Prepara el tablero de parejas de `SemanticMatch`/`MatchPairs`. */
        private fun preparePairs(total: Int) {
            _uiState.update {
                it.copy(
                    freeSpeaking = FreeSpeakingState(),
                    tokens = it.tokens.copy(availableTokens = emptyList(), chosenTokens = emptyList(), clozeFilled = emptyMap()),
                    pairs =
                        it.pairs.copy(
                            shuffledRights = List(total) { index -> index }.shuffled(),
                            matched = emptyMap(),
                            selectedLeft = null,
                            selectedRight = null,
                        ),
                )
            }
        }

        private fun submitAnswer(
            answer: ExerciseAnswer,
            grammarPoints: List<GrammarPoint> = emptyList(),
            consumeHeart: Boolean = true,
            allowRetry: Boolean = true,
            skipped: Boolean = false,
            correctOverride: Boolean? = null,
            softSuccessMessage: String? = null,
        ) {
            val state = _uiState.value
            if (state.feedback != null || state.answerLocked || state.submitting) return
            val exercise = state.exercises.getOrNull(state.index) ?: return
            val correction = state.result.correctingMistakes
            val assessment =
                LessonAnswerEvaluator.assess(
                    exercise = exercise,
                    answer = answer,
                    correction = correction,
                    skipped = skipped,
                    retryCount = state.retryCount,
                    heartConsumed = state.heartConsumedForExercise,
                    consumeHeart = consumeHeart,
                )
            _uiState.update { it.copy(submitting = true, answerLocked = true) }
            viewModelScope.launch {
                when (val result = registerAnswerUseCase(exercise, answer, grammarPoints, assessment.shouldConsumeHeart)) {
                    is Result.Success -> {
                        val outcome = result.value
                        val grading = outcome.grading
                        // Las tolerancias (dictado, voz) y el override de
                        // producción oral mandan sobre el veredicto binario.
                        val isCorrect =
                            correctOverride ?: (grading.isCorrect || assessment.dictationApproved || assessment.voiceApproved)
                        // Si la tolerancia fonética ya aprobó, no hay reintento.
                        val voiceSecondChance = assessment.firstVoiceAttempt && !isCorrect
                        val nearMissSecondChance = assessment.nearMissCandidate && !isCorrect
                        // Frase objetivo y palabras no reconocidas del aviso de voz.
                        val speakRepeatTarget = (exercise as? Exercise.SpeakRepeat)?.targetPhrase
                        val spokenTranscript = (answer as? ExerciseAnswer.SpokenText)?.transcript.orEmpty()
                        val speechTarget = speakRepeatTarget.takeIf { voiceSecondChance }
                        val missingSpeechWords =
                            speechTarget
                                ?.let { target ->
                                    VoiceRepeatRules.findMissingSpeechWords(spokenTranscript, target)
                                }.orEmpty()
                        val correctedNow = correction && isCorrect && sessionState.correctedMistakes.add(exercise.id.value)
                        // Un solo reintento por ejercicio en la revisión: si
                        // vuelve a fallar tras el re-encolado, se avanza.
                        val requeueNow =
                            correction &&
                                !skipped &&
                                !isCorrect &&
                                !voiceSecondChance &&
                                sessionState.requeuedMistakes.add(exercise.id.value)
                        // En la segunda oportunidad el ejercicio no queda
                        // calificado: el intento siguiente (o «Continuar») sí
                        // aplica la penalización estándar una sola vez.
                        val firstGrading =
                            if (voiceSecondChance || nearMissSecondChance) {
                                false
                            } else {
                                sessionState.gradedExercises.add(exercise.id.value)
                            }
                        val consumed = assessment.shouldConsumeHeart && !isCorrect
                        if (consumed && !correction) {
                            sessionState.consumeHeart()
                        }
                        val cultural = session?.let { CulturalNoteMatcher.noteFor(it.lesson, exercise) }
                        _uiState.update { current ->
                            val awardXp =
                                !skipped &&
                                    !correction &&
                                    RetryPolicy.shouldAwardXp(isCorrect, current.xpAwardedForExercise)
                            val canRetry =
                                !skipped &&
                                    !correction &&
                                    RetryPolicy.canRetry(
                                        exercise = exercise,
                                        isCorrect = isCorrect,
                                        retryCount = current.retryCount,
                                        allowRetry = allowRetry,
                                    )
                            val effects =
                                if (voiceSecondChance || nearMissSecondChance) {
                                    // Aviso suave: conserva combo y no cuenta como error.
                                    AnswerEffects(
                                        nextCombo = current.combo,
                                        correctDelta = 0,
                                        incorrectDelta = 0,
                                        addMistake = false,
                                    )
                                } else {
                                    LessonAnswerRules.effects(
                                        skipped = skipped,
                                        isCorrect = isCorrect,
                                        firstGrading = firstGrading,
                                        combo = current.combo,
                                    )
                                }
                            val skippedDelta = if (skipped) 1 else 0
                            val nextSkipped = current.result.skippedCount + skippedDelta
                            current.copy(
                                feedback =
                                    FeedbackFactory.build(
                                        FeedbackContext(
                                            exercise = exercise,
                                            grading = grading,
                                            assessment = assessment,
                                            isCorrect = isCorrect,
                                            canRetry = canRetry,
                                            skipped = skipped,
                                            voiceSecondChance = voiceSecondChance,
                                            nearMissSecondChance = nearMissSecondChance,
                                            spokenTranscript = spokenTranscript,
                                            speechTarget = speechTarget,
                                            missingSpeechWords = missingSpeechWords,
                                            speechTokens = assessment.voiceAlignment?.tokens.orEmpty(),
                                            speechAccuracyPercent =
                                                ((assessment.voiceAlignment?.accuracy ?: 0f) * 100).roundToInt(),
                                            culturalNote = cultural,
                                            softSuccess = softSuccessMessage,
                                            grammarPoints = session?.lesson?.grammarPoints.orEmpty(),
                                        ),
                                    ),
                                xpAwardedForExercise =
                                    current.xpAwardedForExercise || (isCorrect && !skipped),
                                // La remediación no toca corazones (ni cobros ni
                                // incrementos fantasma por regeneración).
                                hearts = if (correction) current.hearts else sessionState.hearts,
                                exercises =
                                    if (requeueNow) {
                                        current.exercises + exercise
                                    } else {
                                        current.exercises
                                    },
                                combo = effects.nextCombo,
                                answerLocked = true,
                                submitting = false,
                                heartConsumedForExercise =
                                    current.heartConsumedForExercise || consumed,
                                result =
                                    current.result.copy(
                                        maxCombo = maxOf(current.result.maxCombo, effects.nextCombo),
                                        earnedXp = LessonScoring.awardXp(current.result.earnedXp, awardXp),
                                        correctCount =
                                            current.result.correctCount + effects.correctDelta,
                                        incorrectCount =
                                            current.result.incorrectCount + effects.incorrectDelta,
                                        skippedCount = nextSkipped,
                                        score =
                                            LessonAnswerRules.score(
                                                totalExercises = current.result.totalExercises,
                                                skipped = nextSkipped,
                                                correct = current.result.correctCount + effects.correctDelta,
                                            ),
                                        mistakes =
                                            if (effects.addMistake) {
                                                current.result.mistakes + exercise
                                            } else {
                                                current.result.mistakes
                                            },
                                        lessonCancelled = outcome.lessonCancelled || (consumed && !correction && sessionState.hearts == 0),
                                        mistakesCorrected =
                                            current.result.mistakesCorrected + if (correctedNow) 1 else 0,
                                    ),
                                tokens =
                                    current.tokens.copy(
                                        wrongTokenIds =
                                            if (isCorrect || skipped) {
                                                emptySet()
                                            } else {
                                                assessment.comparison
                                                    ?.wrongUserIndexes
                                                    ?.mapNotNull { index ->
                                                        current.tokens.chosenTokens
                                                            .getOrNull(index)
                                                            ?.id
                                                    }?.toSet()
                                                    .orEmpty()
                                            },
                                    ),
                            )
                        }
                        maybeRecoverHeart()
                        persistSession(_uiState.value)
                        // En revisión, omitir no deja un banner: pasa al siguiente.
                        if (skipped && correction) advance()
                        if (!correction && !skipped && exercise is Exercise.FreeSpeakingPrompt) {
                            recordSpeakingMetrics(answer)
                        }
                    }
                    is Result.Error ->
                        _uiState.update {
                            it.copy(invalid = true, loading = false, submitting = false, answerLocked = false)
                        }
                }
            }
        }

        /**
         * Persiste la métrica oral del intento (ADR-050). La escritura es
         * best-effort: un fallo de Room no invalida la respuesta ya calificada.
         */
        private suspend fun recordSpeakingMetrics(answer: ExerciseAnswer) {
            val feedback = _uiState.value.freeSpeaking.breakdown ?: return
            if (feedback.wpm <= 0.0) return
            val spoken = answer as? ExerciseAnswer.FreeSpoken
            val score =
                spoken?.selfAssessmentScore?.toFloat()
                    ?: if (feedback.totalClusters > 0) {
                        feedback.coveredClusters.toFloat() / feedback.totalClusters
                    } else {
                        0f
                    }
            progressRepository.recordSpeakingMetrics(
                lessonId = LessonId(lessonId),
                wpm = feedback.wpm.toFloat(),
                score = score,
                passed = feedback.passes,
            )
        }

        /**
         * Recupera un corazón por cada múltiplo de
         * [ComboRules.STREAK_FOR_HEART_RECOVERY] aciertos seguidos (ADR-025):
         * se persiste con [recoverHeartUseCase] y se pulsa el HUD.
         */
        private suspend fun maybeRecoverHeart() {
            val state = _uiState.value
            // En la remediación no se tocan corazones, ni por racha.
            if (state.result.correctingMistakes) return
            if (!ComboRules.shouldRecoverHeart(state.combo, state.hearts, HEARTS_MAX)) return
            val hearts = recoverHeartUseCase()
            if (hearts is Result.Success) {
                sessionState.recoverHeart()
                _uiState.update {
                    it.copy(hearts = sessionState.hearts, heartRecoveredPulse = it.heartRecoveredPulse + 1)
                }
            }
        }

        private fun finishLesson() {
            val state = _uiState.value
            if (sessionState.finishing || state.result.lessonCancelled || state.result.finished) return
            sessionState.finishing = true
            sessionState.end()
            val accuracy =
                LessonScoring.calculateAccuracy(
                    totalExercises = (state.result.totalExercises - state.result.skippedCount).coerceAtLeast(0),
                    firstTryCorrect = state.result.correctCount,
                    mistakesCorrected = state.result.mistakesCorrected,
                )
            val passed = LessonScoring.isLessonPassed(accuracy)
            val earnedXp = LessonScoring.finalXp(state.result.earnedXp, cancelled = state.result.lessonCancelled)
            val scorePercent = (accuracy * 100).roundToInt()
            viewModelScope.launch {
                // Una lección no aprobada no marca el nodo como completado ni
                // desbloquea el siguiente: el camino se queda en progreso. Su XP
                // tampoco se persiste (el resumen no lo anuncia).
                var habitStreak: Int? = null
                var habitXp: Int? = null
                var habitDue: Int? = null
                var reviewWords: List<String>? = null
                if (passed) {
                    completeLessonUseCase(LessonId(lessonId), earnedXp, scorePercent)
                    session?.let { current ->
                        reviewRepository.collectFromLesson(current.course, current.lesson)
                    }
                    // Bucle de hábito con datos reales ya persistidos: racha
                    // vigente, XP del día (incluye el earnedXp recién sumado) y
                    // tarjetas vencidas para el puente al tab Repaso.
                    habitStreak = progressRepository.observeStreak().first().current
                    habitXp =
                        progressRepository
                            .observeDailyActivity()
                            .first()
                            .maxByOrNull { activity -> activity.epochDay }
                            ?.xpEarned ?: 0
                    habitDue = reviewRepository.observeDueCount(CourseId(courseId)).first()
                    // Palabras de la lección que quedaron programadas en
                    // word_progress para el repaso espaciado.
                    reviewWords =
                        session
                            ?.let { current ->
                                VocabularyExtractor
                                    .fromLesson(current.lesson, current.course.toLanguage)
                                    .map { pair -> pair.source.trim() }
                                    .filter { word -> word.isNotBlank() }
                                    .distinct()
                                    .take(MAX_REVIEW_WORDS)
                            }.orEmpty()
                }
                _uiState.update {
                    it.copy(
                        // Mismo valor que se acaba de persistir: el resumen y la
                        // racha/XP total no pueden discrepar (ADR-025).
                        feedback = null,
                        result =
                            it.result.copy(
                                earnedXp = earnedXp,
                                finished = true,
                                passed = passed,
                                accuracy = accuracy,
                                streakDays = habitStreak ?: it.result.streakDays,
                                dailyXp = habitXp ?: it.result.dailyXp,
                                dailyXpGoal = if (habitXp != null) DEFAULT_DAILY_XP_GOAL else it.result.dailyXpGoal,
                                dueReviews = habitDue ?: it.result.dueReviews,
                                reviewWords = reviewWords ?: it.result.reviewWords,
                                showMistakeReview = false,
                                score =
                                    LessonAnswerRules.score(
                                        totalExercises = it.result.totalExercises,
                                        skipped = it.result.skippedCount,
                                        correct = it.result.correctCount,
                                    ),
                            ),
                    )
                }
                clearPersistedSession()
                sessionState.finishing = false
            }
        }

        /**
         * Reinicia la lección tras un intento no aprobado: descarta la sesión
         * guardada y la recarga desde el contenido, sin pasar por la
         * micro-clase.
         */
        fun retakeLesson() {
            clearPersistedSession()
            sessionState.gradedExercises.clear()
            sessionState.correctedMistakes.clear()
            sessionState.finishing = false
            _uiState.update {
                it.copy(
                    loading = true,
                    feedback = null,
                    combo = 0,
                    heartRecoveredPulse = 0,
                    result =
                        it.result.copy(
                            finished = false,
                            showMistakeReview = false,
                            correctingMistakes = false,
                            mistakes = emptyList(),
                            mistakesCorrected = 0,
                            passed = true,
                            accuracy = 0f,
                        ),
                    pairs = it.pairs.copy(wrongPair = null),
                )
            }
            viewModelScope.launch {
                when (val result = startLessonUseCase(CourseId(courseId), LessonId(lessonId))) {
                    is Result.Success -> {
                        startLesson(result.value)
                        _uiState.update { it.copy(briefVisible = false, briefSeen = true) }
                    }
                    is Result.Error -> _uiState.update { it.copy(loading = false, invalid = true) }
                }
            }
        }

        override fun onCleared() {
            wordPronunciationPlayer.stop()
            super.onCleared()
        }

        companion object {
            const val LESSON_COURSE_KEY = "courseId"
            const val LESSON_ID_KEY = "lessonId"
            private const val LESSON_INDEX_KEY = "lessonIndex"
            private const val LESSON_XP_KEY = "lessonXp"
            private const val LESSON_CORRECT_KEY = "lessonCorrect"
            private const val LESSON_INCORRECT_KEY = "lessonIncorrect"
            private const val LESSON_SKIPPED_KEY = "lessonSkipped"
            private const val LESSON_MISTAKES_KEY = "lessonMistakes"
            private const val LESSON_GRADED_IDS_KEY = "lessonGradedIds"
            private const val LESSON_CORRECTING_KEY = "lessonCorrectingMistakes"
            private const val LESSON_CORRECTED_KEY = "lessonMistakesCorrected"
            private const val NORMAL_PLAYBACK_SPEED = 1.0f
            private const val SILENCE_DB = -60f
            private const val WAVE_BARS = 48
            private const val MAX_SELF_ASSESSMENT_LEVEL = 2
            private const val MISMATCH_FLASH_MILLIS = 350L
            private const val VOICE_MUTE_MILLIS = 15 * 60_000L
            private const val CLOSE_MATCH_DELAY_MILLIS = 400L
            private const val AUTO_COMPLETE_PAIR_MILLIS = 300L
            private const val GUIDED_TICK_MILLIS = 50L
            private const val MAX_REVIEW_WORDS = 12

            /** Tope de la memoización de `glossTokens`: al llenarse se vacía. */
            private const val GLOSS_CACHE_MAX_ENTRIES = 256
        }
    }
