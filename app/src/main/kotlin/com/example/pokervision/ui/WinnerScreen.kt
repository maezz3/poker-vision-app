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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pokervision.R
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.Card
import com.example.pokervision.model.HandResult
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.model.russianName
import com.example.pokervision.poker.Winner
import com.example.pokervision.poker.WinnerDeal
import com.example.pokervision.ui.components.PlayingCardFace
import com.example.pokervision.ui.components.PokerTopBar
import com.example.pokervision.ui.components.TrainerModeSwitch
import com.example.pokervision.ui.components.TrainerStatsStrip

/**
 * Тренажёр «Кто выиграл?»: 5 общих карт стола и по 2 карты у двух игроков.
 * Игрок выбирает победителя (или ничью), затем видит разбор обеих рук.
 */
@Composable
fun WinnerScreen(
    state: WinnerUiState,
    stats: ProgressStats,
    onAnswer: (Winner) -> Unit,
    onNextDeal: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGuess: () -> Unit = {},
    onOpenCollect: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(state.answered) {
            if (state.answered) {
                // После ответа прокручиваем к разбору рук, чтобы результат был виден сразу.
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
                subtitle = TrainerMode.WINNER.fullName,
                onBack = onBack,
            )
            Spacer(Modifier.height(10.dp))

            TrainerModeSwitch(
                selected = TrainerMode.WINNER,
                onSelect = { mode ->
                    when (mode) {
                        TrainerMode.GUESS -> onOpenGuess()
                        TrainerMode.COLLECT -> onOpenCollect()
                        TrainerMode.WINNER -> Unit
                    }
                },
            )
            Spacer(Modifier.height(12.dp))

            TrainerStatsStrip(progress = stats.progress(TrainerMode.WINNER))
            Spacer(Modifier.height(16.dp))

            key(state.deal) {
                DealCards(state = state)
            }
            Spacer(Modifier.height(16.dp))

            Text(
                text = if (state.answered) "Варианты ответа" else "Кто выиграет раздачу?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Winner.entries.forEach { winner ->
                    WinnerOptionButton(
                        winner = winner,
                        state = state,
                        onAnswer = onAnswer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.answered) {
                Spacer(Modifier.height(16.dp))
                WinnerFeedback(state = state)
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
private fun DealCards(state: WinnerUiState) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 240))
    }
    val deal = state.deal
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress.value
                translationY = (1f - progress.value) * 16.dp.toPx()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "СТОЛ · 5 ОБЩИХ КАРТ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    deal.board.forEach { card ->
                        PlayingCardFace(
                            card = card,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.7f),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlayerHand(
                title = "Игрок 1",
                cards = deal.firstHand,
                result = deal.firstResult.takeIf { state.answered },
                isWinner = state.answered &&
                    (deal.winner == Winner.FIRST || deal.winner == Winner.TIE),
                modifier = Modifier.weight(1f),
            )
            PlayerHand(
                title = "Игрок 2",
                cards = deal.secondHand,
                result = deal.secondResult.takeIf { state.answered },
                isWinner = state.answered &&
                    (deal.winner == Winner.SECOND || deal.winner == Winner.TIE),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PlayerHand(
    title: String,
    cards: List<Card>,
    result: HandResult?,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        result == null -> MaterialTheme.colorScheme.surfaceVariant
        isWinner -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        result == null -> MaterialTheme.colorScheme.onSurfaceVariant
        isWinner -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = when {
        result == null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        isWinner -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isWinner) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cards.forEach { card ->
                    PlayingCardFace(
                        card = card,
                        modifier = Modifier
                            .width(54.dp)
                            .height(78.dp),
                    )
                }
            }
            if (result != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = result.rank.russianName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun WinnerOptionButton(
    winner: Winner,
    state: WinnerUiState,
    onAnswer: (Winner) -> Unit,
    modifier: Modifier = Modifier,
) {
    val answered = state.answered
    val isCorrectOption = answered && winner == state.correctWinner
    val isWrongSelected = answered && winner == state.selected && !isCorrectOption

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
        onClick = { onAnswer(winner) },
        enabled = !answered,
        modifier = modifier
            .height(46.dp)
            .semantics { contentDescription = "Ответ: ${winner.russianName}" },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor,
        ),
        border = BorderStroke(if (isCorrectOption || isWrongSelected) 2.dp else 1.dp, borderColor),
    ) {
        Text(
            text = winner.russianName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isCorrectOption) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WinnerFeedback(state: WinnerUiState) {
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
                            text = "Твой выбор: ${state.selected.russianName}",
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
                            text = "Победитель раздачи",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.correctWinner.russianName,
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

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Разбор рук",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))

            val deal = state.deal
            HandResultBlock(
                title = "Игрок 1",
                result = deal.firstResult,
                highlighted = deal.winner == Winner.FIRST || deal.winner == Winner.TIE,
            )
            Spacer(Modifier.height(8.dp))
            HandResultBlock(
                title = "Игрок 2",
                result = deal.secondResult,
                highlighted = deal.winner == Winner.SECOND || deal.winner == Winner.TIE,
            )
        }
    }
}

@Composable
private fun HandResultBlock(
    title: String,
    result: HandResult,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    modifier = Modifier.weight(1f),
                )
                if (highlighted) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = result.rank.russianName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = result.description,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        }
    }
}
