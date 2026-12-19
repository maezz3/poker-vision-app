package com.example.pokervision.ui.components

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.pokervision.R
import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import com.example.pokervision.model.shortLabel
import kotlin.math.min

private val CardPaper = Color(0xFFFFFEFA)
private val CardBorder = Color(0xFFC7D1CC)
private val CardHighlight = Color(0xFF1B5E49)
private val RedInk = Color(0xFFC62828)
private val BlackInk = Color(0xFF1C1B1F)

// SVG-пути Tabler Icons (24×24) для мастей; рисуем их прямо в Canvas без дочерних Icon-нод.
private fun parseSuitPath(data: String): Path = PathParser().parsePathString(data).toPath()

private val HeartPath: Path by lazy {
    parseSuitPath(
        "M6.979 3.074a6 6 0 0 1 4.988 1.425l.037.033l.034-.03a6 6 0 0 1 4.733-1.44l.246.036a6 6 0 0 1 3.364 10.008" +
            "l-.18.185l-.048.041l-7.45 7.379a1 1 0 0 1-1.313.082l-.094-.082l-7.493-7.422A6 6 0 0 1 6.979 3.074",
    )
}

private val DiamondPath: Path by lazy {
    parseSuitPath(
        "M12 2.005c-.777 0-1.508.367-1.971.99L4.667 9.89c-.89 1.136-.89 3.083 0 4.227l5.375 6.911a2.457 2.457 0 0 0 3.93-.017" +
            "l5.361-6.894c.89-1.136.89-3.083 0-4.227l-5.375-6.911A2.45 2.45 0 0 0 12 2.005",
    )
}

private val ClubsPath: Path by lazy {
    parseSuitPath(
        "M12 2a5 5 0 0 0-4.488 2.797l-.103.225a5 5 0 0 0-.334 2.837l.027.14a5 5 0 0 0-3.091 9.009l.198.14a5 5 0 0 0 4.42.58" +
            "l.174-.066l-.773 3.095A1 1 0 0 0 9 22h6l.113-.006a1 1 0 0 0 .857-1.237l-.774-3.095l.174.065A5 5 0 1 0 16.897 8" +
            "l.028-.14A4.997 4.997 0 0 0 12 2",
    )
}

private val SpadesPath: Path by lazy {
    parseSuitPath(
        "M11.327 2.26a1395 1395 0 0 0-4.923 4.504c-.626.6-1.212 1.21-1.774 1.843a6.53 6.53 0 0 0-.314 8.245l.14.177" +
            "c1.012 1.205 2.561 1.755 4.055 1.574l.246-.037l-.706 2.118A1 1 0 0 0 9 22h6l.118-.007a1 1 0 0 0 .83-1.31" +
            "l-.688-2.065l.104.02c1.589.25 3.262-.387 4.32-1.785a6.53 6.53 0 0 0-.311-8.243a32 32 0 0 0-1.76-1.83" +
            "l-4.938-4.518a1 1 0 0 0-1.348-.001z",
    )
}

private fun suitPath(suit: Suit): Path = when (suit) {
    Suit.HEARTS -> HeartPath
    Suit.DIAMONDS -> DiamondPath
    Suit.CLUBS -> ClubsPath
    Suit.SPADES -> SpadesPath
}

/** Кэш Typeface'ов для текста на картах (грузим один раз на процесс). */
private object CardTypefaces {
    private val cache = HashMap<Int, Typeface>()

    fun get(context: Context, fontRes: Int): Typeface = synchronized(cache) {
        cache.getOrPut(fontRes) {
            ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT_BOLD
        }
    }
}

private data class PipPos(
    val x: Float,
    val y: Float,
    val flip: Boolean,
)

