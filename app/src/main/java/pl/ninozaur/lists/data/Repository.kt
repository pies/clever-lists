package pl.ninozaur.lists.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import pl.ninozaur.lists.smart.Categorizer
import pl.ninozaur.lists.smart.Category
import pl.ninozaur.lists.smart.Dictionary
import pl.ninozaur.lists.smart.ItemParser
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
    refreshLearned()
    learnedLoaded = true
  }

  /** Loads what the user taught into the categorizer and the parser's dictionary. */
  private suspend fun refreshLearned() {
    val products = dao.learned()
    learned.clear()
    products.forEach { p -> Category.of(p.category)?.let { learned[p.key] = it } }
    val names = products.filter { it.learned }.associate { it.name to (Category.of(it.category) ?: Category.OTHER) }
    Dictionary.setLearned(names, dao.aliases().associate { it.said to it.name })
  }

  /** Splits typed or said text into shopping items, using what the user taught. */
  suspend fun parseShopping(text: String, polish: Boolean): List<ParsedItem> {
    loadLearned()
    return ItemParser.parseShopping(text, polish)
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
  /**
   * Saves an edited item and learns from it:
   * - a new name is learned as a product, kept whole and written that way from now on;
   * - if the old name wasn't a product the app knows (a mishearing, a wrong split), what was
   *   said is remembered as that name ("kale sony" → "Kalesony");
   * - a section picked by hand is remembered for the product;
   * - "mleko, skarpetki" splits the item into two.
   */
  suspend fun saveItem(original: ItemEntity, edited: ItemEntity, rememberCategory: Boolean, kind: ListKind) {
    loadLearned()
    val polish = prefs.voicePolish.value
    // Commas split the item: the first part stays this item, the rest are added.
    val parts = if (',' in edited.name) {
      if (kind == ListKind.SHOPPING) ItemParser.parseShopping(edited.name, polish).ifEmpty { null }
      else ItemParser.parseTodo(edited.name).map { ParsedItem(it) }.ifEmpty { null }
    } else null
    val first = parts?.first()
    val updated = edited.copy(
      name = first?.name ?: edited.name,
      key = productKey(first?.name ?: edited.name),
      quantity = first?.quantity ?: edited.quantity,
      unit = first?.unit?.name ?: edited.unit,
      category = if (kind == ListKind.SHOPPING && first != null && !rememberCategory) categorizer.categorize(first.name, polish).name
        else edited.category,
    )
    db.withTransaction {
      dao.updateItem(updated)
      if (kind != ListKind.SHOPPING) {
        parts?.drop(1)?.let { rest -> addTodo(original.listId, rest.map { it.name }) }
        return@withTransaction
      }
      parts?.drop(1)?.let { rest -> addShopping(original.listId, rest, polish) }
      val renamed = updated.key != original.key
      if (renamed) {
        // Learn every name the user wrote.
        val names = parts?.map { it.name } ?: listOf(updated.name)
        for (n in names) {
          val key = productKey(n)
          val cat = if (n == updated.name) updated.category else categorizer.categorize(n, polish).name
          val known = dao.product(key)
          dao.upsertProduct((known ?: ProductEntity(key, n, cat)).copy(name = n, category = if (known?.userCategory == true) known.category else cat, learned = true))
        }
        if (parts == null && !Dictionary.isKnownProduct(original.name)) {
          dao.upsertAlias(AliasEntity(original.key, original.name, updated.name))
        }
      }
      if (rememberCategory && updated.category != null) {
        val known = dao.product(updated.key)
        dao.upsertProduct((known ?: ProductEntity(updated.key, updated.name, updated.category)).copy(category = updated.category, userCategory = true))
        dao.recategorize(updated.key, updated.category)
      }
    }
    refreshLearned()
  }

  /** Forgets what was learned about a product (its name and its section). */
  suspend fun forgetProduct(key: String) { dao.forgetProduct(key); refreshLearned() }

  /** Forgets a misheard phrase. */
  suspend fun forgetAlias(key: String) { dao.deleteAlias(key); refreshLearned() }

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

  private val _voicePolish = MutableStateFlow(sp.getBoolean("voicePolish", true))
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
