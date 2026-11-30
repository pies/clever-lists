package pl.ninozaur.lists.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

enum class ListKind { SHOPPING, TODO }

@Entity(tableName = "lists")
data class ListEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val kind: ListKind,
  val position: Int,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "items",
  foreignKeys = [ForeignKey(ListEntity::class, ["id"], ["listId"], onDelete = ForeignKey.CASCADE)],
  indices = [Index("listId")],
)
data class ItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val listId: Long,
  val name: String,
  /** [pl.ninozaur.lists.smart.productKey] of the name: what "the same product" means. */
  val key: String,
  val quantity: Double? = null,
  /** A [pl.ninozaur.lists.smart.Unit] name. */
  val unit: String? = null,
  /** A [pl.ninozaur.lists.smart.Category] name; null on to-do lists. */
  val category: String? = null,
  val checked: Boolean = false,
  val position: Long = System.currentTimeMillis(),
  val checkedAt: Long? = null,
  /** The [StoreEntity] it's to be bought in; null for any. */
  @ColumnInfo(defaultValue = "NULL") val storeId: Long? = null,
)

/** Everything ever added to a shopping list: for suggestions and for sections the user chose. */
@Entity(tableName = "products")
data class ProductEntity(
  @PrimaryKey val key: String,
  val name: String,
  val category: String?,
  /** The user put it in [category] by hand: that beats the dictionary from now on. */
  val userCategory: Boolean = false,
  val uses: Int = 0,
  val lastUsed: Long = 0,
  /** The user wrote this name when correcting an item: it's kept whole and written their way. */
  @ColumnInfo(defaultValue = "0") val learned: Boolean = false,
  /** The store it was last put in: new items of it go there too. */
  @ColumnInfo(defaultValue = "NULL") val storeId: Long? = null,
)

/** Where one of the user's stores is: a shop of it they said they were in. */
@Entity(tableName = "store_places", indices = [Index("storeId")])
data class StorePlaceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val storeId: Long,
  val lat: Double,
  val lng: Double,
  val createdAt: Long = System.currentTimeMillis(),
)

/** A shop the user buys in. [chain] is a [pl.ninozaur.lists.smart.Chain] id, for its logo. */
@Entity(tableName = "stores")
data class StoreEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val chain: String?,
  val position: Int,
)

