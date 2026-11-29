package pl.ninozaur.lists.smart

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemParserTest {
  init { TestData.load() }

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

  @Test fun brandAfterProduct() = assertEquals(listOf("Kawa Lavazza", "Mleko Łaciate", "Chleb"), pl("kawa lavazza mleko łaciate chleb"))
  @Test fun brandBeforeProduct() = assertEquals(listOf("Pilos jogurt", "Pepsi"), pl("pilos jogurt pepsi"))
  @Test fun brandsAlone() = assertEquals(listOf("Coca-Cola", "Persil", "Pampers"), pl("coca cola persil pampers"))
  @Test fun brandOtherKind() = assertEquals(listOf("Chleb", "Pepsi"), pl("chleb pepsi"))
  @Test fun shopBrand() = assertEquals(listOf("Masło Carrefour Classic", "Jajka"), pl("masło carrefour classic jajka"))
  @Test fun unitWordProduct() = assertEquals(listOf("Worki na śmieci", "2 BAG Ziemniaki"), pl("worki na śmieci dwa worki ziemniaków"))
  @Test fun newProducts() = assertEquals(listOf("Kalesony", "Skarpetki", "Tahini", "Ser halloumi"), pl("kalesony skarpetki tahini ser halloumi"))

  @Test fun doughnutsNotPacks() = assertEquals(listOf("2 Pączki", "1 PACK Makaron"), pl("dwa pączki paczka makaronu"))

  @Test fun sizeInName() = assertEquals(listOf("Worki na śmieci 60l", "Worki na śmieci 120l", "2 Mleko 3,2%"),
    pl("worki na śmieci 60l worki na śmieci sto dwadzieścia litrów dwa mleka 3,2%"))
  @Test fun sizeSpoken() = assertEquals(listOf("2 Mleko 2%", "Śmietana 18%", "Pieluchy rozmiar 4"),
    pl("dwa mleka dwa procent śmietana osiemnaście procent pieluchy rozmiar cztery"))
  @Test fun sizeNotAmount() = assertEquals(listOf("Mleko", "2 L Woda"), pl("mleko 2 litry wody"))
  @Test fun bigNumbers() = assertEquals(listOf("125 G Masło"), pl("sto dwadzieścia pięć gram masła"))

  @Test fun englishNoCommas() = assertEquals(listOf("Milk", "2 KG Apples", "Bread"), en("milk two kilos of apples bread"))
  @Test fun englishCompound() = assertEquals(listOf("Orange juice", "Goat cheese", "Eggs"), en("orange juice goat cheese eggs"))
  @Test fun englishArticle() = assertEquals(listOf("12 Eggs", "1 BOTTLE Wine", "Bananas"), en("a dozen eggs, a bottle of wine and bananas"))
  @Test fun englishHalf() = assertEquals(listOf("1.5 L Water"), en("one and a half liters of water"))
  @Test fun englishNeed() = assertEquals(listOf("Peanut butter", "Chicken breasts"), en("I need peanut butter and chicken breasts"))
  @Test fun englishPlurals() = assertEquals(listOf("Eggs", "Cheese"), en("eggs cheese"))

  @Test fun todo() = assertEquals(listOf("Zadzwonić do mamy", "Wynieść śmieci"), ItemParser.parseTodo("zadzwonić do mamy a potem wynieść śmieci"))
}
