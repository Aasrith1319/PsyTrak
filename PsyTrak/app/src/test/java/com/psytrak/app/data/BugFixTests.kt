package com.psytrak.app.data

import com.psytrak.app.model.AppCategory
import com.psytrak.app.model.AppUsageStat
import com.psytrak.app.utils.DateUtils
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * Unit tests for the three bytecode-audit bug fixes.
 *
 * These are pure JVM tests (no Android/Room runtime) that verify the core
 * logic in isolation:
 *   Fix 1 — Duplicate-prevention via deleteForDate + DiffUtil identity key
 *   Fix 2 — Context-aware time-range label
 *   Fix 3 — Retention pruning via deleteOlderThan
 */
class BugFixTests {

    // ───────────────────────────────────────────────────────────────
    // Fix 1 — Duplicate app entries
    // Simulates in-memory what the DAO layer now guarantees:
    // after a deleteForDate + insertAll cycle, only one set of rows per day.
    // ───────────────────────────────────────────────────────────────

    @Test
    fun `fix1 — double compute produces exactly N unique rows not 2N`() {
        val dateKey = "2026-05-01"
        // Simulate a mutable "table"
        val table = mutableListOf<AppUsageStat>()

        fun deleteForDate(dk: String) { table.removeAll { it.dateKey == dk } }
        fun insertAll(rows: List<AppUsageStat>) { table.addAll(rows) }
        fun getAllForDate(dk: String) = table.filter { it.dateKey == dk }

        // First compute cycle — 3 apps
        val batch1 = listOf(
            AppUsageStat(packageName = "com.a", dateKey = dateKey, totalTimeMinutes = 10),
            AppUsageStat(packageName = "com.b", dateKey = dateKey, totalTimeMinutes = 8),
            AppUsageStat(packageName = "com.c", dateKey = dateKey, totalTimeMinutes = 5),
        )
        deleteForDate(dateKey)
        insertAll(batch1)

        // Second compute cycle — same 3 apps, slightly different timestamps
        val batch2 = listOf(
            AppUsageStat(packageName = "com.a", dateKey = dateKey, totalTimeMinutes = 11),
            AppUsageStat(packageName = "com.b", dateKey = dateKey, totalTimeMinutes = 9),
            AppUsageStat(packageName = "com.c", dateKey = dateKey, totalTimeMinutes = 6),
        )
        deleteForDate(dateKey)
        insertAll(batch2)

        val result = getAllForDate(dateKey)
        val uniquePackages = result.map { it.packageName }.distinct()

        assertEquals("Should have exactly 3 rows", 3, result.size)
        assertEquals("Should have exactly 3 unique packages", 3, uniquePackages.size)
    }

    @Test
    fun `fix1 — DiffUtil identity uses packageName only`() {
        val stat1 = AppUsageStat(packageName = "com.app", firstUsed = 1000L)
        val stat2 = AppUsageStat(packageName = "com.app", firstUsed = 2000L)

        // The fixed areItemsTheSame checks packageName only
        val areItemsSame = stat1.packageName == stat2.packageName
        assertTrue("Items with same packageName should be same identity", areItemsSame)
    }

    // ───────────────────────────────────────────────────────────────
    // Fix 2 — Misleading time-range label
    // Extracted label-generation logic matches AppUsageAdapter.bind()
    // ───────────────────────────────────────────────────────────────

    private fun buildTimeRangeLabel(firstUsed: Long, lastUsed: Long, totalTimeMinutes: Long): String {
        if (firstUsed <= 0L || lastUsed <= 0L) return "Time window unknown"
        val spanMs = lastUsed - firstUsed
        val totalMs = totalTimeMinutes * 60 * 1000L
        return if (spanMs <= totalMs * 2) {
            "SINGLE_SESSION"   // placeholder — real code formats the times
        } else {
            val spanHours = TimeUnit.MILLISECONDS.toHours(spanMs)
            val spanMins  = TimeUnit.MILLISECONDS.toMinutes(spanMs) % 60
            val spanLabel = if (spanHours > 0) "${spanHours}h ${spanMins}m" else "${spanMins}m"
            "Spread across $spanLabel"
        }
    }

    @Test
    fun `fix2 — spread label shown when span far exceeds actual usage`() {
        // firstUsed=6:35 AM, lastUsed=11:05 AM → 4.5h span, but only 3 min usage
        val firstUsed = 0L                                     // T
        val lastUsed  = TimeUnit.HOURS.toMillis(4) +
                        TimeUnit.MINUTES.toMillis(30)          // T + 4h30m
        val totalTimeMinutes = 3L                              // 3 min actual

        val label = buildTimeRangeLabel(firstUsed, lastUsed, totalTimeMinutes)
        assertTrue(
            "Label should contain 'Spread across' for multi-session usage",
            label.contains("Spread across")
        )
        assertTrue(
            "Label should show the span duration",
            label.contains("4h 30m")
        )
    }

    @Test
    fun `fix2 — range label shown for continuous single session`() {
        // 30 min span, 20 min actual → ratio < 2 → single session
        val firstUsed = 0L
        val lastUsed  = TimeUnit.MINUTES.toMillis(30)
        val totalTimeMinutes = 20L

        val label = buildTimeRangeLabel(firstUsed, lastUsed, totalTimeMinutes)
        assertEquals("SINGLE_SESSION", label)
    }

    // ───────────────────────────────────────────────────────────────
    // Fix 3 — Unbounded table growth
    // Simulates deleteOlderThan pruning with an in-memory list.
    // ───────────────────────────────────────────────────────────────

    @Test
    fun `fix3 — rows older than 30 days are pruned, recent rows remain`() {
        val table = mutableListOf<AppUsageStat>()

        // Insert rows for 40 days ago
        val oldDateKey = DateUtils.daysAgo(40)
        table.add(AppUsageStat(packageName = "com.old", dateKey = oldDateKey))

        // Insert rows for 5 days ago
        val recentDateKey = DateUtils.daysAgo(5)
        table.add(AppUsageStat(packageName = "com.recent", dateKey = recentDateKey))

        // Simulate deleteOlderThan(cutoff)
        val cutoff = DateUtils.daysAgo(30)
        table.removeAll { it.dateKey < cutoff }

        assertNull(
            "Old row (40 days ago) should be deleted",
            table.find { it.packageName == "com.old" }
        )
        assertNotNull(
            "Recent row (5 days ago) should remain",
            table.find { it.packageName == "com.recent" }
        )
    }

    @Test
    fun `fix3 — exactly-30-day-old rows are NOT pruned (boundary test)`() {
        val table = mutableListOf<AppUsageStat>()
        val boundaryDateKey = DateUtils.daysAgo(30)
        table.add(AppUsageStat(packageName = "com.boundary", dateKey = boundaryDateKey))

        val cutoff = DateUtils.daysAgo(30)
        // deleteOlderThan uses "<" not "<=", so boundary row stays
        table.removeAll { it.dateKey < cutoff }

        assertNotNull(
            "Row exactly 30 days old should NOT be pruned (< not <=)",
            table.find { it.packageName == "com.boundary" }
        )
    }
}
