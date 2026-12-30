package com.driplab.app.ui.bean

import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BeanInfoField(
    val key: String,
    val label: String,
    val get: (CoffeeBeanEntity) -> String,
    val set: (CoffeeBeanEntity, String) -> CoffeeBeanEntity
)

object BeanInfoFields {
    private fun dateText(millis: Long): String =
        if (millis > 0L) SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis)) else ""

    private fun parseDate(text: String): Long {
        val t = text.trim()
        if (t.isEmpty()) return 0L
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { isLenient = false }.parse(t)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private val flavorSeparators = charArrayOf('、', ',', '，', ';', '；', '/', '|', '\n')

    val all: List<BeanInfoField> = listOf(
        BeanInfoField("brand", "品牌", { it.brand }, { e, v -> e.copy(brand = v.trim()) }),
        BeanInfoField("variety", "品种", { it.variety }, { e, v -> e.copy(variety = v.trim()) }),
        BeanInfoField("species", "豆种 / 型号 / 俗名", { it.species }, { e, v -> e.copy(species = v.trim()) }),
        BeanInfoField("roastLevel", "烘焙度", { it.roastLevel }, { e, v -> e.copy(roastLevel = v.trim()) }),
        BeanInfoField("processMethod", "处理法", { it.processMethod }, { e, v -> e.copy(processMethod = v.trim()) }),
        BeanInfoField(
            "flavors", "风味描述",
            { CoffeeBeanUtils.parseFlavors(it.flavors).joinToString("、") },
            { e, v -> e.copy(flavors = CoffeeBeanUtils.encodeFlavors(v.split(*flavorSeparators))) }
        ),
        BeanInfoField("purchaseDate", "购买时间", { dateText(it.purchaseDate) }, { e, v -> e.copy(purchaseDate = parseDate(v)) }),
        BeanInfoField("roastDate", "烘焙时间", { dateText(it.roastDate) }, { e, v -> e.copy(roastDate = parseDate(v)) }),
        BeanInfoField("shelfLife", "保质期", { it.shelfLife }, { e, v -> e.copy(shelfLife = v.trim()) }),
        BeanInfoField("standardCode", "产品标准代码", { it.standardCode }, { e, v -> e.copy(standardCode = v.trim()) }),
        BeanInfoField("licenseNumber", "生产许可证编号", { it.licenseNumber }, { e, v -> e.copy(licenseNumber = v.trim()) }),
        BeanInfoField("producer", "生产商", { it.producer }, { e, v -> e.copy(producer = v.trim()) }),
        BeanInfoField("producerAddress", "生产商地址", { it.producerAddress }, { e, v -> e.copy(producerAddress = v.trim()) }),
        BeanInfoField("region", "产区", { it.region }, { e, v -> e.copy(region = v.trim()) }),
        BeanInfoField("origin", "产地", { it.origin }, { e, v -> e.copy(origin = v.trim()) }),
        BeanInfoField("processingStation", "处理站", { it.processingStation }, { e, v -> e.copy(processingStation = v.trim()) }),
        BeanInfoField("roaster", "烘焙商", { it.roaster }, { e, v -> e.copy(roaster = v.trim()) }),
        BeanInfoField("storageLocation", "存储位置", { it.storageLocation }, { e, v -> e.copy(storageLocation = v.trim()) }),
        BeanInfoField(
            "brewSuggestions", "建议冲煮方案",
            { CoffeeBeanUtils.parseSuggestions(it.brewSuggestions).joinToString("\n") },
            { e, v -> e.copy(brewSuggestions = CoffeeBeanUtils.encodeSuggestions(v.split('\n'))) }
        ),
        BeanInfoField("note", "备注", { it.note }, { e, v -> e.copy(note = v.trim()) })
    )

    fun byKey(key: String): BeanInfoField? = all.firstOrNull { it.key == key }

    fun apply(entity: CoffeeBeanEntity, overrides: Map<String, String>): CoffeeBeanEntity {
        var result = entity
        overrides.forEach { (key, value) ->
            byKey(key)?.let { spec -> result = spec.set(result, value) }
        }
        return result
    }

    fun diffs(existing: CoffeeBeanEntity, imported: CoffeeBeanEntity): List<Triple<BeanInfoField, String, String>> =
        all.mapNotNull { spec ->
            val a = spec.get(existing)
            val b = spec.get(imported)
            if (a != b) Triple(spec, a, b) else null
        }
}
