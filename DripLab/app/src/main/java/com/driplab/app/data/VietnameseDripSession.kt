package com.driplab.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VietnameseDripSession @Inject constructor() {
    private val _selectedRecipeId = MutableStateFlow<Long?>(null)
    val selectedRecipeId: StateFlow<Long?> = _selectedRecipeId.asStateFlow()

    fun selectRecipe(id: Long) {
        _selectedRecipeId.value = id
    }
}
