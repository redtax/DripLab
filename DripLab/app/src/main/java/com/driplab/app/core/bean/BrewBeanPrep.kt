package com.driplab.app.core.bean

import com.driplab.app.core.database.dao.CoffeeBeanDao
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import kotlin.math.max

class BrewBeanPrep(private val dao: CoffeeBeanDao) {
    var selectedBean: CoffeeBeanEntity? = null
        private set
    var prepared: Boolean = false
        private set
    private var deductedBeanId: Long? = null
    private var deductedGrams: Float = 0f
    private var deductionConsumed: Boolean = false

    suspend fun confirm(bean: CoffeeBeanEntity?, grams: Float): CoffeeBeanEntity? {
        restoreIfUnused()
        prepared = true
        deductionConsumed = false
        if (bean == null) {
            selectedBean = null
            return null
        }
        val amount = max(0f, grams)
        val latest = if (amount > 0f) {
            val current = dao.getById(bean.id) ?: bean
            val updated = current.copy(
                usedGrams = current.usedGrams + amount,
                remainingGrams = max(0f, current.remainingGrams - amount),
                updatedAt = System.currentTimeMillis()
            )
            dao.update(updated)
            deductedBeanId = current.id
            deductedGrams = amount
            updated
        } else {
            bean
        }
        selectedBean = latest
        return latest
    }

    fun markStarted() {
        deductionConsumed = true
    }

    suspend fun reset() {
        restoreIfUnused()
        selectedBean = null
        prepared = false
        deductedBeanId = null
        deductedGrams = 0f
        deductionConsumed = false
    }

    private suspend fun restoreIfUnused() {
        val id = deductedBeanId ?: return
        if (deductionConsumed) return
        val current = dao.getById(id)
        if (current != null) {
            dao.update(
                current.copy(
                    usedGrams = max(0f, current.usedGrams - deductedGrams),
                    remainingGrams = current.remainingGrams + deductedGrams,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        deductedBeanId = null
        deductedGrams = 0f
    }
}
