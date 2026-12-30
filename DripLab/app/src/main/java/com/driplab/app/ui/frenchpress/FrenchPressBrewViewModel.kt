package com.driplab.app.ui.frenchpress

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
import com.driplab.app.data.FrenchPressSession
import com.driplab.app.data.repository.FrenchPressNoteRepositoryImpl
import com.driplab.app.data.repository.FrenchPressRecipeRepositoryImpl
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.FrenchPressNote
import com.driplab.app.domain.model.FrenchPressRecipe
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

enum class FrenchPressPhase {
    IDLE,
    POURING,
    STEEPING,
    PRESSING,
    COMPLETE
}

data class FrenchPressBrewUiState(
    val recipe: FrenchPressRecipe? = null,
    val recipes: List<FrenchPressRecipe> = emptyList(),
    val phase: FrenchPressPhase = FrenchPressPhase.IDLE,
    val remainingSeconds: Int = 0,
    val totalElapsedSeconds: Int = 0,
    val steepElapsedSeconds: Int = 0,
    val pressElapsedSeconds: Int = 0,
    val isPaused: Boolean = false,
    val voicePrompt: String = "",
    val prepPrompt: String = "",
    val toastMessage: String? = null,
    val alertMode: AlertMode = AlertMode.STANDARD,
    val showEndConfirm: Boolean = false,
    val showPhotoPrompt: Boolean = false,
    val showPhotoConfirm: Boolean = false,
    val pendingPhotoPath: String? = null,
    val noteSaved: Boolean = false,
    val beans: List<CoffeeBeanEntity> = emptyList(),
    val showBeanPicker: Boolean = false,
    val selectedBean: CoffeeBeanEntity? = null,
    val prepDone: Boolean = false
)