private fun buildPipPositions(rank: Rank): List<PipPos> {
    fun pip(x: Float, y: Float) = PipPos(x, y, flip = y > 0.5f)
    val leftColumn = listOf(pip(0f, 0f), pip(0f, 0.5f), pip(0f, 1f))
    val rightColumn = listOf(pip(1f, 0f), pip(1f, 0.5f), pip(1f, 1f))
    val corners = listOf(pip(0f, 0f), pip(1f, 0f), pip(0f, 1f), pip(1f, 1f))
    val fourRowsLeft = listOf(pip(0f, 0f), pip(0f, 1f / 3f), pip(0f, 2f / 3f), pip(0f, 1f))
    val fourRowsRight = listOf(pip(1f, 0f), pip(1f, 1f / 3f), pip(1f, 2f / 3f), pip(1f, 1f))
    return when (rank) {
        Rank.TWO -> listOf(pip(0.5f, 0f), pip(0.5f, 1f))
        Rank.THREE -> listOf(pip(0.5f, 0f), pip(0.5f, 0.5f), pip(0.5f, 1f))
        Rank.FOUR -> corners
        Rank.FIVE -> corners + pip(0.5f, 0.5f)
        Rank.SIX -> leftColumn + rightColumn
        Rank.SEVEN -> leftColumn + rightColumn + pip(0.5f, 0.5f)
        Rank.EIGHT -> leftColumn + rightColumn + listOf(pip(0.5f, 0.25f), pip(0.5f, 0.75f))
        Rank.NINE -> fourRowsLeft + fourRowsRight + pip(0.5f, 0.5f)
        Rank.TEN -> fourRowsLeft + fourRowsRight + listOf(pip(0.5f, 0.25f), pip(0.5f, 0.75f))
        else -> emptyList()
    }
}

private val pipLayouts: Map<Rank, List<PipPos>> = Rank.entries.associateWith(::buildPipPositions)

/**
 * Игральная карта, целиком нарисованная в одном Compose `Canvas` (без дочерних Icon/Layout/Surface):
 * так сетка из 52 карт в диалоге и справочник прокручиваются плавно.
 *
 * Латинские индексы `A/K/Q/J/10` (JetBrains Mono) в двух зеркальных углах, классическая
 * раскладка пипсов для 2–10, крупная масть для туза, монограмма Playfair в рамке для J/Q/K.
 */
