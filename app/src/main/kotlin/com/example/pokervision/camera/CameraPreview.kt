package com.example.pokervision.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.pokervision.R
import com.example.pokervision.ml.LiveHandStabilizer
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.Suit
import com.example.pokervision.model.russianName
import com.example.pokervision.model.shortLabel
import com.example.pokervision.poker.HandEvaluator
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

/** Максимальная сторона снимка после JPEG-декодирования: экономит память, для входа 640×640 этого с запасом. */
private const val MAX_CAPTURE_SIDE_PX = 2048

/** Минимальный интервал между кадрами real-time анализа (мс): до ~8–10 обновлений детекции в секунду. */
private const val ANALYSIS_INTERVAL_MS = 100L

/**
 * Превью камеры на CameraX + real-time распознавание + кнопка «Снять».
 *
 * Поток: разрешение CAMERA → Preview + ImageCapture + ImageAnalysis → кадры анализа
 * (с троттлингом) распознаются через [onAnalyzeFrame], боксы рисуются поверх превью,
 * а стабильная комбинация показывается под ним. Кнопка «Снять» делает полноразмерный
 * снимок → Bitmap в ориентации экрана → [onPhotoCaptured]. Ошибки камеры показываются
 * прямо в области превью, ошибки снимка передаются в [onCaptureError].
 */
