package com.driplab.app.ui.portable

import com.driplab.app.core.recipe.PortableCoffeeRecipeFormatManager
import com.driplab.app.domain.model.PortableCoffeeRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortableCoffeeRecipeFormatManagerTest {

    private val manager = PortableCoffeeRecipeFormatManager()

    private val sample = PortableCoffeeRecipe(
        name = "经典便携咖啡机 · 双份",
        equipment = "便携意式咖啡机",
        beanSuggestion = "中深烘拼配",
        roastLevel = "中深烘",
        flavorTags = "坚果、可可",
        coffeeWeight = 15f,
        grindSize = "5–10 格起步",
        waterTempMin = 90,
        waterTempMax = 92,
        waterMl = 70,
        targetYieldMinG = 25,
        targetYieldMaxG = 30,
        autoStopSeconds = 30,
        preparation = "预热、装粉压粉、组装、加水"
    )

    @Test
    fun exportAndParseRoundTrip() {
        val text = manager.exportRecipe(sample)
        assertTrue(text.startsWith(PortableCoffeeRecipeFormatManager.HEADER))
        val result = manager.parseRecipe(text)
        assertTrue(result.success)
        val parsed = result.recipe!!
        assertEquals(sample.name, parsed.name)
        assertEquals(15f, parsed.coffeeWeight, 0.001f)
        assertEquals(90, parsed.waterTempMin)
        assertEquals(92, parsed.waterTempMax)
        assertEquals(70, parsed.waterMl)
        assertEquals(25, parsed.targetYieldMinG)
        assertEquals(30, parsed.targetYieldMaxG)
        assertEquals(30, parsed.autoStopSeconds)
        assertEquals("5–10 格起步", parsed.grindSize)
    }

    @Test
    fun parseRejectsWrongHeader() {
        val result = manager.parseRecipe("随便一段文字\n配方名: test")
        assertFalse(result.success)
        assertNull(result.recipe)
        assertTrue(result.errors.isNotEmpty())
    }

    @Test
    fun parseRejectsMissingRequiredFields() {
        val result = manager.parseRecipe("${PortableCoffeeRecipeFormatManager.HEADER}\n---\n器具: 便携咖啡机")
        assertFalse(result.success)
        assertTrue(result.errors.any { it.contains("配方名") })
        assertTrue(result.errors.any { it.contains("咖啡粉量") })
    }
}
