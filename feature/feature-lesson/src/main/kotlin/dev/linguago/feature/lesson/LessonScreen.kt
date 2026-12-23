package dev.linguago.feature.lesson

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.linguago.core.domain.glossary.LessonGlossary
import dev.linguago.core.domain.logic.ClozePassageParser
import dev.linguago.core.domain.model.Exercise
import dev.linguago.core.domain.model.ExerciseId
import dev.linguago.core.ui.components.AudioOnlyPromptPanel
import dev.linguago.core.ui.components.AudioPlayerCard
import dev.linguago.core.ui.components.CancelledLessonSheet
import dev.linguago.core.ui.components.ClozeDragDropBoard
import dev.linguago.core.ui.components.DialoguePromptBubble
import dev.linguago.core.ui.components.FeedbackSheet
import dev.linguago.core.ui.components.FreeSpeakingPanel
import dev.linguago.core.ui.components.GlossedText
import dev.linguago.core.ui.components.GlossedToken
import dev.linguago.core.ui.components.GuidedReadingScreen
import dev.linguago.core.ui.components.GuidedReadingUiState
import dev.linguago.core.ui.components.HeartsCounter
import dev.linguago.core.ui.components.InfoBanner
import dev.linguago.core.ui.components.LinguaProgressBar
import dev.linguago.core.ui.components.MicListeningButton
import dev.linguago.core.ui.components.OptionCard
import dev.linguago.core.ui.components.OptionStatus
import dev.linguago.core.ui.components.PillButton
import dev.linguago.core.ui.components.PrimaryButton3D
import dev.linguago.core.ui.components.PuzzleMatchBoard
import dev.linguago.core.ui.components.PuzzlePairUi
import dev.linguago.core.ui.components.RewardSheet
import dev.linguago.core.ui.components.StreakPill
import dev.linguago.core.ui.components.TaskBadgePill
import dev.linguago.core.ui.components.TokenChip
import dev.linguago.core.ui.components.WordGlossaryInfo
import dev.linguago.core.ui.components.WordGlossaryText
import dev.linguago.core.ui.components.displayText
import dev.linguago.core.ui.feedback.FeedbackCue
import dev.linguago.core.ui.feedback.LocalInteractionFeedback
import dev.linguago.core.ui.theme.LinguaSpacing
import dev.linguago.core.ui.theme.LinguaTheme
import dev.linguago.core.ui.theme.linguaExtendedColors
import dev.linguago.core.ui.util.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Motor de lección (RFC §2.3, ADR-002). Renderiza cada ejercicio según su
 * tipo: opciones listadas, tablero de tokens, dictado libre o parejas.
 * Tras responder muestra FeedbackBanner y avanza con "Continuar".
 */
@Composable
fun LessonScreen(
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LessonViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var exitConfirm by rememberSaveable { mutableStateOf(false) }
    val requestExit: () -> Unit = { exitConfirm = true }

    // Precarga de voces al abrir la micro-clase «Antes de empezar»: el warmup
    // de los motores es idempotente, así que repetirlo aquí no recarga nada.
    LaunchedEffect(uiState.briefVisible) {
        if (uiState.briefVisible) viewModel.warmUpVoices()
    }

    // H1/B-09: Back nunca abandona la lección en curso sin confirmar; en la
    // micro-clase cierra la guía y en pantallas terminales sale directamente.
    BackHandler {
        when {
            uiState.briefVisible -> viewModel.beginLesson()
            uiState.result.finished || uiState.invalid || uiState.result.lessonCancelled -> onExit()
            else -> requestExit()
        }
    }

    /** SpeakRepeat: pide el permiso de micrófono antes de escuchar (I3). */
    val context = LocalContext.current
    val micPermission = Manifest.permission.RECORD_AUDIO
    var micPermissionDenied by remember { mutableStateOf(false) }
    val micLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                micPermissionDenied = false
                viewModel.transcribeSpoken()
            } else {
                micPermissionDenied = true
            }
        }
    val onSpeakRequest: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, micPermission) == PackageManager.PERMISSION_GRANTED) {
            micPermissionDenied = false
            viewModel.transcribeSpoken()
        } else {
            micLauncher.launch(micPermission)
        }
    }

    /** FreeSpeaking (F2.5): mismo permiso; al concederlo arranca la captura. */
    val freeSpeakLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                micPermissionDenied = false
                viewModel.startFreeSpeaking()
            } else {
                micPermissionDenied = true
            }
        }
    val onFreeSpeakStart: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, micPermission) == PackageManager.PERMISSION_GRANTED) {
            micPermissionDenied = false
            viewModel.startFreeSpeaking()
        } else {
            freeSpeakLauncher.launch(micPermission)
        }
    }
    // Reintento de grabación tras una respuesta incompleta: reinicia la
    // revisión y arranca de nuevo por el mismo flujo de permiso (o deja el
    // modo escrito si la voz está silenciada).
    val onFreeSpeakRestart: () -> Unit = {
        viewModel.retryFreeSpeaking()
        if (!uiState.voiceMuted && !uiState.freeSpeakingWritten) onFreeSpeakStart()
    }
    val onFreeSpeakModeChange: (Boolean) -> Unit = { written ->
        viewModel.setFreeSpeakingInput(if (written) FreeSpeakingInput.Written else FreeSpeakingInput.Voice)
    }

    LessonContent(
        uiState = uiState,
        onPickOption = viewModel::pickOption,
        onSubmitSelection = viewModel::submitSelection,
        onToggleToken = viewModel::toggleToken,
        onSubmitTokens = viewModel::submitTokens,
        onMatchLeft = viewModel::selectLeft,
        onMatchRight = viewModel::selectRight,
        onFillCloze = viewModel::fillClozeBlank,
        onClearCloze = viewModel::clearClozeBlank,
        onSubmitCloze = viewModel::submitCloze,
        onTypedTextChange = viewModel::updateTypedText,
        onSubmitTyped = viewModel::submitTypedText,
        onSpeakRequest = onSpeakRequest,
        onSkipSpeech = viewModel::skipSpeech,
        onStopSpeech = viewModel::stopSpoken,
        micPermissionDenied = micPermissionDenied,
        onFreeSpeakStart = onFreeSpeakStart,
        onFreeSpeakRestart = onFreeSpeakRestart,
        onFreeSpeakWrittenChange = viewModel::updateFreeSpeakingText,
        onFreeSpeakWrittenSubmit = viewModel::submitWrittenFreeSpeaking,
        onFreeSpeakModeChange = onFreeSpeakModeChange,
        onFreeSpeakStop = viewModel::stopFreeSpeaking,
        onFreeSpeakRate = viewModel::rateFreeSpeaking,
        onSubmitFreeSpeaking = viewModel::submitFreeSpeaking,
        onFreeSpeakSkip = viewModel::skipFreeSpeaking,
        onPlayModelAnswer = viewModel::playModelAnswer,
        onRetry = viewModel::retry,
        onAdvance = viewModel::advance,
        onRetryMistakes = viewModel::retryMistakes,
        onDismissMistakes = viewModel::cancelMistakeReview,
        onRetakeLesson = viewModel::retakeLesson,
        onPlayAudio = viewModel::playAudio,
        onPlayAtSpeed = viewModel::playAudioAtSpeed,
        onRevealNearMiss = viewModel::revealNearMiss,
        onOpenGuidedReading = viewModel::openGuidedReading,
        onGuidedPlayPause = viewModel::toggleGuidedPlayback,
        onGuidedSpeed = viewModel::setGuidedSpeed,
        onGuidedPause = viewModel::pauseGuidedForGlossary,
        onGuidedAnswer = viewModel::rateGuidedQuestion,
        onGuidedClose = viewModel::closeGuidedReading,
        onGuidedWordTap = viewModel::playGuidedWord,
        onGlossTokens = viewModel::glossTokens,
        onPlayWord = viewModel::playWord,
        onBeginLesson = viewModel::beginLesson,
        onOpenBrief = viewModel::openBrief,
        onExit = onExit,
        onExitRequest = requestExit,
        modifier = modifier,
    )
    if (exitConfirm) {
        ExitLessonConfirmDialog(
            onConfirm = {
                exitConfirm = false
                // Conserva el repaso de lo practicado antes de salir.
                viewModel.leaveEarly(onExit)
            },
            onDismiss = { exitConfirm = false },
        )
    }
}

