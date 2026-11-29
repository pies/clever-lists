package pl.ninozaur.lists.smart

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class LearningTest {
  init { TestData.load() }

  @After fun reset() = Dictionary.setLearned(emptyMap(), emptyMap())

  private fun pl(text: String) = ItemParser.parseShopping(text, polish = true).map { it.name }

  @Test fun learnedNameStaysWhole() {
    assertEquals(listOf("Kawa Jacobs kronung", "Mleko"), pl("kawa jacobs kronung mleko"))
    Dictionary.setLearned(mapOf("Kawa Jacobs Krönung" to Category.BREAKFAST), emptyMap())
    assertEquals(listOf("Kawa Jacobs Krönung", "Mleko"), pl("kawa jacobs kronung mleko"))
  }

  @Test fun mishearingIsCorrected() {
    Dictionary.setLearned(mapOf("Kalesony" to Category.OTHER), mapOf("kale sony" to "Kalesony"))
    assertEquals(listOf("Kalesony", "Chleb"), pl("kale sony chleb"))
  }

  @Test fun learnedJoinsWhatWasSplit() {
    assertEquals(listOf("Chleb", "Pepsi"), pl("chleb pepsi"))
    Dictionary.setLearned(mapOf("Chleb Pepsi" to Category.BAKERY), emptyMap())
    assertEquals(listOf("Chleb Pepsi"), pl("chleb pepsi"))
  }

  @Test fun learnedSplitsWhatWasJoined() {
    Dictionary.setLearned(mapOf("Sznurek jutowy" to Category.HOUSEHOLD), emptyMap())
    assertEquals(listOf("Mleko", "Sznurek jutowy"), pl("mleko sznurek jutowy"))
    assertEquals(Category.HOUSEHOLD, Categorizer().categorize("sznurek jutowy"))
  }

  @Test fun knownProducts() {
    assertEquals(true, Dictionary.isKnownProduct("Mleko"))
    assertEquals(true, Dictionary.isKnownProduct("jabłek"))
    assertEquals(false, Dictionary.isKnownProduct("kale sony"))
    assertEquals(false, Dictionary.isKnownProduct("Persil"))
  }
}
