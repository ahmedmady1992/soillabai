package com.example.soillab.aggquality

import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.aggregate.UnitWeightResult
import com.example.soillab.data.*
import java.util.Locale
import kotlin.collections.map
import kotlin.random.Random

object AggregateQualityCalculator {
    // حساب نتائج اختبار لوس أنجلوس للتآكل (ASTM C131 / C535)
    fun calculateLAAbrasion(data: LAAbrasionData): LAAbrasionResult? {
        val initial = data.initialWeight.toDoubleOrNull()
        val final = data.finalWeight.toDoubleOrNull()
        if (initial == null || final == null || initial <= 0 || final > initial) return null

        val loss = initial - final
        val percentLoss = (loss / initial) * 100.0
        
        val limit = data.specLimit.toDoubleOrNull()
        val isPassing = if (limit != null) percentLoss <= limit else false
        
        return LAAbrasionResult(loss, percentLoss, isPassing)
    }

    // حساب شكل الحبيبات (ASTM D4791)
    fun calculateParticleShape(data: ParticleShapeData): ParticleShapeResult? {
        val initial = data.initialWeight.toDoubleOrNull()
        val exceeding = data.weightExceedingRatio.toDoubleOrNull()
        if (initial == null || exceeding == null || initial <= 0 || exceeding < 0) return null

        val percent = (exceeding / initial) * 100.0
        return ParticleShapeResult(percent)
    }

    // حساب اختبار الأصالة (AASHTO T 104)
    fun calculateSoundness(data: SoundnessData): SoundnessTestResult? {
        val individualLosses = mutableListOf<Double>()
        var totalWeightedLoss = 0.0
        var totalInitialWeight = 0.0

        data.fractions.forEach {
            val initial = it.initialWeight.toDoubleOrNull()
            val final = it.finalWeight.toDoubleOrNull()

            if (initial != null && final != null && initial > 0) {
                val loss = ((initial - final) / initial) * 100.0
                individualLosses.add(loss)
                // (من المفترض أن يتم تطبيق أوزان نسبية هنا، لكن للتبسيط سنستخدم المتوسط الموزون بالكتلة)
                totalWeightedLoss += (initial - final)
                totalInitialWeight += initial
            } else {
                individualLosses.add(0.0) // إضافة صفر إذا كانت البيانات غير صالحة
            }
        }

        if (totalInitialWeight == 0.0) return null

        val finalWeightedLoss = totalWeightedLoss / totalInitialWeight
        return SoundnessTestResult(
            weightedAverageLoss = finalWeightedLoss * 100.0 // كنسبة مئوية
        )
    }

    // حساب الكتل الطينية (ASTM C 142)
    fun calculateClayLumps(data: ClayLumpsData): ClayLumpsResult? {
        val initial = data.initialWeight.toDoubleOrNull()
        val final = data.finalWeight.toDoubleOrNull()
        if (initial == null || final == null || initial <= 0 || final > initial) return null

        val loss = initial - final
        val percentLoss = (loss / initial) * 100.0
        return ClayLumpsResult(loss, percentLoss)
    }

    // حساب المكافئ الرملي (ASTM D 2419)
    fun calculateSandEquivalent(data: SandEquivalentData): SandEquivalentResult? {
        if (data.readings.isEmpty()) return null

        val results = data.readings.mapNotNull {
            val clay = it.clayReading.toDoubleOrNull()
            val sand = it.sandReading.toDoubleOrNull()
            if (clay != null && sand != null && sand > 0) {
                (sand / clay) * 100.0
            } else {
                null
            }
        }
        if (results.isEmpty()) return null

        val average = results.average()
        return SandEquivalentResult(
            averageResult = average
        )
    }

    /**
     * ASTM C29 - Unit Weight (Bulk Density) and Voids
     * Enhanced for Multi-trial Workflow (Calibration & Determination)
     */
    fun calculateUnitWeight(test: UnitWeightTest): UnitWeightResult? {
        // 1. Water Density Lookup (kg/m3) per ASTM C29
        fun getWaterDensity(temp: Double): Double {
            return when {
                temp < 15.5 -> 999.1
                temp < 18.5 -> 998.6
                temp < 21.5 -> 998.0
                temp < 24.5 -> 997.3
                temp < 27.5 -> 996.5
                else -> 995.7
            }
        }

        // 2. Calibration of Measure (Volume Calculation)
        val volumes = test.calibrationTrials.mapNotNull { trial ->
            val mw = trial.massMeasureAndWater.toDoubleOrNull() ?: return@mapNotNull null
            val m = trial.massEmptyMeasure.toDoubleOrNull() ?: return@mapNotNull null
            val rho = getWaterDensity(trial.testTemperature)
            if (rho <= 0 || mw <= m) return@mapNotNull null
            (mw - m) / rho / 1000.0 // Convert g to kg, result in m3
        }
        val avgVolume = if (volumes.isNotEmpty()) volumes.average() else 0.0
        if (avgVolume <= 0) return null

        // 3. Unit Mass Determination (Determination Section)
        val unitWeights = test.massTrials.mapNotNull { trial ->
            val ms = trial.massMeasureAndSample.toDoubleOrNull() ?: return@mapNotNull null
            val m = trial.massEmptyMeasure.toDoubleOrNull() ?: return@mapNotNull null
            if (ms <= m) return@mapNotNull null
            (ms - m) / 1000.0 / avgVolume // kg / m3
        }
        
        if (unitWeights.isEmpty()) return null
        val avgUnitWeight = unitWeights.average()

        // 4. Void Content Calculation
        val gs = test.bulkSpecificGravity.toDoubleOrNull()
        var voids: Double? = null
        if (gs != null && gs > 0) {
            // Voids (%) = 100 * ((Gs * 997.0) - UnitMass) / (Gs * 997.0)
            voids = 100.0 * ((gs * 997.0) - avgUnitWeight) / (gs * 997.0)
        }

        return UnitWeightResult(
            unitWeight = avgUnitWeight,
            voidsPercent = voids,
            measureVolume = avgVolume
        )
    }
}

