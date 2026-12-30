package com.driplab.app.ui.mokapot

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.driplab.app.core.bean.BrewBeanPrep
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.dao.CoffeeBeanDao
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.core.theme.ThemeManager
import com.driplab.app.data.ActiveMethodSession
import com.driplab.app.data.MokaPotSession
import com.driplab.app.data.repository.MokaPotNoteRepositoryImpl
import com.driplab.app.data.repository.MokaPotRecipeRepositoryImpl
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.MokaPotNote
import com.driplab.app.domain.model.MokaPotRecipe
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import javax.inject.Inject

enum class MokaPotPhase {
    IDLE,
    HEATING,
    FLOWING,
    COOLING,
    COMPLETE
}

data class MokaPotBrewUiState(
    val recipe: MokaPotRecipe? = null,
    val recipes: List<MokaPotRecipe> = emptyList(),
    val phase: MokaPotPhase = MokaPotPhase.IDLE,
    val totalElapsedSeconds: Int = 0,
    val heatingSeconds: Int = 0,
    val flowingSeconds: Int = 0,
    val coolingSeconds: Int = 0,
    val voicePrompt: String = "",
    val prepPrompt: String = "",
    val toastMessage: String? = null,
    val alertMode: AlertMode = AlertMode.STANDARD,
    val showEndConfirm: Boolean = false,
    val showPhotoPrompt: Boolean = false,
    val showPhotoConfirm: Boolean = false,
    val showYieldPrompt: Boolean = false,
    val pendingPhotoPath: String? = null,
    val noteSaved: Boolean = false,
    val beans: List<CoffeeBeanEntity> = emptyList(),
    val showBeanPicker: Boolean = false,
    val selectedBean: CoffeeBeanEntity? = null,
    val prepDone: Boolean = false
)

