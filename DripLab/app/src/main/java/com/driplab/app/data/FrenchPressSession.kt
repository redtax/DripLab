package com.driplab.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 法压壶当前选定配方的会话状态（内存级，不持久化）。
 */
@Singleton
class FrenchPressSession @Inject constructor() {
    private val _selectedRecipeId = MutableStateFlow<Long?>(null)
    val selectedRecipeId: StateFlow<Long?> = _selectedRecipeId.asStateFlow()

    fun selectRecipe(id: Long) {
        _selectedRecipeId.value = id
    }
}
