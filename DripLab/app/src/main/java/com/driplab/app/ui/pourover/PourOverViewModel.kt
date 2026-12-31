package com.driplab.app.ui.pourover

import android.content.Context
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
import com.driplab.app.core.calculator.BrewCalculator
import com.driplab.app.core.calculator.BrewCalculator.RatioPreset
import com.driplab.app.core.theme.ThemeManager
import com.driplab.app.core.timer.BrewState
import com.driplab.app.core.timer.BrewTimer
import com.driplab.app.data.ActiveMethodSession
import com.driplab.app.data.BrewSessionManager
import com.driplab.app.data.repository.BrewNoteRepositoryImpl
import com.driplab.app.data.repository.RecipeRepositoryImpl
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewNote
import com.driplab.app.domain.model.BrewPhase
import com.driplab.app.domain.model.Recipe
import com.driplab.app.domain.model.RecipeStep
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.io.File
import java.util.Locale
import javax.inject.Inject

data class PourOverUiState(
    val coffeeWeight: Float = 15f,
    val selectedRatioPreset: Int = 1,
    val ratioPresets: List<RatioPreset> = BrewCalculator.ratioPresets,
    val customRatio: Float = 15f,
    val waterAmount: Float = 225f,
    val ratioLabel: String = "1:15",
    val suggestedTemp: Int = 92,
    val temperature: Int = 92,
    val selectedRecipeId: Long = -1L,
    val selectedRecipe: Recipe? = null,
    val allPourOverRecipes: List<Recipe> = emptyList(),
    val presetRecipes: List<Recipe> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val brewState: BrewState = BrewState(),
    val voicePrompt: String = "",
    val showRecipeDropdown: Boolean = false,
    val showRecipeConfirmDialog: Boolean = false,
    val pendingRecipe: Recipe? = null,
    val currentMethod: BrewMethod = BrewMethod.POUR_OVER,
    val brewStartTime: Long = 0,
    val brewEndTime: Long = 0,
    val noteAutoSaved: Boolean = false,
    val alertMode: AlertMode = AlertMode.STANDARD,
    val prepPrompt: String = "",
    val prepToastMessage: String? = null,
    val beans: List<CoffeeBeanEntity> = emptyList(),
    val showBeanPicker: Boolean = false,
    val selectedBean: CoffeeBeanEntity? = null,
    val prepDone: Boolean = false,
    val warmupRemaining: Int = 0,
    val completionHandled: Boolean = false,
    val showPhotoPrompt: Boolean = false,
    val showSaveConfirm: Boolean = false,
    val showPhotoConfirm: Boolean = false,
    val pendingPhotoPath: String? = null
)

