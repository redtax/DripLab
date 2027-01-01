package com.driplab.app.core.bean

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.io.Reader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BeanSharePayload(
    val version: Int = 1,
    val brand: String = "",
    val variety: String = "",
    val species: String = "",
    val roastLevel: String = "",
    val processMethod: String = "",
    val flavors: String = "",
    val purchaseDate: Long = 0L,
    val roastDate: Long = 0L,
    val shelfLife: String = "",
    val standardCode: String = "",
    val licenseNumber: String = "",
    val producer: String = "",
    val producerAddress: String = "",
    val region: String = "",
    val origin: String = "",
    val processingStation: String = "",
    val roaster: String = "",
    val totalGrams: Float = 0f,
    val usedGrams: Float = 0f,
    val remainingGrams: Float = 0f,
    val displayUnit: String = CoffeeBeanUtils.UNIT_GRAM,
    val storageLocation: String = "",
    val brewSuggestions: String = "",
    val note: String = "",
    val photos: List<String> = emptyList()
)

object BeanShareUtils {

    private const val DATA_ID = "bean-share-data"
    private const val SCRIPT_END = "</script>"
    private const val MAX_HTML_CHARS = 64L * 1024 * 1024
    private val DATA_REGEX = Regex("(?s)<script[^>]*id=\"$DATA_ID\"[^>]*>(.*?)</script>")

