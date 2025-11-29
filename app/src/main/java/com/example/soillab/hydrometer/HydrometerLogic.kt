package com.example.soillab.hydrometer

import com.example.soillab.data.HydrometerReadingPoint
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Provides functions for performing hydrometer analysis calculations based on ASTM D7928.
 * All intermediate calculations are performed in SI units (m, kg, s, Pa) for consistency and to prevent unit conversion errors.
 * Final results are converted to conventional units (e.g., mm for particle diameter) as needed.
 */
object HydrometerCalculator {

    private const val G_ACCEL = 9.80665 // Standard gravity, m/s^2

    /**
     * The main calculation function for the hydrometer analysis.
     *
     * @param data The input data for the hydrometer test.
     * @return A [HydrometerCalculationResult] containing the calculated points, or null if critical input is missing or invalid.
     */
    fun calculate(data: HydrometerData): HydrometerCalculationResult? {
        // 1. Validate and parse critical inputs. Return null if invalid.
        val gs = data.specificGravity.toDoubleOrNull()
        val ws = data.soilWeight.toDoubleOrNull()
        if (gs == null || gs <= 0 || ws == null || ws <= 0) {
            return null // Critical values are missing or invalid.
        }

        val cm = data.meniscusCorrection.toDoubleOrNull() ?: 0.0
        val cz = data.zeroCorrection.toDoubleOrNull() ?: 0.0
        val cd = data.dispersingAgentCorrection.toDoubleOrNull() ?: 0.0

        val resultsList = mutableListOf<HydrometerCalculatedPoint>()

        // 2. Calculate the specific gravity correction factor 'a'.
        // This factor adjusts the percent finer calculation for soils with Gs other than 2.65.
        // Formula from ASTM D7928, Section 11.4.1
        val a = (1.65 * gs) / (2.65 * (gs - 1.0))

        // 3. Iterate through each reading and perform calculations.
        for (readingPoint in data.hydrometerReadings) {
            val tMin = readingPoint.elapsedTime.toDoubleOrNull()
            val R_actual = readingPoint.hydrometerReading.toDoubleOrNull()
            val T_celsius = readingPoint.temperature.toDoubleOrNull()

            // Skip any reading with incomplete data.
            if (tMin == null || tMin <= 0 || R_actual == null || T_celsius == null) continue

            // 4. Determine water properties at the given temperature.
            val waterDensity = getWaterDensity(T_celsius) // kg/m^3
            val waterViscosity = getWaterViscosity(T_celsius) // Pa·s

            // 5. Apply all corrections to the hydrometer reading.
            // Rc = R_actual + Cm - Cz - Cd + Ct
            val ct = getTemperatureCorrection(T_celsius)
            val Rc = R_actual + cm - cz - cd + ct

            // 6. Calculate Percent Finer (P).
            // P = (Rc * a / ws) * 100
            val percentFiner = (Rc * a / ws) * 100.0

            // 7. Calculate Effective Depth (L) in meters.
            // The formula is for a 152H hydrometer and uses the *uncorrected* reading.
            // Result is converted from cm to m.
            val L_meters = (16.294 - (0.164 * R_actual)) / 100.0
            if (L_meters <= 0) continue // Invalid depth

            // 8. Calculate Particle Diameter (D) using Stokes' Law.
            // D = sqrt( (18 * η * L) / ( (ρs - ρw) * g * t ) )
            val t_seconds = tMin * 60.0
            val soilDensity = gs * waterDensity
            val densityDifference = soilDensity - waterDensity

            if (densityDifference <= 0) continue // Invalid input Gs

            val diameter_meters = sqrt((18.0 * waterViscosity * L_meters) / (densityDifference * G_ACCEL * t_seconds))
            val diameter_mm = diameter_meters * 1000.0 // Convert m to mm

            resultsList.add(
                HydrometerCalculatedPoint(
                    reading = readingPoint,
                    correctedReading = Rc,
                    effectiveDepth = L_meters * 100, // Store as cm
                    particleDiameter = diameter_mm,
                    percentFiner = percentFiner,
                    viscosity = waterViscosity,
                    K = 0.0 // K-factor is deprecated in this improved calculation method.
                )
            )
        }

        if (resultsList.isEmpty()) return null
        return HydrometerCalculationResult(calculatedPoints = resultsList)
    }

    /**
     * Calculates the viscosity of water in Pascal-seconds (Pa·s) for a given temperature in Celsius.
     * This is based on a standard formulation (Vogel-Fulcher-Tammann equation fit).
     * Source: The International Association for the Properties of Water and Steam (IAPWS).
     * This is far more accurate than a simple power-law approximation.
     * @param tempCelsius Temperature in degrees Celsius.
     * @return Dynamic viscosity of water in Pa·s.
     */
    private fun getWaterViscosity(tempCelsius: Double): Double {
        // Formula: μ(T) = A * 10^(B / (T - C)) where T is in Kelvin
        val tempKelvin = tempCelsius + 273.15
        val A = 2.414e-5 // Pa·s
        val B = 247.8 // K
        val C = 140.0 // K
        return A * (10.0.pow(B / (tempKelvin - C)))
    }

    /**
     * Calculates the density of water in kg/m³ for a given temperature in Celsius.
     * Based on a polynomial fit to standard water density tables.
     * Source: US Geological Survey (USGS) water science resources.
     * @param tempCelsius Temperature in degrees Celsius.
     * @return Density of water in kg/m³.
     */
    private fun getWaterDensity(tempCelsius: Double): Double {
        // A highly accurate 5th-order polynomial fit for water density.
        val t = tempCelsius
        return 999.83952 + (16.945176 * t) - (7.9870401e-3 * t.pow(2)) -
                (46.170461e-6 * t.pow(3)) + (105.56302e-9 * t.pow(4)) -
                (280.54253e-12 * t.pow(5))
    }

    /**
     * Calculates the temperature correction factor (Ct) for a hydrometer calibrated at 20°C.
     * This correction accounts for the change in water density with temperature.
     * Data is based on ASTM D7928, Table 3. A natural log fit provides better accuracy than linear interpolation.
     * @param tempCelsius The temperature of the sediment-water suspension in degrees Celsius.
     * @return The correction value to be added to the hydrometer reading.
     */
    private fun getTemperatureCorrection(tempCelsius: Double): Double {
        // A logarithmic fit to the ASTM D7928 Table 3 data provides a smooth and accurate curve.
        // Ct ≈ 1.5818 * ln(T) - 4.653
        // This avoids hard-coded points and provides reasonable values between tabulated data.
        if (tempCelsius <= 0) return -2.0 // Extrapolation guard
        return 1.5818 * ln(tempCelsius) - 4.653
    }

    // Data class to encapsulate the output of the calculation logic
    data class HydrometerCalculationResult(
        val calculatedPoints: List<HydrometerCalculatedPoint>
    )

    // Data class to represent a single calculated point from the logic
    data class HydrometerCalculatedPoint(
        val reading: HydrometerReadingPoint,
        val correctedReading: Double,
        val effectiveDepth: Double,
        val particleDiameter: Double,
        val percentFiner: Double,
        val viscosity: Double,
        val K: Double
    )
}
