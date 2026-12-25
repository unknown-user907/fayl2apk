package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BuildProjectDao {
    @Query("SELECT * FROM build_projects ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BuildProjectEntity>>

    @Query("SELECT * FROM build_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BuildProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: BuildProjectEntity): Long

    @Query("DELETE FROM build_projects WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM build_projects")
    fun observeCount(): Flow<Int>
}
