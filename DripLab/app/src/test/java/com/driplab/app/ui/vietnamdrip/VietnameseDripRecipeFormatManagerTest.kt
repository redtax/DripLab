package com.driplab.app.ui.vietnamdrip

import com.driplab.app.core.recipe.VietnameseDripRecipeFormatManager
import com.driplab.app.domain.model.VietnameseDripRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VietnameseDripRecipeFormatManagerTest {

    private val manager = VietnameseDripRecipeFormatManager()

    private val sample = VietnameseDripRecipe(
        name = "越南滴滤 · 热萃冰饮（phin）",
        style = "热萃冰饮",
        equipment = "phin 金属滴滤壶，大号",
        beanSuggestion = "越南深烘罗布斯塔",
        roastLevel = "深烘",
        flavorTags = "黑巧克力、奶糖",
        coffeeWeight = 15f,
        waterRatio = "1:8.7",
        totalWaterGrams = 130,
        targetYieldMinMl = 90,
        targetYieldMaxMl = 100,
        grindSize = "细盐粒径",
        condensedMilkGrams = 20,
        iceNote = "满杯大块老冰",
        waterTempMin = 93,
        waterTempMax = 95,
        bloomSeconds = 30,
        fillSeconds = 60,
        totalMinSeconds = 300,
        totalMaxSeconds = 420,
        preparation = "杯内放炼乳温杯"
    )

    @Test
    fun exportAndParseRoundTrip() {
        val text = manager.exportRecipe(sample)
        assertTrue(text.startsWith(VietnameseDripRecipeFormatManager.HEADER))
        val result = manager.parseRecipe(text)
        assertTrue(result.success)
        val parsed = result.recipe!!
        assertEquals(sample.name, parsed.name)
        assertEquals("热萃冰饮", parsed.style)
        assertEquals(15f, parsed.coffeeWeight, 0.001f)
        assertEquals("1:8.7", parsed.waterRatio)
        assertEquals(130, parsed.totalWaterGrams)
        assertEquals(90, parsed.targetYieldMinMl)
        assertEquals(100, parsed.targetYieldMaxMl)
        assertEquals(20, parsed.condensedMilkGrams)
        assertEquals(30, parsed.bloomSeconds)
        assertEquals(60, parsed.fillSeconds)
        assertEquals(300, parsed.totalMinSeconds)
        assertEquals(420, parsed.totalMaxSeconds)
        assertEquals(93, parsed.waterTempMin)
        assertEquals(95, parsed.waterTempMax)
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
        val result = manager.parseRecipe("${VietnameseDripRecipeFormatManager.HEADER}\n---\n风格: 热饮")
        assertFalse(result.success)
        assertTrue(result.errors.any { it.contains("配方名") })
    }
}
