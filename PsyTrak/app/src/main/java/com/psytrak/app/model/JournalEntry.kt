package com.psytrak.app.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String,
    val dateKey: String, // e.g. "2026-04-28"
    val timestamp: Long,
    val content: String,
    val sentiment: String // "POSITIVE", "NEUTRAL", "NEGATIVE"
)
