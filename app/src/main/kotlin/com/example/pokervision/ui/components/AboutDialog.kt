package com.example.pokervision.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class AboutSection(
    val title: String,
    val text: String,
)

/** Окно «О приложении» — что это, как работает, приватность, модель и технологии. */
@Composable
fun AboutAppDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val versionName = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        ?: "1.0"

    val sections = listOf(
        AboutSection(
            title = "Что это",
            text = "Poker Vision — карточный тренажёр и распознавание покерных комбинаций. " +
                "Угадывай комбинации по виртуальным раздачам, собирай их реальными картами " +
                "под камерой или проверяй расклад по фото.",
        ),
        AboutSection(
            title = "Как это работает",
            text = "Камера → нейросеть YOLOv8n (TFLite, 52 класса карт) → HandEvaluator: " +
                "из 5–7 распознанных карт выбирается лучшая комбинация из пяти. " +
                "Всё считается прямо на устройстве.",
        ),
        AboutSection(
            title = "Приватность",
            text = "Приложению не нужен интернет: нет рекламы, аналитики и трекеров. " +
                "Кадры не сохраняются в галерею и никуда не отправляются. Запрашивается только " +
                "разрешение на камеру; прогресс и тема хранятся локально.",
        ),
        AboutSection(
            title = "Модель",
            text = "YOLOv8n дообучена на реальных фото двух колод (латиница и кириллица, полные " +
                "рамки карт). На реальной валидации: Precision 0.926, Recall 0.961, " +
                "mAP50 0.979, mAP50-95 0.959.",
        ),
        AboutSection(
            title = "Технологии",
            text = "Kotlin, Jetpack Compose, Material 3, CameraX, TensorFlow Lite, " +
                "Navigation Compose, DataStore. Шрифты Onest, Playfair Display, JetBrains Mono " +
                "(OFL) и иконки Tabler Icons / Lucide Icons.",
        ),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Poker Vision",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Версия $versionName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                sections.forEach { section ->
                    Column {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = section.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        },
    )
}
