package dev.martinvergara.recetas.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecipeEntity::class, IngredientEntity::class, StepEntity::class, PhotoEntity::class, TagEntity::class,
        RecipeFts::class, DoughFormulaEntity::class, DoughBakeEntity::class, ShoppingItemEntity::class, TimerEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipes(): RecipeDao
    abstract fun dough(): DoughDao
    abstract fun shopping(): ShoppingDao
    abstract fun timers(): TimerDao

    companion object {
        const val NAME = "recetas.db"

        // Future versions add Migration objects here; never fallbackToDestructiveMigration: recipes are user data
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME).build()
    }
}
