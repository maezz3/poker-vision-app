package com.example.pokervision.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pokervision.camera.CameraPreview
import com.example.pokervision.ml.FakeCardDetector
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.StandardDeck
import com.example.pokervision.model.Suit
import com.example.pokervision.model.russianName
import com.example.pokervision.model.shortLabel
import com.example.pokervision.poker.HandEvaluator
import com.example.pokervision.ui.components.PlayingCardFace
import com.example.pokervision.ui.components.PokerTopBar
import com.example.pokervision.ui.theme.JetBrainsMonoFamily
import com.example.pokervision.ui.theme.PokerVisionTheme
import kotlin.math.roundToInt

/**
 * Единственный экран приложения.
 *
 * Idle/Processing — превью камеры с кнопкой «Снять»;
 * Result — распознанные карты, комбинация, описание и «Сбросить»;
 * Error — понятное сообщение и кнопка повтора.
 */
@Composable
fun MainScreen(
    uiState: MainUiState,
    detectorModeLabel: String,
    onPhotoCaptured: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    onAnalyzeFrame: (Bitmap) -> List<DetectedCard> = { emptyList() },
    onBack: (() -> Unit)? = null,
    onReplaceCard: (DetectedCard, Card) -> Unit = { _, _ -> },
    onRemoveCard: (DetectedCard) -> Unit = {},
) {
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
            Header(detectorModeLabel = detectorModeLabel, onBack = onBack)
            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (uiState) {
                    MainUiState.Idle,
                    MainUiState.Processing,
                    -> CameraPreview(
                        isProcessing = uiState is MainUiState.Processing,
                        onPhotoCaptured = onPhotoCaptured,
                        onCaptureError = onCaptureError,
                        onAnalyzeFrame = onAnalyzeFrame,
                        modifier = Modifier.fillMaxSize(),
                    )

                    is MainUiState.Result -> ResultContent(
                        state = uiState,
                        onReset = onReset,
                        onReplaceCard = onReplaceCard,
                        onRemoveCard = onRemoveCard,
                        modifier = Modifier.fillMaxSize(),
                    )

                    is MainUiState.Error -> ErrorContent(
                        message = uiState.message,
                        onRetry = onReset,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Header(
    detectorModeLabel: String,
    onBack: (() -> Unit)?,
) {
    Column {
        PokerTopBar(
            title = "Камера",
            subtitle = "Real-time распознавание комбинаций",
            onBack = onBack,
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = detectorModeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ResultContent(
    state: MainUiState.Result,
    onReset: () -> Unit,
    onReplaceCard: (DetectedCard, Card) -> Unit,
    onRemoveCard: (DetectedCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hand = state.handResult
    val bestFive = hand.bestFive.toSet()
    var editingCard by remember { mutableStateOf<DetectedCard?>(null) }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = "Результат распознавания",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = hand.rank.russianName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = hand.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Распознанные карты (${state.detectedCards.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Нажмите на карту, чтобы заменить её" +
                if (state.detectedCards.size > HandEvaluator.MIN_CARDS) " или убрать лишнюю." else ".",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.detectedCards.size > 5) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Выделены 5 карт, вошедших в лучшую комбинацию.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))

        // Простая сетка 3 колонки: до 7 карт, поэтому максимум 3 ряда.
        state.detectedCards.chunked(3).forEach { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowCards.forEach { detected ->
                    PlayingCardBadge(
                        detected = detected,
                        highlighted = detected.card in bestFive,
                        onClick = { editingCard = detected },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowCards.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onReset,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Сбросить")
        }
        Spacer(Modifier.height(8.dp))
    }

    editingCard?.let { current ->
        CardEditDialog(
            current = current,
            allCards = state.detectedCards,
            onSelect = { replacement ->
                editingCard = null
                onReplaceCard(current, replacement)
            },
            onRemove = {
                editingCard = null
                onRemoveCard(current)
            },
            onDismiss = { editingCard = null },
        )
    }
}

@Composable
private fun CardEditDialog(
    current: DetectedCard,
    allCards: List<DetectedCard>,
    onSelect: (Card) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val canRemove = allCards.size > HandEvaluator.MIN_CARDS
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Заменить карту",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                Text(
                    text = "Сейчас: ${current.card.shortLabel}. Выберите новую карту" +
                        if (canRemove) " или уберите лишнюю." else ".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(StandardDeck, key = { "${it.rank.name}_${it.suit.name}" }) { card ->
                        val isCurrent = card == current.card
                        val usedByOther = allCards.any { it.card == card && it.card != current.card }
                        PlayingCardFace(
                            card = card,
                            compact = true,
                            highlighted = isCurrent,
                            dimmed = usedByOther,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.68f)
                                .clip(RoundedCornerShape(8.dp))
                                .semantics { contentDescription = "Выбрать ${card.shortLabel}" }
                                .clickable(enabled = !usedByOther) { onSelect(card) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (canRemove) {
                TextButton(onClick = onRemove) {
                    Text("Убрать карту")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

@Composable
private fun PlayingCardBadge(
    detected: DetectedCard,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRedSuit = detected.card.suit == Suit.HEARTS || detected.card.suit == Suit.DIAMONDS
    val inkColor = if (isRedSuit) Color(0xFFC62828) else Color(0xFF1C1B1F)
    val borderColor = if (highlighted) {
        Color(0xFF1B5E49)
    } else {
        Color(0xFFC7D1CC)
    }

    // Бейдж всегда светлый, как настоящая карта, — одинаково читается в светлой и тёмной теме.
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFFFEFA),
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, borderColor),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = detected.card.shortLabel,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFamily,
                color = inkColor,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (detected.manuallyEdited) {
                    "вручную"
                } else {
                    "${(detected.confidence.coerceIn(0f, 1f) * 100).roundToInt()}%"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF46504B),
            )
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Не получилось",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Попробовать снова")
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 800)
@Composable
private fun ResultContentPreview() {
    PokerVisionTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            ResultContent(
                state = MainUiState.Result(
                    handResult = HandEvaluator.evaluate(FakeCardDetector.DEMO_HAND),
                    detectedCards = FakeCardDetector.demoDetections(),
                ),
                onReset = {},
                onReplaceCard = { _, _ -> },
                onRemoveCard = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
