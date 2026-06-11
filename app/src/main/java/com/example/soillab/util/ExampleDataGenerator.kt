package com.example.soillab.util

import com.example.soillab.data.*
import com.example.soillab.liquidlimittest.LiquidLimitSample
import com.example.soillab.liquidlimittest.PlasticLimitSample
import com.example.soillab.proctor.ProctorTestType
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SieveUiModel
import com.example.soillab.sieveanalysis.WeighingMethod
import com.example.soillab.triaxial.TriaxialSpecimenPoint
import com.example.soillab.directshear.DirectShearSpecimen
import com.example.soillab.consolidation.ConsolidationReadingEntity
import com.example.soillab.fielddensity.SandConeCalibrationData
import com.example.soillab.fielddensity.SandConeFieldData
import com.example.soillab.specificgravity.GsFineSoilData
import java.util.Locale
import java.util.UUID
import kotlin.math.*
import kotlin.random.Random

/**
 * Unified utility for generating realistic engineering example data for all tests.
 * Randomized to simulate real unique lab samples every time.
 */
object ExampleDataGenerator {

    // --- Atterberg Limits ---
    fun generateAtterbergExample(): Triple<List<LiquidLimitSample>, List<PlasticLimitSample>, String> {
        val soilTypes = listOf("CH", "CL", "ML")
        val selected = soilTypes.random()
        
        return when (selected) {
            "CH" -> {
                val baseLL = 55.0 + Random.nextDouble(0.0, 15.0)
                val basePL = 25.0 + Random.nextDouble(0.0, 5.0)
                Triple(
                    listOf(
                        createLLSample(35, baseLL - 4.0),
                        createLLSample(25, baseLL),
                        createLLSample(15, baseLL + 5.0)
                    ),
                    listOf(createPLSample(basePL), createPLSample(basePL + 0.5)),
                    "CH - High Plasticity Clay"
                )
            }
            "CL" -> {
                val baseLL = 30.0 + Random.nextDouble(0.0, 10.0)
                val basePL = 15.0 + Random.nextDouble(0.0, 5.0)
                Triple(
                    listOf(
                        createLLSample(32, baseLL - 3.0),
                        createLLSample(24, baseLL + 1.0),
                        createLLSample(16, baseLL + 4.0)
                    ),
                    listOf(createPLSample(basePL), createPLSample(basePL + 1.2)),
                    "CL - Low Plasticity Clay"
                )
            }
            else -> { // ML
                val baseLL = 25.0 + Random.nextDouble(0.0, 5.0)
                val basePL = 20.0 + Random.nextDouble(0.0, 3.0)
                Triple(
                    listOf(
                        createLLSample(30, baseLL - 2.0),
                        createLLSample(22, baseLL + 1.5),
                        createLLSample(14, baseLL + 4.0)
                    ),
                    listOf(createPLSample(basePL), createPLSample(basePL + 0.8)),
                    "ML - Silt"
                )
            }
        }
    }

    private fun createLLSample(blows: Int, wc: Double): LiquidLimitSample {
        val tare = 15.0 + Random.nextDouble(0.0, 5.0)
        val dry = 25.0 + Random.nextDouble(0.0, 10.0)
        val water = (wc / 100.0) * (dry - tare)
        val wet = dry + water
        return LiquidLimitSample(
            id = UUID.randomUUID().toString(),
            blows = blows.toString(),
            containerId = "C-${Random.nextInt(10, 99)}",
            massContainer = String.format(Locale.US, "%.2f", tare),
            massWetSoil = String.format(Locale.US, "%.2f", wet),
            massDrySoil = String.format(Locale.US, "%.2f", dry),
            waterContent = String.format(Locale.US, "%.1f", wc)
        )
    }

    private fun createPLSample(wc: Double): PlasticLimitSample {
        val tare = 15.0 + Random.nextDouble(0.0, 5.0)
        val dry = 20.0 + Random.nextDouble(0.0, 5.0)
        val water = (wc / 100.0) * (dry - tare)
        val wet = dry + water
        return PlasticLimitSample(
            id = UUID.randomUUID().toString(),
            containerId = "P-${Random.nextInt(10, 99)}",
            massContainer = String.format(Locale.US, "%.2f", tare),
            massWetSoil = String.format(Locale.US, "%.2f", wet),
            massDrySoil = String.format(Locale.US, "%.2f", dry),
            waterContent = String.format(Locale.US, "%.1f", wc)
        )
    }

    // --- Proctor Test ---
    data class ProctorExample(val testType: ProctorTestType, val mdd: String, val omc: String, val points: List<FloatPair>, val description: String)
    
