package pl.ninozaur.lists.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import pl.ninozaur.lists.smart.Categorizer
import pl.ninozaur.lists.smart.Chains
import pl.ninozaur.lists.smart.Country
import pl.ninozaur.lists.smart.StoreKind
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

  init { Dictionary.country = prefs.country.value }

  /** The country whose shops and brands the app knows. */
  fun setCountry(c: Country) {
    prefs.setCountry(c)
    Dictionary.country = c
  }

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
    return ItemParser.parseShopping(text, polish, storeWords())
  }

  /** Each store's name with the other ways it's said, for finding it in a phrase. */
  private suspend fun storeWords(): Map<String, List<String>> =
    dao.stores().associate { s -> s.name to (Chains.byId(s.chain)?.let { listOf(it.name) + it.said } ?: emptyList()) }

  /** First start (or the first after an update): the country's biggest grocery chains. */
  suspend fun seedStores() {
    if (prefs.storesSeeded) return
    prefs.storesSeeded = true
    if (dao.storeCount() > 0 || !prefs.countryKnown) return
    Chains.starters(prefs.country.value).forEach { addStore(it) }
  }

  /** Adds a store; a known chain's name gets its logo. */
  suspend fun addStore(name: String): Long {
    val chain = Chains.find(name, prefs.country.value)
    return dao.insertStore(StoreEntity(name = name, chain = chain?.id, position = (dao.stores().maxOfOrNull { it.position } ?: 0) + 1))
  }

  suspend fun renameStore(store: StoreEntity, name: String) =
    dao.updateStores(listOf(store.copy(name = name, chain = Chains.find(name, prefs.country.value)?.id ?: store.chain)))

  suspend fun reorderStores(stores: List<StoreEntity>) =
    dao.updateStores(stores.mapIndexed { i, s -> s.copy(position = i) })

  /** Deletes a store; its items stay on the lists, for any store. */
  suspend fun deleteStore(id: Long) = db.withTransaction {
    dao.unassignItems(id); dao.unassignProducts(id); dao.deletePlacesOf(id); dao.deleteStore(id)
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
    val storeIds = dao.stores().associate { it.name to it.id }
    db.withTransaction {
      parsed.forEachIndexed { n, p ->
        // A store said with it ("mleko z Lidla") wins and is remembered; else the one it had last time.
        val said = p.store?.let { storeIds[it] }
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
          dao.updateItem(existing.copy(quantity = qty, unit = unit, checked = false, checkedAt = null, position = now + n,
            storeId = said ?: existing.storeId))
        } else {
          inserted += dao.insertItem(ItemEntity(listId = listId, name = p.name, key = key, quantity = p.quantity,
            unit = p.unit?.name, category = category, position = now + n, storeId = said ?: known?.storeId))
        }
        dao.upsertProduct((known ?: ProductEntity(key, p.name, category)).copy(name = p.name, uses = (known?.uses ?: 0) + 1, lastUsed = now,
          storeId = said ?: known?.storeId))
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
      // The store picked is where this product goes from now on ("any" too).
      if (updated.storeId != original.storeId || renamed) {
        dao.product(updated.key)?.let { dao.upsertProduct(it.copy(storeId = updated.storeId)) }
      }
      if (rememberCategory && updated.category != null) {
        val known = dao.product(updated.key)
        dao.upsertProduct((known ?: ProductEntity(updated.key, updated.name, updated.category)).copy(category = updated.category, userCategory = true))
        dao.recategorize(updated.key, updated.category)
      }
    }
    refreshLearned()
  }

  /** Puts an item in a store, of the user's or generic (a [StoreKind] id); its product goes there from
   *  now on. The generic shop for its section is stored as none, so it follows the section. */
  suspend fun moveToStore(item: ItemEntity, place: Long) = db.withTransaction {
    val storeId = place.takeIf { it != StoreKind.forCategory(Category.of(item.category)).id }
    dao.updateItem(item.copy(storeId = storeId))
    dao.product(item.key)?.let { dao.upsertProduct(it.copy(storeId = storeId)) }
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

  /** The country was chosen, or the phone's is one the app has chains for. */
  val countryKnown: Boolean get() = sp.contains("country") || java.util.Locale.getDefault().let {
    it.country.uppercase() in setOf("PL", "GB", "UK", "IE", "US") || it.language == "pl"
  }

  private val _country = MutableStateFlow(Country.of(sp.getString("country", null)) ?: Country.default(java.util.Locale.getDefault()))
  /** Whose shops and brands: the phone's country until chosen in Settings. */
  val country: StateFlow<Country> = _country

  fun setCountry(c: Country) {
    sp.edit().putString("country", c.code).apply()
    _country.value = c
  }

  /** Don't ask which store we're in when ticking items. */
  var neverAskStore: Boolean
    get() = sp.getBoolean("neverAskStore", false)
    set(v) { sp.edit().putBoolean("neverAskStore", v).apply() }

  /** When it last asked (or knew) which store we're in. */
  var lastStoreAsk: Long
    get() = sp.getLong("lastStoreAsk", 0)
    set(v) { sp.edit().putLong("lastStoreAsk", v).apply() }

  /** How long after asking which store we're in not to ask again (debug builds: storeAskGapMs, set by hand for testing). */
  val storeAskGap: Long get() = if (pl.ninozaur.lists.BuildConfig.DEBUG) sp.getLong("storeAskGapMs", pl.ninozaur.lists.places.StorePlaces.ASK_GAP)
    else pl.ninozaur.lists.places.StorePlaces.ASK_GAP

  /** Notify on arriving at a remembered store. Off until turned on in Settings. */
  var storeNotifications: Boolean
    get() = sp.getBoolean("storeNotifications", false)
    set(v) { sp.edit().putBoolean("storeNotifications", v).apply() }

  /** Whether storeNotifications was ever set (installs from when it was on by default keep it on). */
  val storeNotificationsSet: Boolean get() = sp.contains("storeNotifications")

  fun lastNotified(storeId: Long) = sp.getLong("notified_$storeId", 0)
  fun setNotified(storeId: Long, at: Long) = sp.edit().putLong("notified_$storeId", at).apply()

  var storesSeeded: Boolean
    get() = sp.getBoolean("storesSeeded", false)
    set(v) { sp.edit().putBoolean("storesSeeded", v).apply() }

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
