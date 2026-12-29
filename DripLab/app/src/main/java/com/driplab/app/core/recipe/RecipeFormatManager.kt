package com.driplab.app.core.recipe

import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewPhase
import com.driplab.app.domain.model.Recipe
import com.driplab.app.domain.model.RecipeStep
import java.text.DecimalFormat
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedRecipeStep(
    val sequence: Int,
    val phase: BrewPhase,
    val duration: Int,
    val temperature: Int = 0,
    val targetWater: Int,
    val waterRatio: Float,
    val durationRatio: Float,
    val instruction: String
)

data class ImportResult(
    val success: Boolean,
    val recipe: Recipe? = null,
    val steps: List<ParsedRecipeStep> = emptyList(),
    val errors: List<String> = emptyList()
)

@Singleton
class RecipeFormatManager @Inject constructor() {

    private val df = DecimalFormat("#.#")

    fun exportRecipe(recipe: Recipe, steps: List<RecipeStep>): String {
        val sb = StringBuilder()
        sb.appendLine("滴落间Lab配方")
        sb.appendLine("---")
        sb.appendLine("配方名: ${recipe.name}")
        sb.appendLine("冲煮方式: ${recipe.method.name}")
        sb.appendLine("咖啡粉量: ${df.format(recipe.coffeeWeight)}g")
        sb.appendLine("粉水比: ${recipe.waterRatio}")
        sb.appendLine("水温: ${recipe.temperature}°C")
        if (recipe.preparation.isNotBlank()) sb.appendLine("准备阶段: ${recipe.preparation}")
        if (recipe.equipment.isNotBlank()) sb.appendLine("器具: ${recipe.equipment}")
        if (recipe.grindSize.isNotBlank()) sb.appendLine("研磨度: ${recipe.grindSize}")
        if (recipe.beanSuggestion.isNotBlank()) sb.appendLine("建议用豆: ${recipe.beanSuggestion}")
        if (recipe.roastLevel.isNotBlank()) sb.appendLine("烘焙度: ${recipe.roastLevel}")
        if (recipe.flavorTags.isNotBlank()) sb.appendLine("风味: ${recipe.flavorTags}")

        val ratioNum = recipe.waterRatio.replace("1:", "").toFloatOrNull() ?: 15f
        val totalWater = (recipe.coffeeWeight * ratioNum).toInt()
        sb.appendLine("总注水量: ${totalWater}ml")

        val totalDuration = steps.sumOf { it.duration }
        sb.appendLine("总时长: ${formatFriendlyDuration(totalDuration)}")

        val stepRatios = calculateWaterRatios(steps, totalWater)
        val ratioSum = stepRatios.sumOf { it.toDouble() }.toFloat()
        sb.appendLine("注水比例合计: ${df.format(ratioSum)}%")

        val durationRatios = calculateDurationRatios(steps, totalDuration)
        val durSum = durationRatios.sumOf { it.toDouble() }.toFloat()
        sb.appendLine("时长比例合计: ${df.format(durSum)}%")
        sb.appendLine()

        steps.forEachIndexed { index, step ->
            val wRatio = stepRatios.getOrElse(index) { 0f }
            val dRatio = durationRatios.getOrElse(index) { 0f }
            val tempSegment = if (step.temperature > 0) " | ${step.temperature}°C" else ""
            sb.appendLine("[${step.sequence}] ${phaseLabel(step.phase)} | ${formatFriendlyDuration(step.duration)} | ${step.targetWater}ml | 水${df.format(wRatio)}% | 时${df.format(dRatio)}%$tempSegment | ${step.instruction}")
        }

        return sb.toString()
    }

