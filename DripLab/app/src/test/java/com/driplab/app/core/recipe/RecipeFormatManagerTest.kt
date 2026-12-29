package com.driplab.app.core.recipe

import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewPhase
import com.driplab.app.domain.model.Recipe
import com.driplab.app.domain.model.RecipeStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.0 配方格式测试：
 * - 新字段（器具/研磨度/建议用豆/烘焙度/风味）与分段水温导出、导入回环
 * - 友好时间显示（分秒/小时）及解析兼容多种写法
 * - 旧版配方文本（有/无 水% 前缀）仍可解析
 * - 全部 8 种冲煮方式 method 映射
 */
class RecipeFormatManagerTest {

    private val manager = RecipeFormatManager()

    @Test
    fun `export should include new optional fields and friendly durations`() {
        val recipe = samplePourOverRecipe()
        val text = manager.exportRecipe(recipe, recipe.steps)

        assertTrue(text.contains("准备阶段: 准备好滤杯滤纸，冲洗温杯，称取咖啡粉"))
        assertTrue(text.contains("器具: V60 02"))
        assertTrue(text.contains("研磨度: 中细（C40 #22-24）"))
        assertTrue(text.contains("建议用豆: 埃塞俄比亚 耶加雪菲"))
        assertTrue(text.contains("烘焙度: 浅烘"))
        assertTrue(text.contains("风味: 柑橘、花香"))
        assertTrue(text.contains("总时长: 2分15秒"))
        assertTrue(text.contains("[1] 闷蒸 | 30秒 | 45ml"))
        assertTrue(text.contains("[2] 注水 | 1分45秒 | 195ml"))
        assertTrue(text.contains("| 88°C | 第二段注水"))
    }

    @Test
    fun `new format export should round trip through parse`() {
        val original = samplePourOverRecipe()
        val text = manager.exportRecipe(original, original.steps)

        val result = manager.parseRecipe(text)
        assertTrue("expected success, errors=${result.errors}", result.success)
        val parsed = result.recipe!!
        assertEquals(BrewMethod.POUR_OVER, parsed.method)
        assertEquals("测试手冲", parsed.name)
        assertEquals("V60 02", parsed.equipment)
        assertEquals("中细（C40 #22-24）", parsed.grindSize)
        assertEquals("埃塞俄比亚 耶加雪菲", parsed.beanSuggestion)
        assertEquals("浅烘", parsed.roastLevel)
        assertEquals("柑橘、花香", parsed.flavorTags)
        assertEquals(2, result.steps.size)
        assertEquals(0, result.steps[0].temperature)
        assertEquals(88, result.steps[1].temperature)
        assertEquals(105, result.steps[1].duration)
        assertEquals(195, result.steps[1].targetWater)
    }

    @Test
    fun `old format without new fields should still parse`() {
        val oldText = """
            滴落间Lab配方
            ---
            配方名: 旧版配方
            冲煮方式: POUR_OVER
            咖啡粉量: 15g
            粉水比: 1:16
            水温: 90°C
            总注水量: 240ml
            总时长: 150秒
            注水比例合计: 100%
            时长比例合计: 100%

            [1] 闷蒸 | 30秒 | 40ml | 水16.7% | 时20% | 闷蒸开始
            [2] 注水 | 120秒 | 200ml | 水83.3% | 时80% | 注水完成
        """.trimIndent()

        val result = manager.parseRecipe(oldText)
        assertTrue("expected success, errors=${result.errors}", result.success)
        assertEquals("旧版配方", result.recipe!!.name)
        assertEquals("", result.recipe!!.equipment)
        assertEquals("", result.recipe!!.beanSuggestion)
        assertEquals(2, result.steps.size)
        assertEquals(0, result.steps[0].temperature)
        assertEquals(120, result.steps[1].duration)
    }

    @Test
    fun `oldest format without water label should still parse`() {
        val oldText = """
            滴落间Lab配方
            ---
            配方名: 更旧配方
            冲煮方式: POUR_OVER
            咖啡粉量: 15g
            粉水比: 1:16
            水温: 90°C
            总注水量: 240ml
            总时长: 150秒
            注水比例合计: 100%
            时长比例合计: 100%

            [1] 闷蒸 | 30秒 | 40ml | 16.7% | 闷蒸开始
            [2] 注水 | 120秒 | 200ml | 83.3% | 注水完成
        """.trimIndent()

        val result = manager.parseRecipe(oldText)
        assertTrue("expected success, errors=${result.errors}", result.success)
        assertEquals(2, result.steps.size)
        assertEquals(40, result.steps[0].targetWater)
    }

    @Test
    fun `friendly duration formatting and parsing variants`() {
        assertEquals("0秒", RecipeFormatManager.formatFriendlyDuration(0))
        assertEquals("45秒", RecipeFormatManager.formatFriendlyDuration(45))
        assertEquals("1分45秒", RecipeFormatManager.formatFriendlyDuration(105))
        assertEquals("4分", RecipeFormatManager.formatFriendlyDuration(240))
        assertEquals("12小时", RecipeFormatManager.formatFriendlyDuration(43200))

        assertEquals(105, RecipeFormatManager.parseDurationText("1分45秒"))
        assertEquals(105, RecipeFormatManager.parseDurationText("1m45s"))
        assertEquals(105, RecipeFormatManager.parseDurationText("105秒"))
        assertEquals(105, RecipeFormatManager.parseDurationText("105"))
        assertEquals(43200, RecipeFormatManager.parseDurationText("12小时"))
        assertEquals(240, RecipeFormatManager.parseDurationText("4分"))
        assertNull(RecipeFormatManager.parseDurationText("abc"))
    }

    @Test
    fun `all brew methods should round trip`() {
        BrewMethod.entries.forEach { method ->
            val recipe = Recipe(
                name = "方法-${method.name}",
                method = method,
                coffeeWeight = 15f,
                waterRatio = "1:15",
                temperature = 92,
                steps = listOf(
                    RecipeStep(
                        sequence = 1,
                        phase = BrewPhase.POUR,
                        duration = 60,
                        targetWater = 225,
                        instruction = "测试步骤"
                    )
                )
            )
            val text = manager.exportRecipe(recipe, recipe.steps)
            val result = manager.parseRecipe(text)
            assertTrue("method ${method.name} failed: ${result.errors}", result.success)
            assertEquals(method, result.recipe!!.method)
            assertFalse(result.steps.isEmpty())
        }
    }

    private fun samplePourOverRecipe(): Recipe {
        val steps = listOf(
            RecipeStep(
                sequence = 1,
                phase = BrewPhase.BLOOM,
                duration = 30,
                targetWater = 45,
                waterRatio = 18.8f,
                durationRatio = 22.2f,
                instruction = "闷蒸开始"
            ),
            RecipeStep(
                sequence = 2,
                phase = BrewPhase.POUR,
                duration = 105,
                temperature = 88,
                targetWater = 195,
                waterRatio = 81.3f,
                durationRatio = 77.8f,
                instruction = "第二段注水"
            )
        )
        return Recipe(
            name = "测试手冲",
            method = BrewMethod.POUR_OVER,
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 92,
            preparation = "准备好滤杯滤纸，冲洗温杯，称取咖啡粉",
            equipment = "V60 02",
            grindSize = "中细（C40 #22-24）",
            beanSuggestion = "埃塞俄比亚 耶加雪菲",
            roastLevel = "浅烘",
            flavorTags = "柑橘、花香",
            steps = steps
        )
    }
}
