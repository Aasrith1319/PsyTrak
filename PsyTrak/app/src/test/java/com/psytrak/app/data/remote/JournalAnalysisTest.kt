package com.psytrak.app.data.remote

import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for Fix 4 — JournalAnalysis sentimentScore field.
 *
 * Verifies that the data class correctly stores the sentiment score and
 * that the default value is backward-compatible.
 */
class JournalAnalysisTest {

    @Test
    fun `JournalAnalysis stores sentimentScore when provided`() {
        val analysis = JournalAnalysis("NEGATIVE", "Take care.", 2)
        assertEquals(2, analysis.sentimentScore)
        assertEquals("NEGATIVE", analysis.sentiment)
        assertEquals("Take care.", analysis.reply)
    }

    @Test
    fun `JournalAnalysis defaults sentimentScore to 1 when not provided`() {
        // This tests backward compatibility — old code that constructs
        // JournalAnalysis with only 2 args should still compile and default to 1.
        val analysis = JournalAnalysis("NEUTRAL", "Keep going.")
        assertEquals(1, analysis.sentimentScore)
    }

    @Test
    fun `highly negative sentimentScore is 3`() {
        val analysis = JournalAnalysis("NEGATIVE", "I'm here for you.", 3)
        assertEquals(3, analysis.sentimentScore)
    }

    @Test
    fun `positive sentimentScore is 0`() {
        val analysis = JournalAnalysis("POSITIVE", "Great to hear!", 0)
        assertEquals(0, analysis.sentimentScore)
    }

    @Test
    fun `mapSentimentLabelToScore returns correct values`() {
        // Test the private mapping function via reflection
        val method = AiService::class.java
            .getDeclaredMethod("mapSentimentLabelToScore", String::class.java)
        method.isAccessible = true

        assertEquals(0, method.invoke(AiService, "POSITIVE"))
        assertEquals(1, method.invoke(AiService, "NEUTRAL"))
        assertEquals(2, method.invoke(AiService, "NEGATIVE"))
        assertEquals(1, method.invoke(AiService, "UNKNOWN"))
    }
}
