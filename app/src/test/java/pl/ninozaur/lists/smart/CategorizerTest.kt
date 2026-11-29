package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.ninozaur.lists.smart.Category.*

class CategorizerTest {
  init { TestData.load() }

  private val c = Categorizer()

  @Test fun polish() {
    mapOf(
      "Jabłka" to PRODUCE, "pomidorki koktajlowe" to PRODUCE, "Mleko" to DAIRY, "ser żółty" to DAIRY,
      "Chleb razowy" to BAKERY, "filet z łososia" to FISH, "pierś z kurczaka" to MEAT, "mrożone truskawki" to FROZEN,
      "lody waniliowe" to FROZEN, "sok jabłkowy" to DRINKS, "piwo" to ALCOHOL, "płyn do naczyń" to HOUSEHOLD,
      "pasta do zębów" to PERSONAL, "makaron" to PANTRY, "kawa" to BREAKFAST, "kawałek sera" to DAIRY,
      "mleko kokosowe" to PANTRY, "karma dla kota" to PETS, "pieluchy" to BABY, "czekolada gorzka" to SNACKS,
      "ogórków" to PRODUCE, "ketchup" to SPICES, "hummus" to CHILLED, "coś dziwnego" to OTHER,
    ).forEach { (name, cat) -> assertEquals(name, cat, c.categorize(name, true)) }
  }

  @Test fun english() {
    mapOf(
      "Apples" to PRODUCE, "whole milk" to DAIRY, "goat cheese" to DAIRY, "ice cream" to FROZEN,
      "frozen peas" to FROZEN, "orange juice" to DRINKS, "chicken breasts" to MEAT, "peanut butter" to BREAKFAST,
      "toilet paper" to HOUSEHOLD, "red wine" to ALCOHOL, "sourdough" to BAKERY, "smoked salmon" to FISH,
    ).forEach { (name, cat) -> assertEquals(name, cat, c.categorize(name, false)) }
  }

  @Test fun brands() {
    mapOf(
      "Persil" to HOUSEHOLD, "Lavazza kawa" to BREAKFAST, "Pilos" to DAIRY, "Pikok parówki" to MEAT, "Tyskie" to ALCOHOL,
      "Żywiec Zdrój" to DRINKS, "Milka" to SNACKS, "Pampers" to BABY, "Whiskas" to PETS, "Nivea krem" to PERSONAL,
      "masło Carrefour Classic" to DAIRY, "Szamamm" to CHILLED, "W5" to HOUSEHOLD, "Freshona" to FROZEN,
    ).forEach { (name, cat) -> assertEquals(name, cat, c.categorize(name, true)) }
  }

  @Test fun learnedWins() = assertEquals(SNACKS, Categorizer { if (it == "mleko") SNACKS else null }.categorize("Mleko"))
}
