package com.carsgooner.tolyan

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

enum class RepurchaseStatus(val title: String) {
    YES("Куплю ещё"),
    MAYBE("Подумаю"),
    NO("Больше не куплю");

    companion object {
        fun fromName(value: String): RepurchaseStatus =
            entries.firstOrNull { it.name == value } ?: MAYBE
    }
}

enum class SortOption(val title: String) {
    NEWEST("Сначала новые"),
    OLDEST("Сначала старые"),
    BEST("Сначала лучшие"),
    WORST("Сначала худшие"),
    NAME("По алфавиту"),
    PRICE("По цене")
}

enum class ThemeMode(val title: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "📦",
    val isCustom: Boolean = false
)

@Serializable
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val categoryId: Long = 16,
    val rating: Int = 7,
    val comment: String = "",
    val spansJson: String = "[]",
    val photoPath: String? = null,
    val price: Double? = null,
    val store: String = "",
    val repurchase: String = RepurchaseStatus.YES.name,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

val DEFAULT_CATEGORIES = listOf(
    CategoryEntity(id = 1, name = "Энергетики", emoji = "⚡"),
    CategoryEntity(id = 2, name = "Газировка", emoji = "🥤"),
    CategoryEntity(id = 3, name = "Соки и воды", emoji = "🧃"),
    CategoryEntity(id = 4, name = "Кофе и чай", emoji = "☕"),
    CategoryEntity(id = 5, name = "Шоколад и батончики", emoji = "🍫"),
    CategoryEntity(id = 6, name = "Сладости и десерты", emoji = "🍬"),
    CategoryEntity(id = 7, name = "Печенье и выпечка", emoji = "🍪"),
    CategoryEntity(id = 8, name = "Чипсы и сухарики", emoji = "🥔"),
    CategoryEntity(id = 9, name = "Снеки и орехи", emoji = "🍿"),
    CategoryEntity(id = 10, name = "Мороженое", emoji = "🍦"),
    CategoryEntity(id = 11, name = "Фастфуд и готовая еда", emoji = "🍔"),
    CategoryEntity(id = 12, name = "Молочные продукты", emoji = "🥛"),
    CategoryEntity(id = 13, name = "Сыры и колбасы", emoji = "🧀"),
    CategoryEntity(id = 14, name = "Мясо и рыба", emoji = "🥩"),
    CategoryEntity(id = 15, name = "Лапша и соусы", emoji = "🍜"),
    CategoryEntity(id = 16, name = "Другое", emoji = "📦")
)

@Dao
interface AppDao {
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM products")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity): Long

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()
}

@Database(
    entities = [ProductEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tolyan_diary.db"
                ).build().also { INSTANCE = it }
            }
    }
}