@Composable
fun CameraPreview(
    isProcessing: Boolean,
    onPhotoCaptured: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit,
    modifier: Modifier = Modifier,
    onAnalyzeFrame: (Bitmap) -> List<DetectedCard> = { emptyList() },
    showStatusPanel: Boolean = true,
    showCaptureButton: Boolean = true,
    pauseAnalysis: Boolean = false,
    resetKey: Any? = null,
    onStableCardsChanged: (Set<Card>) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val orientation = LocalConfiguration.current.orientation

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    var hasPermission by remember { mutableStateOf(hasCameraPermission()) }
    var autoRequestDone by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
    }

    // Однократно запрашиваем разрешение при первом показе экрана.
    LaunchedEffect(Unit) {
        if (!hasPermission && !autoRequestDone) {
            autoRequestDone = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Перепроверяем разрешение при возврате из настроек.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = hasCameraPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var retryKey by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    val latestOnAnalyzeFrame by rememberUpdatedState(onAnalyzeFrame)
    val latestOnStableCardsChanged by rememberUpdatedState(onStableCardsChanged)
    val processingRef = remember { AtomicBoolean(false) }
    SideEffect { processingRef.set(isProcessing || pauseAnalysis) }

    val liveStabilizer = remember { LiveHandStabilizer() }
    val overlaySmoother = remember { LiveOverlaySmoother() }
    var liveCards by remember { mutableStateOf<List<LiveOverlayCard>>(emptyList()) }
    val smoothedCardsState = remember { mutableStateOf<List<LiveOverlayCard>>(emptyList()) }
    val latestLiveCards by rememberUpdatedState(liveCards)
    var liveFrameAspect by remember { mutableStateOf(4f / 3f) }
    var stableCards by remember { mutableStateOf<Set<Card>>(emptySet()) }
    val lastAnalyzedAt = remember { AtomicLong(0L) }

    // Сброс накопленной стабильности при смене задания тренажёра «Собери комбинацию».
    LaunchedEffect(resetKey) {
        liveCards = emptyList()
        stableCards = emptySet()
        liveStabilizer.reset()
        overlaySmoother.clear()
        smoothedCardsState.value = emptyList()
        lastAnalyzedAt.set(0L)
        latestOnStableCardsChanged(emptySet())
    }

    // Плавная отрисовка overlay на частоте экрана: рамки догоняют новые детекции между кадрами анализа.
    LaunchedEffect(Unit) {
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                val dtSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceAtLeast(0f)
                lastFrameNanos = frameNanos
                val targets = latestLiveCards
                if (targets.isNotEmpty() || smoothedCardsState.value.isNotEmpty()) {
                    smoothedCardsState.value = overlaySmoother.update(targets, dtSeconds)
                }
            }
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            // COMPATIBLE (TextureView) корректно clipping-ается внутри Compose-контейнера.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }

    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val isActive = remember { AtomicBoolean(true) }

    DisposableEffect(Unit) {
        isActive.set(true)
        onDispose {
            isActive.set(false)
            captureExecutor.shutdown()
            analysisExecutor.shutdown()
        }
    }

    // Привязка Preview + ImageCapture + ImageAnalysis к жизненному циклу.
    if (hasPermission) {
        DisposableEffect(lifecycleOwner, orientation, retryKey) {
            cameraError = null
            isCapturing = false
            liveCards = emptyList()
            stableCards = emptySet()
            liveStabilizer.reset()
            overlaySmoother.clear()
            smoothedCardsState.value = emptyList()
            lastAnalyzedAt.set(0L)
            var disposed = false
            var analysis: ImageAnalysis? = null

            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener(
                {
                    if (disposed) return@addListener
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                            throw IllegalStateException("задняя камера не найдена")
                        }

                        val fallbackRotation = if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
                            android.view.Surface.ROTATION_90
                        } else {
                            android.view.Surface.ROTATION_0
                        }
                        val targetRotation = previewView.display?.rotation ?: fallbackRotation

                        val preview = Preview.Builder()
                            .setResolutionSelector(
                                ResolutionSelector.Builder()
                                    .setAspectRatioStrategy(
                                        AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY,
                                    )
                                    .build(),
                            )
                            .build()
                            .also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetRotation(targetRotation)
                            .build()

                        val analysisUseCase = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setResolutionSelector(
                                ResolutionSelector.Builder()
                                    .setAspectRatioStrategy(
                                        AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY,
                                    )
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(1280, 960),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                                        ),
                                    )
                                    .build(),
                            )
                            .setTargetRotation(targetRotation)
                            .build()
                        analysis = analysisUseCase
                        analysisUseCase.setAnalyzer(analysisExecutor) { imageProxy ->
                            if (processingRef.get()) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastAnalyzedAt.get() < ANALYSIS_INTERVAL_MS) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            lastAnalyzedAt.set(now)

                            analyzeLiveFrame(
                                imageProxy = imageProxy,
                                analyzeFrame = { bitmap -> latestOnAnalyzeFrame(bitmap) },
                                onResult = { detections, width, height ->
                                    mainExecutor.execute {
                                        if (!isActive.get() || disposed) return@execute
                                        liveFrameAspect = width.toFloat() / height.toFloat()
                                        liveCards = detections.mapNotNull { detection ->
                                            val bbox = detection.bbox ?: return@mapNotNull null
                                            val left = (bbox.left / width).coerceIn(0f, 1f)
                                            val top = (bbox.top / height).coerceIn(0f, 1f)
                                            val right = (bbox.right / width).coerceIn(0f, 1f)
                                            val bottom = (bbox.bottom / height).coerceIn(0f, 1f)
                                            if (right <= left || bottom <= top) return@mapNotNull null
                                            LiveOverlayCard(
                                                card = detection.card,
                                                confidence = detection.confidence,
                                                box = NormalizedBox(left, top, right, bottom),
                                            )
                                        }
                                        val updatedStable = liveStabilizer.update(
                                            detections.map { it.card },
                                        )
                                        if (updatedStable != stableCards) {
                                            stableCards = updatedStable
                                            latestOnStableCardsChanged(updatedStable)
                                        }
                                    }
                                },
                            )
                        }

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            capture,
                            analysisUseCase,
                        )
                        imageCapture = capture
                        cameraError = null
                    } catch (e: Exception) {
                        imageCapture = null
                        isCapturing = false
                        cameraError = e.message ?: "не удалось открыть камеру"
                    }
                },
                mainExecutor,
            )

            onDispose {
                disposed = true
                imageCapture = null
                isCapturing = false
                analysis?.clearAnalyzer()
                analysis = null
                if (cameraProviderFuture.isDone) {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }
        }
    }

    val canCapture = hasPermission &&
        cameraError == null &&
        imageCapture != null &&
        !isCapturing &&
        !isProcessing

    val liveHand = remember(stableCards) {
        if (stableCards.size in HandEvaluator.MIN_CARDS..HandEvaluator.MAX_CARDS) {
            runCatching { HandEvaluator.evaluate(stableCards.toList()) }.getOrNull()
        } else {
            null
        }
    }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (hasPermission) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )

                if (cameraError == null) {
                    LiveOverlay(
                        cardsState = smoothedCardsState,
                        frameAspect = liveFrameAspect,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                when {
                    cameraError != null -> CameraMessage(
                        title = "Камера недоступна",
                        message = cameraError ?: "не удалось открыть камеру",
                        actionLabel = "Повторить",
                        onAction = { retryKey++ },
                        modifier = Modifier.matchParentSize(),
                    )

                    isProcessing || isCapturing -> ProcessingOverlay(
                        text = if (isProcessing) "Распознаём карты…" else "Получаем снимок…",
                        modifier = Modifier.matchParentSize(),
                    )
                }
            } else {
                CameraMessage(
                    title = "Нужен доступ к камере",
                    message = "Разрешите использование камеры, чтобы снимать покерные карты.",
                    actionLabel = "Разрешить камеру",
                    onAction = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    secondaryActionLabel = "Открыть настройки",
                    onSecondaryAction = { openAppSettings(context) },
                    modifier = Modifier.matchParentSize(),
                )
            }
        }

        if (showStatusPanel) {
            Spacer(Modifier.height(10.dp))

            val showHand = liveHand != null && !isProcessing && !isCapturing
            val statusTitle = when {
                isProcessing -> "Распознаём карты…"
                isCapturing -> "Получаем снимок…"
                showHand -> liveHand.rank.russianName
                liveCards.isNotEmpty() -> "Видно карт: ${liveCards.size}"
                else -> "Наведите камеру на 5–7 карт"
            }
            val statusDetail = when {
                isProcessing -> "Оцениваем комбинацию"
                isCapturing -> "Декодируем кадр"
                showHand -> liveHand.description
                liveCards.isNotEmpty() -> "Для комбинации нужно от 5 до 7 карт"
                else -> "Комбинация появится автоматически"
            }
            val statusContainerColor = if (showHand) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            val statusContentColor = if (showHand) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusContainerColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = statusContentColor,
                    )
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusContentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (showCaptureButton) {
            Spacer(Modifier.height(8.dp))

            Button(
            onClick = {
                val capture = imageCapture ?: return@Button
                if (isCapturing || isProcessing) return@Button

                isCapturing = true
                try {
                    capture.takePicture(
                        captureExecutor,
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                // Декодирование и поворот выполняются в фоновом executor камеры.
                                val result = runCatching { image.toUprightBitmap() }
                                image.close()

                                mainExecutor.execute {
                                    if (!isActive.get()) {
                                        result.getOrNull()?.let { bitmap ->
                                            if (!bitmap.isRecycled) bitmap.recycle()
                                        }
                                        return@execute
                                    }
                                    result.fold(
                                        onSuccess = { bitmap ->
                                            // isCapturing остаётся true до перехода состояния экрана.
                                            onPhotoCaptured(bitmap)
                                        },
                                        onFailure = { error ->
                                            isCapturing = false
                                            onCaptureError(
                                                "Не удалось получить снимок: " +
                                                    (error.message ?: "ошибка декодирования"),
                                            )
                                        },
                                    )
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                mainExecutor.execute {
                                    if (!isActive.get()) return@execute
                                    isCapturing = false
                                    onCaptureError(
                                        "Не удалось сделать снимок: " +
                                            (exception.message ?: "ошибка камеры"),
                                    )
                                }
                            }
                        },
                    )
                } catch (e: Exception) {
                    isCapturing = false
                    onCaptureError(
                        "Не удалось сделать снимок: ${e.message ?: "ошибка камеры"}",
                    )
                }
            },
            enabled = canCapture,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            if (isCapturing || isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_capture),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = when {
                    isProcessing -> "Распознаём…"
                    isCapturing -> "Снимаем…"
                    else -> "Снять"
                },
            )
            }
        }
    }
}

