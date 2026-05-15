package com.psytrak.app.utils

import android.app.AppOpsManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.psytrak.app.model.AppCategory
import com.psytrak.app.model.AppSession
import com.psytrak.app.model.AppUsageStat
import com.psytrak.app.model.DailyUsageSummary
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

object UsageStatsHelper {

    private val socialMediaPackages = setOf(
        "com.instagram.android", "com.facebook.katana", "com.twitter.android",
        "com.snapchat.android", "com.zhiliaoapp.musically", "com.reddit.frontpage",
        "com.pinterest", "com.linkedin.android",
        // Expanded coverage
        "com.instagram.barcelona",                   // Threads
        "com.bereal.ft",                              // BeReal
        "com.sharechat.app",                          // ShareChat
        "com.moj.app",                                // Moj
        "in.mohalla.video"                            // Josh
    )

    private val communicationPackages = setOf(
        "com.whatsapp", "org.telegram.messenger", "com.facebook.orca", "com.viber.voip",
        "com.google.android.apps.messaging", "com.google.android.gm"
    )

    private val entertainmentPackages = setOf(
        "com.google.android.youtube", "com.netflix.mediaclient", "com.amazon.avod.thirdpartyclient",
        "com.spotify.music", "com.disney.disneyplus", "tv.twitch.android.app", "com.hulu.plus",
        // Expanded coverage
        "com.google.android.apps.youtube.music",     // YouTube Music
        "com.jio.media.ondemand",                     // JioCinema
        "com.sonyliv",                                // SonyLIV
        "com.zee5.android",                           // Zee5
        "com.mx.player",                              // MX Player
        "org.videolan.vlc"                            // VLC
    )

    private val productivityPackages = setOf(
        "com.google.android.apps.docs", "com.google.android.apps.sheets",
        "com.microsoft.office.word", "com.microsoft.office.excel",
        "com.notion.id", "com.todoist", "com.evernote", "com.slack"
    )

