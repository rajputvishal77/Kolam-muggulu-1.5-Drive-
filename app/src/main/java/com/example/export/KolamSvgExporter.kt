package com.example.export

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.AppSettings
import com.example.engine.DotShape
import com.example.engine.GridPoint
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.ui.theme.NewPaletteStrokeColors
import com.example.ui.theme.parseHexColor
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class SvgBackgroundStyle(val label: String, val subtitle: String) {
    TRANSPARENT("Transparent", "Pure vector paths with no backdrop"),
    PRINT_WHITE("Print B&W", "Crisp black ink on white for printing"),
    DARK_STAGE("Dark Stage", "Vibrant chalk on deep charcoal")
}

object KolamSvgExporter {

    private const val VIEWBOX_SIZE = 1000f
    private const val ART_PADDING = 84f

    fun buildSuggestedFileName(title: String): String {
        val clean = title
            .trim()
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .ifBlank { "Kolam" }
        return "${clean}_kolam.svg"
    }

    /**
     * Generates a standards-compliant, infinitely scalable SVG 1.1 document
     * representing the active Kolam's exact quadratic Bézier loops, Pulli dots,
     * rotation, color palette, and any freehand strokes.
     */
    fun generateSvg(
        design: KolamDesign,
        settings: AppSettings,
        includeDots: Boolean = true,
        backgroundStyle: SvgBackgroundStyle = SvgBackgroundStyle.TRANSPARENT
    ): String {
        val geometry = PrastaramEngine.analyzeGeometry(design)
        val spanX = (geometry.maxX - geometry.minX).coerceAtLeast(1.5f)
        val spanY = (geometry.maxY - geometry.minY).coerceAtLeast(1.5f)
        val artSpan = VIEWBOX_SIZE - ART_PADDING * 2f
        val scalePx = min(artSpan / (spanX * 1.14f), artSpan / (spanY * 1.14f))

        val gridCenterX = (geometry.minX + geometry.maxX) * 0.5f
        val gridCenterY = (geometry.minY + geometry.maxY) * 0.5f
        val centerX = VIEWBOX_SIZE * 0.5f
        val centerY = VIEWBOX_SIZE * 0.5f

        val rad = design.rotationDegrees * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)

        fun rotX(gx: Float, gy: Float): Float =
            centerX + ((gx - gridCenterX) * cosR - (gy - gridCenterY) * sinR) * scalePx

        fun rotY(gx: Float, gy: Float): Float =
            centerY + ((gx - gridCenterX) * sinR + (gy - gridCenterY) * cosR) * scalePx

        val isPrintBw = backgroundStyle == SvgBackgroundStyle.PRINT_WHITE
        val isDarkStage = backgroundStyle == SvgBackgroundStyle.DARK_STAGE
        val useGlowFilter = isDarkStage && settings.chalkGlow && design.chalkGlow

        val strokePx = (design.strokeWidth * (scalePx / 56f)).coerceIn(2.6f, 16f)
        val dotRadius = (scalePx * 0.068f).coerceIn(3.0f, 12f)
        val dotStrokeWidth = max(2.0f, scalePx * 0.04f)

        val stageSurface = if (isDarkStage) {
            androidx.compose.ui.graphics.Color(0xFF191724)
        } else {
            androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        }

        val dotHex = if (isPrintBw) {
            "#222222"
        } else {
            val rawDotArgb = settings.dotColorForSurface(stageSurface).toArgb()
            if (backgroundStyle == SvgBackgroundStyle.TRANSPARENT && isVeryLightColor(rawDotArgb)) {
                "#475569"
            } else {
                argbToHex(rawDotArgb)
            }
        }

        val activePaletteArgb = settings.strokeColorsForSurface(stageSurface)
            .ifEmpty { NewPaletteStrokeColors }
            .map { it.toArgb() }
        val brushArgb = settings.brushColorForSurface(stageSurface, design.brushColorHex).toArgb()

