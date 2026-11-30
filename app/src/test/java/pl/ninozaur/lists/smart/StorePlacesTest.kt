package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.ninozaur.lists.data.ItemEntity
import pl.ninozaur.lists.data.StoreEntity
import pl.ninozaur.lists.places.StorePlaces

/** What a store notification lists: the store's own items and those for its kind of shop. */
class StorePlacesTest {
  private val biedronka = StoreEntity(1, "Biedronka", "biedronka", 1)
  private val lidl = StoreEntity(2, "Lidl", "lidl", 2)
  private val rossmann = StoreEntity(3, "Rossmann", "rossmann", 3)
  private val corner = StoreEntity(4, "Sklepik", null, 4)
  private val stores = listOf(biedronka, lidl, rossmann, corner)
  private fun item(name: String, category: Category, store: Long? = null) =
    ItemEntity(listId = 1, name = name, key = name, category = category.name, storeId = store)
  private val items = listOf(
    item("Mleko", Category.DAIRY), item("Ser", Category.DAIRY, store = 2), item("Chleb", Category.BAKERY, store = 1),
    item("Szampon", Category.PERSONAL), item("Krem", Category.PERSONAL, store = 3), item("Wiertarka", Category.DIY),
    item("Jajka", Category.DAIRY, store = StoreKind.GROCERY.id),
  )
  private fun at(s: StoreEntity) = StorePlaces.itemsFor(s, stores, items).map { it.name }

  @Test fun groceryChainGetsItsOwnAndGroceryItems() = assertEquals(listOf("Mleko", "Chleb", "Jajka"), at(biedronka))
  @Test fun otherStoresItemsStayThere() = assertEquals(listOf("Mleko", "Ser", "Jajka"), at(lidl))
  @Test fun drugstoreGetsDrugstoreItems() = assertEquals(listOf("Szampon", "Krem"), at(rossmann))
  @Test fun ownStoreCountsAsGrocery() = assertEquals(listOf("Mleko", "Jajka"), at(corner))
}
