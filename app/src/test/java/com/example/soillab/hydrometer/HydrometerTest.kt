package com.example.soillab.hydrometer

import org.junit.Test
import org.junit.Assert.*

class HydrometerTest {

    @Test
    fun verifyHydrometerCalculation() {
        // Arrange
        val readings = listOf(
            HydrometerReadingPoint(id = 1, elapsedTime = "2", hydrometerReading = "40", temperature = "25")
        )
        val data = HydrometerData(
            specificGravity = "2.65",
            soilWeight = "50",
            meniscusCorrection = "1",
            zeroCorrection = "0",
            dispersingAgentCorrection = "2",
            hydrometerReadings = readings
        )

        // Act
        val result = HydrometerCalculator.calculate(data)

        // Assert
        assertNotNull(result)
        val point = result!!.hydrometerResultPoints[0]
        
        // Manual verification for Gs = 2.65
        // a = 1.0
        // Ct for 25C ≈ 0.43 (based on formula in logic)
        // Rc = 40 + 1 - 0 - 2 + 0.43 = 39.43
        // Percent Finer = (39.43 * 1 / 50) * 100 = 78.86%
        
        assertEquals(78.86, point.percentFiner, 0.5)
        
        // Effective Depth L = 16.294 - 0.164 * 40 = 9.734 cm
        assertEquals(9.734, point.effectiveDepth, 0.01)

        println("Hydrometer Calculation Verified:")
        println("Corrected Reading (Rc): ${point.correctedReading}")
        println("Percent Finer: ${point.percentFiner}%")
        println("Particle Diameter (D): ${point.particleDiameter} mm")
    }
}
