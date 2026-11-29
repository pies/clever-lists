package pl.ninozaur.lists.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import pl.ninozaur.lists.smart.Categorizer
import pl.ninozaur.lists.smart.Category
import pl.ninozaur.lists.smart.ParsedItem
import pl.ninozaur.lists.smart.productKey
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** What an add changed, so it can be undone: new rows to delete, merged rows to put back. */
class AddResult(val names: List<String>, val inserted: List<Long>, val replaced: List<ItemEntity>)

class Repository(context: Context) {
  private val db = AppDb.open(context)
  val dao = db.dao()
  private val learned = ConcurrentHashMap<String, Category>()
  private var learnedLoaded = false
  val categorizer = Categorizer { learned[it] }
  val prefs = Prefs(context)

  private suspend fun loadLearned() {
    if (learnedLoaded) return
    dao.learned().forEach { p -> Category.of(p.category)?.let { learned[p.key] = it } }
    learnedLoaded = true
  }

  suspend fun createList(name: String, kind: ListKind): Long =
    dao.insert(ListEntity(name = name, kind = kind, position = dao.nextPosition()))

  /** Adds shopping items. A product already on the list is merged: amounts in the same unit add
   *  up, and a ticked one comes back unticked. */
  suspend fun addShopping(listId: Long, parsed: List<ParsedItem>, polish: Boolean): AddResult {
    loadLearned()
    val inserted = mutableListOf<Long>()
    val replaced = mutableListOf<ItemEntity>()
    val now = System.currentTimeMillis()
    db.withTransaction {
      parsed.forEachIndexed { n, p ->
        val key = productKey(p.name)
        if (key.isEmpty()) return@forEachIndexed
        val known = dao.product(key)
        val category = known?.takeIf { it.userCategory }?.category ?: categorizer.categorize(p.name, polish).name
        val existing = dao.itemByKey(listId, key)
        if (existing != null) {
          replaced += existing
          val sameUnit = existing.unit == p.unit?.name
          val qty = when {
            existing.checked -> p.quantity
            p.quantity == null -> existing.quantity
            existing.quantity != null && sameUnit -> existing.quantity + p.quantity
            else -> p.quantity
          }
          val unit = if (existing.checked || p.quantity != null) p.unit?.name else existing.unit
          dao.updateItem(existing.copy(quantity = qty, unit = unit, checked = false, checkedAt = null, position = now + n))
        } else {
          inserted += dao.insertItem(ItemEntity(listId = listId, name = p.name, key = key, quantity = p.quantity,
            unit = p.unit?.name, category = category, position = now + n))
        }
        dao.upsertProduct((known ?: ProductEntity(key, p.name, category)).copy(name = p.name, uses = (known?.uses ?: 0) + 1, lastUsed = now))
      }
    }
    return AddResult(parsed.map { it.name }, inserted, replaced)
  }

  suspend fun addTodo(listId: Long, tasks: List<String>): AddResult {
    val now = System.currentTimeMillis()
    val ids = db.withTransaction {
      tasks.mapIndexed { n, t -> dao.insertItem(ItemEntity(listId = listId, name = t, key = productKey(t), position = now + n)) }
    }
    return AddResult(tasks, ids, emptyList())
  }

  suspend fun undo(r: AddResult) = db.withTransaction {
    dao.deleteItems(r.inserted)
    r.replaced.forEach { dao.updateItem(it) }
  }

  /** Saves an edited item. A section chosen by hand is remembered for that product. */
  suspend fun saveItem(item: ItemEntity, rememberCategory: Boolean) {
    val key = productKey(item.name)
    val updated = item.copy(key = key)
    db.withTransaction {
      dao.updateItem(updated)
      if (rememberCategory && item.category != null) {
        val known = dao.product(key)
        dao.upsertProduct((known ?: ProductEntity(key, item.name, item.category)).copy(category = item.category, userCategory = true))
        dao.recategorize(key, item.category)
        Category.of(item.category)?.let { learned[key] = it }
      }
    }
  }

  suspend fun setChecked(item: ItemEntity, checked: Boolean) =
    dao.setChecked(item.id, checked, if (checked) System.currentTimeMillis() else null)

  /** The section an item would get, for showing in the editor when the name changes. */
  suspend fun guessCategory(name: String): Category {
    loadLearned()
    return categorizer.categorize(name, prefs.voicePolish.value)
  }

  companion object {
    fun systemIsPolish() = Locale.getDefault().language == "pl"
  }
}

class Prefs(context: Context) {
  private val sp = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)

  private val _order = MutableStateFlow(readOrder())
  /** Shop sections in the order the user walks through the shop. */
  val categoryOrder: StateFlow<List<Category>> = _order

  private val _voicePolish = MutableStateFlow(sp.getBoolean("voicePolish", Repository.systemIsPolish()))
  val voicePolish: StateFlow<Boolean> = _voicePolish

  private fun readOrder(): List<Category> {
    val saved = sp.getString("categoryOrder", null)?.split(",")?.mapNotNull { Category.of(it) }.orEmpty()
    return saved + Category.entries.filter { it !in saved }
  }

  fun setCategoryOrder(order: List<Category>) {
    sp.edit().putString("categoryOrder", order.joinToString(",") { it.name }).apply()
    _order.value = order
  }

  fun resetCategoryOrder() {
    sp.edit().remove("categoryOrder").apply()
    _order.value = Category.entries
  }

  fun setVoicePolish(polish: Boolean) {
    sp.edit().putBoolean("voicePolish", polish).apply()
    _voicePolish.value = polish
  }
}