    fun hasUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getDailyUsageSummary(context: Context, dateKey: String): DailyUsageSummary {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val targetDate = sdf.parse(dateKey) ?: Date()
        cal.time = targetDate
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val startTime = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        val endTime = cal.timeInMillis

        // 1. Precise Timeline and Aggregation using queryEvents
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = android.app.usage.UsageEvents.Event()
        
        val activeSessions = mutableMapOf<String, Long>()
        val appUsageMap = mutableMapOf<String, Long>() // packageName -> total foreground ms
        val appFirstUsed = mutableMapOf<String, Long>()
        val appLastUsed = mutableMapOf<String, Long>()
        val sessionList = mutableListOf<AppSession>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName
            val time = event.timeStamp
            
            if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) {
                activeSessions[pkg] = time
                if (!appFirstUsed.containsKey(pkg)) {
                    appFirstUsed[pkg] = time
                }
                appLastUsed[pkg] = time
            } else if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED || 
                       event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED) {
                val start = activeSessions.remove(pkg)
                if (start != null) {
                    val duration = time - start
                    if (duration > 0) {
                        appUsageMap[pkg] = (appUsageMap[pkg] ?: 0L) + duration
                        appLastUsed[pkg] = time
                        if (!appFirstUsed.containsKey(pkg)) {
                            appFirstUsed[pkg] = start
                        }
                        val durMins = duration / 60_000L
                        if (durMins >= 1) {
                            sessionList.add(
                                AppSession(
                                    packageName = pkg,
                                    appName = "",  // resolved below
                                    category = AppCategory.OTHER,  // resolved below
                                    sessionStart = start,
                                    sessionEnd = time,
                                    durationMinutes = durMins,
                                    dateKey = dateKey
                                )
                            )
                        }
                    }
                }
            }
        }

        // Add currently active sessions (up to now or endTime)
        val capTime = kotlin.math.min(System.currentTimeMillis(), endTime)
        for ((pkg, start) in activeSessions) {
            val duration = capTime - start
            if (duration > 0) {
                appUsageMap[pkg] = (appUsageMap[pkg] ?: 0L) + duration
                appLastUsed[pkg] = capTime
                val durMins = duration / 60_000L
                if (durMins >= 1) {
                    sessionList.add(
                        AppSession(
                            packageName = pkg,
                            appName = "",  // resolved below
                            category = AppCategory.OTHER,  // resolved below
                            sessionStart = start,
                            sessionEnd = capTime,
                            durationMinutes = durMins,
                            dateKey = dateKey
                        )
                    )
                }
            }
        }

        var socialMedia = 0L
        var entertainment = 0L
        var productivity = 0L
        var communication = 0L
        var totalScreenTime = 0L

        val topApps = mutableListOf<AppUsageStat>()
        val pm = context.packageManager
        val appNameCache = mutableMapOf<String, String>()

        appUsageMap.forEach { (pkg, durationMs) ->
            val minutes = durationMs / 60_000
            if (minutes > 0) {
                // Filter out system apps/services by checking if they have a launch intent
                val launchIntent = pm.getLaunchIntentForPackage(pkg)
                if (launchIntent != null || categorize(pkg, pm) != AppCategory.OTHER) {
                    totalScreenTime += minutes
                    val category = categorize(pkg, pm)
                    when (category) {
                        AppCategory.SOCIAL_MEDIA -> socialMedia += minutes
                        AppCategory.ENTERTAINMENT -> entertainment += minutes
                        AppCategory.PRODUCTIVITY -> productivity += minutes
                        AppCategory.COMMUNICATION -> communication += minutes
                        else -> {}
                    }

                    val appName = appNameCache.getOrPut(pkg) {
                        try {
                            val info = pm.getApplicationInfo(pkg, 0)
                            pm.getApplicationLabel(info).toString()
                        } catch (e: Exception) {
                            pkg.substringAfterLast(".")
                        }
                    }

                    topApps.add(
                        AppUsageStat(
                            packageName = pkg,
                            appName = appName,
                            totalTimeMinutes = minutes,
                            launchCount = 0,
                            categoryName = category.name,
                            firstUsed = appFirstUsed[pkg] ?: 0L,
                            lastUsed = appLastUsed[pkg] ?: 0L,
                            dateKey = dateKey
                        )
                    )
                }
            }
        }

        val finalTimeline = topApps.sortedByDescending { it.totalTimeMinutes }.take(30)

        val lateNight = getLateNightUsage(context, dateKey)

        val otherApps = max(0L, totalScreenTime - (socialMedia + entertainment + productivity + communication))

        // Resolve appName and category for each session using the cache
        val resolvedSessions = sessionList.map { session ->
            val name = appNameCache.getOrPut(session.packageName) {
                try {
                    val info = pm.getApplicationInfo(session.packageName, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (e: Exception) {
                    session.packageName.substringAfterLast(".")
                }
            }
            session.copy(
                appName = name,
                category = categorize(session.packageName, pm)
            )
        }.sortedBy { it.sessionStart }

        return DailyUsageSummary(
            dateKey = dateKey,
            totalScreenTimeMinutes = totalScreenTime,
            socialMediaMinutes = socialMedia,
            entertainmentMinutes = entertainment,
            productivityMinutes = productivity,
            communicationMinutes = communication,
            otherAppsMinutes = otherApps,
            lateNightActivityMinutes = lateNight,
            unlockCount = 0,
            topApps = finalTimeline,
            sessions = resolvedSessions
        )
    }

    private fun getLateNightUsage(context: Context, dateKey: String): Long {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val targetDate = sdf.parse(dateKey) ?: Date()
        cal.time = targetDate

        // Window: 11 PM the night BEFORE the target date → 5 AM on the target date
        cal.add(Calendar.DAY_OF_YEAR, -1)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val startTime = cal.timeInMillis

        cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 5)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val endTime = cal.timeInMillis

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        // Use events for precise time-windowed measurement
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = android.app.usage.UsageEvents.Event()
        val activeSessions = mutableMapOf<String, Long>()
        var totalLateNightMs = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName

            if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) {
                if (!activeSessions.containsKey(pkg)) {
                    activeSessions[pkg] = event.timeStamp
                }
            } else if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED ||
                       event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED) {
                val start = activeSessions.remove(pkg)
                if (start != null) {
                    val duration = event.timeStamp - start
                    if (duration > 0) {
                        totalLateNightMs += duration
                    }
                }
            }
        }
        
        // Add currently active sessions (up to now or endTime)
        val capTime = kotlin.math.min(System.currentTimeMillis(), endTime)
        for ((pkg, start) in activeSessions) {
            val duration = capTime - start
            if (duration > 0) {
                totalLateNightMs += duration
            }
        }

        return totalLateNightMs / 60_000
    }

    /**
     * Categorizes an app by its package name using the system's
     * [ApplicationInfo.category] (API 26+) as the primary signal. Falls back
     * to [fallbackCategorize] for apps that return [ApplicationInfo.CATEGORY_UNDEFINED]
     * or when [PackageManager] cannot resolve the package.
     *
     * @param packageName The fully qualified package name of the app.
     * @param pm The [PackageManager] instance used to look up app metadata.
     * @return The resolved [AppCategory].
     */
    fun categorize(packageName: String, pm: PackageManager): AppCategory {
        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            when (info.category) {
                ApplicationInfo.CATEGORY_SOCIAL       -> AppCategory.SOCIAL_MEDIA
                ApplicationInfo.CATEGORY_VIDEO        -> AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_AUDIO        -> AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_GAME         -> AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_NEWS         -> AppCategory.SOCIAL_MEDIA
                else                                  -> fallbackCategorize(packageName)
            }
        } catch (e: Exception) {
            fallbackCategorize(packageName)
        }
    }

    /**
     * Fallback categorization using hardcoded package-name sets. Used when
     * the system's [ApplicationInfo.category] returns CATEGORY_UNDEFINED or
     * when the package cannot be resolved by [PackageManager].
     *
     * @param packageName The fully qualified package name of the app.
     * @return The resolved [AppCategory], or [AppCategory.OTHER] if unrecognised.
     */
    private fun fallbackCategorize(packageName: String): AppCategory = when {
        socialMediaPackages.contains(packageName) -> AppCategory.SOCIAL_MEDIA
        entertainmentPackages.contains(packageName) -> AppCategory.ENTERTAINMENT
        productivityPackages.contains(packageName) -> AppCategory.PRODUCTIVITY
        communicationPackages.contains(packageName) -> AppCategory.COMMUNICATION
        else -> AppCategory.OTHER
    }
}