@HiltViewModel
class MokaPotBrewViewModel @Inject constructor(
    private val recipeRepository: MokaPotRecipeRepositoryImpl,
    private val noteRepository: MokaPotNoteRepositoryImpl,
    private val themeManager: ThemeManager,
    private val activeMethodSession: ActiveMethodSession,
    private val mokaPotSession: MokaPotSession,
    @ApplicationContext private val appContext: Context,
    private val coffeeBeanDao: CoffeeBeanDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(MokaPotBrewUiState())
    val uiState: StateFlow<MokaPotBrewUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var pendingSaveJob: Job? = null
    private var savedNote: MokaPotNote? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady: Boolean = false
    private var soundPool: SoundPool? = null
    private var dingSoundId: Int = 0
    private var announcedHeat60 = false
    private var announcedHeat120 = false
    private var announcedFlow60 = false
    private var announcedFlow120 = false

    private val beanPrep = BrewBeanPrep(coffeeBeanDao)

    init {
        observeRecipes()
        observeSessionSelection()
        observeAlertMode()
        observeResetSignal()
        initTts()
        initSoundPool()
        observeBeans()
    }

    private fun observeRecipes() {
        viewModelScope.launch {
            recipeRepository.observeRecipes().collect { list ->
                val currentId = _uiState.value.recipe?.id
                val selected = when {
                    currentId != null && list.any { it.id == currentId } -> list.first { it.id == currentId }
                    else -> list.find { it.id == mokaPotSession.selectedRecipeId.value }
                        ?: list.find { it.isDefault }
                        ?: list.firstOrNull()
                }
                _uiState.value = _uiState.value.copy(recipes = list, recipe = selected)
            }
        }
    }

    private fun observeSessionSelection() {
        viewModelScope.launch {
            mokaPotSession.selectedRecipeId.collect { id ->
                if (id == null) return@collect
                val recipe = _uiState.value.recipes.find { it.id == id } ?: return@collect
                if (_uiState.value.recipe?.id != recipe.id) {
                    _uiState.value = _uiState.value.copy(recipe = recipe)
                }
            }
        }
    }

    private fun observeAlertMode() {
        viewModelScope.launch {
            themeManager.state.collect { theme ->
                if (_uiState.value.alertMode != theme.alertMode) {
                    _uiState.value = _uiState.value.copy(alertMode = theme.alertMode)
                }
            }
        }
    }

    private fun observeResetSignal() {
        viewModelScope.launch {
            activeMethodSession.resetSignal.drop(1).collect { signal ->
                if (signal > 0) resetInternal()
            }
        }
    }

    private fun observeBeans() {
        viewModelScope.launch {
            coffeeBeanDao.observeAll().collect { list ->
                _uiState.value = _uiState.value.copy(beans = list)
            }
        }
    }

    fun onPrepareClick() {
        speakPreparation()
        val hasBeans = _uiState.value.beans.any { !it.archived }
        if (hasBeans) {
            _uiState.value = _uiState.value.copy(showBeanPicker = true)
        } else {
            confirmBeanSelection(null)
        }
    }

    fun dismissBeanPicker() {
        _uiState.value = _uiState.value.copy(showBeanPicker = false)
    }

    fun confirmBeanSelection(bean: CoffeeBeanEntity?) {
        val grams = _uiState.value.recipe?.coffeeWeight ?: 0f
        viewModelScope.launch {
            val latest = beanPrep.confirm(bean, grams)
            val msg = if (latest != null) {
                "已从豆仓扣除 ${CoffeeBeanUtils.formatAmount(grams)}g，剩余 ${CoffeeBeanUtils.formatAmount(latest.remainingGrams)}g"
            } else {
                "本次不使用豆仓咖啡豆"
            }
            _uiState.value = _uiState.value.copy(
                showBeanPicker = false,
                selectedBean = latest,
                prepDone = true,
                toastMessage = msg
            )
        }
    }

    // ──────────────────────── 准备阶段 ────────────────────────

    fun speakPreparation() {
        val prepText = _uiState.value.recipe?.preparation?.trim().orEmpty()
        if (prepText.isEmpty()) {
            _uiState.value = _uiState.value.copy(prepPrompt = "", toastMessage = "当前配方未填写准备提示")
            return
        }
        _uiState.value = _uiState.value.copy(prepPrompt = prepText, toastMessage = null)
        viewModelScope.launch {
            if (!isTtsReady) {
                if (tts == null) initTts()
                var waited = 0
                while (!isTtsReady && waited < 2000) {
                    delay(100)
                    waited += 100
                }
            }
            if (isTtsReady) speak(prepText)
        }
    }

    fun clearToastMessage() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    // ──────────────────────── 冲煮流程 ────────────────────────

    fun startBrewing() {
        if (!_uiState.value.prepDone) {
            _uiState.value = _uiState.value.copy(toastMessage = "请先点击准备并选择咖啡豆")
            return
        }
        beanPrep.markStarted()
        if (_uiState.value.recipe == null) return
        if (!isTtsReady) initTts()
        timerJob?.cancel()
        resetAnnouncements()
        savedNote = null
        val prompt = "开始加热，中小火500到700瓦，火焰控制在壶底以内，观察出液"
        _uiState.value = _uiState.value.copy(
            phase = MokaPotPhase.HEATING,
            totalElapsedSeconds = 0,
            heatingSeconds = 0,
            flowingSeconds = 0,
            coolingSeconds = 0,
            voicePrompt = prompt,
            prepPrompt = "",
            noteSaved = false,
            showEndConfirm = false,
            showPhotoPrompt = false,
            showPhotoConfirm = false,
            showYieldPrompt = false,
            pendingPhotoPath = null
        )
        activeMethodSession.setBrewInProgress(true)
        speak(prompt)
        startTimerJob()
    }

    private fun resetAnnouncements() {
        announcedHeat60 = false
        announcedHeat120 = false
        announcedFlow60 = false
        announcedFlow120 = false
    }

    private fun startTimerJob() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                tick()
            }
        }
    }

    private fun tick() {
        val state = _uiState.value
        val newTotal = state.totalElapsedSeconds + 1
        when (state.phase) {
            MokaPotPhase.HEATING -> {
                val sec = state.heatingSeconds + 1
                var s = state.copy(totalElapsedSeconds = newTotal, heatingSeconds = sec)
                if (!announcedHeat60 && sec >= 60) {
                    announcedHeat60 = true
                    val prompt = "已加热60秒，请检查是否开始出液"
                    playDingSound()
                    speak(prompt)
                    s = s.copy(voicePrompt = prompt)
                }
                if (!announcedHeat120 && sec >= 120) {
                    announcedHeat120 = true
                    val prompt = "已加热120秒，若仍未出液请检查研磨是否过细或火力是否不足"
                    playDingSound()
                    speak(prompt)
                    s = s.copy(voicePrompt = prompt)
                }
                _uiState.value = s
            }
            MokaPotPhase.FLOWING -> {
                val sec = state.flowingSeconds + 1
                var s = state.copy(totalElapsedSeconds = newTotal, flowingSeconds = sec)
                if (!announcedFlow60 && sec >= 60) {
                    announcedFlow60 = true
                    val prompt = "已出液60秒，液流变粗或铺满底部请立即移离热源"
                    playDingSound()
                    speak(prompt)
                    s = s.copy(voicePrompt = prompt)
                }
                if (!announcedFlow120 && sec >= 120) {
                    announcedFlow120 = true
                    val prompt = "已出液120秒，请尽快移离热源并用湿布降温"
                    playDingSound()
                    speak(prompt)
                    s = s.copy(voicePrompt = prompt)
                }
                _uiState.value = s
            }
            MokaPotPhase.COOLING -> {
                _uiState.value = state.copy(
                    totalElapsedSeconds = newTotal,
                    coolingSeconds = state.coolingSeconds + 1
                )
            }
            else -> {}
        }
    }

    fun startFlowing() {
        val state = _uiState.value
        if (state.phase != MokaPotPhase.HEATING) return
        val prompt = "开始出液，先流出淡黄色细流，颜色逐渐加深；液流变粗或铺满底部立即移离热源"
        _uiState.value = state.copy(phase = MokaPotPhase.FLOWING, voicePrompt = prompt)
        playDingSound()
        speak(prompt)
    }

    fun startCooling() {
        val state = _uiState.value
        if (state.phase != MokaPotPhase.FLOWING) return
        val prompt = "已移离热源，请把壶底放在湿布上快速降温，终止继续萃取"
        _uiState.value = state.copy(phase = MokaPotPhase.COOLING, voicePrompt = prompt)
        playDingSound()
        speak(prompt)
    }

    fun finishBrewing() {
        val state = _uiState.value
        if (state.phase != MokaPotPhase.COOLING || state.noteSaved) return
        timerJob?.cancel()
        activeMethodSession.setBrewInProgress(false)
        val prompt = "冲煮结束"
        _uiState.value = state.copy(
            phase = MokaPotPhase.COMPLETE,
            voicePrompt = prompt,
            noteSaved = true,
            showPhotoPrompt = true
        )
        speak(prompt)
        saveInitialNote()
    }

    private fun saveInitialNote() {
        val state = _uiState.value
        val recipe = state.recipe ?: return
        val note = MokaPotNote(
            recipeId = recipe.id.takeIf { it > 0 },
            recipeName = recipe.name,
            coffeeWeight = recipe.coffeeWeight,
            grindSize = recipe.grindSize,
            waterTempMin = recipe.waterTempMin,
            waterTempMax = recipe.waterTempMax,
            targetYieldMinMl = recipe.targetYieldMinMl,
            targetYieldMaxMl = recipe.targetYieldMaxMl,
            heatingSeconds = state.heatingSeconds,
            flowingSeconds = state.flowingSeconds,
            coolingSeconds = state.coolingSeconds,
            totalSeconds = state.totalElapsedSeconds,
            brewDate = System.currentTimeMillis(),
            photoPath = "",
            beanBrand = beanPrep.selectedBean?.brand.orEmpty(),
            beanSpecies = beanPrep.selectedBean?.species.orEmpty(),
            beanRoastLevel = beanPrep.selectedBean?.roastLevel.orEmpty(),
            beanProcessMethod = beanPrep.selectedBean?.processMethod.orEmpty()
        )
        savedNote = note
        pendingSaveJob = viewModelScope.launch {
            val id = noteRepository.saveNote(note)
            savedNote = savedNote?.copy(id = id)
        }
    }

    private fun updateSavedNote(transform: (MokaPotNote) -> MokaPotNote) {
        viewModelScope.launch {
            pendingSaveJob?.join()
            val base = savedNote ?: return@launch
            val updated = transform(base)
            val finalId = if (updated.id > 0) {
                noteRepository.updateNote(updated)
                updated.id
            } else {
                noteRepository.saveNote(updated)
            }
            savedNote = updated.copy(id = finalId)
        }
    }

    fun requestEnd() {
        val state = _uiState.value
        if (state.phase == MokaPotPhase.HEATING ||
            state.phase == MokaPotPhase.FLOWING ||
            state.phase == MokaPotPhase.COOLING
        ) {
            _uiState.value = state.copy(showEndConfirm = true)
        }
    }

    fun dismissEndConfirm() {
        _uiState.value = _uiState.value.copy(showEndConfirm = false)
    }

    fun confirmEnd() {
        viewModelScope.launch { beanPrep.reset() }
        timerJob?.cancel()
        deletePendingPhotoFile()
        activeMethodSession.setBrewInProgress(false)
        val recipe = _uiState.value.recipe
        savedNote = null
        _uiState.value = MokaPotBrewUiState(
            recipe = recipe,
            recipes = _uiState.value.recipes,
            alertMode = _uiState.value.alertMode,
            beans = _uiState.value.beans
        )
    }

    // ──────────────────────── 拍照、出液量（更新已保存笔记） ────────────────────────

    fun dismissPhotoPromptForCamera() {
        _uiState.value = _uiState.value.copy(showPhotoPrompt = false)
    }

    fun onPhotoCaptured(path: String) {
        val old = _uiState.value.pendingPhotoPath
        if (!old.isNullOrBlank() && old != path) File(old).delete()
        _uiState.value = _uiState.value.copy(
            pendingPhotoPath = path,
            showPhotoPrompt = false,
            showPhotoConfirm = true
        )
    }

    fun onCameraCancelled() {
        _uiState.value = _uiState.value.copy(
            showPhotoPrompt = false,
            showPhotoConfirm = false,
            pendingPhotoPath = null,
            showYieldPrompt = true
        )
    }

    fun discardPendingPhoto() {
        deletePendingPhotoFile()
        _uiState.value = _uiState.value.copy(
            pendingPhotoPath = null,
            showPhotoConfirm = false,
            showPhotoPrompt = false
        )
    }

    fun confirmPhotoIncluded() {
        val path = _uiState.value.pendingPhotoPath.orEmpty()
        _uiState.value = _uiState.value.copy(
            pendingPhotoPath = null,
            showPhotoConfirm = false,
            showPhotoPrompt = false,
            showYieldPrompt = true
        )
        updateSavedNote { it.copy(photoPath = path, photoPaths = path) }
    }

    fun skipPhoto() {
        deletePendingPhotoFile()
        _uiState.value = _uiState.value.copy(
            pendingPhotoPath = null,
            showPhotoConfirm = false,
            showPhotoPrompt = false,
            showYieldPrompt = true
        )
    }

    fun confirmYield(yieldInput: String?) {
        val parsed = yieldInput?.trim()?.toIntOrNull()?.takeIf { it > 0 }
        _uiState.value = _uiState.value.copy(showYieldPrompt = false)
        if (parsed != null) {
            updateSavedNote { it.copy(actualYieldMl = parsed) }
        }
    }

    fun skipYield() {
        _uiState.value = _uiState.value.copy(showYieldPrompt = false)
    }

    private fun deletePendingPhotoFile() {
        _uiState.value.pendingPhotoPath?.let { path ->
            if (path.isNotBlank()) File(path).delete()
        }
    }

    fun resetCompleted() {
        resetInternal()
    }

    private fun resetInternal() {
        viewModelScope.launch { beanPrep.reset() }
        timerJob?.cancel()
        deletePendingPhotoFile()
        activeMethodSession.setBrewInProgress(false)
        val recipe = _uiState.value.recipe
        savedNote = null
        _uiState.value = MokaPotBrewUiState(
            recipe = recipe,
            recipes = _uiState.value.recipes,
            alertMode = _uiState.value.alertMode,
            beans = _uiState.value.beans
        )
    }

    // ──────────────────────── TTS ────────────────────────

    private fun initTts() {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val selectedEngine = prefs.getString(KEY_TTS_ENGINE, null)
        val discovered = resolveEngineList()
        if (!selectedEngine.isNullOrBlank()) {
            val priorityList = linkedSetOf<String>()
            priorityList.add(selectedEngine)
            discovered.forEach { priorityList.add(it) }
            tryEngine(priorityList.toList(), 0)
            return
        }
        if (discovered.isEmpty()) {
            @Suppress("DEPRECATION")
            tts = TextToSpeech(appContext, createOnInitListener(-1, emptyList()))
            return
        }
        tryEngine(discovered, 0)
    }

    private fun tryEngine(engines: List<String>, index: Int) {
        if (index >= engines.size) {
            @Suppress("DEPRECATION")
            tts = TextToSpeech(appContext, createOnInitListener(-1, emptyList()))
            return
        }
        try {
            tts = TextToSpeech(appContext, createOnInitListener(index, engines), engines[index])
        } catch (e: Exception) {
            Log.w(TAG, "MK TTS: ctor failed engine=${engines[index]}: ${e.message}")
            tts = null
            tryEngine(engines, index + 1)
        }
    }

    private fun createOnInitListener(engineIndex: Int, engines: List<String>): TextToSpeech.OnInitListener {
        return TextToSpeech.OnInitListener { status ->
            if (status != TextToSpeech.SUCCESS) {
                tts?.shutdown()
                tts = null
                if (engineIndex >= 0 && engineIndex + 1 < engines.size) {
                    tryEngine(engines, engineIndex + 1)
                }
                return@OnInitListener
            }
            val activeTts = tts ?: return@OnInitListener
            var languageSet = false
            val candidates = listOf(
                Locale.forLanguageTag("zh-CN"),
                Locale.SIMPLIFIED_CHINESE,
                Locale.CHINESE,
                Locale.forLanguageTag("zh"),
                Locale.US
            )
            for (locale in candidates) {
                val result = activeTts.setLanguage(locale)
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    languageSet = true
                    break
                }
            }
            if (languageSet) {
                activeTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {}
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {}
                })
                isTtsReady = true
            } else {
                isTtsReady = false
            }
        }
    }

    private fun resolveEngineList(): List<String> {
        val result = linkedSetOf<String>()
        try {
            val engine = Settings.Secure.getString(appContext.contentResolver, "tts_default_synth")
            if (!engine.isNullOrBlank()) result.add(engine)
        } catch (_: Exception) {
        }
        try {
            val intent = Intent("android.intent.action.TTS_SERVICE")
            val infos = appContext.packageManager.queryIntentServices(intent, PackageManager.MATCH_DEFAULT_ONLY)
            infos.forEach { info -> info.serviceInfo?.packageName?.let { result.add(it) } }
        } catch (_: Exception) {
        }
        return result.toList()
    }

    private fun speak(text: String) {
        val activeTts = tts
        if (!isTtsReady || text.isBlank() || activeTts == null) return
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val result = activeTts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "driplab_mk_${System.currentTimeMillis()}")
        if (result != TextToSpeech.SUCCESS) {
            isTtsReady = false
            activeTts.stop()
            activeTts.shutdown()
            tts = null
            initTts()
        }
    }

    // ──────────────────────── 音效 ────────────────────────

    private fun initSoundPool() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()
        val res = appContext.resources
        val pkg = appContext.packageName
        dingSoundId = soundPool?.load(appContext, res.getIdentifier("ding", "raw", pkg), 1) ?: 0
    }

    private fun playDingSound() {
        if (themeManager.state.value.alertMode.hasSound) {
            soundPool?.play(dingSoundId, 0.35f, 0.35f, 1, 0, 1f)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        activeMethodSession.setBrewInProgress(false)
        isTtsReady = false
        tts?.stop()
        tts?.shutdown()
        soundPool?.release()
    }

    companion object {
        private const val TAG = "DripLab"
        private const val PREFS_NAME = "driplab_prefs"
        private const val KEY_TTS_ENGINE = "tts_engine"
    }
}
