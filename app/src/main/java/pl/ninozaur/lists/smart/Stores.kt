package pl.ninozaur.lists.smart

/** Kinds of shop. Items go to the generic shop of their kind (by their section) until put in a
 *  store of the user's; a generic shop's id is negative, so it can't clash with a store's. */
enum class StoreKind(val id: Long) {
  GROCERY(-1), DRUGSTORE(-2), PHARMACY(-3), HOME(-4), DIY(-5), ELECTRONICS(-6), PETS(-7),
  OFFICE(-8), CLOTHES(-9), TOYS(-10), FUEL(-11);

  companion object {
    fun of(id: Long?): StoreKind? = entries.firstOrNull { it.id == id }

    /** Where things of a section are usually bought. */
    fun forCategory(c: Category?): StoreKind = when (c) {
      Category.PERSONAL -> DRUGSTORE
      Category.HEALTH -> PHARMACY
      Category.HOME -> HOME
      Category.DIY, Category.GARDEN -> DIY
      Category.ELECTRONICS -> ELECTRONICS
      Category.PETS -> PETS
      Category.OFFICE -> OFFICE
      Category.CLOTHES -> CLOTHES
      Category.TOYS -> TOYS
      Category.AUTO -> FUEL
      else -> GROCERY
    }
  }
}

/** A well-known store chain: its logo is `assets/stores/[id].png`; [said] are other ways to say it. */
class Chain(val id: String, val name: String, val kind: StoreKind, vararg val said: String)

/** Countries the app knows shops and brands of. [code] names the brand file (`brands_[code].txt`). */
enum class Country(val code: String) {
  PL("pl"), GB("gb"), US("us");

  companion object {
    fun of(code: String?): Country? = entries.firstOrNull { it.code == code }

    /** The phone's country if known; else Poland for Polish, the UK otherwise. */
    fun default(locale: java.util.Locale): Country = when (locale.country.uppercase()) {
      "PL" -> PL; "GB", "UK", "IE" -> GB; "US" -> US
      else -> if (locale.language == "pl") PL else GB
    }
  }
}

object Chains {
  private fun c(id: String, name: String, kind: StoreKind, vararg said: String) = Chain(id, name, kind, *said)
  private val G = StoreKind.GROCERY; private val D = StoreKind.DRUGSTORE; private val P = StoreKind.PHARMACY
  private val H = StoreKind.HOME; private val B = StoreKind.DIY; private val E = StoreKind.ELECTRONICS
  private val Z = StoreKind.PETS; private val O = StoreKind.OFFICE; private val C = StoreKind.CLOTHES
  private val T = StoreKind.TOYS; private val F = StoreKind.FUEL

  private val poland = listOf(
    c("biedronka", "Biedronka", G), c("lidl", "Lidl", G, "lidel"), c("zabka", "Żabka", G),
    c("kaufland", "Kaufland", G), c("dino", "Dino", G), c("carrefour", "Carrefour", G, "karfur", "karefur"),
    c("auchan", "Auchan", G, "oszan"), c("leclerc", "Leclerc", G, "E.Leclerc", "leklerk"),
    c("stokrotka", "Stokrotka", G), c("netto", "Netto", G), c("aldi", "Aldi", G),
    c("intermarche", "Intermarché", G, "intermarsze"), c("polomarket", "POLOmarket", G, "polo"),
    c("lewiatan", "Lewiatan", G), c("centrum", "Delikatesy Centrum", G, "centrum"), c("groszek", "Groszek", G),
    c("spar", "Spar", G), c("spolem", "Społem", G), c("topaz", "Topaz", G),
    c("makro", "Makro", G), c("selgros", "Selgros", G),
    c("frisco", "Frisco", G), c("barbora", "Barbora", G), c("allegro", "Allegro", G),
    c("rossmann", "Rossmann", D, "rosman"), c("hebe", "Hebe", D), c("superpharm", "Super-Pharm", D, "super pharm"),
    c("drogerienatura", "Drogerie Natura", D, "natura"), c("douglas", "Douglas", D), c("sephora", "Sephora", D),
    c("doz", "DOZ", P, "dbam o zdrowie", "doz apteka"), c("gemini", "Gemini", P, "apteka gemini"), c("ziko", "Ziko", P, "apteka ziko"),
    c("pepco", "Pepco", H), c("action", "Action", H, "akcja"), c("dealz", "Dealz", H), c("jysk", "Jysk", H),
    c("ikea", "IKEA", H), c("brw", "Black Red White", H, "brw"), c("agata", "Agata", H, "agata meble"),
    c("homla", "Homla", H), c("duka", "Duka", H), c("kik", "KiK", H),
    c("castorama", "Castorama", B), c("leroymerlin", "Leroy Merlin", B), c("obi", "OBI", B),
    c("bricomarche", "Bricomarché", B, "brico", "brikomarsze"), c("mrowka", "PSB Mrówka", B, "mrówka"),
    c("merkury", "Merkury Market", B, "merkury"),
    c("mediaexpert", "Media Expert", E), c("rtveuroagd", "RTV Euro AGD", E, "euro agd", "rtv euro"),
    c("mediamarkt", "Media Markt", E), c("xkom", "x-kom", E, "xkom", "iks kom"), c("neonet", "Neonet", E),
    c("komputronik", "Komputronik", E),
    c("maxizoo", "Maxi Zoo", Z), c("kakadu", "Kakadu", Z), c("zooplus", "zooplus", Z),
    c("empik", "Empik", O), c("smyk", "Smyk", T),
    c("hm", "H&M", C, "h and m", "ha em"), c("reserved", "Reserved", C), c("sinsay", "Sinsay", C),
    c("decathlon", "Decathlon", C, "dekatlon"), c("ccc", "CCC", C), c("deichmann", "Deichmann", C), c("tkmaxx", "TK Maxx", C),
    c("orlen", "Orlen", F), c("bp", "BP", F), c("shell", "Shell", F), c("circlek", "Circle K", F), c("moya", "Moya", F),
  )

