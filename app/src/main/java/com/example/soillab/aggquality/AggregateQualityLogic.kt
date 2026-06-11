package com.example.soillab.aggquality

import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.aggregate.UnitWeightResult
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

    // حساب اختبار الأصالة (ASTM C88)
    fun calculateSoundness(data: SoundnessData): SoundnessTestResult? {
        if (data.fractions.isEmpty()) return null

        val calculations = data.fractions.mapNotNull { f ->
            val a = f.originalGradingPercent.toDoubleOrNull() ?: 0.0
            val b = f.massBefore.toDoubleOrNull() ?: return@mapNotNull null
            val d = f.massAfter.toDoubleOrNull() ?: return@mapNotNull null

            if (b <= 0 || d > b) return@mapNotNull null

            val e = b - d
            val fCol = (e / b) * 100.0
            val g = (a * fCol) / 100.0

            SoundnessFractionCalc(f.id, e, fCol, g)
        }

        if (calculations.isEmpty()) return null

        val weightedLoss = calculations.sumOf { it.massPercentageLoss }
        
        return SoundnessTestResult(
            weightedAverageLoss = weightedLoss,
            fractionResults = calculations
        )
    }

    // حساب الكتل الطينية (ASTM C 142)
    fun calculateClayLumps(data: ClayLumpsData): ClayLumpsResult? {
        if (data.fractions.isEmpty()) return null

        val calculations = data.fractions.mapNotNull { f ->
            val w = f.initialMass.toDoubleOrNull() ?: return@mapNotNull null
            val r = f.retainedMassAfter.toDoubleOrNull() ?: return@mapNotNull null
            val p = f.originalGradingPercent.toDoubleOrNull() ?: 0.0

            if (w <= 0 || r > w) return@mapNotNull null

            val percentLoss = ((w - r) / w) * 100.0
            val weightedLoss = percentLoss * (p / 100.0)

            ClayLumpsFractionCalc(percentLoss, weightedLoss)
        }

        if (calculations.size != data.fractions.size) return null

        val totalWeightedLoss = calculations.sumOf { it.weightedLoss }
        val limit = data.specLimit.toDoubleOrNull() ?: 3.0

        return ClayLumpsResult(
            totalWeightedLossPercent = totalWeightedLoss,
            isPassing = totalWeightedLoss <= limit,
            fractionCalculations = calculations
        )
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
            // Coarse
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "37.5", retainedSieve = "25", originalGradingPercent = "15.0", afterTestSieve = "19"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "25", retainedSieve = "19", originalGradingPercent = "25.0", afterTestSieve = "16"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "19", retainedSieve = "9.5", originalGradingPercent = "35.0", afterTestSieve = "8"),
            // Fine
            SoundnessFraction(aggregateType = SoundnessAggregateType.FINE, passingSieve = "9.5", retainedSieve = "4.75", originalGradingPercent = "10.0", afterTestSieve = "4"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.FINE, passingSieve = "4.75", retainedSieve = "2.36", originalGradingPercent = "15.0", afterTestSieve = "1.18")
        )
    }

    fun generate(): SoundnessExampleData {
        val fractions = generateStandardFractions().map {
            val before = if (it.aggregateType == SoundnessAggregateType.COARSE) 1500.0 else 300.0
            val loss = before * Random.nextDouble(0.05, 0.12) // 5-12% loss
            it.copy(
                massBefore = String.format(Locale.US, "%.1f", before),
                massAfter = String.format(Locale.US, "%.1f", before - loss)
            )
        }
        return SoundnessExampleData(
            SoundnessData(
                solutionType = SoundnessSolutionType.SODIUM_SULFATE,
                fractions = fractions,
                specLimit = "12.0"
            ),
            0
        )
    }
}

object ClayLumpsExampleDataGenerator {
    fun generate(): ClayLumpsExampleData {
        val fractions = listOf(
            ClayLumpsFraction(passingSieve = "37.5mm", retainedSieve = "19.0mm", originalGradingPercent = "15.0", initialMass = "3000.0", testSieve = "19.0mm", retainedMassAfter = "2985.0"),
            ClayLumpsFraction(passingSieve = "19.0mm", retainedSieve = "9.5mm", originalGradingPercent = "25.0", initialMass = "2000.0", testSieve = "9.5mm", retainedMassAfter = "1980.0"),
            ClayLumpsFraction(passingSieve = "9.5mm", retainedSieve = "4.75mm", originalGradingPercent = "30.0", initialMass = "1000.0", testSieve = "4.75mm", retainedMassAfter = "995.0")
        )
        return ClayLumpsExampleData(
            ClayLumpsData(
                fractions = fractions,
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
