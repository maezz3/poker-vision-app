package com.example.pokervision.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pokervision.R
import com.example.pokervision.data.ModeProgress
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.data.RankProgress
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.model.russianName
import com.example.pokervision.ui.components.PlayingCardBackFan
import com.example.pokervision.ui.components.PokerTopBar
import com.example.pokervision.ui.components.modeIconRes
import com.example.pokervision.ui.theme.liningFigures

/** Экран прогресса: общий итог, раздельная статистика режимов и разбор по комбинациям. */
@Composable
fun ProgressScreen(
    stats: ProgressStats,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onOpenTrainer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            PokerTopBar(
                title = "Прогресс",
                subtitle = "Статистика тренажёров",
                onBack = onBack,
            )
            Spacer(Modifier.height(16.dp))

            if (stats.totalAnswered == 0) {
                EmptyProgress(onOpenTrainer = onOpenTrainer)
            } else {
                SummaryCard(stats = stats)
                Spacer(Modifier.height(20.dp))

                Text(
                    text = "По режимам",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                TrainerMode.entries.forEach { mode ->
                    ModeProgressCard(
                        mode = mode,
                        progress = stats.progress(mode),
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(6.dp))
                val playedRanks = HandRank.entries.count { stats.rankProgress(it).answered > 0 }
                Text(
                    text = "Угадай · по комбинациям · сыграно $playedRanks из 10",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                HandRank.entries.forEach { rank ->
                    val progress = stats.rankProgress(rank)
                    RankProgressRow(rank = rank, progress = progress)
                    Spacer(Modifier.height(12.dp))
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = null,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Сбросить статистику")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Сбросить статистику?") },
            text = { Text("Серия, рекорд, точность по режимам и комбинациям будут обнулены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onReset()
                    },
                ) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun EmptyProgress(onOpenTrainer: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlayingCardBackFan(
                cardWidth = 38.dp,
                cardHeight = 54.dp,
                modifier = Modifier
                    .width(120.dp)
                    .height(72.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Пока нет данных",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Сыграй несколько раздач в тренажёре — здесь появится статистика по режимам, серия и разбор по комбинациям.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onOpenTrainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Перейти в тренажёр")
            }
        }
    }
}

@Composable
private fun SummaryCard(stats: ProgressStats) {
    val playedModes = TrainerMode.entries.count { stats.progress(it).answered > 0 }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stats.totalAnswered.toString(),
                style = MaterialTheme.typography.displaySmall.liningFigures(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = "Пройдено раздач и заданий",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SummaryMetric("Верно", stats.totalCorrect.toString())
                SummaryMetric("Рекорд", stats.bestStreak.toString())
                SummaryMetric("Режимов", "$playedModes из ${TrainerMode.entries.size}")
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.liningFigures(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun ModeProgressCard(
    mode: TrainerMode,
    progress: ModeProgress,
    modifier: Modifier = Modifier,
) {
    val played = progress.answered > 0
    val isCollect = mode == TrainerMode.COLLECT
    val subtitle = when {
        isCollect && played -> "Комбинации собраны камерой"
        isCollect -> "Пока нет собранных комбинаций"
        played -> "Верно ${progress.correct} из ${progress.answered} · серия ${progress.currentStreak}"
        else -> "Ещё не играли"
    }
    val valueText = when {
        isCollect -> progress.answered.toString()
        played -> "${progress.accuracyPercent}%"
        else -> "—"
    }
    val caption = if (isCollect) "собрано" else "точность"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (played) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(modeIconRes(mode)),
                        contentDescription = null,
                        tint = if (played) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleLarge.liningFigures(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!isCollect && played) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    val fraction = progress.correct.toFloat() / progress.answered
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RankProgressRow(
    rank: HandRank,
    progress: RankProgress,
) {
    val played = progress.answered > 0
    val textColor = if (played) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = rank.russianName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (played) FontWeight.Medium else FontWeight.Normal,
                color = textColor,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (played) "${progress.accuracyPercent}%" else "—",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${progress.correct}/${progress.answered}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val fraction = if (progress.answered == 0) {
                0f
            } else {
                progress.correct.toFloat() / progress.answered
            }
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (played) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }
    }
}