        val sb = StringBuilder(8192)
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine(
            """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${fmt(VIEWBOX_SIZE)} ${fmt(VIEWBOX_SIZE)}" width="${VIEWBOX_SIZE.toInt()}" height="${VIEWBOX_SIZE.toInt()}" shape-rendering="geometricPrecision">"""
        )
        sb.appendLine("  <title>${escapeXml(design.name)}</title>")
        val markDesc = if (geometry.markerStrokeMetrics.isNotEmpty()) {
            " · ${geometry.markerStrokeMetrics.size} Mark"
        } else ""
        val watermarkSuffix = if (settings.watermarkEnabled) {
            " · Exported from ${settings.resolvedShareWatermark}"
        } else ""
        sb.appendLine(
            "  <desc>${escapeXml("${design.formula} · ${design.dots.size} Pulli · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}$markDesc$watermarkSuffix")}</desc>"
        )

        if (isDarkStage) {
            sb.appendLine("  <defs>")
            sb.appendLine("""    <radialGradient id="kolam-stage-bg" cx="50%" cy="48%" r="58%">""")
            sb.appendLine("""      <stop offset="0%" stop-color="#2D2A3E" />""")
            sb.appendLine("""      <stop offset="100%" stop-color="#191724" />""")
            sb.appendLine("    </radialGradient>")
            if (useGlowFilter) {
                sb.appendLine("""    <filter id="chalk-glow" x="-15%" y="-15%" width="130%" height="130%">""")
                sb.appendLine("""      <feGaussianBlur stdDeviation="${fmt((strokePx * 0.48f).coerceIn(1.5f, 6f))}" result="blur" />""")
                sb.appendLine("      <feMerge>")
                sb.appendLine("""        <feMergeNode in="blur" />""")
                sb.appendLine("""        <feMergeNode in="SourceGraphic" />""")
                sb.appendLine("      </feMerge>")
                sb.appendLine("    </filter>")
            }
            sb.appendLine("  </defs>")
            sb.appendLine("""  <rect width="${fmt(VIEWBOX_SIZE)}" height="${fmt(VIEWBOX_SIZE)}" rx="44" fill="url(#kolam-stage-bg)" />""")
        } else if (isPrintBw) {
            sb.appendLine("""  <rect width="${fmt(VIEWBOX_SIZE)}" height="${fmt(VIEWBOX_SIZE)}" fill="#FFFFFF" />""")
        }

        // 1. Pulli Dots layer
        if (includeDots && design.dots.isNotEmpty()) {
            sb.appendLine("""  <g id="pulli-dots">""")
            for (d in design.dots) {
                val px = rotX(d.worldX, d.worldY)
                val py = rotY(d.worldX, d.worldY)
                when (settings.dotShape) {
                    DotShape.CIRCLE -> {
                        sb.appendLine(
                            """    <circle cx="${fmt(px)}" cy="${fmt(py)}" r="${fmt(dotRadius)}" fill="$dotHex" />"""
                        )
                    }
                    DotShape.RING -> {
                        sb.appendLine(
                            """    <circle cx="${fmt(px)}" cy="${fmt(py)}" r="${fmt(dotRadius * 1.15f)}" fill="none" stroke="$dotHex" stroke-width="${fmt(dotStrokeWidth)}" />"""
                        )
                    }
                    DotShape.DIAMOND -> {
                        val dr = dotRadius * 1.3f
                        val pts = "${fmt(px)},${fmt(py - dr)} ${fmt(px + dr)},${fmt(py)} ${fmt(px)},${fmt(py + dr)} ${fmt(px - dr)},${fmt(py)}"
                        sb.appendLine("""    <polygon points="$pts" fill="$dotHex" />""")
                    }
                    DotShape.CROSS -> {
                        val arm = dotRadius * 1.2f
                        val dAttr = "M ${fmt(px - arm)} ${fmt(py)} L ${fmt(px + arm)} ${fmt(py)} M ${fmt(px)} ${fmt(py - arm)} L ${fmt(px)} ${fmt(py + arm)}"
                        sb.appendLine(
                            """    <path d="$dAttr" fill="none" stroke="$dotHex" stroke-width="${fmt(dotStrokeWidth)}" stroke-linecap="round" />"""
                        )
                    }
                }
            }
            sb.appendLine("  </g>")
        }

        // 2. Woven Kolam Loops layer (exact quadratic Bézier curves)
        val filterAttr = if (useGlowFilter) """ filter="url(#chalk-glow)"""" else ""
        sb.appendLine(
            """  <g id="kolam-loops" fill="none" stroke-width="${fmt(strokePx)}" stroke-linecap="round" stroke-linejoin="round"$filterAttr>"""
        )
        for (loop in geometry.loops) {
            val pathData = buildSmoothLoopSvgPathData(
                vertices = loop.vertices,
                curvature = design.curvature,
                gridCenterX = gridCenterX,
                gridCenterY = gridCenterY,
                scalePx = scalePx,
                centerX = centerX,
                centerY = centerY,
                cosR = cosR,
                sinR = sinR
            )
            if (pathData.isBlank()) continue

            val strokeHex = when {
                isPrintBw -> "#111111"
                design.colorMode == KolamColorMode.FESTIVAL -> {
                    argbToHex(activePaletteArgb[loop.colorIndex % activePaletteArgb.size])
                }
                backgroundStyle == SvgBackgroundStyle.TRANSPARENT && isVeryLightColor(brushArgb) -> {
                    // Use crisp slate ink when chalk white is exported onto a transparent background
                    "#1E1B2E"
                }
                else -> argbToHex(brushArgb)
            }
            sb.appendLine("""    <path d="$pathData" stroke="$strokeHex" />""")
        }
        sb.appendLine("  </g>")

        // 3. Optional Freehand Marker Strokes layer
        if (geometry.markerStrokeMetrics.isNotEmpty()) {
            sb.appendLine(
                """  <g id="freehand-strokes" fill="none" stroke-linecap="round" stroke-linejoin="round"$filterAttr>"""
            )
            for (stroke in geometry.markerStrokeMetrics) {
                val pts = stroke.sampledPoints
                if (pts.size < 2) continue
                val dBuilder = StringBuilder()
                if (stroke.isClosed && pts.size >= 4) {
                    val m = pts.size - 1
                    val startMidX = (pts[m - 1].x + pts[0].x) * 0.5f
                    val startMidY = (pts[m - 1].y + pts[0].y) * 0.5f
                    dBuilder.append("M ${fmt(rotX(startMidX, startMidY))} ${fmt(rotY(startMidX, startMidY))}")
                    for (i in 0 until m) {
                        val curr = pts[i]
                        val next = pts[(i + 1) % m]
                        val midX = (curr.x + next.x) * 0.5f
                        val midY = (curr.y + next.y) * 0.5f
                        dBuilder.append(
                            " Q ${fmt(rotX(curr.x, curr.y))} ${fmt(rotY(curr.x, curr.y))} ${fmt(rotX(midX, midY))} ${fmt(rotY(midX, midY))}"
                        )
                    }
                    dBuilder.append(" Z")
                } else {
                    val first = pts.first()
                    dBuilder.append("M ${fmt(rotX(first.x, first.y))} ${fmt(rotY(first.x, first.y))}")
                    for (i in 1 until pts.size - 1) {
                        val curr = pts[i]
                        val next = pts[i + 1]
                        val midX = (curr.x + next.x) * 0.5f
                        val midY = (curr.y + next.y) * 0.5f
                        dBuilder.append(
                            " Q ${fmt(rotX(curr.x, curr.y))} ${fmt(rotY(curr.x, curr.y))} ${fmt(rotX(midX, midY))} ${fmt(rotY(midX, midY))}"
                        )
                    }
                    val last = pts.last()
                    dBuilder.append(" L ${fmt(rotX(last.x, last.y))} ${fmt(rotY(last.x, last.y))}")
                }
                val strokeColorHex = if (isPrintBw) "#111111" else stroke.colorHex
                val markerWidthPx = (stroke.widthDp * (scalePx / 52f)).coerceIn(3f, 34f)
                sb.appendLine(
                    """    <path d="$dBuilder" stroke="$strokeColorHex" stroke-width="${fmt(markerWidthPx)}" />"""
                )
            }
            sb.appendLine("  </g>")
        }

        sb.appendLine("</svg>")
        return sb.toString()
    }

    private fun buildSmoothLoopSvgPathData(
        vertices: List<GridPoint>,
        curvature: Float,
        gridCenterX: Float,
        gridCenterY: Float,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        cosR: Float,
        sinR: Float
    ): String {
        val k = vertices.size
        if (k < 3) return ""
        val f = curvature.coerceIn(0f, 1f) / 2f

        fun tx(gx: Float, gy: Float): Float {
            val dx = gx - gridCenterX
            val dy = gy - gridCenterY
            return centerX + (dx * cosR - dy * sinR) * scalePx
        }

        fun ty(gx: Float, gy: Float): Float {
            val dx = gx - gridCenterX
            val dy = gy - gridCenterY
            return centerY + (dx * sinR + dy * cosR) * scalePx
        }

        val sb = StringBuilder(k * 28)
        if (f <= 0.001f) {
            sb.append("M ${fmt(tx(vertices[0].x, vertices[0].y))} ${fmt(ty(vertices[0].x, vertices[0].y))}")
            for (i in 1 until k) {
                sb.append(" L ${fmt(tx(vertices[i].x, vertices[i].y))} ${fmt(ty(vertices[i].x, vertices[i].y))}")
            }
            sb.append(" Z")
            return sb.toString()
        }

        for (i in 0 until k) {
            val prev = vertices[(i - 1 + k) % k]
            val curr = vertices[i]
            val next = vertices[(i + 1) % k]

            val pInX = curr.x + (prev.x - curr.x) * f
            val pInY = curr.y + (prev.y - curr.y) * f
            val pOutX = curr.x + (next.x - curr.x) * f
            val pOutY = curr.y + (next.y - curr.y) * f

            val sxIn = tx(pInX, pInY)
            val syIn = ty(pInX, pInY)
            val sxCtrl = tx(curr.x, curr.y)
            val syCtrl = ty(curr.x, curr.y)
            val sxOut = tx(pOutX, pOutY)
            val syOut = ty(pOutX, pOutY)

            if (i == 0) {
                sb.append("M ${fmt(sxIn)} ${fmt(syIn)}")
            } else {
                sb.append(" L ${fmt(sxIn)} ${fmt(syIn)}")
            }
            sb.append(" Q ${fmt(sxCtrl)} ${fmt(syCtrl)} ${fmt(sxOut)} ${fmt(syOut)}")
        }
        sb.append(" Z")
        return sb.toString()
    }

    fun writeSvgToCacheUri(context: Context, svgContent: String, fileName: String): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 20 * 60 * 1000L
        dir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name.endsWith(".svg") && existing.lastModified() < cutoff) {
                existing.delete()
            }
        }
        val safeName = if (fileName.endsWith(".svg", ignoreCase = true)) fileName else "$fileName.svg"
        val file = File(dir, safeName)
        file.writeText(svgContent, Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareSvg(
        context: Context,
        uri: Uri,
        title: String,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ) {
        val brand = watermarkName
            .replace('\n', ' ')
            .trim()
            .take(AppSettings.MAX_WATERMARK_LENGTH)
            .ifBlank { AppSettings.DEFAULT_SHARE_WATERMARK }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/svg+xml"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$title — Scalable Vector Kolam (SVG)")
            putExtra(Intent.EXTRA_TEXT, "Created in $brand · Scalable Vector Graphic (.svg)")
            clipData = ClipData.newUri(context.contentResolver, title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Kolam SVG").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(chooser) }
    }

    fun saveSvgToDownloads(context: Context, svgContent: String, title: String): Uri? {
        val baseName = buildSuggestedFileName(title).removeSuffix(".svg")
        val fileName = "${baseName}_${System.currentTimeMillis()}.svg"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return runCatching { writeSvgToCacheUri(context, svgContent, fileName) }.getOrNull()
        }
        val resolver = context.contentResolver

        fun tryInsertAndWrite(relativePath: String): Uri? {
            var insertedUri: Uri? = null
            return try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "image/svg+xml")
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
                insertedUri = destUri
                val written = resolver.openOutputStream(destUri)?.use { output ->
                    output.write(svgContent.toByteArray(Charsets.UTF_8))
                    output.flush()
                    true
                } ?: false
                if (!written) {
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

        return tryInsertAndWrite("${Environment.DIRECTORY_DOWNLOADS}/Kolam Studio")
            ?: tryInsertAndWrite(Environment.DIRECTORY_DOWNLOADS)
    }

    fun writeSvgToDocumentUri(context: Context, uri: Uri, svgContent: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(svgContent.toByteArray(Charsets.UTF_8))
                out.flush()
            } != null
        } catch (_: Exception) {
            false
        }
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)

    private fun argbToHex(argb: Int): String =
        String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

    private fun isVeryLightColor(argb: Int): Boolean {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
        return luminance > 0.84f
    }

    private fun escapeXml(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
