package com.driplab.app.ui.bean

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.core.bean.BeanShareUtils
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.dao.BeanAssociationDao
import com.driplab.app.core.database.dao.CoffeeBeanDao
import com.driplab.app.core.database.dao.OptionLibraryDao
import com.driplab.app.core.database.entity.BeanAssociationEntity
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.driplab.app.core.database.entity.OptionLibraryEntity
import com.driplab.app.data.BeanLibraryCategory
import com.driplab.app.data.BeanLibraryPresets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class BeanEditUiState(
    val beanId: Long = 0,
    val loading: Boolean = true,
    val brand: String = "",
    val variety: String = "",
    val species: String = "",
    val roastLevel: String = "",
    val processMethod: String = "",
    val flavors: List<String> = emptyList(),
    val flavorInput: String = "",
    val purchaseDate: Long = 0,
    val roastDate: Long = 0,
    val shelfLife: String = "",
    val standardCode: String = DEFAULT_STANDARD_CODE,
    val licenseNumber: String = "",
    val producer: String = "",
    val producerAddress: String = "",
    val region: String = "",
    val origin: String = "",
    val processingStation: String = "",
    val roaster: String = "",
    val fieldCandidates: Map<String, List<String>> = emptyMap(),
    val unit: String = CoffeeBeanUtils.UNIT_GRAM,
    val totalText: String = "",
    val usedText: String = "",
    val remainingText: String = "",
    val storageLocation: String = "",
    val brewSuggestions: List<String> = emptyList(),
    val note: String = "",
    val photoPaths: List<String> = emptyList(),
    val archived: Boolean = false,
    val library: Map<String, List<OptionLibraryEntity>> = emptyMap(),
    val saved: Boolean = false,
    val toast: String? = null,
    val pendingImport: PendingImport? = null
)

data class PendingImport(
    val entity: CoffeeBeanEntity,
    val conflict: CoffeeBeanEntity? = null,
    val photoFailed: Int = 0
)

const val DEFAULT_STANDARD_CODE = "NY/T605"

private val FLAVOR_SEPARATORS = charArrayOf('、', ',', '，', ';', '；', '/', '|', '\n', '\t')

