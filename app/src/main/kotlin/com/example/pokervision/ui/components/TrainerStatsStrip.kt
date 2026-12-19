package com.example.pokervision.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pokervision.R
import com.example.pokervision.data.ModeProgress
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.ui.theme.liningFigures

/** Компактная строка статистики выбранного режима: серия, рекорд, точность. */
@Composable
fun TrainerStatsStrip(
    progress: ModeProgress,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatChip(
            label = "Серия",
            value = progress.currentStreak.toString(),
            modifier = Modifier.weight(1f),
        )
        StatChip(
            label = "Рекорд",
            value = progress.bestStreak.toString(),
            modifier = Modifier.weight(1f),
        )
        StatChip(
            label = "Точность",
            value = if (progress.answered == 0) "—" else "${progress.accuracyPercent}%",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.liningFigures(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Иконка режима тренажёра. */
@DrawableRes
fun modeIconRes(mode: TrainerMode): Int = when (mode) {
    TrainerMode.GUESS -> R.drawable.ic_cards
    TrainerMode.COLLECT -> R.drawable.ic_capture
    TrainerMode.WINNER -> R.drawable.ic_swords
}
