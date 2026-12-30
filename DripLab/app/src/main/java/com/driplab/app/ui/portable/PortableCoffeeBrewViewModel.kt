package com.driplab.app.ui.portable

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
import com.driplab.app.data.PortableCoffeeSession
import com.driplab.app.data.repository.PortableCoffeeNoteRepositoryImpl
import com.driplab.app.data.repository.PortableCoffeeRecipeRepositoryImpl
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.PortableCoffeeNote
import com.driplab.app.domain.model.PortableCoffeeRecipe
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

enum class PortableCoffeePhase {
    IDLE,
    EXTRACTING,
    COMPLETE
}

data class PortableCoffeeBrewUiState(
    val recipe: PortableCoffeeRecipe? = null,
    val recipes: List<PortableCoffeeRecipe> = emptyList(),
    val phase: PortableCoffeePhase = PortableCoffeePhase.IDLE,
    val remainingSeconds: Int = 30,
    val elapsedSeconds: Int = 0,
    val autoStopped: Boolean = true,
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
class PortableCoffeeBrewViewModel @Inject constructor(
    private val recipeRepository: PortableCoffeeRecipeRepositoryImpl,
    private val noteRepository: PortableCoffeeNoteRepositoryImpl,
    private val themeManager: ThemeManager,
    private val activeMethodSession: ActiveMethodSession,
    private val portableCoffeeSession: PortableCoffeeSession,
    @ApplicationContext private val appContext: Context,
    private val coffeeBeanDao: CoffeeBeanDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(PortableCoffeeBrewUiState())
    val uiState: StateFlow<PortableCoffeeBrewUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var pendingSaveJob: Job? = null
    private var savedNote: PortableCoffeeNote? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady: Boolean = false
    private var soundPool: SoundPool? = null
    private var tickSoundId: Int = 0
    private var alertTickSoundId: Int = 0
    private var dingSoundId: Int = 0
    private var tenSecondAnnounced = false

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
                    else -> list.find { it.id == portableCoffeeSession.selectedRecipeId.value }
                        ?: list.find { it.isDefault }
                        ?: list.firstOrNull()
                }
                val autoStop = selected?.autoStopSeconds ?: 30
                val remaining = if (_uiState.value.phase == PortableCoffeePhase.IDLE) autoStop else _uiState.value.remainingSeconds
                _uiState.value = _uiState.value.copy(recipes = list, recipe = selected, remainingSeconds = remaining)
            }
        }
    }

    private fun observeSessionSelection() {
        viewModelScope.launch {
            portableCoffeeSession.selectedRecipeId.collect { id ->
                if (id == null) return@collect
                val recipe = _uiState.value.recipes.find { it.id == id } ?: return@collect
                if (_uiState.value.recipe?.id != recipe.id) {
                    val autoStop = recipe.autoStopSeconds
                    _uiState.value = _uiState.value.copy(
                        recipe = recipe,
                        remainingSeconds = if (_uiState.value.phase == PortableCoffeePhase.IDLE) autoStop else _uiState.value.remainingSeconds
                    )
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

    fun startBrewing() {
        if (!_uiState.value.prepDone) {
            _uiState.value = _uiState.value.copy(toastMessage = "请先点击准备并选择咖啡豆")
            return
        }
        beanPrep.markStarted()
        val recipe = _uiState.value.recipe ?: return
        if (!isTtsReady) initTts()
        timerJob?.cancel()
        tenSecondAnnounced = false
        savedNote = null
        val prompt = "长按机器3秒启动，观察流液，颜色变浅发白就停"
        _uiState.value = _uiState.value.copy(
            phase = PortableCoffeePhase.EXTRACTING,
            remainingSeconds = recipe.autoStopSeconds,
            elapsedSeconds = 0,
            autoStopped = true,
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
        playDingSound()
        speak(prompt)
        startTimerJob()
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
        if (state.phase != PortableCoffeePhase.EXTRACTING) return
        val elapsed = state.elapsedSeconds + 1
        val remaining = (state.remainingSeconds - 1).coerceAtLeast(0)
        if (remaining <= 0) {
            _uiState.value = state.copy(remainingSeconds = 0, elapsedSeconds = elapsed)
            completeExtraction(autoStopped = true)
            return
        }
        var s = state.copy(remainingSeconds = remaining, elapsedSeconds = elapsed)
        if (remaining <= 10) {
            playTickSound(urgent = true)
            if (!tenSecondAnnounced) {
                tenSecondAnnounced = true
                val prompt = "最后10秒，观察颜色，变浅发白可提前停止"
                speak(prompt)
                s = s.copy(voicePrompt = prompt)
            }
        } else {
            playTickSound(urgent = false)
        }
        _uiState.value = s
    }

    fun stopEarly() {
        val state = _uiState.value
        if (state.phase != PortableCoffeePhase.EXTRACTING) return
        completeExtraction(autoStopped = false)
    }

    private fun completeExtraction(autoStopped: Boolean) {
        val state = _uiState.value
        if (state.phase != PortableCoffeePhase.EXTRACTING || state.noteSaved) return
        timerJob?.cancel()
        activeMethodSession.setBrewInProgress(false)
        val prompt = if (autoStopped) "30秒自动停止，冲煮结束，请立刻拆开粉仓冲洗" else "已提前停止，冲煮结束，请立刻拆开粉仓冲洗"
        _uiState.value = state.copy(
            phase = PortableCoffeePhase.COMPLETE,
            autoStopped = autoStopped,
            voicePrompt = prompt,
            noteSaved = true,
            showPhotoPrompt = true
        )
        playDingSound()
        speak(prompt)
        saveInitialNote(autoStopped)
    }

    private fun saveInitialNote(autoStopped: Boolean) {
        val state = _uiState.value
        val recipe = state.recipe ?: return
        val note = PortableCoffeeNote(
            recipeId = recipe.id.takeIf { it > 0 },
            recipeName = recipe.name,
            coffeeWeight = recipe.coffeeWeight,
            grindSize = recipe.grindSize,
            waterTempMin = recipe.waterTempMin,
            waterTempMax = recipe.waterTempMax,
            waterMl = recipe.waterMl,
            targetYieldMinG = recipe.targetYieldMinG,
            targetYieldMaxG = recipe.targetYieldMaxG,
            extractionSeconds = state.elapsedSeconds,
            autoStopped = autoStopped,
            totalSeconds = state.elapsedSeconds,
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

    private fun updateSavedNote(transform: (PortableCoffeeNote) -> PortableCoffeeNote) {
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
        if (_uiState.value.phase == PortableCoffeePhase.EXTRACTING) {
            _uiState.value = _uiState.value.copy(showEndConfirm = true)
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
        _uiState.value = PortableCoffeeBrewUiState(
            recipe = recipe,
            recipes = _uiState.value.recipes,
            alertMode = _uiState.value.alertMode,
            beans = _uiState.value.beans,
            remainingSeconds = recipe?.autoStopSeconds ?: 30
        )
    }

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
            updateSavedNote { it.copy(actualYieldG = parsed) }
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
        _uiState.value = PortableCoffeeBrewUiState(
            recipe = recipe,
            recipes = _uiState.value.recipes,
            alertMode = _uiState.value.alertMode,
            beans = _uiState.value.beans,
            remainingSeconds = recipe?.autoStopSeconds ?: 30
        )
    }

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
            Log.w(TAG, "PC TTS: ctor failed engine=${engines[index]}: ${e.message}")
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
        val result = activeTts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "driplab_pc_${System.currentTimeMillis()}")
        if (result != TextToSpeech.SUCCESS) {
            isTtsReady = false
            activeTts.stop()
            activeTts.shutdown()
            tts = null
            initTts()
        }
    }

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
        tickSoundId = soundPool?.load(appContext, res.getIdentifier("tick", "raw", pkg), 1) ?: 0
        alertTickSoundId = soundPool?.load(appContext, res.getIdentifier("tick_alert", "raw", pkg), 1) ?: 0
        dingSoundId = soundPool?.load(appContext, res.getIdentifier("ding", "raw", pkg), 1) ?: 0
    }

    private fun playDingSound() {
        if (themeManager.state.value.alertMode.hasSound) {
            soundPool?.play(dingSoundId, 0.35f, 0.35f, 1, 0, 1f)
        }
    }

    private fun playTickSound(urgent: Boolean) {
        if (themeManager.state.value.alertMode.hasSound) {
            val id = if (urgent) alertTickSoundId else tickSoundId
            soundPool?.play(id, 0.25f, 0.25f, 1, 0, 1f)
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
