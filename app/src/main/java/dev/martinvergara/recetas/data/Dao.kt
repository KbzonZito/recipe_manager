package dev.martinvergara.recetas.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class RecipeName(val id: Long, val title: String)

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes")
    suspend fun all(): List<RecipeEntity>

    @Query("SELECT * FROM recipes WHERE id = :id")
    fun observe(id: Long): Flow<RecipeEntity?>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun get(id: Long): RecipeEntity?

    @Query("SELECT * FROM ingredients WHERE recipeId = :id ORDER BY position")
    fun observeIngredients(id: Long): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients WHERE recipeId = :id ORDER BY position")
    suspend fun ingredients(id: Long): List<IngredientEntity>

    @Query("SELECT * FROM ingredients ORDER BY recipeId, position")
    fun observeAllIngredients(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM steps WHERE recipeId = :id ORDER BY position")
    fun observeSteps(id: Long): Flow<List<StepEntity>>

    @Query("SELECT * FROM steps WHERE recipeId = :id ORDER BY position")
    suspend fun steps(id: Long): List<StepEntity>

    @Query("SELECT * FROM photos WHERE recipeId = :id ORDER BY position")
    fun observePhotos(id: Long): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE recipeId = :id ORDER BY position")
    suspend fun photos(id: Long): List<PhotoEntity>

    @Query("SELECT * FROM photos ORDER BY recipeId, position")
    fun observeAllPhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT fileName FROM photos")
    suspend fun allPhotoFiles(): List<String>

    @Query("SELECT * FROM recipe_tags")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT tag FROM recipe_tags WHERE recipeId = :id ORDER BY tag")
    suspend fun tags(id: Long): List<String>

    @Query("SELECT tag FROM recipe_tags WHERE recipeId = :id ORDER BY tag")
    fun observeTags(id: Long): Flow<List<String>>

    /** Ids of recipes matching a full-text query ("pizz* napo*"). */
    @Query("SELECT rowid FROM recipe_fts WHERE recipe_fts MATCH :query")
    suspend fun search(query: String): List<Long>

    @Insert
    suspend fun insert(recipe: RecipeEntity): Long

    @Update
    suspend fun update(recipe: RecipeEntity): Int

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE recipes SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE recipes SET rating = :rating WHERE id = :id")
    suspend fun setRating(id: Long, rating: Int)

    @Query("SELECT id, title FROM recipes WHERE id != :id AND (id = :root OR parentId = :root) ORDER BY createdAt")
    fun observeVersions(id: Long, root: Long): Flow<List<RecipeName>>

    /** Versions of a deleted recipe stand on their own. */
    @Query("UPDATE recipes SET parentId = NULL WHERE parentId = :id")
    suspend fun orphanVersions(id: Long)

    @Query("SELECT id FROM recipes WHERE parentId = :id")
    suspend fun versionIds(id: Long): List<Long>

    @Query("UPDATE recipes SET parentId = :parent WHERE id IN (:ids)")
    suspend fun setParent(ids: List<Long>, parent: Long)

    @Query("UPDATE recipes SET cookCount = cookCount + 1, untested = 0, lastCookedAt = MAX(COALESCE(lastCookedAt, 0), :at) WHERE id = :id")
    suspend fun markCooked(id: Long, at: Long)

    @Query("DELETE FROM ingredients WHERE recipeId = :id")
    suspend fun clearIngredients(id: Long)

    @Query("DELETE FROM steps WHERE recipeId = :id")
    suspend fun clearSteps(id: Long)

    @Query("DELETE FROM photos WHERE recipeId = :id")
    suspend fun clearPhotos(id: Long)

    @Query("DELETE FROM recipe_tags WHERE recipeId = :id")
    suspend fun clearTags(id: Long)

    @Insert
    suspend fun insertIngredients(items: List<IngredientEntity>)

    @Insert
    suspend fun insertSteps(items: List<StepEntity>)

    @Insert
    suspend fun insertPhotos(items: List<PhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTags(items: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFts(row: RecipeFts)

    @Query("DELETE FROM recipe_fts WHERE rowid = :id")
    suspend fun deleteFts(id: Long)

    /** Saves a recipe and all its parts at once; returns its id. */
    @Transaction
    suspend fun save(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        photos: List<PhotoEntity>,
        tags: List<String>,
        searchBody: String,
    ): Long {
        // Undoing a delete saves a recipe whose row is gone: it goes back in with its own id
        val id = if (recipe.id != 0L && update(recipe) > 0) recipe.id else insert(recipe)
        clearIngredients(id)
        clearSteps(id)
        clearPhotos(id)
        clearTags(id)
        insertIngredients(ingredients.mapIndexed { i, it -> it.copy(id = 0, recipeId = id, position = i) })
        insertSteps(steps.mapIndexed { i, it -> it.copy(id = 0, recipeId = id, position = i) })
        insertPhotos(photos.mapIndexed { i, it -> it.copy(id = 0, recipeId = id, position = i) })
        insertTags(tags.map { TagEntity(id, it) })
        upsertFts(RecipeFts(id, recipe.title, searchBody))
        return id
    }

    @Transaction
    suspend fun deleteWithIndex(id: Long) {
        orphanVersions(id)
        delete(id)
        deleteFts(id)
    }
}

@Dao
interface DoughDao {
    @Query("SELECT * FROM dough_formulas ORDER BY updatedAt DESC")
    fun observeFormulas(): Flow<List<DoughFormulaEntity>>

    @Query("SELECT * FROM dough_formulas ORDER BY updatedAt DESC")
    suspend fun formulas(): List<DoughFormulaEntity>

    @Query("SELECT * FROM dough_formulas WHERE id = :id")
    suspend fun formula(id: Long): DoughFormulaEntity?

    @Query("SELECT * FROM dough_formulas WHERE id = :id")
    fun observeFormula(id: Long): Flow<DoughFormulaEntity?>

    @Upsert
    suspend fun upsertFormula(formula: DoughFormulaEntity): Long

    @Query("DELETE FROM dough_formulas WHERE id = :id")
    suspend fun deleteFormula(id: Long)

    @Query("SELECT * FROM dough_bakes ORDER BY bakedAt DESC")
    fun observeBakes(): Flow<List<DoughBakeEntity>>

    @Query("SELECT * FROM dough_bakes ORDER BY bakedAt DESC")
    suspend fun bakes(): List<DoughBakeEntity>

    @Insert
    suspend fun insertBake(bake: DoughBakeEntity): Long

    @Query("DELETE FROM dough_bakes WHERE id = :id")
    suspend fun deleteBake(id: Long)
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items ORDER BY createdAt")
    fun observe(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items ORDER BY createdAt")
    suspend fun all(): List<ShoppingItemEntity>

    @Upsert
    suspend fun upsert(items: List<ShoppingItemEntity>)

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    suspend fun clearChecked()

    @Query("DELETE FROM shopping_items")
    suspend fun clearAll()
}

@Dao
interface TimerDao {
    @Query("SELECT * FROM timers ORDER BY CASE WHEN endsAt IS NULL THEN 1 ELSE 0 END, endsAt, createdAt")
    fun observe(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers")
    suspend fun all(): List<TimerEntity>

    @Query("SELECT * FROM timers WHERE id = :id")
    suspend fun get(id: Long): TimerEntity?

    @Insert
    suspend fun insert(timer: TimerEntity): Long

    @Update
    suspend fun update(timer: TimerEntity)

    @Query("DELETE FROM timers WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface InboxDao {
    @Query("SELECT * FROM inbox ORDER BY createdAt DESC")
    fun observe(): Flow<List<InboxEntity>>

    @Query("SELECT COUNT(*) FROM inbox")
    fun count(): Flow<Int>

    @Query("SELECT * FROM inbox")
    suspend fun all(): List<InboxEntity>

    @Query("SELECT * FROM inbox WHERE id = :id")
    suspend fun get(id: Long): InboxEntity?

    @Query("SELECT * FROM inbox WHERE id = :id")
    fun observe(id: Long): Flow<InboxEntity?>

    @Upsert
    suspend fun upsert(item: InboxEntity): Long

    @Query("DELETE FROM inbox WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary ORDER BY cookedAt DESC")
    fun observe(): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diary WHERE recipeId = :id ORDER BY cookedAt DESC")
    fun observeFor(id: Long): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diary ORDER BY cookedAt")
    suspend fun all(): List<DiaryEntity>

    @Query("SELECT photo FROM diary WHERE photo IS NOT NULL")
    suspend fun photos(): List<String>

    @Upsert
    suspend fun upsert(entry: DiaryEntity): Long

    @Query("DELETE FROM diary WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE recipes SET cookCount = MAX(0, cookCount - 1), lastCookedAt = (SELECT MAX(cookedAt) FROM diary WHERE recipeId = :recipe) WHERE id = :recipe")
    suspend fun recount(recipe: Long)

    /** Takes an entry out, and the recipe was cooked one time less. */
    @Transaction
    suspend fun remove(entry: DiaryEntity) {
        delete(entry.id)
        entry.recipeId?.let { recount(it) }
    }
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM collections ORDER BY name COLLATE NOCASE")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections")
    suspend fun collections(): List<CollectionEntity>

    @Query("SELECT * FROM collection_recipes")
    fun observeMembers(): Flow<List<CollectionRecipe>>

    @Query("SELECT * FROM collection_recipes")
    suspend fun members(): List<CollectionRecipe>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCollection(c: CollectionEntity): Long

    @Query("UPDATE OR IGNORE collections SET name = :name WHERE id = :id")
    suspend fun renameCollection(id: Long, name: String)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollection(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMembers(m: List<CollectionRecipe>)

    @Query("DELETE FROM collection_recipes WHERE collectionId = :collection AND recipeId = :recipe")
    suspend fun removeMember(collection: Long, recipe: Long)

    @Query("SELECT * FROM week_plan WHERE day BETWEEN :from AND :to ORDER BY day, id")
    fun observeDays(from: Long, to: Long): Flow<List<PlanEntity>>

    @Query("SELECT * FROM week_plan")
    suspend fun plan(): List<PlanEntity>

    @Insert
    suspend fun addToPlan(p: List<PlanEntity>)

    @Query("UPDATE week_plan SET day = :day WHERE id = :id")
    suspend fun movePlan(id: Long, day: Long)

    @Query("DELETE FROM week_plan WHERE id = :id")
    suspend fun removeFromPlan(id: Long)

    @Query("SELECT * FROM pantry ORDER BY name COLLATE NOCASE")
    fun observePantry(): Flow<List<PantryEntity>>

    @Query("SELECT * FROM pantry")
    suspend fun pantry(): List<PantryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToPantry(items: List<PantryEntity>)

    @Query("DELETE FROM pantry WHERE name = :name")
    suspend fun removeFromPantry(name: String)
}