@Composable
fun PlayingCardFace(
    card: Card,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    compact: Boolean = false,
    dimmed: Boolean = false,
) {
    val appContext = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val isRed = card.suit == Suit.HEARTS || card.suit == Suit.DIAMONDS
    val ink = if (isRed) RedInk else BlackInk
    val contentAlpha = if (dimmed) 0.35f else 1f
    val inkColor = ink.copy(alpha = contentAlpha)
    val paperColor = CardPaper.copy(alpha = if (dimmed) 0.55f else 1f)
    val borderColor = (if (highlighted) CardHighlight else CardBorder)
        .copy(alpha = if (dimmed) 0.35f else 1f)

    val cornerTextSize = with(density) { (if (compact) 8.sp else 12.sp).toPx() }
    val faceTextSize = with(density) { (if (compact) 16.sp else 26.sp).toPx() }
    val cornerPaint = remember(inkColor, cornerTextSize) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor.toArgb()
            textSize = cornerTextSize
            typeface = CardTypefaces.get(appContext, R.font.jetbrains_mono_bold)
            textAlign = Paint.Align.LEFT
        }
    }
    val facePaint = remember(inkColor, faceTextSize) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor.toArgb()
            textSize = faceTextSize
            typeface = CardTypefaces.get(appContext, R.font.playfair_display_bold)
            textAlign = Paint.Align.CENTER
        }
    }

    val rankLabel = card.rank.shortLabel
    val isFaceCard = card.rank == Rank.JACK || card.rank == Rank.QUEEN || card.rank == Rank.KING
    val suitPath = suitPath(card.suit)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val outerPadding = (if (compact) 3.dp else 5.dp).toPx()
        val cardCorner = (if (compact) 8.dp else 12.dp).toPx()
        val strokeWidth = (if (highlighted) 2.dp else 1.dp).toPx()
        val inset = strokeWidth / 2f
        val cornerSuitSize = (if (compact) 6.dp else 9.dp).toPx()

        // Фон и рамка карты.
        drawRoundRect(
            color = paperColor,
            topLeft = Offset(inset, inset),
            size = Size(width - strokeWidth, height - strokeWidth),
            cornerRadius = CornerRadius(cardCorner),
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(inset, inset),
            size = Size(width - strokeWidth, height - strokeWidth),
            cornerRadius = CornerRadius(cardCorner),
            style = Stroke(width = strokeWidth),
        )

        // Центральная часть.
        val centerPadH = when {
            isFaceCard -> if (compact) 4.dp else 6.dp
            compact -> 9.dp
            else -> 14.dp
        }.toPx()
        val centerPadV = when {
            isFaceCard -> if (compact) 7.dp else 10.dp
            compact -> 11.dp
            else -> 16.dp
        }.toPx()
        val centerLeft = outerPadding + centerPadH
        val centerTop = outerPadding + centerPadV
        val centerWidth = width - 2f * centerLeft
        val centerHeight = height - 2f * centerTop

        when {
            card.rank == Rank.ACE -> {
                val suitSize = min(centerWidth, centerHeight) * 0.55f
                drawSuit(
                    path = suitPath,
                    color = inkColor,
                    left = centerLeft + (centerWidth - suitSize) / 2f,
                    top = centerTop + (centerHeight - suitSize) / 2f,
                    sizePx = suitSize,
                )
            }

            isFaceCard -> {
                val panelCorner = CornerRadius((if (compact) 4.dp else 6.dp).toPx())
                val panelInset = (if (compact) 1.dp else 2.dp).toPx()
                val panelLeft = centerLeft + panelInset
                val panelTop = centerTop + panelInset
                val panelWidth = centerWidth - 2f * panelInset
                val panelHeight = centerHeight - 2f * panelInset
                drawRoundRect(
                    color = Color(0xFFF0F5F2).copy(alpha = if (dimmed) 0.55f else 1f),
                    topLeft = Offset(panelLeft, panelTop),
                    size = Size(panelWidth, panelHeight),
                    cornerRadius = panelCorner,
                )
                drawRoundRect(
                    color = ink.copy(alpha = 0.25f * contentAlpha),
                    topLeft = Offset(panelLeft, panelTop),
                    size = Size(panelWidth, panelHeight),
                    cornerRadius = panelCorner,
                    style = Stroke(width = 1.dp.toPx()),
                )
                val suitSize = (if (compact) 8.dp else 13.dp).toPx()
                val gap = (if (compact) 1.dp else 2.dp).toPx()
                val fm = facePaint.fontMetrics
                val textHeight = fm.descent - fm.ascent
                val totalHeight = textHeight + gap + suitSize
                val startY = panelTop + (panelHeight - totalHeight) / 2f
                val baseline = startY - fm.ascent
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        rankLabel,
                        panelLeft + panelWidth / 2f,
                        baseline,
                        facePaint,
                    )
                }
                drawSuit(
                    path = suitPath,
                    color = inkColor,
                    left = panelLeft + (panelWidth - suitSize) / 2f,
                    top = startY + textHeight + gap,
                    sizePx = suitSize,
                )
            }

            else -> {
                val positions = pipLayouts.getValue(card.rank)
                val count = positions.size
                val pipFraction = when {
                    count <= 3 -> 0.34f
                    count == 4 -> 0.29f
                    count <= 6 -> 0.27f
                    else -> 0.23f
                }
                val heightFraction = when {
                    count <= 3 -> 0.22f
                    count == 4 -> 0.19f
                    count <= 6 -> 0.16f
                    else -> 0.12f
                }
                val pipSize = min(centerWidth * pipFraction, centerHeight * heightFraction)
                positions.forEach { pos ->
                    drawSuit(
                        path = suitPath,
                        color = inkColor,
                        left = centerLeft + (centerWidth - pipSize) * pos.x,
                        top = centerTop + (centerHeight - pipSize) * pos.y,
                        sizePx = pipSize,
                        flip = pos.flip,
                    )
                }
            }
        }

        // Угловые индексы: верхний левый и зеркальный нижний правый.
        fun DrawScope.drawCorner() {
            val fm = cornerPaint.fontMetrics
            val textWidth = cornerPaint.measureText(rankLabel)
            val baseline = outerPadding - fm.ascent
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText(rankLabel, outerPadding, baseline, cornerPaint)
            }
            val suitTop = outerPadding + (fm.descent - fm.ascent)
            drawSuit(
                path = suitPath,
                color = inkColor,
                left = outerPadding + (textWidth - cornerSuitSize) / 2f,
                top = suitTop,
                sizePx = cornerSuitSize,
            )
        }
        drawCorner()
        rotate(degrees = 180f, pivot = Offset(width / 2f, height / 2f)) {
            drawCorner()
        }
    }
}