    fun parseRecipe(text: String): ImportResult {
        val errors = mutableListOf<String>()
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") }

        if (lines.isEmpty() || lines.first() != "滴落间Lab配方") {
            return ImportResult(false, errors = listOf("格式错误：第一行应为「滴落间Lab配方」"))
        }

        val headerEnd = lines.indexOf("---")
        if (headerEnd < 0) {
            return ImportResult(false, errors = listOf("格式错误：缺少分隔符「---」"))
        }

        val headerLines = lines.take(headerEnd + 1)
        val stepLines = lines.drop(headerEnd + 1).filter { it.startsWith("[") }

        val name = extractValue(headerLines, "配方名")
        val methodStr = extractValue(headerLines, "冲煮方式")
        val coffeeWeightStr = extractValue(headerLines, "咖啡粉量")
        val waterRatioStr = extractValue(headerLines, "粉水比")
        val temperatureStr = extractValue(headerLines, "水温")
        val totalWaterStr = extractValue(headerLines, "总注水量")
        val totalDurationStr = extractValue(headerLines, "总时长")

        if (name.isNullOrBlank()) errors.add("缺少配方名")
        if (methodStr.isNullOrBlank()) errors.add("缺少冲煮方式")
        if (coffeeWeightStr.isNullOrBlank()) errors.add("缺少咖啡粉量")
        if (waterRatioStr.isNullOrBlank()) errors.add("缺少粉水比")
        if (temperatureStr.isNullOrBlank()) errors.add("缺少水温")

        val method = when (methodStr?.uppercase()) {
            "POUR_OVER" -> BrewMethod.POUR_OVER
            "IMMERSION" -> BrewMethod.IMMERSION
            "ESPRESSO" -> BrewMethod.ESPRESSO
            "AERO_PRESS" -> BrewMethod.AERO_PRESS
            "FRENCH_PRESS" -> BrewMethod.FRENCH_PRESS
            "MOKA_POT" -> BrewMethod.MOKA_POT
            "COLD_BREW" -> BrewMethod.COLD_BREW
            "SIPHON" -> BrewMethod.SIPHON
            "PORTABLE_COFFEE" -> BrewMethod.PORTABLE_COFFEE
            else -> {
                errors.add("不支持的冲煮方式: $methodStr")
                BrewMethod.POUR_OVER
            }
        }

        val coffeeWeight = coffeeWeightStr?.replace("g", "")?.toFloatOrNull() ?: 0f
        val temperature = temperatureStr?.replace("°C", "")?.replace("℃", "")?.toIntOrNull() ?: 0
        val totalWater = totalWaterStr?.replace("ml", "")?.toIntOrNull() ?: 0
        val totalDuration = parseDurationText(totalDurationStr.orEmpty()) ?: 0

        if (coffeeWeight <= 0f) errors.add("咖啡粉量无效")
        if (waterRatioStr.isNullOrBlank() || !waterRatioStr.matches(Regex("1:\\d+(\\.\\d+)?"))) errors.add("粉水比格式无效，应为1:xx")
        if (temperature <= 0) errors.add("水温无效")

        val ratioNum = waterRatioStr?.replace("1:", "")?.toFloatOrNull() ?: 0f
        val expectedTotalWater = (coffeeWeight * ratioNum).toInt()
        if (expectedTotalWater > 0 && totalWater > 0 && Math.abs(expectedTotalWater - totalWater) > 5) {
            errors.add("总注水量不匹配：咖啡粉量${coffeeWeight}g × 粉水比${waterRatioStr} = ${expectedTotalWater}ml，但声明为${totalWater}ml")
        }

        val parsedSteps = mutableListOf<ParsedRecipeStep>()
        val newFormatPattern = Regex("""\[(\d+)]\s*(.+?)\s*\|\s*(.+?)\s*\|\s*(\d+)ml\s*\|\s*水([\d.]+)%\s*\|\s*时([\d.]+)%\s*(?:\|\s*(\d+)°C\s*)?\|\s*(.+)""")
        val oldFormatPattern = Regex("""\[(\d+)]\s*(.+?)\s*\|\s*(.+?)\s*\|\s*(\d+)ml\s*\|\s*([\d.]+)%\s*\|\s*(.+)""")

        for ((idx, line) in stepLines.withIndex()) {
            val newMatch = newFormatPattern.matchEntire(line)
            if (newMatch != null) {
                val (seqStr, phaseStr, durationStr, waterStr, ratioStr, durRatioStr, tempStr, instruction) = newMatch.destructured
                val duration = parseDurationText(durationStr)
                if (duration == null) {
                    errors.add("第${idx + 1}步时长格式无效: $durationStr")
                } else {
                    parseStepLine(idx, seqStr, phaseStr, duration, waterStr, ratioStr, durRatioStr, tempStr, instruction, totalWater, totalDuration, errors, parsedSteps)
                }
            } else {
                val oldMatch = oldFormatPattern.matchEntire(line)
                if (oldMatch != null) {
                    val (seqStr, phaseStr, durationStr, waterStr, ratioStr, instruction) = oldMatch.destructured
                    val duration = parseDurationText(durationStr)
                    if (duration == null) {
                        errors.add("第${idx + 1}步时长格式无效: $durationStr")
                    } else {
                        parseStepLine(idx, seqStr, phaseStr, duration, waterStr, ratioStr, null, null, instruction, totalWater, totalDuration, errors, parsedSteps)
                    }
                } else {
                    errors.add("第${idx + 1}步格式错误: $line")
                }
            }
        }

        if (parsedSteps.isEmpty()) {
            errors.add("没有解析到任何步骤")
        } else {
            val ratioSum = parsedSteps.sumOf { it.waterRatio.toDouble() }.toFloat()
            if (Math.abs(ratioSum - 100f) > 3f) {
                errors.add("注水比例合计${df.format(ratioSum)}%，偏离100%超过3%")
            }
            val durRatioSum = parsedSteps.sumOf { it.durationRatio.toDouble() }.toFloat()
            if (durRatioSum > 0f && Math.abs(durRatioSum - 100f) > 3f) {
                errors.add("时长比例合计${df.format(durRatioSum)}%，偏离100%超过3%")
            }
        }

        if (errors.isNotEmpty()) {
            return ImportResult(false, errors = errors)
        }

        val recipe = Recipe(
            name = name ?: "导入配方",
            method = method,
            coffeeWeight = coffeeWeight,
            waterRatio = waterRatioStr ?: "1:15",
            temperature = temperature,
            preparation = extractValue(headerLines, "准备阶段").orEmpty(),
            equipment = extractValue(headerLines, "器具").orEmpty(),
            grindSize = extractValue(headerLines, "研磨度").orEmpty(),
            beanSuggestion = extractValue(headerLines, "建议用豆").orEmpty(),
            roastLevel = extractValue(headerLines, "烘焙度").orEmpty(),
            flavorTags = extractValue(headerLines, "风味").orEmpty(),
            isDefault = false
        )

        return ImportResult(true, recipe = recipe, steps = parsedSteps)
    }