/**
 * ImageCapture по умолчанию отдаёт JPEG. Декодируем его с уменьшением до
 * [MAX_CAPTURE_SIDE_PX] по большой стороне (экономия памяти на 12–48 МП снимках)
 * и поворачиваем по `imageInfo.rotationDegrees` так, чтобы карты оказались
 * в ориентации экрана.
 */
private fun ImageProxy.toUprightBitmap(): Bitmap {
    if (format != ImageFormat.JPEG) {
        throw IllegalStateException("ожидался JPEG-снимок, получен формат $format")
    }
    val buffer = planes.firstOrNull()?.buffer
        ?: throw IllegalStateException("пустой буфер снимка")
    buffer.rewind()
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        throw IllegalStateException("не удалось прочитать размеры JPEG")
    }

    val options = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
        inSampleSize = calculateInSampleSize(
            width = bounds.outWidth,
            height = bounds.outHeight,
            maxSide = MAX_CAPTURE_SIDE_PX,
        )
    }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        ?: throw IllegalStateException("не удалось декодировать JPEG")

    val degrees = imageInfo.rotationDegrees
    if (degrees == 0) return decoded

    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    if (rotated !== decoded) decoded.recycle()
    return rotated
}

/** Рисует рамки и подписи карт поверх превью в координатах контента FIT_CENTER. */
@Composable
private fun LiveOverlay(
    cardsState: State<List<LiveOverlayCard>>,
    frameAspect: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val monoTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono_bold)
    }
    Canvas(modifier = modifier) {
        // Читаем состояние в фазе отрисовки: 60 fps обновляют только Canvas, без рекомпозиции.
        val cards = cardsState.value
        if (cards.isEmpty()) return@Canvas

        val contentRect = fitCenterRect(
            containerWidth = size.width,
            containerHeight = size.height,
            contentAspect = frameAspect,
        )
        val outlineWidth = 3.dp.toPx()
        val boxCorner = CornerRadius(6.dp.toPx())
        val labelCorner = CornerRadius(4.dp.toPx())
        val padH = 6.dp.toPx()
        val padV = 3.dp.toPx()
        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 12.sp.toPx()
            typeface = monoTypeface ?: android.graphics.Typeface.DEFAULT_BOLD
        }
        val fontMetrics = textPaint.fontMetrics
        val textHeight = fontMetrics.descent - fontMetrics.ascent

        cards.forEach { detection ->
            val box = contentRect.mapNormalized(detection.box)
            if (box.width <= 0f || box.height <= 0f) return@forEach

            val alpha = detection.alpha.coerceIn(0f, 1f)
            val isRed = detection.card.suit == Suit.HEARTS || detection.card.suit == Suit.DIAMONDS
            val color = (if (isRed) Color(0xFFD32F2F) else Color(0xFF1565C0)).copy(alpha = alpha)
            textPaint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)

            drawRoundRect(
                color = color,
                topLeft = Offset(box.left, box.top),
                size = ComposeSize(box.width, box.height),
                cornerRadius = boxCorner,
                style = Stroke(width = outlineWidth),
            )

            val label = "${detection.card.shortLabel} " +
                "${(detection.confidence.coerceIn(0f, 1f) * 100).roundToInt()}%"
            val labelWidth = textPaint.measureText(label) + padH * 2
            val labelHeight = textHeight + padV * 2
            val labelLeft = box.left.coerceIn(0f, (size.width - labelWidth).coerceAtLeast(0f))
            val labelTop = if (box.top >= labelHeight) box.top - labelHeight else box.top

            drawRoundRect(
                color = color,
                topLeft = Offset(labelLeft, labelTop),
                size = ComposeSize(labelWidth, labelHeight),
                cornerRadius = labelCorner,
            )
            drawIntoCanvas { canvas ->
                val baseline = labelTop + padV - fontMetrics.ascent
                canvas.nativeCanvas.drawText(label, labelLeft + padH, baseline, textPaint)
            }
        }
    }
}

