package com.driplab.app.data

import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.entity.VietnameseDripRecipeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VietnameseDripPresetInitializer @Inject constructor() {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.vietnameseDripRecipeDao()
            presets().forEach { preset ->
                if (dao.countPresetByName(preset.name) == 0) {
                    dao.insertRecipe(preset)
                }
            }
        }
    }

    private fun presets(): List<VietnameseDripRecipeEntity> {
        val baseBean = "越南深烘罗布斯塔（烘后加奶油调味），或中原创意 4 号"
        val baseFlavor = "黑巧克力、奶糖、醇厚、低酸"
        val baseGrind = "细研磨，比细砂糖再细一档，比 V60 细、比意式粗，手摸像细盐（约细盐粒径，无目数标准）"
        val baseEquipment = "phin 金属滴滤壶，大号（6Q 约 120ml 出液量），配 300ml 以上玻璃杯一只 + 满冰杯一只"
        return listOf(
            VietnameseDripRecipeEntity(
                name = "越南滴滤 · 热萃冰饮（phin）",
                style = "热萃冰饮",
                equipment = baseEquipment,
                beanSuggestion = baseBean,
                roastLevel = "深烘",
                flavorTags = baseFlavor,
                coffeeWeight = 15f,
                waterRatio = "1:8.7",
                totalWaterGrams = 130,
                targetYieldMinMl = 90,
                targetYieldMaxMl = 100,
                grindSize = baseGrind,
                condensedMilkGrams = 20,
                iceNote = "满杯，占杯容三分之二以上，用大块老冰",
                toppingNote = "",
                waterTempMin = 93,
                waterTempMax = 95,
                bloomSeconds = 30,
                fillSeconds = 60,
                totalMinSeconds = 300,
                totalMaxSeconds = 420,
                preparation = "杯内放 20g 炼乳坐热水温杯；15g 咖啡粉装入滤仓轻振两三下；phin 盖子倒扣盛热水预热；准备满冰杯与大块老冰",
                isDefault = true
            ),
            VietnameseDripRecipeEntity(
                name = "越南滴滤 · 热饮",
                style = "热饮",
                equipment = "phin 金属滴滤壶，大号（6Q 约 120ml 出液量），配 300ml 以上玻璃杯一只",
                beanSuggestion = baseBean,
                roastLevel = "深烘",
                flavorTags = baseFlavor,
                coffeeWeight = 15f,
                waterRatio = "1:8",
                totalWaterGrams = 120,
                targetYieldMinMl = 90,
                targetYieldMaxMl = 90,
                grindSize = baseGrind,
                condensedMilkGrams = 15,
                iceNote = "不出冰，杯具用热水烫透",
                toppingNote = "",
                waterTempMin = 93,
                waterTempMax = 95,
                bloomSeconds = 30,
                fillSeconds = 60,
                totalMinSeconds = 300,
                totalMaxSeconds = 420,
                preparation = "杯内放 15g 炼乳，用热水把杯具烫透；15g 咖啡粉装入滤仓轻振两三下；phin 盖子倒扣盛热水预热",
                isDefault = true
            ),
            VietnameseDripRecipeEntity(
                name = "越南滴滤 · 黑咖啡（cà phê đen đá）",
                style = "黑咖啡",
                equipment = "phin 金属滴滤壶，大号（6Q 约 120ml 出液量），配 300ml 以上玻璃杯一只 + 冰杯",
                beanSuggestion = baseBean,
                roastLevel = "深烘",
                flavorTags = baseFlavor,
                coffeeWeight = 12f,
                waterRatio = "1:10.8",
                totalWaterGrams = 130,
                targetYieldMinMl = 90,
                targetYieldMaxMl = 100,
                grindSize = baseGrind,
                condensedMilkGrams = 0,
                iceNote = "不放炼乳，出液后直接浇冰，糖另配",
                toppingNote = "",
                waterTempMin = 93,
                waterTempMax = 95,
                bloomSeconds = 30,
                fillSeconds = 60,
                totalMinSeconds = 300,
                totalMaxSeconds = 420,
                preparation = "杯具烫热或备空杯；12g 咖啡粉装入滤仓轻振两三下；phin 盖子倒扣盛热水预热；准备冰块与糖",
                isDefault = true
            ),
            VietnameseDripRecipeEntity(
                name = "越南滴滤 · 鸡蛋咖啡（cà phê trứng）",
                style = "鸡蛋咖啡",
                equipment = "phin 金属滴滤壶，大号（6Q 约 120ml 出液量），配 300ml 以上玻璃杯一只",
                beanSuggestion = baseBean,
                roastLevel = "深烘",
                flavorTags = "黑巧克力、奶糖、蛋香、醇厚",
                coffeeWeight = 15f,
                waterRatio = "1:8",
                totalWaterGrams = 120,
                targetYieldMinMl = 90,
                targetYieldMaxMl = 90,
                grindSize = baseGrind,
                condensedMilkGrams = 10,
                iceNote = "热饮底，不出冰",
                toppingNote = "蛋霜：可生食蛋黄 2 个 + 白砂糖 1 勺 + 炼乳 1 勺，打到能堆叠、提起有尖角；蛋霜舀在热咖啡上，撒可可粉；不搅拌，从上往下喝",
                waterTempMin = 93,
                waterTempMax = 95,
                bloomSeconds = 30,
                fillSeconds = 60,
                totalMinSeconds = 300,
                totalMaxSeconds = 420,
                preparation = "杯内放 10g 炼乳坐热水温杯；15g 咖啡粉装入滤仓轻振；准备可生食蛋黄 2 个、白砂糖 1 勺、炼乳 1 勺打蛋霜",
                isDefault = true
            ),
            VietnameseDripRecipeEntity(
                name = "越南滴滤 · 盐咖啡（cà phê muối）",
                style = "盐咖啡",
                equipment = "phin 金属滴滤壶，大号（6Q 约 120ml 出液量），配 300ml 以上玻璃杯一只",
                beanSuggestion = baseBean,
                roastLevel = "深烘",
                flavorTags = "黑巧克力、奶盖、甜咸、醇厚",
                coffeeWeight = 15f,
                waterRatio = "1:8",
                totalWaterGrams = 120,
                targetYieldMinMl = 90,
                targetYieldMaxMl = 90,
                grindSize = baseGrind,
                condensedMilkGrams = 15,
                iceNote = "热饮底，不出冰",
                toppingNote = "咸奶盖：炼乳加盐打成咸奶盖（盐 ≤1g），铺在咖啡上；喝甜咸交界那一层",
                waterTempMin = 93,
                waterTempMax = 95,
                bloomSeconds = 30,
                fillSeconds = 60,
                totalMinSeconds = 300,
                totalMaxSeconds = 420,
                preparation = "杯内放 15g 炼乳坐热水温杯；15g 咖啡粉装入滤仓轻振；准备炼乳与盐（盐 ≤1g）打咸奶盖",
                isDefault = true
            )
        )
    }
}
