package dev.linguago.feature.lesson

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.linguago.core.audio.RecordingMode
import dev.linguago.core.audio.SttEngine
import dev.linguago.core.audio.TtsEngine
import dev.linguago.core.audio.isWarmingUp
import dev.linguago.core.common.Result
import dev.linguago.core.domain.hearts.HEARTS_MAX
import dev.linguago.core.domain.logic.AnswerKey
import dev.linguago.core.domain.logic.CulturalNoteMatcher
import dev.linguago.core.domain.logic.FreeSpeakingFeedback
import dev.linguago.core.domain.logic.FreeSpeakingHeuristicGrader
import dev.linguago.core.domain.logic.GradingResult
import dev.linguago.core.domain.logic.LessonGlossary
import dev.linguago.core.domain.logic.RetryPolicy
import dev.linguago.core.domain.logic.SpokenFreeResponse
import dev.linguago.core.domain.logic.answerKey
import dev.linguago.core.domain.logic.withShuffledOptions
import dev.linguago.core.domain.model.CourseId
import dev.linguago.core.domain.model.DEFAULT_DAILY_XP_GOAL
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.GrammarPoint
import dev.linguago.core.domain.model.Language
import dev.linguago.core.domain.model.LessonId
import dev.linguago.core.domain.model.LessonSession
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/** Feedback de la respuesta evaluada, visible hasta que el usuario avanza. */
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
data class IndexedToken(
    val id: Int,
    val text: String,
)