/**
 * Один кадр real-time анализа: [ImageProxy] → повёрнутый Bitmap → [analyzeFrame].
 * Кадр всегда закрывается, Bitmap освобождается после инференса.
 */
private fun analyzeLiveFrame(
    imageProxy: ImageProxy,
    analyzeFrame: (Bitmap) -> List<DetectedCard>,
    onResult: (List<DetectedCard>, Int, Int) -> Unit,
) {
    val bitmap = try {
        imageProxy.toUprightAnalysisBitmap()
    } catch (_: Exception) {
        null
    } finally {
        imageProxy.close()
    }
    if (bitmap == null) return

    try {
        val detections = runCatching { analyzeFrame(bitmap) }.getOrElse { emptyList() }
        onResult(detections, bitmap.width, bitmap.height)
    } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

/** Кадр ImageAnalysis (YUV) → Bitmap, повёрнутый в ориентацию экрана по `rotationDegrees`. */
private fun ImageProxy.toUprightAnalysisBitmap(): Bitmap {
    val degrees = imageInfo.rotationDegrees
    val raw = toBitmap()
    if (degrees == 0) return raw
    return try {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        rotated
    } catch (e: Exception) {
        if (!raw.isRecycled) raw.recycle()
        throw e
    }
}

@Composable
private fun ProcessingOverlay(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color.White)
            Spacer(Modifier.height(10.dp))
            Text(
                text = text,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun CameraMessage(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAction) { Text(actionLabel) }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            TextButton(onClick = onSecondaryAction) { Text(secondaryActionLabel) }
        }
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
