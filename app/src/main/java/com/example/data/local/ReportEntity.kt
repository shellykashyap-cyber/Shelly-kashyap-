package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val modeName: String,
    val title: String,
    val inputPreview: String,
    val rawInput: String,
    val outputContent: String,
    val rawJson: String?,
    val hadImageAttachment: Boolean,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
