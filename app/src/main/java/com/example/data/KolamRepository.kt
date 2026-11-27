package com.example.data

import android.content.Context
import com.example.engine.DotPreset
import com.example.engine.ExploreKolamEntry
import com.example.engine.Gadapa3dViewMode
import com.example.engine.KolamDesign
import com.example.engine.PresetKolamLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID

class KolamRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db: KolamDatabase by lazy { KolamDatabase.getInstance(appContext) }
    private val kolamDao: KolamDao by lazy { db.kolamDao() }
    private val dotPresetDao: DotPresetDao by lazy { db.dotPresetDao() }
    private val saved3dAreaDao: Saved3dAreaDao by lazy { db.saved3dAreaDao() }
    private val prefs = SettingsPreferences(appContext)

    val allDesigns: Flow<List<KolamDesign>> = flow {
        emitAll(kolamDao.observeAll().map { list -> list.map { it.toDomain() } })
    }.flowOn(Dispatchers.IO)

    val allDotPresets: Flow<List<DotPreset>> = flow {
        emitAll(dotPresetDao.observeAll().map { list -> list.map { it.toDomain() } })
    }.flowOn(Dispatchers.IO)

    val allSaved3dAreas: Flow<List<ExploreKolamEntry>> = flow {
        emitAll(
            saved3dAreaDao.observeAll().map { entities ->
                entities
                    .filter { File(it.bitmapPath).exists() }
                    .map { it.toExploreEntry() }
            }
        )
    }.flowOn(Dispatchers.IO)

    val settings: Flow<AppSettings> = prefs.settingsFlow
    val cloudAutoSyncEnabled: Flow<Boolean> = prefs.cloudAutoSyncEnabledFlow
    val lastCloudSyncAtMs: Flow<Long> = prefs.lastCloudSyncAtMsFlow
    val driveSessionMetadata: Flow<DriveSessionMetadata> = prefs.driveSessionMetadataFlow

    suspend fun ensureSeeded() {
        val alreadySeeded = prefs.hasSeededDefaultsFlow.first()
        if (!alreadySeeded) {
            if (kolamDao.count() == 0) {
                val starter = PresetKolamLibrary.createDefaultPresets().firstOrNull()
                if (starter != null) {
                    kolamDao.insert(KolamEntity.fromDomain(starter.copy(isPreloaded = false)))
                }
            }
            if (dotPresetDao.count() == 0) {
                dotPresetDao.insertAll(
                    PresetKolamLibrary.createDefaultDotPresets().map { DotPresetEntity.fromDomain(it) }
                )
            }
            prefs.markDefaultsSeeded()
        }
    }

    suspend fun ensureDotPresetsSeededIfEmpty() {
        if (dotPresetDao.count() == 0) {
            dotPresetDao.insertAll(
                PresetKolamLibrary.createDefaultDotPresets().map { DotPresetEntity.fromDomain(it) }
            )
        }
    }

    suspend fun migrateLegacy3dAreasIfNeeded() {
        if (saved3dAreaDao.count() == 0) {
            val legacy = Explore3dAreaStore.readLegacyMetadataEntities(appContext)
            if (legacy.isNotEmpty()) {
                saved3dAreaDao.upsertAll(legacy)
            }
        }
    }

    suspend fun getSaved3dAreasOnce(): List<ExploreKolamEntry> {
        migrateLegacy3dAreasIfNeeded()
        return saved3dAreaDao.getAllOnce()
            .filter { File(it.bitmapPath).exists() }
            .map { it.toExploreEntry() }
    }

    suspend fun getAllSaved3dAreaEntitiesOnce(): List<Saved3dAreaEntity> {
        migrateLegacy3dAreasIfNeeded()
        return saved3dAreaDao.getAllOnce()
            .filter { File(it.bitmapPath).exists() }
    }

    suspend fun save3dAreaEntity(entity: Saved3dAreaEntity) {
        saved3dAreaDao.upsert(entity)
    }

    suspend fun update3dAreaMetadata(
        id: String,
        title: String,
        viewMode: Gadapa3dViewMode
    ) {
        saved3dAreaDao.updateDesignProperties(
            id = id,
            title = title,
            viewMode = viewMode.storageLabel,
            isSlab3dDefault = viewMode == Gadapa3dViewMode.SLAB_3D,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteSaved3dArea(id: String) {
        saved3dAreaDao.deleteById(id)
    }

    suspend fun getAllDesignsOnce(): List<KolamDesign> = allDesigns.first()

    suspend fun getLastActiveDesignId(): Long = prefs.lastActiveDesignIdFlow.first()

    suspend fun setLastActiveDesignId(id: Long) {
        prefs.setLastActiveDesignId(id)
    }

    suspend fun saveDesign(design: KolamDesign): Long {
        val now = System.currentTimeMillis()
        val syncId = design.cloudSyncId.ifBlank { generateCloudSyncId() }
        val toSave = design.copy(
            createdAt = if (design.id == 0L) now else design.createdAt,
            updatedAt = now,
            cloudSyncId = syncId
        )
        return kolamDao.insert(KolamEntity.fromDomain(toSave))
    }

    suspend fun getDesignById(id: Long): KolamDesign? = kolamDao.getById(id)?.toDomain()

    suspend fun ensureCloudSyncId(design: KolamDesign): KolamDesign {
        if (design.cloudSyncId.isNotBlank()) return design
        val generated = generateCloudSyncId()
        if (design.id != 0L) {
            kolamDao.updateCloudSyncId(design.id, generated)
        }
        return design.copy(cloudSyncId = generated)
    }

    suspend fun ensureAllDesignsHaveCloudSyncIds(): List<KolamDesign> {
        return kolamDao.getAllOnce().map { entity ->
            val domain = entity.toDomain()
            if (domain.cloudSyncId.isBlank()) {
                val generated = generateCloudSyncId()
                kolamDao.updateCloudSyncId(domain.id, generated)
                domain.copy(cloudSyncId = generated)
            } else {
                domain
            }
        }
    }

    suspend fun upsertRestoredDesign(design: KolamDesign): Long {
        val normalized = design.copy(
            cloudSyncId = design.cloudSyncId.ifBlank { generateCloudSyncId() },
            isPreloaded = false
        )
        return kolamDao.insert(KolamEntity.fromDomain(normalized))
    }

    suspend fun duplicateDesign(design: KolamDesign): Long {
        val now = System.currentTimeMillis()
        val copy = design.copy(
            id = 0L,
            name = "${design.name} (Copy)",
            isPreloaded = false,
            createdAt = now,
            updatedAt = now,
            cloudSyncId = generateCloudSyncId()
        )
        return kolamDao.insert(KolamEntity.fromDomain(copy))
    }

    suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        kolamDao.setFavorite(id, isFavorite, System.currentTimeMillis())
    }

    suspend fun renameDesign(id: Long, newName: String) {
        kolamDao.rename(id, newName, System.currentTimeMillis())
    }

    suspend fun deleteDesign(id: Long) {
        kolamDao.deleteById(id)
    }

    suspend fun deleteDesigns(ids: List<Long>) {
        if (ids.isNotEmpty()) {
            kolamDao.deleteByIds(ids)
        }
    }

    suspend fun getAllDotPresetsOnce(): List<DotPreset> =
        dotPresetDao.getAllOnce().map { it.toDomain() }

    suspend fun mergeRestoredDotPresets(cloudPresets: List<DotPreset>): Int {
        if (cloudPresets.isEmpty()) return 0
        val existingKeys = dotPresetDao.getAllOnce()
            .map { dotPresetKey(it.toDomain()) }
            .toMutableSet()
        var added = 0
        for (preset in cloudPresets) {
            if (preset.dots.isEmpty()) continue
            val key = dotPresetKey(preset)
            if (existingKeys.add(key)) {
                dotPresetDao.insert(DotPresetEntity.fromDomain(preset.copy(id = 0L)))
                added++
            }
        }
        return added
    }

    private fun dotPresetKey(preset: DotPreset): String {
        val sortedDots = preset.dots
            .sortedWith(compareBy({ it.x2 }, { it.y2 }))
            .joinToString(",") { "${it.x2}:${it.y2}" }
        return "${preset.name.trim().lowercase()}|${preset.family.name}|${preset.formula.trim().lowercase()}|$sortedDots"
    }

    suspend fun saveDotPreset(preset: DotPreset): Long {
        return dotPresetDao.insert(DotPresetEntity.fromDomain(preset))
    }

    suspend fun deleteDotPreset(id: Long) {
        dotPresetDao.deleteById(id)
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        prefs.update(transform)
    }

    suspend fun setCloudAutoSyncEnabled(enabled: Boolean) {
        prefs.setCloudAutoSyncEnabled(enabled)
    }

    suspend fun setLastCloudSyncAtMs(epochMs: Long) {
        prefs.setLastCloudSyncAtMs(epochMs)
    }

    suspend fun getDriveSessionMetadataOnce(): DriveSessionMetadata =
        prefs.driveSessionMetadataFlow.first()

    suspend fun saveDriveSessionMetadata(metadata: DriveSessionMetadata) {
        prefs.saveDriveSessionMetadata(metadata)
    }

    suspend fun clearDriveSessionMetadata() {
        prefs.clearDriveSessionMetadata()
    }

    companion object {
        fun generateCloudSyncId(): String =
            "design_${UUID.randomUUID().toString().replace("-", "").take(24)}"
    }
}
