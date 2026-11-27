package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KolamDao {
    @Query("SELECT * FROM kolam_designs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<KolamEntity>>

    @Query("SELECT COUNT(*) FROM kolam_designs")
    suspend fun count(): Int

    @Query("SELECT * FROM kolam_designs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): KolamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: KolamEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<KolamEntity>)

    @Query("UPDATE kolam_designs SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE kolam_designs SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, name: String, updatedAt: Long)

    @Query("SELECT * FROM kolam_designs ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<KolamEntity>

    @Query("SELECT * FROM kolam_designs WHERE cloudSyncId = :cloudSyncId LIMIT 1")
    suspend fun getByCloudSyncId(cloudSyncId: String): KolamEntity?

    @Query("UPDATE kolam_designs SET cloudSyncId = :cloudSyncId WHERE id = :id")
    suspend fun updateCloudSyncId(id: Long, cloudSyncId: String)

    @Query("DELETE FROM kolam_designs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM kolam_designs WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

@Dao
interface DotPresetDao {
    @Query("SELECT * FROM dot_presets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DotPresetEntity>>

    @Query("SELECT * FROM dot_presets ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<DotPresetEntity>

    @Query("SELECT COUNT(*) FROM dot_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DotPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DotPresetEntity>)

    @Query("DELETE FROM dot_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
