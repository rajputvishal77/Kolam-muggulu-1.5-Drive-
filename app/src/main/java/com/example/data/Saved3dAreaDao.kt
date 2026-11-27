package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for querying, inserting, updating, and deleting saved 3D Gadapa & Area design metadata.
 */
@Dao
interface Saved3dAreaDao {
    @Query("SELECT * FROM saved_3d_areas ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Saved3dAreaEntity>>

    @Query("SELECT * FROM saved_3d_areas ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<Saved3dAreaEntity>

    @Query("SELECT * FROM saved_3d_areas WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): Saved3dAreaEntity?

    @Query("SELECT * FROM saved_3d_areas WHERE category = :category ORDER BY createdAt DESC")
    fun observeByCategory(category: String): Flow<List<Saved3dAreaEntity>>

    @Query("SELECT COUNT(*) FROM saved_3d_areas")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Saved3dAreaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Saved3dAreaEntity>)

    @Query(
        """
        UPDATE saved_3d_areas
        SET title = :title,
            viewMode = :viewMode,
            isSlab3dDefault = :isSlab3dDefault,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateDesignProperties(
        id: String,
        title: String,
        viewMode: String,
        isSlab3dDefault: Boolean,
        updatedAt: Long
    )

    @Query("DELETE FROM saved_3d_areas WHERE id = :id")
    suspend fun deleteById(id: String)
}
