package com.example.export

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.AppSettings
import com.example.engine.GridPoint
import com.example.engine.KolamDesign
import com.example.engine.KolamGeometry
import com.example.engine.KolamLoop
import com.example.engine.PrastaramEngine
import com.example.engine.SampledMarkerStroke
import com.example.ui.theme.DrawingPaletteMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class VideoAspectRatio(
    val label: String,
    val subtitle: String,
    val widthPx: Int,
    val heightPx: Int
) {
    REELS_9_16("9:16 Status", "WhatsApp & Reels", 720, 1280),
    SQUARE_1_1("1:1 Square", "Feed & Posts", 960, 960)
}

enum class VideoStagePreset(
    val label: String,
    val centerHex: String,
    val edgeHex: String,
    val accentHex: String,
    val titleHex: String,
    val subtitleHex: String
) {
    STUDIO_DARK(
        label = "Studio",
        centerHex = "#2D3140",
        edgeHex = "#171922",
        accentHex = "#F472B6",
        titleHex = "#F8FAFC",
        subtitleHex = "#B6BECA"
    ),
    TERRACOTTA_COURTYARD(
        label = "Courtyard",
        centerHex = "#7B2B1E",
        edgeHex = "#3E120C",
        accentHex = "#FBBF24",
        titleHex = "#FFF7ED",
        subtitleHex = "#FCD9B6"
    ),
    FESTIVE_KUMKUM(
        label = "Festive",
        centerHex = "#581630",
        edgeHex = "#240814",
        accentHex = "#FDE047",
        titleHex = "#FFF1F2",
        subtitleHex = "#FBCFE8"
    ),
    CHALKBOARD(
        label = "Slate",
        centerHex = "#1E3C33",
        edgeHex = "#0E1F1A",
        accentHex = "#6EE7B7",
        titleHex = "#ECFDF5",
        subtitleHex = "#A7F3D0"
    )
}

data class VideoExportConfig(
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.REELS_9_16,
    val durationSeconds: Int = 10,
    val stagePreset: VideoStagePreset = VideoStagePreset.TERRACOTTA_COURTYARD,
    val includeDots: Boolean = true,
    val includeWatermark: Boolean = true,
    val showDrawingSpark: Boolean = true
)

data class VideoExportResult(
    val cacheFile: File,
    val shareUri: Uri,
    val savedGalleryUri: Uri?,
    val widthPx: Int,
    val heightPx: Int,
    val durationSeconds: Int
)

/**
 * Offline hardware-accelerated H.264 MP4 exporter that renders a Kolam or Muggu
 * drawing itself stroke-by-stroke for WhatsApp Status, Instagram Reels, and Posts.
 * Uses Android MediaCodec + MediaMuxer with zero external binaries or storage permissions.
 */
object KolamVideoExporter {

    private const val VIDEO_MIME = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val FPS = 30
    private const val BIT_RATE = 4_500_000
    private const val I_FRAME_INTERVAL_SEC = 1
    private const val DEQUEUE_TIMEOUT_US = 10_000L

    suspend fun renderAnimatedVideo(
        context: Context,
        design: KolamDesign,
        settings: AppSettings,
        config: VideoExportConfig,
        saveToGallery: Boolean,
        onProgress: (Float, String) -> Unit
    ): VideoExportResult = withContext(Dispatchers.Default) {
        val width = config.aspectRatio.widthPx
        val height = config.aspectRatio.heightPx
        val durationSec = config.durationSeconds.coerceIn(5, 20)
        val totalFrames = durationSec * FPS

        val geometry = PrastaramEngine.analyzeGeometry(design)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        pruneOldVideoCache(exportDir)
        val safeTitle = design.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Kolam" }
        val outputFile = File(exportDir, "${safeTitle}_reel_${System.currentTimeMillis()}.mp4")

        val format = MediaFormat.createVideoFormat(VIDEO_MIME, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL_SEC)
        }

        var codec: MediaCodec? = null
        var inputSurface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var emittedVideoFrames = 0L
        val bufferInfo = MediaCodec.BufferInfo()
        val frameDurationUs = 1_000_000L / FPS

        fun drainEncoder(endOfStream: Boolean) {
            val activeCodec = codec ?: return
            if (endOfStream) {
                activeCodec.signalEndOfInputStream()
            }
            var eosSpinCount = 0
            while (true) {
                val outIndex = activeCodec.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                        eosSpinCount++
                        if (eosSpinCount > 80) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            val activeMuxer = muxer ?: break
                            trackIndex = activeMuxer.addTrack(activeCodec.outputFormat)
                            activeMuxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encodedData = activeCodec.getOutputBuffer(outIndex)
                        if (encodedData != null) {
                            val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (bufferInfo.size > 0 && !isConfig && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                // Enforce deterministic constant 30fps timestamps for silky playback.
                                bufferInfo.presentationTimeUs = emittedVideoFrames * frameDurationUs
                                muxer?.writeSampleData(trackIndex, encodedData, bufferInfo)
                                emittedVideoFrames++
                            }
                        }
                        activeCodec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }
        }

