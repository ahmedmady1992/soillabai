package com.example.soillab.liquidlimittest

import org.junit.Test
import org.junit.Assert.*

class AtterbergTest {

    @Test
    fun calculateAtterbergLimits_MultiPoint() {
        // Arrange
        val plSamples = listOf(
            PlasticLimitSample(id = 1, waterContent = "22.5"),
            PlasticLimitSample(id = 2, waterContent = "23.5")
        )

        val llSamples = listOf(
            LiquidLimitSample(id = 1, blows = "34", waterContent = "42.0"),
            LiquidLimitSample(id = 2, blows = "22", waterContent = "45.5"),
            LiquidLimitSample(id = 3, blows = "15", waterContent = "48.0")
        )

        // Act
        val result = AtterbergCalculator.calculate(llSamples, plSamples)

        // Assert
        assertTrue("Calculation should succeed", result.isSuccess)
        val data = result.getOrNull()
        assertNotNull(data)

        val (calcResult, warnings) = data!!
        
        // Check Plastic Limit (Average)
        assertEquals("Plastic Limit should be average", 23.0f, calcResult.plasticLimit!!, 0.1f)

        // Check Liquid Limit (Regression)
        // Expected roughly 44.5 based on manual estimation
        assertEquals("Liquid Limit should be around 44.5", 44.5f, calcResult.liquidLimit!!, 1.0f)

        // Check PI
        assertEquals("PI should be LL - PL", calcResult.liquidLimit!! - calcResult.plasticLimit!!, calcResult.plasticityIndex!!, 0.01f)
        
        println("Atterberg Test Passed:")
        println("PL: ${calcResult.plasticLimit}")
        println("LL: ${calcResult.liquidLimit}")
        println("PI: ${calcResult.plasticityIndex}")
    }

    @Test
    fun calculateAtterbergLimits_OnePoint() {
        // Arrange
        val plSamples = listOf(
            PlasticLimitSample(id = 1, waterContent = "20.0")
        )

        val llSamples = listOf(
            LiquidLimitSample(id = 1, blows = "20", waterContent = "40.0")
        )

        // Act
        val result = AtterbergCalculator.calculate(llSamples, plSamples)

        // Assert
        assertTrue("Calculation should succeed", result.isSuccess)
        val data = result.getOrNull()
        assertNotNull(data)
        
        val (calcResult, warnings) = data!!
        
        // One Point Formula: LL = WC * (N/25)^0.121
        // LL = 40 * (20/25)^0.121 = 40 * (0.8)^0.121 = 40 * 0.973 = 38.9
        
        assertEquals("LL One Point Calculation incorrect", 38.9f, calcResult.liquidLimit!!, 0.5f)
    }
}
