package com.example.soillab.hydrometer

import androidx.room.TypeConverter

class HydrometerTypeConverters {
    @TypeConverter
    fun fromHydrometerType(hydrometerType: HydrometerType?): String? {
        return hydrometerType?.name
    }

    @TypeConverter
    fun toHydrometerType(name: String?): HydrometerType? {
        return name?.let { HydrometerType.valueOf(it) }
    }
}