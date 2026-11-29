package pl.ninozaur.lists.smart

/** A well-known store chain: its logo is `assets/stores/[id].png`; [said] are other ways to say it. */
class Chain(val id: String, val name: String, vararg val said: String)

object Chains {
  /** Popular in Poland, roughly by how many shops they have. */
  val polish = listOf(
    Chain("biedronka", "Biedronka"), Chain("lidl", "Lidl", "lidel"), Chain("zabka", "Żabka"),
    Chain("kaufland", "Kaufland"), Chain("dino", "Dino"), Chain("carrefour", "Carrefour", "karfur", "karefur"),
    Chain("auchan", "Auchan", "oszan"), Chain("leclerc", "Leclerc", "E.Leclerc", "leklerk"),
    Chain("stokrotka", "Stokrotka"), Chain("netto", "Netto"), Chain("aldi", "Aldi"),
    Chain("intermarche", "Intermarché", "intermarsze"), Chain("polomarket", "POLOmarket", "polo"),
    Chain("lewiatan", "Lewiatan"), Chain("centrum", "Delikatesy Centrum", "centrum"), Chain("groszek", "Groszek"),
    Chain("spar", "Spar"), Chain("spolem", "Społem"), Chain("topaz", "Topaz"),
    Chain("makro", "Makro"), Chain("selgros", "Selgros"),
    Chain("frisco", "Frisco"), Chain("barbora", "Barbora"), Chain("allegro", "Allegro"),
    Chain("rossmann", "Rossmann", "rosman"), Chain("hebe", "Hebe"), Chain("superpharm", "Super-Pharm", "super pharm"),
    Chain("drogerienatura", "Drogerie Natura", "natura"),
    Chain("pepco", "Pepco"), Chain("action", "Action", "akcja"), Chain("dealz", "Dealz"), Chain("kik", "KiK"),
    Chain("castorama", "Castorama"), Chain("leroymerlin", "Leroy Merlin"), Chain("obi", "OBI"),
    Chain("ikea", "IKEA"), Chain("mediamarkt", "Media Markt"),
  )

  /** Popular in the UK and the US. */
  val english = listOf(
    Chain("tesco", "Tesco"), Chain("sainsburys", "Sainsbury's", "sainsburys"), Chain("asda", "Asda"),
    Chain("morrisons", "Morrisons"), Chain("aldi_uk", "Aldi"), Chain("lidl_uk", "Lidl"), Chain("coop", "Co-op", "coop"),
    Chain("waitrose", "Waitrose"), Chain("ms", "M&S", "marks and spencer", "marks & spencer", "m and s", "marks"),
    Chain("iceland", "Iceland"), Chain("ocado", "Ocado"), Chain("boots", "Boots"), Chain("superdrug", "Superdrug"),
    Chain("argos", "Argos"), Chain("bm", "B&M", "b and m"), Chain("poundland", "Poundland"), Chain("wilko", "Wilko"),
    Chain("walmart", "Walmart"), Chain("target", "Target"), Chain("costco", "Costco"), Chain("kroger", "Kroger"),
    Chain("wholefoods", "Whole Foods"), Chain("traderjoes", "Trader Joe's", "trader joes"), Chain("safeway", "Safeway"),
    Chain("publix", "Publix"), Chain("albertsons", "Albertsons"), Chain("heb", "H-E-B", "heb"), Chain("wegmans", "Wegmans"),
    Chain("samsclub", "Sam's Club", "sams club"), Chain("walgreens", "Walgreens"), Chain("cvs", "CVS"),
    Chain("dollargeneral", "Dollar General"), Chain("dollartree", "Dollar Tree"), Chain("homedepot", "Home Depot"),
    Chain("bestbuy", "Best Buy"), Chain("amazon", "Amazon"), Chain("ikea", "IKEA"), Chain("action", "Action"),
  )

  fun forLanguage(polishApp: Boolean) = if (polishApp) polish else english

  fun byId(id: String?): Chain? = (polish + english).firstOrNull { it.id == id }