    private fun parseStepLine(
        idx: Int,
        seqStr: String,
        phaseStr: String,
        duration: Int,
        waterStr: String,
        ratioStr: String,
        durRatioStr: String?,
        tempStr: String?,
        instruction: String,
        totalWater: Int,
        totalDuration: Int,
        errors: MutableList<String>,
        parsedSteps: MutableList<ParsedRecipeStep>
    ) {
        val phase = when (phaseStr.trim()) {
            "闷蒸" -> BrewPhase.BLOOM
            "注水" -> BrewPhase.POUR
            "等待", "滴滤" -> BrewPhase.WAIT
            "浸泡" -> BrewPhase.STEEP
            "压滤" -> BrewPhase.PRESS
            else -> {
                errors.add("第${idx + 1}步阶段类型无效: $phaseStr")
                BrewPhase.POUR
            }
        }
        val seq = seqStr.toIntOrNull() ?: 0
        val temperature = tempStr?.toIntOrNull() ?: 0
        val targetWater = waterStr.toIntOrNull() ?: 0
        val waterRatio = ratioStr.toFloatOrNull() ?: 0f

        if (totalWater > 0 && targetWater > 0) {
            val calcRatio = targetWater.toFloat() / totalWater * 100f
            if (Math.abs(calcRatio - waterRatio) > 2f) {
                errors.add("第${idx + 1}步：注水量${targetWater}ml / 总水量${totalWater}ml = ${df.format(calcRatio)}%，但声明为${waterRatio}%")
            }
        }

        val durationRatio = if (durRatioStr != null) {
            val dRatio = durRatioStr.toFloatOrNull() ?: 0f
            if (totalDuration > 0 && duration > 0) {
                val calcDRatio = duration.toFloat() / totalDuration * 100f
                if (Math.abs(calcDRatio - dRatio) > 2f) {
                    errors.add("第${idx + 1}步：时长${duration}秒 / 总时长${totalDuration}秒 = ${df.format(calcDRatio)}%，但声明为${dRatio}%")
                }
            }
            dRatio
        } else {
            if (totalDuration > 0) duration.toFloat() / totalDuration * 100f else 0f
        }

        parsedSteps.add(
            ParsedRecipeStep(
                sequence = seq,
                phase = phase,
                duration = duration,
                temperature = temperature,
                targetWater = targetWater,
                waterRatio = waterRatio,
                durationRatio = durationRatio,
                instruction = instruction.trim()
            )
        )
    }

