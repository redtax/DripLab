package com.driplab.app.data

import com.driplab.app.domain.model.BrewMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 会话级当前冲煮方式：仅保存在内存，不持久化、不进备份。
 * 程序冷启动后默认手冲。
 */
@Singleton
class ActiveMethodSession @Inject constructor() {
    private val _activeMethod = MutableStateFlow(BrewMethod.POUR_OVER)
    val activeMethod: StateFlow<BrewMethod> = _activeMethod.asStateFlow()

    private val _brewInProgress = MutableStateFlow(false)
    val brewInProgress: StateFlow<Boolean> = _brewInProgress.asStateFlow()

    private val _resetSignal = MutableStateFlow(0L)
    val resetSignal: StateFlow<Long> = _resetSignal.asStateFlow()

    fun setActiveMethod(method: BrewMethod) {
        if (_activeMethod.value != method) {
            _resetSignal.value = _resetSignal.value + 1
            _activeMethod.value = method
        }
    }

    fun setBrewInProgress(inProgress: Boolean) {
        _brewInProgress.value = inProgress
    }
}
