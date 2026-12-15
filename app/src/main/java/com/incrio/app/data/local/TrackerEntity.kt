package com.incrio.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.incrio.app.domain.CountingMode

@Entity(tableName = "trackers")
data class TrackerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val mode: CountingMode,
    val count: Int,
    val lastIncrementLocalDate: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val sortOrder: Int = 0
)
