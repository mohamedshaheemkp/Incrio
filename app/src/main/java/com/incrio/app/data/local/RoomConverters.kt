package com.incrio.app.data.local

import androidx.room.TypeConverter
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.EventType

class RoomConverters {
    @TypeConverter
    fun fromCountingMode(mode: CountingMode): String = mode.name

    @TypeConverter
    fun toCountingMode(raw: String): CountingMode =
        runCatching { CountingMode.valueOf(raw) }.getOrDefault(CountingMode.FREQUENCY)

    @TypeConverter
    fun fromEventType(type: EventType): String = type.name

    @TypeConverter
    fun toEventType(raw: String): EventType =
        runCatching { EventType.valueOf(raw) }.getOrDefault(EventType.MANUAL_EDIT)
}
