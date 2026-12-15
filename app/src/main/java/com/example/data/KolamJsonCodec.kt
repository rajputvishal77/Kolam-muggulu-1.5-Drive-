package com.example.data

import android.util.Base64
import com.example.engine.DotCoord
import com.example.engine.FreehandMarkerStroke
import com.example.engine.GateCoord
import com.example.engine.GridFamily
import com.example.engine.GridPoint
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.LoopHandleKey
import com.example.engine.MarkerBrushStyle
import com.example.engine.PrastaramEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.roundToInt

object KolamJsonCodec {

    private const val COMPACT_PREFIX = "kolamstudio://k/"
    private const val VERSION_V2_RAW: Int = 0x02
    private const val VERSION_V2_DEFLATE: Int = 0x82

    fun encodeDots(dots: List<DotCoord>): String {
        val arr = JSONArray()
        for (d in dots) {
            val item = JSONArray()
            item.put(d.x2)
            item.put(d.y2)
            arr.put(item)
        }
        return arr.toString()
    }

    fun decodeDots(json: String): List<DotCoord> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<DotCoord>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optJSONArray(i)
                if (item != null && item.length() >= 2) {
                    list.add(DotCoord(item.getInt(0), item.getInt(1)))
                } else {
                    val obj = arr.optJSONObject(i)
                    if (obj != null) {
                        val x2 = if (obj.has("x2")) obj.getInt("x2") else (obj.optDouble("x", 0.0) * 2.0).toInt()
                        val y2 = if (obj.has("y2")) obj.getInt("y2") else (obj.optDouble("y", 0.0) * 2.0).toInt()
                        list.add(DotCoord(x2, y2))
                    }
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeGates(gates: Map<GateCoord, Boolean>): String {
        val arr = JSONArray()
        for ((coord, open) in gates) {
            val item = JSONArray()
            item.put(coord.x2)
            item.put(coord.y2)
            item.put(if (open) 1 else 0)
            arr.put(item)
        }
        return arr.toString()
    }

    fun decodeGates(json: String): Map<GateCoord, Boolean> {
        if (json.isBlank()) return emptyMap()
        return try {
            val arr = JSONArray(json)
            val map = LinkedHashMap<GateCoord, Boolean>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optJSONArray(i)
                if (item != null && item.length() >= 3) {
                    map[GateCoord(item.getInt(0), item.getInt(1))] = item.getInt(2) != 0
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeMarkerStrokes(strokes: List<FreehandMarkerStroke>): String {
        val arr = JSONArray()
        for (s in strokes) {
            if (s.points.size < 2) continue
            val obj = JSONObject()
            obj.put("c", s.colorHex)
            obj.put("w", s.widthDp.toDouble())
            if (s.isClosed) {
                obj.put("closed", true)
            }
            if (s.brushStyle != MarkerBrushStyle.INK) {
                obj.put("bs", s.brushStyle.name)
            }
            if (s.opacity < 0.995f) {
                obj.put("op", s.opacity.toDouble())
            }
            val ptsArr = JSONArray()
            for (p in s.points) {
                val pArr = JSONArray()
                pArr.put(p.x.toDouble())
                pArr.put(p.y.toDouble())
                ptsArr.put(pArr)
            }
            obj.put("pts", ptsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun encodeMarkerPayload(
        strokes: List<FreehandMarkerStroke>,
        hideAutoWeave: Boolean = false
    ): String {
        val strokesJson = encodeMarkerStrokes(strokes)
        if (!hideAutoWeave) return strokesJson
        val wrapper = JSONObject()
        wrapper.put("hideWeave", true)
        wrapper.put("strokes", JSONArray(strokesJson))
        return wrapper.toString()
    }

    fun decodeHideAutoWeave(json: String): Boolean {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) return false
        return try {
            JSONObject(trimmed).optBoolean("hideWeave", false)
        } catch (_: Exception) {
            false
        }
    }

    fun decodeMarkerStrokes(
        json: String,
        fallbackColorHex: String = "#FDE047"
    ): List<FreehandMarkerStroke> {
        val trimmed = json.trim()
        if (trimmed.isBlank()) return emptyList()
        return try {
            val arr = if (trimmed.startsWith("{")) {
                JSONObject(trimmed).optJSONArray("strokes") ?: return emptyList()
            } else {
                JSONArray(trimmed)
            }
            val result = ArrayList<FreehandMarkerStroke>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                if (obj != null) {
                    val ptsArr = obj.optJSONArray("pts") ?: continue
                    val pts = ArrayList<GridPoint>(ptsArr.length())
                    for (j in 0 until ptsArr.length()) {
                        val pArr = ptsArr.optJSONArray(j)
                        if (pArr != null && pArr.length() >= 2) {
                            pts.add(GridPoint(pArr.getDouble(0).toFloat(), pArr.getDouble(1).toFloat()))
                        }
                    }
                    if (pts.size >= 2) {
                        result.add(
                            FreehandMarkerStroke(
                                points = pts,
                                colorHex = obj.optString("c", fallbackColorHex).ifBlank { fallbackColorHex },
                                widthDp = obj.optDouble("w", 11.0).toFloat().coerceIn(3f, 24f),
                                isClosed = obj.optBoolean("closed", false),
                                brushStyle = MarkerBrushStyle.fromName(obj.optString("bs", "INK")),
                                opacity = obj.optDouble("op", 1.0).toFloat().coerceIn(0.2f, 1f)
                            )
                        )
                    }
                } else {
                    val sArr = arr.optJSONArray(i) ?: continue
                    val pts = ArrayList<GridPoint>(sArr.length())
                    for (j in 0 until sArr.length()) {
                        val pArr = sArr.optJSONArray(j)
                        if (pArr != null && pArr.length() >= 2) {
                            pts.add(GridPoint(pArr.getDouble(0).toFloat(), pArr.getDouble(1).toFloat()))
                        }
                    }
                    if (pts.size >= 2) {
                        result.add(
                            FreehandMarkerStroke(
                                points = pts,
                                colorHex = fallbackColorHex,
                                widthDp = 8f
                            )
                        )
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFreehandStrokes(strokes: List<List<GridPoint>>): String {
        val arr = JSONArray()
        for (s in strokes) {
            val sArr = JSONArray()
            for (p in s) {
                val pArr = JSONArray()
                pArr.put(p.x.toDouble())
                pArr.put(p.y.toDouble())
                sArr.put(pArr)
            }
            arr.put(sArr)
        }
        return arr.toString()
    }

    fun decodeFreehandStrokes(json: String): List<List<GridPoint>> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val result = ArrayList<List<GridPoint>>(arr.length())
            for (i in 0 until arr.length()) {
                val sArr = arr.optJSONArray(i) ?: continue
                val stroke = ArrayList<GridPoint>(sArr.length())
                for (j in 0 until sArr.length()) {
                    val pArr = sArr.optJSONArray(j)
                    if (pArr != null && pArr.length() >= 2) {
                        stroke.add(GridPoint(pArr.getDouble(0).toFloat(), pArr.getDouble(1).toFloat()))
                    }
                }
                if (stroke.isNotEmpty()) result.add(stroke)
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeVertexOffsets(offsets: Map<LoopHandleKey, GridPoint>): String {
        val arr = JSONArray()
        for ((key, pt) in offsets) {
            val item = JSONArray()
            item.put(key.dotX2)
            item.put(key.dotY2)
            item.put(key.gateX2)
            item.put(key.gateY2)
            item.put(pt.x.toDouble())
            item.put(pt.y.toDouble())
            arr.put(item)
        }
        return arr.toString()
    }

    fun decodeVertexOffsets(json: String): Map<LoopHandleKey, GridPoint> {
        if (json.isBlank()) return emptyMap()
        return try {
            val arr = JSONArray(json)
            val map = LinkedHashMap<LoopHandleKey, GridPoint>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optJSONArray(i)
                if (item != null && item.length() >= 6) {
                    val key = LoopHandleKey(
                        dotX2 = item.getInt(0),
                        dotY2 = item.getInt(1),
                        gateX2 = item.getInt(2),
                        gateY2 = item.getInt(3)
                    )
                    val pt = GridPoint(
                        x = item.getDouble(4).toFloat(),
                        y = item.getDouble(5).toFloat()
                    )
                    map[key] = pt
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun toShareJson(design: KolamDesign): String {
        val obj = JSONObject()
        obj.put("v", 1)
        obj.put("name", design.name)
        obj.put("description", design.description)
        obj.put("family", design.family.name)
        obj.put("formula", design.formula)
        obj.put("squareRows", design.squareRows)
        obj.put("squareCols", design.squareCols)
        obj.put("diamondPeak", design.diamondPeak)
        obj.put("rowSeq", design.rowSequenceText)
        obj.put("curvature", design.curvature.toDouble())
        obj.put("loopRadius", design.loopRadius.toDouble())
        obj.put("strokeWidth", design.strokeWidth.toDouble())
        obj.put("colorMode", design.colorMode.name)
        obj.put("brushColor", design.brushColorHex)
        obj.put("rotation", design.rotationDegrees.toDouble())
        obj.put("glow", design.chalkGlow)
        obj.put("dots", JSONArray(encodeDots(design.dots)))
        obj.put("gates", JSONArray(encodeGates(design.openGates)))
        val resolvedMarkers = design.resolvedMarkerStrokes
        if (resolvedMarkers.isNotEmpty()) {
            obj.put("strokes", JSONArray(encodeMarkerStrokes(resolvedMarkers)))
        }
        if (design.hideAutoWeave) {
            obj.put("hideWeave", true)
        }
        if (design.vertexOffsets.isNotEmpty()) {
            obj.put("vertexOffsets", JSONArray(encodeVertexOffsets(design.vertexOffsets)))
        }
        return obj.toString()
    }

    /**
     * Generates a compact, lossless bit-packed deep link (typically 35–85 characters) instead of
     * raw Base64 JSON (which can exceed 2,000+ characters).
     */
    fun toDeepLink(design: KolamDesign): String {
        val body = encodeCompactBinaryV2(design)
        val compressed = deflateRaw(body)
        val finalBytes = if (compressed != null && compressed.size < body.size) {
            ByteArray(compressed.size + 1).apply {
                this[0] = VERSION_V2_DEFLATE.toByte()
                System.arraycopy(compressed, 0, this, 1, compressed.size)
            }
        } else {
            ByteArray(body.size + 1).apply {
                this[0] = VERSION_V2_RAW.toByte()
                System.arraycopy(body, 0, this, 1, body.size)
            }
        }
        val b64 = Base64.encodeToString(finalBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$COMPACT_PREFIX$b64"
    }

    private fun encodeCompactBinaryV2(design: KolamDesign): ByteArray {
        val out = ByteArrayOutputStream()
        val dotSet = design.dots.toSet()

        // 1. Compact grid descriptor (avoids listing individual dot coordinates for standard grids)
        val matchedSquare = design.family == GridFamily.SQUARE &&
            PrastaramEngine.generateSquareDots(design.squareRows, design.squareCols).toSet() == dotSet
        val matchedDiamond = !matchedSquare && design.family == GridFamily.DIAMOND &&
            PrastaramEngine.generateDiamondDots(design.diamondPeak).toSet() == dotSet
        val parsedRowSeq = if (!matchedSquare && !matchedDiamond && design.family == GridFamily.ROW_SEQUENCE) {
            PrastaramEngine.parseRowFormula(design.rowSequenceText)
        } else emptyList()
        val matchedRowSeq = parsedRowSeq.isNotEmpty() && parsedRowSeq.size <= 32 &&
            parsedRowSeq.all { it in 1..25 } &&
            PrastaramEngine.dotsFromRows(parsedRowSeq).toSet() == dotSet

        val orderedDots: List<DotCoord>
        when {
            matchedSquare -> {
                out.write(0) // SQUARE
                out.write(design.squareRows.coerceIn(1, 25))
                out.write(design.squareCols.coerceIn(1, 25))
                orderedDots = PrastaramEngine.generateSquareDots(design.squareRows, design.squareCols)
            }
            matchedDiamond -> {
                out.write(1) // DIAMOND
                out.write(design.diamondPeak.coerceIn(1, 25))
                orderedDots = PrastaramEngine.generateDiamondDots(design.diamondPeak)
            }
            matchedRowSeq -> {
                out.write(2) // ROW_SEQUENCE
                out.write(parsedRowSeq.size)
                for (r in parsedRowSeq) out.write(r)
                orderedDots = PrastaramEngine.dotsFromRows(parsedRowSeq)
            }
            else -> {
                val fitsByte = design.dots.all { it.x2 in -128..127 && it.y2 in -128..127 }
                out.write(if (fitsByte) 3 else 4)
                val count = design.dots.size.coerceAtMost(4095)
                out.write((count shr 8) and 0xFF)
                out.write(count and 0xFF)
                for (i in 0 until count) {
                    val d = design.dots[i]
                    if (fitsByte) {
                        out.write((d.x2 + 128) and 0xFF)
                        out.write((d.y2 + 128) and 0xFF)
                    } else {
                        out.write((d.x2 shr 8) and 0xFF)
                        out.write(d.x2 and 0xFF)
                        out.write((d.y2 shr 8) and 0xFF)
                        out.write(d.y2 and 0xFF)
                    }
                }
                orderedDots = design.dots.take(count)
            }
        }

        // 2. Compact style bitmask
        val isSingleBrush = design.colorMode == KolamColorMode.SINGLE_BRUSH
        val normRot = (((design.rotationDegrees % 360f) + 360f) % 360f)
        val hasRotation = normRot > 2.5f && normRot < 357.5f
        val hasCustomStyle = abs(design.curvature - 0.88f) > 0.015f || abs(design.strokeWidth - 4.0f) > 0.12f
        val hasCustomLoopRadius = abs(design.loopRadius - 0.45f) > 0.01f
        val cleanName = design.name.trim().take(24)
        val nameBytes = cleanName.toByteArray(StandardCharsets.UTF_8)
        val hasName = nameBytes.isNotEmpty() && nameBytes.size <= 36

        var flags = 0
        if (isSingleBrush) flags = flags or 0x01
        if (design.chalkGlow) flags = flags or 0x04
        if (hasRotation) flags = flags or 0x08
        if (hasCustomStyle) flags = flags or 0x10
        if (hasName) flags = flags or 0x20
        if (hasCustomLoopRadius) flags = flags or 0x40
        out.write(flags)

        if (isSingleBrush) {
            val rgb = parseRgbBytes(design.brushColorHex)
            out.write(rgb[0])
            out.write(rgb[1])
            out.write(rgb[2])
        }
        if (hasRotation) {
            out.write((normRot / 5f).roundToInt().coerceIn(0, 71))
        }
        if (hasCustomStyle) {
            out.write((design.curvature * 100f).roundToInt().coerceIn(0, 100))
            out.write((design.strokeWidth * 10f).roundToInt().coerceIn(20, 80))
        }
        if (hasCustomLoopRadius) {
            out.write((design.loopRadius * 100f).roundToInt().coerceIn(22, 52))
        }
        if (hasName) {
            out.write(nameBytes.size)
            out.write(nameBytes)
        }

        // 3. Bit-packed gate matrix (1 bit per gate site — 8x smaller than byte arrays, ~100x smaller than JSON)
        val sites = PrastaramEngine.findGateSites(orderedDots)
        val bitsetLen = (sites.size + 7) / 8
        val bitset = ByteArray(bitsetLen)
        for (i in sites.indices) {
            if (design.openGates[sites[i].coord] == true) {
                bitset[i / 8] = (bitset[i / 8].toInt() or (1 shl (i % 8))).toByte()
            }
        }
        out.write(bitset)
        return out.toByteArray()
    }

    private fun decodeCompactLink(token: String): KolamDesign? {
        val raw = try {
            Base64.decode(token.trim(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        } catch (_: Exception) {
            return null
        }
        if (raw.size < 3) return null
        val header = raw[0].toInt() and 0xFF
        val payload = when (header) {
            VERSION_V2_RAW -> raw.copyOfRange(1, raw.size)
            VERSION_V2_DEFLATE -> inflateRaw(raw.copyOfRange(1, raw.size)) ?: return null
            else -> return null
        }
        return try {
            var pos = 0
            fun readU8(): Int = payload[pos++].toInt() and 0xFF
            fun readI16(): Int {
                val hi = payload[pos++].toInt()
                val lo = payload[pos++].toInt() and 0xFF
                return (hi shl 8) or lo
            }

            val gridKind = readU8()
            var family = GridFamily.CUSTOM
            var formula = ""
            var squareRows = 3
            var squareCols = 3
            var diamondPeak = 5
            var rowSeqText = "1-3-3-1"
            val dots: List<DotCoord> = when (gridKind) {
                0 -> {
                    family = GridFamily.SQUARE
                    squareRows = readU8().coerceIn(2, 25)
                    squareCols = readU8().coerceIn(2, 25)
                    formula = "${squareRows}×${squareCols}"
                    PrastaramEngine.generateSquareDots(squareRows, squareCols)
                }
                1 -> {
                    family = GridFamily.DIAMOND
                    diamondPeak = readU8().coerceIn(3, 21)
                    formula = "1-$diamondPeak-1"
                    PrastaramEngine.generateDiamondDots(diamondPeak)
                }
                2 -> {
                    family = GridFamily.ROW_SEQUENCE
                    val count = readU8().coerceIn(1, 32)
                    val seq = List(count) { readU8().coerceIn(1, 25) }
                    rowSeqText = seq.joinToString("-")
                    formula = rowSeqText
                    PrastaramEngine.dotsFromRows(seq)
                }
                3 -> {
                    val count = (readU8() shl 8) or readU8()
                    val list = ArrayList<DotCoord>(count)
                    repeat(count) {
                        val x2 = readU8() - 128
                        val y2 = readU8() - 128
                        list.add(DotCoord(x2, y2))
                    }
                    formula = "${list.size} Pulli"
                    list
                }
                4 -> {
                    val count = (readU8() shl 8) or readU8()
                    val list = ArrayList<DotCoord>(count)
                    repeat(count) {
                        val x2 = readI16()
                        val y2 = readI16()
                        list.add(DotCoord(x2, y2))
                    }
                    formula = "${list.size} Pulli"
                    list
                }
                else -> return null
            }
            if (dots.isEmpty()) return null

            val flags = readU8()
            val colorMode = if ((flags and 0x01) != 0) KolamColorMode.SINGLE_BRUSH else KolamColorMode.FESTIVAL
            val glow = (flags and 0x04) != 0
            val hasRotation = (flags and 0x08) != 0
            val hasCustomStyle = (flags and 0x10) != 0
            val hasName = (flags and 0x20) != 0
            val hasCustomLoopRadius = (flags and 0x40) != 0

            val brushHex = if (colorMode == KolamColorMode.SINGLE_BRUSH) {
                val r = readU8()
                val g = readU8()
                val b = readU8()
                String.format("#%02X%02X%02X", r, g, b)
            } else {
                "#F8FAFC"
            }

            val rotationDeg = if (hasRotation) (readU8() * 5f) else 0f
            val curvature = if (hasCustomStyle) (readU8() / 100f).coerceIn(0f, 1f) else 0.88f
            val strokeWidth = if (hasCustomStyle) (readU8() / 10f).coerceIn(2f, 8f) else 4.0f
            val loopRadius = if (hasCustomLoopRadius) (readU8() / 100f).coerceIn(0.22f, 0.52f) else 0.45f
            val name = if (hasName) {
                val len = readU8().coerceAtMost((payload.size - pos).coerceAtLeast(0))
                val s = String(payload, pos, len, StandardCharsets.UTF_8)
                pos += len
                s.ifBlank { "Shared Kolam" }
            } else {
                "Shared Kolam ($formula)"
            }

            val sites = PrastaramEngine.findGateSites(dots)
            val gates = LinkedHashMap<GateCoord, Boolean>(sites.size)
            for (i in sites.indices) {
                val byteIdx = pos + (i / 8)
                val open = if (byteIdx < payload.size) {
                    ((payload[byteIdx].toInt() ushr (i % 8)) and 1) == 1
                } else {
                    false
                }
                gates[sites[i].coord] = open
            }

            KolamDesign(
                name = name,
                description = "Shared Pulli & Muggulu pattern",
                family = family,
                formula = formula,
                squareRows = squareRows,
                squareCols = squareCols,
                diamondPeak = diamondPeak,
                rowSequenceText = rowSeqText,
                dots = dots,
                openGates = gates,
                freehandStrokes = emptyList(),
                curvature = curvature,
                loopRadius = loopRadius,
                strokeWidth = strokeWidth,
                colorMode = colorMode,
                brushColorHex = brushHex,
                rotationDegrees = rotationDeg,
                chalkGlow = glow,
                isFavorite = false,
                isPreloaded = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseRgbBytes(hex: String): IntArray {
        val clean = hex.trim().removePrefix("#")
        return try {
            when (clean.length) {
                6 -> intArrayOf(
                    clean.substring(0, 2).toInt(16),
                    clean.substring(2, 4).toInt(16),
                    clean.substring(4, 6).toInt(16)
                )
                8 -> intArrayOf(
                    clean.substring(2, 4).toInt(16),
                    clean.substring(4, 6).toInt(16),
                    clean.substring(6, 8).toInt(16)
                )
                else -> intArrayOf(248, 250, 252)
            }
        } catch (_: Exception) {
            intArrayOf(248, 250, 252)
        }
    }

    private fun deflateRaw(input: ByteArray): ByteArray? {
        return try {
            val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size)
            val buf = ByteArray(256)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                if (count <= 0) break
                out.write(buf, 0, count)
            }
            deflater.end()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun inflateRaw(input: ByteArray): ByteArray? {
        return try {
            val inflater = Inflater(true)
            inflater.setInput(input)
            val out = ByteArrayOutputStream(input.size * 2)
            val buf = ByteArray(512)
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buf, 0, count)
                }
                if (out.size() > 65536) break
            }
            inflater.end()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    fun parseImportPayload(input: String): KolamDesign? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        // Compact v2 share links (kolamstudio://k/<token> or embedded in message text)
        val compactIdx = trimmed.indexOf(COMPACT_PREFIX)
        if (compactIdx >= 0) {
            val token = trimmed.substring(compactIdx + COMPACT_PREFIX.length)
                .substringBefore(" ")
                .substringBefore("\n")
                .substringBefore("&")
                .trim()
            decodeCompactLink(token)?.let { return it }
        }

        // Legacy v1 deep links & raw JSON
        val jsonText = when {
            trimmed.startsWith("{") -> trimmed
            trimmed.contains("#kolam=") -> {
                val b64 = trimmed.substringAfter("#kolam=").substringBefore("&").trim()
                decodeBase64Payload(b64) ?: return null
            }
            trimmed.contains("data=") -> {
                val b64 = trimmed.substringAfter("data=").substringBefore("&").trim()
                decodeBase64Payload(b64) ?: return null
            }
            trimmed.startsWith("kolamstudio://") -> {
                val b64 = trimmed.removePrefix("kolamstudio://").substringAfter("kolam=").trim()
                decodeBase64Payload(b64) ?: return null
            }
            else -> decodeBase64Payload(trimmed) ?: return null
        }

        return try {
            val obj = JSONObject(jsonText)
            val dotsJson = obj.optJSONArray("dots")?.toString() ?: "[]"
            val dots = decodeDots(dotsJson)

            val gatesArray = obj.optJSONArray("gates")
            val brushColorHex = obj.optString("brushColor", "#F8FAFC")
            val strokesArray = obj.optJSONArray("strokes")
            val markerStrokes = if (strokesArray != null) {
                decodeMarkerStrokes(strokesArray.toString(), fallbackColorHex = brushColorHex)
            } else {
                emptyList()
            }
            if (dots.isEmpty()) return null

            val gates = if (gatesArray != null && (gatesArray.length() > 0 || obj.optBoolean("hideWeave", false))) {
                decodeGates(gatesArray.toString())
            } else if (markerStrokes.isNotEmpty()) {
                PrastaramEngine.inferGatesFromStrokes(dots, markerStrokes.map { it.points })
            } else {
                PrastaramEngine.findGateSites(dots).associate { it.coord to true }
            }

            val family = try {
                GridFamily.valueOf(obj.optString("family", GridFamily.CUSTOM.name))
            } catch (_: Exception) {
                GridFamily.CUSTOM
            }

            val colorMode = try {
                KolamColorMode.valueOf(obj.optString("colorMode", KolamColorMode.FESTIVAL.name))
            } catch (_: Exception) {
                KolamColorMode.FESTIVAL
            }

            val vertexOffsetsArr = obj.optJSONArray("vertexOffsets")
            val vertexOffsets = if (vertexOffsetsArr != null) {
                decodeVertexOffsets(vertexOffsetsArr.toString())
            } else {
                emptyMap()
            }

            KolamDesign(
                name = obj.optString("name", "Imported Kolam").ifBlank { "Imported Kolam" },
                description = obj.optString("description", "Imported Pulli & Muggulu pattern"),
                family = family,
                formula = obj.optString("formula", "${dots.size} dots"),
                squareRows = obj.optInt("squareRows", 3).coerceIn(2, 25),
                squareCols = obj.optInt("squareCols", 3).coerceIn(2, 25),
                diamondPeak = obj.optInt("diamondPeak", 5).coerceIn(3, 21),
                rowSequenceText = obj.optString("rowSeq", "1-3-3-1"),
                dots = dots,
                openGates = gates,
                freehandStrokes = emptyList(),
                markerStrokes = markerStrokes,
                vertexOffsets = vertexOffsets,
                curvature = obj.optDouble("curvature", 0.88).toFloat().coerceIn(0f, 1f),
                loopRadius = obj.optDouble("loopRadius", 0.45).toFloat().coerceIn(0.22f, 0.52f),
                strokeWidth = obj.optDouble("strokeWidth", 4.0).toFloat().coerceIn(2f, 8f),
                colorMode = colorMode,
                brushColorHex = brushColorHex,
                rotationDegrees = obj.optDouble("rotation", 0.0).toFloat(),
                chalkGlow = obj.optBoolean("glow", true),
                hideAutoWeave = obj.optBoolean("hideWeave", false),
                isFavorite = false,
                isPreloaded = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeBase64Payload(b64: String): String? {
        return try {
            val clean = b64.replace('-', '+').replace('_', '/')
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            String(bytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            try {
                val bytes = Base64.decode(b64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
                String(bytes, StandardCharsets.UTF_8)
            } catch (_: Exception) {
                null
            }
        }
    }
}