@HiltViewModel
class FrenchPressBrewViewModel @Inject constructor(
    private val recipeRepository: FrenchPressRecipeRepositoryImpl,
    private val noteRepository: FrenchPressNoteRepositoryImpl,
    private val themeManager: ThemeManager,
    private val activeMethodSession: ActiveMethodSession,
    private val frenchPressSession: FrenchPressSession,
    @ApplicationContext private val appContext: Context,
    private val coffeeBeanDao: CoffeeBeanDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(FrenchPressBrewUiState())
    val uiState: StateFlow<FrenchPressBrewUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady: Boolean = false
    private var soundPool: SoundPool? = null
    private var clickSoundId: Int = 0
    private var tickSoundId: Int = 0
    private var tickAlertSoundId: Int = 0
    private var dingSoundId: Int = 0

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
                    else -> list.find { it.id == frenchPressSession.selectedRecipeId.value }
                        ?: list.find { it.name == "经典法压" }
                        ?: list.firstOrNull()
                }
                _uiState.value = _uiState.value.copy(recipes = list, recipe = selected)
            }
        }
    }

    private fun observeSessionSelection() {
        viewModelScope.launch {
            frenchPressSession.selectedRecipeId.collect { id ->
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
                if (signal > 0) {
                    resetBrewInternal()
                }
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
            _uiState.value = _uiState.value.copy(
                prepPrompt = "",
                toastMessage = "当前配方未填写准备提示"
            )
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
            if (isTtsReady) {
                speak(prepText)
            } else {
                _uiState.value = _uiState.value.copy(toastMessage = "语音引擎尚未就绪，请稍后重试")
            }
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
        val recipe = _uiState.value.recipe ?: return
        if (!isTtsReady) initTts()
        timerJob?.cancel()
        val prompt = "开始注水，注入${recipe.totalWater}毫升${recipe.waterTemperature}度热水"
        _uiState.value = _uiState.value.copy(
            phase = FrenchPressPhase.POURING,
            remainingSeconds = recipe.pourSeconds,
            totalElapsedSeconds = 0,
            steepElapsedSeconds = 0,
            pressElapsedSeconds = 0,
            isPaused = false,
            voicePrompt = prompt,
            prepPrompt = "",
            noteSaved = false,
            showEndConfirm = false,
            showPhotoPrompt = false,
            showPhotoConfirm = false,
            pendingPhotoPath = null
        )
        activeMethodSession.setBrewInProgress(true)
        speak(prompt)
        startTimerJob()
    }

    private fun startTimerJob() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val state = _uiState.value
                if (state.isPaused) continue
                when (state.phase) {
                    FrenchPressPhase.POURING -> tickPour(state)
                    FrenchPressPhase.STEEPING -> tickSteep(state)
                    FrenchPressPhase.PRESSING -> tickPress(state)
                    else -> {}
                }
            }
        }
    }

    private fun tickPour(state: FrenchPressBrewUiState) {
        val remaining = (state.remainingSeconds - 1).coerceAtLeast(0)
        playTickSound(remaining)
        val newTotal = state.totalElapsedSeconds + 1
        if (remaining <= 0) {
            playDingSound()
            val steep = state.recipe?.steepSeconds ?: 240
            val prompt = "注水完成，请用勺子轻轻搅拌2到3圈，并盖上壶盖，静置浸泡"
            _uiState.value = state.copy(
                phase = FrenchPressPhase.STEEPING,
                remainingSeconds = steep,
                totalElapsedSeconds = newTotal,
                steepElapsedSeconds = 0,
                voicePrompt = prompt
            )
            speak(prompt)
        } else {
            _uiState.value = state.copy(
                remainingSeconds = remaining,
                totalElapsedSeconds = newTotal
            )
        }
    }

    private fun tickSteep(state: FrenchPressBrewUiState) {
        val remaining = (state.remainingSeconds - 1).coerceAtLeast(0)
        val steepElapsed = state.steepElapsedSeconds + 1
        playTickSound(remaining)
        val newTotal = state.totalElapsedSeconds + 1
        if (remaining <= 0) {
            playDingSound()
            enterPress(state.copy(totalElapsedSeconds = newTotal, steepElapsedSeconds = steepElapsed))
        } else {
            _uiState.value = state.copy(
                remainingSeconds = remaining,
                totalElapsedSeconds = newTotal,
                steepElapsedSeconds = steepElapsed
            )
        }
    }

    private fun tickPress(state: FrenchPressBrewUiState) {
        _uiState.value = state.copy(
            totalElapsedSeconds = state.totalElapsedSeconds + 1,
            pressElapsedSeconds = state.pressElapsedSeconds + 1
        )
    }

    private fun enterPress(state: FrenchPressBrewUiState) {
        val prompt = "浸泡完成，请匀速缓慢下压滤网，压到底后立即倒出咖啡"
        _uiState.value = state.copy(
            phase = FrenchPressPhase.PRESSING,
            remainingSeconds = 0,
            pressElapsedSeconds = 0,
            isPaused = false,
            voicePrompt = prompt
        )
        speak(prompt)
    }

    fun skipSteep() {
        val state = _uiState.value
        if (state.phase != FrenchPressPhase.STEEPING) return
        playDingSound()
        enterPress(state)
    }

    fun pauseOrResume() {
        val state = _uiState.value
        if (state.phase == FrenchPressPhase.POURING ||
            state.phase == FrenchPressPhase.STEEPING ||
            state.phase == FrenchPressPhase.PRESSING
        ) {
            _uiState.value = state.copy(isPaused = !state.isPaused)
        }
    }

    fun requestEnd() {
        val state = _uiState.value
        if (state.phase == FrenchPressPhase.POURING ||
            state.phase == FrenchPressPhase.STEEPING ||
            state.phase == FrenchPressPhase.PRESSING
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
        savedNote = null
        activeMethodSession.setBrewInProgress(false)
        val recipe = _uiState.value.recipe
        _uiState.value = FrenchPressBrewUiState(
            recipe = recipe,
            recipes = _uiState.value.recipes,
            alertMode = _uiState.value.alertMode,
            beans = _uiState.value.beans
        )
    }

    fun finishPour() {
        val state = _uiState.value
        if (state.phase != FrenchPressPhase.PRESSING || state.noteSaved) return
        timerJob?.cancel()
        val prompt = "冲煮结束"
        _uiState.value = state.copy(
            phase = FrenchPressPhase.COMPLETE,
            isPaused = false,
            voicePrompt = prompt,
            noteSaved = true,
            showPhotoPrompt = true
        )
        speak(prompt)
        activeMethodSession.setBrewInProgress(false)
        saveInitialNote()
    }

    // ──────────────────────── 拍照与笔记 ────────────────────────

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
            pendingPhotoPath = null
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
            showPhotoPrompt = false
        )
        updateSavedNote { it.copy(photoPath = path, photoPaths = path) }
    }

    fun skipPhoto() {
        deletePendingPhotoFile()
        _uiState.value = _uiState.value.copy(
            pendingPhotoPath = null,
            showPhotoConfirm = false,
            showPhotoPrompt = false
        )
    }

    private fun deletePendingPhotoFile() {
        _uiState.value.pendingPhotoPath?.let { path ->
            if (path.isNotBlank()) File(path).delete()
        }
    }

    private var savedNote: FrenchPressNote? = null
    private var pendingSaveJob: kotlinx.coroutines.Job? = null

    private fun saveInitialNote() {
        val state = _uiState.value
        val recipe = state.recipe ?: return
        val note = FrenchPressNote(
            recipeId = recipe.id.takeIf { it > 0 },
            recipeName = recipe.name,
            coffeeWeight = recipe.coffeeWeight,
            waterRatio = recipe.waterRatio,
            waterTemperature = recipe.waterTemperature,
            grindSize = recipe.grindSize,
            pourSeconds = recipe.pourSeconds,
            steepSeconds = recipe.steepSeconds,
            actualSteepSeconds = state.steepElapsedSeconds,
            pressActualSeconds = state.pressElapsedSeconds,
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

    private fun updateSavedNote(transform: (FrenchPressNote) -> FrenchPressNote) {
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

    fun resetCompleted() {
        resetBrewInternal()
    }

    private fun resetBrewInternal() {
        viewModelScope.launch { beanPrep.reset() }
        timerJob?.cancel()
        deletePendingPhotoFile()
        savedNote = null
        activeMethodSession.setBrewInProgress(false)
        val recipe = _uiState.value.recipe
        _uiState.value = FrenchPressBrewUiState(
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
            Log.w(TAG, "FP TTS: ctor failed engine=${engines[index]}: ${e.message}")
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
        val result = activeTts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "driplab_fp_${System.currentTimeMillis()}")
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
        clickSoundId = soundPool?.load(appContext, res.getIdentifier("gear_click", "raw", pkg), 1) ?: 0
        tickSoundId = soundPool?.load(appContext, res.getIdentifier("tick", "raw", pkg), 1) ?: 0
        tickAlertSoundId = soundPool?.load(appContext, res.getIdentifier("tick_alert", "raw", pkg), 1) ?: 0
        dingSoundId = soundPool?.load(appContext, res.getIdentifier("ding", "raw", pkg), 1) ?: 0
    }

    private fun playTickSound(remainingSeconds: Int) {
        if (!themeManager.state.value.alertMode.hasSound) return
        if (remainingSeconds <= 10) {
            soundPool?.play(tickAlertSoundId, 0.3f, 0.3f, 1, 0, 1f)
        } else {
            soundPool?.play(tickSoundId, 0.12f, 0.12f, 1, 0, 1f)
        }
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
