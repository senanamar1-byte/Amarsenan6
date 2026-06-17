package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [GhaithJob::class], version = 1, exportSchema = false)
abstract class GhaithDatabase : RoomDatabase() {
    abstract fun ghaithDao(): GhaithDao

    companion object {
        @Volatile
        private var INSTANCE: GhaithDatabase? = null

        fun getDatabase(context: Context): GhaithDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GhaithDatabase::class.java,
                    "ghaith_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
