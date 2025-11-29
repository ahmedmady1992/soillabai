package com.example.soillab.proctor

import androidx.room.TypeConverter
import com.example.soillab.data.FloatPair
import com.example.soillab.data.MoistureRange
import com.example.soillab.data.SwellPotential
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProctorTypeConverters {
    @TypeConverter
    fun fromProctorResult(result: ProctorResult?): String? {
        return result?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    fun toProctorResult(json: String?): ProctorResult? {
        return json?.let { Json.decodeFromString<ProctorResult>(it) }
    }

    @TypeConverter
    fun fromSwellPotential(value: SwellPotential?): String? {
        return value?.name
    }

    @TypeConverter
    fun toSwellPotential(value: String?): SwellPotential? {
        return value?.let { SwellPotential.valueOf(it) }
    }

    @TypeConverter
    fun fromFloatPairList(floatPairList: List<FloatPair>?): String? {
        return floatPairList?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    fun toFloatPairList(floatPairListString: String?): List<FloatPair>? {
        return floatPairListString?.let { Json.decodeFromString<List<FloatPair>>(it) }
    }

    @TypeConverter
    fun fromProctorTestType(testType: ProctorTestType?): String? {
        return testType?.name
    }

    @TypeConverter
    fun toProctorTestType(name: String?): ProctorTestType? {
        return name?.let { ProctorTestType.valueOf(it) }
    }

    @TypeConverter
    fun fromMoistureRange(moistureRange: MoistureRange?): String? {
        return moistureRange?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    fun toMoistureRange(moistureRangeString: String?): MoistureRange? {
        return moistureRangeString?.let { Json.decodeFromString<MoistureRange>(it) }
    }
}