        val stageBackdropColor = androidx.compose.ui.graphics.Color(Color.parseColor(config.stagePreset.centerHex))
        val paletteArgb = settings.strokeColorsForSurface(stageBackdropColor).map { it.toArgb() }
        val dotColorArgb = settings.dotColorForSurface(stageBackdropColor).toArgb()
        val overrideBrushArgb = if (settings.drawingPaletteMode == DrawingPaletteMode.OPPOSITE_TO_THEME) {
            settings.brushColorForSurface(stageBackdropColor, design.brushColorHex).toArgb()
        } else {
            null
        }

        val introFrames = (FPS * 0.45f).toInt().coerceAtLeast(10)
        val outroFrames = (FPS * 1.15f).toInt().coerceAtLeast(24)
        val drawFrames = (totalFrames - introFrames - outroFrames).coerceAtLeast(30)

        try {
            onProgress(0.02f, "Preparing video encoder…")
            codec = MediaCodec.createEncoderByType(VIDEO_MIME)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            for (frameIndex in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val drawProgress = when {
                    frameIndex < introFrames -> 0f
                    frameIndex < introFrames + drawFrames -> {
                        val raw = (frameIndex - introFrames).toFloat() / drawFrames.toFloat()
                        easeInOutCubic(raw)
                    }
                    else -> 1f
                }
                val dotAlpha = if (frameIndex < introFrames) {
                    ((frameIndex + 1).toFloat() / introFrames.toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val outroPulse = if (frameIndex >= introFrames + drawFrames) {
                    val t = (frameIndex - introFrames - drawFrames).toFloat() / outroFrames.toFloat()
                    sin(t * PI.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                val canvas = inputSurface.lockCanvas(null)
                try {
                    drawVideoFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        design = design,
                        geometry = geometry,
                        settings = settings,
                        config = config,
                        drawProgress = drawProgress,
                        dotAlpha = dotAlpha,
                        outroPulse = outroPulse,
                        paletteArgb = paletteArgb,
                        dotColorArgb = dotColorArgb,
                        overrideBrushArgb = overrideBrushArgb
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)

                if (frameIndex % 4 == 0 || frameIndex == totalFrames - 1) {
                    val pct = (0.04f + 0.88f * ((frameIndex + 1).toFloat() / totalFrames.toFloat())).coerceIn(0f, 0.94f)
                    onProgress(pct, "Encoding ${(pct * 100).toInt()}%")
                }
            }

            onProgress(0.95f, "Finalizing MP4…")
            drainEncoder(endOfStream = true)
        } catch (e: CancellationException) {
            runCatching { outputFile.delete() }
            throw e
        } catch (e: Throwable) {
            runCatching { outputFile.delete() }
            throw e
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }

        if (!outputFile.exists() || outputFile.length() < 512L) {
            runCatching { outputFile.delete() }
            throw IllegalStateException("Video encoder produced an empty file")
        }

        val galleryUri = if (saveToGallery) {
            onProgress(0.98f, "Saving to Videos…")
            saveVideoToGallery(context, outputFile, design.name)
        } else {
            null
        }

        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )
        onProgress(1f, "Ready!")
        VideoExportResult(
            cacheFile = outputFile,
            shareUri = shareUri,
            savedGalleryUri = galleryUri,
            widthPx = width,
            heightPx = height,
            durationSeconds = durationSec
        )
    }

    private fun drawVideoFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        design: KolamDesign,
        geometry: KolamGeometry,
        settings: AppSettings,
        config: VideoExportConfig,
        drawProgress: Float,
        dotAlpha: Float,
        outroPulse: Float,
        paletteArgb: List<Int>,
        dotColorArgb: Int,
        overrideBrushArgb: Int?
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val isTall = h > w * 1.15f
        val preset = config.stagePreset

        // 1. Atmospheric radial gradient stage background
        val centerColor = Color.parseColor(preset.centerHex)
        val edgeColor = Color.parseColor(preset.edgeHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.48f,
                maxOf(w, h) * 0.65f,
                centerColor,
                edgeColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle decorative outer studio frame
        val framePad = min(w, h) * 0.042f
        val frameRect = RectF(framePad, framePad, w - framePad, h - framePad)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = Color.argb(48, 255, 255, 255)
        }
        canvas.drawRoundRect(frameRect, 36f, 36f, framePaint)

        // 2. Header title & Pulli formula
        val headerY = if (isTall) h * 0.105f else h * 0.095f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(preset.titleHex)
            textSize = min(w, h) * (if (isTall) 0.052f else 0.042f)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val clippedName = ellipsize(design.name, titlePaint, w * 0.80f)
        canvas.drawText(clippedName, w * 0.5f, headerY, titlePaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(preset.subtitleHex)
            textSize = min(w, h) * (if (isTall) 0.029f else 0.024f)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val metaLine = "${design.formula} · ${design.dots.size} Pulli · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}"
        canvas.drawText(metaLine, w * 0.5f, headerY + titlePaint.textSize * 0.92f, metaPaint)

        // 3. Stage art rect
        val artRect = if (isTall) {
            val side = w * 0.84f
            val top = (h - side) * 0.50f
            RectF((w - side) * 0.5f, top, (w + side) * 0.5f, top + side)
        } else {
            val side = h * 0.68f
            val top = h * 0.165f
            RectF((w - side) * 0.5f, top, (w + side) * 0.5f, top + side)
        }

        // Celebratory subtle completion halo during outro
        if (outroPulse > 0.01f) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    artRect.centerX(),
                    artRect.centerY(),
                    artRect.width() * 0.56f,
                    Color.argb((outroPulse * 46f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(artRect.centerX(), artRect.centerY(), artRect.width() * 0.56f, haloPaint)
        }

        // 4. Compute progressive arc-length loop & marker fractions + active drawing tip
        val totalLen = geometry.combinedDrawLength.coerceAtLeast(0.001f)
        val targetLen = drawProgress.coerceIn(0f, 1f) * totalLen
        var consumed = 0f
        var activeTipWorld: GridPoint? = null

        val partialLoops = ArrayList<Pair<KolamLoop, Float>>(geometry.loops.size)
        for (loop in geometry.loops) {
            val len = loop.arcLength.coerceAtLeast(0.001f)
            val frac = when {
                targetLen <= consumed -> 0f
                targetLen >= consumed + len -> 1f
                else -> ((targetLen - consumed) / len).coerceIn(0f, 1f)
            }
            if (frac > 0f && frac < 1f && activeTipWorld == null) {
                activeTipWorld = samplePointAtFraction(loop.sampledPoints, loop.cumulativeLengths, loop.arcLength, frac)
            }
            partialLoops.add(loop to frac)
            consumed += len
        }

        val partialMarkers = ArrayList<Pair<SampledMarkerStroke, Float>>(geometry.markerStrokeMetrics.size)
        for (marker in geometry.markerStrokeMetrics) {
            val len = marker.arcLength.coerceAtLeast(0.001f)
            val frac = when {
                targetLen <= consumed -> 0f
                targetLen >= consumed + len -> 1f
                else -> ((targetLen - consumed) / len).coerceIn(0f, 1f)
            }
            if (frac > 0f && frac < 1f && activeTipWorld == null) {
                activeTipWorld = samplePointAtFraction(marker.sampledPoints, marker.cumulativeLengths, marker.arcLength, frac)
            }
            partialMarkers.add(marker to frac)
            consumed += len
        }

        val effectiveDotColor = Color.argb(
            (Color.alpha(dotColorArgb) * dotAlpha).toInt().coerceIn(0, 255),
            Color.red(dotColorArgb),
            Color.green(dotColorArgb),
            Color.blue(dotColorArgb)
        )

        KolamRendererBitmap.drawKolamToCanvas(
            canvas = canvas,
            design = design,
            geometry = geometry,
            targetRect = artRect,
            includeDots = config.includeDots,
            dotShape = settings.dotShape,
            dotColorArgb = effectiveDotColor,
            blackInkOnWhite = false,
            overrideLoops = partialLoops,
            paletteColorsArgb = paletteArgb,
            overrideBrushColorArgb = overrideBrushArgb,
            enableGlow = settings.chalkGlow && design.chalkGlow,
            overrideMarkerStrokes = partialMarkers
        )

        // 5. Glowing chalk-tip spark tracking the active pen point
        if (config.showDrawingSpark && activeTipWorld != null && drawProgress > 0.005f && drawProgress < 0.995f) {
            val spanX = (geometry.maxX - geometry.minX).coerceAtLeast(1.5f)
            val spanY = (geometry.maxY - geometry.minY).coerceAtLeast(1.5f)
            val scalePx = min(artRect.width() / (spanX * 1.12f), artRect.height() / (spanY * 1.12f))
            val gridCenterX = (geometry.minX + geometry.maxX) * 0.5f
            val gridCenterY = (geometry.minY + geometry.maxY) * 0.5f
            val rad = design.rotationDegrees * PI.toFloat() / 180f
            val cosR = cos(rad)
            val sinR = sin(rad)
            val tipX = artRect.centerX() + ((activeTipWorld.x - gridCenterX) * cosR - (activeTipWorld.y - gridCenterY) * sinR) * scalePx
            val tipY = artRect.centerY() + ((activeTipWorld.x - gridCenterX) * sinR + (activeTipWorld.y - gridCenterY) * cosR) * scalePx

            val sparkRadius = (min(w, h) * 0.032f).coerceIn(14f, 30f)
            val sparkHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    tipX,
                    tipY,
                    sparkRadius,
                    Color.argb(210, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(tipX, tipY, sparkRadius, sparkHalo)

            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(tipX, tipY, sparkRadius * 0.28f, corePaint)
        }

        // 6. Subtle bottom progress rail & optional watermark badge
        val footerY = if (isTall) h * 0.895f else h * 0.905f
        val barWidth = w * 0.44f
        val barLeft = (w - barWidth) * 0.5f
        val barHeight = 6f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(54, 255, 255, 255)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        val barTop = footerY - if (config.includeWatermark && settings.watermarkEnabled) 44f else 10f
        canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barWidth, barTop + barHeight), 4f, 4f, trackPaint)
        if (drawProgress > 0.005f) {
            canvas.drawRoundRect(
                RectF(barLeft, barTop, barLeft + barWidth * drawProgress, barTop + barHeight),
                4f,
                4f,
                fillPaint
            )
        }

        if (config.includeWatermark && settings.watermarkEnabled) {
            val brand = settings.resolvedShareWatermark
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = min(w, h) * 0.028f
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val textW = badgeTextPaint.measureText(brand)
            val padH = 26f
            val padV = 12f
            val badgeW = (textW + padH * 2f).coerceAtMost(w * 0.72f)
            val badgeH = badgeTextPaint.textSize + padV * 2f
            val badgeRect = RectF(
                (w - badgeW) * 0.5f,
                footerY - badgeH * 0.35f,
                (w + badgeW) * 0.5f,
                footerY + badgeH * 0.65f
            )
            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 20, 22, 30)
            }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.argb(140, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            }
            canvas.drawRoundRect(badgeRect, badgeH * 0.5f, badgeH * 0.5f, pillFill)
            canvas.drawRoundRect(badgeRect, badgeH * 0.5f, badgeH * 0.5f, pillStroke)
            val fm = badgeTextPaint.fontMetrics
            val baseline = badgeRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(ellipsize(brand, badgeTextPaint, badgeW - 24f), badgeRect.centerX(), baseline, badgeTextPaint)
        }
    }

