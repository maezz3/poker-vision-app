package com.example.pokervision.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pokervision.R
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.model.russianName
import com.example.pokervision.ui.components.PlayingCardFace
import com.example.pokervision.ui.components.PokerTopBar
import com.example.pokervision.ui.components.TrainerModeSwitch
import com.example.pokervision.ui.components.TrainerStatsStrip

/** Тренажёр «Угадай комбинацию»: раздача 5–7 карт, 10 вариантов ответа, разбор и следующая рука. */
@Composable
fun TrainerScreen(
    state: TrainerUiState,
    stats: ProgressStats,
    onAnswer: (HandRank) -> Unit,
    onNextDeal: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCollect: () -> Unit = {},
    onOpenWinner: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(state.answered) {
            if (state.answered) {
                // После ответа плавно прокручиваем к карточке разбора, чтобы результат был виден сразу.
                withFrameNanos { }
                scrollState.animateScrollTo(
                    value = scrollState.maxValue,
                    animationSpec = tween(durationMillis = 260),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            PokerTopBar(
                title = "Тренажёр",
                subtitle = "Угадай комбинацию",
                onBack = onBack,
            )
            Spacer(Modifier.height(10.dp))

            TrainerModeSwitch(
                selected = TrainerMode.GUESS,
                onSelect = { mode ->
                    when (mode) {
                        TrainerMode.GUESS -> Unit
                        TrainerMode.COLLECT -> onOpenCollect()
                        TrainerMode.WINNER -> onOpenWinner()
                    }
                },
            )
            Spacer(Modifier.height(12.dp))

            TrainerStatsStrip(progress = stats.progress(TrainerMode.GUESS))
            Spacer(Modifier.height(16.dp))

            key(state.deal) {
                HandCards(
                    cards = state.deal.cards,
                    highlighted = if (state.answered) state.deal.handResult.bestFive.toSet() else emptySet(),
                )
            }
            Spacer(Modifier.height(16.dp))

            Text(
                text = if (state.answered) "Варианты ответа" else "Какая комбинация собрана?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))

            HandRank.entries.chunked(2).forEach { rowRanks ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowRanks.forEach { rank ->
                        AnswerOptionButton(
                            rank = rank,
                            state = state,
                            onAnswer = onAnswer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowRanks.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (state.answered) {
                Spacer(Modifier.height(4.dp))
                AnswerFeedback(state = state)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onNextDeal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("Следующая раздача")
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun HandCards(
    cards: List<Card>,
    highlighted: Set<Card>,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 240))
    }
    val rows = when {
        cards.size <= 5 -> listOf(cards)
        cards.size == 6 -> cards.chunked(3)
        else -> listOf(cards.take(4), cards.drop(4))
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress.value
                translationY = (1f - progress.value) * 16.dp.toPx()
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                rowCards.forEach { card ->
                    PlayingCardFace(
                        card = card,
                        highlighted = card in highlighted,
                        modifier = Modifier
                            .width(60.dp)
                            .height(88.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerOptionButton(
    rank: HandRank,
    state: TrainerUiState,
    onAnswer: (HandRank) -> Unit,
    modifier: Modifier = Modifier,
) {
    val answered = state.answered
    val isCorrectOption = answered && rank == state.correctRank
    val isWrongSelected = answered && rank == state.selected && !isCorrectOption

    val containerColor: Color
    val contentColor: Color
    val borderColor: Color
    when {
        isCorrectOption -> {
            containerColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            borderColor = MaterialTheme.colorScheme.primary
        }

        isWrongSelected -> {
            containerColor = MaterialTheme.colorScheme.errorContainer
            contentColor = MaterialTheme.colorScheme.onErrorContainer
            borderColor = MaterialTheme.colorScheme.error
        }

        answered -> {
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            borderColor = MaterialTheme.colorScheme.outlineVariant
        }

        else -> {
            containerColor = MaterialTheme.colorScheme.surface
            contentColor = MaterialTheme.colorScheme.onSurface
            borderColor = MaterialTheme.colorScheme.outline
        }
    }

    OutlinedButton(
        onClick = { onAnswer(rank) },
        enabled = !answered,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor,
        ),
        border = BorderStroke(if (isCorrectOption || isWrongSelected) 2.dp else 1.dp, borderColor),
    ) {
        Text(
            text = rank.russianName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isCorrectOption) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AnswerFeedback(state: TrainerUiState) {
    val correct = state.isCorrect == true
    val accentColor = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val onAccentColor = if (correct) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(2.dp, accentColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (correct) R.drawable.ic_check else R.drawable.ic_close,
                        ),
                        contentDescription = null,
                        tint = onAccentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (correct) "Верно!" else "Не угадал",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!correct && state.selected != null) {
                        Text(
                            text = "Твой ответ: ${state.selected.russianName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Правильная комбинация",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.correctRank.russianName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = state.deal.handResult.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_cards),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Карты лучшей пятёрки выделены рамкой",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