@HiltViewModel
class BeanEditViewModel @Inject constructor(
    private val coffeeBeanDao: CoffeeBeanDao,
    private val optionLibraryDao: OptionLibraryDao,
    private val beanAssociationDao: BeanAssociationDao,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(BeanEditUiState())
    val uiState: StateFlow<BeanEditUiState> = _uiState.asStateFlow()

    private var originalPhotoPaths: List<String> = emptyList()
    private var createdAt: Long = 0
    private var associations: List<BeanAssociationEntity> = emptyList()

    init {
        viewModelScope.launch {
            beanAssociationDao.observeAll().collect { list ->
                associations = list
            }
        }
        viewModelScope.launch {
            optionLibraryDao.observeAll().collect { options ->
                val grouped = options.groupBy { it.category }.mapValues { (category, list) ->
                    if (category == BeanLibraryCategory.BRAND) {
                        val byValue = list.associateBy { it.value }
                        BeanLibraryPresets.sortBrands(list.map { it.value }).mapNotNull { byValue[it] }
                    } else list
                }
                _uiState.value = _uiState.value.copy(library = grouped)
            }
        }
    }

    fun load(beanId: Long) {
        viewModelScope.launch {
            if (beanId <= 0) {
                _uiState.value = _uiState.value.copy(loading = false)
                return@launch
            }
            val bean = coffeeBeanDao.getById(beanId)
            if (bean == null) {
                _uiState.value = _uiState.value.copy(loading = false, toast = "咖啡豆记录不存在")
                return@launch
            }
            createdAt = bean.createdAt
            originalPhotoPaths = CoffeeBeanUtils.parsePhotoPaths(bean.photoPaths)
            val unit = bean.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
            _uiState.value = _uiState.value.copy(
                beanId = bean.id,
                loading = false,
                brand = bean.brand,
                variety = bean.variety,
                species = bean.species,
                roastLevel = bean.roastLevel,
                processMethod = bean.processMethod,
                flavors = CoffeeBeanUtils.parseFlavors(bean.flavors),
                purchaseDate = bean.purchaseDate,
                roastDate = bean.roastDate,
                shelfLife = bean.shelfLife,
                standardCode = bean.standardCode.ifBlank { DEFAULT_STANDARD_CODE },
                licenseNumber = bean.licenseNumber,
                producer = bean.producer,
                producerAddress = bean.producerAddress,
                region = bean.region,
                origin = bean.origin,
                fieldCandidates = emptyMap(),
                processingStation = bean.processingStation,
                roaster = bean.roaster,
                unit = unit,
                totalText = amountText(bean.totalGrams, unit),
                usedText = amountText(bean.usedGrams, unit),
                remainingText = amountText(bean.remainingGrams, unit),
                storageLocation = bean.storageLocation,
                brewSuggestions = CoffeeBeanUtils.parseSuggestions(bean.brewSuggestions),
                note = bean.note,
                photoPaths = originalPhotoPaths,
                archived = bean.archived
            )
        }
    }

    private fun amountText(grams: Float, unit: String): String =
        if (grams <= 0f) "" else CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(grams, unit))

    fun setBrand(v: String) {
        updateGroupField(BeanLibraryCategory.BRAND, v)
        val mapped = BeanLibraryPresets.roasterForBrand(v)
        if (mapped != null) {
            _uiState.value = _uiState.value.copy(roaster = mapped)
        }
        if (v.isBlank()) return
        viewModelScope.launch {
            val found = linkedSetOf<String>()
            mapped?.let { found.add(it) }
            runCatching { coffeeBeanDao.getRoastersByBrand(v.trim()) }
                .getOrDefault(emptyList())
                .forEach { if (it.isNotBlank()) found.add(it.trim()) }
            val now = System.currentTimeMillis()
            found.forEach { roaster ->
                optionLibraryDao.insertIgnore(
                    OptionLibraryEntity(
                        category = BeanLibraryCategory.ROASTER,
                        value = roaster,
                        isPreset = true,
                        createdAt = now
                    )
                )
            }
            val latest = _uiState.value
            if (mapped == null && latest.brand == v && latest.roaster.isBlank() && found.isNotEmpty()) {
                _uiState.value = latest.copy(roaster = found.first())
            }
        }
    }
    fun setVariety(v: String) { _uiState.value = _uiState.value.copy(variety = v) }
    fun setSpecies(v: String) { _uiState.value = _uiState.value.copy(species = v) }
    fun setRoastLevel(v: String) { _uiState.value = _uiState.value.copy(roastLevel = v) }
    fun setProcessMethod(v: String) { _uiState.value = _uiState.value.copy(processMethod = v) }
    fun setPurchaseDate(v: Long) { _uiState.value = _uiState.value.copy(purchaseDate = v) }
    fun setRoastDate(v: Long) { _uiState.value = _uiState.value.copy(roastDate = v) }
    fun setShelfLife(v: String) { _uiState.value = _uiState.value.copy(shelfLife = v) }
    fun setStandardCode(v: String) { _uiState.value = _uiState.value.copy(standardCode = v) }
    fun setLicenseNumber(v: String) { _uiState.value = _uiState.value.copy(licenseNumber = v) }
    fun setProducer(v: String) { updateGroupField(BeanLibraryCategory.PRODUCER, v) }
    fun setProducerAddress(v: String) { updateGroupField(BeanLibraryCategory.PRODUCER_ADDRESS, v) }
    fun setRegion(v: String) { updateGroupField(BeanLibraryCategory.REGION, v) }
    fun setOrigin(v: String) { updateGroupField(BeanLibraryCategory.ORIGIN, v) }
    fun setProcessingStation(v: String) { _uiState.value = _uiState.value.copy(processingStation = v) }
    fun setRoaster(v: String) { _uiState.value = _uiState.value.copy(roaster = v) }
    fun setStorageLocation(v: String) { _uiState.value = _uiState.value.copy(storageLocation = v) }
    fun setNote(v: String) { _uiState.value = _uiState.value.copy(note = v) }
    fun setArchived(v: Boolean) { _uiState.value = _uiState.value.copy(archived = v) }

    /** 关联组：品牌、生产商、生产商地址、产区、产地 */
    private val groupCategories = listOf(
        BeanLibraryCategory.BRAND,
        BeanLibraryCategory.PRODUCER,
        BeanLibraryCategory.PRODUCER_ADDRESS,
        BeanLibraryCategory.REGION,
        BeanLibraryCategory.ORIGIN
    )

    private fun groupValue(state: BeanEditUiState, category: String): String = when (category) {
        BeanLibraryCategory.BRAND -> state.brand
        BeanLibraryCategory.PRODUCER -> state.producer
        BeanLibraryCategory.PRODUCER_ADDRESS -> state.producerAddress
        BeanLibraryCategory.REGION -> state.region
        BeanLibraryCategory.ORIGIN -> state.origin
        else -> ""
    }

    private fun withGroupValue(state: BeanEditUiState, category: String, value: String): BeanEditUiState =
        when (category) {
            BeanLibraryCategory.BRAND -> state.copy(brand = value)
            BeanLibraryCategory.PRODUCER -> state.copy(producer = value)
            BeanLibraryCategory.PRODUCER_ADDRESS -> state.copy(producerAddress = value)
            BeanLibraryCategory.REGION -> state.copy(region = value)
            BeanLibraryCategory.ORIGIN -> state.copy(origin = value)
            else -> state
        }

    private fun assocValue(record: BeanAssociationEntity, category: String): String = when (category) {
        BeanLibraryCategory.BRAND -> record.brand
        BeanLibraryCategory.PRODUCER -> record.producer
        BeanLibraryCategory.PRODUCER_ADDRESS -> record.producerAddress
        BeanLibraryCategory.REGION -> record.region
        BeanLibraryCategory.ORIGIN -> record.origin
        else -> ""
    }

    private fun updateGroupField(category: String, value: String) {
        var state = withGroupValue(_uiState.value, category, value)
        val key = value.trim()
        val candidates = mutableMapOf<String, List<String>>()
        if (key.isNotEmpty()) {
            val matched = associations.filter { assocValue(it, category).equals(key, ignoreCase = true) }
            if (matched.isNotEmpty()) {
                groupCategories.forEach { other ->
                    if (other == category) return@forEach
                    val options = matched
                        .mapNotNull { assocValue(it, other).trim().takeIf { v -> v.isNotEmpty() } }
                        .distinct()
                    if (options.isEmpty()) return@forEach
                    if (groupValue(state, other).isBlank()) {
                        if (options.size == 1) {
                            state = withGroupValue(state, other, options[0])
                        } else {
                            candidates[other] = options
                        }
                    }
                }
            }
        }
        _uiState.value = state.copy(fieldCandidates = candidates)
    }

    fun setFlavorInput(v: String) {
        if (v.any { it in FLAVOR_SEPARATORS }) {
            addFlavors(v)
        } else {
            _uiState.value = _uiState.value.copy(flavorInput = v)
        }
    }

    fun addFlavor(raw: String) {
        addFlavors(raw)
    }

    private fun addFlavors(raw: String) {
        val tokens = splitFlavors(raw)
        if (tokens.isEmpty()) {
            _uiState.value = _uiState.value.copy(flavorInput = "")
            return
        }
        val state = _uiState.value
        val merged = (state.flavors + tokens.filter { !state.flavors.contains(it) }).distinct()
        _uiState.value = state.copy(flavors = merged, flavorInput = "")
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            tokens.forEach { token ->
                optionLibraryDao.insertIgnore(
                    OptionLibraryEntity(
                        category = BeanLibraryCategory.FLAVOR,
                        value = token,
                        isPreset = false,
                        createdAt = now
                    )
                )
            }
        }
    }

    private fun splitFlavors(raw: String): List<String> =
        raw.split(*FLAVOR_SEPARATORS)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun removeFlavor(value: String) {
        _uiState.value = _uiState.value.copy(flavors = _uiState.value.flavors - value)
    }

    fun addSuggestion() {
        _uiState.value = _uiState.value.copy(brewSuggestions = _uiState.value.brewSuggestions + "")
    }

    fun updateSuggestion(index: Int, value: String) {
        val list = _uiState.value.brewSuggestions.toMutableList()
        if (index in list.indices) {
            list[index] = value
            _uiState.value = _uiState.value.copy(brewSuggestions = list)
        }
    }

    fun removeSuggestion(index: Int) {
        val list = _uiState.value.brewSuggestions.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _uiState.value = _uiState.value.copy(brewSuggestions = list)
        }
    }

    fun setUnit(newUnit: String) {
        val state = _uiState.value
        if (state.unit == newUnit) return
        fun convert(text: String): String {
            val value = CoffeeBeanUtils.parseAmount(text) ?: return text
            return CoffeeBeanUtils.formatAmount(
                CoffeeBeanUtils.fromGrams(CoffeeBeanUtils.toGrams(value, state.unit), newUnit)
            )
        }
        _uiState.value = state.copy(
            unit = newUnit,
            totalText = convert(state.totalText),
            usedText = convert(state.usedText),
            remainingText = convert(state.remainingText)
        )
    }

    fun onTotalChange(text: String) {
        val state = _uiState.value
        val total = CoffeeBeanUtils.parseAmount(text)
        val used = CoffeeBeanUtils.parseAmount(state.usedText)
        val remaining = if (total != null && used != null) {
            CoffeeBeanUtils.formatAmount((total - used).coerceAtLeast(0f))
        } else state.remainingText
        _uiState.value = state.copy(totalText = text, remainingText = remaining)
    }

    fun onUsedChange(text: String) {
        val state = _uiState.value
        val total = CoffeeBeanUtils.parseAmount(state.totalText)
        val used = CoffeeBeanUtils.parseAmount(text)
        val remaining = if (total != null && used != null) {
            CoffeeBeanUtils.formatAmount((total - used).coerceAtLeast(0f))
        } else state.remainingText
        _uiState.value = state.copy(usedText = text, remainingText = remaining)
    }

    fun onRemainingChange(text: String) {
        val state = _uiState.value
        val total = CoffeeBeanUtils.parseAmount(state.totalText)
        val remaining = CoffeeBeanUtils.parseAmount(text)
        val used = if (total != null && remaining != null) {
            CoffeeBeanUtils.formatAmount((total - remaining).coerceAtLeast(0f))
        } else state.usedText
        _uiState.value = state.copy(remainingText = text, usedText = used)
    }

    fun addPhotoPath(path: String) {
        val state = _uiState.value
        if (state.photoPaths.size >= CoffeeBeanUtils.MAX_PHOTOS) {
            _uiState.value = state.copy(toast = "最多添加 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片")
            return
        }
        if (path.isNotBlank() && !state.photoPaths.contains(path)) {
            _uiState.value = state.copy(photoPaths = state.photoPaths + path)
        }
    }

    fun onCameraResult(path: String, success: Boolean) {
        if (success) {
            addPhotoPath(path)
        } else {
            runCatching { File(path).delete() }
        }
    }

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val remainingSlots = CoffeeBeanUtils.MAX_PHOTOS - _uiState.value.photoPaths.size
        if (remainingSlots <= 0) {
            _uiState.value = _uiState.value.copy(toast = "最多添加 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(appContext.filesDir, "brew_photos").apply { mkdirs() }
            val added = mutableListOf<String>()
            uris.take(remainingSlots).forEachIndexed { index, uri ->
                val target = File(dir, "bean_${System.currentTimeMillis()}_$index.jpg")
                val ok = runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                }.getOrDefault(false)
                if (ok) added.add(target.absolutePath)
            }
            withContext(Dispatchers.Main) {
                if (added.isNotEmpty()) {
                    val state = _uiState.value
                    val merged = (state.photoPaths + added).take(CoffeeBeanUtils.MAX_PHOTOS)
                    _uiState.value = state.copy(
                        photoPaths = merged,
                        toast = if (uris.size > added.size) "已添加 ${added.size} 张照片" else null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(toast = "照片导入失败")
                }
            }
        }
    }

    fun removePhoto(path: String) {
        val state = _uiState.value
        _uiState.value = state.copy(photoPaths = state.photoPaths - path)
        if (!originalPhotoPaths.contains(path)) {
            runCatching { File(path).delete() }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.brand.isBlank() && state.variety.isBlank() && state.species.isBlank()) {
            _uiState.value = state.copy(toast = "请至少填写豆种/型号/俗名、品牌或品种之一")
            return
        }
        val total = CoffeeBeanUtils.parseAmount(state.totalText) ?: 0f
        val usedParsed = CoffeeBeanUtils.parseAmount(state.usedText)
        val remainingParsed = CoffeeBeanUtils.parseAmount(state.remainingText)
        val usedDisplay = when {
            usedParsed != null -> usedParsed
            remainingParsed != null -> (total - remainingParsed).coerceAtLeast(0f)
            else -> 0f
        }
        val remainingDisplay = when {
            remainingParsed != null -> remainingParsed
            else -> (total - usedDisplay).coerceAtLeast(0f)
        }
        val totalGrams = CoffeeBeanUtils.toGrams(total, state.unit)
        val usedGrams = CoffeeBeanUtils.toGrams(usedDisplay, state.unit)
        val remainingGrams = CoffeeBeanUtils.toGrams(remainingDisplay, state.unit)
        val now = System.currentTimeMillis()
        val entity = CoffeeBeanEntity(
            id = state.beanId,
            brand = state.brand.trim(),
            variety = state.variety.trim(),
            species = state.species.trim(),
            roastLevel = state.roastLevel.trim(),
            processMethod = state.processMethod.trim(),
            flavors = CoffeeBeanUtils.encodeFlavors(state.flavors),
            purchaseDate = state.purchaseDate,
            roastDate = state.roastDate,
            shelfLife = state.shelfLife.trim(),
            standardCode = state.standardCode.trim(),
            licenseNumber = state.licenseNumber.trim(),
            producer = state.producer.trim(),
            producerAddress = state.producerAddress.trim(),
            region = state.region.trim(),
            origin = state.origin.trim(),
            processingStation = state.processingStation.trim(),
            roaster = state.roaster.trim(),
            totalGrams = totalGrams,
            usedGrams = usedGrams,
            remainingGrams = remainingGrams,
            displayUnit = state.unit,
            storageLocation = state.storageLocation.trim(),
            brewSuggestions = CoffeeBeanUtils.encodeSuggestions(state.brewSuggestions),
            note = state.note.trim(),
            photoPaths = CoffeeBeanUtils.encodePhotoPaths(state.photoPaths),
            archived = state.archived,
            createdAt = if (createdAt > 0) createdAt else now,
            updatedAt = now
        )
        viewModelScope.launch {
            if (entity.id > 0) coffeeBeanDao.update(entity) else coffeeBeanDao.insert(entity)
            val removedPhotos = originalPhotoPaths - state.photoPaths.toSet()
            removedPhotos.forEach { path -> runCatching { File(path).delete() } }
            learnOptions(state)
            saveAssociation(state)
            _uiState.value = _uiState.value.copy(saved = true, toast = "已保存")
        }
    }

    private suspend fun learnOptions(state: BeanEditUiState) {
        val now = System.currentTimeMillis()
        val pairs = mutableListOf<Pair<String, String>>()
        fun add(category: String, value: String) {
            val v = value.trim()
            if (v.isNotEmpty()) pairs.add(category to v)
        }
        add(BeanLibraryCategory.BRAND, state.brand)
        add(BeanLibraryCategory.VARIETY, state.variety)
        add(BeanLibraryCategory.SPECIES, state.species)
        add(BeanLibraryCategory.ROAST, state.roastLevel)
        add(BeanLibraryCategory.PROCESS, state.processMethod)
        add(BeanLibraryCategory.ROASTER, state.roaster)
        add(BeanLibraryCategory.LICENSE, state.licenseNumber)
        add(BeanLibraryCategory.STANDARD_CODE, state.standardCode)
        add(BeanLibraryCategory.PRODUCER, state.producer)
        add(BeanLibraryCategory.PRODUCER_ADDRESS, state.producerAddress)
        add(BeanLibraryCategory.REGION, state.region)
        add(BeanLibraryCategory.ORIGIN, state.origin)
        add(BeanLibraryCategory.PROCESSING_STATION, state.processingStation)
        add(BeanLibraryCategory.STORAGE, state.storageLocation)
        state.flavors.forEach { add(BeanLibraryCategory.FLAVOR, it) }
        pairs.forEach { (category, value) ->
            optionLibraryDao.insertIgnore(
                OptionLibraryEntity(
                    category = category,
                    value = value,
                    isPreset = false,
                    createdAt = now
                )
            )
        }
    }

    fun importHtml(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val payload = BeanShareUtils.readPayload(appContext, uri) ?: return@withContext null
                val now = System.currentTimeMillis()
                val dir = File(appContext.filesDir, "brew_photos").apply { mkdirs() }
                val savedPaths = mutableListOf<String>()
                payload.photos.take(CoffeeBeanUtils.MAX_PHOTOS).forEachIndexed { index, base64 ->
                    runCatching {
                        val bytes = Base64.decode(base64, Base64.DEFAULT)
                        val file = File(dir, "bean_import_${now}_$index.jpg")
                        file.writeBytes(bytes)
                        savedPaths.add(file.absolutePath)
                    }
                }
                val entity = CoffeeBeanEntity(
                    brand = payload.brand.trim(),
                    variety = payload.variety.trim(),
                    species = payload.species.trim(),
                    roastLevel = payload.roastLevel.trim(),
                    processMethod = payload.processMethod.trim(),
                    flavors = payload.flavors,
                    purchaseDate = payload.purchaseDate,
                    roastDate = payload.roastDate,
                    shelfLife = payload.shelfLife.trim(),
                    standardCode = payload.standardCode.trim(),
                    licenseNumber = payload.licenseNumber.trim(),
                    producer = payload.producer.trim(),
                    producerAddress = payload.producerAddress.trim(),
                    region = payload.region.trim(),
                    origin = payload.origin.trim(),
                    processingStation = payload.processingStation.trim(),
                    roaster = payload.roaster.trim(),
                    totalGrams = 0f,
                    usedGrams = 0f,
                    remainingGrams = 0f,
                    displayUnit = payload.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM },
                    storageLocation = payload.storageLocation.trim(),
                    brewSuggestions = payload.brewSuggestions,
                    note = payload.note.trim(),
                    photoPaths = CoffeeBeanUtils.encodePhotoPaths(savedPaths),
                    archived = true,
                    createdAt = now,
                    updatedAt = now
                )
                val conflict = if (entity.brand.isNotBlank() || entity.species.isNotBlank()) {
                    coffeeBeanDao.findDuplicate(entity.brand, entity.species)
                } else null
                val photoFailed = (payload.photos.size - savedPaths.size).coerceAtLeast(0)
                PendingImport(entity = entity, conflict = conflict, photoFailed = photoFailed)
            }
            if (result == null) {
                _uiState.value = _uiState.value.copy(toast = "导入失败：无法识别该分享文件或内容为空")
            } else {
                _uiState.value = _uiState.value.copy(pendingImport = result)
                if (result.conflict == null) confirmImportAsNew()
            }
        }
    }

    fun confirmImportUnique(brand: String, species: String) {
        val pending = _uiState.value.pendingImport ?: return
        val newBrand = brand.trim()
        val newSpecies = species.trim()
        if (newBrand.isEmpty() && newSpecies.isEmpty()) {
            _uiState.value = _uiState.value.copy(toast = "请至少填写品牌或豆种")
            return
        }
        viewModelScope.launch {
            val duplicate = coffeeBeanDao.findDuplicate(newBrand, newSpecies)
            if (duplicate != null) {
                _uiState.value = _uiState.value.copy(toast = "豆仓中已存在相同品牌+豆种，请修改")
                return@launch
            }
            val entity = pending.entity.copy(brand = newBrand, species = newSpecies)
            coffeeBeanDao.insert(entity)
            learnEntity(entity)
            saveAssociation(entity)
            _uiState.value = _uiState.value.copy(
                pendingImport = null,
                saved = true,
                toast = importSavedToast("已添加新的豆种信息", pending.photoFailed)
            )
        }
    }

    /** 更新原有豆种：保留原记录 id、创建时间、库存与归档状态，仅应用用户确认的字段与照片 */
    fun applyImportMerge(
        existing: CoffeeBeanEntity,
        overrides: Map<String, String>,
        photoPaths: List<String>
    ) {
        val pending = _uiState.value.pendingImport
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val merged = BeanInfoFields.apply(existing, overrides).copy(
                photoPaths = CoffeeBeanUtils.encodePhotoPaths(photoPaths),
                updatedAt = now
            )
            coffeeBeanDao.update(merged)
            val oldPaths = CoffeeBeanUtils.parsePhotoPaths(existing.photoPaths)
            oldPaths.forEach { path ->
                if (!photoPaths.contains(path)) runCatching { File(path).delete() }
            }
            learnEntity(merged)
            saveAssociation(merged)
            // 未被采用的导入照片也一并清理
            pending?.entity?.let { imported ->
                CoffeeBeanUtils.parsePhotoPaths(imported.photoPaths).forEach { path ->
                    if (!photoPaths.contains(path)) runCatching { File(path).delete() }
                }
            }
            _uiState.value = _uiState.value.copy(
                pendingImport = null,
                saved = true,
                toast = importSavedToast("已更新原有豆种", pending?.photoFailed ?: 0)
            )
        }
    }

    fun confirmImportAsNew() {
        val pending = _uiState.value.pendingImport ?: return
        viewModelScope.launch {
            coffeeBeanDao.insert(pending.entity)
            learnEntity(pending.entity)
            saveAssociation(pending.entity)
            _uiState.value = _uiState.value.copy(
                pendingImport = null,
                saved = true,
                toast = importSavedToast("已添加豆种信息到已喝完豆仓", pending.photoFailed)
            )
        }
    }

    private fun importSavedToast(base: String, photoFailed: Int): String =
        if (photoFailed > 0) "$base（${photoFailed} 张照片解析失败，已跳过）" else base

    fun dismissImport() {
        val pending = _uiState.value.pendingImport ?: return
        CoffeeBeanUtils.parsePhotoPaths(pending.entity.photoPaths).forEach { path ->
            runCatching { File(path).delete() }
        }
        _uiState.value = _uiState.value.copy(pendingImport = null)
    }

    private suspend fun learnEntity(entity: CoffeeBeanEntity) {
        val now = System.currentTimeMillis()
        val pairs = mutableListOf<Pair<String, String>>()
        fun add(category: String, value: String) {
            val v = value.trim()
            if (v.isNotEmpty()) pairs.add(category to v)
        }
        add(BeanLibraryCategory.BRAND, entity.brand)
        add(BeanLibraryCategory.VARIETY, entity.variety)
        add(BeanLibraryCategory.SPECIES, entity.species)
        add(BeanLibraryCategory.ROAST, entity.roastLevel)
        add(BeanLibraryCategory.PROCESS, entity.processMethod)
        add(BeanLibraryCategory.ROASTER, entity.roaster)
        add(BeanLibraryCategory.LICENSE, entity.licenseNumber)
        add(BeanLibraryCategory.STANDARD_CODE, entity.standardCode)
        add(BeanLibraryCategory.PRODUCER, entity.producer)
        add(BeanLibraryCategory.PRODUCER_ADDRESS, entity.producerAddress)
        add(BeanLibraryCategory.REGION, entity.region)
        add(BeanLibraryCategory.ORIGIN, entity.origin)
        add(BeanLibraryCategory.PROCESSING_STATION, entity.processingStation)
        add(BeanLibraryCategory.STORAGE, entity.storageLocation)
        CoffeeBeanUtils.parseFlavors(entity.flavors).forEach { add(BeanLibraryCategory.FLAVOR, it) }
        pairs.forEach { (category, value) ->
            optionLibraryDao.insertIgnore(
                OptionLibraryEntity(
                    category = category,
                    value = value,
                    isPreset = false,
                    createdAt = now
                )
            )
        }
    }

    /** 每次保存把品牌/生产商/地址/产区/产地的非空组合作为一条新关联记录，不替换原有记录 */
    private suspend fun saveAssociation(state: BeanEditUiState) {
        saveAssociation(state.brand, state.producer, state.producerAddress, state.region, state.origin)
    }

    private suspend fun saveAssociation(bean: CoffeeBeanEntity) {
        saveAssociation(bean.brand, bean.producer, bean.producerAddress, bean.region, bean.origin)
    }

    private suspend fun saveAssociation(
        brandRaw: String,
        producerRaw: String,
        addressRaw: String,
        regionRaw: String,
        originRaw: String
    ) {
        val brand = brandRaw.trim()
        val producer = producerRaw.trim()
        val address = addressRaw.trim()
        val region = regionRaw.trim()
        val origin = originRaw.trim()
        if (brand.isEmpty() && producer.isEmpty() && address.isEmpty() && region.isEmpty() && origin.isEmpty()) return
        val exists = associations.any { record ->
            record.brand.equals(brand, ignoreCase = true) &&
                record.producer.equals(producer, ignoreCase = true) &&
                record.producerAddress.equals(address, ignoreCase = true) &&
                record.region.equals(region, ignoreCase = true) &&
                record.origin.equals(origin, ignoreCase = true)
        }
        if (exists) return
        val record = BeanAssociationEntity(
            brand = brand,
            producer = producer,
            producerAddress = address,
            region = region,
            origin = origin,
            createdAt = System.currentTimeMillis()
        )
        beanAssociationDao.insertIgnore(record)
        associations = associations + record
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toast = null)
    }
}
