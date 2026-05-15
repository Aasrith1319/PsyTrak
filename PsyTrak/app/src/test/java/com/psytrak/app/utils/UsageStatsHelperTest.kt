package com.psytrak.app.utils

import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Method

/**
 * Unit tests for Fix 2 — app categorization improvements.
 *
 * Since [UsageStatsHelper.categorize] requires an Android [PackageManager],
 * these tests exercise the private [fallbackCategorize] function via reflection
 * to verify the expanded package sets without needing an Android context or
 * mocking framework.
 */
class UsageStatsHelperTest {

    /**
     * Access the private fallbackCategorize method via reflection for testing.
     */
    private fun callFallbackCategorize(packageName: String): String {
        val method: Method = UsageStatsHelper::class.java
            .getDeclaredMethod("fallbackCategorize", String::class.java)
        method.isAccessible = true
        val result = method.invoke(UsageStatsHelper, packageName)
        return result.toString()
    }

    // ─── Existing packages still categorized correctly ───────

    @Test
    fun `instagram is categorized as SOCIAL_MEDIA`() {
        assertEquals("SOCIAL_MEDIA", callFallbackCategorize("com.instagram.android"))
    }

    @Test
    fun `youtube is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("com.google.android.youtube"))
    }

    @Test
    fun `google docs is categorized as PRODUCTIVITY`() {
        assertEquals("PRODUCTIVITY", callFallbackCategorize("com.google.android.apps.docs"))
    }

    @Test
    fun `whatsapp is categorized as COMMUNICATION`() {
        assertEquals("COMMUNICATION", callFallbackCategorize("com.whatsapp"))
    }

    @Test
    fun `unknown package returns OTHER`() {
        assertEquals("OTHER", callFallbackCategorize("com.example.unknown"))
    }

    // ─── NEW expanded social media packages ──────────────────

    @Test
    fun `Threads is categorized as SOCIAL_MEDIA`() {
        assertEquals("SOCIAL_MEDIA", callFallbackCategorize("com.instagram.barcelona"))
    }

    @Test
    fun `BeReal is categorized as SOCIAL_MEDIA`() {
        assertEquals("SOCIAL_MEDIA", callFallbackCategorize("com.bereal.ft"))
    }

    @Test
    fun `ShareChat is categorized as SOCIAL_MEDIA`() {
        assertEquals("SOCIAL_MEDIA", callFallbackCategorize("com.sharechat.app"))
    }

    @Test
    fun `Moj is categorized as SOCIAL_MEDIA`() {
        assertEquals("SOCIAL_MEDIA", callFallbackCategorize("com.moj.app"))
    }

    @Test
    fun `Josh is categorized as SOCIAL_MEDIA`() {
        assertEquals("SOCIAL_MEDIA", callFallbackCategorize("in.mohalla.video"))
    }

    // ─── NEW expanded entertainment packages ─────────────────

    @Test
    fun `YouTube Music is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("com.google.android.apps.youtube.music"))
    }

    @Test
    fun `JioCinema is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("com.jio.media.ondemand"))
    }

    @Test
    fun `SonyLIV is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("com.sonyliv"))
    }

    @Test
    fun `Zee5 is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("com.zee5.android"))
    }

    @Test
    fun `MX Player is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("com.mx.player"))
    }

    @Test
    fun `VLC is categorized as ENTERTAINMENT`() {
        assertEquals("ENTERTAINMENT", callFallbackCategorize("org.videolan.vlc"))
    }
}
