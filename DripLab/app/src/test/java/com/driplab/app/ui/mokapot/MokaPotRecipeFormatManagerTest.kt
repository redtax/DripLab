package com.driplab.app.ui.mokapot

import com.driplab.app.core.recipe.MokaPotRecipeFormatManager
import com.driplab.app.domain.model.MokaPotRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MokaPotRecipeFormatManagerTest {

    private val manager = MokaPotRecipeFormatManager()

    private val sample = MokaPotRecipe(
        name = "经典摩卡壶 · 两人份",
        equipment = "摩卡壶（两人份）",
        beanSuggestion = "巴西 喜拉多",
        roastLevel = "中深烘",
        flavorTags = "坚果、可可",
        coffeeWeight = 17f,
        grindSize = "细砂糖粗细",
        waterTempMin = 60,
        waterTempMax = 70,
        targetYieldMinMl = 90,
        targetYieldMaxMl = 105,
        heatSource = "中小火 500-700 瓦",
        waterLevelNote = "泄压阀下缘以下 0.5 厘米",
        preparation = "下壶加温水，装粉刮平不压粉"
    )

    @Test
    fun exportAndParseRoundTrip() {
        val text = manager.exportRecipe(sample)
        assertTrue(text.startsWith(MokaPotRecipeFormatManager.HEADER))
        val result = manager.parseRecipe(text)
        assertTrue(result.success)
        val parsed = result.recipe!!
        assertEquals(sample.name, parsed.name)
        assertEquals(17f, parsed.coffeeWeight, 0.001f)
        assertEquals(60, parsed.waterTempMin)
        assertEquals(70, parsed.waterTempMax)
        assertEquals(90, parsed.targetYieldMinMl)
        assertEquals(105, parsed.targetYieldMaxMl)
        assertEquals("细砂糖粗细", parsed.grindSize)
        assertEquals("中小火 500-700 瓦", parsed.heatSource)
        assertEquals("泄压阀下缘以下 0.5 厘米", parsed.waterLevelNote)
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
        val result = manager.parseRecipe("${MokaPotRecipeFormatManager.HEADER}\n---\n器具: 摩卡壶")
        assertFalse(result.success)
        assertTrue(result.errors.any { it.contains("配方名") })
        assertTrue(result.errors.any { it.contains("咖啡粉量") })
    }
}
