package com.driplab.app.core.recipe

import com.driplab.app.domain.model.FrenchPressRecipe
import javax.inject.Inject

data class FrenchPressImportResult(
    val success: Boolean,
    val recipe: FrenchPressRecipe? = null,
    val errors: List<String> = emptyList()
)

class FrenchPressRecipeFormatManager @Inject constructor() {

    fun exportRecipe(recipe: FrenchPressRecipe): String = buildString {
        appendLine("滴落间Lab·法压壶配方")
        appendLine("---")
        appendLine("配方名: ${recipe.name}")
        appendLine("冲煮方式: FRENCH_PRESS")
        appendLine("咖啡粉量: ${formatNumber(recipe.coffeeWeight)}g")
        appendLine("粉水比: ${recipe.waterRatio}")
        appendLine("总水量: ${recipe.totalWater}ml")
        appendLine("水温: ${recipe.waterTemperature}°C")
        if (recipe.grindSize.isNotBlank()) appendLine("研磨度: ${recipe.grindSize}")
        appendLine("注水时间: ${formatDuration(recipe.pourSeconds)}")
        appendLine("浸泡时间: ${formatDuration(recipe.steepSeconds)}")
        appendLine("下压时间: ${formatDuration(recipe.pressSeconds)}")
        if (recipe.equipment.isNotBlank()) appendLine("器具: ${recipe.equipment}")
        if (recipe.preparation.isNotBlank()) appendLine("准备阶段: ${recipe.preparation}")
        if (recipe.beanSuggestion.isNotBlank()) appendLine("建议用豆: ${recipe.beanSuggestion}")
        if (recipe.roastLevel.isNotBlank()) appendLine("烘焙度: ${recipe.roastLevel}")
        if (recipe.flavorTags.isNotBlank()) appendLine("风味: ${recipe.flavorTags}")
    }.trimEnd()

    fun parseRecipe(text: String): FrenchPressImportResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return FrenchPressImportResult(false, errors = listOf("导入文本为空"))
        }
        if (lines.first() != HEADER) {
            return FrenchPressImportResult(false, errors = listOf("首行必须为「$HEADER」"))
        }
        val fields = mutableMapOf<String, String>()
        lines.drop(1).forEach { line ->
            if (line == "---") return@forEach
            val idx = line.indexOfFirst { it == ':' || it == '：' }
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (key.isNotEmpty()) fields[key] = value
            }
        }
        val errors = mutableListOf<String>()
        val name = fields["配方名"].orEmpty().trim()
        if (name.isEmpty()) errors.add("缺少配方名")
        val coffeeWeight = fields["咖啡粉量"]?.let { parseNumber(it) }
        if (coffeeWeight == null || coffeeWeight <= 0f) errors.add("咖啡粉量格式错误")
        val waterRatio = fields["粉水比"].orEmpty().trim()
        if (!RATIO_REGEX.matches(waterRatio)) errors.add("粉水比格式错误（应为 1:数字）")
        val waterTemperature = fields["水温"]?.let { parseNumber(it)?.toInt() }
        if (waterTemperature == null || waterTemperature !in 1..100) errors.add("水温格式错误")
        val pourSeconds = fields["注水时间"]?.let { parseDurationSeconds(it) } ?: 30
        if (pourSeconds <= 0) errors.add("注水时间格式错误")
        val steepSeconds = fields["浸泡时间"]?.let { parseDurationSeconds(it) }
        if (steepSeconds == null || steepSeconds <= 0) errors.add("浸泡时间格式错误")
        val pressSeconds = fields["下压时间"]?.let { parseDurationSeconds(it) } ?: 20
        if (pressSeconds < 0) errors.add("下压时间格式错误")

        if (errors.isNotEmpty()) {
            return FrenchPressImportResult(false, errors = errors)
        }
        return FrenchPressImportResult(
            success = true,
            recipe = FrenchPressRecipe(
                name = name,
                coffeeWeight = coffeeWeight ?: 15f,
                waterRatio = waterRatio,
                waterTemperature = waterTemperature ?: 92,
                grindSize = fields["研磨度"].orEmpty(),
                pourSeconds = pourSeconds,
                steepSeconds = steepSeconds ?: 240,
                pressSeconds = pressSeconds,
                preparation = fields["准备阶段"].orEmpty(),
                equipment = fields["器具"].orEmpty(),
                beanSuggestion = fields["建议用豆"].orEmpty(),
                roastLevel = fields["烘焙度"].orEmpty(),
                flavorTags = fields["风味"].orEmpty(),
                isDefault = false
            )
        )
    }

    companion object {
        const val HEADER = "滴落间Lab·法压壶配方"
        private val RATIO_REGEX = Regex("""^1:\d+(\.\d+)?$""")

        fun formatDuration(seconds: Int): String {
            if (seconds < 60) return "${seconds}秒"
            val m = seconds / 60
            val s = seconds % 60
            return if (s == 0) "${m}分" else "${m}分${s}秒"
        }

        fun parseDurationSeconds(raw: String): Int? {
            val text = raw.trim().lowercase().replace(" ", "")
            if (text.isEmpty()) return null
            text.toIntOrNull()?.let { return it }
            val minuteMatch = Regex("""(\d+)(?:分|分钟|m|min)""").find(text)
            val secondMatch = Regex("""(\d+)(?:秒|s|sec)""").find(text)
            val minutes = minuteMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            val seconds = secondMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (minutes == null && seconds == null) return null
            return (minutes ?: 0) * 60 + (seconds ?: 0)
        }

        private fun parseNumber(raw: String): Float? {
            val cleaned = raw.replace("g", "").replace("G", "").replace("°C", "").replace("℃", "").trim()
            return cleaned.toFloatOrNull()
        }

        private fun formatNumber(value: Float): String {
            return if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
        }
    }
}