    fun generateProctorExample(): ProctorExample {
        val isModified = Random.nextBoolean()
        val mdd = if (isModified) 2.10 + Random.nextDouble(0.0, 0.15) else 1.70 + Random.nextDouble(0.0, 0.15)
        val omc = if (isModified) 8.0 + Random.nextDouble(0.0, 4.0) else 14.0 + Random.nextDouble(0.0, 5.0)
        
        val points = mutableListOf<FloatPair>()
        listOf(-4f, -2f, 0f, 2f, 4f).forEach { offset ->
            val mc = (omc + offset).toFloat()
            val dd = (mdd - 0.018 * offset.toDouble().pow(2)).toFloat() + (Random.nextFloat() * 0.005f)
            points.add(FloatPair(mc, dd))
        }
        
        return ProctorExample(
            testType = if (isModified) ProctorTestType.MODIFIED else ProctorTestType.STANDARD,
            mdd = String.format(Locale.US, "%.3f", mdd),
            omc = String.format(Locale.US, "%.1f", omc),
            points = points,
            description = if (isModified) "A-1-a / GW-GM Material" else "A-6 / CL Material"
        )
    }

    // --- Sieve Analysis ---
    fun generateSieveExample(): Triple<ClassificationParameters, List<SieveUiModel>, String> {
        val scenarios = listOf("BASE_COURSE", "PLASTIC_CLAY", "CONCRETE_SAND")
        val selected = scenarios.random()

        return when (selected) {
            "BASE_COURSE" -> {
                // Realistic Well-Graded Subbase (AASHTO Grading B)
                val initWeight = 5000.0
                val washLoss = 420.0
                val params = ClassificationParameters(
                    initialWeight = initWeight.toString(),
                    isWashed = true,
                    dryWeightAfterWash = (initWeight - washLoss).toString(),
                    sampleType = SampleType.AGGREGATE,
                    weighingMethod = WeighingMethod.INDIVIDUAL,
                    liquidLimit = "22.0",
                    plasticLimit = "18.0"
                )
                val sieves = listOf(
                    SieveUiModel(UUID.randomUUID().toString(), "2\"", 50.0, "0.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "1\"", 25.0, "150.5"),
                    SieveUiModel(UUID.randomUUID().toString(), "3/4\"", 19.0, "320.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "3/8\"", 9.5, "1150.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 4", 4.75, "1250.5"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 10", 2.0, "850.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 40", 0.425, "550.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 200", 0.075, "300.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "Pan", 0.0, (initWeight - 4571.0 - washLoss).toString(), isPan = true)
                )
                Triple(params, sieves, "AASHTO Grading B (Subbase)")
            }
            "PLASTIC_CLAY" -> {
                // Highly Plastic Clay (A-7-6 / CH)
                val initWeight = 1000.0
                val washLoss = 850.0 // 85% passing #200
                val params = ClassificationParameters(
                    initialWeight = initWeight.toString(),
                    isWashed = true,
                    dryWeightAfterWash = (initWeight - washLoss).toString(),
                    sampleType = SampleType.SOIL,
                    weighingMethod = WeighingMethod.INDIVIDUAL,
                    liquidLimit = "62.0",
                    plasticLimit = "28.0"
                )
                val sieves = listOf(
                    SieveUiModel(UUID.randomUUID().toString(), "No. 4", 4.75, "0.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 10", 2.0, "5.5"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 40", 0.425, "12.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 200", 0.075, "132.5"),
                    SieveUiModel(UUID.randomUUID().toString(), "Pan", 0.0, (initWeight - 150.0 - washLoss).toString(), isPan = true)
                )
                Triple(params, sieves, "Plastic Clay (CH) Example")
            }
            else -> { // CONCRETE_SAND
                // Standard ASTM C33 Fine Aggregate
                val initWeight = 500.0
                val params = ClassificationParameters(
                    initialWeight = initWeight.toString(),
                    isWashed = false,
                    sampleType = SampleType.AGGREGATE,
                    weighingMethod = WeighingMethod.INDIVIDUAL
                )
                val sieves = listOf(
                    SieveUiModel(UUID.randomUUID().toString(), "3/8\"", 9.5, "0.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 4", 4.75, "10.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 8", 2.36, "65.5"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 16", 1.18, "115.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 30", 0.6, "105.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 50", 0.3, "92.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 100", 0.15, "75.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "No. 200", 0.075, "25.0"),
                    SieveUiModel(UUID.randomUUID().toString(), "Pan", 0.0, "12.5", isPan = true)
                )
                Triple(params, sieves, "ASTM C33 Concrete Sand")
            }
        }
    }

    // --- Triaxial Test ---
    fun generateTriaxialExample(): List<TriaxialSpecimenPoint> {
        val phi = 22.0 + Random.nextDouble(0.0, 12.0)
        val cohesion = 5.0 + Random.nextDouble(0.0, 25.0)
        val s3List = listOf(50.0, 100.0, 200.0)
        
        return s3List.mapIndexed { idx, s3 ->
            val sinPhi = sin(phi * PI / 180.0)
            val s1 = s3 * (1 + sinPhi) / (1 - sinPhi) + 2 * cohesion * cos(phi * PI / 180.0) / (1 - sinPhi)
            val ds = (s1 - s3) * (1.0 + Random.nextDouble(-0.04, 0.04))
            TriaxialSpecimenPoint(idx + 1, s3.toInt().toString(), String.format(Locale.US, "%.1f", ds))
        }
    }

    // --- Direct Shear ---
    fun generateDirectShearExample(): List<DirectShearSpecimen> {
        val phi = 28.0 + Random.nextDouble(0.0, 8.0)
        val cohesion = 0.0 + Random.nextDouble(0.0, 15.0)
        val normalStress = listOf(50.0, 100.0, 200.0)
        
        return normalStress.mapIndexed { idx, ns ->
            val peak = ns * tan(phi * PI / 180.0) + cohesion
            val residual = peak * (0.8 + Random.nextDouble(0.0, 0.1))
            DirectShearSpecimen(
                id = idx + 1,
                normalStress = ns.toString(),
                peakShearStress = String.format(Locale.US, "%.1f", peak * (1 + Random.nextDouble(-0.02, 0.02))),
                residualShearStress = String.format(Locale.US, "%.1f", residual)
            )
        }
    }

    // --- Consolidation ---
    fun generateConsolidationExample(testId: String): List<ConsolidationReadingEntity> {
        val pressures = listOf(25.0, 50.0, 100.0, 200.0, 400.0, 800.0)
        val cc = 0.15 + Random.nextDouble(0.0, 0.2)
        val p_cr = 100.0 + Random.nextDouble(0.0, 100.0)
        var currentDial = 0.1
        
        return pressures.map { p ->
            val deltaDial = if (p <= p_cr) 0.015 * log10(p / 10.0) else 0.015 * log10(p_cr / 10.0) + cc * log10(p / p_cr)
            currentDial += deltaDial * 0.5
            ConsolidationReadingEntity(
                testId = testId,
                pressure = p.toInt().toString(),
                finalDialReading = String.format(Locale.US, "%.3f", currentDial)
            )
        }
    }

    // --- Sand Cone (Field Density) ---
    fun generateSandConeExample(): Pair<SandConeCalibrationData, SandConeFieldData> {
        val calib = SandConeCalibrationData(
            sandDensity = String.format(Locale.US, "%.3f", 1.40 + Random.nextDouble(0.0, 0.1)),
            coneWeight = String.format(Locale.US, "%.0f", 1550.0 + Random.nextDouble(0.0, 50.0))
        )
        val field = SandConeFieldData(
            initialWeight = String.format(Locale.US, "%.0f", 6500.0 + Random.nextDouble(0.0, 500.0)),
            finalWeight = String.format(Locale.US, "%.0f", 3200.0 + Random.nextDouble(0.0, 300.0)),
            wetSoilWeight = String.format(Locale.US, "%.0f", 4100.0 + Random.nextDouble(0.0, 400.0)),
            moistureContent = String.format(Locale.US, "%.1f", 8.0 + Random.nextDouble(0.0, 6.0)),
            requiredCompaction = "95"
        )
        return Pair(calib, field)
    }

    // --- Specific Gravity ---
    fun generateGsExample(): GsFineSoilData {
        val massPyc = 150.0 + Random.nextDouble(0.0, 20.0)
        val massSoil = 50.0 + Random.nextDouble(0.0, 10.0)
        val gs = 2.60 + Random.nextDouble(0.0, 0.15)
        
        // Gs = massSoil / ( (massPyc + water) - (massPyc + soil + water) + massSoil )
        // Let (massPyc + water) = 400.0
        val m1 = 400.0 + Random.nextDouble(-10.0, 10.0)
        // massPyc + soil + water = m1 + massSoil - (massSoil / gs)
        val m2 = m1 + massSoil - (massSoil / gs)
        
        return GsFineSoilData(
            massPycnometer = String.format(Locale.US, "%.2f", massPyc),
            massPycnometerSoil = String.format(Locale.US, "%.2f", massPyc + massSoil),
            massPycnometerSoilWater = String.format(Locale.US, "%.2f", m2),
            massPycnometerWater = String.format(Locale.US, "%.2f", m1),
            temperature = 22.0 + Random.nextDouble(0.0, 5.0)
        )
    }

    // --- Asphalt Marshall ---
    data class MarshallSpecimenExample(
        val air: String,
        val ssd: String,
        val water: String,
        val stability: String,
        val flow: String,
        val thickness: String
    )

    data class MarshallExample(
        val asphaltContent: String,
        val specimens: List<MarshallSpecimenExample>
    )

    fun generateMarshallExample(): MarshallExample {
        // Option 1: Realistic Random
        // Option 2: Spreadsheet Match (Image)
        
        return if (Random.nextBoolean()) {
            MarshallExample(
                asphaltContent = "3.5",
                specimens = listOf(
                    MarshallSpecimenExample("1202.5", "1204.0", "689.7", "12.09", "2.5", "63.5"),
                    MarshallSpecimenExample("1204.6", "1206.3", "690.2", "13.21", "2.5", "63.5"),
                    MarshallSpecimenExample("1200.3", "1202.4", "689.2", "12.25", "2.3", "63.5"),
                    MarshallSpecimenExample("1204.8", "1206.2", "689.3", "0.0", "0.0", "63.5"),
                    MarshallSpecimenExample("1205.6", "1207.1", "691.2", "0.0", "0.0", "63.5"),
                    MarshallSpecimenExample("1202.7", "1203.9", "689.4", "0.0", "0.0", "63.5")
                )
            )
        } else {
            val ac = listOf("4.0", "4.5", "5.0", "5.5").random()
            val specimens = List(3) {
                val air = 1180.0 + Random.nextDouble(-10.0, 10.0)
                val ssd = air + 5.0 + Random.nextDouble(0.0, 3.0)
                val water = 670.0 + Random.nextDouble(-5.0, 5.0)
                val stability = 10.0 + Random.nextDouble(-1.0, 1.0)
                val flow = 2.5 + Random.nextDouble(-0.5, 0.5)
                MarshallSpecimenExample(
                    air = String.format(Locale.US, "%.1f", air),
                    ssd = String.format(Locale.US, "%.1f", ssd),
                    water = String.format(Locale.US, "%.1f", water),
                    stability = String.format(Locale.US, "%.2f", stability),
                    flow = String.format(Locale.US, "%.1f", flow),
                    thickness = "63.5"
                )
            }
            MarshallExample(asphaltContent = ac, specimens = specimens)
        }
    }

    // --- Marshall Design (5 Points) ---
    data class MarshallDesignExample(
        val trafficCategory: String,
        val mixingTemp: String,
        val compactionTemp: String,
        val points: List<MarshallExample>
    )

    fun generateMarshallDesignExample(): MarshallDesignExample {
        val acPoints = listOf("4.0", "4.5", "5.0", "5.5", "6.0")
        
        // Realistic trends: 
        // Density peaks in middle
        // Stability peaks early/middle then drops
        // Flow increases with AC
        // VTM decreases with AC
        // VMA drops then rises
        
        val points = acPoints.mapIndexed { idx, ac ->
            val acVal = ac.toDouble()
            
            // To ensure VTM decreases from ~6% to ~3%:
            // VTM = (1 - Gmb/Gmm) * 100. Let Gmm = 2.450.
            // Target VTM: 4.0: 6.0, 4.5: 5.2, 5.0: 4.4, 5.5: 3.8, 6.0: 3.2
            val targetVtm = 6.0 - (acVal - 4.0) * 1.4
            val targetGmb = 2.450 * (1.0 - targetVtm/100.0)
            
            val specimens = List(3) {
                val air = 1200.0 + Random.nextDouble(-2.0, 2.0)
                val ssd = air + 2.0 + Random.nextDouble(0.0, 1.0)
                // Gmb = air / (ssd - water) => ssd - water = air / targetGmb => water = ssd - (air / targetGmb)
                val water = ssd - (air / targetGmb) + Random.nextDouble(-0.5, 0.5)
                
                // Stability trend (peak around 5.0)
                val baseStab = 11.0 - (acVal - 5.0).pow(2) * 1.5
                val stability = max(8.5, baseStab + Random.nextDouble(-0.5, 0.5))
                
                // Flow trend (increases)
                val flow = 2.2 + (acVal - 4.0) * 0.8 + Random.nextDouble(-0.1, 0.1)
                
                MarshallSpecimenExample(
                    air = String.format(Locale.US, "%.1f", air),
                    ssd = String.format(Locale.US, "%.1f", ssd),
                    water = String.format(Locale.US, "%.1f", water),
                    stability = String.format(Locale.US, "%.2f", stability),
                    flow = String.format(Locale.US, "%.1f", flow),
                    thickness = "63.5"
                )
            }
            MarshallExample(ac, specimens)
        }

        return MarshallDesignExample(
            trafficCategory = "Heavy",
            mixingTemp = "160",
            compactionTemp = "145",
            points = points
        )
    }
}