/** A phrase the app got wrong (often misheard) and the name the user corrected it to. */
@Entity(tableName = "aliases")
data class AliasEntity(
  @PrimaryKey val key: String,
  val said: String,
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

data class ListSummary(
  @Embedded val list: ListEntity,
  val total: Int,
  val done: Int,
)

class Converters {
  @TypeConverter fun kindToString(k: ListKind) = k.name
  @TypeConverter fun stringToKind(s: String) = ListKind.valueOf(s)
}

@Dao
interface ListDao {
  @Query("""SELECT l.*, (SELECT COUNT(*) FROM items i WHERE i.listId = l.id) AS total,
    (SELECT COUNT(*) FROM items i WHERE i.listId = l.id AND i.checked) AS done
    FROM lists l ORDER BY l.position, l.id""")
  fun summaries(): Flow<List<ListSummary>>

  @Query("SELECT * FROM lists WHERE id = :id") fun list(id: Long): Flow<ListEntity?>
  @Query("SELECT COALESCE(MAX(position), 0) + 1 FROM lists") suspend fun nextPosition(): Int
  @Insert suspend fun insert(list: ListEntity): Long
  @Query("UPDATE lists SET name = :name WHERE id = :id") suspend fun rename(id: Long, name: String)
  @Query("DELETE FROM lists WHERE id = :id") suspend fun delete(id: Long)

  @Query("SELECT * FROM items WHERE listId = :listId ORDER BY position, id") fun items(listId: Long): Flow<List<ItemEntity>>
  @Query("SELECT * FROM items WHERE listId = :listId AND key = :key LIMIT 1") suspend fun itemByKey(listId: Long, key: String): ItemEntity?
  @Insert suspend fun insertItem(item: ItemEntity): Long
  @Update suspend fun updateItem(item: ItemEntity)
  @Query("DELETE FROM items WHERE id IN (:ids)") suspend fun deleteItems(ids: List<Long>)
  @Query("UPDATE items SET checked = :checked, checkedAt = :at WHERE id = :id") suspend fun setChecked(id: Long, checked: Boolean, at: Long?)
  @Query("DELETE FROM items WHERE listId = :listId AND checked") suspend fun deleteChecked(listId: Long)
  @Query("UPDATE items SET checked = 0, checkedAt = NULL WHERE listId = :listId") suspend fun uncheckAll(listId: Long)
  @Query("UPDATE items SET category = :category WHERE key = :key AND category IS NOT NULL") suspend fun recategorize(key: String, category: String)

  @Query("SELECT * FROM products WHERE key = :key") suspend fun product(key: String): ProductEntity?
  @Query("SELECT * FROM products WHERE userCategory OR learned") suspend fun learned(): List<ProductEntity>
  @Query("SELECT * FROM products WHERE userCategory OR learned ORDER BY name COLLATE NOCASE") fun learnedFlow(): Flow<List<ProductEntity>>
  @Query("UPDATE products SET learned = 0, userCategory = 0 WHERE key = :key") suspend fun forgetProduct(key: String)

  @Query("SELECT * FROM aliases") suspend fun aliases(): List<AliasEntity>
  @Query("SELECT * FROM aliases ORDER BY said COLLATE NOCASE") fun aliasesFlow(): Flow<List<AliasEntity>>
  @Upsert suspend fun upsertAlias(a: AliasEntity)
  @Query("DELETE FROM aliases WHERE key = :key") suspend fun deleteAlias(key: String)
  @Upsert suspend fun upsertProduct(p: ProductEntity)

  @Query("SELECT * FROM stores ORDER BY position, id") fun storesFlow(): Flow<List<StoreEntity>>
  @Query("SELECT * FROM stores ORDER BY position, id") suspend fun stores(): List<StoreEntity>
  @Query("SELECT COUNT(*) FROM stores") suspend fun storeCount(): Int
  @Insert suspend fun insertStore(s: StoreEntity): Long
  @Update suspend fun updateStores(s: List<StoreEntity>)
  @Query("DELETE FROM stores WHERE id = :id") suspend fun deleteStore(id: Long)
  @Query("UPDATE items SET storeId = NULL WHERE storeId = :id") suspend fun unassignItems(id: Long)
  @Query("UPDATE products SET storeId = NULL WHERE storeId = :id") suspend fun unassignProducts(id: Long)

  @Query("SELECT * FROM store_places") suspend fun places(): List<StorePlaceEntity>
  @Query("SELECT * FROM store_places ORDER BY createdAt") fun placesFlow(): Flow<List<StorePlaceEntity>>
  @Query("SELECT * FROM store_places WHERE id = :id") suspend fun place(id: Long): StorePlaceEntity?
  @Insert suspend fun insertPlace(p: StorePlaceEntity): Long
  @Query("DELETE FROM store_places WHERE id = :id") suspend fun deletePlace(id: Long)
  @Query("DELETE FROM store_places WHERE storeId = :storeId") suspend fun deletePlacesOf(storeId: Long)
  @Query("SELECT * FROM stores WHERE id = :id") suspend fun store(id: Long): StoreEntity?

  /** Everything still to buy, on every shopping list. */
  @Query("SELECT i.* FROM items i JOIN lists l ON l.id = i.listId WHERE l.kind = 'SHOPPING' AND NOT i.checked ORDER BY i.listId, i.position")
  suspend fun openShoppingItems(): List<ItemEntity>
  @Query("SELECT * FROM products WHERE key LIKE :prefix || '%' OR key LIKE '% ' || :prefix || '%' ORDER BY uses DESC, lastUsed DESC LIMIT 8")
  suspend fun suggest(prefix: String): List<ProductEntity>
}

@Database(
  entities = [ListEntity::class, ItemEntity::class, ProductEntity::class, AliasEntity::class, StoreEntity::class, StorePlaceEntity::class],
  version = 4,
  autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
@TypeConverters(Converters::class)
abstract class AppDb : RoomDatabase() {
  abstract fun dao(): ListDao

  companion object {
    fun open(context: Context) = Room.databaseBuilder(context, AppDb::class.java, "lists.db").build()
  }
}
