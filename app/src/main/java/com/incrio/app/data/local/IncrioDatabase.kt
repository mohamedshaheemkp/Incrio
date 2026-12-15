package com.incrio.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TrackerEntity::class,
        ActivityEventEntity::class,
        WidgetBindingEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class IncrioDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao
    abstract fun activityEventDao(): ActivityEventDao
    abstract fun widgetBindingDao(): WidgetBindingDao

    companion object {
        private const val DB_NAME = "incrio.db"

        @Volatile
        private var instance: IncrioDatabase? = null

        fun getInstance(context: Context): IncrioDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    IncrioDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
        }
    }
}
