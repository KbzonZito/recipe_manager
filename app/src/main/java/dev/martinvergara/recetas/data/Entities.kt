package dev.martinvergara.recetas.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val servings: Double? = null,
    val yieldText: String = "",
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null,
    val restMinutes: Int? = null,
    val sourceUrl: String = "",
    val sourceName: String = "",
    val notes: String = "",
    val rating: Int = 0,
    val favorite: Boolean = false,
    val cookCount: Int = 0,
    val lastCookedAt: Long? = null,
    val doughFormulaId: Long? = null,
    /** The recipe this one is a version of. */
    @ColumnInfo(index = true) val parentId: Long? = null,
    /** Written by the assistant and never cooked. */
    @ColumnInfo(defaultValue = "0") val untested: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val totalMinutes: Int? get() = listOfNotNull(prepMinutes, cookMinutes, restMinutes).takeIf { it.isNotEmpty() }?.sum()
    /** Hands-on and oven time, without long rests (what "≤ 30 min" filters mean). */
    val activeMinutes: Int? get() = listOfNotNull(prepMinutes, cookMinutes).takeIf { it.isNotEmpty() }?.sum()
}

@Entity(
    tableName = "ingredients",
    foreignKeys = [ForeignKey(RecipeEntity::class, ["id"], ["recipeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recipeId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    val section: String = "",
    val amount: Double?,
    val amountMax: Double? = null,
    /** [dev.martinvergara.recetas.core.units.MetricUnit] name. */
    val unit: String,
    val name: String,
    val note: String = "",
    val original: String = "",
    val converted: Boolean = false,
)

@Entity(
    tableName = "steps",
    foreignKeys = [ForeignKey(RecipeEntity::class, ["id"], ["recipeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recipeId")],
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    val section: String = "",
    val text: String,
)

@Entity(
    tableName = "photos",
    foreignKeys = [ForeignKey(RecipeEntity::class, ["id"], ["recipeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recipeId")],
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    /** File name inside filesDir/photos. */
    val fileName: String,
)

@Entity(
    tableName = "recipe_tags",
    primaryKeys = ["recipeId", "tag"],
    foreignKeys = [ForeignKey(RecipeEntity::class, ["id"], ["recipeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tag")],
)
data class TagEntity(val recipeId: Long, val tag: String)

/** Full-text index of recipes; rowid is the recipe id. Accents are ignored ("limon" finds "limón"). */
@Fts4(tokenizer = FtsOptions.TOKENIZER_UNICODE61, tokenizerArgs = ["remove_diacritics=2"])
@Entity(tableName = "recipe_fts")
data class RecipeFts(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowId: Long,
    val title: String,
    val body: String,
)

@Entity(tableName = "dough_formulas")
data class DoughFormulaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** [dev.martinvergara.recetas.core.dough.DoughParams] as JSON. */
    val params: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

/** A dough actually made: the log that helps tune the next one. */
@Entity(tableName = "dough_bakes", indices = [Index("formulaId")])
data class DoughBakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val formulaId: Long?,
    val name: String,
    val params: String,
    val notes: String = "",
    val rating: Int = 0,
    val bakedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double?,
    val unit: String,
    /** [dev.martinvergara.recetas.core.units.Aisle] name. */
    val aisle: String,
    val checked: Boolean = false,
    /** Recipe titles it came from, newline separated. */
    val recipes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val durationMs: Long,
    /** When it rings, while running. */
    val endsAt: Long? = null,
    /** Time left while paused. */
    val remainingMs: Long? = null,
    /** Rang and not dismissed yet. */
    val ringing: Boolean = false,
    /** A reminder at a clock time (dough schedule) instead of a countdown. */
    val reminder: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Something shared or photographed that still has to become a recipe. */
@Entity(tableName = "inbox")
data class InboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** A link, or the text itself. */
    val text: String = "",
    /** Names of the pages (images) inside filesDir/inbox, newline separated. */
    val pages: String = "",
    val title: String = "",
    /** What was read, as [ReadRecipe] JSON; empty until then. */
    val draft: String = "",
    /** Name of the [IntakeProblem] that stopped it, if any. */
    val problem: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    val pageFiles: List<String> get() = pages.split('\n').filter { it.isNotBlank() }
}

/** One time a recipe was cooked. Stays when the recipe is deleted: it is a diary. */
@Entity(tableName = "diary", indices = [Index("recipeId"), Index("cookedAt")])
data class DiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long?,
    val title: String,
    val notes: String = "",
    val rating: Int = 0,
    /** File name inside filesDir/photos. */
    val photo: String? = null,
    val cookedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "collections", indices = [Index("name", unique = true)])
data class CollectionEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val createdAt: Long = System.currentTimeMillis())

@Entity(
    tableName = "collection_recipes",
    primaryKeys = ["collectionId", "recipeId"],
    foreignKeys = [
        ForeignKey(CollectionEntity::class, ["id"], ["collectionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(RecipeEntity::class, ["id"], ["recipeId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("recipeId")],
)
data class CollectionRecipe(val collectionId: Long, val recipeId: Long)

/** A recipe planned for a day (days since 1970). */
@Entity(
    tableName = "week_plan",
    foreignKeys = [ForeignKey(RecipeEntity::class, ["id"], ["recipeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recipeId"), Index("day")],
)
data class PlanEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val day: Long, val recipeId: Long, val factor: Double = 1.0)

/** Something that is always at home. */
@Entity(tableName = "pantry")
data class PantryEntity(@PrimaryKey val name: String, val createdAt: Long = System.currentTimeMillis())
