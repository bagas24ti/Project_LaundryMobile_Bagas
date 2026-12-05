package com.example.project_laundry_bagas.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Entity Room yang merepresentasikan tabel "notes" pada SQLite lokal
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val content: String,
    val createdAt: Long
)