@HiltViewModel
class PourOverViewModel @Inject constructor(
    private val recipeRepository: RecipeRepositoryImpl,
    private val brewNoteRepository: BrewNoteRepositoryImpl,
    private val themeManager: ThemeManager,
    private val brewSessionManager: BrewSessionManager,
    private val activeMethodSession: ActiveMethodSession,
    @ApplicationContext private val appContext: Context,
    private val coffeeBeanDao: CoffeeBeanDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(PourOverUiState())
    val uiState: StateFlow<PourOverUiState> = _uiState.asStateFlow()

    val brewTimer = BrewTimer()
    private var tts: TextToSpeech? = null
    private var isTtsReady: Boolean = false
    private var soundPool: SoundPool? = null
    private var clickSoundId: Int = 0
    private var tickSoundId: Int = 0
    private var tickAlertSoundId: Int = 0
    private var dingSoundId: Int = 0

    private val beanPrep = BrewBeanPrep(coffeeBeanDao)
    private var warmupJob: Job? = null

    init {
        loadRecipesAndAutoSelect()
        observeSessionRecipes()
        setupBrewTimerCallbacks()
        initTts()
        initSoundPool()
        observeAlertMode()
        observeActiveMethodSession()
        observeBeans()
    }

    private fun observeActiveMethodSession() {
        viewModelScope.launch {
            activeMethodSession.resetSignal.drop(1).collect { signal ->
                if (signal > 0) {
                    stopBrewing()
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

    private fun observeSessionRecipes() {
        viewModelScope.launch {
            brewSessionManager.state.collect { session ->
                session.activeRecipe?.let { recipe ->
                    applyRecipe(recipe)
                    brewSessionManager.clearActiveRecipe()
                }
            }
        }
    }

    private fun loadRecipesAndAutoSelect() {
        viewModelScope.launch {
            val presets = recipeRepository.getDefaultRecipes(BrewMethod.POUR_OVER)
            val all = recipeRepository.getRecipesByMethod(BrewMethod.POUR_OVER)
            _uiState.value = _uiState.value.copy(
                presetRecipes = presets,
                allPourOverRecipes = all
            )
            if (_uiState.value.selectedRecipe == null) {
                autoSelectFallback(presets, all)
            }
        }
    }

    private fun autoSelectFallback(presets: List<Recipe>, allRecipes: List<Recipe>) {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastId = prefs.getLong(KEY_LAST_RECIPE_ID, -1L)
        val fromPrefs = if (lastId > 0) {
            allRecipes.find { it.id == lastId } ?: presets.find { it.id == lastId }
        } else null
        if (fromPrefs != null) {
            applyRecipe(fromPrefs)
        } else {
            val default = presets.find { it.name == "三段式手冲" } ?: presets.firstOrNull()
            default?.let { applyRecipe(it) }
        }
    }

    private fun saveLastRecipeId(id: Long) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_RECIPE_ID, id).apply()
    }

    private fun initTts() {
        Log.i(TAG, "TTS init: start (API=${android.os.Build.VERSION.SDK_INT}, device=${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL})")
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val selectedEngine = prefs.getString(KEY_TTS_ENGINE, null)
        Log.i(TAG, "TTS init: user-selected engine from prefs=$selectedEngine")

        val discovered = resolveEngineList()
        Log.i(TAG, "TTS init: discovered engines=$discovered")

        if (!selectedEngine.isNullOrBlank()) {
            // 构造优先级列表：用户选择 > 系统默认 > 其他发现
            val priorityList = linkedSetOf<String>()
            priorityList.add(selectedEngine)
            // 系统默认引擎优先于其他发现引擎
            val systemDefault = discovered.firstOrNull { it == selectedEngine }
                ?: run {
                    val secureDefault = try { Settings.Secure.getString(appContext.contentResolver, "tts_default_synth") } catch (e: Exception) { null }
                    if (!secureDefault.isNullOrBlank()) secureDefault else null
                }
            if (!systemDefault.isNullOrBlank() && systemDefault != selectedEngine) {
                priorityList.add(systemDefault)
            }
            discovered.forEach { priorityList.add(it) }
            Log.i(TAG, "TTS init: priority list=$priorityList")
            tryEngine(priorityList.toList(), 0)
            return
        }

        if (discovered.isEmpty()) {
            Log.e(TAG, "TTS init: no engines found, using deprecated 2-arg ctor (default engine)")
            @Suppress("DEPRECATION")
            tts = TextToSpeech(appContext, createOnInitListener(-1, emptyList()))
            return
        }
        tryEngine(discovered, 0)
    }

    private fun tryEngine(engines: List<String>, index: Int) {
        if (index >= engines.size) {
            Log.w(TAG, "TTS tryEngine: all ${engines.size} engines failed, falling back to deprecated 2-arg ctor")
            @Suppress("DEPRECATION")
            tts = TextToSpeech(appContext, createOnInitListener(-1, emptyList()))
            return
        }
        val engine = engines[index]
        Log.i(TAG, "TTS tryEngine: index=$index engine=$engine using 3-arg ctor")
        try {
            tts = TextToSpeech(appContext, createOnInitListener(index, engines), engine)
        } catch (e: Exception) {
            Log.e(TAG, "TTS tryEngine: index=$index engine=$engine ctor threw: ${e.message}")
            tts = null
            tryEngine(engines, index + 1)
        }
    }

    private fun createOnInitListener(engineIndex: Int, engines: List<String>): TextToSpeech.OnInitListener {
        return TextToSpeech.OnInitListener { status ->
            Log.i(TAG, "TTS onInit: engineIndex=$engineIndex status=$status (0=SUCCESS, -1=ERROR, -2=STOPPED)")
            if (status != TextToSpeech.SUCCESS) {
                Log.e(TAG, "TTS onInit: FAIL engineIndex=$engineIndex status=$status, shutting down and trying next")
                tts?.shutdown()
                tts = null
                if (engineIndex >= 0 && engineIndex + 1 < engines.size) {
                    Log.i(TAG, "TTS onInit: retrying next engine ${engines[engineIndex + 1]}")
                    tryEngine(engines, engineIndex + 1)
                } else {
                    Log.e(TAG, "TTS onInit: no more engines to try")
                }
                return@OnInitListener
            }
            Log.i(TAG, "TTS onInit: SUCCESS, current engine=${tts?.defaultEngine ?: "unknown"}, trying locales...")
            val activeTts = tts
            if (activeTts == null) {
                Log.e(TAG, "TTS onInit: SUCCESS but tts==null, aborting")
                return@OnInitListener
            }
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
                val resultName = when (result) {
                    TextToSpeech.LANG_AVAILABLE -> "LANG_AVAILABLE"
                    TextToSpeech.LANG_COUNTRY_AVAILABLE -> "LANG_COUNTRY_AVAILABLE"
                    TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE -> "LANG_COUNTRY_VAR_AVAILABLE"
                    TextToSpeech.LANG_MISSING_DATA -> "LANG_MISSING_DATA"
                    TextToSpeech.LANG_NOT_SUPPORTED -> "LANG_NOT_SUPPORTED"
                    else -> "UNKNOWN($result)"
                }
                Log.i(TAG, "TTS setLanguage(locale=$locale, country=${locale.country}) -> $resultName")
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    languageSet = true
                    break
                }
            }
            if (!languageSet) {
                Log.w(TAG, "TTS: primary locale candidates failed, scanning all available locales for zh")
                for (loc in Locale.getAvailableLocales()) {
                    if (loc.language == "zh") {
                        val result = activeTts.setLanguage(loc)
                        Log.i(TAG, "TTS fallback setLanguage($loc) result=$result")
                        if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                            languageSet = true
                            break
                        }
                    }
                }
            }
            if (languageSet) {
                val voices = try { activeTts.voices } catch (e: Exception) { null }
                Log.i(TAG, "TTS voices available: ${voices?.size ?: "n/a"}, current defaultVoice=${try { activeTts.voice?.name } catch (e: Exception) { "n/a" }}")
                activeTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Log.d(TAG, "TTS utterance onStart id=$utteranceId")
                    }
                    override fun onDone(utteranceId: String?) {
                        Log.d(TAG, "TTS utterance onDone id=$utteranceId")
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        Log.e(TAG, "TTS utterance onError id=$utteranceId")
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.e(TAG, "TTS utterance onError id=$utteranceId code=$errorCode")
                    }
                })
                isTtsReady = true
                Log.i(TAG, "TTS READY engineIndex=$engineIndex isTtsReady=true")
            } else {
                Log.e(TAG, "TTS: no usable voice data installed for any zh locale")
                isTtsReady = false
            }
        }
    }

    private fun resolveEngineList(): List<String> {
        val result = linkedSetOf<String>()
        // 第一优先：Settings.Secure 中保存的默认引擎
        try {
            val engine = Settings.Secure.getString(appContext.contentResolver, "tts_default_synth")
            Log.d(TAG, "TTS resolve: Settings.Secure.tts_default_synth=$engine")
            if (!engine.isNullOrBlank()) {
                result.add(engine)
                Log.i(TAG, "TTS resolve: added from Settings.Secure: $engine")
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS resolve: Settings.Secure failed: ${e.message}")
        }
        // 第二优先：反射 TextToSpeech.getDefaultEngine()
        try {
            val method = TextToSpeech::class.java.getMethod("getDefaultEngine")
            val engine = method.invoke(null) as? String
            Log.d(TAG, "TTS resolve: reflection getDefaultEngine=$engine")
            if (!engine.isNullOrBlank()) {
                result.add(engine)
                Log.i(TAG, "TTS resolve: added from reflection: $engine")
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS resolve: reflection getDefaultEngine failed: ${e.message}")
        }
        // 第三优先：PackageManager 扫描所有 TTS_SERVICE
        try {
            val intent = android.content.Intent("android.intent.action.TTS_SERVICE")
            val infos = appContext.packageManager.queryIntentServices(intent, PackageManager.MATCH_DEFAULT_ONLY)
            Log.i(TAG, "TTS resolve: PackageManager found ${infos.size} TTS engines")
            for (info in infos) {
                val pkg = info.serviceInfo.packageName
                if (pkg !in result) {
                    result.add(pkg)
                    Log.i(TAG, "TTS resolve: added from PackageManager: $pkg")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS resolve: PackageManager query failed: ${e.message}")
        }
        Log.i(TAG, "TTS resolve: final list=$result")
        return result.toList()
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
        clickSoundId = soundPool?.load(appContext, res.getIdentifier("gear_click", "raw", pkg), 1) ?: 0
        tickSoundId = soundPool?.load(appContext, res.getIdentifier("tick", "raw", pkg), 1) ?: 0
        tickAlertSoundId = soundPool?.load(appContext, res.getIdentifier("tick_alert", "raw", pkg), 1) ?: 0
        dingSoundId = soundPool?.load(appContext, res.getIdentifier("ding", "raw", pkg), 1) ?: 0
        Log.i(TAG, "TTS_TICK: initSoundPool channel=USAGE_MEDIA click=$clickSoundId tick=$tickSoundId tickAlert=$tickAlertSoundId ding=$dingSoundId")
    }

    fun playClickSound() {
        val state = themeManager.state.value
        if (state.alertMode.hasSound) {
            val id = soundPool?.play(clickSoundId, 0.15f, 0.15f, 1, 0, 1f) ?: 0
            Log.d(TAG, "TTS_TICK: playClickSound soundId=$clickSoundId playResult=$id alertMode=${state.alertMode}")
        } else {
            Log.d(TAG, "TTS_TICK: playClickSound SKIPPED (alertMode=${state.alertMode} hasSound=false)")
        }
    }

    private fun playTickSound(remainingSeconds: Int) {
        val alertState = themeManager.state.value
        if (!alertState.alertMode.hasSound) {
            Log.d(TAG, "TTS_TICK: playTickSound SKIPPED (alertMode=${alertState.alertMode} hasSound=false) remaining=$remainingSeconds")
            return
        }
        if (remainingSeconds <= 10) {
            val id = soundPool?.play(tickAlertSoundId, 0.3f, 0.3f, 1, 0, 1f) ?: 0
            Log.d(TAG, "TTS_TICK: playTickSound remaining=$remainingSeconds (last-10) soundId=$tickAlertSoundId playResult=$id")
        } else {
            val id = soundPool?.play(tickSoundId, 0.12f, 0.12f, 1, 0, 1f) ?: 0
            Log.d(TAG, "TTS_TICK: playTickSound remaining=$remainingSeconds soundId=$tickSoundId playResult=$id")
        }
    }

    private fun playDingSound() {
        val alertState = themeManager.state.value
        if (alertState.alertMode.hasSound) {
            val id = soundPool?.play(dingSoundId, 0.35f, 0.35f, 1, 0, 1f) ?: 0
            Log.d(TAG, "TTS_TICK: playDingSound soundId=$dingSoundId playResult=$id")
        }
    }

    private fun setupBrewTimerCallbacks() {
        brewTimer.onPhaseChanged = { phase, targetWater, instruction ->
            val prompt = if (instruction.isNotBlank()) {
                instruction
            } else {
                when (phase) {
                    BrewPhase.BLOOM -> "闷蒸开始，注入${targetWater}克水"
                    BrewPhase.POUR -> "开始注水，目标${targetWater}克"
                    BrewPhase.WAIT -> "注水量达标时请暂停，等待滴滤"
                    else -> ""
                }
            }
            _uiState.value = _uiState.value.copy(voicePrompt = prompt)
            speak(prompt)
        }

        brewTimer.onPhaseCountdownEnd = { phase ->
            val prompt = when (phase) {
                BrewPhase.BLOOM -> "闷蒸完成"
                BrewPhase.POUR -> "注水阶段结束"
                BrewPhase.WAIT -> "滴滤完成"
                else -> ""
            }
            if (prompt.isNotEmpty()) {
                _uiState.value = _uiState.value.copy(voicePrompt = prompt)
                speak(prompt)
            }
        }

        brewTimer.onTick = { remaining ->
            playTickSound(remaining)
        }

        brewTimer.onPhaseComplete = {
            playDingSound()
        }
    }

    private fun speak(text: String) {
        val activeTts = tts
        if (!isTtsReady || text.isBlank() || activeTts == null) {
            Log.w(TAG, "TTS speak skipped: ready=$isTtsReady tts=${if (activeTts == null) "null" else "ok"} text='${text.take(30)}'")
            return
        }
        val utteranceId = "driplab_${System.currentTimeMillis()}"
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val enginesActive = try { activeTts.engines?.joinToString() ?: "n/a" } catch (e: Exception) { "n/a" }
        Log.d(TAG, "TTS speak: id=$utteranceId text='${text.take(50)}' engine=${activeTts.defaultEngine} voicesTotal=$enginesActive")
        val result = activeTts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.SUCCESS) {
            Log.d(TAG, "TTS speak enqueued OK: id=$utteranceId")
        } else {
            Log.e(TAG, "TTS speak FAIL: result=$result, reinitializing")
            isTtsReady = false
            activeTts.stop()
            activeTts.shutdown()
            tts = null
            initTts()
        }
    }

    fun updateCoffeeWeight(weight: Float) {
        val state = _uiState.value
        val ratio = getCurrentRatio(state)
        val calculation = BrewCalculator.calculate(weight, ratio)
        _uiState.value = state.copy(
            coffeeWeight = weight,
            waterAmount = calculation.waterAmount,
            ratioLabel = calculation.ratioLabel,
            suggestedTemp = calculation.suggestedTemp
        )
    }

    fun adjustCoffeeUp() {
        val newWeight = (_uiState.value.coffeeWeight + 0.1f).coerceIn(5f, 150f)
        val rounded = (newWeight * 10).toInt() / 10f
        updateCoffeeWeight(rounded)
        playClickSound()
    }

    fun adjustCoffeeDown() {
        val newWeight = (_uiState.value.coffeeWeight - 0.1f).coerceIn(5f, 150f)
        val rounded = (newWeight * 10).toInt() / 10f
        updateCoffeeWeight(rounded)
        playClickSound()
    }

    fun adjustCoffeeUpFast() {
        val newWeight = (_uiState.value.coffeeWeight + 0.5f).coerceIn(5f, 150f)
        val rounded = (newWeight * 10).toInt() / 10f
        updateCoffeeWeight(rounded)
        playClickSound()
    }

    fun adjustCoffeeDownFast() {
        val newWeight = (_uiState.value.coffeeWeight - 0.5f).coerceIn(5f, 150f)
        val rounded = (newWeight * 10).toInt() / 10f
        updateCoffeeWeight(rounded)
        playClickSound()
    }

    fun selectRatioPreset(index: Int) {
        val state = _uiState.value
        if (index == state.ratioPresets.size - 1) {
            _uiState.value = state.copy(selectedRatioPreset = index)
            return
        }
        val ratio = state.ratioPresets[index].ratio
        val calculation = BrewCalculator.calculate(state.coffeeWeight, ratio)
        _uiState.value = state.copy(
            selectedRatioPreset = index,
            waterAmount = calculation.waterAmount,
            ratioLabel = calculation.ratioLabel,
            suggestedTemp = calculation.suggestedTemp
        )
    }

    fun updateCustomRatio(ratio: Float) {
        val state = _uiState.value
        val calculation = BrewCalculator.calculate(state.coffeeWeight, ratio)
        _uiState.value = state.copy(
            customRatio = ratio,
            waterAmount = calculation.waterAmount,
            ratioLabel = "1:${ratio.toInt()}",
            suggestedTemp = calculation.suggestedTemp
        )
    }

    fun updateTemperature(temp: Int) {
        _uiState.value = _uiState.value.copy(temperature = temp)
    }

    fun adjustTempUp() {
        val newTemp = (_uiState.value.temperature + 1).coerceIn(60, 100)
        _uiState.value = _uiState.value.copy(temperature = newTemp)
    }

    fun adjustTempDown() {
        val newTemp = (_uiState.value.temperature - 1).coerceIn(60, 100)
        _uiState.value = _uiState.value.copy(temperature = newTemp)
    }

    fun applyRecipe(recipe: Recipe) {
        _uiState.value = _uiState.value.copy(
            selectedRecipe = recipe,
            selectedRecipeId = recipe.id,
            temperature = recipe.temperature,
            coffeeWeight = recipe.coffeeWeight,
            currentMethod = recipe.method,
            showRecipeDropdown = false,
            showRecipeConfirmDialog = false,
            prepPrompt = ""
        )
        updateCoffeeWeight(recipe.coffeeWeight)
        selectRatioByLabel(recipe.waterRatio)
        saveLastRecipeId(recipe.id)
    }

    fun showRecipeConfirmDialog(recipe: Recipe) {
        _uiState.value = _uiState.value.copy(
            showRecipeConfirmDialog = true,
            pendingRecipe = recipe
        )
    }

    fun dismissRecipeConfirmDialog() {
        _uiState.value = _uiState.value.copy(
            showRecipeConfirmDialog = false,
            pendingRecipe = null
        )
    }

    fun confirmPendingRecipe() {
        val recipe = _uiState.value.pendingRecipe ?: return
        applyRecipe(recipe)
    }

    fun toggleRecipeDropdown() {
        _uiState.value = _uiState.value.copy(
            showRecipeDropdown = !_uiState.value.showRecipeDropdown
        )
    }

    private fun selectRatioByLabel(label: String) {
        val state = _uiState.value
        val idx = state.ratioPresets.indexOfFirst { it.label == label }
        if (idx >= 0) {
            selectRatioPreset(idx)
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
        val grams = _uiState.value.coffeeWeight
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
                prepToastMessage = msg
            )
        }
    }

    fun speakPreparation() {
        val prepText = _uiState.value.selectedRecipe?.preparation?.trim().orEmpty()
        if (prepText.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                prepPrompt = "",
                prepToastMessage = "当前配方未填写准备提示"
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            prepPrompt = prepText,
            prepToastMessage = null
        )
        Log.d(TAG, "TTS prepare: start text='${prepText.take(50)}' ready=$isTtsReady")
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
                Log.d(TAG, "TTS prepare: speak queued")
            } else {
                Log.w(TAG, "TTS prepare: engine not ready after wait, skipped")
                _uiState.value = _uiState.value.copy(prepToastMessage = "语音引擎尚未就绪，请稍后重试")
            }
        }
    }

    fun clearPrepToastMessage() {
        _uiState.value = _uiState.value.copy(prepToastMessage = null)
    }

    fun startBrewing() {
        val state = _uiState.value
        if (!state.prepDone) {
            _uiState.value = state.copy(prepToastMessage = "请先点击准备并选择咖啡豆")
            return
        }
        if (state.warmupRemaining > 0 || state.brewState.isRunning || state.brewState.isPaused) return
        if (!isTtsReady) {
            initTts()
        }
        deletePendingPhotoFile()
        savedNote = null
        warmupJob?.cancel()
        _uiState.value = state.copy(
            warmupRemaining = WARMUP_SECONDS,
            prepPrompt = "",
            voicePrompt = WARMUP_PROMPT,
            brewStartTime = 0L,
            brewEndTime = 0L,
            brewState = BrewState(),
            noteAutoSaved = false,
            completionHandled = false,
            showPhotoPrompt = false,
            showPhotoConfirm = false,
            pendingPhotoPath = null
        )
        activeMethodSession.setBrewInProgress(true)
        speak(WARMUP_PROMPT)
        warmupJob = viewModelScope.launch {
            for (remaining in WARMUP_SECONDS downTo 1) {
                _uiState.value = _uiState.value.copy(warmupRemaining = remaining)
                if (remaining <= 3) playTickSound(remaining)
                delay(1000)
            }
            if (_uiState.value.warmupRemaining <= 0) return@launch
            playDingSound()
            _uiState.value = _uiState.value.copy(warmupRemaining = 0)
            beginBrewAfterWarmup()
        }
    }

    private fun beginBrewAfterWarmup() {
        beanPrep.markStarted()
        val state = _uiState.value
        val selected = state.selectedRecipe
        val recipe = if (selected != null) {
            buildProportionalRecipe(selected, state.waterAmount)
        } else {
            createDefaultRecipe(state)
        }
        val startTime = System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(
            brewStartTime = startTime,
            noteAutoSaved = false,
            prepPrompt = "",
            completionHandled = false
        )
        brewTimer.loadRecipe(recipe)
        brewTimer.start()

        viewModelScope.launch {
            brewTimer.brewState.collect { brewState ->
                _uiState.value = _uiState.value.copy(brewState = brewState)
                activeMethodSession.setBrewInProgress(brewState.isRunning || brewState.isPaused)
                if (brewState.isComplete && !_uiState.value.completionHandled) {
                    _uiState.value = _uiState.value.copy(
                        completionHandled = true,
                        showPhotoPrompt = true
                    )
                    saveBrewNote()
                }
            }
        }
    }

    private fun buildProportionalRecipe(original: Recipe, newTotalWater: Float): Recipe {
        val originalTotal = original.steps.sumOf { it.targetWater }.toFloat()
        if (originalTotal <= 0f) return original
        val scaleFactor = newTotalWater / originalTotal

        val originalTotalDuration = original.steps.sumOf { it.duration }
        val newTotalDuration = (originalTotalDuration * scaleFactor).toInt()

        return original.copy(
            steps = original.steps.map { step ->
                val newWater = if (step.waterRatio > 0f) {
                    (newTotalWater * step.waterRatio / 100f).roundToInt()
                } else {
                    (step.targetWater * scaleFactor).roundToInt()
                }
                val newDuration = if (step.durationRatio > 0f) {
                    (newTotalDuration * step.durationRatio / 100f).roundToInt().coerceAtLeast(1)
                } else {
                    (step.duration * scaleFactor).roundToInt().coerceAtLeast(1)
                }
                step.copy(targetWater = newWater, duration = newDuration)
            }
        )
    }

    fun pauseBrewing() {
        if (_uiState.value.warmupRemaining > 0) return
        brewTimer.pause()
    }

    fun resumeBrewing() {
        if (_uiState.value.warmupRemaining > 0) return
        brewTimer.resume()
    }

    fun stopBrewing() {
        val state = _uiState.value
        val started = state.warmupRemaining == 0 &&
            state.brewStartTime != 0L &&
            state.brewState.currentPhase != BrewPhase.IDLE
        if (!started || state.brewState.isComplete || state.completionHandled) {
            resetBrewing()
            return
        }
        val isLastStep = state.brewState.steps.isNotEmpty() &&
            state.brewState.currentStepIndex == state.brewState.steps.lastIndex
        if (isLastStep) {
            finishAndSave()
        } else {
            _uiState.value = state.copy(showSaveConfirm = true)
        }
    }

    fun confirmSaveAndFinish() {
        finishAndSave()
    }

    fun dismissSaveConfirm() {
        _uiState.value = _uiState.value.copy(showSaveConfirm = false)
    }

    fun discardAndStop() {
        resetBrewing()
    }

    private fun finishAndSave() {
        warmupJob?.cancel()
        warmupJob = null
        brewTimer.finishManually()
        val current = _uiState.value
        _uiState.value = current.copy(
            brewState = current.brewState.copy(
                currentPhase = BrewPhase.COMPLETE,
                isRunning = false,
                isPaused = false,
                isComplete = true,
                stepRemainingSeconds = 0
            ),
            completionHandled = true,
            showPhotoPrompt = true,
            showSaveConfirm = false
        )
        saveBrewNote()
    }

    private fun resetBrewing() {
        warmupJob?.cancel()
        warmupJob = null
        brewTimer.stop()
        deletePendingPhotoFile()
        savedNote = null
        activeMethodSession.setBrewInProgress(false)
        viewModelScope.launch {
            beanPrep.reset()
            _uiState.value = _uiState.value.copy(
                prepDone = false,
                selectedBean = null,
                showBeanPicker = false
            )
        }
        _uiState.value = _uiState.value.copy(
            brewState = BrewState(),
            warmupRemaining = 0,
            voicePrompt = "",
            prepPrompt = "",
            showPhotoPrompt = false,
            showSaveConfirm = false,
            showPhotoConfirm = false,
            pendingPhotoPath = null
        )
    }

    fun advanceToNextStep() {
        if (_uiState.value.warmupRemaining > 0) return
        brewTimer.skipToNextStep()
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

    private var savedNote: BrewNote? = null
    private var pendingSaveJob: kotlinx.coroutines.Job? = null

    private fun saveBrewNote() {
        val state = _uiState.value
        if (state.noteAutoSaved || state.brewStartTime == 0L) return
        val endTime = System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(brewEndTime = endTime, noteAutoSaved = true)

        val recipe = state.selectedRecipe
        val note = BrewNote(
            recipeId = recipe?.id,
            recipeName = recipe?.name ?: "自定义手冲",
            method = state.currentMethod,
            coffeeWeight = state.coffeeWeight,
            waterRatio = state.ratioLabel,
            temperature = state.temperature,
            brewDate = System.currentTimeMillis(),
            startTimeMillis = state.brewStartTime,
            endTimeMillis = endTime,
            totalTime = state.brewState.elapsedSeconds,
            rating = 0,
            review = "",
            photoPath = "",
            beanBrand = beanPrep.selectedBean?.brand.orEmpty(),
            beanSpecies = beanPrep.selectedBean?.species.orEmpty(),
            beanRoastLevel = beanPrep.selectedBean?.roastLevel.orEmpty(),
            beanProcessMethod = beanPrep.selectedBean?.processMethod.orEmpty(),
        )
        savedNote = note
        pendingSaveJob = viewModelScope.launch {
            val id = brewNoteRepository.saveNote(note)
            savedNote = savedNote?.copy(id = id)
        }
    }

    private fun updateSavedNote(transform: (BrewNote) -> BrewNote) {
        viewModelScope.launch {
            pendingSaveJob?.join()
            val base = savedNote ?: return@launch
            val updated = transform(base)
            val finalId = if (updated.id > 0) {
                brewNoteRepository.updateNote(updated)
                updated.id
            } else {
                brewNoteRepository.saveNote(updated)
            }
            savedNote = updated.copy(id = finalId)
        }
    }

    private fun getCurrentRatio(state: PourOverUiState): Float {
        return if (state.selectedRatioPreset == state.ratioPresets.size - 1) {
            state.customRatio
        } else {
            state.ratioPresets[state.selectedRatioPreset].ratio
        }
    }

    private fun createDefaultRecipe(state: PourOverUiState): Recipe {
        val totalWater = state.waterAmount
        return Recipe(
            name = "自定义手冲",
            method = BrewMethod.POUR_OVER,
            coffeeWeight = state.coffeeWeight,
            waterRatio = state.ratioLabel,
            temperature = state.temperature,
            steps = listOf(
                RecipeStep(sequence = 1, phase = BrewPhase.BLOOM, duration = 30, targetWater = (totalWater * 0.15f).toInt(), instruction = "闷蒸30秒"),
                RecipeStep(sequence = 2, phase = BrewPhase.POUR, duration = 45, targetWater = (totalWater * 0.40f).toInt(), instruction = "第一段注水"),
                RecipeStep(sequence = 3, phase = BrewPhase.POUR, duration = 45, targetWater = (totalWater * 0.30f).toInt(), instruction = "第二段注水"),
                RecipeStep(sequence = 4, phase = BrewPhase.WAIT, duration = 30, targetWater = (totalWater * 0.15f).toInt(), instruction = "最后注水并等待滴滤")
            )
        )
    }

    override fun onCleared() {
        super.onCleared()
        activeMethodSession.setBrewInProgress(false)
        isTtsReady = false
        tts?.stop()
        tts?.shutdown()
        soundPool?.release()
    }

    companion object {
        private const val TAG = "DripLab"
        private const val WARMUP_SECONDS = 5
        private const val WARMUP_PROMPT = "检查并倒掉热壶底水"
        private const val PREFS_NAME = "driplab_prefs"
        private const val KEY_LAST_RECIPE_ID = "last_recipe_id"
        private const val KEY_TTS_ENGINE = "tts_engine"
    }
}