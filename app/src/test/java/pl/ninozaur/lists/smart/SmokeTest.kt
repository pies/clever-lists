package pl.ninozaur.lists.smart

import org.junit.Test

class SmokeTest {
  init { TestData.load() }
  private val c = Categorizer()

  @Test fun show() {
    listOf(
      "dwa mleka łaciate masło extra chleb na zakwasie i pół kilo szynki konserwowej",
      "kawa jacobs kronung pasta do zębów colgate płyn do naczyń fairy",
      "jogurt pitny truskawkowy 4 sztuki serek wiejski piątnica banany",
      "piwo tyskie 6 puszek chipsy lays papryka paluszki lajkonik",
      "karma dla kota whiskas żwirek pieluchy pampers 4 chusteczki nawilżane",
      "pomidory malinowe ogórki gruntowe sałata masłowa koperek rzodkiewki",
      "mąka tortowa cukier puder proszek do pieczenia jajka 10 sztuk",
      "pierś z kurczaka kiełbasa śląska boczek wędzony mielone wołowe",
      "lody grycan pizza ristorante frytki mcain mrożone maliny",
      "papier toaletowy zewa ręczniki papierowe worki na śmieci 60l",
      "woda żywiec zdrój niegazowana 6 butelek sok tymbark jabłkowy cola zero",
      "ibuprom witamina d3 plastry",
      "skyr pilos mleko milbona chleb z lidla",
      "tuńczyk w sosie własnym dwie puszki makaron penne barilla sos bolognese",
    ).forEach { text ->
      val items = ItemParser.parseShopping(text, true)
      println("» $text")
      items.forEach { println("    ${it.quantity ?: ""} ${it.unit ?: ""} ${it.name}  [${c.categorize(it.name)}]") }
    }
  }
}
