package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reference_books",
    indices = [Index(value = ["bookKey"])]
)
data class ReferenceSectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookKey: String,
    val bookTitle: String,
    val chapterOrSection: String,
    val sectionOrder: Int,
    val title: String,
    val contentText: String,
    val notesText: String = ""
)