private fun DrawScope.drawSuit(
    path: Path,
    color: Color,
    left: Float,
    top: Float,
    sizePx: Float,
    flip: Boolean = false,
) {
    if (sizePx <= 0f) return
    val scaleFactor = sizePx / 24f
    translate(left = left, top = top) {
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
            if (flip) {
                rotate(degrees = 180f, pivot = Offset(12f, 12f)) {
                    drawPath(path = path, color = color)
                }
            } else {
                drawPath(path = path, color = color)
            }
        }
    }
}

/** Декоративный веер из двух рубашек карт (для hero-карточки, пустого прогресса и т. п.). */
@Composable
fun PlayingCardBackFan(
    modifier: Modifier = Modifier,
    cardWidth: Dp = 44.dp,
    cardHeight: Dp = 64.dp,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        PlayingCardBack(
            compact = true,
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = -12f
                    translationX = -cardWidth.toPx() * 0.42f
                    translationY = 2.dp.toPx()
                },
        )
        PlayingCardBack(
            compact = true,
            modifier = Modifier
                .size(width = cardWidth, height = cardHeight)
                .graphicsLayer {
                    rotationZ = 10f
                    translationX = cardWidth.toPx() * 0.42f
                    translationY = 2.dp.toPx()
                },
        )
    }
}

/** Рубашка карты: тёмно-зелёный узор с мастью в центре. */
@Composable
fun PlayingCardBack(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val outerCorner = if (compact) 8.dp else 12.dp
    val innerCorner = if (compact) 5.dp else 8.dp
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(outerCorner),
        color = Color(0xFF1B5E49),
        border = BorderStroke(1.dp, Color(0xFF0E3A2D)),
        shadowElevation = if (compact) 1.dp else 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 3.dp else 5.dp)
                .clip(RoundedCornerShape(innerCorner))
                .background(Color(0xFF174D3C))
                .border(
                    width = 1.dp,
                    color = Color(0xFFCDEBE0).copy(alpha = 0.65f),
                    shape = RoundedCornerShape(innerCorner),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = size.minDimension / 5f
                val stroke = 1.dp.toPx()
                var startX = -size.height
                while (startX < size.width) {
                    drawLine(
                        color = Color(0xFF8FD5B8).copy(alpha = 0.18f),
                        start = Offset(startX, 0f),
                        end = Offset(startX + size.height, size.height),
                        strokeWidth = stroke,
                    )
                    startX += step
                }
                var topX = 0f
                while (topX < size.width + size.height) {
                    drawLine(
                        color = Color(0xFF8FD5B8).copy(alpha = 0.12f),
                        start = Offset(topX, 0f),
                        end = Offset(topX - size.height, size.height),
                        strokeWidth = stroke,
                    )
                    topX += step
                }
            }
            Box(
                modifier = Modifier
                    .size(if (compact) 18.dp else 28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCDEBE0)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_suit_spades),
                    contentDescription = null,
                    tint = Color(0xFF174D3C),
                    modifier = Modifier.size(if (compact) 11.dp else 17.dp),
                )
            }
        }
    }
}