  /** The chain a store's name is, in either list ("lidl" → Lidl), for its logo and the ways it's said. */
  fun find(name: String): Chain? {
    val key = productKey(name)
    return (polish + english).firstOrNull { c -> productKey(c.name) == key || c.said.any { productKey(it) == key } }
  }

  /** The stores first offered: the big Polish ones, or none for English (they differ by country). */
  val starters = listOf("Biedronka", "Lidl", "Carrefour", "Leclerc", "Stokrotka", "Żabka")
}

/** Where a store is mentioned in a phrase: "mleko z Lidla", "w Biedronce chleb i masło". */
object StoreMentions {
  /** A piece of the text: either plain words, or a store mention. [leading] mentions (at the start or after
   *  a comma, "a", "and"…) cover what comes after them; the others name the store of the item before. */
  sealed interface Part
  data class Words(val text: String) : Part
  data class Mention(val store: String, val leading: Boolean) : Part

  private val prepositions = setOf("z", "ze", "w", "we", "do", "from", "at", "in")
  private val breaks = setOf("a", "i", "oraz", "potem", "nastepnie", "and", "then", "also", "plus")
  private val word = Regex("[\\p{L}\\p{N}&'’.-]+")

  private val endings = setOf("", "a", "u", "e", "y", "i", "o", "ie", "ze", "zie", "ce", "em", "om", "ach", "ami", "owi")

  /** A spoken word is a store's word in a Polish case: "lidla" ~ "lidl", "biedronce" ~ "biedronka",
   *  "carrefourze" ~ "carrefour"; but "obiadu" isn't "obi". */
  private fun like(said: String, store: String): Boolean {
    if (said == store) return true
    val stem = store.trimEnd('a', 'e', 'i', 'o', 'u', 'y')
    if (stem.length < 3) return false
    val stems = listOf(stem, stem.removeSuffix("k") + "c", stem.removeSuffix("g") + "dz")
    return stems.any { s -> said.startsWith(s) && said.substring(s.length) in endings }
  }

  /** [stores]: each store's name, with the other ways it's said. */
  fun split(text: String, stores: Map<String, List<String>>): List<Part> {
    // One word: "M&S" → "ms", "Sainsbury's" → "sainsburys".
    fun key(w: String) = productKey(w).replace(" ", "")
    val phrases = stores.flatMap { (name, forms) -> (forms + name).map { f -> name to f.split(Regex("\\s+")).map(::key).filter(String::isNotEmpty) } }
      .filter { it.second.isNotEmpty() }.sortedByDescending { it.second.size }
    if (phrases.isEmpty()) return listOf(Words(text))
    val words = word.findAll(text).filter { key(it.value).isNotEmpty() }.toList()
    val norms = words.map { key(it.value) }
    fun storeAt(i: Int): Pair<String, Int>? = phrases.firstOrNull { (_, ws) ->
      ws.indices.all { k -> norms.getOrNull(i + k)?.let { like(it, ws[k]) } == true }
    }?.let { it.first to it.second.size }

    val parts = mutableListOf<Part>()
    var from = 0  // text consumed so far
    var i = 0
    while (i < words.size) {
      val prep = norms[i] in prepositions
      // A store right at the start needs no "z"/"w": "Lidl: mleko, chleb".
      val found = if (prep) storeAt(i + 1) else if (i == 0) storeAt(0) else null
      if (found == null) { i++; continue }
      val (store, length) = found
      val end = i + (if (prep) 1 else 0) + length
      val before = text.substring(from, words[i].range.first)
      val lastBefore = norms.getOrNull(i - 1)
      val leading = before.isBlank() && from == 0 || before.trimEnd().lastOrNull()?.let { it in ",.;:" } == true ||
        lastBefore in breaks && words[i - 1].range.first >= from
      if (before.isNotBlank()) parts += Words(before)
      parts += Mention(store, leading)
      from = words[end - 1].range.last + 1
      i = end
    }
    if (from < text.length && text.substring(from).isNotBlank()) parts += Words(text.substring(from))
    return parts
  }
}
