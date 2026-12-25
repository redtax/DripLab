package com.driplab.app.core.recipe

import com.driplab.app.domain.model.FrenchPressRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FrenchPressRecipeFormatManagerTest {

    private val manager = FrenchPressRecipeFormatManager()

    @Test
    fun exportAndParseRoundTripKeepsAllFields() {
        val recipe = FrenchPressRecipe(
            name = "经典法压",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            waterTemperature = 92,
            grindSize = "粗研磨（C40 #30-32）",
            pourSeconds = 30,
            steepSeconds = 240,
            pressSeconds = 20,
            preparation = "温壶，称粉，烧水",
            equipment = "法压壶 350ml",
            beanSuggestion = "巴西 喜拉多",
            roastLevel = "中烘",
            flavorTags = "可可、坚果"
        )
        val text = manager.exportRecipe(recipe)
        assertTrue(text.startsWith(FrenchPressRecipeFormatManager.HEADER))
        assertTrue(text.contains("准备阶段: 温壶，称粉，烧水"))

        val result = manager.parseRecipe(text)
        assertTrue(result.success)
        val parsed = result.recipe
        assertNotNull(parsed)
        assertEquals("经典法压", parsed!!.name)
        assertEquals(15f, parsed.coffeeWeight, 0.01f)
        assertEquals("1:16", parsed.waterRatio)
        assertEquals(92, parsed.waterTemperature)
        assertEquals(30, parsed.pourSeconds)
        assertEquals(240, parsed.steepSeconds)
        assertEquals(20, parsed.pressSeconds)
        assertEquals("温壶，称粉，烧水", parsed.preparation)
        assertEquals("巴西 喜拉多", parsed.beanSuggestion)
        assertEquals("可可、坚果", parsed.flavorTags)
    }

    @Test
    fun parseSupportsFriendlyTimeFormats() {
        val text = """
            滴落间Lab·法压壶配方
            ---
            配方名: 浅烘清爽法压
            咖啡粉量: 15g
            粉水比: 1:17
            水温: 90°C
            注水时间: 30s
            浸泡时间: 5分
            下压时间: 20秒
        """.trimIndent()
        val result = manager.parseRecipe(text)
        assertTrue(result.success)
        assertEquals(30, result.recipe?.pourSeconds ?: -1)
        assertEquals(300, result.recipe?.steepSeconds ?: -1)
        assertEquals(20, result.recipe?.pressSeconds ?: -1)
    }

    @Test
    fun parseRejectsWrongHeader() {
        val result = manager.parseRecipe("滴落间Lab配方\n---\n配方名: 一刀流")
        assertFalse(result.success)
        assertTrue(result.errors.any { it.contains("首行") })
    }

    @Test
    fun parseReturnsErrorsForMissingFields() {
        val text = """
            滴落间Lab·法压壶配方
            ---
            配方名: 残缺配方
            咖啡粉量: abc
            粉水比: 16
            水温: 999
        """.trimIndent()
        val result = manager.parseRecipe(text)
        assertFalse(result.success)
        assertTrue(result.errors.any { it.contains("咖啡粉量") })
        assertTrue(result.errors.any { it.contains("粉水比") })
        assertTrue(result.errors.any { it.contains("水温") })
        assertTrue(result.errors.any { it.contains("浸泡时间") })
    }

    @Test
    fun durationFormattingAndParsing() {
        assertEquals("30秒", FrenchPressRecipeFormatManager.formatDuration(30))
        assertEquals("4分", FrenchPressRecipeFormatManager.formatDuration(240))
        assertEquals("4分30秒", FrenchPressRecipeFormatManager.formatDuration(270))
        assertEquals(240, FrenchPressRecipeFormatManager.parseDurationSeconds("4分"))
        assertEquals(270, FrenchPressRecipeFormatManager.parseDurationSeconds("4分30秒"))
        assertEquals(105, FrenchPressRecipeFormatManager.parseDurationSeconds("105秒"))
        assertEquals(300, FrenchPressRecipeFormatManager.parseDurationSeconds("5m"))
    }
}
