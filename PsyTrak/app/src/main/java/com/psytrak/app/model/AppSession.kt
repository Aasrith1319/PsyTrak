package com.psytrak.app.model

/**
 * Represents a single foreground session of an app.
 * This is a pure in-memory model — NOT a Room @Entity.
 * It is computed during getDailyUsageSummary() and only lives
 * in the DailyUsageSummary.sessions list for UI display.
 */
data class AppSession(
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val sessionStart: Long,       // epoch ms — RESUMED event timestamp
    val sessionEnd: Long,         // epoch ms — PAUSED/STOPPED event timestamp
    val durationMinutes: Long,    // (sessionEnd - sessionStart) / 60_000
    val dateKey: String
)
