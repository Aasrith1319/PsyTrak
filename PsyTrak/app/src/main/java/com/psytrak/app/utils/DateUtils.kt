package com.psytrak.app.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    private val sdf = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val displaySdf = ThreadLocal.withInitial {
        SimpleDateFormat("MMM dd", Locale.getDefault())
    }
    private val fullDisplaySdf = ThreadLocal.withInitial {
        SimpleDateFormat("EEEE, MMM dd yyyy", Locale.getDefault())
    }

    fun today(): String = sdf.get()!!.format(Date())

    fun dateKeyOf(date: Date): String = sdf.get()!!.format(date)

    fun displayDate(dateKey: String): String {
        return try {
            displaySdf.get()!!.format(sdf.get()!!.parse(dateKey) ?: Date())
        } catch (e: Exception) {
            dateKey
        }
    }

    fun fullDisplayDate(dateKey: String): String {
        return try {
            fullDisplaySdf.get()!!.format(sdf.get()!!.parse(dateKey) ?: Date())
        } catch (e: Exception) {
            dateKey
        }
    }

    fun daysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return sdf.get()!!.format(cal.time)
    }

    fun last7Days(): List<String> = (6 downTo 0).map { daysAgo(it) }

    fun formatMinutes(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}

