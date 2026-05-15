package com.psytrak.app.data.local

import androidx.room.TypeConverter
import com.psytrak.app.model.AppCategory

class RoomTypeConverters {

    @TypeConverter
    fun fromAppCategory(value: AppCategory): String = value.name

    @TypeConverter
    fun toAppCategory(value: String): AppCategory =
        try { AppCategory.valueOf(value) } catch (e: Exception) { AppCategory.OTHER }
}
