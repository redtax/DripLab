package com.driplab.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
import com.driplab.app.core.database.entity.BeanAssociationEntity
import com.driplab.app.core.database.entity.BeanConsumptionEntity
import com.driplab.app.core.database.entity.BrewNoteEntity
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.driplab.app.core.database.entity.OptionLibraryEntity
import com.driplab.app.core.database.entity.FrenchPressNoteEntity
import com.driplab.app.core.database.entity.FrenchPressRecipeEntity
import com.driplab.app.core.database.entity.MokaPotNoteEntity
import com.driplab.app.core.database.entity.MokaPotRecipeEntity
import com.driplab.app.core.database.entity.PortableCoffeeNoteEntity
import com.driplab.app.core.database.entity.PortableCoffeeRecipeEntity
import com.driplab.app.core.database.entity.RecipeEntity
import com.driplab.app.core.database.entity.RecipeStepEntity
import com.driplab.app.core.database.entity.VietnameseDripNoteEntity
import com.driplab.app.core.database.entity.VietnameseDripRecipeEntity

@Database(
    entities = [
        RecipeEntity::class,
        RecipeStepEntity::class,
        BrewNoteEntity::class,
        FrenchPressRecipeEntity::class,
        FrenchPressNoteEntity::class,
        VietnameseDripRecipeEntity::class,
        VietnameseDripNoteEntity::class,
        MokaPotRecipeEntity::class,
        MokaPotNoteEntity::class,
        PortableCoffeeRecipeEntity::class,
        PortableCoffeeNoteEntity::class,
        CoffeeBeanEntity::class,
        OptionLibraryEntity::class,
        BeanAssociationEntity::class,
        BeanConsumptionEntity::class
    ],
    version = 17,
    exportSchema = false
)
abstract class DripLabDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun brewNoteDao(): BrewNoteDao
    abstract fun frenchPressRecipeDao(): FrenchPressRecipeDao
    abstract fun frenchPressNoteDao(): FrenchPressNoteDao
    abstract fun vietnameseDripRecipeDao(): VietnameseDripRecipeDao
    abstract fun vietnameseDripNoteDao(): VietnameseDripNoteDao
    abstract fun mokaPotRecipeDao(): MokaPotRecipeDao
    abstract fun mokaPotNoteDao(): MokaPotNoteDao
    abstract fun portableCoffeeRecipeDao(): PortableCoffeeRecipeDao
    abstract fun portableCoffeeNoteDao(): PortableCoffeeNoteDao
    abstract fun coffeeBeanDao(): CoffeeBeanDao
    abstract fun optionLibraryDao(): OptionLibraryDao
    abstract fun beanAssociationDao(): BeanAssociationDao
    abstract fun beanConsumptionDao(): BeanConsumptionDao

    companion object {
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipe_steps ADD COLUMN waterRatio REAL NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipe_steps ADD COLUMN durationRatio REAL NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN equipment TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recipes ADD COLUMN grindSize TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recipes ADD COLUMN beanSuggestion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recipes ADD COLUMN roastLevel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recipes ADD COLUMN flavorTags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recipe_steps ADD COLUMN temperature INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN preparation TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 清理旧共享配方库中所有非手冲的配方与步骤，后续各冲煮方式使用独立配方库
                db.execSQL("DELETE FROM recipe_steps WHERE recipeId IN (SELECT id FROM recipes WHERE method != 'POUR_OVER')")
                db.execSQL("DELETE FROM recipes WHERE method != 'POUR_OVER'")
                // 法压壶独立配方表
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `french_press_recipes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`waterRatio` TEXT NOT NULL, " +
                        "`waterTemperature` INTEGER NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`pourSeconds` INTEGER NOT NULL, " +
                        "`steepSeconds` INTEGER NOT NULL, " +
                        "`pressSeconds` INTEGER NOT NULL, " +
                        "`preparation` TEXT NOT NULL, " +
                        "`equipment` TEXT NOT NULL, " +
                        "`beanSuggestion` TEXT NOT NULL, " +
                        "`roastLevel` TEXT NOT NULL, " +
                        "`flavorTags` TEXT NOT NULL, " +
                        "`isDefault` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                // 法压壶独立笔记表
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `french_press_notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`recipeId` INTEGER, " +
                        "`recipeName` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`waterRatio` TEXT NOT NULL, " +
                        "`waterTemperature` INTEGER NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`pourSeconds` INTEGER NOT NULL, " +
                        "`steepSeconds` INTEGER NOT NULL, " +
                        "`actualSteepSeconds` INTEGER NOT NULL, " +
                        "`pressActualSeconds` INTEGER NOT NULL, " +
                        "`totalSeconds` INTEGER NOT NULL, " +
                        "`brewDate` INTEGER NOT NULL, " +
                        "`rating` INTEGER NOT NULL, " +
                        "`review` TEXT NOT NULL, " +
                        "`acidity` INTEGER, " +
                        "`sweetness` INTEGER, " +
                        "`bitterness` INTEGER, " +
                        "`body` INTEGER, " +
                        "`notes` TEXT NOT NULL, " +
                        "`photoPath` TEXT NOT NULL, " +
                        "FOREIGN KEY(`recipeId`) REFERENCES `french_press_recipes`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_french_press_notes_recipeId` ON `french_press_notes` (`recipeId`)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vietnamese_drip_recipes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`style` TEXT NOT NULL, " +
                        "`equipment` TEXT NOT NULL, " +
                        "`beanSuggestion` TEXT NOT NULL, " +
                        "`roastLevel` TEXT NOT NULL, " +
                        "`flavorTags` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`waterRatio` TEXT NOT NULL, " +
                        "`totalWaterGrams` INTEGER NOT NULL, " +
                        "`targetYieldMinMl` INTEGER NOT NULL, " +
                        "`targetYieldMaxMl` INTEGER NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`condensedMilkGrams` INTEGER NOT NULL, " +
                        "`iceNote` TEXT NOT NULL, " +
                        "`toppingNote` TEXT NOT NULL, " +
                        "`waterTempMin` INTEGER NOT NULL, " +
                        "`waterTempMax` INTEGER NOT NULL, " +
                        "`bloomSeconds` INTEGER NOT NULL, " +
                        "`fillSeconds` INTEGER NOT NULL, " +
                        "`totalMinSeconds` INTEGER NOT NULL, " +
                        "`totalMaxSeconds` INTEGER NOT NULL, " +
                        "`preparation` TEXT NOT NULL, " +
                        "`isDefault` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vietnamese_drip_notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`recipeId` INTEGER, " +
                        "`recipeName` TEXT NOT NULL, " +
                        "`style` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`totalWaterGrams` INTEGER NOT NULL, " +
                        "`condensedMilkGrams` INTEGER NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`actualBloomSeconds` INTEGER NOT NULL, " +
                        "`actualFillSeconds` INTEGER NOT NULL, " +
                        "`totalSeconds` INTEGER NOT NULL, " +
                        "`actualYieldMl` INTEGER, " +
                        "`brewDate` INTEGER NOT NULL, " +
                        "`rating` INTEGER NOT NULL, " +
                        "`review` TEXT NOT NULL, " +
                        "`acidity` INTEGER, " +
                        "`sweetness` INTEGER, " +
                        "`bitterness` INTEGER, " +
                        "`body` INTEGER, " +
                        "`notes` TEXT NOT NULL, " +
                        "`photoPath` TEXT NOT NULL, " +
                        "FOREIGN KEY(`recipeId`) REFERENCES `vietnamese_drip_recipes`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vietnamese_drip_notes_recipeId` ON `vietnamese_drip_notes` (`recipeId`)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `moka_pot_recipes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`equipment` TEXT NOT NULL, " +
                        "`beanSuggestion` TEXT NOT NULL, " +
                        "`roastLevel` TEXT NOT NULL, " +
                        "`flavorTags` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`waterTempMin` INTEGER NOT NULL, " +
                        "`waterTempMax` INTEGER NOT NULL, " +
                        "`targetYieldMinMl` INTEGER NOT NULL, " +
                        "`targetYieldMaxMl` INTEGER NOT NULL, " +
                        "`heatSource` TEXT NOT NULL, " +
                        "`waterLevelNote` TEXT NOT NULL, " +
                        "`preparation` TEXT NOT NULL, " +
                        "`isDefault` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `moka_pot_notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`recipeId` INTEGER, " +
                        "`recipeName` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`waterTempMin` INTEGER NOT NULL, " +
                        "`waterTempMax` INTEGER NOT NULL, " +
                        "`targetYieldMinMl` INTEGER NOT NULL, " +
                        "`targetYieldMaxMl` INTEGER NOT NULL, " +
                        "`actualYieldMl` INTEGER, " +
                        "`heatingSeconds` INTEGER NOT NULL, " +
                        "`flowingSeconds` INTEGER NOT NULL, " +
                        "`coolingSeconds` INTEGER NOT NULL, " +
                        "`totalSeconds` INTEGER NOT NULL, " +
                        "`brewDate` INTEGER NOT NULL, " +
                        "`rating` INTEGER NOT NULL, " +
                        "`review` TEXT NOT NULL, " +
                        "`acidity` INTEGER, " +
                        "`sweetness` INTEGER, " +
                        "`bitterness` INTEGER, " +
                        "`body` INTEGER, " +
                        "`notes` TEXT NOT NULL, " +
                        "`photoPath` TEXT NOT NULL, " +
                        "FOREIGN KEY(`recipeId`) REFERENCES `moka_pot_recipes`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_moka_pot_notes_recipeId` ON `moka_pot_notes` (`recipeId`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `portable_coffee_recipes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`equipment` TEXT NOT NULL, " +
                        "`beanSuggestion` TEXT NOT NULL, " +
                        "`roastLevel` TEXT NOT NULL, " +
                        "`flavorTags` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`waterTempMin` INTEGER NOT NULL, " +
                        "`waterTempMax` INTEGER NOT NULL, " +
                        "`waterMl` INTEGER NOT NULL, " +
                        "`targetYieldMinG` INTEGER NOT NULL, " +
                        "`targetYieldMaxG` INTEGER NOT NULL, " +
                        "`autoStopSeconds` INTEGER NOT NULL, " +
                        "`preparation` TEXT NOT NULL, " +
                        "`isDefault` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `portable_coffee_notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`recipeId` INTEGER, " +
                        "`recipeName` TEXT NOT NULL, " +
                        "`coffeeWeight` REAL NOT NULL, " +
                        "`grindSize` TEXT NOT NULL, " +
                        "`waterTempMin` INTEGER NOT NULL, " +
                        "`waterTempMax` INTEGER NOT NULL, " +
                        "`waterMl` INTEGER NOT NULL, " +
                        "`targetYieldMinG` INTEGER NOT NULL, " +
                        "`targetYieldMaxG` INTEGER NOT NULL, " +
                        "`actualYieldG` INTEGER, " +
                        "`extractionSeconds` INTEGER NOT NULL, " +
                        "`autoStopped` INTEGER NOT NULL, " +
                        "`totalSeconds` INTEGER NOT NULL, " +
                        "`brewDate` INTEGER NOT NULL, " +
                        "`rating` INTEGER NOT NULL, " +
                        "`review` TEXT NOT NULL, " +
                        "`acidity` INTEGER, " +
                        "`sweetness` INTEGER, " +
                        "`bitterness` INTEGER, " +
                        "`body` INTEGER, " +
                        "`notes` TEXT NOT NULL, " +
                        "`photoPath` TEXT NOT NULL, " +
                        "FOREIGN KEY(`recipeId`) REFERENCES `portable_coffee_recipes`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_portable_coffee_notes_recipeId` ON `portable_coffee_notes` (`recipeId`)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "brew_notes",
                    "french_press_notes",
                    "vietnamese_drip_notes",
                    "moka_pot_notes",
                    "portable_coffee_notes"
                ).forEach { table ->
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `photoPaths` TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `coffee_beans` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`brand` TEXT NOT NULL, " +
                        "`variety` TEXT NOT NULL, " +
                        "`species` TEXT NOT NULL, " +
                        "`roastLevel` TEXT NOT NULL, " +
                        "`processMethod` TEXT NOT NULL, " +
                        "`flavors` TEXT NOT NULL, " +
                        "`purchaseDate` INTEGER NOT NULL, " +
                        "`roastDate` INTEGER NOT NULL, " +
                        "`shelfLife` TEXT NOT NULL, " +
                        "`licenseNumber` TEXT NOT NULL, " +
                        "`producer` TEXT NOT NULL, " +
                        "`processingStation` TEXT NOT NULL, " +
                        "`roaster` TEXT NOT NULL, " +
                        "`totalGrams` REAL NOT NULL, " +
                        "`usedGrams` REAL NOT NULL, " +
                        "`remainingGrams` REAL NOT NULL, " +
                        "`displayUnit` TEXT NOT NULL, " +
                        "`storageLocation` TEXT NOT NULL, " +
                        "`brewSuggestions` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`photoPaths` TEXT NOT NULL, " +
                        "`archived` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `option_library` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`value` TEXT NOT NULL, " +
                        "`isPreset` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_option_library_category_value` " +
                        "ON `option_library` (`category`, `value`)"
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "brew_notes",
                    "french_press_notes",
                    "vietnamese_drip_notes",
                    "moka_pot_notes",
                    "portable_coffee_notes"
                ).forEach { table ->
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `beanBrand` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `beanSpecies` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `beanRoastLevel` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `beanProcessMethod` TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `coffee_beans` ADD COLUMN `standardCode` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `coffee_beans` ADD COLUMN `producerAddress` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `coffee_beans` ADD COLUMN `region` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `coffee_beans` ADD COLUMN `origin` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bean_associations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`brand` TEXT NOT NULL, " +
                        "`producer` TEXT NOT NULL, " +
                        "`producerAddress` TEXT NOT NULL, " +
                        "`region` TEXT NOT NULL, " +
                        "`origin` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                // 用已有豆仓数据初始化关联记录，保留原有品牌与生产商的对应关系
                db.execSQL(
                    "INSERT INTO `bean_associations` (`brand`,`producer`,`producerAddress`,`region`,`origin`,`createdAt`) " +
                        "SELECT DISTINCT `brand`,`producer`,'','','',`createdAt` FROM `coffee_beans` " +
                        "WHERE `brand` != '' OR `producer` != ''"
                )
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bean_consumptions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`beanId` INTEGER NOT NULL, " +
                        "`brand` TEXT NOT NULL, " +
                        "`variety` TEXT NOT NULL, " +
                        "`species` TEXT NOT NULL, " +
                        "`purchaseDate` INTEGER NOT NULL, " +
                        "`finishedAt` INTEGER NOT NULL, " +
                        "`totalGrams` REAL NOT NULL, " +
                        "`displayUnit` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }
    }
}