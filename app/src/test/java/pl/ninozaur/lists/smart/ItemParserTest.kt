package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemParserTest {
  private fun pl(text: String) = ItemParser.parseShopping(text, polish = true).map { show(it) }
  private fun en(text: String) = ItemParser.parseShopping(text, polish = false).map { show(it) }
  private fun show(p: ParsedItem) = listOfNotNull(p.quantity?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }, p.unit?.name, p.name).joinToString(" ")

  @Test fun polishNoCommas() = assertEquals(listOf("Mleko", "2 KG Jabłka", "Chleb razowy"), pl("mleko dwa kilo jabłek chleb razowy"))
  @Test fun polishCommas() = assertEquals(listOf("Masło", "Jajka", "Ser żółty"), pl("masło, jajka i ser żółty"))
  @Test fun polishDigits() = assertEquals(listOf("1.5 L Mleko", "3 Jogurty naturalne"), pl("1,5 l mleka 3 jogurty naturalne"))
  @Test fun polishHalf() = assertEquals(listOf("0.5 KG Ser", "Pomidory"), pl("pół kilo sera pomidory"))
  @Test fun polishTrailing() = assertEquals(listOf("2 KG Ziemniaki", "Cebula"), pl("ziemniaki 2 kg, cebula"))
  @Test fun polishUnitOnly() = assertEquals(listOf("1 BOTTLE Wino", "1 KG Cukier"), pl("butelka wina kilo cukru"))
  @Test fun polishPreposition() = assertEquals(listOf("Pierś z kurczaka", "Płyn do naczyń"), pl("kup pierś z kurczaka i płyn do naczyń"))
  @Test fun polishFiller() = assertEquals(listOf("Kawa", "2 Piwo"), pl("dodaj kawę oraz dwa piwa"))
  @Test fun polishAdjective() = assertEquals(listOf("Sok jabłkowy", "Banany"), pl("sok jabłkowy banany"))
  @Test fun polishTimes() = assertEquals(listOf("6 Jajka"), pl("jajka x 6"))
  @Test fun polishCompound() = assertEquals(listOf("25 DAG Szynka"), pl("dwadzieścia pięć deko szynki"))

  @Test fun polishClosedPhrase() = assertEquals(listOf("Proszek do prania", "Kalesony"), pl("proszek do prania kalesony"))
  @Test fun polishClosedGenitive() = assertEquals(listOf("Płyn do mycia szyb", "Mleko"), pl("płyn do mycia szyb mleko"))
  @Test fun polishUnknownNoun() = assertEquals(listOf("Mleko", "Skarpetki", "Chleb"), pl("mleko skarpetki chleb"))
  @Test fun polishAdjectives() = assertEquals(listOf("Czekolada gorzka", "Kiełbasa śląska", "Woda mineralna"), pl("czekolada gorzka kiełbasa śląska woda mineralna"))
  @Test fun polishBrand() = assertEquals(listOf("Kawa Lavazza", "Piwo"), pl("kawa Lavazza piwo"))
  @Test fun polishUnknownThenAdjective() = assertEquals(listOf("Mleko", "Skarpetki wełniane"), pl("mleko skarpetki wełniane"))
  @Test fun polishMidFiller() = assertEquals(listOf("Mleko", "Chleb"), pl("mleko kup chleb"))
  @Test fun englishUnknownAfter() = assertEquals(listOf("Milk", "Socks", "Bread"), en("milk socks bread"))

  @Test fun englishNoCommas() = assertEquals(listOf("Milk", "2 KG Apples", "Bread"), en("milk two kilos of apples bread"))
  @Test fun englishCompound() = assertEquals(listOf("Orange juice", "Goat cheese", "Eggs"), en("orange juice goat cheese eggs"))
  @Test fun englishArticle() = assertEquals(listOf("12 Eggs", "1 BOTTLE Wine", "Bananas"), en("a dozen eggs, a bottle of wine and bananas"))
  @Test fun englishHalf() = assertEquals(listOf("1.5 L Water"), en("one and a half liters of water"))
  @Test fun englishNeed() = assertEquals(listOf("Peanut butter", "Chicken breasts"), en("I need peanut butter and chicken breasts"))
  @Test fun englishPlurals() = assertEquals(listOf("Eggs", "Cheese"), en("eggs cheese"))

  @Test fun todo() = assertEquals(listOf("Zadzwonić do mamy", "Wynieść śmieci"), ItemParser.parseTodo("zadzwonić do mamy a potem wynieść śmieci"))
}
