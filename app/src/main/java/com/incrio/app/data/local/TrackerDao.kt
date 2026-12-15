package com.incrio.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM trackers ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<TrackerEntity>>

    @Query("SELECT * FROM trackers WHERE id = :trackerId LIMIT 1")
    suspend fun getById(trackerId: Long): TrackerEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM trackers")
    suspend fun nextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tracker: TrackerEntity): Long

    @Update
    suspend fun update(tracker: TrackerEntity)

    @Query("DELETE FROM trackers WHERE id = :trackerId")
    suspend fun deleteById(trackerId: Long)
}
