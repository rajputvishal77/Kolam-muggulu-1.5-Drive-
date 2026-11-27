package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.AppSettings
import com.example.engine.DotShape
import com.example.engine.KolamDesign
import com.example.engine.KolamGeometry
import com.example.engine.KolamLoop
import com.example.engine.PrastaramEngine
import com.example.engine.SampledMarkerStroke
import java.io.File
import java.io.FileOutputStream

enum class PdfExportMode(val label: String, val subtitle: String) {
    SINGLE_SHEET("Single Kolam Sheet", "Full-page crisp print reference"),
    STEP_BY_STEP("Step-by-Step Guide", "Progressive drawing breakdown (2–36 steps)"),
    COMBINED_GUIDE("Full + Step-by-Step", "Page 1 hero reference + step pages"),
    CUSTOM_BOOKLET("Custom Kolam Booklet", "Multi-design printable collection")
}

object KolamPdfExporter {
    // A4 at 300 DPI: 210mm x 297mm -> 2480 x 3508 px
    private const val PAGE_W = 2480
    private const val PAGE_H = 3508
    private const val MARGIN = 160f

    private fun resolveWatermark(raw: String): String =
        raw.replace('\n', ' ').trim().take(AppSettings.MAX_WATERMARK_LENGTH).ifBlank { AppSettings.DEFAULT_SHARE_WATERMARK }

    fun generatePdfToCacheUri(
        context: Context,
        activeDesign: KolamDesign,
        selectedBookletDesigns: List<KolamDesign>,
        mode: PdfExportMode,
        totalSteps: Int,
        stepsPerPage: Int, // 4 or 6
        includeDots: Boolean,
        dotShape: DotShape,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK,
        watermarkEnabled: Boolean = true
    ): Uri {
        val resolvedWatermark = if (watermarkEnabled) resolveWatermark(watermarkName) else ""
        val doc = PdfDocument()
        try {
            when (mode) {
                PdfExportMode.SINGLE_SHEET -> {
                    renderSingleSheetPage(doc, 1, activeDesign, includeDots, dotShape, resolvedWatermark)
                }
                PdfExportMode.STEP_BY_STEP -> {
                    val clampedSteps = totalSteps.coerceIn(2, 36)
                    val perPage = if (stepsPerPage == 6) 6 else 4
                    val totalPages = (clampedSteps + perPage - 1) / perPage
                    for (p in 0 until totalPages) {
                        val startStep = p * perPage + 1
                        val endStep = minOf(clampedSteps, (p + 1) * perPage)
                        renderStepGridPage(
                            doc = doc,
                            pageNum = p + 1,
                            design = activeDesign,
                            startStep = startStep,
                            endStep = endStep,
                            totalSteps = clampedSteps,
                            perPage = perPage,
                            includeDots = includeDots,
                            dotShape = dotShape,
                            watermarkName = resolvedWatermark
                        )
                    }
                }
                PdfExportMode.COMBINED_GUIDE -> {
                    val clampedSteps = totalSteps.coerceIn(2, 36)
                    renderCombinedFirstPage(
                        doc = doc,
                        design = activeDesign,
                        totalSteps = clampedSteps,
                        includeDots = includeDots,
                        dotShape = dotShape,
                        watermarkName = resolvedWatermark
                    )
                    val remainingStart = 5
                    if (clampedSteps >= remainingStart) {
                        val perPage = if (stepsPerPage == 6) 6 else 4
                        var cursor = remainingStart
                        var pageNum = 2
                        while (cursor <= clampedSteps) {
                            val end = minOf(clampedSteps, cursor + perPage - 1)
                            renderStepGridPage(
                                doc = doc,
                                pageNum = pageNum++,
                                design = activeDesign,
                                startStep = cursor,
                                endStep = end,
                                totalSteps = clampedSteps,
                                perPage = perPage,
                                includeDots = includeDots,
                                dotShape = dotShape,
                                watermarkName = resolvedWatermark
                            )
                            cursor = end + 1
                        }
                    }
                }
                PdfExportMode.CUSTOM_BOOKLET -> {
                    val items = selectedBookletDesigns.ifEmpty { listOf(activeDesign) }
                    items.forEachIndexed { index, design ->
                        renderSingleSheetPage(doc, index + 1, design, includeDots, dotShape, resolvedWatermark)
                    }
                }
            }

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "kolam_studio_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            doc.close()
        }
    }

