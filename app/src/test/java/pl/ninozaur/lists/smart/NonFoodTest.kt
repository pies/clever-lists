package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test

/** Home, DIY, garden, electronics and other shops' things: split, named and put in their sections. */
class NonFoodTest {
  init { TestData.load() }
  private val c = Categorizer()
  private fun pl(t: String) = ItemParser.parseShopping(t, true).map { it.name to c.categorize(it.name) }
  private fun en(t: String) = ItemParser.parseShopping(t, false).map { it.name to c.categorize(it.name, false) }

  @Test fun saidInAnotherCaseIsWrittenAsNamed() {
    assertEquals(listOf("Farba do ścian" to Category.DIY, "Pędzel" to Category.DIY, "Taśma malarska" to Category.DIY),
      pl("kup farbę do ścian dwa pędzle i taśmę malarską"))
    assertEquals(listOf("Żarówka led e27" to Category.DIY), pl("pięć żarówek led e27"))
    assertEquals(listOf("Wiertarka udarowa" to Category.DIY), pl("wiertarki udarowej"))
  }

  @Test fun sections() {
    assertEquals(listOf("Ziemia do kwiatów", "Nawóz", "Konewka").map { it to Category.GARDEN }, pl("ziemia do kwiatów nawóz konewka"))
    assertEquals(listOf("Ładowarka do telefonu", "Kabel usb-c", "Baterie aa").map { it to Category.ELECTRONICS },
      pl("ładowarka do telefonu kabel usb-c i baterie aa"))
    assertEquals(listOf("Płyn do spryskiwaczy", "Olej silnikowy").map { it to Category.AUTO }, pl("płyn do spryskiwaczy olej silnikowy"))
    assertEquals(listOf("Syrop na kaszel", "Witamina d", "Plastry").map { it to Category.HEALTH }, pl("syrop na kaszel witamina d plastry"))
    assertEquals(listOf("Klocki lego", "Puzzle").map { it to Category.TOYS }, pl("klocki lego i puzzle"))
  }

  @Test fun bothWordOrders() {
    assertEquals(listOf("Zielona herbata", "Mielona kawa", "Czerwona cebula"), pl("zielona herbata mielona kawa czerwona cebula").map { it.first })
  }

  @Test fun english() {
    assertEquals(listOf("Paint brushes", "Masking tape", "Drill").map { it to Category.DIY }, en("paint brushes masking tape and a drill"))
    assertEquals(listOf("Kids socks" to Category.CLOTHES, "Hat" to Category.CLOTHES), en("kids socks and a hat"))
  }
}
