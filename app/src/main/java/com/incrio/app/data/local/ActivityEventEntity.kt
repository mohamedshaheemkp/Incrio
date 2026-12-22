package com.incrio.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.incrio.app.domain.EventType

@Entity(
    tableName = "activity_events",
    foreignKeys = [
        ForeignKey(
            entity = TrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["trackerId", "occurredAtEpochMs"]),
        Index(value = ["trackerId", "type", "localDate"])
    ]
)
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val trackerId: Long,
    val type: EventType,
    val delta: Int,
    val valueAfter: Int,
    val localDate: String,
    val zoneId: String,
    val occurredAtEpochMs: Long,
    val sourceWidgetId: Int? = null
)