    private fun phaseLabel(phase: BrewPhase): String = when (phase) {
        BrewPhase.BLOOM -> "闷蒸"
        BrewPhase.POUR -> "注水"
        BrewPhase.WAIT -> "等待"
        BrewPhase.STEEP -> "浸泡"
        BrewPhase.PRESS -> "压滤"
        else -> phase.name
    }

    private fun calculateWaterRatios(steps: List<RecipeStep>, totalWater: Int): List<Float> {
        if (totalWater <= 0) return steps.map { 0f }
        return steps.map { step ->
            val ratio = step.targetWater.toFloat() / totalWater * 100f
            if (step.waterRatio > 0f) step.waterRatio else ratio
        }
    }

    private fun calculateDurationRatios(steps: List<RecipeStep>, totalDuration: Int): List<Float> {
        if (totalDuration <= 0) return steps.map { 0f }
        return steps.map { step ->
            val ratio = step.duration.toFloat() / totalDuration * 100f
            if (step.durationRatio > 0f) step.durationRatio else ratio
        }
    }

    fun recalculateSteps(
        parsedSteps: List<ParsedRecipeStep>,
        newCoffeeWeight: Float,
        waterRatioStr: String,
        originalTotalDuration: Int
    ): List<RecipeStep> {
        val ratioNum = waterRatioStr.replace("1:", "").toFloatOrNull() ?: 15f
        val newTotalWater = (newCoffeeWeight * ratioNum).toInt()

        val originalTotalWater = parsedSteps.sumOf { it.targetWater }
        val scaleFactor = if (originalTotalWater > 0) newTotalWater.toFloat() / originalTotalWater else 1f
        val newTotalDuration = (originalTotalDuration * scaleFactor).toInt()

        return parsedSteps.map { parsed ->
            val newWater = (newTotalWater * parsed.waterRatio / 100f).toInt()
            val newDuration = if (parsed.durationRatio > 0f) {
                (newTotalDuration * parsed.durationRatio / 100f).toInt()
            } else {
                (parsed.duration * scaleFactor).toInt()
            }
            RecipeStep(
                sequence = parsed.sequence,
                phase = parsed.phase,
                duration = newDuration.coerceAtLeast(1),
                temperature = parsed.temperature,
                targetWater = newWater.coerceAtLeast(1),
                waterRatio = parsed.waterRatio,
                durationRatio = parsed.durationRatio,
                instruction = parsed.instruction
            )
        }
    }

    private fun extractValue(lines: List<String>, key: String): String? {
        for (line in lines) {
            if (line.startsWith("$key: ")) {
                return line.removePrefix("$key: ").trim()
            }
        }
        return null
    }

    companion object {
        /**
         * 秒 → 友好时间文本：45 → "45秒"，105 → "1分45秒"，43200 → "12小时"
         * 仅用于展示与导出，存储仍为秒
         */
        fun formatFriendlyDuration(totalSeconds: Int): String {
            if (totalSeconds <= 0) return "0秒"
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            val sb = StringBuilder()
            if (hours > 0) sb.append("${hours}小时")
            if (minutes > 0) sb.append("${minutes}分")
            if (seconds > 0 || sb.isEmpty()) sb.append("${seconds}秒")
            return sb.toString()
        }

        /**
         * 友好时间文本 → 秒：支持 "1分45秒"、"1m45s"、"105秒"、"105"、"12小时"
         */
        fun parseDurationText(raw: String): Int? {
            val s = raw.trim()
            if (s.isEmpty()) return null
            s.toIntOrNull()?.let { return it }
            val pattern = Regex("""(\d+)\s*(小时|时|h|分钟|分|m|秒|s)""")
            var total = 0
            var matched = false
            for (m in pattern.findAll(s)) {
                matched = true
                val n = m.groupValues[1].toIntOrNull() ?: return null
                total += when (m.groupValues[2].lowercase()) {
                    "小时", "时", "h" -> n * 3600
                    "分钟", "分", "m" -> n * 60
                    else -> n
                }
            }
            if (!matched) return null
            val leftover = s.replace(pattern, "").trim()
            if (leftover.isNotEmpty()) return null
            return total
        }
    }
}