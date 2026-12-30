package com.driplab.app.di

import android.content.Context
import androidx.room.Room
import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.dao.BeanAssociationDao
import com.driplab.app.core.database.dao.BeanConsumptionDao
import com.driplab.app.core.database.dao.BrewNoteDao
import com.driplab.app.core.database.dao.CoffeeBeanDao
import com.driplab.app.core.database.dao.OptionLibraryDao
import com.driplab.app.core.database.dao.FrenchPressNoteDao
import com.driplab.app.core.database.dao.FrenchPressRecipeDao
import com.driplab.app.core.database.dao.MokaPotNoteDao
import com.driplab.app.core.database.dao.MokaPotRecipeDao
import com.driplab.app.core.database.dao.PortableCoffeeNoteDao
import com.driplab.app.core.database.dao.PortableCoffeeRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.dao.VietnameseDripNoteDao
import com.driplab.app.core.database.dao.VietnameseDripRecipeDao
import com.driplab.app.data.BeanLibraryPresetInitializer
import com.driplab.app.data.FrenchPressPresetInitializer
import com.driplab.app.data.MokaPotPresetInitializer
import com.driplab.app.data.PortableCoffeePresetInitializer
import com.driplab.app.data.PresetRecipeInitializer
import com.driplab.app.data.VietnameseDripPresetInitializer
import com.driplab.app.data.repository.BrewNoteRepositoryImpl
import com.driplab.app.data.repository.FrenchPressNoteRepositoryImpl
import com.driplab.app.data.repository.FrenchPressRecipeRepositoryImpl
import com.driplab.app.data.repository.MokaPotNoteRepositoryImpl
import com.driplab.app.data.repository.MokaPotRecipeRepositoryImpl
import com.driplab.app.data.repository.PortableCoffeeNoteRepositoryImpl
import com.driplab.app.data.repository.PortableCoffeeRecipeRepositoryImpl
import com.driplab.app.data.repository.RecipeRepositoryImpl
import com.driplab.app.data.repository.VietnameseDripNoteRepositoryImpl
import com.driplab.app.data.repository.VietnameseDripRecipeRepositoryImpl
import com.driplab.app.domain.repository.BrewNoteRepository
import com.driplab.app.domain.repository.FrenchPressNoteRepository
import com.driplab.app.domain.repository.FrenchPressRecipeRepository
import com.driplab.app.domain.repository.MokaPotNoteRepository
import com.driplab.app.domain.repository.MokaPotRecipeRepository
import com.driplab.app.domain.repository.PortableCoffeeNoteRepository
import com.driplab.app.domain.repository.PortableCoffeeRecipeRepository
import com.driplab.app.domain.repository.RecipeRepository
import com.driplab.app.domain.repository.VietnameseDripNoteRepository
import com.driplab.app.domain.repository.VietnameseDripRecipeRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        presetInitializer: PresetRecipeInitializer,
        frenchPressPresetInitializer: FrenchPressPresetInitializer,
        vietnameseDripPresetInitializer: VietnameseDripPresetInitializer,
        mokaPotPresetInitializer: MokaPotPresetInitializer,
        portableCoffeePresetInitializer: PortableCoffeePresetInitializer,
        beanLibraryPresetInitializer: BeanLibraryPresetInitializer
    ): DripLabDatabase {
        val db = Room.databaseBuilder(
            context,
            DripLabDatabase::class.java,
            "driplab.db"
        ).addMigrations(
            DripLabDatabase.MIGRATION_4_5,
            DripLabDatabase.MIGRATION_5_6,
            DripLabDatabase.MIGRATION_6_7,
            DripLabDatabase.MIGRATION_7_8,
            DripLabDatabase.MIGRATION_8_9,
            DripLabDatabase.MIGRATION_9_10,
            DripLabDatabase.MIGRATION_10_11,
            DripLabDatabase.MIGRATION_11_12,
            DripLabDatabase.MIGRATION_12_13,
            DripLabDatabase.MIGRATION_13_14,
            DripLabDatabase.MIGRATION_14_15,
            DripLabDatabase.MIGRATION_15_16,
            DripLabDatabase.MIGRATION_16_17
        ).build()
        presetInitializer.initialize(db)
        frenchPressPresetInitializer.initialize(db)
        vietnameseDripPresetInitializer.initialize(db)
        mokaPotPresetInitializer.initialize(db)
        portableCoffeePresetInitializer.initialize(db)
        beanLibraryPresetInitializer.initialize(db)
        return db
    }

    @Provides
    fun provideRecipeDao(database: DripLabDatabase): RecipeDao {
        return database.recipeDao()
    }

    @Provides
    fun provideBrewNoteDao(database: DripLabDatabase): BrewNoteDao {
        return database.brewNoteDao()
    }

    @Provides
    fun provideFrenchPressRecipeDao(database: DripLabDatabase): FrenchPressRecipeDao {
        return database.frenchPressRecipeDao()
    }

    @Provides
    fun provideFrenchPressNoteDao(database: DripLabDatabase): FrenchPressNoteDao {
        return database.frenchPressNoteDao()
    }

    @Provides
    fun provideVietnameseDripRecipeDao(database: DripLabDatabase): VietnameseDripRecipeDao {
        return database.vietnameseDripRecipeDao()
    }

    @Provides
    fun provideVietnameseDripNoteDao(database: DripLabDatabase): VietnameseDripNoteDao {
        return database.vietnameseDripNoteDao()
    }

    @Provides
    fun provideMokaPotRecipeDao(database: DripLabDatabase): MokaPotRecipeDao {
        return database.mokaPotRecipeDao()
    }

    @Provides
    fun provideMokaPotNoteDao(database: DripLabDatabase): MokaPotNoteDao {
        return database.mokaPotNoteDao()
    }

    @Provides
    fun providePortableCoffeeRecipeDao(database: DripLabDatabase): PortableCoffeeRecipeDao {
        return database.portableCoffeeRecipeDao()
    }

    @Provides
    fun providePortableCoffeeNoteDao(database: DripLabDatabase): PortableCoffeeNoteDao {
        return database.portableCoffeeNoteDao()
    }

    @Provides
    fun provideCoffeeBeanDao(database: DripLabDatabase): CoffeeBeanDao {
        return database.coffeeBeanDao()
    }

    @Provides
    fun provideOptionLibraryDao(database: DripLabDatabase): OptionLibraryDao {
        return database.optionLibraryDao()
    }

    @Provides
    fun provideBeanAssociationDao(database: DripLabDatabase): BeanAssociationDao {
        return database.beanAssociationDao()
    }

    @Provides
    fun provideBeanConsumptionDao(database: DripLabDatabase): BeanConsumptionDao {
        return database.beanConsumptionDao()
    }

    @Provides
    @Singleton
    fun provideGson(): Gson {
        return GsonBuilder().setPrettyPrinting().create()
    }

    @Provides
    @Singleton
    fun provideRecipeRepository(impl: RecipeRepositoryImpl): RecipeRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideBrewNoteRepository(impl: BrewNoteRepositoryImpl): BrewNoteRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideFrenchPressRecipeRepository(impl: FrenchPressRecipeRepositoryImpl): FrenchPressRecipeRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideFrenchPressNoteRepository(impl: FrenchPressNoteRepositoryImpl): FrenchPressNoteRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideVietnameseDripRecipeRepository(impl: VietnameseDripRecipeRepositoryImpl): VietnameseDripRecipeRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideVietnameseDripNoteRepository(impl: VietnameseDripNoteRepositoryImpl): VietnameseDripNoteRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideMokaPotRecipeRepository(impl: MokaPotRecipeRepositoryImpl): MokaPotRecipeRepository {
        return impl
    }

    @Provides
    @Singleton
    fun provideMokaPotNoteRepository(impl: MokaPotNoteRepositoryImpl): MokaPotNoteRepository {
        return impl
    }

    @Provides
    @Singleton
    fun providePortableCoffeeRecipeRepository(impl: PortableCoffeeRecipeRepositoryImpl): PortableCoffeeRecipeRepository {
        return impl
    }

    @Provides
    @Singleton
    fun providePortableCoffeeNoteRepository(impl: PortableCoffeeNoteRepositoryImpl): PortableCoffeeNoteRepository {
        return impl
    }
}
