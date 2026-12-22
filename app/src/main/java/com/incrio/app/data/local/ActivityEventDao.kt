package com.incrio.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityEventDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: ActivityEventEntity): Long

    @Query(
        """
        SELECT * FROM activity_events
        WHERE trackerId = :trackerId
        ORDER BY occurredAtEpochMs DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentForTracker(trackerId: Long, limit: Int = 50): Flow<List<ActivityEventEntity>>

    @Query(
        """
        SELECT localDate FROM activity_events
        WHERE trackerId = :trackerId
          AND type = 'INCREMENT'
          AND localDate != :excludedLocalDate
        ORDER BY occurredAtEpochMs DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestIncrementDateExcluding(
        trackerId: Long,
        excludedLocalDate: String
    ): String?
}
