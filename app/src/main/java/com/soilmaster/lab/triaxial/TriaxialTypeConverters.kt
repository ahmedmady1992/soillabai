package com.soilmaster.lab.triaxial

import androidx.room.TypeConverter
import com.soilmaster.lab.data.FloatPair
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class TriaxialTypeConverters {
    @TypeConverter
    fun fromFloatPairList(value: List<FloatPair>): String {
        return Json.encodeToString(value)
    }

    @TypeConverter
    fun toFloatPairList(value: String): List<FloatPair> {
        return Json.decodeFromString(value)
    }
}
