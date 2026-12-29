package com.driplab.app.data

import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.RecipeEntity
import com.driplab.app.core.database.entity.RecipeStepEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PresetRecipeInitializer @Inject constructor() {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.recipeDao()
            val presets = listOf(
                createOnePour(),
                createThreeStage(),
                createThreeStage23g(),
                createFourStage(),
                createKasuya46(),
                createWangCeFourStage()
            )
            // 首批安装：全部插入；已有预设：仅补插缺失的新预设，不覆盖用户编辑过的预设
            if (dao.countPresets() == 0) {
                presets.forEach { insertPreset(dao, it) }
            } else {
                val newPreset = createThreeStage23g()
                if (dao.countPresetByName(newPreset.first.name, newPreset.first.method) == 0) {
                    insertPreset(dao, newPreset)
                }
            }
            upgradePresetInstructions(dao)
        }
    }

    // 将仍为旧默认文案的预设步骤更新为带累计注水量的新文案，用户改过的步骤原样保留
    private suspend fun upgradePresetInstructions(dao: RecipeDao) {
        val upgrades = legacyInstructionUpgrades()
        dao.getDefaultRecipesWithSteps("POUR_OVER").forEach { preset ->
            val updated = preset.steps.mapNotNull { step ->
                upgrades[step.instruction]?.let { step.copy(instruction = it) }
            }
            if (updated.isNotEmpty()) {
                dao.insertSteps(updated)
            }
        }
    }

    private fun legacyInstructionUpgrades(): Map<String, String> = mapOf(
        // 一刀流
        "闷蒸阶段开始，缓慢注入40g水，让咖啡粉充分浸润" to "闷蒸阶段开始，缓慢注入40g水，目前注水到40g，让咖啡粉充分浸润",
        "一次性持续注水至目标水量，保持水流稳定，等待滴滤完成" to "一次性持续注水至目标水量，目前注水到240g，保持水流稳定，等待滴滤完成",
        // 三段式手冲
        "闷蒸开始，缓慢注入45g水，等待30秒，让咖啡粉释放气体" to "闷蒸开始，缓慢注入45g水，目前注水到45g，等待30秒，让咖啡粉释放气体",
        "第一段注水，绕圈注入70g水，形成咖啡液的骨架结构" to "第一段注水，绕圈注入70g水，目前注水到115g，形成咖啡液的骨架结构",
        "第二段注水，继续绕圈注入70g水，萃取咖啡的甜感与层次" to "第二段注水，继续绕圈注入70g水，目前注水到185g，萃取咖啡的甜感与层次",
        "最后一段注水，注入55g水，等待咖啡液自然滴落完成" to "最后一段注水，注入55g水，目前注水到240g，等待咖啡液自然滴落完成",
        // 三段式手冲·23g
        "闷蒸开始，缓慢注入69g水，等待30秒，让咖啡粉充分排气" to "闷蒸开始，缓慢注入69g水，目前注水到69g，等待30秒，让咖啡粉充分排气",
        "第一段注水，绕圈注入92g水，建立咖啡液的风味骨架" to "第一段注水，绕圈注入92g水，目前注水到161g，建立咖啡液的风味骨架",
        "第二段注水，继续绕圈注入92g水，萃取甜感与层次" to "第二段注水，继续绕圈注入92g水，目前注水到253g，萃取甜感与层次",
        "最后一段注水，注入115g水，等待咖啡液自然滴落完成" to "最后一段注水，注入115g水，目前注水到368g，等待咖啡液自然滴落完成",
        // 四段式
        "闷蒸开始，注入45g水，等待30秒" to "闷蒸开始，注入45g水，目前注水到45g，等待30秒",
        "第一段注水，绕圈注入50g水，为萃取建立基础" to "第一段注水，绕圈注入50g水，目前注水到95g，为萃取建立基础",
        "第二段注水，继续注入50g水，释放咖啡的香气与甜感" to "第二段注水，继续注入50g水，目前注水到145g，释放咖啡的香气与甜感",
        "第三段注水，注入50g水，丰富口感层次" to "第三段注水，注入50g水，目前注水到195g，丰富口感层次",
        "最后一段注水，注入45g水，等待咖啡液完全滴落" to "最后一段注水，注入45g水，目前注水到240g，等待咖啡液完全滴落",
        // 粕谷哲·46手冲法
        "第一段注水，注入45g水，这决定了咖啡的酸度与甜度的平衡" to "第一段注水，注入45g水，目前注水到45g，这决定了咖啡的酸度与甜度的平衡",
        "第二段注水，注入45g水，这决定了咖啡的甜度表现" to "第二段注水，注入45g水，目前注水到90g，这决定了咖啡的甜度表现",
        "第三段注水，注入30g水，决定咖啡的口感强度" to "第三段注水，注入30g水，目前注水到120g，决定咖啡的口感强度",
        "第四段注水，注入30g水，后段低温注水，减少杂味" to "第四段注水，注入30g水，目前注水到150g，后段低温注水，减少杂味",
        "最后一段注入75g水，等待咖啡液滴滤完成" to "最后一段注入75g水，目前注水到225g，等待咖啡液滴滤完成",
        // 王策·四段式手法
        "闷蒸开始，注入35g水，等待35秒，唤醒咖啡风味" to "闷蒸开始，注入35g水，目前注水到35g，等待35秒，唤醒咖啡风味",
        "第一段注水，绕圈注入50g水，提升香气的释放" to "第一段注水，绕圈注入50g水，目前注水到85g，提升香气的释放",
        "第二段注水，注入60g水，支撑咖啡的整体结构" to "第二段注水，注入60g水，目前注水到145g，支撑咖啡的整体结构",
        "第三段注水，注入40g水，完成层次收尾" to "第三段注水，注入40g水，目前注水到185g，完成层次收尾",
        "最后一段注水，注入40g水，让水流自然滴落完毕" to "最后一段注水，注入40g水，目前注水到225g，让水流自然滴落完毕"
    )

    private suspend fun insertPreset(
        dao: RecipeDao,
        preset: Pair<RecipeEntity, List<RecipeStepEntity>>
    ) {
        val (recipe, steps) = preset
        val recipeId = dao.insertRecipe(recipe)
        val totalDuration = steps.sumOf { it.duration }
        val stepsWithRatio = steps.map { step ->
            step.copy(
                recipeId = recipeId,
                waterRatio = calculateWaterRatio(step.targetWater, recipe),
                durationRatio = if (totalDuration > 0) step.duration.toFloat() / totalDuration * 100f else 0f
            )
        }
        dao.insertSteps(stepsWithRatio)
    }

    private fun calculateWaterRatio(targetWater: Int, recipe: RecipeEntity): Float {
        val ratioNum = recipe.waterRatio.replace("1:", "").toFloatOrNull() ?: 15f
        val totalWater = recipe.coffeeWeight * ratioNum
        if (totalWater <= 0f) return 0f
        return (targetWater.toFloat() / totalWater * 100f)
    }

    private fun createOnePour(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "一刀流",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 90,
            preparation = "准备好 V60 02 滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 90°C 热水",
            equipment = "V60 02",
            grindSize = "中细（白砂糖粗细 / C40 #22-24）",
            beanSuggestion = "埃塞俄比亚 耶加雪菲 水洗",
            roastLevel = "浅烘",
            flavorTags = "柑橘、茉莉、红茶",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 40, instruction = "闷蒸阶段开始，缓慢注入40g水，目前注水到40g，让咖啡粉充分浸润"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 120, targetWater = 200, instruction = "一次性持续注水至目标水量，目前注水到240g，保持水流稳定，等待滴滤完成")
        )
    }

    private fun createThreeStage(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "三段式手冲",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 90,
            preparation = "准备好 V60 01 滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 90°C 热水",
            equipment = "V60 01",
            grindSize = "中细（C40 #23-25）",
            beanSuggestion = "哥伦比亚 慧兰 水洗",
            roastLevel = "中烘",
            flavorTags = "焦糖、坚果、柑橘",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 45, instruction = "闷蒸开始，缓慢注入45g水，目前注水到45g，等待30秒，让咖啡粉释放气体"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 35, targetWater = 70, instruction = "第一段注水，绕圈注入70g水，目前注水到115g，形成咖啡液的骨架结构"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 35, targetWater = 70, instruction = "第二段注水，继续绕圈注入70g水，目前注水到185g，萃取咖啡的甜感与层次"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "WAIT", duration = 45, targetWater = 55, instruction = "最后一段注水，注入55g水，目前注水到240g，等待咖啡液自然滴落完成")
        )
    }

    private fun createThreeStage23g(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "三段式手冲·23g",
            method = "POUR_OVER",
            coffeeWeight = 23f,
            waterRatio = "1:16",
            temperature = 92,
            preparation = "准备好 V60 02 滤杯与滤纸，冲洗滤纸并温杯，称取 23g 咖啡粉，烧好 92°C 热水",
            equipment = "V60 02",
            grindSize = "中细（C40 #24-26）",
            beanSuggestion = "哥伦比亚 慧兰 水洗",
            roastLevel = "中烘",
            flavorTags = "焦糖、坚果、柑橘",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 69, instruction = "闷蒸开始，缓慢注入69g水，目前注水到69g，等待30秒，让咖啡粉充分排气"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 35, targetWater = 92, instruction = "第一段注水，绕圈注入92g水，目前注水到161g，建立咖啡液的风味骨架"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 35, targetWater = 92, instruction = "第二段注水，继续绕圈注入92g水，目前注水到253g，萃取甜感与层次"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "WAIT", duration = 45, targetWater = 115, instruction = "最后一段注水，注入115g水，目前注水到368g，等待咖啡液自然滴落完成")
        )
    }

    private fun createFourStage(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "四段式",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 90,
            preparation = "准备好蛋糕滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 90°C 热水",
            equipment = "蛋糕滤杯 02",
            grindSize = "中细（白砂糖粗细）",
            beanSuggestion = "巴西 喜拉多 日晒",
            roastLevel = "中深烘",
            flavorTags = "坚果、可可、黑糖",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 45, instruction = "闷蒸开始，注入45g水，目前注水到45g，等待30秒"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 25, targetWater = 50, instruction = "第一段注水，绕圈注入50g水，目前注水到95g，为萃取建立基础"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 25, targetWater = 50, instruction = "第二段注水，继续注入50g水，目前注水到145g，释放咖啡的香气与甜感"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "POUR", duration = 25, targetWater = 50, instruction = "第三段注水，注入50g水，目前注水到195g，丰富口感层次"),
            RecipeStepEntity(recipeId = 0, sequence = 5, phase = "WAIT", duration = 40, targetWater = 45, instruction = "最后一段注水，注入45g水，目前注水到240g，等待咖啡液完全滴落")
        )
    }

    private fun createKasuya46(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "粕谷哲·46手冲法",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:15",
            temperature = 92,
            preparation = "准备好 V60 02 滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 92°C 热水并备好 88°C 后段用水",
            equipment = "V60 02",
            grindSize = "中粗（粗砂糖粗细 / C40 #26-28）",
            beanSuggestion = "哥斯达黎加 塔拉珠 蜜处理",
            roastLevel = "浅中烘",
            flavorTags = "莓果、蜂蜜、乌龙茶",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "POUR", duration = 45, targetWater = 45, instruction = "第一段注水，注入45g水，目前注水到45g，这决定了咖啡的酸度与甜度的平衡"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 45, targetWater = 45, instruction = "第二段注水，注入45g水，目前注水到90g，这决定了咖啡的甜度表现"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 45, targetWater = 30, instruction = "第三段注水，注入30g水，目前注水到120g，决定咖啡的口感强度"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "POUR", duration = 45, temperature = 88, targetWater = 30, instruction = "第四段注水，注入30g水，目前注水到150g，后段低温注水，减少杂味"),
            RecipeStepEntity(recipeId = 0, sequence = 5, phase = "WAIT", duration = 45, temperature = 88, targetWater = 75, instruction = "最后一段注入75g水，目前注水到225g，等待咖啡液滴滤完成")
        )
    }

    private fun createWangCeFourStage(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "王策·四段式手法",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:15",
            temperature = 92,
            preparation = "准备好 Origami 折纸滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 92°C 热水",
            equipment = "Origami 折纸滤杯 01",
            grindSize = "中细（C40 #24-26）",
            beanSuggestion = "巴拿马 波奎特 水洗",
            roastLevel = "浅中烘",
            flavorTags = "花香、柑橘、奶油",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 35, targetWater = 35, instruction = "闷蒸开始，注入35g水，目前注水到35g，等待35秒，唤醒咖啡风味"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 45, targetWater = 50, instruction = "第一段注水，绕圈注入50g水，目前注水到85g，提升香气的释放"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 45, targetWater = 60, instruction = "第二段注水，注入60g水，目前注水到145g，支撑咖啡的整体结构"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "POUR", duration = 45, targetWater = 40, instruction = "第三段注水，注入40g水，目前注水到185g，完成层次收尾"),
            RecipeStepEntity(recipeId = 0, sequence = 5, phase = "WAIT", duration = 45, targetWater = 40, instruction = "最后一段注水，注入40g水，目前注水到225g，让水流自然滴落完毕")
        )
    }
}
