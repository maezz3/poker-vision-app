package com.example.pokervision.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.HandReference
import com.example.pokervision.model.HandReferenceInfo
import com.example.pokervision.model.russianName
import com.example.pokervision.ui.components.PlayingCardBack
import com.example.pokervision.ui.components.PlayingCardFace
import com.example.pokervision.ui.components.PokerFactsDialog
import com.example.pokervision.ui.components.PokerInfoButton
import com.example.pokervision.ui.components.PokerTopBar

/** Справочник 10 покерных комбинаций: описание, редкость, пример и личная статистика. */
@Composable
fun ReferenceScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    stats: ProgressStats = ProgressStats(),
) {
    var showFacts by remember { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PokerTopBar(
                title = "Справочник",
                subtitle = "10 комбинаций — от сильнейшей к младшей",
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                trailing = {
                    PokerInfoButton(onClick = { showFacts = true })
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(HandReference, key = { it.rank.name }) { info ->
                    ReferenceCard(info = info, stats = stats)
                }
                item(key = "card_back") {
                    CardBackCard()
                }
            }
        }
    }

    if (showFacts) {
        PokerFactsDialog(onDismiss = { showFacts = false })
    }
}

@Composable
private fun ReferenceCard(
    info: HandReferenceInfo,
    stats: ProgressStats,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = info.rank.russianName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = info.odds,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = info.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                info.example.forEach { card ->
                    PlayingCardFace(
                        card = card,
                        compact = true,
                        modifier = Modifier
                            .width(44.dp)
                            .height(64.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val progress = stats.rankProgress(info.rank)
            Surface(
                shape = RoundedCornerShape(50),
                color = if (progress.answered > 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Text(
                    text = if (progress.answered > 0) {
                        "В «Угадай»: ${progress.accuracyPercent}% · ${progress.correct} из ${progress.answered}"
                    } else {
                        "В «Угадай» ещё не встречалась"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (progress.answered > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (progress.answered > 0) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun CardBackCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Рубашка карты",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Тёмно-зелёный узор с мастью — используется для закрытых карт и анимаций раздачи.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            PlayingCardBack(
                modifier = Modifier
                    .width(44.dp)
                    .height(64.dp),
            )
        }
    }
}
