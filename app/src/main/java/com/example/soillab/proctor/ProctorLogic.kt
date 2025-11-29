package com.example.soillab.proctor

import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.pow
import kotlin.random.Random
import java.util.UUID

object ProctorCalculator {
    // حساب منحنى بروكتور (MDD و OMC)
    fun calculate(
        points: List<ProctorDataPoint>,
        test: ProctorTest
    ): ProctorResult? {
        if (points.size < 3) return null // نحتاج 3 نقاط على الأقل

        val validPoints = points.filter { it.dryDensity > 0 && it.moistureContent > 0 }
        if (validPoints.size < 3) return null

        // تحويل إلى FloatPair للحسابات
        val floatPoints = validPoints.map { FloatPair(it.moistureContent.toFloat(), it.dryDensity.toFloat()) }

        // 1. إيجاد أعلى نقطة (MDD و OMC التقريبية)
        val peakPoint = floatPoints.maxByOrNull { it.dd } ?: return null
        val mdd = peakPoint.dd
        val omc = peakPoint.mc

        // 2. إنشاء نقاط المنحنى (يمكن استخدام انحدار متعدد الحدود، لكن للتبسيط سنستخدم النقاط نفسها)
        val fittedCurve = floatPoints.sortedBy { it.mc }

        // 3. إنشاء منحنى التشبع (ZAV)
        val gs = test.specificGravity.toDoubleOrNull() ?: 2.70 // Using test.specificGravity
        // γ_zav = (Gs * γw) / (1 + (w * Gs))
        val gammaW = 1.0 // (g/cm³ or t/m³) // 🟢 (تعديل)
        val zavCurve = mutableListOf<FloatPair>()
        // بدءًا من 0% رطوبة إلى OMC + 10%
        for (w_percent in 0.. (omc.toInt() + 10)) {
            val w_decimal = w_percent / 100.0
            val zav_density = (gs * gammaW) / (1 + (w_decimal * gs)) // 🟢 (تعديل)
            zavCurve.add(FloatPair(w_percent.toFloat(), zav_density.toFloat()))
        }

        val ninetyFiveMDD = mdd * 0.95f
        val compactionBand = getMoistureRangeForCompaction(fittedCurve, ninetyFiveMDD)
        // 🟢 (تصحيح) خطأ Type Mismatch
        val predictedCbr = (80.0f / ((omc * 0.5f).pow(0.8f))).toFloat() // تقدير تقريبي لـ CBR من OMC

        return ProctorResult(
            maxDryDensity = mdd,
            optimumMoistureContent = omc,
            fittedCurvePoints = fittedCurve,
            zavCurvePoints = zavCurve,
            ninetyFivePercentMDD = ninetyFiveMDD,
            achievableDryDensity = mdd * 0.98f, // 98%
            compactionBand = compactionBand,
            predictedSoakedCBR = predictedCbr.coerceIn(2f, 40f),
            swellPotential = if (omc > 20) SwellPotential.MEDIUM else SwellPotential.LOW,
            testId = test.testId // Add testId to ProctorResult constructor
        )
    }

    // استيفاء الكثافة عند رطوبة معينة
    fun getDensityAtMoisture(curvePoints: List<FloatPair>, moisture: Double): Double? {
        val points = curvePoints.sortedBy { it.mc }
        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i+1]
            if (moisture >= p1.mc && moisture <= p2.mc) {
                // استيفاء خطي
                val t = (moisture - p1.mc) / (p2.mc - p1.mc)
                return p1.dd + t * (p2.dd - p1.dd)
            }
        }
        return null
    }

    // إيجاد نطاق الرطوبة لنسبة دمك معينة
    // (تعديل) إرجاع MoistureRange?
    fun getMoistureRangeForCompaction(
        curvePoints: List<FloatPair>,
        targetDensity: Float
    ): MoistureRange? {
        val points = curvePoints.sortedBy { it.mc }
        val intersections = mutableListOf<Float>()

        // البحث عن التقاطعات مع الخط الأفقي
        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]

            // إذا كان الخط الأفقي يقطع هذا المقطع
            if ((p1.dd <= targetDensity && p2.dd > targetDensity) || (p1.dd >= targetDensity && p2.dd < targetDensity)) {
                // حساب نقطة التقاطع (استيفاء خطي عكسي)
                val t = (targetDensity - p1.dd) / (p2.dd - p1.dd)
                val intersectionMc = p1.mc + t * (p2.mc - p1.mc)
                intersections.add(intersectionMc)
            }
        }

        return if (intersections.size >= 2) {
            MoistureRange(intersections.minOrNull()!!, intersections.maxOrNull()!!)
        } else {
            null
        }
    }
}

// إنشاء بيانات مثال لاختبار بروكتور
object ProctorExampleDataGenerator {
    // ملفات تعريف بروكتور
    private enum class ProctorProfile(
        val type: ProctorTestType,
        val mdd: Double, // t/m³
        val omc: Double, // %
        val descriptionResId: Int
    ) {
        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        SAND_SP(ProctorTestType.MODIFIED, 2.15, 8.5, R.string.example_proctor_sp),
        CLAY_CL(ProctorTestType.STANDARD, 1.80, 15.0, R.string.example_proctor_cl),
        WELL_GRADED_GW(ProctorTestType.MODIFIED, 2.25, 7.0, R.string.example_proctor_gw)
    }

    fun generate(): ExampleProctorData {
        val profile = ProctorProfile.values().random()
        val points = mutableListOf<ProctorDataPoint>()
        val testId = UUID.randomUUID().toString() // Generate testId here

        // إنشاء نقاط حول OMC
        val moisturePoints = listOf(
            profile.omc - 4.0,
            profile.omc - 2.0,
            profile.omc,
            profile.omc + 2.0,
            profile.omc + 4.0
        )

        // محاكاة منحنى مكافئ (parabolic curve)
        val sharpness = 0.02 + Random.nextDouble(0.0, 0.01) // مدى حدة المنحنى

        moisturePoints.forEach { mc ->
            val deviation = mc - profile.omc
            val dryDensity = profile.mdd - sharpness * deviation.pow(2)
            // إضافة تشويش
            val noisyDD = dryDensity + Random.nextDouble(-0.015, 0.015)
            val noisyMC = mc + Random.nextDouble(-0.2, 0.2)

            // حساب الكثافة الرطبة
            val wetDensity = noisyDD * (1 + noisyMC / 100.0)

            points.add(
                ProctorDataPoint(
                    moistureContent = noisyMC,
                    wetDensity = wetDensity,
                    dryDensity = noisyDD
                )
            )
        }

        return ExampleProctorData(
            test = ProctorTest(
                testId = testId, // Use generated testId
                boreholeId = UUID.randomUUID().toString(), // Placeholder for example
                testType = profile.type,
                moldWeight = "4340", // g
                moldVolume = if (profile.type == ProctorTestType.STANDARD) "944" else "2124", // cm³
                specificGravity = "2.68"
            ),
            points = points.mapIndexed { index, point -> point.toEntity(testId, index + 1) }, // Use mapIndexed and new toEntity
            descriptionResId = profile.descriptionResId
        )
    }
}