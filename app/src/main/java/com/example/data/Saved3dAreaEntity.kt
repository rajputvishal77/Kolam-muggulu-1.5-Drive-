package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.Gadapa3dGeometryType
import com.example.engine.Gadapa3dViewMode

/**
 * Room database entity persisting metadata for saved 3D Gadapa / Area designs,
 * including the local bitmap file path (`filesDir/saved_3d_areas/<id>.png`) and
 * associated 3D architectural mesh display properties.
 */
@Entity(tableName = "saved_3d_areas")
data class Saved3dAreaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val bitmapPath: String,
    val viewMode: String,
    val category: String,
    val accentArgb: Long,
    val aspectRatio: Float = 1.6f,
    val defaultRotationX: Float = 32f,
    val defaultRotationY: Float = -26f,
    val isSlab3dDefault: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val geometryType: String = Gadapa3dGeometryType.THRESHOLD_SLAB.name,
    val reliefDepth: Float = 0.75f,
    val meshPath: String = "",
    val rawImagePath: String = "",
    val isolationMode: String = "FLOATING_OBJECT"
) {
    fun toMetadata(): Saved3dAreaMetadata = Saved3dAreaMetadata(
        id = id,
        title = title,
        viewMode = Gadapa3dViewMode.fromStorageKey(viewMode),
        category = ExploreCategory.fromStorageKey(category),
        imagePath = bitmapPath,
        createdAt = createdAt,
        accentArgb = accentArgb,
        aspectRatio = aspectRatio,
        defaultRotationX = defaultRotationX,
        defaultRotationY = defaultRotationY,
        geometryType = Gadapa3dGeometryType.fromStorageKey(geometryType),
        reliefDepth = reliefDepth.coerceIn(0f, 1.5f),
        meshPath = meshPath,
        rawImagePath = rawImagePath,
        isolationMode = isolationMode
    )

    fun toExploreEntry(): ExploreKolamEntry = Explore3dAreaStore.toExploreEntry(toMetadata())

    companion object {
        fun fromMetadata(
            meta: Saved3dAreaMetadata,
            updatedAt: Long = meta.createdAt
        ): Saved3dAreaEntity = Saved3dAreaEntity(
            id = meta.id,
            title = meta.title,
            bitmapPath = meta.imagePath,
            viewMode = meta.viewMode.storageLabel,
            category = meta.category.name,
            accentArgb = meta.accentArgb,
            aspectRatio = meta.aspectRatio.coerceIn(0.35f, 4.0f),
            defaultRotationX = meta.defaultRotationX,
            defaultRotationY = meta.defaultRotationY,
            isSlab3dDefault = meta.viewMode == Gadapa3dViewMode.SLAB_3D,
            createdAt = meta.createdAt,
            updatedAt = updatedAt,
            geometryType = meta.geometryType.name,
            reliefDepth = meta.reliefDepth.coerceIn(0f, 1.5f),
            meshPath = meta.meshPath,
            rawImagePath = meta.rawImagePath,
            isolationMode = meta.isolationMode
        )
    }
}
