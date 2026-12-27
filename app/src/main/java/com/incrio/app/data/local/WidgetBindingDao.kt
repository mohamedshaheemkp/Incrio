package com.incrio.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.incrio.app.domain.CountingMode
import kotlinx.coroutines.flow.Flow

data class BoundWidgetRow(
    val appWidgetId: Int,
    val trackerId: Long,
    val trackerName: String,
    val mode: CountingMode,
    val count: Int,
    val lastIncrementLocalDate: String?,
    val themeId: String,
    val showLabel: Boolean
)

@Dao
interface WidgetBindingDao {
    @Query("SELECT * FROM widget_bindings WHERE appWidgetId = :appWidgetId LIMIT 1")
    suspend fun getByWidgetId(appWidgetId: Int): WidgetBindingEntity?

    @Query(
        """
        SELECT
            wb.appWidgetId AS appWidgetId,
            t.id AS trackerId,
            t.name AS trackerName,
            t.mode AS mode,
            t.count AS count,
            t.lastIncrementLocalDate AS lastIncrementLocalDate,
            wb.themeId AS themeId,
            wb.showLabel AS showLabel
        FROM widget_bindings wb
        INNER JOIN trackers t ON t.id = wb.trackerId
        WHERE wb.appWidgetId = :appWidgetId
        LIMIT 1
        """
    )
    suspend fun getBoundWidget(appWidgetId: Int): BoundWidgetRow?

    @Query(
        """
        SELECT
            wb.appWidgetId AS appWidgetId,
            t.id AS trackerId,
            t.name AS trackerName,
            t.mode AS mode,
            t.count AS count,
            t.lastIncrementLocalDate AS lastIncrementLocalDate,
            wb.themeId AS themeId,
            wb.showLabel AS showLabel
        FROM widget_bindings wb
        INNER JOIN trackers t ON t.id = wb.trackerId
        ORDER BY wb.appWidgetId ASC
        """
    )
    fun observeAllBoundWidgets(): Flow<List<BoundWidgetRow>>

    @Query("SELECT appWidgetId FROM widget_bindings WHERE trackerId = :trackerId")
    suspend fun getWidgetIdsForTracker(trackerId: Long): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(binding: WidgetBindingEntity)

    @Query("UPDATE widget_bindings SET showLabel = :showLabel WHERE appWidgetId = :appWidgetId")
    suspend fun updateShowLabel(appWidgetId: Int, showLabel: Boolean)

    @Query("UPDATE widget_bindings SET themeId = :themeId WHERE appWidgetId = :appWidgetId")
    suspend fun updateThemeId(appWidgetId: Int, themeId: String)

    @Query("DELETE FROM widget_bindings WHERE appWidgetId IN (:appWidgetIds)")
    suspend fun deleteByWidgetIds(appWidgetIds: List<Int>)
}
