package com.example.pokervision.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.pokervision.R

/** Для крупных чисел в акцентном шрифте: строчные (lining) цифры вместо старостильных. */
fun TextStyle.liningFigures(): TextStyle = copy(fontFeatureSettings = "lnum")

/** Основной шрифт интерфейса: текст, кнопки, описания (Onest, SIL OFL 1.1). */
val OnestFamily = FontFamily(
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_medium, FontWeight.Medium),
    Font(R.font.onest_semibold, FontWeight.SemiBold),
    Font(R.font.onest_bold, FontWeight.Bold),
)

/** Акцентный шрифт: заголовки, названия комбинаций, крупные цифры (Playfair Display, SIL OFL 1.1). */
val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display_semibold, FontWeight.SemiBold),
    Font(R.font.playfair_display_semibold, FontWeight.Medium),
    Font(R.font.playfair_display_bold, FontWeight.Bold),
)

/** Моноширинный шрифт: ранги и масти на картах (JetBrains Mono, SIL OFL 1.1). */
val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_medium, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private fun TextStyle.accent(weight: FontWeight = FontWeight.Bold) =
    copy(fontFamily = PlayfairDisplayFamily, fontWeight = weight)

private fun TextStyle.main(weight: FontWeight = FontWeight.Normal) =
    copy(fontFamily = OnestFamily, fontWeight = weight)

private val baseTypography = Typography()

val PokerTypography: Typography = Typography(
    displayLarge = baseTypography.displayLarge.accent(),
    displayMedium = baseTypography.displayMedium.accent(),
    displaySmall = baseTypography.displaySmall.accent(),
    headlineLarge = baseTypography.headlineLarge.accent(),
    headlineMedium = baseTypography.headlineMedium.accent(),
    headlineSmall = baseTypography.headlineSmall.accent(),
    titleLarge = baseTypography.titleLarge.accent(),
    titleMedium = baseTypography.titleMedium.accent(FontWeight.SemiBold),
    titleSmall = baseTypography.titleSmall.main(FontWeight.SemiBold),
    bodyLarge = baseTypography.bodyLarge.main(),
    bodyMedium = baseTypography.bodyMedium.main(),
    bodySmall = baseTypography.bodySmall.main(),
    labelLarge = baseTypography.labelLarge.main(FontWeight.SemiBold),
    labelMedium = baseTypography.labelMedium.main(FontWeight.Medium),
    labelSmall = baseTypography.labelSmall.main(FontWeight.Medium),
)
