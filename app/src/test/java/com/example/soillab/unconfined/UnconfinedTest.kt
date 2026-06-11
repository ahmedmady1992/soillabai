package com.example.soillab.unconfined

import org.junit.Test
import org.junit.Assert.*
import java.util.UUID

class UnconfinedTest {

    @Test
    fun verifyUnconfinedCalculation() {
        // Arrange: Prepare test data (Samples)
        val data = UnconfinedTestData(
            sampleDiameter = "71.1",
            sampleHeight = "142.2",
            sampleMass = "1150",
            maxLoad = "450",
            axialDeformation = "5.2"
        )

        // Act: Calculate results
        val result = UnconfinedTestCalculator.calculate(data)

        // Assert: Verify calculations are correct based on formula
        assertNotNull("Result should not be null", result)
        
        // Expected values calculation:
        // d = 71.1 mm = 0.0711 m
        // h = 142.2 mm = 0.1422 m
        // Area0 = PI * (0.0711/2)^2 = 0.003970 m2
        // Strain = 5.2 / 142.2 = 0.036568 (3.66%)
        // Corrected Area = 0.003970 / (1 - 0.036568) = 0.004121 m2
        // Load = 450 N
        // Stress (Qu) = (450 / 0.004121) / 1000 = 109.19 kPa
        
        assertEquals("Axial Strain % is incorrect", 3.66, result!!.axialStrain, 0.1)
        assertEquals("Qu (Unconfined Compressive Strength) is incorrect", 109.2, result.unconfinedCompressiveStrength, 1.0)
        assertEquals("Su (Shear Strength) should be half of Qu", result.unconfinedCompressiveStrength / 2, result.shearStrength, 0.001)

        println("Calculation Verified Successfully:")
        println("Axial Strain: ${result.axialStrain}%")
        println("Qu: ${result.unconfinedCompressiveStrength} kPa")
        println("Su: ${result.shearStrength} kPa")
    }

    @Test
    fun verifySaveLogicSimulation() {
        // Arrange: Create a report object ready for saving
        val data = UnconfinedTestData(
            sampleDiameter = "71.1",
            sampleHeight = "142.2",
            sampleMass = "1150",
            maxLoad = "450",
            axialDeformation = "5.2"
        )
        val result = UnconfinedTestCalculator.calculate(data)
        
        val report = UnconfinedTestReport(
            id = UUID.randomUUID().toString(),
            boreholeId = "test-borehole-id",
            testInfo = com.example.soillab.data.TestInfo(sampleNo = "UC-SAMPLE-TEST"),
            data = data,
            result = result
        )

        // Act & Assert: Verify object integrity (Simulating "Save" preparation)
        assertNotNull(report.id)
        assertNotNull(report.result)
        assertEquals("UC-SAMPLE-TEST", report.testInfo.sampleNo)
        assertEquals(109.2, report.result!!.unconfinedCompressiveStrength, 1.0)
        
        println("Report object created correctly and ready for database insertion.")
    }
}