    fun sharePdf(
        context: Context,
        uri: Uri,
        title: String,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val brand = resolveWatermark(watermarkName)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$title — $brand (A4 PDF)")
            clipData = android.content.ClipData.newUri(context.contentResolver, title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share A4 Printable PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(chooser) }
    }

    fun savePdfToDownloads(context: Context, cacheUri: Uri, title: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return cacheUri
        val cleanName = title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Kolam" }
        val fileName = "${cleanName}_${System.currentTimeMillis()}.pdf"
        val resolver = context.contentResolver

        fun tryInsertAndCopy(relativePath: String): Uri? {
            var insertedUri: Uri? = null
            return try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
                insertedUri = destUri
                val copied = resolver.openInputStream(cacheUri)?.use { input ->
                    resolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output)
                        output.flush()
                        true
                    }
                } ?: false
                if (!copied) {
                    runCatching { resolver.delete(destUri, null, null) }
                    return null
                }
                val finalizeValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                runCatching { resolver.update(destUri, finalizeValues, null, null) }
                destUri
            } catch (_: Throwable) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                null
            }
        }

        return tryInsertAndCopy("${Environment.DIRECTORY_DOWNLOADS}/Kolam Studio")
            ?: tryInsertAndCopy(Environment.DIRECTORY_DOWNLOADS)
    }

    private fun renderSingleSheetPage(
        doc: PdfDocument,
        pageNum: Int,
        design: KolamDesign,
        includeDots: Boolean,
        dotShape: DotShape,
        watermarkName: String
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val geometry = PrastaramEngine.analyzeGeometry(design)
        drawPdfWatermark(canvas, watermarkName)
        drawHeader(canvas, design, geometry, "A4 Print Reference · Page $pageNum", watermarkName)

        val box = RectF(MARGIN, 460f, PAGE_W - MARGIN, PAGE_H - 360f)
        drawCellBorder(canvas, box)
        KolamRendererBitmap.drawKolamToCanvas(
            canvas = canvas,
            design = design,
            geometry = geometry,
            targetRect = RectF(box.left + 80f, box.top + 80f, box.right - 80f, box.bottom - 80f),
            includeDots = includeDots,
            dotShape = dotShape,
            dotColorArgb = Color.BLACK,
            blackInkOnWhite = true
        )

        drawFooter(canvas, design, geometry, includeDots, watermarkName)
        doc.finishPage(page)
    }

    private fun renderCombinedFirstPage(
        doc: PdfDocument,
        design: KolamDesign,
        totalSteps: Int,
        includeDots: Boolean,
        dotShape: DotShape,
        watermarkName: String
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val geometry = PrastaramEngine.analyzeGeometry(design)
        drawPdfWatermark(canvas, watermarkName)
        drawHeader(canvas, design, geometry, "Combined Reference & Steps 1–${minOf(4, totalSteps)}", watermarkName)

        // Hero reference on top half
        val heroRect = RectF(MARGIN, 420f, PAGE_W - MARGIN, 1820f)
        drawCellBorder(canvas, heroRect)
        KolamRendererBitmap.drawKolamToCanvas(
            canvas = canvas,
            design = design,
            geometry = geometry,
            targetRect = RectF(heroRect.left + 90f, heroRect.top + 60f, heroRect.right - 90f, heroRect.bottom - 60f),
            includeDots = includeDots,
            dotShape = dotShape,
            dotColorArgb = Color.BLACK,
            blackInkOnWhite = true
        )

        // First 4 steps in 2x2 grid below
        val gridTop = 1900f
        val gridBottom = PAGE_H - 280f
        drawStepCells(
            canvas = canvas,
            design = design,
            geometry = geometry,
            bounds = RectF(MARGIN, gridTop, PAGE_W - MARGIN, gridBottom),
            cols = 2,
            rows = 2,
            startStep = 1,
            endStep = minOf(4, totalSteps),
            totalSteps = totalSteps,
            includeDots = includeDots,
            dotShape = dotShape
        )

        drawFooter(canvas, design, geometry, includeDots, watermarkName)
        doc.finishPage(page)
    }

    private fun renderStepGridPage(
        doc: PdfDocument,
        pageNum: Int,
        design: KolamDesign,
        startStep: Int,
        endStep: Int,
        totalSteps: Int,
        perPage: Int,
        includeDots: Boolean,
        dotShape: DotShape,
        watermarkName: String
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val geometry = PrastaramEngine.analyzeGeometry(design)
        drawPdfWatermark(canvas, watermarkName)
        drawHeader(canvas, design, geometry, "Step-by-Step Guide · Steps $startStep–$endStep of $totalSteps", watermarkName)

        val cols = 2
        val rows = if (perPage == 6) 3 else 2
        drawStepCells(
            canvas = canvas,
            design = design,
            geometry = geometry,
            bounds = RectF(MARGIN, 420f, PAGE_W - MARGIN, PAGE_H - 280f),
            cols = cols,
            rows = rows,
            startStep = startStep,
            endStep = endStep,
            totalSteps = totalSteps,
            includeDots = includeDots,
            dotShape = dotShape
        )

        drawFooter(canvas, design, geometry, includeDots, watermarkName)
        doc.finishPage(page)
    }

    private fun drawStepCells(
        canvas: Canvas,
        design: KolamDesign,
        geometry: KolamGeometry,
        bounds: RectF,
        cols: Int,
        rows: Int,
        startStep: Int,
        endStep: Int,
        totalSteps: Int,
        includeDots: Boolean,
        dotShape: DotShape
    ) {
        val gap = 48f
        val cellW = (bounds.width() - gap * (cols - 1)) / cols
        val cellH = (bounds.height() - gap * (rows - 1)) / rows

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var step = startStep
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (step > endStep) return
                val left = bounds.left + c * (cellW + gap)
                val top = bounds.top + r * (cellH + gap)
                val cell = RectF(left, top, left + cellW, top + cellH)
                drawCellBorder(canvas, cell)
                canvas.drawText("Step $step / $totalSteps", cell.left + 36f, cell.top + 66f, labelPaint)

                val progress = step.toFloat() / totalSteps.toFloat()
                val partialLoops = computeLoopsAtProgress(geometry, progress)
                val partialMarkers = computeMarkerStrokesAtProgress(geometry, progress)

                KolamRendererBitmap.drawKolamToCanvas(
                    canvas = canvas,
                    design = design,
                    geometry = geometry,
                    targetRect = RectF(cell.left + 44f, cell.top + 96f, cell.right - 44f, cell.bottom - 36f),
                    includeDots = includeDots,
                    dotShape = dotShape,
                    dotColorArgb = Color.BLACK,
                    blackInkOnWhite = true,
                    overrideLoops = partialLoops,
                    overrideMarkerStrokes = partialMarkers
                )
                step++
            }
        }
    }

    fun computeLoopsAtProgress(
        geometry: KolamGeometry,
        globalProgress: Float
    ): List<Pair<KolamLoop, Float>> {
        val clamped = globalProgress.coerceIn(0f, 1f)
        val combined = geometry.combinedDrawLength
        if (combined <= 0.001f || geometry.loops.isEmpty()) return emptyList()
        var remaining = combined * clamped
        val out = ArrayList<Pair<KolamLoop, Float>>(geometry.loops.size)
        for (loop in geometry.loops) {
            if (remaining <= 0f) break
            if (remaining >= loop.arcLength) {
                out.add(loop to 1f)
                remaining -= loop.arcLength
            } else {
                val frac = (remaining / loop.arcLength.coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
                out.add(loop to frac)
                remaining = 0f
            }
        }
        return out
    }

    fun computeMarkerStrokesAtProgress(
        geometry: KolamGeometry,
        globalProgress: Float
    ): List<Pair<SampledMarkerStroke, Float>> {
        val clamped = globalProgress.coerceIn(0f, 1f)
        val combined = geometry.combinedDrawLength
        if (combined <= 0.001f || geometry.markerStrokeMetrics.isEmpty()) return emptyList()
        var remaining = (combined * clamped) - geometry.totalLength
        if (remaining <= 0.001f) return emptyList()
        val out = ArrayList<Pair<SampledMarkerStroke, Float>>(geometry.markerStrokeMetrics.size)
        for (stroke in geometry.markerStrokeMetrics) {
            if (remaining <= 0f) break
            if (remaining >= stroke.arcLength) {
                out.add(stroke to 1f)
                remaining -= stroke.arcLength
            } else {
                val frac = (remaining / stroke.arcLength.coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
                out.add(stroke to frac)
                remaining = 0f
            }
        }
        return out
    }

    private fun drawPdfWatermark(canvas: Canvas, watermarkName: String) {
        if (watermarkName.isBlank()) return
        val resolved = resolveWatermark(watermarkName)
        val cx = PAGE_W * 0.5f
        val cy = PAGE_H * 0.52f
        canvas.save()
        canvas.rotate(-34f, cx, cy)
        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 72, 80, 98)
            textSize = 196f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxDiagW = PAGE_W * 0.90f
        val rawW = mainPaint.measureText(resolved)
        if (rawW > maxDiagW && rawW > 0f) {
            mainPaint.textSize = (mainPaint.textSize * (maxDiagW / rawW)).coerceAtLeast(84f)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 210, 32, 92)
            textSize = 66f
            letterSpacing = 0.24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(resolved, cx, cy, mainPaint)
        canvas.drawText("PULLI & MUGGULU ART", cx, cy + 92f, subPaint)
        canvas.restore()
    }

    private fun drawHeader(
        canvas: Canvas,
        design: KolamDesign,
        geometry: KolamGeometry,
        subtitle: String,
        watermarkName: String
    ) {
        var badgeLeft = PAGE_W - MARGIN
        if (watermarkName.isNotBlank()) {
            // Big right-aligned watermark badge in header
            val brandText = resolveWatermark(watermarkName)
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 52f
                letterSpacing = 0.10f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val maxBrandW = PAGE_W * 0.40f
            val rawBrandW = brandPaint.measureText(brandText)
            if (rawBrandW > maxBrandW && rawBrandW > 0f) {
                brandPaint.textSize = (brandPaint.textSize * (maxBrandW / rawBrandW)).coerceAtLeast(30f)
            }
            val brandW = brandPaint.measureText(brandText)
            val padH = 38f
            val padV = 22f
            val badgeRight = PAGE_W - MARGIN
            val badgeTop = 132f
            val badgeBottom = badgeTop + brandPaint.textSize + padV * 2f
            badgeLeft = badgeRight - brandW - padH * 2f
            val badgeRect = RectF(badgeLeft, badgeTop, badgeRight, badgeBottom)
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E91E63")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(badgeRect, 22f, 22f, badgeBg)
            val fm = brandPaint.fontMetrics
            val brandBaseline = badgeRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(brandText, badgeRight - padH, brandBaseline, brandPaint)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 74f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxTitleW = (badgeLeft - MARGIN - 40f).coerceAtLeast(600f)
        var titleText = design.name
        if (titlePaint.measureText(titleText) > maxTitleW) {
            var end = titleText.length
            while (end > 1 && titlePaint.measureText(titleText.substring(0, end) + "…") > maxTitleW) {
                end--
            }
            titleText = titleText.substring(0, end) + "…"
        }
        canvas.drawText(titleText, MARGIN, 200f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val markNote = if (geometry.markerStrokeMetrics.isNotEmpty()) {
            ", ${geometry.markerStrokeMetrics.size} Mark"
        } else ""
        canvas.drawText(
            "$subtitle  ·  ${design.formula} (${design.dots.size} Pulli, ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}$markNote)",
            MARGIN,
            274f,
            subPaint
        )

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 4f
        }
        canvas.drawLine(MARGIN, 315f, PAGE_W - MARGIN, 315f, rulePaint)
    }

    private fun drawFooter(
        canvas: Canvas,
        design: KolamDesign,
        geometry: KolamGeometry,
        includeDots: Boolean,
        watermarkName: String
    ) {
        val resolvedBrand = resolveWatermark(watermarkName)
        val lineY = PAGE_H - 185f
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            strokeWidth = 3f
        }
        canvas.drawLine(MARGIN, lineY, PAGE_W - MARGIN, lineY, rulePaint)

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val dotNote = if (includeDots) "Pulli Dots: Shown" else "Pulli Dots: Hidden"
        canvas.drawText(
            "$dotNote  ·  Arc Len: ${"%.1f".format(geometry.combinedDrawLength)}u  ·  ${design.formula}",
            MARGIN,
            lineY + 66f,
            footPaint
        )

        if (watermarkName.isNotBlank()) {
            val resolvedBrand = resolveWatermark(watermarkName)
            val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E91E63")
                textSize = 48f
                letterSpacing = 0.08f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val maxFooterBrandW = PAGE_W * 0.36f
            val rawFooterW = footerBrandPaint.measureText(resolvedBrand)
            if (rawFooterW > maxFooterBrandW && rawFooterW > 0f) {
                footerBrandPaint.textSize = (footerBrandPaint.textSize * (maxFooterBrandW / rawFooterW)).coerceAtLeast(28f)
            }
            canvas.drawText(resolvedBrand, PAGE_W - MARGIN, lineY + 70f, footerBrandPaint)
        }
    }

    private fun drawCellBorder(canvas: Canvas, rect: RectF) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCCCCC")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, 28f, 28f, borderPaint)
    }
}