/**
 * Estado del motor de lección (ADR-002: FSM). `exercises` nunca cambia
 * durante la sesión; lo mutable es el índice actual, los paneles de
 * respuesta (tokens/parejas) y el feedback. Las vidas son una penalización
 * no bloqueante (ADR-025): a 0 la lección se cancela y no se guarda su XP.
 */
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
    val earnedXp: Int = 0,
    /** Aciertos consecutivos de la sesión (ADR-033); no se persiste. */
    val combo: Int = 0,
    /** `true` mientras el TTS suspendido está reproduciendo (ADR-033). */
    val speaking: Boolean = false,
    val feedback: ExerciseFeedback? = null,
    /** Opción elegida por el usuario para pintar el estado correcto/incorrecto. */
    val selectedOption: Int? = null,
    /** Texto del dictado, propiedad del ViewModel para poder reintentar. */
    val typedText: String = "",
    /** Bloquea los controles de respuesta mientras se muestra el feedback. */
    val answerLocked: Boolean = false,
    /** Evita dobles envíos mientras el grader está en curso. */
    val submitting: Boolean = false,
    /** Reintentos usados en el ejercicio actual (máximo uno, ADR-030). */
    val retryCount: Int = 0,
    /** La vida del ejercicio ya se consumió; los reintentos no cuestan otra. */
    val heartConsumedForExercise: Boolean = false,
    /** El XP del ejercicio ya se otorgó; no se duplica al reintentar. */
    val xpAwardedForExercise: Boolean = false,
    val finished: Boolean = false,
    /** Vidas vigentes; se actualizan al responder (ADR-025). */
    val hearts: Int = HEARTS_MAX,
    /** `true` cuando el jugador se quedó sin vidas y la lección no se guarda. */
    val lessonCancelled: Boolean = false,
    // Tablero de tokens (Translate / OrderWords)
    val availableTokens: List<IndexedToken> = emptyList(),
    val chosenTokens: List<IndexedToken> = emptyList(),
    // Parejas (MatchPairs): orden de dibujo de las derechas + estado de asocio
    val shuffledRights: List<Int> = emptyList(),
    val selectedLeft: Int? = null,
    val selectedRight: Int? = null,
    val matched: Map<Int, Int> = emptyMap(),
    // Glosario de apoyo (ADR-036): palabra en idioma meta → traducción de origen.
    val glossary: Map<String, List<String>> = emptyMap(),
    // Resultado de la sesión (ADR-036): primer intento por ejercicio.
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
    // Cloze (ClozeDragDrop, F2.3): hueco id → opción colocada.
    val clozeFilled: Map<String, String> = emptyMap(),
    // Producción oral libre (FreeSpeakingPrompt, F2.5).
    val freeSpeaking: FreeSpeakingState = FreeSpeakingState(),
    // Audio (Fase 2): disponibilidad de voz en el dispositivo ejercicios listen.
    val audioAvailable: Boolean = false,
    // Voz del usuario (SpeakRepeat, Fase 2.3).
    val speechAvailable: Boolean = false,
    // Warmup de motores (F2.1): la UI avisa sin bloquear (I3).
    val audioLoading: Boolean = false,
    val speechLoading: Boolean = false,
    val listening: Boolean = false,
    val recognized: String? = null,
    /** Intentos de voz del ejercicio actual (0 = ninguno, 1 = segunda oportunidad). */
    val currentVoiceAttempts: Int = 0,
    /** Intentos calificados del ejercicio actual (0 = primero). */
    val currentAttempt: Int = 0,
    /** Fichas del usuario fuera de la LCS esperada: solo esas se marcan en rojo. */
    val wrongTokenIds: Set<Int> = emptySet(),
    /** Token efímero: cada incremento pulsa el contador de vidas con el badge +1. */
    val heartRecoveredPulse: Int = 0,
    /** Par izquierda-derecha fallado en el tablero de emparejar (flash transitorio). */
    val wrongPair: Pair<Int, Int>? = null,
    /** XP ganado hoy (incluye la lección recién aprobada) para el bucle de hábito. */
    val dailyXp: Int = 0,
    /** Meta diaria de XP mostrada en el cierre. */
    val dailyXpGoal: Int = DEFAULT_DAILY_XP_GOAL,
    /** Días de racha activos al cerrar la lección. */
    val streakDays: Int = 0,
    /** Tarjetas vencidas del curso al cerrar (puente al tab Repaso). */
    val dueReviews: Int = 0,
    /** El micrófono queda silenciado hasta este epoch (ms); 0 = activo. */
    val voiceMutedUntilEpochMs: Long = 0L,
) {
    /** Voz silenciada temporalmente: se omite SpeakRepeat o se escribe la respuesta. */
    val voiceMuted: Boolean
        get() = System.currentTimeMillis() < voiceMutedUntilEpochMs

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
        private val sttEngine: SttEngine,
        private val reviewRepository: ReviewRepository,
        private val progressRepository: ProgressRepository,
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
        private val gradedExercises = mutableSetOf<String>()
        private val correctedMistakes = mutableSetOf<String>()
        private val requeuedMistakes = mutableSetOf<String>()

        /** Vidas de la sesión: solo cambian por acciones explícitas de la lección. */
        private var sessionHearts: Int = HEARTS_MAX

        /** `true` mientras la lección corre: ignora la regeneración pasiva del flujo. */
        private var sessionActive: Boolean = false
        private var finishing = false

        init {
            viewModelScope.launch {
                observeHeartsUseCase().collect { hearts ->
                    _uiState.update { state ->
                        // Con la lección activa no se sobrescriben los corazones:
                        // la regeneración pasiva por tiempo no entra al HUD. Solo
                        // cambian por -1 al fallar o +1 al recuperar por racha.
                        if (sessionActive) state else state.copy(hearts = hearts.hearts)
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
            _uiState.update { it.copy(typedText = text) }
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
            viewModelScope.launch {
                _uiState.update { it.copy(speaking = true) }
                try {
                    ttsEngine.speak(audioText, language, speed)
                } finally {
                    _uiState.update { it.copy(speaking = false) }
                }
            }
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
            if (busy || !state.speechAvailable || state.answerLocked) return
            // Sin audio de referencia sonando durante la toma.
            ttsEngine.stop()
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
                it.copy(
                    // Conserva lo escrito: «Editar respuesta» devuelve al campo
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
            _uiState.update {
                it.copy(voiceMutedUntilEpochMs = System.currentTimeMillis() + VOICE_MUTE_MILLIS)
            }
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
            viewModelScope.launch { ttsEngine.speak(exercise.modelAnswer, language) }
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
            val busy = state.listening || state.feedback != null
            if (busy || !state.speechAvailable || state.answerLocked) return
            // Corta el audio de referencia antes de abrir el micrófono: si
            // siguiera sonando, Vosk lo captaría como habla del usuario.
            ttsEngine.stop()
            _uiState.update { it.copy(listening = true, recognized = null) }
            // Sesgo del STT hacia la frase objetivo: en repetición reduce las
            // sustituciones del reconocedor (Vosk lo usa como gramática).
            val target = (currentExercise() as? Exercise.SpeakRepeat)?.targetPhrase
            speechJob =
                viewModelScope.launch {
                    val result = sttEngine.transcribe(language, hints = listOfNotNull(target))
                    _uiState.update { it.copy(listening = false, recognized = result.text.ifBlank { null }) }
                    submitAnswer(ExerciseAnswer.SpokenText(result.text))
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
                _uiState.update { it.copy(listening = false) }
            }
        }

        /**
         * Sin STT/permiso: avanza sin penalización (B-02, I3). Si ya hubo un
         * primer intento de voz, renunciar a la segunda oportunidad cuesta la
         * penalización estándar.
         */
        fun skipSpeech() {
            val state = _uiState.value
            if (state.listening || state.feedback != null || state.answerLocked) return
            // Silencia la voz 15 minutos: los siguientes ejercicios de voz se
            // omiten solos o pasan a modo escrito (B-02: sin corazón ni combo).
            _uiState.update {
                it.copy(voiceMutedUntilEpochMs = System.currentTimeMillis() + VOICE_MUTE_MILLIS)
            }
            submitAnswer(
                ExerciseAnswer.SpokenText(""),
                consumeHeart = false,
                allowRetry = false,
                skipped = true,
            )
        }

        /** El usuario verifica el tablero de tokens (Translate / OrderWords). */
        fun submitTokens() {
            val tokens = _uiState.value.chosenTokens.map { token -> token.text }
            if (tokens.isNotEmpty()) submitAnswer(ExerciseAnswer.TokenSequence(tokens))
        }

        /** El usuario envía el dictado libre (ListenType). */
        fun submitTypedText() {
            val text = _uiState.value.typedText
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
            if (total > 0 && _uiState.value.matched.size == total) {
                submitAnswer(ExerciseAnswer.MatchedPairs(_uiState.value.matched))
            }
        }

        /** Elige una pieza izquierda; si había una derecha, empareja (ADR-036). */
        fun selectLeft(canonicalLeft: Int) {
            val state = _uiState.value
            if (state.answerLocked || state.matched.containsKey(canonicalLeft)) return
            val right = state.selectedRight
            if (right != null) {
                pair(canonicalLeft, right)
            } else {
                _uiState.update { it.copy(selectedLeft = canonicalLeft, selectedRight = null) }
            }
        }

        /** Elige una pieza derecha; si había una izquierda, empareja (ADR-036). */
        fun selectRight(canonicalRight: Int) {
            val state = _uiState.value
            if (state.answerLocked || state.matched.containsValue(canonicalRight)) return
            val left = state.selectedLeft
            if (left != null) {
                pair(left, canonicalRight)
            } else {
                _uiState.update { it.copy(selectedRight = canonicalRight, selectedLeft = null) }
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
            if (state.answerLocked || state.wrongPair != null) return
            if (state.matched.containsKey(left) || state.matched.containsValue(right)) return
            if (left == right) {
                _uiState.update {
                    it.copy(
                        matched = it.matched + (left to right),
                        selectedLeft = null,
                        selectedRight = null,
                        wrongPair = null,
                    )
                }
                if (_uiState.value.matched.size >= matchedPairCount()) {
                    // Pausa breve para ver cerrarse el último par en verde con
                    // su check antes de abrir el sheet de ¡Correcto!.
                    viewModelScope.launch {
                        delay(CLOSE_MATCH_DELAY_MILLIS)
                        submitMatchedPairs()
                    }
                }
                return
            }
            _uiState.update {
                it.copy(
                    wrongPair = left to right,
                    selectedLeft = left,
                    selectedRight = right,
                    combo = 0,
                )
            }
            viewModelScope.launch {
                delay(MISMATCH_FLASH_MILLIS)
                _uiState.update {
                    it.copy(
                        wrongPair = null,
                        selectedLeft = null,
                        selectedRight = null,
                    )
                }
            }
            viewModelScope.launch {
                when (val hearts = consumeHeartUseCase()) {
                    is Result.Success ->
                        _uiState.update {
                            it.copy(
                                hearts = hearts.value.hearts,
                                lessonCancelled = hearts.value.hearts == 0,
                            )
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

        /** Separa una pareja ya encajada para poder reasignarla (ADR-029). */
        fun unpair(canonicalLeft: Int) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state ->
                state.copy(
                    matched = state.matched - canonicalLeft,
                    selectedLeft = null,
                    selectedRight = null,
                )
            }
        }

        /** Coloca una opción en el hueco; si estaba en otro, la traslada. */
        fun fillClozeBlank(
            blankId: String,
            option: String,
        ) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state ->
                val previousHolder =
                    state.clozeFilled.entries
                        .firstOrNull { entry -> entry.value == option }
                        ?.key
                val withoutPrevious = previousHolder?.let { state.clozeFilled - it } ?: state.clozeFilled
                state.copy(clozeFilled = withoutPrevious + (blankId to option))
            }
        }

        /** Libera un hueco: la opción vuelve al tablero de opciones (F2.3). */
        fun clearClozeBlank(blankId: String) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state -> state.copy(clozeFilled = state.clozeFilled - blankId) }
        }

        /** El usuario verifica el cloze completo (ClozeDragDrop). */
        fun submitCloze() {
            val exercise = _uiState.value.exercises.getOrNull(_uiState.value.index) as? Exercise.ClozeDragDrop
            if (exercise != null && exercise.blanks.isNotEmpty() && _uiState.value.clozeFilled.size == exercise.blanks.size) {
                submitAnswer(ExerciseAnswer.ClozeFilled(_uiState.value.clozeFilled))
            }
        }

        /** Toca una ficha concreta del tablero y la alterna (B-06). */
        fun toggleToken(id: Int) {
            if (_uiState.value.answerLocked) return
            _uiState.update { state ->
                val board =
                    TokenBoardRules.toggle(
                        id = id,
                        board = TokenBoard(available = state.availableTokens, chosen = state.chosenTokens),
                    )
                state.copy(
                    chosenTokens = board.chosen,
                    availableTokens = board.available,
                )
            }
        }

        /** Continúa al siguiente ejercicio (o finaliza la lección). */
        fun advance() {
            val state = _uiState.value
            if (state.lessonCancelled) return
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
            } else if (!state.correctingMistakes && state.mistakes.isNotEmpty()) {
                _uiState.update { it.copy(showMistakeReview = true, feedback = null) }
                persistSession(_uiState.value)
            } else {
                finishLesson()
            }
        }

        /** Repite solo los ejercicios fallados antes de cerrar la lección (ADR-036). */
        fun retryMistakes() {
            val state = _uiState.value
            if (state.mistakes.isEmpty()) {
                finishLesson()
                return
            }
            requeuedMistakes.clear()
            _uiState.update {
                it.copy(
                    exercises = state.mistakes,
                    index = 0,
                    correctingMistakes = true,
                    showMistakeReview = false,
                    feedback = null,
                    selectedOption = null,
                    typedText = "",
                    answerLocked = false,
                    submitting = false,
                    retryCount = 0,
                    heartConsumedForExercise = false,
                    xpAwardedForExercise = false,
                    mistakesCorrected = 0,
                    listening = false,
                    recognized = null,
                    availableTokens = emptyList(),
                    chosenTokens = emptyList(),
                    shuffledRights = emptyList(),
                    selectedLeft = null,
                    selectedRight = null,
                    matched = emptyMap(),
                    clozeFilled = emptyMap(),
                    freeSpeaking = FreeSpeakingState(),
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
            if (_uiState.value.mistakes.isEmpty()) return
            sessionActive = false
            _uiState.update {
                it.copy(
                    showMistakeReview = false,
                    lessonCancelled = true,
                )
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
                    retryCount = current.retryCount + 1,
                    wrongTokenIds = emptySet(),
                    listening = false,
                    recognized = null,
                    freeSpeaking =
                        if (exercise is Exercise.FreeSpeakingPrompt) {
                            FreeSpeakingState()
                        } else {
                            current.freeSpeaking
                        },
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
                    -> ExerciseAnswer.TokenSequence(state.chosenTokens.map { token -> token.text })
                    is Exercise.ListenType -> ExerciseAnswer.TypedText(state.typedText)
                    is Exercise.ClozeDragDrop -> ExerciseAnswer.ClozeFilled(state.clozeFilled)
                    else -> return
                }
            _uiState.update {
                it.copy(
                    feedback = null,
                    answerLocked = false,
                    submitting = false,
                    currentAttempt = 1,
                )
            }
            submitAnswer(answer)
        }

        /** Renuncia al reintento y revela la respuesta correcta (ADR-030). */
        fun revealAnswer() {
            val state = _uiState.value
            val feedback = state.feedback ?: return
            if (!feedback.retryAvailable || feedback.correctAnswer != null) return
            val exercise = state.exercises.getOrNull(state.index) ?: return
            _uiState.update {
                it.copy(
                    feedback =
                        feedback.copy(
                            correctAnswer = exercise.answerKey(),
                            retryAvailable = false,
                        ),
                )
            }
        }

        /**
         * Salida anticipada (ADR-072): conserva el repaso espaciado de lo ya
         * practicado si hubo aciertos, sin marcar la lección como completada
         * ni otorgar el bono de cierre. [onLeft] se invoca al terminar.
         */
        fun leaveEarly(onLeft: () -> Unit) {
            viewModelScope.launch {
                if (_uiState.value.correctCount > 0) {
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
            if (state.invalid || state.finished || state.lessonCancelled) return
            _uiState.update { it.copy(briefVisible = true) }
        }

        private suspend fun startLesson(session: LessonSession) {
            this.session = session
            val language = session.course.toLanguage
            targetLanguage = language
            // Punto de partida explícito de las vidas de la sesión.
            sessionHearts =
                when (val hearts = heartsRepository.current()) {
                    is Result.Success -> hearts.value.hearts
                    is Result.Error -> _uiState.value.hearts
                }
            sessionActive = true
            val brief = LessonBriefBuilder.build(session.lesson)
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
            gradedExercises.clear()
            gradedExercises += restoredGradedIds
            gradedExercises += restoredMistakes.map { exercise -> exercise.id.value }
            finishing = false
            _uiState.update {
                it.copy(
                    loading = false,
                    lessonTitle = session.lesson.title,
                    brief = brief,
                    briefVisible = !resumed,
                    briefSeen = resumed,
                    exercises = exercises,
                    index = restoredIndex,
                    earnedXp = restoredXp,
                    glossary = LessonGlossary.fromCourse(session.course),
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
                    correctingMistakes = restoredCorrecting && restoredMistakes.isNotEmpty(),
                    mistakesCorrected = restoredCorrected,
                    audioAvailable = ttsEngine.isReadyFor(language),
                    speechAvailable = sttEngine.isReadyFor(language),
                    hearts = sessionHearts,
                )
            }
            prepareExercise(restoredIndex)
            warmUpVoices()
            viewModelScope.launch {
                combine(ttsEngine.stateFor(language), sttEngine.stateFor(language)) { tts, stt ->
                    tts to stt
                }.collect { (tts, stt) ->
                    _uiState.update { state ->
                        state.copy(
                            audioAvailable = ttsEngine.isReadyFor(language),
                            speechAvailable = sttEngine.isReadyFor(language),
                            audioLoading = tts.isWarmingUp,
                            speechLoading = stt.isWarmingUp,
                        )
                    }
                }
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
            savedStateHandle[LESSON_XP_KEY] = state.earnedXp
            savedStateHandle[LESSON_CORRECT_KEY] = state.correctCount
            savedStateHandle[LESSON_INCORRECT_KEY] = state.incorrectCount
            savedStateHandle[LESSON_SKIPPED_KEY] = state.skippedCount
            savedStateHandle[LESSON_MISTAKES_KEY] =
                ArrayList(state.mistakes.map { exercise -> exercise.id.value })
            savedStateHandle[LESSON_GRADED_IDS_KEY] = ArrayList(gradedExercises)
            savedStateHandle[LESSON_CORRECTING_KEY] = state.correctingMistakes
            savedStateHandle[LESSON_CORRECTED_KEY] = state.mistakesCorrected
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
                _uiState.update { it.copy(skippedCount = it.skippedCount + 1) }
                advanceSilently(index)
                return
            }
            _uiState.update {
                it.copy(
                    feedback = null,
                    selectedOption = null,
                    selectedRight = null,
                    typedText = "",
                    answerLocked = false,
                    submitting = false,
                    retryCount = 0,
                    heartConsumedForExercise = false,
                    xpAwardedForExercise = false,
                    listening = false,
                    recognized = null,
                    currentVoiceAttempts = 0,
                    currentAttempt = 0,
                    wrongTokenIds = emptySet(),
                )
            }
            when (exercise) {
                is Exercise.Translate ->
                    _uiState.update {
                        it.copy(
                            availableTokens =
                                (exercise.correctTokens + exercise.distractorTokens)
                                    .shuffled()
                                    .mapIndexed { index, text -> IndexedToken(index, text) },
                            chosenTokens = emptyList(),
                            shuffledRights = emptyList(),
                            matched = emptyMap(),
                            clozeFilled = emptyMap(),
                            freeSpeaking = FreeSpeakingState(),
                            selectedLeft = null,
                            selectedRight = null,
                        )
                    }
                is Exercise.OrderWords ->
                    _uiState.update {
                        it.copy(
                            availableTokens =
                                exercise.tokens
                                    .shuffled()
                                    .mapIndexed { index, text -> IndexedToken(index, text) },
                            chosenTokens = emptyList(),
                            shuffledRights = emptyList(),
                            matched = emptyMap(),
                            clozeFilled = emptyMap(),
                            freeSpeaking = FreeSpeakingState(),
                            selectedLeft = null,
                            selectedRight = null,
                        )
                    }
                is Exercise.MatchPairs -> preparePairs(exercise.pairs.size)
                is Exercise.SemanticMatch -> preparePairs(exercise.pairs.size)
                is Exercise.ClozeDragDrop ->
                    _uiState.update {
                        it.copy(
                            availableTokens = emptyList(),
                            chosenTokens = emptyList(),
                            shuffledRights = emptyList(),
                            matched = emptyMap(),
                            clozeFilled = emptyMap(),
                            freeSpeaking = FreeSpeakingState(),
                            selectedLeft = null,
                            selectedRight = null,
                        )
                    }
                else ->
                    _uiState.update {
                        it.copy(
                            availableTokens = emptyList(),
                            chosenTokens = emptyList(),
                            shuffledRights = emptyList(),
                            matched = emptyMap(),
                            clozeFilled = emptyMap(),
                            freeSpeaking = FreeSpeakingState(),
                            selectedLeft = null,
                            selectedRight = null,
                            listening = false,
                            recognized = null,
                        )
                    }
            }
        }

        private fun isVoiceMuted(): Boolean = System.currentTimeMillis() < _uiState.value.voiceMutedUntilEpochMs

        /** Avanza sin feedback tras omitir automáticamente un ejercicio de voz. */
        private fun advanceSilently(index: Int) {
            val state = _uiState.value
            val nextIndex = index + 1
            when {
                nextIndex < state.exercises.size -> {
                    _uiState.update { it.copy(index = nextIndex, feedback = null) }
                    prepareExercise(nextIndex)
                }
                !state.correctingMistakes && state.mistakes.isNotEmpty() ->
                    _uiState.update { it.copy(showMistakeReview = true, feedback = null) }
                else -> finishLesson()
            }
        }

        /** Prepara el tablero de parejas de `SemanticMatch`/`MatchPairs`. */
        private fun preparePairs(total: Int) {
            _uiState.update {
                it.copy(
                    availableTokens = emptyList(),
                    chosenTokens = emptyList(),
                    shuffledRights = List(total) { index -> index }.shuffled(),
                    matched = emptyMap(),
                    clozeFilled = emptyMap(),
                    freeSpeaking = FreeSpeakingState(),
                    selectedLeft = null,
                    selectedRight = null,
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
            val correction = state.correctingMistakes
            // Dictado (ListenType): tres niveles con tolerancia a erratas de
            // dedo. Una advertencia de ortografía cuenta como aprobado y no
            // pide corazón.
            val dictation =
                if (exercise is Exercise.ListenType && answer is ExerciseAnswer.TypedText) {
                    DictationRules.evaluate(answer.text, exercise.transcription)
                } else {
                    null
                }
            val dictationApproved =
                dictation is DictationEvaluation.Exact ||
                    dictation is DictationEvaluation.AcceptedWithTypoWarning
            // «Escucha y repite»: 90 %+ acierto, 75-89 % aprobado con consejo de
            // pronunciación; por debajo, segunda oportunidad y luego fallo.
            val voiceRepeat =
                if (exercise is Exercise.SpeakRepeat && answer is ExerciseAnswer.SpokenText) {
                    VoiceRepeatRules.evaluate(answer.transcript, exercise.targetPhrase)
                } else {
                    null
                }
            val voiceApproved =
                voiceRepeat is VoiceRepeatEvaluation.Exact ||
                    voiceRepeat is VoiceRepeatEvaluation.AcceptedWithPronunciationTip
            // Segunda oportunidad gratuita en voz: el primer fallo de SpeakRepeat
            // no cuesta corazón; se avisa y la UI ofrece reintentar.
            val firstVoiceAttempt =
                exercise is Exercise.SpeakRepeat &&
                    answer is ExerciseAnswer.SpokenText &&
                    !skipped &&
                    !correction &&
                    state.currentVoiceAttempts == 0
            // Segundo intento cuando la respuesta escrita quedó cerca (≥ 70 %):
            // no cuesta corazón y conserva fichas/texto para editar lo fallado.
            val comparison =
                if (skipped || correction) null else LessonAnswerRules.compare(exercise, answer)
            val nearMissCandidate = LessonAnswerRules.isNearMiss(comparison, state.currentAttempt)
            val shouldConsumeHeart =
                !correction &&
                    !dictationApproved &&
                    !voiceApproved &&
                    !firstVoiceAttempt &&
                    !nearMissCandidate &&
                    RetryPolicy.shouldRequestHeartConsumption(consumeHeart, state.heartConsumedForExercise)
            _uiState.update { it.copy(submitting = true, answerLocked = true) }
            viewModelScope.launch {
                when (val result = registerAnswerUseCase(exercise, answer, grammarPoints, shouldConsumeHeart)) {
                    is Result.Success -> {
                        val outcome = result.value
                        val grading = outcome.grading
                        // Las tolerancias (dictado, voz) y el override de
                        // producción oral mandan sobre el veredicto binario.
                        val isCorrect =
                            correctOverride ?: (grading.isCorrect || dictationApproved || voiceApproved)
                        // Si la tolerancia fonética ya aprobó, no hay reintento.
                        val voiceSecondChance = firstVoiceAttempt && !isCorrect
                        val nearMissSecondChance = nearMissCandidate && !isCorrect
                        val correctedNow = correction && isCorrect && correctedMistakes.add(exercise.id.value)
                        // Un solo reintento por ejercicio en la revisión: si
                        // vuelve a fallar tras el re-encolado, se avanza.
                        val requeueNow =
                            correction &&
                                !skipped &&
                                !isCorrect &&
                                !voiceSecondChance &&
                                requeuedMistakes.add(exercise.id.value)
                        // En la segunda oportunidad el ejercicio no queda
                        // calificado: el intento siguiente (o «Continuar») sí
                        // aplica la penalización estándar una sola vez.
                        val firstGrading =
                            if (voiceSecondChance || nearMissSecondChance) {
                                false
                            } else {
                                gradedExercises.add(exercise.id.value)
                            }
                        val consumed = shouldConsumeHeart && !isCorrect
                        if (consumed && !correction) {
                            sessionHearts = (sessionHearts - 1).coerceAtLeast(0)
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
                            val nextSkipped = current.skippedCount + skippedDelta
                            current.copy(
                                feedback =
                                    ExerciseFeedback(
                                        isCorrect = isCorrect,
                                        diagnostic =
                                            when {
                                                skipped -> null
                                                voiceSecondChance -> voiceRetryHint(exercise, answer)
                                                nearMissSecondChance -> null
                                                dictationApproved -> null
                                                else -> {
                                                    val dynamic =
                                                        comparison
                                                            ?.let { LessonAnswerRules.describeMismatch(it) }
                                                            .orEmpty()
                                                    val static = grading.diagnosticFeedback
                                                    val userText = comparison?.userTokens?.joinToString(" ") ?: ""
                                                    when {
                                                        dynamic.isNotEmpty() -> dynamic
                                                        static == null -> null
                                                        userText.isEmpty() ||
                                                            LessonAnswerRules.staticNoteIsUseful(static, userText) -> static
                                                        else -> null
                                                    }
                                                }
                                            },
                                        idiom = cultural?.idiom,
                                        culturalNote = cultural?.note,
                                        successExplanation =
                                            if (grading.isCorrect && !skipped) {
                                                successExplanation(exercise, grading)
                                            } else {
                                                null
                                            },
                                        // En tipos reintentables no revelamos la respuesta
                                        // para que el reintento siga siendo pedagógico.
                                        correctAnswer =
                                            if (canRetry || skipped || nearMissSecondChance) {
                                                null
                                            } else {
                                                exercise.answerKey()
                                            },
                                        retryAvailable = canRetry || nearMissSecondChance,
                                        nearMiss =
                                            (grading.nearMiss || voiceSecondChance) &&
                                                !dictationApproved &&
                                                !voiceApproved,
                                        skipped = skipped,
                                        voiceSecondChance = voiceSecondChance,
                                        speechTarget =
                                            if (voiceSecondChance) {
                                                (exercise as? Exercise.SpeakRepeat)?.targetPhrase
                                            } else {
                                                null
                                            },
                                        missingSpeechWords =
                                            if (voiceSecondChance && exercise is Exercise.SpeakRepeat) {
                                                VoiceRepeatRules.findMissingSpeechWords(
                                                    answer.transcript,
                                                    exercise.targetPhrase,
                                                )
                                            } else {
                                                emptyList()
                                            },
                                        pronunciationTip =
                                            (voiceRepeat as? VoiceRepeatEvaluation.AcceptedWithPronunciationTip)
                                                ?.tip
                                                ?.missingWords
                                                .orEmpty(),
                                        softSuccess = softSuccessMessage,
                                        nearMissSecondChance = nearMissSecondChance,
                                        nearMissHint =
                                            if (nearMissSecondChance) {
                                                comparison?.let { LessonAnswerRules.describeMismatch(it) }
                                            } else {
                                                null
                                            },
                                        dictationCorrections =
                                            (dictation as? DictationEvaluation.AcceptedWithTypoWarning)
                                                ?.corrections
                                                .orEmpty(),
                                    ),
                                earnedXp = LessonScoring.awardXp(current.earnedXp, awardXp),
                                xpAwardedForExercise =
                                    current.xpAwardedForExercise || (isCorrect && !skipped),
                                // La remediación no toca corazones (ni cobros ni
                                // incrementos fantasma por regeneración).
                                hearts = if (correction) current.hearts else sessionHearts,
                                exercises =
                                    if (requeueNow) {
                                        current.exercises + exercise
                                    } else {
                                        current.exercises
                                    },
                                combo = effects.nextCombo,
                                correctCount = current.correctCount + effects.correctDelta,
                                incorrectCount = current.incorrectCount + effects.incorrectDelta,
                                skippedCount = nextSkipped,
                                score =
                                    LessonAnswerRules.score(
                                        totalExercises = current.totalExercises,
                                        skipped = nextSkipped,
                                        correct = current.correctCount + effects.correctDelta,
                                    ),
                                mistakes =
                                    if (effects.addMistake) {
                                        current.mistakes + exercise
                                    } else {
                                        current.mistakes
                                    },
                                lessonCancelled = outcome.lessonCancelled || (consumed && !correction && sessionHearts == 0),
                                answerLocked = true,
                                submitting = false,
                                heartConsumedForExercise = current.heartConsumedForExercise || consumed,
                                mistakesCorrected = current.mistakesCorrected + if (correctedNow) 1 else 0,
                                currentVoiceAttempts =
                                    if (exercise is Exercise.SpeakRepeat && answer is ExerciseAnswer.SpokenText && !skipped) {
                                        current.currentVoiceAttempts + 1
                                    } else {
                                        current.currentVoiceAttempts
                                    },
                                currentAttempt =
                                    if (skipped) current.currentAttempt else current.currentAttempt + 1,
                                wrongTokenIds =
                                    if (isCorrect || skipped) {
                                        emptySet()
                                    } else {
                                        comparison
                                            ?.wrongUserIndexes
                                            ?.mapNotNull { index -> current.chosenTokens.getOrNull(index)?.id }
                                            ?.toSet()
                                            .orEmpty()
                                    },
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
                            it.copy(
                                invalid = true,
                                loading = false,
                                submitting = false,
                                answerLocked = false,
                            )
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

        /** Palabras reconocidas/faltantes para el aviso de segunda oportunidad. */
        private fun voiceRetryHint(
            exercise: Exercise.SpeakRepeat,
            answer: ExerciseAnswer.SpokenText,
        ): String {
            val recognized = answer.transcript.trim()
            val missing = VoiceRepeatRules.findMissingSpeechWords(recognized, exercise.targetPhrase)
            val parts = mutableListOf<String>()
            parts += if (recognized.isBlank()) "No reconocí nada" else "Reconocí: «$recognized»"
            if (missing.isNotEmpty()) parts += "Falta: ${missing.joinToString(" ")}"
            parts += "Inténtalo una vez más"
            return parts.joinToString(". ")
        }

        /**
         * Recupera un corazón por cada múltiplo de
         * [ComboRules.STREAK_FOR_HEART_RECOVERY] aciertos seguidos (ADR-025):
         * se persiste con [recoverHeartUseCase] y se pulsa el HUD.
         */
        private suspend fun maybeRecoverHeart() {
            val state = _uiState.value
            // En la remediación no se tocan corazones, ni por racha.
            if (state.correctingMistakes) return
            if (!ComboRules.shouldRecoverHeart(state.combo, state.hearts, HEARTS_MAX)) return
            val hearts = recoverHeartUseCase()
            if (hearts is Result.Success) {
                sessionHearts = (sessionHearts + 1).coerceAtMost(HEARTS_MAX)
                _uiState.update {
                    it.copy(
                        hearts = sessionHearts,
                        heartRecoveredPulse = it.heartRecoveredPulse + 1,
                    )
                }
            }
        }

        private fun successExplanation(
            exercise: Exercise,
            grading: GradingResult,
        ): String {
            grading.successExplanation?.takeIf { it.isNotBlank() }?.let { return it }
            val ruleId =
                grading.matchedSuccessRuleId
                    ?: exercise.feedbackOnSuccess?.ruleRef
                    ?: exercise.feedbackOnError?.ruleRef
            val rule =
                ruleId?.let { id ->
                    session?.lesson?.grammarPoints?.firstOrNull { point -> point.id == id }
                }
            if (rule != null) {
                val description = rule.description
                return if (description != null) {
                    "La respuesta sigue la regla «${rule.label}»: $description"
                } else {
                    "La respuesta sigue la regla «${rule.label}»."
                }
            }
            if (exercise is Exercise.FreeSpeakingPrompt) {
                return "Has cubierto las ideas clave y cumples los criterios de la tarea."
            }
            exercise.feedbackOnError
                ?.explanation
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }
            return when (exercise) {
                is Exercise.MultipleChoice,
                is Exercise.KanaChoose,
                is Exercise.KanjiReading,
                is Exercise.ParticleFill,
                is Exercise.ListenChoose,
                is Exercise.AudioOnlyPrompt,
                -> "Has elegido la opción que responde al ejercicio."
                is Exercise.Translate,
                is Exercise.OrderWords,
                -> "Has reconstruido la secuencia correcta."
                is Exercise.MatchPairs,
                is Exercise.SemanticMatch,
                -> "Todas las parejas son correctas."
                is Exercise.ListenType -> "Has escrito exactamente lo que se dijo."
                is Exercise.SpeakRepeat -> "La frase coincide con el modelo."
                is Exercise.ClozeDragDrop -> "Todos los huecos encajan."
                is Exercise.FreeSpeakingPrompt ->
                    "Cumples los criterios de la tarea; compara tu respuesta con la modelo."
            }
        }

        private fun finishLesson() {
            val state = _uiState.value
            if (finishing || state.lessonCancelled || state.finished) return
            finishing = true
            sessionActive = false
            val accuracy =
                LessonScoring.calculateAccuracy(
                    totalExercises = (state.totalExercises - state.skippedCount).coerceAtLeast(0),
                    firstTryCorrect = state.correctCount,
                    mistakesCorrected = state.mistakesCorrected,
                )
            val passed = LessonScoring.isLessonPassed(accuracy)
            val earnedXp = LessonScoring.finalXp(state.earnedXp, cancelled = state.lessonCancelled)
            val scorePercent = (accuracy * 100).roundToInt()
            viewModelScope.launch {
                // Una lección no aprobada no marca el nodo como completado ni
                // desbloquea el siguiente: el camino se queda en progreso. Su XP
                // tampoco se persiste (el resumen no lo anuncia).
                var habitStreak: Int? = null
                var habitXp: Int? = null
                var habitDue: Int? = null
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
                }
                _uiState.update {
                    it.copy(
                        finished = true,
                        passed = passed,
                        accuracy = accuracy,
                        streakDays = habitStreak ?: it.streakDays,
                        dailyXp = habitXp ?: it.dailyXp,
                        dailyXpGoal = if (habitXp != null) DEFAULT_DAILY_XP_GOAL else it.dailyXpGoal,
                        dueReviews = habitDue ?: it.dueReviews,
                        // Mismo valor que se acaba de persistir: el resumen y la
                        // racha/XP total no pueden discrepar (ADR-025).
                        earnedXp = earnedXp,
                        feedback = null,
                        showMistakeReview = false,
                        score =
                            LessonAnswerRules.score(
                                totalExercises = it.totalExercises,
                                skipped = it.skippedCount,
                                correct = it.correctCount,
                            ),
                    )
                }
                clearPersistedSession()
                finishing = false
            }
        }

        /**
         * Reinicia la lección tras un intento no aprobado: descarta la sesión
         * guardada y la recarga desde el contenido, sin pasar por la
         * micro-clase.
         */
        fun retakeLesson() {
            clearPersistedSession()
            gradedExercises.clear()
            correctedMistakes.clear()
            finishing = false
            _uiState.update {
                it.copy(
                    loading = true,
                    finished = false,
                    feedback = null,
                    showMistakeReview = false,
                    correctingMistakes = false,
                    mistakes = emptyList(),
                    mistakesCorrected = 0,
                    passed = true,
                    accuracy = 0f,
                    combo = 0,
                    heartRecoveredPulse = 0,
                    wrongPair = null,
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
        }
    }
