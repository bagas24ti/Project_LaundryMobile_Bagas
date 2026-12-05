package com.example.project_laundry_bagas.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.project_laundry_bagas.data.entity.NoteEntity

@Dao
interface NoteDao {
    // Mengambil semua catatan diurutkan dari yang terbaru (createdAt DESC)
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    suspend fun getAll(): List<NoteEntity>

    // Menambah data catatan baru ke tabel notes
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity)

    // Menghapus data catatan dari tabel notes
    @Delete
    suspend fun delete(note: NoteEntity)
}
