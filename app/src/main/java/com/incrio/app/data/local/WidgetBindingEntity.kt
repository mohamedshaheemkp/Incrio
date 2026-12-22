package com.incrio.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "widget_bindings",
    foreignKeys = [
        ForeignKey(
            entity = TrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["trackerId"])
    ]
)
data class WidgetBindingEntity(
    @PrimaryKey
    val appWidgetId: Int,
    val trackerId: Long,
    val themeId: String,
    val showLabel: Boolean,
    val createdAtEpochMs: Long
)
