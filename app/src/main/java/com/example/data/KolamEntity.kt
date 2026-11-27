package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.engine.DotPreset
import com.example.engine.GridFamily
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine

@Entity(tableName = "kolam_designs")
data class KolamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val family: String,
    val formula: String,
    val squareRows: Int,
    val squareCols: Int,
    val diamondPeak: Int,
    val rowSequenceText: String,
    val dotsJson: String,
    val gatesJson: String,
    val freehandStrokesJson: String,
    val vertexOffsetsJson: String = "[]",
    val curvature: Float,
    val loopRadius: Float = 0.45f,
    val strokeWidth: Float,
    val colorMode: String,
    val brushColorHex: String,
    val rotationDegrees: Float,
    val chalkGlow: Boolean,
    val pingalaIndex: String,
    val strokeCount: Int,
    val totalLength: Float,
    val totalArea: Float,
    val isFavorite: Boolean,
    val isPreloaded: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val cloudSyncId: String = ""
) {
    fun toDomain(): KolamDesign = KolamDesign(
        id = id,
        name = name,
        description = description,
        family = runCatching { GridFamily.valueOf(family) }.getOrDefault(GridFamily.SQUARE),
        formula = formula,
        squareRows = squareRows,
        squareCols = squareCols,
        diamondPeak = diamondPeak,
        rowSequenceText = rowSequenceText,
        dots = KolamJsonCodec.decodeDots(dotsJson),
        openGates = KolamJsonCodec.decodeGates(gatesJson),
        freehandStrokes = emptyList(),
        markerStrokes = KolamJsonCodec.decodeMarkerStrokes(freehandStrokesJson, fallbackColorHex = brushColorHex),
        vertexOffsets = KolamJsonCodec.decodeVertexOffsets(vertexOffsetsJson),
        curvature = curvature,
        loopRadius = loopRadius.coerceIn(0.22f, 0.52f),
        strokeWidth = strokeWidth,
        colorMode = runCatching { KolamColorMode.valueOf(colorMode) }.getOrDefault(KolamColorMode.FESTIVAL),
        brushColorHex = brushColorHex,
        rotationDegrees = rotationDegrees,
        chalkGlow = chalkGlow,
        hideAutoWeave = KolamJsonCodec.decodeHideAutoWeave(freehandStrokesJson),
        isFavorite = isFavorite,
        isPreloaded = isPreloaded,
        createdAt = createdAt,
        updatedAt = updatedAt,
        cloudSyncId = cloudSyncId
    )

    companion object {
        fun fromDomain(design: KolamDesign): KolamEntity {
            val geometry = PrastaramEngine.analyzeGeometry(design)
            return KolamEntity(
                id = design.id,
                name = design.name,
                description = design.description,
                family = design.family.name,
                formula = design.formula,
                squareRows = design.squareRows,
                squareCols = design.squareCols,
                diamondPeak = design.diamondPeak,
                rowSequenceText = design.rowSequenceText,
                dotsJson = KolamJsonCodec.encodeDots(design.dots),
                gatesJson = KolamJsonCodec.encodeGates(design.openGates),
                freehandStrokesJson = KolamJsonCodec.encodeMarkerPayload(
                    strokes = design.resolvedMarkerStrokes,
                    hideAutoWeave = design.hideAutoWeave
                ),
                vertexOffsetsJson = KolamJsonCodec.encodeVertexOffsets(design.vertexOffsets),
                curvature = design.curvature,
                loopRadius = design.loopRadius.coerceIn(0.22f, 0.52f),
                strokeWidth = design.strokeWidth,
                colorMode = design.colorMode.name,
                brushColorHex = design.brushColorHex,
                rotationDegrees = design.rotationDegrees,
                chalkGlow = design.chalkGlow,
                pingalaIndex = geometry.pingalaIndex.toString(),
                strokeCount = geometry.loopCount + geometry.markerStrokeMetrics.size,
                totalLength = geometry.combinedDrawLength,
                totalArea = geometry.totalArea,
                isFavorite = design.isFavorite,
                isPreloaded = design.isPreloaded,
                createdAt = design.createdAt,
                updatedAt = design.updatedAt,
                cloudSyncId = design.cloudSyncId
            )
        }
    }
}

@Entity(tableName = "dot_presets")
data class DotPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val family: String,
    val formula: String,
    val dotsJson: String,
    val createdAt: Long
) {
    fun toDomain(): DotPreset = DotPreset(
        id = id,
        name = name,
        family = runCatching { GridFamily.valueOf(family) }.getOrDefault(GridFamily.CUSTOM),
        formula = formula,
        dots = KolamJsonCodec.decodeDots(dotsJson),
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(preset: DotPreset): DotPresetEntity = DotPresetEntity(
            id = preset.id,
            name = preset.name,
            family = preset.family.name,
            formula = preset.formula,
            dotsJson = KolamJsonCodec.encodeDots(preset.dots),
            createdAt = preset.createdAt
        )
    }
}
