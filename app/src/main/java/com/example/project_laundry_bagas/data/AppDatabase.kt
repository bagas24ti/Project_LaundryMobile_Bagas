package com.example.project_laundry_bagas.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.project_laundry_bagas.data.dao.NoteDao
import com.example.project_laundry_bagas.data.entity.NoteEntity

@Database(entities = [NoteEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao

    companion object {
        // Companion object memastikan hanya satu instance database selama aplikasi berjalan (pola Singleton).
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                // .fallbackToDestructiveMigration() -> hanya dipakai sementara saat skema berubah dan versi dinaikkan, hapus setelah selesai.
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
