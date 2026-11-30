package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test

/** Product and brand names must not be words the parser uses for something else. */
class DictionaryTest {
  init { TestData.load() }

  private val reserved = setOf(
    "i", "a", "oraz", "and", "plus", "potem", "then", "also", "z", "ze", "w", "we", "do", "bez", "na", "dla", "pod", "o",
    "with", "without", "in", "for", "of", "the", "an", "some", "kup", "buy", "get", "add", "x", "razy",
    "jeden", "dwa", "trzy", "one", "two", "three", "pol", "half", "tak", "nie", "yes", "no",
  )

  /** Runs [check] with each country's brands. */
  private fun everyCountry(check: () -> List<String>) {
    val bad = Country.entries.flatMap { c -> Dictionary.country = c; check().map { "$c: $it" } }
    Dictionary.country = Country.PL
    assertEquals(emptyList<String>(), bad)
  }

  @Test fun noReservedWords() = everyCountry {
    Dictionary.byFirstWord.filterKeys { it in reserved }.values.flatten()
      .filter { it.words.size == 1 }.map { it.words.joinToString(" ") + " (" + it.entry.display(true) + ")" }
  }

  @Test fun noUnitWords() = everyCountry {
    Dictionary.byFirstWord.values.flatten().filter { it.words.size == 1 && Measure.fromSpoken(it.words[0]) != null }
      .filter { it.entry.display(true) != "pączki" }  // told apart by its "ą"
      .map { it.words[0] + " (" + it.entry.display(true) + ")" }
  }

  @Test fun size() {
    val products = Dictionary.entries.count { !it.brand }
    val brands = Dictionary.entries.count { it.brand }
    println("products=$products brands=$brands forms=${Dictionary.byFirstWord.values.sumOf { it.size }}")
    assert(products > 600 && brands > 700)
  }
}