@Composable
private fun ExitLessonConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "¿Salir de la lección?") },
        text = {
            Text(
                text = "Perderás el avance de esta sesión: la lección solo se guarda al terminarla.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(text = "Salir") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "Seguir practicando") }
        },
    )
}

@Composable
private fun LessonContent(
    uiState: LessonUiState,
    onPickOption: (Int) -> Unit,
    onSubmitSelection: () -> Unit,
    onToggleToken: (Int) -> Unit,
    onSubmitTokens: () -> Unit,
    onMatchLeft: (Int) -> Unit,
    onMatchRight: (Int) -> Unit,
    onFillCloze: (String, String) -> Unit,
    onClearCloze: (String) -> Unit,
    onSubmitCloze: () -> Unit,
    onTypedTextChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeakRequest: () -> Unit,
    onSkipSpeech: () -> Unit,
    onStopSpeech: () -> Unit = {},
    micPermissionDenied: Boolean = false,
    onFreeSpeakStart: () -> Unit,
    onFreeSpeakRestart: () -> Unit,
    onFreeSpeakWrittenChange: (String) -> Unit,
    onFreeSpeakWrittenSubmit: () -> Unit,
    onFreeSpeakModeChange: (Boolean) -> Unit,
    onFreeSpeakStop: () -> Unit,
    onFreeSpeakRate: (Int, Int) -> Unit,
    onSubmitFreeSpeaking: () -> Unit,
    onFreeSpeakSkip: () -> Unit,
    onPlayModelAnswer: () -> Unit,
    onRetry: () -> Unit,
    onAdvance: () -> Unit,
    onRetryMistakes: () -> Unit,
    onDismissMistakes: () -> Unit,
    onRetakeLesson: () -> Unit,
    onPlayAudio: () -> Unit,
    onPlayAtSpeed: (Float) -> Unit,
    onRevealNearMiss: () -> Unit,
    onOpenGuidedReading: () -> Unit,
    onGuidedPlayPause: () -> Unit,
    onGuidedSpeed: (Float) -> Unit,
    onGuidedPause: () -> Unit,
    onGuidedAnswer: (Int, Int) -> Unit,
    onGuidedClose: () -> Unit,
    onBeginLesson: () -> Unit,
    onOpenBrief: () -> Unit,
    onExit: () -> Unit,
    onExitRequest: () -> Unit,
    onGuidedWordTap: (String) -> Unit = {},
    onGlossTokens: (String) -> List<GlossedToken> = { emptyList() },
    onPlayWord: (String, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val feedback = LocalInteractionFeedback.current
    LaunchedEffect(uiState.result.finished) {
        if (uiState.result.finished) feedback.play(FeedbackCue.COMPLETE)
    }
    var previousHearts by remember { mutableIntStateOf(uiState.hearts) }
    LaunchedEffect(uiState.hearts) {
        if (uiState.hearts < previousHearts) feedback.play(FeedbackCue.HEART_LOST)
        previousHearts = uiState.hearts
    }
    when {
        uiState.loading -> Loading(modifier)
        uiState.invalid -> Invalid(modifier, onExit)
        uiState.result.lessonCancelled -> CancelledLessonSheet(xpLost = uiState.result.earnedXp, onExit = onExit, modifier = modifier)
        uiState.result.finished ->
            RewardSheet(
                xpEarned = uiState.result.earnedXp,
                // Conteo exacto: aciertos + errores/omisiones = total real.
                correct = uiState.result.correctCount,
                incorrect = LessonScoring.missedOrSkipped(uiState.result.totalExercises, uiState.result.correctCount),
                percentage = (uiState.result.accuracy * 100).roundToInt(),
                passed = uiState.result.passed,
                onRetry = onRetakeLesson,
                onContinue = onExit,
                streakDays = uiState.result.streakDays,
                dailyXp = uiState.result.dailyXp,
                dailyXpGoal = uiState.result.dailyXpGoal,
                dueReviewCount = uiState.result.dueReviews,
                maxStreak = uiState.result.maxCombo,
                reviewWords = uiState.result.reviewWords,
                modifier = modifier,
            )
        uiState.result.showMistakeReview ->
            MistakeReviewSheet(
                mistakeCount = uiState.result.mistakes.size,
                total = uiState.result.totalExercises,
                onRetry = onRetryMistakes,
                onCancel = onDismissMistakes,
                modifier = modifier,
            )
        uiState.guidedReadingVisible && uiState.guidedReading != null ->
            GuidedReadingScreen(
                state =
                    GuidedReadingUiState(
                        title = uiState.guidedReading.title,
                        text = uiState.guidedReading.text,
                        words = uiState.guidedReading.words,
                        activeWordIndex = uiState.guidedWordIndex,
                        playing = uiState.guidedPlaying,
                        speed = uiState.guidedSpeed,
                        questions = uiState.guidedReading.questions,
                        answers = uiState.guidedAnswers,
                        glossary = uiState.glossary,
                    ),
                onPlayPause = onGuidedPlayPause,
                onSpeedChange = onGuidedSpeed,
                onPauseForGlossary = onGuidedPause,
                onQuestionAnswer = onGuidedAnswer,
                onContinue = onGuidedClose,
                onWordTap = onGuidedWordTap,
                modifier = modifier,
            )
        uiState.briefVisible && uiState.brief != null ->
            LessonBriefScreen(
                brief = uiState.brief,
                startLabel = if (uiState.briefSeen) "Volver a la lección" else "Empezar lección",
                onStart = onBeginLesson,
                onExit = onExit,
                modifier = modifier,
                onReadGuided = if (uiState.guidedReading != null) onOpenGuidedReading else null,
            )
        else ->
            ExerciseStage(
                uiState = uiState,
                onPickOption = onPickOption,
                onSubmitSelection = onSubmitSelection,
                onToggleToken = onToggleToken,
                onSubmitTokens = onSubmitTokens,
                onMatchLeft = onMatchLeft,
                onMatchRight = onMatchRight,
                onFillCloze = onFillCloze,
                onClearCloze = onClearCloze,
                onSubmitCloze = onSubmitCloze,
                onTypedTextChange = onTypedTextChange,
                onSubmitTyped = onSubmitTyped,
                onSpeakRequest = onSpeakRequest,
                onSkipSpeech = onSkipSpeech,
                onStopSpeech = onStopSpeech,
                micPermissionDenied = micPermissionDenied,
                onFreeSpeakStart = onFreeSpeakStart,
                onFreeSpeakRestart = onFreeSpeakRestart,
                onFreeSpeakWrittenChange = onFreeSpeakWrittenChange,
                onFreeSpeakWrittenSubmit = onFreeSpeakWrittenSubmit,
                onFreeSpeakModeChange = onFreeSpeakModeChange,
                onFreeSpeakStop = onFreeSpeakStop,
                onFreeSpeakRate = onFreeSpeakRate,
                onSubmitFreeSpeaking = onSubmitFreeSpeaking,
                onFreeSpeakSkip = onFreeSpeakSkip,
                onPlayModelAnswer = onPlayModelAnswer,
                onRetry = onRetry,
                onAdvance = onAdvance,
                onPlayAudio = onPlayAudio,
                onPlayAtSpeed = onPlayAtSpeed,
                onRevealNearMiss = onRevealNearMiss,
                onOpenBrief = onOpenBrief,
                onExit = onExit,
                onExitRequest = onExitRequest,
                onGlossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
                modifier = modifier,
            )
    }
}

@Composable
private fun ExerciseStage(
    uiState: LessonUiState,
    onPickOption: (Int) -> Unit,
    onSubmitSelection: () -> Unit,
    onToggleToken: (Int) -> Unit,
    onSubmitTokens: () -> Unit,
    onMatchLeft: (Int) -> Unit,
    onMatchRight: (Int) -> Unit,
    onFillCloze: (String, String) -> Unit,
    onClearCloze: (String) -> Unit,
    onSubmitCloze: () -> Unit,
    onTypedTextChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeakRequest: () -> Unit,
    onSkipSpeech: () -> Unit,
    onStopSpeech: () -> Unit = {},
    micPermissionDenied: Boolean = false,
    onFreeSpeakStart: () -> Unit,
    onFreeSpeakRestart: () -> Unit,
    onFreeSpeakWrittenChange: (String) -> Unit,
    onFreeSpeakWrittenSubmit: () -> Unit,
    onFreeSpeakModeChange: (Boolean) -> Unit,
    onFreeSpeakStop: () -> Unit,
    onFreeSpeakRate: (Int, Int) -> Unit,
    onSubmitFreeSpeaking: () -> Unit,
    onFreeSpeakSkip: () -> Unit,
    onPlayModelAnswer: () -> Unit,
    onRetry: () -> Unit,
    onAdvance: () -> Unit,
    onPlayAudio: () -> Unit,
    onPlayAtSpeed: (Float) -> Unit,
    onRevealNearMiss: () -> Unit,
    onOpenBrief: () -> Unit,
    onExit: () -> Unit,
    onExitRequest: () -> Unit = onExit,
    onGlossTokens: (String) -> List<GlossedToken> = { emptyList() },
    onPlayWord: (String, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val exercise = uiState.exercises.getOrNull(uiState.index) ?: return
    val freeSpeakingComplete =
        exercise is Exercise.FreeSpeakingPrompt &&
            uiState.freeSpeaking.transcript != null &&
            uiState.freeSpeaking.selfAssessment.size >= exercise.selfAssessmentCriteria.size
    val progress =
        if (uiState.exercises.isEmpty()) {
            0f
        } else {
            (uiState.index + 1) / uiState.exercises.size.toFloat()
        }

    // Feedback sensorial (ADR-027): acierto/error al evaluar y encaje al
    // añadir o quitar tokens y parejas. Es un refuerzo, no la única señal.
    val feedback = LocalInteractionFeedback.current
    LaunchedEffect(uiState.feedback, uiState.index) {
        val current = uiState.feedback ?: return@LaunchedEffect
        feedback.play(
            when {
                current.skipped -> return@LaunchedEffect
                !current.isCorrect -> FeedbackCue.INCORRECT
                uiState.combo >= 2 -> FeedbackCue.STREAK_COMBO
                else -> FeedbackCue.CORRECT
            },
        )
    }
    var lastChosenCount by remember(uiState.index) { mutableIntStateOf(uiState.tokens.chosenTokens.size) }
    LaunchedEffect(uiState.tokens.chosenTokens.size, uiState.index) {
        when {
            uiState.tokens.chosenTokens.size > lastChosenCount -> feedback.play(FeedbackCue.SNAP)
            uiState.tokens.chosenTokens.size < lastChosenCount -> feedback.play(FeedbackCue.DESELECT)
        }
        lastChosenCount = uiState.tokens.chosenTokens.size
    }
    var lastMatchedCount by remember(uiState.index) { mutableIntStateOf(uiState.pairs.matched.size) }
    LaunchedEffect(uiState.pairs.matched.size, uiState.index) {
        when {
            uiState.pairs.matched.size > lastMatchedCount -> feedback.play(FeedbackCue.SNAP)
            uiState.pairs.matched.size < lastMatchedCount -> feedback.play(FeedbackCue.DESELECT)
        }
        lastMatchedCount = uiState.pairs.matched.size
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = uiState.lessonTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = "Guía",
                onClick = onOpenBrief,
            )
            PillButton(
                text = "Salir",
                onClick = onExitRequest,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeartsCounter(hearts = uiState.hearts, recoveredPulse = uiState.heartRecoveredPulse)
            LinguaProgressBar(progress = progress, modifier = Modifier.weight(1f))
            if (uiState.combo >= 2) {
                StreakPill(count = uiState.combo)
            }
        }
        Spacer(Modifier.height(16.dp))

        val exerciseScroll = rememberScrollState()
        // Al aparecer el feedback inferior el área visible se encoge: desplaza
        // el contenido para que la transcripción reconocida quede justo encima
        // del sheet en vez de quedar tapada.
        LaunchedEffect(uiState.feedback, uiState.speech.recognized) {
            if (uiState.feedback != null) exerciseScroll.animateScrollTo(exerciseScroll.maxValue)
        }
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(exerciseScroll)
                    .navigationBarsPadding()
                    // Espacio reservado para el sheet de feedback activo: el
                    // auto-scroll de arriba deja la transcripción encima.
                    .padding(bottom = if (uiState.feedback != null) FEEDBACK_RESERVED_DP.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnimatedContent(
                targetState = uiState.index,
                transitionSpec = {
                    val slide =
                        spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    val fade =
                        spring<Float>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    (
                        slideInHorizontally(animationSpec = slide) { width -> width / 6 } +
                            fadeIn(animationSpec = fade)
                    ).togetherWith(
                        slideOutHorizontally(animationSpec = slide) { width -> -width / 6 } +
                            fadeOut(animationSpec = fade),
                    )
                },
                label = "exercise_transition",
            ) { index ->
                val step = uiState.exercises.getOrNull(index) ?: return@AnimatedContent
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TaskBadgePill(label = taskLabelFor(step))
                    Renderer(
                        exercise = step,
                        uiState = uiState,
                        onPickOption = onPickOption,
                        onToggleToken = onToggleToken,
                        onMatchLeft = onMatchLeft,
                        onMatchRight = onMatchRight,
                        onFillCloze = onFillCloze,
                        onClearCloze = onClearCloze,
                        onTypedTextChange = onTypedTextChange,
                        onSubmitTyped = onSubmitTyped,
                        onSpeakRequest = onSpeakRequest,
                        onSkipSpeech = onSkipSpeech,
                        onStopSpeech = onStopSpeech,
                        micPermissionDenied = micPermissionDenied,
                        onPlayAudio = onPlayAudio,
                        onPlayAtSpeed = onPlayAtSpeed,
                        onFreeSpeakStart = onFreeSpeakStart,
                        onFreeSpeakRestart = onFreeSpeakRestart,
                        onFreeSpeakWrittenChange = onFreeSpeakWrittenChange,
                        onFreeSpeakWrittenSubmit = onFreeSpeakWrittenSubmit,
                        onFreeSpeakModeChange = onFreeSpeakModeChange,
                        onFreeSpeakStop = onFreeSpeakStop,
                        onFreeSpeakRate = onFreeSpeakRate,
                        onFreeSpeakSkip = onFreeSpeakSkip,
                        onPlayModelAnswer = onPlayModelAnswer,
                        onGlossTokens = onGlossTokens,
                        onPlayWord = onPlayWord,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        BottomActions(
            feedback = uiState.feedback,
            exercise = exercise,
            selectedOption = uiState.selectedOption,
            chosenCount = uiState.tokens.chosenTokens.size,
            listening = uiState.speech.listening,
            clozeComplete =
                exercise is Exercise.ClozeDragDrop &&
                    exercise.blanks.isNotEmpty() &&
                    uiState.tokens.clozeFilled.size == exercise.blanks.size,
            freeSpeakingReady =
                exercise is Exercise.FreeSpeakingPrompt && uiState.freeSpeaking.transcript != null,
            freeSpeakingComplete = uiState.canSubmitFreeSpeaking,
            typedTextReady = uiState.tokens.typedText.isNotBlank(),
            glossary = uiState.glossary,
            onSubmitSelection = onSubmitSelection,
            onSubmitTokens = onSubmitTokens,
            onSubmitCloze = onSubmitCloze,
            onSubmitFreeSpeaking = onSubmitFreeSpeaking,
            onSubmitTyped = onSubmitTyped,
            onSkipSpeech = onSkipSpeech,
            onRetry = onRetry,
            onReveal = onRevealNearMiss,
            onAdvance = onAdvance,
        )
    }
}

/** Rótulo de tarea por tipo de ejercicio para la insignia slate (ADR-055). */
private fun taskLabelFor(exercise: Exercise): String =
    when (exercise) {
        is Exercise.MultipleChoice -> "Elige la opción"
        is Exercise.KanaChoose -> "Elige el romaji"
        is Exercise.KanjiReading -> "Lee el kanji"
        is Exercise.ParticleFill -> "Elige la partícula"
        is Exercise.Translate -> "Traduce esta oración"
        is Exercise.OrderWords -> "Ordena las palabras"
        is Exercise.ListenChoose -> "Escucha y elige"
        is Exercise.ListenType -> "Escribe lo que escuchas"
        is Exercise.SpeakRepeat -> "Escucha y repite"
        is Exercise.AudioOnlyPrompt -> "Escucha y responde"
        is Exercise.MatchPairs -> "Empareja las columnas"
        is Exercise.SemanticMatch -> "Empareja el significado"
        is Exercise.ClozeDragDrop -> "Completa la frase"
        is Exercise.FreeSpeakingPrompt -> "Habla libremente"
    }

@Composable
private fun Renderer(
    exercise: Exercise,
    uiState: LessonUiState,
    onPickOption: (Int) -> Unit,
    onToggleToken: (Int) -> Unit,
    onMatchLeft: (Int) -> Unit,
    onMatchRight: (Int) -> Unit,
    onFillCloze: (String, String) -> Unit,
    onClearCloze: (String) -> Unit,
    onTypedTextChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeakRequest: () -> Unit,
    onSkipSpeech: () -> Unit,
    onStopSpeech: () -> Unit = {},
    micPermissionDenied: Boolean = false,
    onPlayAudio: () -> Unit,
    onPlayAtSpeed: (Float) -> Unit,
    onFreeSpeakStart: () -> Unit,
    onFreeSpeakRestart: () -> Unit,
    onFreeSpeakWrittenChange: (String) -> Unit,
    onFreeSpeakWrittenSubmit: () -> Unit,
    onFreeSpeakModeChange: (Boolean) -> Unit,
    onFreeSpeakStop: () -> Unit,
    onFreeSpeakRate: (Int, Int) -> Unit,
    onFreeSpeakSkip: () -> Unit,
    onPlayModelAnswer: () -> Unit,
    onGlossTokens: (String) -> List<GlossedToken> = { emptyList() },
    onPlayWord: (String, String?) -> Unit = { _, _ -> },
) {
    when (exercise) {
        is Exercise.MultipleChoice ->
            OptionsStep(
                prompt = exercise.question,
                options = exercise.options,
                selectedIndex = uiState.selectedOption,
                correctIndex = exercise.correctIndex,
                answerLocked = uiState.answerLocked,
                graded = uiState.feedback != null,
                revealCorrect = uiState.feedback?.correctAnswer != null,
                onPickOption = onPickOption,
                glossary = uiState.glossary,
                glossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
            )
        is Exercise.KanaChoose ->
            OptionsStep(
                prompt = exercise.kana,
                options = exercise.romajiOptions,
                selectedIndex = uiState.selectedOption,
                correctIndex = exercise.romajiOptions.indexOf(exercise.correctRomaji),
                answerLocked = uiState.answerLocked,
                graded = uiState.feedback != null,
                revealCorrect = uiState.feedback?.correctAnswer != null,
                onPickOption = onPickOption,
                glossary = uiState.glossary,
                glossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
            )
        is Exercise.KanjiReading ->
            OptionsStep(
                prompt = exercise.kanji,
                options = exercise.readingOptions,
                selectedIndex = uiState.selectedOption,
                correctIndex = exercise.readingOptions.indexOf(exercise.correctReading),
                answerLocked = uiState.answerLocked,
                graded = uiState.feedback != null,
                revealCorrect = uiState.feedback?.correctAnswer != null,
                onPickOption = onPickOption,
                glossary = uiState.glossary,
                glossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
            )
        is Exercise.ParticleFill ->
            OptionsStep(
                prompt = exercise.sentenceTemplate,
                options = exercise.particles,
                selectedIndex = uiState.selectedOption,
                correctIndex = exercise.particles.indexOf(exercise.correctParticle),
                answerLocked = uiState.answerLocked,
                graded = uiState.feedback != null,
                revealCorrect = uiState.feedback?.correctAnswer != null,
                onPickOption = onPickOption,
                glossary = uiState.glossary,
                glossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
            )
        is Exercise.ListenChoose ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AudioPanel(
                    title = "",
                    onPlay = onPlayAudio,
                    onPlayAtSpeed = onPlayAtSpeed,
                    enabled = uiState.speech.audioAvailable,
                    speaking = uiState.speech.speaking,
                    loading = uiState.speech.audioLoading,
                )
                OptionsStep(
                    prompt = "¿Qué escuchaste?",
                    options = exercise.options,
                    selectedIndex = uiState.selectedOption,
                    correctIndex = exercise.correctIndex,
                    answerLocked = uiState.answerLocked,
                    graded = uiState.feedback != null,
                    revealCorrect = uiState.feedback?.correctAnswer != null,
                    onPickOption = onPickOption,
                    glossary = uiState.glossary,
                    glossTokens = onGlossTokens,
                    onPlayWord = onPlayWord,
                )
            }
        is Exercise.AudioOnlyPrompt ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AudioOnlyPromptPanel(
                    question = exercise.question,
                    audioAvailable = uiState.speech.audioAvailable,
                    allowSlowPlayback = exercise.allowSlowPlayback || uiState.feedback != null,
                    transcript = exercise.audioText,
                    revealTranscript = uiState.feedback?.correctAnswer != null,
                    onPlay = onPlayAudio,
                    onPlayAtSpeed = onPlayAtSpeed,
                    speaking = uiState.speech.speaking,
                )
                OptionsStep(
                    prompt = "¿Qué escuchaste?",
                    options = exercise.options,
                    selectedIndex = uiState.selectedOption,
                    correctIndex = exercise.correctIndex,
                    answerLocked = uiState.answerLocked,
                    graded = uiState.feedback != null,
                    revealCorrect = uiState.feedback?.correctAnswer != null,
                    onPickOption = onPickOption,
                    glossary = uiState.glossary,
                    glossTokens = onGlossTokens,
                    onPlayWord = onPlayWord,
                )
            }
        is Exercise.ListenType ->
            TypePanel(
                audioTitle = "",
                value = uiState.tokens.typedText,
                onValueChange = onTypedTextChange,
                onPlay = onPlayAudio,
                onPlayAtSpeed = onPlayAtSpeed,
                audioEnabled = uiState.speech.audioAvailable,
                enabled = !uiState.answerLocked,
                speaking = uiState.speech.speaking,
                audioLoading = uiState.speech.audioLoading,
                context = uiState.lessonTitle,
            )
        is Exercise.SpeakRepeat ->
            SpeechPanel(
                target = exercise.targetPhrase,
                listening = uiState.speech.listening,
                recognized = uiState.speech.recognized,
                audioAvailable = uiState.speech.audioAvailable,
                speechAvailable = uiState.speech.speechAvailable,
                answerLocked = uiState.answerLocked,
                glossary = uiState.glossary,
                onPlay = onPlayAudio,
                onPlayAtSpeed = onPlayAtSpeed,
                onRecord = onSpeakRequest,
                onStop = onStopSpeech,
                speaking = uiState.speech.speaking,
                micPermissionDenied = micPermissionDenied,
                audioLoading = uiState.speech.audioLoading,
                speechLoading = uiState.speech.speechLoading,
                voiceAttempts = uiState.retryCount,
                context = uiState.lessonTitle,
            )
        is Exercise.Translate ->
            TokenBoard(
                header = exercise.sourcePhrase,
                uiState = uiState,
                answerLocked = uiState.answerLocked,
                result = uiState.feedback?.takeIf { !it.skipped }?.isCorrect,
                onToggleToken = onToggleToken,
                glossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
            )
        is Exercise.OrderWords ->
            OrderWordsBoard(
                uiState = uiState,
                answerLocked = uiState.answerLocked,
                result = uiState.feedback?.takeIf { !it.skipped }?.isCorrect,
                sourcePhrase = exercise.sourcePhrase,
                audioText = exercise.audioText,
                audioAvailable = uiState.speech.audioAvailable,
                speaking = uiState.speech.speaking,
                onPlay = onPlayAudio,
                onPlayAtSpeed = onPlayAtSpeed,
                onToggleToken = onToggleToken,
                glossTokens = onGlossTokens,
                onPlayWord = onPlayWord,
            )
        is Exercise.MatchPairs ->
            PuzzleMatchBoard(
                pairs = exercise.pairs.map { pair -> PuzzlePairUi(left = pair.left, right = pair.right) },
                shuffledRights = uiState.pairs.shuffledRights,
                selectedLeft = uiState.pairs.selectedLeft,
                selectedRight = uiState.pairs.selectedRight,
                matched = uiState.pairs.matched,
                onSelectLeft = onMatchLeft,
                onMatchRight = onMatchRight,
                instructions = "Une cada frase con su equivalente",
                enabled = !uiState.answerLocked,
                wrongPair = uiState.pairs.wrongPair,
                glossary = uiState.glossary,
            )
        is Exercise.SemanticMatch ->
            PuzzleMatchBoard(
                pairs =
                    exercise.pairs.map { pair ->
                        PuzzlePairUi(
                            left = pair.left,
                            right = pair.right,
                            rightBadge = pair.register?.let(::semanticRegisterLabel),
                            rightDetail = pair.nuance,
                        )
                    },
                shuffledRights = uiState.pairs.shuffledRights,
                selectedLeft = uiState.pairs.selectedLeft,
                selectedRight = uiState.pairs.selectedRight,
                matched = uiState.pairs.matched,
                onSelectLeft = onMatchLeft,
                onMatchRight = onMatchRight,
                instructions = exercise.instructions ?: "Empareja cada expresión con su equivalente",
                enabled = !uiState.answerLocked,
                wrongPair = uiState.pairs.wrongPair,
                glossary = uiState.glossary,
            )
        is Exercise.ClozeDragDrop ->
            ClozeDragDropBoard(
                segments = remember(exercise.id) { ClozePassageParser.parse(exercise.passage) },
                options = exercise.blanks.flatMap { blank -> blank.options }.distinct(),
                filled = uiState.tokens.clozeFilled,
                onAssign = onFillCloze,
                onClearBlank = onClearCloze,
                enabled = !uiState.answerLocked,
                glossary = uiState.glossary,
            )
        is Exercise.FreeSpeakingPrompt ->
            FreeSpeakingPanel(
                prompt = exercise.prompt,
                speechAvailable = uiState.speech.speechAvailable,
                recording = uiState.freeSpeaking.recording,
                waveform = uiState.freeSpeaking.waveform,
                liveKeywords = uiState.freeSpeaking.liveKeywords,
                partialTranscript = uiState.freeSpeaking.partialTranscript,
                transcript = uiState.freeSpeaking.transcript,
                durationMillis = uiState.freeSpeaking.durationMillis,
                feedback = uiState.freeSpeaking.breakdown,
                detectedGrammarLabels = uiState.freeSpeaking.grammarLabels,
                modelAnswer = exercise.modelAnswer,
                criteria = exercise.selfAssessmentCriteria,
                selfAssessment = uiState.freeSpeaking.selfAssessment,
                audioAvailable = uiState.speech.audioAvailable,
                enabled = !uiState.answerLocked,
                glossary = uiState.glossary,
                onStart = onFreeSpeakStart,
                onRestartRecording = onFreeSpeakRestart,
                onStop = onFreeSpeakStop,
                minExpectedWords = FreeSpeakingRules.minExpectedWords(exercise.modelAnswer),
                writtenMode = uiState.freeSpeakingWritten,
                canSpeak = uiState.speech.speechAvailable && !uiState.voiceMuted,
                writtenText = uiState.freeSpeaking.writtenText,
                onWrittenTextChange = onFreeSpeakWrittenChange,
                onWrittenModeChange = onFreeSpeakModeChange,
                onSubmitWritten = onFreeSpeakWrittenSubmit,
                startedAtMillis = uiState.freeSpeaking.startedAtMillis,
                onRate = onFreeSpeakRate,
                onPlayModel = onPlayModelAnswer,
                onSkip = onFreeSpeakSkip,
            )
    }
}

@Composable
private fun BottomActions(
    feedback: ExerciseFeedback?,
    exercise: Exercise,
    selectedOption: Int?,
    chosenCount: Int,
    listening: Boolean,
    clozeComplete: Boolean,
    freeSpeakingReady: Boolean,
    freeSpeakingComplete: Boolean,
    typedTextReady: Boolean,
    glossary: Map<String, List<String>>,
    onSubmitSelection: () -> Unit,
    onSubmitTokens: () -> Unit,
    onSubmitCloze: () -> Unit,
    onSubmitFreeSpeaking: () -> Unit,
    onSubmitTyped: () -> Unit,
    onSkipSpeech: () -> Unit,
    onRetry: () -> Unit,
    onReveal: () -> Unit,
    onAdvance: () -> Unit,
) {
    val animations = rememberAnimationsEnabled()
    AnimatedContent(
        targetState = feedback,
        transitionSpec = {
            val enter =
                if (animations) {
                    slideInVertically(animationSpec = tween(durationMillis = 220)) { it / 2 } +
                        fadeIn(animationSpec = tween(durationMillis = 220))
                } else {
                    fadeIn(animationSpec = tween(durationMillis = 0))
                }
            val exit =
                if (animations) {
                    slideOutVertically(animationSpec = tween(durationMillis = 220)) { it / 2 } +
                        fadeOut(animationSpec = tween(durationMillis = 160))
                } else {
                    fadeOut(animationSpec = tween(durationMillis = 0))
                }
            if (targetState != null) {
                enter togetherWith exit
            } else {
                fadeIn(animationSpec = tween(durationMillis = if (animations) 220 else 0)) togetherWith exit
            }
        },
        label = "bottomActions",
    ) { current ->
        if (current != null) {
            FeedbackPanel(
                feedback = current,
                glossary = glossary,
                onRetry = onRetry,
                onReveal = onReveal,
                onAdvance = onAdvance,
            )
        } else {
            ActionButtons(
                exercise = exercise,
                selectedOption = selectedOption,
                chosenCount = chosenCount,
                listening = listening,
                clozeComplete = clozeComplete,
                freeSpeakingReady = freeSpeakingReady,
                freeSpeakingComplete = freeSpeakingComplete,
                typedTextReady = typedTextReady,
                onSubmitSelection = onSubmitSelection,
                onSubmitTokens = onSubmitTokens,
                onSubmitCloze = onSubmitCloze,
                onSubmitFreeSpeaking = onSubmitFreeSpeaking,
                onSubmitTyped = onSubmitTyped,
                onSkipSpeech = onSkipSpeech,
            )
        }
    }
}

/** Panel de feedback del prototipo: sheet cálido con «Ver por qué» (ADR-055). */
@Composable
private fun FeedbackPanel(
    feedback: ExerciseFeedback,
    glossary: Map<String, List<String>>,
    onRetry: () -> Unit,
    onReveal: () -> Unit,
    onAdvance: () -> Unit,
) {
    // Refuerzo háptico al aparecer: pulso corto en acierto y doble pulso
    // suave en error (ADR-027). Sin háptica del sistema no hace nada.
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(feedback) {
        when {
            feedback.skipped -> Unit
            feedback.isCorrect || feedback.voiceSecondChance ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            else -> {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                delay(HAPTIC_ERROR_GAP_MILLIS)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
    if (feedback.dictationCorrections.isNotEmpty()) {
        DictationWarningPanel(
            corrections = feedback.dictationCorrections,
            onContinue = onAdvance,
        )
        return
    }
    if (feedback.voiceSecondChance) {
        VoiceRetryPanel(
            hint = feedback.diagnostic,
            target = feedback.speechTarget,
            tokens = feedback.speechTokens,
            accuracyPercent = feedback.speechAccuracyPercent,
            onRetry = onRetry,
            onContinue = onAdvance,
        )
        return
    }
    if (feedback.nearMissSecondChance) {
        AmberFeedbackPanel(
            title = "Casi lo tienes",
            onContinue = onRetry,
            continueLabel = "Corregir ahora",
            secondaryLabel = "Ver respuesta (pierde 1 ❤️)",
            onSecondary = onReveal,
        ) {
            Text(
                text = feedback.nearMissHint ?: "Revisa las palabras marcadas.",
                style = MaterialTheme.typography.bodyLarge,
                color = linguaExtendedColors().warningInk,
            )
        }
        return
    }
    if (feedback.pronunciationTip.isNotEmpty()) {
        PronunciationTipPanel(
            missingWords = feedback.pronunciationTip,
            onContinue = onAdvance,
        )
        return
    }
    if (feedback.softSuccess != null) {
        AmberFeedbackPanel(
            title = "¡Buen trabajo!",
            onContinue = onAdvance,
        ) {
            Text(
                text = feedback.softSuccess,
                style = MaterialTheme.typography.bodyLarge,
                color = linguaExtendedColors().warningInk,
            )
        }
        return
    }
    FeedbackSheet(
        isCorrect = feedback.isCorrect,
        message = if (feedback.isCorrect) "¡Correcto!" else "Revisa la respuesta",
        nearMiss = feedback.nearMiss,
        skipped = feedback.skipped,
        diagnostic = feedback.diagnostic,
        idiom = feedback.idiom,
        culturalNote = feedback.culturalNote,
        successExplanation = feedback.successExplanation,
        correctAnswer = feedback.correctAnswer?.displayText(),
        glossary = glossary,
        retryAvailable = feedback.retryAvailable,
        onRetry = onRetry,
        onContinue = onAdvance,
    )
}

/** Separación entre los dos pulsos hápticos del estado de error. */
private const val HAPTIC_ERROR_GAP_MILLIS = 90L

/** Aire extra al final del scroll cuando el sheet de feedback está visible. */
private const val FEEDBACK_RESERVED_DP = 72

/**
 * Panel ámbar de advertencia (ADR-067/ADR-068): superficie y acento de aviso,
 * contenido libre y una única acción «Continuar». Es el patrón compartido del
 * dictado con erratas, la pronunciación mejorable y la aprobación parcial.
 */
@Composable
private fun AmberFeedbackPanel(
    title: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    continueLabel: String = "Continuar",
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val extended = linguaExtendedColors()
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(extended.feedbackWarningSurface),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(extended.feedbackWarningEdge),
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = extended.warningInk,
            )
            content()
            PrimaryButton3D(
                text = continueLabel,
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            if (secondaryLabel != null && onSecondary != null) {
                TextButton(
                    onClick = onSecondary,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(text = secondaryLabel)
                }
            }
        }
    }
}

/**
 * Dictado aprobado con erratas: estado de advertencia ámbar. No penaliza
 * corazones ni racha; cada corrección muestra la forma esperada en negrita.
 */
@Composable
private fun DictationWarningPanel(
    corrections: List<WordCorrection>,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = linguaExtendedColors()
    AmberFeedbackPanel(
        title = "¡Bien! Revisa la ortografía:",
        onContinue = onContinue,
        modifier = modifier,
    ) {
        corrections.forEach { correction ->
            Text(
                text =
                    buildAnnotatedString {
                        append(correction.typed)
                        append(" → ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(correction.expected)
                        }
                    },
                style = MaterialTheme.typography.bodyLarge,
                color = extended.warningInk,
            )
        }
    }
}

/** Repetición aprobada con palabras que el STT no reconoció: consejo suave. */
@Composable
private fun PronunciationTipPanel(
    missingWords: List<String>,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = linguaExtendedColors()
    AmberFeedbackPanel(
        title = "¡Bien! Casi perfecto",
        onContinue = onContinue,
        modifier = modifier,
    ) {
        Text(
            text =
                buildAnnotatedString {
                    append("Repasa la pronunciación de: ")
                    missingWords.forEachIndexed { index, word ->
                        if (index > 0) append(", ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("«$word»") }
                    }
                },
            style = MaterialTheme.typography.bodyLarge,
            color = extended.warningInk,
        )
    }
}

/**
 * Frase objetivo coloreada palabra por palabra: verde exacta, ámbar
 * aproximada y rojo no reconocida (ADR-077).
 */
@Composable
private fun speechTokensPhrase(
    tokens: List<SpeechTokenMatch>,
    target: String,
): AnnotatedString {
    val colors = MaterialTheme.colorScheme
    val extended = linguaExtendedColors()
    if (tokens.isEmpty()) return AnnotatedString(target)
    return buildAnnotatedString {
        tokens.forEachIndexed { index, token ->
            if (index > 0) append(' ')
            val color =
                when (token.status) {
                    SpeechMatchStatus.MATCHED -> colors.primary
                    SpeechMatchStatus.APPROXIMATE -> extended.warningInk
                    SpeechMatchStatus.MISSING -> extended.destructiveInk
                }
            val weight = if (token.status == SpeechMatchStatus.MISSING) FontWeight.Bold else FontWeight.SemiBold
            withStyle(SpanStyle(color = color, fontWeight = weight)) { append(token.word) }
        }
    }
}

/**
 * Primer fallo de voz (segunda oportunidad gratuita): aviso suave con lo
 * reconocido/faltante, «Reintentar» como acción primaria y salida explícita
 * de que continuar aplica la penalización estándar.
 */
@Composable
private fun VoiceRetryPanel(
    hint: String?,
    target: String?,
    tokens: List<SpeechTokenMatch>,
    accuracyPercent: Int,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = linguaExtendedColors()
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(extended.sheetWarm)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Casi lo tienes",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = extended.sheetTitleInk,
        )
        Text(
            text = "Inténtalo una vez más: esta repetición no cuesta corazón.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        target?.let { phrase ->
            Text(
                text = speechTokensPhrase(tokens, phrase),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = "Precisión: $accuracyPercent% · Mínimo: ${(VoiceRepeatRules.ACCEPT_RATIO * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        hint?.let { detail ->
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PrimaryButton3D(
            text = "Reintentar",
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(text = "Saltar (pierde 1 ❤️)")
        }
    }
}

/** Acciones previas a calificar según el tipo de ejercicio. */
@Composable
private fun ActionButtons(
    exercise: Exercise,
    selectedOption: Int?,
    chosenCount: Int,
    listening: Boolean,
    clozeComplete: Boolean,
    freeSpeakingReady: Boolean,
    freeSpeakingComplete: Boolean,
    typedTextReady: Boolean,
    onSubmitSelection: () -> Unit,
    onSubmitTokens: () -> Unit,
    onSubmitCloze: () -> Unit,
    onSubmitFreeSpeaking: () -> Unit,
    onSubmitTyped: () -> Unit,
    onSkipSpeech: () -> Unit,
) {
    val feedbackPlayer = LocalInteractionFeedback.current
    when {
        exercise is Exercise.MultipleChoice ||
            exercise is Exercise.KanaChoose ||
            exercise is Exercise.KanjiReading ||
            exercise is Exercise.ParticleFill ||
            exercise is Exercise.ListenChoose ||
            exercise is Exercise.AudioOnlyPrompt ->
            PrimaryButton3D(
                text = "Siguiente",
                onClick = onSubmitSelection,
                enabled = selectedOption != null,
                modifier = Modifier.fillMaxWidth(),
            )
        exercise is Exercise.Translate || exercise is Exercise.OrderWords ->
            PrimaryButton3D(
                text = "Comprobar",
                onClick = onSubmitTokens,
                enabled = chosenCount > 0,
                modifier = Modifier.fillMaxWidth(),
            )
        exercise is Exercise.ClozeDragDrop ->
            PrimaryButton3D(
                text = "Comprobar",
                onClick = onSubmitCloze,
                enabled = clozeComplete,
                modifier = Modifier.fillMaxWidth(),
            )
        exercise is Exercise.FreeSpeakingPrompt && freeSpeakingReady ->
            PrimaryButton3D(
                text = "Comprobar",
                onClick = onSubmitFreeSpeaking,
                enabled = freeSpeakingComplete,
                modifier = Modifier.fillMaxWidth(),
            )
        exercise is Exercise.ListenType ->
            PrimaryButton3D(
                text = "Comprobar",
                onClick = onSubmitTyped,
                enabled = typedTextReady,
                modifier = Modifier.fillMaxWidth(),
            )
        exercise is Exercise.SpeakRepeat ->
            TextButton(
                onClick = {
                    feedbackPlayer.play(FeedbackCue.TAP)
                    onSkipSpeech()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = !listening,
            ) { Text(text = "No puedo hablar ahora") }
    }
}

/**
 * Repetición hablada (SpeakRepeat, Fase 2.3): escucha el modelo con TTS y
 * repite con el micrófono; muestra lo que el STT reconoció. Sin STT/permiso se
 * puede omitir sin penalización (B-02, I3).
 */
@Composable
private fun SpeechPanel(
    target: String,
    listening: Boolean,
    recognized: String?,
    audioAvailable: Boolean,
    speechAvailable: Boolean,
    answerLocked: Boolean,
    glossary: Map<String, List<String>>,
    onPlay: () -> Unit,
    onPlayAtSpeed: (Float) -> Unit,
    onRecord: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    speaking: Boolean = false,
    micPermissionDenied: Boolean = false,
    audioLoading: Boolean = false,
    speechLoading: Boolean = false,
    voiceAttempts: Int = 0,
    context: String? = null,
) {
    // Si el usuario pulsa el micrófono mientras Vosk carga, la captura queda
    // encolada y arranca sola en cuanto el motor pasa a Ready (sin bloquear).
    var recordQueued by remember { mutableStateOf(false) }
    val autoRecordPending = recordQueued && speechAvailable && !speechLoading && !answerLocked && !listening
    LaunchedEffect(autoRecordPending) {
        if (autoRecordPending) {
            recordQueued = false
            onRecord()
        }
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DialoguePromptBubble(
            prompt = target,
            context = context,
            glossary = glossary,
            trailing = {
                AudioPanel(
                    title = "",
                    onPlay = onPlay,
                    onPlayAtSpeed = onPlayAtSpeed,
                    // Mutex de audio: sin Play ni velocidades mientras se graba.
                    enabled = audioAvailable && !listening,
                    speaking = speaking,
                    loading = audioLoading,
                )
            },
        )
        if (!speechAvailable && !speechLoading) {
            InfoBanner(
                message = "Reconocimiento de voz no disponible en este dispositivo.",
            )
        }
        if (micPermissionDenied) {
            InfoBanner(
                message = "Permiso de micrófono denegado. Puedes omitir el ejercicio.",
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            MicListeningButton(
                listening = listening,
                onClick = {
                    if (speechLoading && !speechAvailable) recordQueued = true else onRecord()
                },
                enabled = (speechAvailable || speechLoading) && !listening && !answerLocked,
                loading = speechLoading && !speechAvailable,
            )
        }
        Text(
            text =
                when {
                    listening -> "Escuchando…"
                    speechLoading && recordQueued -> "Preparando micrófono… empezará en cuanto esté listo"
                    speechLoading -> "Preparando micrófono…"
                    !speechAvailable -> "Voz no disponible"
                    answerLocked -> "Respuesta enviada"
                    voiceAttempts >= 1 -> "Segunda oportunidad: este intento no cuesta corazón"
                    else -> "Toca el micrófono y repite la frase"
                },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        recognized?.let { text ->
            Text(
                text = "Lo que reconoció el micrófono: \"$text\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        if (listening) {
            PrimaryButton3D(
                text = "Detener grabación",
                onClick = onStop,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Dictado libre (ListenType): su propio campo de texto y botón Comprobar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypePanel(
    audioTitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    onPlay: () -> Unit,
    onPlayAtSpeed: (Float) -> Unit,
    audioEnabled: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    speaking: Boolean = false,
    audioLoading: Boolean = false,
    context: String? = null,
) {
    val bringIntoView = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(focused, imeVisible) {
        if (focused && imeVisible) {
            bringIntoView.bringIntoView()
        }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DialoguePromptBubble(
            prompt = "",
            context = context,
            trailing = {
                AudioPanel(
                    title = audioTitle,
                    onPlay = onPlay,
                    onPlayAtSpeed = onPlayAtSpeed,
                    enabled = audioEnabled,
                    speaking = speaking,
                    loading = audioLoading,
                )
            },
        )
        if (imeVisible) {
            // Fila compacta sobre el campo: repetir el audio sin cerrar el teclado.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onPlay, enabled = audioEnabled) {
                    Text(text = "▶ Escuchar")
                }
                TextButton(onClick = { onPlayAtSpeed(0.75f) }, enabled = audioEnabled) {
                    Text(text = "0.75x")
                }
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(text = "Tu dictado") },
            enabled = enabled,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoView)
                    .onFocusChanged { focused = it.isFocused },
        )
    }
}

@Composable
private fun OptionsStep(
    prompt: String,
    options: List<String>,
    selectedIndex: Int?,
    correctIndex: Int,
    answerLocked: Boolean,
    graded: Boolean,
    revealCorrect: Boolean,
    onPickOption: (Int) -> Unit,
    modifier: Modifier = Modifier,
    glossary: Map<String, List<String>> = emptyMap(),
    glossTokens: (String) -> List<GlossedToken> = { emptyList() },
    onPlayWord: (String, String?) -> Unit = { _, _ -> },
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlossedPrompt(
            text = prompt,
            glossary = glossary,
            glossTokens = glossTokens,
            onPlayWord = onPlayWord,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        options.forEachIndexed { index, option ->
            val status =
                when {
                    !graded -> OptionStatus.NEUTRAL
                    index == selectedIndex ->
                        if (index == correctIndex) {
                            OptionStatus.CORRECT
                        } else {
                            OptionStatus.INCORRECT
                        }
                    revealCorrect && index == correctIndex -> OptionStatus.CORRECT
                    else -> OptionStatus.NEUTRAL
                }
            OptionCard(
                text = option,
                selected = selectedIndex == index,
                enabled = !answerLocked,
                status = status,
                onClick = { onPickOption(index) },
                translations =
                    LessonGlossary.lookupPhrase(glossary, option)
                        ?: listOf("Sin traducción en el glosario"),
            )
        }
    }
}

/**
 * Enunciado con glosario preciso por token cuando el léxico de la lección está
 * cargado; si no hay tokens, conserva el glosario legado por palabra.
 */
@Composable
private fun GlossedPrompt(
    text: String,
    glossary: Map<String, List<String>>,
    glossTokens: (String) -> List<GlossedToken>,
    onPlayWord: (String, String?) -> Unit,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = glossTokens(text)
    if (tokens.isEmpty()) {
        WordGlossaryText(
            text = text,
            glossary = glossary,
            modifier = modifier,
            style = style,
            color = color,
        )
    } else {
        GlossedText(
            text = text,
            tokens = tokens,
            infoFor = { token ->
                WordGlossaryInfo(
                    term = token.text,
                    translations = LessonGlossary.lookup(glossary, token.text).orEmpty(),
                    pronunciationLabel = token.pronunciationLabel,
                    pronunciationKey = token.pronunciationKey,
                    alternatives = token.alternatives,
                )
            },
            onPlayAudio = { info -> onPlayWord(info.term, info.pronunciationKey) },
            modifier = modifier,
            style = style,
            color = color,
        )
    }
}

/**
 * Reproductor de audio del ejercicio (ADR-037/ADR-038): la tarjeta compartida
 * mantiene el botón circular, la onda y la píldora de velocidad; sin voz
 * disponible queda inactiva en lugar de bloquear el ejercicio (degradación I1).
 */
@Composable
private fun AudioPanel(
    title: String,
    onPlay: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onPlayAtSpeed: ((Float) -> Unit)? = null,
    speaking: Boolean = false,
    loading: Boolean = false,
) {
    AudioPlayerCard(
        title = if (enabled || loading) title else "Voz no disponible en este dispositivo",
        playing = speaking,
        enabled = enabled,
        onPlay = onPlay,
        onPlayAtSpeed = onPlayAtSpeed,
        modifier = modifier,
        loading = loading,
    )
}

private fun semanticRegisterLabel(register: Exercise.SemanticRegister): String =
    when (register) {
        Exercise.SemanticRegister.NEUTRAL -> "Neutro"
        Exercise.SemanticRegister.FORMAL -> "Formal"
        Exercise.SemanticRegister.INFORMAL -> "Informal"
        Exercise.SemanticRegister.LITERARY -> "Literario"
        Exercise.SemanticRegister.COLLOQUIAL -> "Coloquial"
    }

/** Altura mínima del área de respuesta: dos filas de fichas + separación. */
private val AnswerAreaMinHeight = 112.dp

/**
 * Área de respuesta del constructor de oraciones: las fichas elegidas se
 * pintan en `FlowRow` para que envuelvan en varias líneas completas (nunca se
 * recortan horizontalmente), dentro de una guía con borde sutil y altura
 * mínima estable para que el tablero no salte al colocar la primera palabra.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChosenTokensArea(
    tokens: List<IndexedToken>,
    hint: String,
    answerLocked: Boolean,
    gradedStatus: OptionStatus,
    wrongTokenIds: Set<Int> = emptySet(),
    onToggleToken: (Int) -> Unit,
    translationsFor: (String) -> List<String>?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    FlowRow(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = AnswerAreaMinHeight)
                .clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .padding(LinguaSpacing.S_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(LinguaSpacing.S_DP.dp),
        verticalArrangement = Arrangement.spacedBy(LinguaSpacing.S_DP.dp),
    ) {
        if (tokens.isEmpty()) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp),
            )
        } else {
            tokens.forEach { token ->
                TokenChip(
                    token = token.text,
                    selected = true,
                    enabled = !answerLocked,
                    onToggle = { onToggleToken(token.id) },
                    translations = translationsFor(token.text),
                    // Solo las fichas fuera de la secuencia esperada se pintan
                    // en rojo; el resto no se castiga en bloque.
                    status =
                        when {
                            token.id in wrongTokenIds -> OptionStatus.INCORRECT
                            gradedStatus == OptionStatus.CORRECT -> OptionStatus.CORRECT
                            else -> OptionStatus.NEUTRAL
                        },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenBoard(
    header: String,
    uiState: LessonUiState,
    answerLocked: Boolean,
    result: Boolean?,
    onToggleToken: (Int) -> Unit,
    glossTokens: (String) -> List<GlossedToken> = { emptyList() },
    onPlayWord: (String, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val gradedStatus =
        when (result) {
            true -> OptionStatus.CORRECT
            false -> OptionStatus.INCORRECT
            null -> OptionStatus.NEUTRAL
        }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlossedPrompt(
            text = header,
            glossary = uiState.glossary,
            glossTokens = glossTokens,
            onPlayWord = onPlayWord,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        ChosenTokensArea(
            tokens = uiState.tokens.chosenTokens,
            hint = "Toca las palabras para construir la frase",
            answerLocked = answerLocked,
            gradedStatus = gradedStatus,
            onToggleToken = onToggleToken,
            translationsFor = { token -> uiState.translationsFor(token) },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            uiState.tokens.availableTokens.forEach { token ->
                TokenChip(
                    token = token.text,
                    selected = false,
                    enabled = !answerLocked,
                    onToggle = { onToggleToken(token.id) },
                    translations = uiState.translationsFor(token.text),
                )
            }
        }
    }
}

private fun LessonUiState.translationsFor(token: String): List<String> =
    LessonGlossary.lookupPhrase(glossary, token) ?: listOf("Sin traducción en el glosario")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderWordsBoard(
    uiState: LessonUiState,
    answerLocked: Boolean,
    result: Boolean?,
    sourcePhrase: String?,
    audioText: String?,
    audioAvailable: Boolean,
    speaking: Boolean,
    onPlay: () -> Unit,
    onPlayAtSpeed: (Float) -> Unit,
    onToggleToken: (Int) -> Unit,
    glossTokens: (String) -> List<GlossedToken> = { emptyList() },
    onPlayWord: (String, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val gradedStatus =
        when (result) {
            true -> OptionStatus.CORRECT
            false -> OptionStatus.INCORRECT
            null -> OptionStatus.NEUTRAL
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        sourcePhrase?.let { guide ->
            GlossedPrompt(
                text = guide,
                glossary = uiState.glossary,
                glossTokens = glossTokens,
                onPlayWord = onPlayWord,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (audioText != null && audioAvailable) {
            AudioPanel(
                title = "",
                onPlay = onPlay,
                onPlayAtSpeed = onPlayAtSpeed,
                enabled = audioAvailable,
                speaking = speaking,
                loading = uiState.speech.audioLoading,
            )
        }
        ChosenTokensArea(
            tokens = uiState.tokens.chosenTokens,
            hint = "Toca las palabras de abajo para ordenar la frase",
            answerLocked = answerLocked,
            gradedStatus = gradedStatus,
            onToggleToken = onToggleToken,
            translationsFor = { token -> uiState.translationsFor(token) },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            uiState.tokens.availableTokens.forEach { token ->
                TokenChip(
                    token = token.text,
                    selected = false,
                    enabled = !answerLocked,
                    onToggle = { onToggleToken(token.id) },
                    translations = uiState.translationsFor(token.text),
                )
            }
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "Cargando la lección…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Invalid(
    modifier: Modifier = Modifier,
    onExit: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "No pudimos abrir la lección", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Vuelve al camino e inténtalo de nuevo",
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onExit) { Text(text = "Salir") }
    }
}

@Preview(showBackground = true)
@Composable
private fun LessonScreenPreview() {
    LinguaTheme {
        val previewState =
            LessonUiState(
                loading = false,
                lessonTitle = "Saludos",
                exercises =
                    listOf(
                        Exercise.MultipleChoice(
                            id = ExerciseId("ex-1"),
                            question = "Elige la traducción",
                            options = listOf("Hello", "Bye", "Good morning"),
                            correctIndex = 0,
                        ),
                    ),
                tokens =
                    TokensState(
                        availableTokens =
                            listOf(
                                IndexedToken(0, "hola"),
                                IndexedToken(1, "mundo"),
                            ),
                    ),
            )
        ExerciseStage(
            uiState = previewState,
            onPickOption = {},
            onSubmitSelection = {},
            onToggleToken = {},
            onSubmitTokens = {},
            onMatchLeft = {},
            onMatchRight = {},
            onFillCloze = { _, _ -> },
            onClearCloze = {},
            onSubmitCloze = {},
            onTypedTextChange = {},
            onSubmitTyped = {},
            onSpeakRequest = {},
            onSkipSpeech = {},
            onFreeSpeakStart = {},
            onFreeSpeakRestart = {},
            onFreeSpeakWrittenChange = {},
            onFreeSpeakWrittenSubmit = {},
            onFreeSpeakModeChange = {},
            onFreeSpeakStop = {},
            onFreeSpeakRate = { _, _ -> },
            onSubmitFreeSpeaking = {},
            onFreeSpeakSkip = {},
            onPlayModelAnswer = {},
            onRetry = {},
            onAdvance = {},
            onPlayAudio = {},
            onPlayAtSpeed = {},
            onRevealNearMiss = {},
            onOpenBrief = {},
            onExit = {},
        )
    }
}
