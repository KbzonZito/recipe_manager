package dev.martinvergara.recetas.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RecipeEntity::class, IngredientEntity::class, StepEntity::class, PhotoEntity::class, TagEntity::class,
        RecipeFts::class, DoughFormulaEntity::class, DoughBakeEntity::class, ShoppingItemEntity::class, TimerEntity::class,
        InboxEntity::class, DiaryEntity::class, CollectionEntity::class, CollectionRecipe::class, PlanEntity::class, PantryEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipes(): RecipeDao
    abstract fun dough(): DoughDao
    abstract fun shopping(): ShoppingDao
    abstract fun timers(): TimerDao
    abstract fun inbox(): InboxDao
    abstract fun diary(): DiaryDao
    abstract fun plan(): PlanDao

    companion object {
        const val NAME = "recetas.db"

        /** 0.4: versions, inbox, diary, collections, week and pantry. What was already cooked opens the diary. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN parentId INTEGER")
                db.execSQL("ALTER TABLE recipes ADD COLUMN untested INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipes_parentId` ON `recipes` (`parentId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `inbox` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, `pages` TEXT NOT NULL, `title` TEXT NOT NULL, `draft` TEXT NOT NULL, `problem` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `diary` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `recipeId` INTEGER, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `rating` INTEGER NOT NULL, `photo` TEXT, `cookedAt` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_diary_recipeId` ON `diary` (`recipeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_diary_cookedAt` ON `diary` (`cookedAt`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `collections` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_collections_name` ON `collections` (`name`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `collection_recipes` (`collectionId` INTEGER NOT NULL, `recipeId` INTEGER NOT NULL, PRIMARY KEY(`collectionId`, `recipeId`), FOREIGN KEY(`collectionId`) REFERENCES `collections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_recipes_recipeId` ON `collection_recipes` (`recipeId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `week_plan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, `recipeId` INTEGER NOT NULL, `factor` REAL NOT NULL, FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_week_plan_recipeId` ON `week_plan` (`recipeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_week_plan_day` ON `week_plan` (`day`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `pantry` (`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`name`))")
                db.execSQL("INSERT INTO diary (recipeId, title, notes, rating, photo, cookedAt) SELECT id, title, '', 0, NULL, lastCookedAt FROM recipes WHERE lastCookedAt IS NOT NULL")
            }
        }

        // Future versions add Migration objects here; never fallbackToDestructiveMigration: recipes are user data
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME).addMigrations(MIGRATION_1_2).build()
    }
}
