package com.driplab.app.data

import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.entity.PortableCoffeeRecipeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PortableCoffeePresetInitializer @Inject constructor() {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.portableCoffeeRecipeDao()
            val preset = PortableCoffeeRecipeEntity(
                name = "经典便携咖啡机 · 双份",
                equipment = "便携意式咖啡机（粉仓版，带粉碗与压粉勺）",
                beanSuggestion = "中深烘拼配（坚果可可调性）",
                roastLevel = "中深烘",
                flavorTags = "坚果、可可、焦糖、厚油脂",
                coffeeWeight = 15f,
                grindSize = "配套磨豆机 5–10 格起步（数字越大越粗）；无配套磨调到意式细、略粗于门店意式",
                waterTempMin = 90,
                waterTempMax = 92,
                waterMl = 70,
                targetYieldMinG = 25,
                targetYieldMaxG = 30,
                autoStopSeconds = 30,
                preparation = "1. 预热：空放一次热水冲一下粉仓、接杯，擦干粉碗；2. 装粉：有接粉环就用上，倒入15g咖啡粉，轻晃布粉，压粉勺垂直八成力压平整，上方留注水空隙，不要满装；3. 组装：粉仓定位卡好、旋紧到位；4. 加水：加70ml温水（92℃左右），盖好",
                isDefault = true
            )
            if (dao.countPresetByName(preset.name) == 0) {
                dao.insertRecipe(preset)
            }
        }
    }
}