    private fun samplePointAtFraction(
        points: List<GridPoint>,
        cumLengths: FloatArray,
        arcLength: Float,
        fraction: Float
    ): GridPoint? {
        if (points.isEmpty()) return null
        if (points.size == 1 || cumLengths.size != points.size || arcLength <= 0.0001f) return points.first()
        val target = fraction.coerceIn(0f, 1f) * arcLength
        var lo = 0
        var hi = cumLengths.lastIndex
        while (lo < hi - 1) {
            val mid = (lo + hi) ushr 1
            if (cumLengths[mid] <= target) lo = mid else hi = mid
        }
        val d0 = cumLengths[lo]
        val d1 = cumLengths[hi]
        val seg = (d1 - d0).coerceAtLeast(0.0001f)
        val t = ((target - d0) / seg).coerceIn(0f, 1f)
        val a = points[lo]
        val b = points[hi]
        return GridPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
    }

    private fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) {
            4f * x * x * x
        } else {
            val f = -2f * x + 2f
            1f - (f * f * f) / 2f
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun pruneOldVideoCache(dir: File) {
        dir.listFiles { f -> f.extension.equals("mp4", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(4)
            ?.forEach { runCatching { it.delete() } }
    }

    fun saveVideoToGallery(context: Context, sourceFile: File, title: String): Uri? {
        if (!sourceFile.exists()) return null
        val cleanName = title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Kolam" }
        val fileName = "${cleanName}_Kolam_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver

        fun tryWrite(relativePath: String?): Uri? {
            var insertedUri: Uri? = null
            return try {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        if (relativePath != null) {
                            put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
                        }
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
                insertedUri = uri
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: run {
                    runCatching { resolver.delete(uri, null, null) }
                    return null
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val finalize = ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    }
                    runCatching { resolver.update(uri, finalize, null, null) }
                }
                uri
            } catch (_: Throwable) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                null
            }
        }

        val primary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${Environment.DIRECTORY_MOVIES}/Kolam Studio"
        } else null
        return tryWrite(primary)
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tryWrite(Environment.DIRECTORY_MOVIES)
            } else null
    }

    fun shareVideoUri(
        context: Context,
        uri: Uri,
        design: KolamDesign,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val brand = watermarkName.trim().ifBlank { AppSettings.DEFAULT_SHARE_WATERMARK }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${design.name} — $brand")
            putExtra(Intent.EXTRA_TEXT, "${design.name} (${design.formula}) · Animated Kolam Video via $brand")
            clipData = ClipData.newUri(context.contentResolver, design.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Kolam Video").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(chooser) }
    }
}
