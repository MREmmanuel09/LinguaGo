package dev.linguago.feature.lesson

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.linguago.core.ui.components.LinguaCard3D
import dev.linguago.core.ui.components.LinguaIcons
import dev.linguago.core.ui.components.LumiMascot
import dev.linguago.core.ui.components.LumiMood
import dev.linguago.core.ui.components.PrimaryButton3D
import dev.linguago.core.ui.theme.LinguaTheme

/**
 * Corrección obligatoria antes de cerrar la lección (ADR-036): repetir los
 * ejercicios fallados es la única acción para completar la sesión. La X de
 * salida cancela la lección (no se guarda el XP).
 */
@Composable
fun MistakeReviewSheet(
    mistakeCount: Int,
    total: Int,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        LinguaCard3D(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                    Image(
                        painter = painterResource(LinguaIcons.CloseRes),
                        contentDescription = "Salir y cancelar la lección",
                        modifier = Modifier.size(18.dp),
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                }
            }
            LumiMascot(
                size = 44.dp,
                mood = LumiMood.ENCOURAGING,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Corrige tus errores",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text =
                    "Fallaste $mistakeCount de $total ejercicios. " +
                        "Corrígelos para afianzar antes de cerrar la lección.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton3D(
                text = if (mistakeCount == 1) "Corregir 1 error" else "Corregir $mistakeCount errores",
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MistakeReviewSheetPreview() {
    LinguaTheme {
        MistakeReviewSheet(
            mistakeCount = 2,
            total = 10,
            onRetry = {},
            onCancel = {},
        )
    }
}
