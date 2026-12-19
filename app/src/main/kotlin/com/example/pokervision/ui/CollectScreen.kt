package com.example.pokervision.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pokervision.R
import com.example.pokervision.camera.CameraPreview
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.HandReference
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.model.russianName
import com.example.pokervision.ui.components.PlayingCardBack
import com.example.pokervision.ui.components.PokerTopBar
import com.example.pokervision.ui.components.TrainerModeSwitch

/** Тренажёр «Собери комбинацию»: задание + real-time камера + проверка стабильной руки. */
@Composable
fun CollectScreen(
    state: CollectUiState,
    onStableCards: (Set<Card>) -> Unit,
    onNextTask: () -> Unit,
    onAnalyzeFrame: (Bitmap) -> List<DetectedCard>,
    onBack: () -> Unit,
    onOpenGuess: () -> Unit,
    modifier: Modifier = Modifier,
    stats: ProgressStats = ProgressStats(),
    onOpenWinner: () -> Unit = {},
) {
    val targetInfo = remember(state.target) {
        HandReference.first { it.rank == state.target }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            PokerTopBar(
                title = "Собери комбинацию",
                subtitle = "Разложи карты — камера проверит",
                onBack = onBack,
            )
            Spacer(Modifier.height(10.dp))

            TrainerModeSwitch(
                selected = TrainerMode.COLLECT,
                onSelect = { mode ->
                    when (mode) {
                        TrainerMode.GUESS -> onOpenGuess()
                        TrainerMode.COLLECT -> Unit
                        TrainerMode.WINNER -> onOpenWinner()
                    }
                },
            )
            Spacer(Modifier.height(10.dp))

            TaskCard(
                target = state.target,
                description = targetInfo.description,
                collected = stats.progress(TrainerMode.COLLECT).answered,
            )
            Spacer(Modifier.height(10.dp))

            CameraPreview(
                isProcessing = false,
                onPhotoCaptured = { bitmap ->
                    if (!bitmap.isRecycled) bitmap.recycle()
                },
                onCaptureError = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onAnalyzeFrame = onAnalyzeFrame,
                showStatusPanel = false,
                showCaptureButton = false,
                pauseAnalysis = state.solved,
                resetKey = state.taskId,
                onStableCardsChanged = onStableCards,
            )
            Spacer(Modifier.height(10.dp))

            CollectStatusPanel(state = state)
            if (state.solved) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onNextTask,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("Следующее задание")
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TaskCard(
    target: HandRank,
    description: String,
    collected: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ЗАДАНИЕ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                if (collected > 0) {
                    Text(
                        text = "Собрано: $collected",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                PlayingCardBack(
                    compact = true,
                    modifier = Modifier
                        .width(22.dp)
                        .height(30.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = target.russianName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun CollectStatusPanel(
    state: CollectUiState,
    modifier: Modifier = Modifier,
) {
    val currentHand = state.currentHand
    val count = state.stableCards.size
    val solved = state.solved
    val wrong = !solved && currentHand != null && count in 5..7

    val containerColor = when {
        solved -> MaterialTheme.colorScheme.primaryContainer
        wrong -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        solved -> MaterialTheme.colorScheme.onPrimaryContainer
        wrong -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val title = when {
        solved -> "Готово! ${state.target.russianName} собран"
        wrong -> "Сейчас: ${currentHand.rank.russianName} — не то"
        count in 5..7 -> "Проверяем комбинацию…"
        count > 0 -> "Видно карт: $count из 5–7"
        else -> "Разложи карты перед камерой"
    }
    val detail = when {
        solved -> "Комбинация засчитана в прогресс"
        wrong -> "Нужно: ${state.target.russianName}"
        count == 0 -> "Нужно: ${state.target.russianName}"
        else -> "Нужно: ${state.target.russianName} · держи карты ровно"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (solved) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                )
            }
        }
    }
}