    fun buildPayload(bean: CoffeeBeanEntity): BeanSharePayload {
        val photoPaths = CoffeeBeanUtils.parsePhotoPaths(bean.photoPaths)
        val photos = photoPaths.mapNotNull { path ->
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            }.getOrNull()
        }
        return BeanSharePayload(
            brand = bean.brand,
            variety = bean.variety,
            species = bean.species,
            roastLevel = bean.roastLevel,
            processMethod = bean.processMethod,
            flavors = bean.flavors,
            purchaseDate = bean.purchaseDate,
            roastDate = bean.roastDate,
            shelfLife = bean.shelfLife,
            standardCode = bean.standardCode,
            licenseNumber = bean.licenseNumber,
            producer = bean.producer,
            producerAddress = bean.producerAddress,
            region = bean.region,
            origin = bean.origin,
            processingStation = bean.processingStation,
            roaster = bean.roaster,
            totalGrams = bean.totalGrams,
            usedGrams = bean.usedGrams,
            remainingGrams = bean.remainingGrams,
            displayUnit = bean.displayUnit,
            storageLocation = bean.storageLocation,
            brewSuggestions = bean.brewSuggestions,
            note = bean.note,
            photos = photos
        )
    }

    fun buildHtml(payload: BeanSharePayload): String {
        val title = payload.species.ifBlank {
            payload.brand.ifBlank { payload.variety.ifBlank { "未命名咖啡豆" } }
        }
        val subtitle = listOf(payload.roastLevel, payload.processMethod, payload.brand)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val unit = payload.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
        val unitLabel = if (unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
        fun amount(grams: Float): String =
            "${CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(grams, unit))}$unitLabel"

        val json = Gson().toJson(payload)
        val basicRows = buildList {
            addIf("品牌", payload.brand)
            addIf("产区", payload.region)
            addIf("产地", payload.origin)
            addIf("品种", payload.variety)
            addIf("豆种 / 型号 / 俗名", payload.species)
            addIf("烘焙度", payload.roastLevel)
            addIf("处理法", payload.processMethod)
            if (payload.purchaseDate > 0L) add("购买时间" to formatDate(payload.purchaseDate))
            if (payload.roastDate > 0L) add("烘焙时间" to formatDate(payload.roastDate))
        }
        val storageRows = buildList {
            addIf("存储位置", payload.storageLocation)
            addIf("保质期", payload.shelfLife)
        }
        val productionRows = buildList {
            addIf("产品标准代码", payload.standardCode)
            addIf("生产许可证编号", payload.licenseNumber)
            addIf("生产商", payload.producer)
            addIf("生产商地址", payload.producerAddress)
            addIf("处理站", payload.processingStation)
            addIf("烘焙商", payload.roaster)
        }
        val flavors = CoffeeBeanUtils.parseFlavors(payload.flavors)
        val suggestions = CoffeeBeanUtils.parseSuggestions(payload.brewSuggestions)

        val html = StringBuilder()
        html.append(
            """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>滴落间Lab · ${escapeHtml(title)}</title>
            <style>
            body{margin:0;padding:20px;background:#f5f1ea;color:#2d2620;font-family:-apple-system,"PingFang SC","Microsoft YaHei",sans-serif;}
            .wrap{max-width:720px;margin:0 auto;}
            .hero{background:#efe6d8;border-radius:18px;padding:18px;margin-bottom:14px;}
            .hero h1{margin:0 0 6px;font-size:24px;}
            .hero .sub{color:#6b5e50;font-size:14px;}
            .stock{display:flex;gap:8px;margin-top:14px;}
            .stock div{flex:1;background:#fff;border-radius:12px;padding:8px;text-align:center;}
            .stock span{display:block;font-size:12px;color:#7a6c5c;}
            .stock b{font-size:16px;color:#8a5a2b;}
            .card{background:#fff;border-radius:16px;padding:16px;margin-bottom:14px;}
            .card h2{margin:0 0 10px;font-size:16px;color:#8a5a2b;}
            .row{display:flex;padding:5px 0;font-size:14px;}
            .row .k{width:120px;color:#7a6c5c;}
            .row .v{flex:1;}
            .chip{display:inline-block;background:#f1e7d8;border-radius:10px;padding:4px 10px;margin:0 6px 6px 0;font-size:13px;}
            .sugg{display:flex;gap:8px;background:#faf5ec;border-radius:12px;padding:10px 12px;margin-bottom:8px;font-size:14px;line-height:1.6;}
            .sugg:last-child{margin-bottom:0;}
            .sugg .idx{color:#8a5a2b;font-weight:700;flex-shrink:0;}
            .note{white-space:pre-wrap;font-size:14px;line-height:1.6;}
            .photo{width:100%;border-radius:14px;margin-bottom:10px;display:block;}
            .foot{text-align:center;color:#9a8c7c;font-size:12px;padding:12px 0 24px;}
            </style>
            </head>
            <body>
            <div class="wrap">
            <div class="hero">
            <h1>${escapeHtml(title)}</h1>
            <div class="sub">${escapeHtml(subtitle)}</div>
            <div class="stock">
            <div><span>剩余</span><b>${escapeHtml(amount(payload.remainingGrams))}</b></div>
            <div><span>已用</span><b>${escapeHtml(amount(payload.usedGrams))}</b></div>
            <div><span>总量</span><b>${escapeHtml(amount(payload.totalGrams))}</b></div>
            </div>
            </div>
            """.trimIndent()
        )
        if (basicRows.isNotEmpty()) html.append(section("基本信息", rowsHtml(basicRows)))
        if (storageRows.isNotEmpty()) html.append(section("存放信息", rowsHtml(storageRows)))
        if (suggestions.isNotEmpty()) {
            val suggHtml = buildString {
                suggestions.forEachIndexed { i, s ->
                    append("<div class=\"sugg\"><span class=\"idx\">${i + 1}.</span><span>${escapeHtml(s)}</span></div>")
                }
            }
            html.append(section("建议冲煮方案", suggHtml))
        }
        if (flavors.isNotEmpty()) {
            val chips = flavors.joinToString("") { "<span class=\"chip\">${escapeHtml(it)}</span>" }
            html.append(section("风味描述", chips))
        }
        if (productionRows.isNotEmpty()) html.append(section("生产信息", rowsHtml(productionRows)))
        html.append(section("备注", "<div class=\"note\">${escapeHtml(payload.note.ifBlank { "暂无备注" })}</div>"))
        if (payload.photos.isNotEmpty()) {
            val imgs = payload.photos.joinToString("") {
                "<img class=\"photo\" src=\"data:image/jpeg;base64,$it\" alt=\"咖啡豆照片\">"
            }
            html.append(section("照片记录（${payload.photos.size}）", imgs))
        }
        html.append(
            """
            <div class="foot">由滴落间Lab分享 · 在「我的豆仓 → 添加豆子 → 一键导入」导入本文件</div>
            </div>
            <script type="application/json" id="$DATA_ID">$json</script>
            </body>
            </html>
            """.trimIndent()
        )
        return html.toString()
    }

    private fun section(title: String, body: String): String =
        "<div class=\"card\"><h2>$title</h2>$body</div>\n"

    private fun rowsHtml(rows: List<Pair<String, String>>): String =
        rows.joinToString("") { (k, v) ->
            "<div class=\"row\"><div class=\"k\">${escapeHtml(k)}</div><div class=\"v\">${escapeHtml(v)}</div></div>"
        }

    private fun MutableList<Pair<String, String>>.addIf(label: String, value: String) {
        if (value.isNotBlank()) add(label to value)
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun formatDate(millis: Long): String =
        SimpleDateFormat("yyyy年M月d日", Locale.getDefault()).format(Date(millis))

    fun writeShareFile(context: Context, bean: CoffeeBeanEntity): File {
        val html = buildHtml(buildPayload(bean))
        val dir = File(context.cacheDir, "bean_share").apply { mkdirs() }
        val name = bean.species.ifBlank { bean.brand }.ifBlank { "咖啡豆" }
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(24)
        val file = File(dir, "DripLab_${name}_${System.currentTimeMillis()}.html")
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    fun shareBean(context: Context, bean: CoffeeBeanEntity): Boolean {
        return runCatching {
            val file = writeShareFile(context, bean)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "滴落间Lab 咖啡豆分享")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "分享咖啡豆").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun parsePayload(html: String): BeanSharePayload? {
        val match = DATA_REGEX.find(html) ?: return null
        return parsePayloadFromJson(match.groupValues[1].trim())
    }

    fun readHtml(context: Context, uri: Uri): String? =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
        }.getOrNull()

    /** 流式读取分享文件，只提取数据块并解析，避免整份 HTML 常驻内存 */
    fun readPayload(context: Context, uri: Uri): BeanSharePayload? =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).use { reader -> extractPayload(reader) }
            }
        }.getOrNull()

    private fun extractPayload(reader: Reader): BeanSharePayload? {
        val buf = CharArray(16 * 1024)
        var phase = 0 // 0 找数据块标记；1 等开始标签的 '>'；2 收集 JSON 直到 </script>
        val tail = StringBuilder()
        val json = StringBuilder()
        var total = 0L
        while (true) {
            val n = reader.read(buf)
            if (n < 0) break
            total += n
            if (total > MAX_HTML_CHARS) return null
            for (i in 0 until n) {
                val c = buf[i]
                when (phase) {
                    0 -> {
                        tail.append(c)
                        if (tail.length > DATA_ID.length) tail.deleteCharAt(0)
                        if (tail.length == DATA_ID.length && tail.toString() == DATA_ID) {
                            phase = 1
                            tail.setLength(0)
                        }
                    }
                    1 -> if (c == '>') {
                        phase = 2
                        tail.setLength(0)
                    }
                    2 -> {
                        json.append(c)
                        tail.append(c)
                        if (tail.length > SCRIPT_END.length) tail.deleteCharAt(0)
                        if (tail.length == SCRIPT_END.length && tail.toString() == SCRIPT_END) {
                            val text = json.substring(0, json.length - SCRIPT_END.length).trim()
                            return parsePayloadFromJson(text)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun parsePayloadFromJson(jsonText: String): BeanSharePayload? {
        if (jsonText.isBlank()) return null
        return runCatching {
            val root = JsonParser.parseString(jsonText)
            if (!root.isJsonObject) return null
            val obj = root.asJsonObject
            val unit = obj.str("displayUnit", "v")
            val payload = BeanSharePayload(
                version = obj.long("version", "a", 1L).toInt(),
                brand = obj.str("brand", "b"),
                variety = obj.str("variety", "c"),
                species = obj.str("species", "d"),
                roastLevel = obj.str("roastLevel", "e"),
                processMethod = obj.str("processMethod", "f"),
                flavors = normalizeFlavors(obj.pick("flavors", "g")),
                purchaseDate = obj.time("purchaseDate", "h"),
                roastDate = obj.time("roastDate", "i"),
                shelfLife = obj.str("shelfLife", "j"),
                standardCode = obj.str("standardCode", "k"),
                licenseNumber = obj.str("licenseNumber", "l"),
                producer = obj.str("producer", "m"),
                producerAddress = obj.str("producerAddress", "n"),
                region = obj.str("region", "o"),
                origin = obj.str("origin", "p"),
                processingStation = obj.str("processingStation", "q"),
                roaster = obj.str("roaster", "r"),
                totalGrams = obj.float("totalGrams", "s", 0f),
                usedGrams = obj.float("usedGrams", "t", 0f),
                remainingGrams = obj.float("remainingGrams", "u", 0f),
                displayUnit = if (unit == CoffeeBeanUtils.UNIT_OUNCE) unit else CoffeeBeanUtils.UNIT_GRAM,
                storageLocation = obj.str("storageLocation", "w"),
                brewSuggestions = normalizeSuggestions(obj.pick("brewSuggestions", "x")),
                note = obj.str("note", "y"),
                photos = obj.stringList(obj.pick("photos", "z")).take(CoffeeBeanUtils.MAX_PHOTOS)
            )
            if (payload.hasContent()) payload else null
        }.getOrNull()
    }

    private fun JsonObject.pick(primary: String, fallback: String): JsonElement? {
        val p = get(primary)
        if (p != null && !p.isJsonNull) return p
        val f = get(fallback)
        if (f != null && !f.isJsonNull) return f
        return null
    }

    private fun JsonObject.str(primary: String, fallback: String): String {
        val el = pick(primary, fallback) ?: return ""
        return if (el.isJsonPrimitive) el.asString else ""
    }

    private fun JsonObject.long(primary: String, fallback: String, default: Long): Long {
        val el = pick(primary, fallback) ?: return default
        if (!el.isJsonPrimitive) return default
        val p = el.asJsonPrimitive
        return if (p.isNumber) {
            runCatching { p.asLong }.getOrDefault(default)
        } else {
            val text = p.asString.trim()
            text.toLongOrNull() ?: parseFlexibleTime(text) ?: default
        }
    }

    private fun JsonObject.float(primary: String, fallback: String, default: Float): Float {
        val el = pick(primary, fallback) ?: return default
        if (!el.isJsonPrimitive) return default
        val p = el.asJsonPrimitive
        return if (p.isNumber) {
            runCatching { p.asFloat }.getOrDefault(default)
        } else {
            p.asString.trim().toFloatOrNull() ?: default
        }
    }

    private fun JsonObject.time(primary: String, fallback: String): Long {
        val value = long(primary, fallback, 0L)
        if (value <= 0L) return 0L
        // 兼容秒级时间戳
        return if (value < 100_000_000_000L) value * 1000L else value
    }

    private fun parseFlexibleTime(text: String): Long? {
        if (text.isEmpty()) return null
        val patterns = listOf("yyyy-MM-dd", "yyyy/MM/dd", "yyyy年M月d日", "yyyy-MM-dd'T'HH:mm:ss")
        patterns.forEach { pattern ->
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.getDefault()).apply { isLenient = false }.parse(text)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun JsonObject.stringList(el: JsonElement?): List<String> {
        if (el == null || el.isJsonNull) return emptyList()
        if (el.isJsonArray) {
            return el.asJsonArray.mapNotNull { item ->
                if (item != null && item.isJsonPrimitive) item.asString.trim().takeIf { it.isNotEmpty() } else null
            }.distinct()
        }
        if (el.isJsonPrimitive) {
            val s = el.asString.trim()
            if (s.isEmpty()) return emptyList()
            if (s.startsWith("[")) {
                val parsed = runCatching {
                    JsonParser.parseString(s).asJsonArray.mapNotNull { item ->
                        if (item != null && item.isJsonPrimitive) item.asString.trim().takeIf { it.isNotEmpty() } else null
                    }.distinct()
                }.getOrNull()
                if (parsed != null) return parsed
            }
            return listOf(s)
        }
        return emptyList()
    }

    private fun normalizeFlavors(el: JsonElement?): String {
        if (el == null || el.isJsonNull) return ""
        return when {
            el.isJsonArray -> CoffeeBeanUtils.encodeFlavors(
                el.asJsonArray.mapNotNull { if (it != null && it.isJsonPrimitive) it.asString else null }
            )
            el.isJsonPrimitive -> el.asString
            else -> ""
        }
    }

    private fun normalizeSuggestions(el: JsonElement?): String {
        if (el == null || el.isJsonNull) return ""
        if (el.isJsonArray) {
            return CoffeeBeanUtils.encodeSuggestions(
                el.asJsonArray.mapNotNull { if (it != null && it.isJsonPrimitive) it.asString else null }
            )
        }
        if (!el.isJsonPrimitive) return ""
        val raw = el.asString.trim()
        if (raw.isEmpty()) return ""
        val parsedArray = runCatching {
            val parsed = JsonParser.parseString(raw)
            if (parsed.isJsonArray) {
                parsed.asJsonArray.mapNotNull { item ->
                    if (item != null && item.isJsonPrimitive) item.asString else null
                }
            } else null
        }.getOrNull()
        if (parsedArray != null) return CoffeeBeanUtils.encodeSuggestions(parsedArray)
        return CoffeeBeanUtils.encodeSuggestions(raw.split('\n'))
    }

    private fun BeanSharePayload.hasContent(): Boolean =
        listOf(
            brand, variety, species, roastLevel, processMethod, flavors, shelfLife, standardCode,
            licenseNumber, producer, producerAddress, region, origin, processingStation, roaster,
            storageLocation, brewSuggestions, note
        ).any { it.isNotBlank() } ||
            purchaseDate > 0L || roastDate > 0L ||
            totalGrams > 0f || usedGrams > 0f || remainingGrams > 0f ||
            photos.isNotEmpty()
}
