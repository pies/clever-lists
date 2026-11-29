package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test

class StoresTest {
  init { TestData.load() }

  private val stores = listOf("Biedronka", "Lidl", "Carrefour", "Żabka", "Stokrotka", "OBI", "M&S", "Leroy Merlin")
    .associateWith { n -> Chains.find(n)?.let { listOf(it.name) + it.said } ?: emptyList() }

  private fun pl(text: String) = ItemParser.parseShopping(text, true, stores).map { it.name to it.store }
  private fun en(text: String) = ItemParser.parseShopping(text, false, stores).map { it.name to it.store }

  @Test fun storeAfterAnItemIsThatItems() {
    assertEquals(listOf("Mleko" to "Lidl", "Chleb" to null), pl("mleko z Lidla chleb"))
    assertEquals(listOf("Jajka" to null, "Masło" to "Biedronka"), pl("jajka, masło w Biedronce"))
    assertEquals(listOf("Woda" to "Żabka"), pl("woda z żabki"))
    assertEquals(listOf("Ser" to "Carrefour"), pl("ser z Carrefoura"))
    assertEquals(listOf("Farba" to "Leroy Merlin"), pl("farba z Leroy Merlin"))
  }

  @Test fun storeFirstCoversWhatFollows() {
    assertEquals(listOf("Mleko" to "Lidl", "Chleb" to "Lidl"), pl("w Lidlu mleko i chleb"))
    assertEquals(listOf("Mleko" to "Lidl", "Chleb" to "Lidl", "Jajka" to "Stokrotka"),
      pl("w Lidlu mleko chleb a w Stokrotce jajka"))
    assertEquals(listOf("Mleko" to "Biedronka", "Chleb" to "Biedronka"), pl("Biedronka: mleko, chleb"))
  }

  @Test fun english() {
    assertEquals(listOf("Milk" to "M&S", "Bread" to null), en("milk from M&S, bread"))
    assertEquals(listOf("Milk" to "M&S"), en("milk from marks and spencer"))
    assertEquals(listOf("Eggs" to "Lidl", "Butter" to "Lidl"), en("at Lidl eggs and butter"))
  }

  @Test fun wordsThatOnlyLookLikeStores() {
    assertEquals(listOf("Mięso do obiadu" to null), pl("mięso do obiadu"))
    // A shop's brand without "z"/"w" is still the brand.
    assertEquals(null, pl("mleko Biedronka").single().second)
  }

  @Test fun chainsHaveLogos() {
    val dir = java.io.File("src/main/assets/stores")
    (Chains.polish + Chains.english).forEach { c -> assert(java.io.File(dir, "${c.id}.png").exists()) { "no logo for ${c.id}" } }
  }
}
