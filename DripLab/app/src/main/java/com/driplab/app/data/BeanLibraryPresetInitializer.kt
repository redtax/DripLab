package com.driplab.app.data

import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.entity.OptionLibraryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BeanLibraryPresetInitializer @Inject constructor() {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.optionLibraryDao()
            val options = BeanLibraryPresets.presets.flatMap { (category, values) ->
                values.map { value ->
                    OptionLibraryEntity(category = category, value = value, isPreset = true)
                }
            }
            dao.insertAllIgnore(options)
        }
    }
}