  private val uk = listOf(
    c("tesco", "Tesco", G), c("sainsburys", "Sainsbury's", G, "sainsburys"), c("asda", "Asda", G),
    c("morrisons", "Morrisons", G), c("aldi_uk", "Aldi", G), c("lidl_uk", "Lidl", G), c("coop", "Co-op", G, "coop"),
    c("waitrose", "Waitrose", G), c("ms", "M&S", G, "marks and spencer", "marks & spencer", "m and s", "marks"),
    c("iceland", "Iceland", G), c("ocado", "Ocado", G), c("costco", "Costco", G), c("amazon", "Amazon", G),
    c("boots", "Boots", D), c("superdrug", "Superdrug", D), c("savers", "Savers", D),
    c("wellpharmacy", "Well Pharmacy", P, "well"),
    c("bm", "B&M", H, "b and m"), c("homebargains", "Home Bargains", H), c("poundland", "Poundland", H),
    c("therange", "The Range", H, "range"), c("dunelm", "Dunelm", H), c("ikea", "IKEA", H), c("argos", "Argos", H),
    c("action", "Action", H), c("johnlewis", "John Lewis", H),
    c("bq", "B&Q", B, "b and q"), c("wickes", "Wickes", B), c("screwfix", "Screwfix", B), c("toolstation", "Toolstation", B),
    c("homebase", "Homebase", B),
    c("currys", "Currys", E), c("ao", "AO", E),
    c("petsathome", "Pets at Home", Z),
    c("whsmith", "WHSmith", O, "wh smith", "smiths"), c("ryman", "Ryman", O), c("hobbycraft", "Hobbycraft", O),
    c("smyths", "Smyths", T), c("entertainer", "The Entertainer", T, "entertainer"),
    c("primark", "Primark", C), c("next", "Next", C), c("tkmaxx", "TK Maxx", C), c("hm", "H&M", C, "h and m"),
    c("decathlon", "Decathlon", C), c("sportsdirect", "Sports Direct", C),
    c("shell", "Shell", F), c("bp", "BP", F), c("esso", "Esso", F), c("texaco", "Texaco", F),
  )

  private val us = listOf(
    c("walmart", "Walmart", G), c("target", "Target", G), c("costco", "Costco", G), c("kroger", "Kroger", G),
    c("wholefoods", "Whole Foods", G), c("traderjoes", "Trader Joe's", G, "trader joes"), c("safeway", "Safeway", G),
    c("publix", "Publix", G), c("albertsons", "Albertsons", G), c("heb", "H-E-B", G, "heb"), c("wegmans", "Wegmans", G),
    c("aldi_uk", "Aldi", G), c("samsclub", "Sam's Club", G, "sams club"), c("amazon", "Amazon", G),
    c("dollargeneral", "Dollar General", G), c("dollartree", "Dollar Tree", G), c("seveneleven", "7-Eleven", G, "seven eleven"),
    c("walgreens", "Walgreens", D), c("cvs", "CVS", D), c("ulta", "Ulta", D), c("sephora", "Sephora", D),
    c("homegoods", "HomeGoods", H, "home goods"), c("ikea", "IKEA", H), c("wayfair", "Wayfair", H),
    c("homedepot", "Home Depot", B), c("lowes", "Lowe's", B, "lowes"), c("acehardware", "Ace Hardware", B, "ace"),
    c("menards", "Menards", B), c("harborfreight", "Harbor Freight", B),
    c("bestbuy", "Best Buy", E), c("microcenter", "Micro Center", E),
    c("petsmart", "PetSmart", Z), c("petco", "Petco", Z), c("chewy", "Chewy", Z),
    c("staples", "Staples", O), c("officedepot", "Office Depot", O), c("michaels", "Michaels", O),
    c("tjmaxx", "TJ Maxx", C, "t j maxx"), c("oldnavy", "Old Navy", C), c("kohls", "Kohl's", C, "kohls"),
    c("macys", "Macy's", C, "macys"), c("rossstores", "Ross", C), c("dickssporting", "Dick's", C, "dicks"),
    c("shell", "Shell", F), c("chevron", "Chevron", F), c("exxon", "Exxon", F), c("bp", "BP", F),
  )

  fun forCountry(country: Country) = when (country) { Country.PL -> poland; Country.GB -> uk; Country.US -> us }

  val all: List<Chain> get() = (poland + uk + us).distinctBy { it.id }

  fun byId(id: String?): Chain? = all.firstOrNull { it.id == id }

  /** The chain a store's name is ("lidl" → Lidl), for its logo and the ways it's said; [country]'s first. */
  fun find(name: String, country: Country? = null): Chain? {
    val key = productKey(name)
    val order = (country?.let { forCountry(it) } ?: emptyList()) + all
    return order.firstOrNull { c -> productKey(c.name) == key || c.said.any { productKey(it) == key } }
  }

  /** The stores first offered in each country: its biggest grocery chains. */
  fun starters(country: Country) = when (country) {
    Country.PL -> listOf("Biedronka", "Lidl", "Carrefour", "Leclerc", "Stokrotka", "Żabka")
    Country.GB -> listOf("Tesco", "Sainsbury's", "Asda", "Aldi", "Lidl")
    Country.US -> listOf("Walmart", "Target", "Costco", "Kroger")
  }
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
