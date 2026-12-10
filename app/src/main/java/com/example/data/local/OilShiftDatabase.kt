package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HolidayEntity::class, DayNoteEntity::class, WorkAlarmEntity::class],
    version = 1,
    exportSchema = false
)
abstract class OilShiftDatabase : RoomDatabase() {
    abstract fun holidayDao(): HolidayDao
    abstract fun dayNoteDao(): DayNoteDao
    abstract fun workAlarmDao(): WorkAlarmDao

    companion object {
        @Volatile
        private var INSTANCE: OilShiftDatabase? = null

        fun getInstance(context: Context): OilShiftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OilShiftDatabase::class.java,
                    "oilshift_28x28.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