// --- مولدات بيانات أمثلة لاختبارات جودة الركام ---
object LAAbrasionExampleDataGenerator {
    fun generate(): ExampleLAAbrasionData {
        val initial = 5000.0
        val loss = Random.nextDouble(1000.0, 2000.0) // (20-40% loss)
        val final = initial - loss
        return ExampleLAAbrasionData(
            LAAbrasionData(
                grading = "A",
                initialWeight = String.format(Locale.US, "%.1f", initial),
                finalWeight = String.format(Locale.US, "%.1f", final),
                specLimit = "40.0"
            ),
            0 // R.string.example_la_abrasion 🟢 (تصحيح) -> لا يزال 0، سأضيفه
        )
    }
}

object ParticleShapeExampleDataGenerator {
    fun generate(): ExampleParticleShapeData {
        val initial = 2500.0
        val exceeding = Random.nextDouble(100.0, 300.0) // (4-12%)
        return ExampleParticleShapeData(
            ParticleShapeData(
                initialWeight = String.format(Locale.US, "%.1f", initial),
                ratio = "3:1",
                particleType = ParticleShapeType.FLAT_AND_ELONGATED,
                weightExceedingRatio = String.format(Locale.US, "%.1f", exceeding),
                specLimit = "15.0"
            ),
            0 // R.string.example_particle_shape 🟢 (تصحيح) -> لا يزال 0، سأضيفه
        )
    }
}

object SoundnessExampleDataGenerator {
    private fun generateStandardFractions(): List<SoundnessFraction> {
        return listOf(
            SoundnessFraction(sieveSize = "19mm - 12.5mm"),
            SoundnessFraction(sieveSize = "12.5mm - 9.5mm"),
            SoundnessFraction(sieveSize = "9.5mm - 4.75mm"),
            SoundnessFraction(sieveSize = "4.75mm - 2.36mm")
        )
    }

    fun generate(): SoundnessExampleData {
        val fractions = generateStandardFractions().map {
            val initial = Random.nextDouble(500.0, 1000.0)
            val loss = initial * Random.nextDouble(0.05, 0.12) // 5-12% loss
            it.copy(
                initialWeight = String.format(Locale.US, "%.1f", initial),
                finalWeight = String.format(Locale.US, "%.1f", initial - loss)
            )
        }
        return SoundnessExampleData(
            SoundnessData(
                solutionType = SoundnessSolutionType.SODIUM_SULFATE,
                fractions = fractions,
                specLimit = "12.0"
            ),
            0 // R.string.example_soundness 🟢 (تصحيح) -> لا يزال 0، سأضيفه
        )
    }
}

object ClayLumpsExampleDataGenerator {
    fun generate(): ClayLumpsExampleData {
        val initial = 1500.0
        val loss = Random.nextDouble(15.0, 45.0) // (1-3% loss)
        val final = initial - loss
        return ClayLumpsExampleData(
            ClayLumpsData(
                initialWeight = String.format(Locale.US, "%.1f", initial),
                finalWeight = String.format(Locale.US, "%.1f", final),
                specLimit = "3.0"
            ),
            0 // R.string.example_clay_lumps 🟢 (تصحيح) -> لا يزال 0، سأضيفه
        )
    }
}

object SandEquivalentExampleDataGenerator {
    fun generate(): SandEquivalentExampleData {
        val sand = Random.nextDouble(3.5, 4.5)
        val clay = sand / Random.nextDouble(0.75, 0.90) // (SE 75-90%)
        val reading1 = SandEquivalentReading(
            id = 1,
            clayReading = String.format(Locale.US, "%.1f", clay + Random.nextDouble(-0.1, 0.1)),
            sandReading = String.format(Locale.US, "%.1f", sand + Random.nextDouble(-0.1, 0.1))
        )
        val reading2 = SandEquivalentReading(
            id = 2,
            clayReading = String.format(Locale.US, "%.1f", clay + Random.nextDouble(-0.1, 0.1)),
            sandReading = String.format(Locale.US, "%.1f", sand + Random.nextDouble(-0.1, 0.1))
        )
        return SandEquivalentExampleData(
            SandEquivalentData(
                readings = listOf(reading1, reading2),
                specLimit = "75.0"
            ),
            0 // R.string.example_sand_equivalent 🟢 (تصحيح) -> لا يزال 0، سأضيفه
        )
    }
}

// Missing Example Data Classes (added based on usage in this file)
data class ExampleLAAbrasionData(val data: LAAbrasionData, val descriptionResId: Int)
data class ExampleParticleShapeData(val data: ParticleShapeData, val descriptionResId: Int)
data class SoundnessExampleData(val data: SoundnessData, val descriptionResId: Int)
data class ClayLumpsExampleData(val data: ClayLumpsData, val descriptionResId: Int)
data class SandEquivalentExampleData(val data: SandEquivalentData, val descriptionResId: Int)
