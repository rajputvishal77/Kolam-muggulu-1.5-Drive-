package com.example.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.AppSettings
import com.example.data.KolamJsonCodec
import com.example.engine.DotShape
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.KolamGeometry
import com.example.engine.PrastaramEngine
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.NewPaletteStrokeColors
import com.example.ui.theme.parseHexColor
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object KolamRendererBitmap {

    fun renderBrandedPng(
        design: KolamDesign,
        settings: AppSettings,
        sizePx: Int = 1600,
        includeDots: Boolean = true
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep charcoal stage background
        canvas.drawColor(Color.parseColor("#252730"))

        // Subtle radial stage glow
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E313D")
        }
        canvas.drawCircle(sizePx / 2f, sizePx * 0.45f, sizePx * 0.44f, bgPaint)

        // Card frame hairline
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(36, 255, 255, 255)
        }
        val pad = sizePx * 0.045f
        val cardRect = RectF(pad, pad, sizePx - pad, sizePx - pad)

        val geometry = PrastaramEngine.analyzeGeometry(design)
        val artTop = sizePx * 0.075f
        val artBottom = sizePx * 0.775f
        val artRect = RectF(sizePx * 0.095f, artTop, sizePx * 0.905f, artBottom)

        canvas.drawRoundRect(cardRect, 44f, 44f, framePaint)

        // Large diagonal watermark behind the art when watermarking is enabled
        if (settings.watermarkEnabled) {
            drawDiagonalCanvasWatermark(
                canvas = canvas,
                centerX = artRect.centerX(),
                centerY = artRect.centerY(),
                spanPx = artRect.width(),
                isDarkBackground = true,
                watermarkText = settings.resolvedShareWatermark
            )
        }

        val stageBackdrop = androidx.compose.ui.graphics.Color(0xFF252730)
        val resolvedDotArgb = settings.dotColorForSurface(stageBackdrop).toArgb()
        drawKolamToCanvas(
            canvas = canvas,
            design = design,
            geometry = geometry,
            targetRect = artRect,
            includeDots = includeDots && settings.showDots,
            dotShape = settings.dotShape,
            dotColorArgb = resolvedDotArgb,
            blackInkOnWhite = false,
            paletteColorsArgb = settings.strokeColorsForSurface(stageBackdrop).map { it.toArgb() },
            overrideBrushColorArgb = if (settings.drawingPaletteMode == DrawingPaletteMode.OPPOSITE_TO_THEME) {
                settings.brushColorForSurface(stageBackdrop, design.brushColorHex).toArgb()
            } else null,
            enableGlow = settings.chalkGlow && design.chalkGlow
        )

        // Branded footer with prominent, large KOLAM STUDIO watermark badge
        val footerTop = sizePx * 0.805f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(44, 255, 255, 255)
            strokeWidth = 2.5f
        }
        canvas.drawLine(sizePx * 0.08f, footerTop, sizePx * 0.92f, footerTop, dividerPaint)

        val badgeTop = footerTop + sizePx * 0.022f
        val brandTextSize = sizePx * 0.036f
        val badgePadV = sizePx * 0.015f
        val badgeBottom = badgeTop + brandTextSize + badgePadV * 2f
        var badgeLeft = sizePx * 0.92f

        if (settings.watermarkEnabled) {
            // Big, high-contrast watermark pill badge on right side of footer
            val brandText = settings.resolvedShareWatermark
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = brandTextSize
                letterSpacing = 0.09f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val maxBrandW = sizePx * 0.42f
            val measuredBrandW = brandPaint.measureText(brandText)
            if (measuredBrandW > maxBrandW && measuredBrandW > 0f) {
                brandPaint.textSize = (brandPaint.textSize * (maxBrandW / measuredBrandW)).coerceAtLeast(sizePx * 0.020f)
            }
            val brandWidth = brandPaint.measureText(brandText)
            val badgePadH = sizePx * 0.024f
            val badgeRight = sizePx * 0.92f
            val resolvedBottom = badgeTop + brandPaint.textSize + badgePadV * 2f
            badgeLeft = badgeRight - brandWidth - badgePadH * 2f
            val badgeRect = RectF(badgeLeft, badgeTop, badgeRight, resolvedBottom)

            val badgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E91E63")
                style = Paint.Style.FILL
            }
            val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(140, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(badgeRect, 20f, 20f, badgeFillPaint)
            canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBorderPaint)
            val fm = brandPaint.fontMetrics
            val brandBaseline = badgeRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(brandText, badgeRight - padHAdjust(badgePadH), brandBaseline, brandPaint)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3F4F6")
            textSize = sizePx * 0.032f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxTitleW = (badgeLeft - sizePx * 0.08f - sizePx * 0.025f).coerceAtLeast(sizePx * 0.25f)
        val clippedTitle = ellipsizeText(design.name, titlePaint, maxTitleW)
        val titleCenterY = (badgeTop + badgeBottom) * 0.5f
        canvas.drawText(clippedTitle, sizePx * 0.08f, titleCenterY + titlePaint.textSize * 0.34f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B5BBC8")
            textSize = sizePx * 0.021f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val pingalaStr = if (geometry.pingalaIndex.toString().length > 12) {
            "#${geometry.pingalaIndex.toString().take(8)}…"
        } else {
            "#${geometry.pingalaIndex}"
        }
        val markPart = if (geometry.markerStrokeMetrics.isNotEmpty()) {
            " · ${geometry.markerStrokeMetrics.size} Mark"
        } else ""
        val infoLine = "${design.formula} · ${design.dots.size} Pulli · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}$markPart · Piṅgala $pingalaStr"
        canvas.drawText(infoLine, sizePx * 0.08f, badgeBottom + sizePx * 0.040f, subPaint)

        return bitmap
    }

    private fun padHAdjust(v: Float): Float = v

    fun applyBrandWatermarkToBitmap(
        source: Bitmap,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        drawCornerBrandWatermark(Canvas(out), out.width.toFloat(), out.height.toFloat(), watermarkName)
        return out
    }

    private fun resolveWatermarkLabel(raw: String): String =
        raw.replace('\n', ' ').trim().take(AppSettings.MAX_WATERMARK_LENGTH).ifBlank { AppSettings.DEFAULT_SHARE_WATERMARK }

    private fun drawDiagonalCanvasWatermark(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        spanPx: Float,
        isDarkBackground: Boolean,
        watermarkText: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val resolved = resolveWatermarkLabel(watermarkText)
        canvas.save()
        canvas.rotate(-26f, centerX, centerY)
        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkBackground) Color.argb(46, 255, 255, 255) else Color.argb(46, 60, 68, 84)
            textSize = spanPx * 0.115f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxDiagWidth = spanPx * 0.90f
        val rawWidth = mainPaint.measureText(resolved)
        if (rawWidth > maxDiagWidth && rawWidth > 0f) {
            mainPaint.textSize = (mainPaint.textSize * (maxDiagWidth / rawWidth)).coerceAtLeast(spanPx * 0.05f)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkBackground) Color.argb(36, 233, 30, 99) else Color.argb(42, 180, 30, 80)
            textSize = spanPx * 0.038f
            letterSpacing = 0.24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(resolved, centerX, centerY + mainPaint.textSize * 0.18f, mainPaint)
        canvas.drawText("PULLI & MUGGULU ART", centerX, centerY + mainPaint.textSize * 0.68f, subPaint)
        canvas.restore()
    }

    private fun drawCornerBrandWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        label: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val minDim = min(width, height).coerceAtLeast(320f)
        val resolvedLabel = resolveWatermarkLabel(label)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (minDim * 0.044f).coerceIn(22f, 76f)
            letterSpacing = 0.10f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxLabelWidth = width * 0.64f
        val measured = textPaint.measureText(resolvedLabel)
        if (measured > maxLabelWidth && measured > 0f) {
            textPaint.textSize = (textPaint.textSize * (maxLabelWidth / measured)).coerceAtLeast(16f)
        }
        val textW = textPaint.measureText(resolvedLabel)
        val padH = textPaint.textSize * 0.58f
        val padV = textPaint.textSize * 0.34f
        val margin = minDim * 0.036f
        val right = width - margin
        val bottom = height - margin
        val left = right - textW - padH * 2f
        val top = bottom - textPaint.textSize - padV * 2f
        val rect = RectF(left, top, right, bottom)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, 24, 26, 34)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E91E63")
            style = Paint.Style.STROKE
            strokeWidth = (minDim * 0.0045f).coerceAtLeast(2.5f)
        }
        val radius = textPaint.textSize * 0.42f
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(resolvedLabel, right - padH, baseline, textPaint)
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    fun renderArCompositeBitmap(
        background: Bitmap,
        settings: AppSettings,
        instances: List<com.example.ui.ArDesignInstance>
    ): Bitmap {
        val out = background.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val overlaySize = (min(w, h) * 0.85f).toInt().coerceIn(512, 1400)

        for (inst in instances) {
            val overlay = Bitmap.createBitmap(overlaySize, overlaySize, Bitmap.Config.ARGB_8888)
            val overlayCanvas = Canvas(overlay)
            val uploadedOverlay = inst.overlayImagePath?.let { path ->
                com.example.data.ExploreUploadStore.decodeSampledBitmapFromFile(path, maxDimPx = overlaySize)
            }
            if (uploadedOverlay != null) {
                val pad = overlaySize * 0.06f
                val avail = overlaySize - pad * 2f
                val fitScale = min(
                    avail / uploadedOverlay.width.coerceAtLeast(1),
                    avail / uploadedOverlay.height.coerceAtLeast(1)
                )
                val dw = uploadedOverlay.width * fitScale
                val dh = uploadedOverlay.height * fitScale
                val dl = (overlaySize - dw) * 0.5f
                val dt = (overlaySize - dh) * 0.5f
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                overlayCanvas.drawBitmap(uploadedOverlay, null, RectF(dl, dt, dl + dw, dt + dh), imgPaint)
                uploadedOverlay.recycle()
            } else {
                val geometry = PrastaramEngine.analyzeGeometry(inst.design)
                val rect = RectF(
                    overlaySize * 0.08f,
                    overlaySize * 0.08f,
                    overlaySize * 0.92f,
                    overlaySize * 0.92f
                )
                val arBackdrop = androidx.compose.ui.graphics.Color(0xFF121318)
                drawKolamToCanvas(
                    canvas = overlayCanvas,
                    design = inst.design,
                    geometry = geometry,
                    targetRect = rect,
                    includeDots = settings.showDots,
                    dotShape = settings.dotShape,
                    dotColorArgb = settings.dotColorForSurface(arBackdrop).toArgb(),
                    blackInkOnWhite = false,
                    paletteColorsArgb = settings.strokeColorsForSurface(arBackdrop).map { it.toArgb() },
                    overrideBrushColorArgb = if (settings.drawingPaletteMode == DrawingPaletteMode.OPPOSITE_TO_THEME) {
                        settings.brushColorForSurface(arBackdrop, inst.design.brushColorHex).toArgb()
                    } else null,
                    enableGlow = settings.chalkGlow && inst.design.chalkGlow
                )
            }

            val heightShiftPx = -inst.floorHeightOffsetMeters * (h * 0.42f)
            val heightScaleBoost = (1f + inst.floorHeightOffsetMeters * 0.12f).coerceIn(0.85f, 1.18f)
            val effectiveScale = (inst.scale * heightScaleBoost).coerceIn(0.18f, 3.8f)

            val halfO = overlaySize / 2f
            val matrix = Matrix()
            matrix.postTranslate(-halfO, -halfO)
            val depthNorm = inst.perspectiveDepth.coerceIn(0f, 1f)
            val invDepth = 1f - depthNorm
            val baseCamUnits = 26f * invDepth * invDepth + 5.5f * (1f - invDepth * invDepth)
            val camZ = baseCamUnits * (overlaySize / 360f).coerceIn(1.0f, 3.2f)

            val cameraMatrix = Matrix()
            val camera = Camera()
            camera.save()
            camera.setLocation(0f, 0f, -camZ)
            camera.rotateX(inst.floorTiltDeg.coerceIn(-75f, 75f))
            camera.rotateY(inst.perspectiveYawDeg.coerceIn(-65f, 65f))
            camera.getMatrix(cameraMatrix)
            camera.restore()

            matrix.postRotate(inst.rotationDeg)
            matrix.postConcat(cameraMatrix)
            matrix.postScale(effectiveScale, effectiveScale)
            matrix.postTranslate(w / 2f + inst.offsetX * w, h / 2f + inst.offsetZ * h + heightShiftPx)

            val compositePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (inst.opacity.coerceIn(0.1f, 1f) * 255).toInt()
            }
            canvas.drawBitmap(overlay, matrix, compositePaint)
            overlay.recycle()
        }

        if (settings.watermarkEnabled) {
            drawCornerBrandWatermark(canvas, w, h, settings.resolvedShareWatermark)
        }
        return out
    }

    fun drawKolamToCanvas(
        canvas: Canvas,
        design: KolamDesign,
        geometry: KolamGeometry,
        targetRect: RectF,
        includeDots: Boolean,
        dotShape: DotShape,
        dotColorArgb: Int,
        blackInkOnWhite: Boolean,
        overrideLoops: List<Pair<com.example.engine.KolamLoop, Float>>? = null,
        paletteColorsArgb: List<Int> = NewPaletteStrokeColors.map { it.toArgb() },
        overrideBrushColorArgb: Int? = null,
        enableGlow: Boolean = design.chalkGlow,
        overrideMarkerStrokes: List<Pair<com.example.engine.SampledMarkerStroke, Float>>? = null
    ) {
        val spanX = (geometry.maxX - geometry.minX).coerceAtLeast(1.5f)
        val spanY = (geometry.maxY - geometry.minY).coerceAtLeast(1.5f)
        // Account for potential rotation margin by scaling slightly conservatively
        val scalePx = min(targetRect.width() / (spanX * 1.12f), targetRect.height() / (spanY * 1.12f))
        val gridCenterX = (geometry.minX + geometry.maxX) * 0.5f
        val gridCenterY = (geometry.minY + geometry.maxY) * 0.5f
        val cx = targetRect.centerX() - gridCenterX * scalePx
        val cy = targetRect.centerY() - gridCenterY * scalePx

        val rad = design.rotationDegrees * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)
        fun rotX(gx: Float, gy: Float): Float = targetRect.centerX() + ((gx - gridCenterX) * cosR - (gy - gridCenterY) * sinR) * scalePx
        fun rotY(gx: Float, gy: Float): Float = targetRect.centerY() + ((gx - gridCenterX) * sinR + (gy - gridCenterY) * cosR) * scalePx

        if (includeDots) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (blackInkOnWhite) Color.parseColor("#333333") else dotColorArgb
                strokeWidth = max(2f, scalePx * 0.04f)
            }
            val r = (scalePx * 0.068f).coerceIn(2.5f, 14f)
            for (d in design.dots) {
                val px = rotX(d.worldX, d.worldY)
                val py = rotY(d.worldX, d.worldY)
                when (dotShape) {
                    DotShape.CIRCLE -> {
                        dotPaint.style = Paint.Style.FILL
                        canvas.drawCircle(px, py, r, dotPaint)
                    }
                    DotShape.RING -> {
                        dotPaint.style = Paint.Style.STROKE
                        canvas.drawCircle(px, py, r * 1.15f, dotPaint)
                    }
                    DotShape.DIAMOND -> {
                        dotPaint.style = Paint.Style.FILL
                        val p = android.graphics.Path().apply {
                            moveTo(px, py - r * 1.3f)
                            lineTo(px + r * 1.3f, py)
                            lineTo(px, py + r * 1.3f)
                            lineTo(px - r * 1.3f, py)
                            close()
                        }
                        canvas.drawPath(p, dotPaint)
                    }
                    DotShape.CROSS -> {
                        dotPaint.style = Paint.Style.STROKE
                        canvas.drawLine(px - r * 1.2f, py, px + r * 1.2f, py, dotPaint)
                        canvas.drawLine(px, py - r * 1.2f, px, py + r * 1.2f, dotPaint)
                    }
                }
            }
        }

        val strokePx = (design.strokeWidth * (scalePx / 56f)).coerceIn(2.4f, 18f)
        val glowPaint = if (!blackInkOnWhite && enableGlow) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = strokePx * 2.1f
                maskFilter = BlurMaskFilter(strokePx * 1.4f, BlurMaskFilter.Blur.NORMAL)
            }
        } else null

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokePx
        }

        val activePaletteArgb = paletteColorsArgb.ifEmpty { NewPaletteStrokeColors.map { it.toArgb() } }
        val loopsToDraw = overrideLoops ?: geometry.loops.map { it to 1f }
        for ((loop, frac) in loopsToDraw) {
            if (frac <= 0.001f) continue
            val loopColor = if (blackInkOnWhite) {
                Color.BLACK
            } else if (design.colorMode == KolamColorMode.FESTIVAL) {
                activePaletteArgb[loop.colorIndex % activePaletteArgb.size]
            } else {
                overrideBrushColorArgb ?: parseHexColor(design.brushColorHex).toArgb()
            }

            // Build path around gridCenter so rotation pivots cleanly at targetRect.center
            val shiftedVerts = loop.vertices.map {
                com.example.engine.GridPoint(it.x - gridCenterX, it.y - gridCenterY)
            }
            val shiftedLoop = if (frac < 0.999f) {
                PrastaramEngine.buildLoopMetrics(
                    vertices = shiftedVerts,
                    curvature = design.curvature,
                    colorIndex = loop.colorIndex,
                    vertexCurvatures = loop.vertexCurvatures
                )
            } else null

            val path = if (frac >= 0.999f) {
                PrastaramEngine.buildSmoothLoopAndroidPath(
                    vertices = shiftedVerts,
                    curvature = design.curvature,
                    scalePx = scalePx,
                    centerX = targetRect.centerX(),
                    centerY = targetRect.centerY(),
                    rotationDeg = design.rotationDegrees,
                    vertexCurvatures = loop.vertexCurvatures
                )
            } else {
                PrastaramEngine.buildPartialLoopAndroidPath(
                    loop = shiftedLoop!!,
                    fraction = frac,
                    scalePx = scalePx,
                    centerX = targetRect.centerX(),
                    centerY = targetRect.centerY(),
                    rotationDeg = design.rotationDegrees
                )
            }

            if (glowPaint != null) {
                glowPaint.color = Color.argb(
                    95,
                    Color.red(loopColor),
                    Color.green(loopColor),
                    Color.blue(loopColor)
                )
                canvas.drawPath(path, glowPaint)
            }
            linePaint.color = loopColor
            canvas.drawPath(path, linePaint)
        }

        val markersToDraw = overrideMarkerStrokes ?: geometry.markerStrokeMetrics.map { it to 1f }
        if (markersToDraw.isNotEmpty()) {
            val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            for ((marker, frac) in markersToDraw) {
                if (frac <= 0.001f || marker.sampledPoints.size < 2) continue
                val path = PrastaramEngine.buildOpenMarkerAndroidPath(
                    sampled = marker,
                    fraction = frac,
                    gridCenterX = gridCenterX,
                    gridCenterY = gridCenterY,
                    scalePx = scalePx,
                    centerX = targetRect.centerX(),
                    centerY = targetRect.centerY(),
                    rotationDeg = design.rotationDegrees
                )
                val markerArgb = if (blackInkOnWhite) {
                    Color.BLACK
                } else {
                    parseHexColor(marker.colorHex).toArgb()
                }
                markerPaint.color = markerArgb
                markerPaint.strokeWidth = (marker.widthDp * (scalePx / 52f)).coerceIn(3f, 36f)
                canvas.drawPath(path, markerPaint)
            }
        }
    }

    @Volatile
    private var lastClipboardMediaUri: Uri? = null

    fun writeBitmapToCacheUri(context: Context, bitmap: Bitmap, filename: String): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Prune stale temporary exports so cache stays compact
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(12)
            ?.forEach { runCatching { it.delete() } }
        val file = File(dir, filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun saveBitmapToPhotos(context: Context, bitmap: Bitmap, title: String): Uri? {
        val cleanName = title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Kolam" }
        val fileName = "${cleanName}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver

        fun tryInsertAndWrite(relativePath: String?): Uri? {
            var insertedUri: Uri? = null
            return try {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        if (relativePath != null) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                        }
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
                insertedUri = uri
                val written = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false
                if (!written) {
                    runCatching { resolver.delete(uri, null, null) }
                    return null
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val finalizeValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    runCatching { resolver.update(uri, finalizeValues, null, null) }
                }
                uri
            } catch (_: Throwable) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                null
            }
        }

        val primaryPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${Environment.DIRECTORY_PICTURES}/Kolam Studio"
        } else null
        return tryInsertAndWrite(primaryPath)
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tryInsertAndWrite(Environment.DIRECTORY_PICTURES)
            } else null
    }

    /**
     * Writes the image to a MediaStore URI on Android 10+ so external apps (SystemUI clipboard
     * preview, Markup editor, keyboards, messaging apps) can access it without hitting
     * FileProvider write-permission denials. Replaces the app's previous clipboard MediaStore
     * entry to avoid duplicate files in Photos.
     */
    fun prepareClipboardImageUri(context: Context, bitmap: Bitmap, label: String): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val resolver = context.contentResolver
                lastClipboardMediaUri?.let { previous ->
                    runCatching { resolver.delete(previous, null, null) }
                    lastClipboardMediaUri = null
                }
                val cleanName = label.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Kolam" }
                val fileName = "${cleanName}_clip_${System.currentTimeMillis()}.png"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kolam Studio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val mediaUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (mediaUri != null) {
                    val written = resolver.openOutputStream(mediaUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: false
                    if (written) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(mediaUri, values, null, null)
                        lastClipboardMediaUri = mediaUri
                        return mediaUri
                    } else {
                        runCatching { resolver.delete(mediaUri, null, null) }
                    }
                }
            } catch (_: Exception) {
                // Fall back to FileProvider cache URI only if MediaStore is unavailable
            }
        }
        return runCatching {
            writeBitmapToCacheUri(context, bitmap, "kolam_clip_${System.currentTimeMillis()}.png")
        }.getOrNull()
    }

    fun setClipboardImageUri(context: Context, uri: Uri, label: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newUri(context.contentResolver, label.ifBlank { "Kolam Art" }, uri)
            clipboard.setPrimaryClip(clip)
            true
        }.getOrDefault(false)
    }

    fun copyImageToClipboard(context: Context, bitmap: Bitmap, label: String): Boolean {
        val uri = prepareClipboardImageUri(context, bitmap, label) ?: return false
        return setClipboardImageUri(context, uri, label)
    }

    fun sharePngUri(
        context: Context,
        uri: Uri,
        design: KolamDesign,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val brand = resolveWatermarkLabel(watermarkName)
        val link = KolamJsonCodec.toDeepLink(design)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${design.name} — $brand")
            putExtra(Intent.EXTRA_TEXT, "${design.name} (${design.formula})\nShared via $brand:\n$link")
            clipData = ClipData.newUri(context.contentResolver, design.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Kolam Art").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(chooser) }
    }

    fun sharePng(
        context: Context,
        bitmap: Bitmap,
        design: KolamDesign,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val uri = writeBitmapToCacheUri(context, bitmap, "kolam_${System.currentTimeMillis()}.png")
        sharePngUri(context, uri, design, watermarkName)
    }

    fun shareTextPayload(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(chooser) }
    }
}
