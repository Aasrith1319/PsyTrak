package com.psytrak.app.data

import com.psytrak.app.model.AppCategory
import com.psytrak.app.model.AppSession
import org.junit.Assert.*
import org.junit.Test
import java.util.*

/**
 * Unit test for session timeline logic.
 *
 * Simulates the event-processing logic from UsageStatsHelper using pure
 * in-memory data (no Android runtime) to verify that individual sessions
 * are correctly produced alongside aggregated totals.
 */
class SessionTimelineTest {

    // Simulates the session-building logic extracted from UsageStatsHelper
    private data class SimEvent(val pkg: String, val type: Int, val time: Long)

    private fun buildSessions(events: List<SimEvent>, dateKey: String): Pair<List<AppSession>, Map<String, Long>> {
        val activeSessions = mutableMapOf<String, Long>()
        val appUsageMap = mutableMapOf<String, Long>()
        val sessionList = mutableListOf<AppSession>()

        for (e in events) {
            when (e.type) {
                TYPE_RESUMED -> {
                    activeSessions[e.pkg] = e.time
                }
                TYPE_PAUSED -> {
                    val start = activeSessions.remove(e.pkg) ?: continue
                    val duration = e.time - start
                    if (duration > 0) {
                        appUsageMap[e.pkg] = (appUsageMap[e.pkg] ?: 0L) + duration
                        val durMins = duration / 60_000L
                        if (durMins >= 1) {
                            sessionList.add(
                                AppSession(
                                    packageName = e.pkg,
                                    appName = e.pkg.substringAfterLast("."),
                                    category = AppCategory.OTHER,
                                    sessionStart = start,
                                    sessionEnd = e.time,
                                    durationMinutes = durMins,
                                    dateKey = dateKey
                                )
                            )
                        }
                    }
                }
            }
        }

        sessionList.sortBy { it.sessionStart }
        // Convert appUsageMap to minutes
        val totals = appUsageMap.mapValues { it.value / 60_000L }
        return sessionList to totals
    }

    @Test
    fun `timeline produces 3 sessions in chronological order`() {
        val dateKey = "2026-05-01"

        // 6 PM, 7 PM, 8 PM, 9 PM as epoch millis
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        cal.set(Calendar.HOUR_OF_DAY, 18); val t6pm = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 19); val t7pm = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 20); val t8pm = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 21); val t9pm = cal.timeInMillis

        val events = listOf(
            SimEvent("com.instagram.android", TYPE_RESUMED, t6pm),
            SimEvent("com.instagram.android", TYPE_PAUSED,  t7pm),
            SimEvent("com.anthropic.claude",  TYPE_RESUMED, t7pm),
            SimEvent("com.anthropic.claude",  TYPE_PAUSED,  t8pm),
            SimEvent("com.instagram.android", TYPE_RESUMED, t8pm),
            SimEvent("com.instagram.android", TYPE_PAUSED,  t9pm),
        )

        val (sessions, totals) = buildSessions(events, dateKey)

        // 1. Exactly 3 sessions
        assertEquals("Should have 3 sessions", 3, sessions.size)

        // 2. First session is Instagram at 6 PM
        assertEquals("com.instagram.android", sessions[0].packageName)
        assertEquals(t6pm, sessions[0].sessionStart)
        assertEquals(t7pm, sessions[0].sessionEnd)
        assertEquals(60L, sessions[0].durationMinutes)

        // 3. Second session is Claude at 7 PM
        assertEquals("com.anthropic.claude", sessions[1].packageName)
        assertEquals(t7pm, sessions[1].sessionStart)
        assertEquals(t8pm, sessions[1].sessionEnd)

        // 4. Third session is Instagram at 8 PM
        assertEquals("com.instagram.android", sessions[2].packageName)
        assertEquals(t8pm, sessions[2].sessionStart)
        assertEquals(t9pm, sessions[2].sessionEnd)

        // 5. Sessions are sorted ascending by sessionStart
        for (i in 0 until sessions.size - 1) {
            assertTrue(
                "Sessions must be in ascending order",
                sessions[i].sessionStart <= sessions[i + 1].sessionStart
            )
        }

        // 6. Aggregated total for Instagram = 120 min (2h)
        assertEquals("Instagram aggregated total should be 120 min", 120L, totals["com.instagram.android"])

        // 7. Aggregated total for Claude = 60 min (1h)
        assertEquals("Claude aggregated total should be 60 min", 60L, totals["com.anthropic.claude"])
    }

    @Test
    fun `sessions shorter than 1 minute are filtered out`() {
        val dateKey = "2026-05-01"
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val t1 = cal.timeInMillis
        val t2 = t1 + 30_000L  // 30 seconds later

        val events = listOf(
            SimEvent("com.short.app", TYPE_RESUMED, t1),
            SimEvent("com.short.app", TYPE_PAUSED,  t2),
        )

        val (sessions, _) = buildSessions(events, dateKey)
        assertTrue("Sessions < 1 minute should be filtered", sessions.isEmpty())
    }

    companion object {
        private const val TYPE_RESUMED = 1
        private const val TYPE_PAUSED = 2
    }
}
