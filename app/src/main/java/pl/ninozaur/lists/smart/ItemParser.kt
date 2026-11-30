package pl.ninozaur.lists.smart

/** One thing to buy, as said: "2 kg jabłek" → Jabłka, 2.0, KG. */
data class ParsedItem(val name: String, val quantity: Double? = null, val unit: Measure? = null, val store: String? = null)

/**
 * Splits dictated or typed text into separate items. Speech recognition rarely adds commas, so
 * besides commas and "i"/"and" a new item also starts at an amount or at a second product name:
 * "mleko dwa kilo jabłek chleb razowy" → Mleko | 2 kg Jabłka | Chleb razowy.
 */
object ItemParser {
  private val numbers = mapOf(
    "jeden" to 1.0, "jedna" to 1.0, "jedno" to 1.0, "jednego" to 1.0, "jedynke" to 1.0,
    "dwa" to 2.0, "dwie" to 2.0, "dwoch" to 2.0, "dwu" to 2.0, "trzy" to 3.0, "trzech" to 3.0,
    "cztery" to 4.0, "czterech" to 4.0, "piec" to 5.0, "pieciu" to 5.0, "szesc" to 6.0, "szesciu" to 6.0,
    "siedem" to 7.0, "siedmiu" to 7.0, "osiem" to 8.0, "osmiu" to 8.0, "dziewiec" to 9.0, "dziewieciu" to 9.0,
    "dziesiec" to 10.0, "dziesieciu" to 10.0, "jedenascie" to 11.0, "dwanascie" to 12.0, "trzynascie" to 13.0,
    "czternascie" to 14.0, "pietnascie" to 15.0, "szesnascie" to 16.0, "siedemnascie" to 17.0,
    "osiemnascie" to 18.0, "dziewietnascie" to 19.0, "dwadziescia" to 20.0, "trzydziesci" to 30.0,
    "czterdziesci" to 40.0, "piecdziesiat" to 50.0, "szescdziesiat" to 60.0,
    "siedemdziesiat" to 70.0, "osiemdziesiat" to 80.0, "dziewiecdziesiat" to 90.0, "sto" to 100.0, "dwiescie" to 200.0, "pol" to 0.5, "poltora" to 1.5, "poltorej" to 1.5,
    "tuzin" to 12.0, "para" to 2.0, "pare" to 2.0,
    "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0, "six" to 6.0, "seven" to 7.0,
    "eight" to 8.0, "nine" to 9.0, "ten" to 10.0, "eleven" to 11.0, "twelve" to 12.0, "thirteen" to 13.0,
    "fourteen" to 14.0, "fifteen" to 15.0, "sixteen" to 16.0, "seventeen" to 17.0, "eighteen" to 18.0,
    "nineteen" to 19.0, "twenty" to 20.0, "thirty" to 30.0, "forty" to 40.0, "fifty" to 50.0,
    "sixty" to 60.0, "seventy" to 70.0, "eighty" to 80.0, "ninety" to 90.0, "hundred" to 100.0,
    "half" to 0.5, "dozen" to 12.0, "couple" to 2.0, "pair" to 2.0,
  )
  /** A number said in words, with its parts: "sto dwadzieścia pięć" → 125. Returns value and next index. */
  private fun wordsNumber(toks: List<Tok>, i: Int): Pair<Double, Int>? {
    val first = numbers[(toks.getOrNull(i) as? Word)?.norm ?: return null] ?: return null
    var value = first; var last = first; var j = i + 1
    while (last >= 20 && last % 10 == 0.0) {
      val next = numbers[(toks.getOrNull(j) as? Word)?.norm ?: break] ?: break
      if (next >= last || next < 1 || next % 1.0 != 0.0 || (next == 100.0 && last < 100)) break
      value += next; last = next; j++
    }
    return value to j
  }
  private val separatorWords = setOf("i", "oraz", "plus", "potem", "nastepnie", "and", "then", "also", "a")
  /** Words that join two products into one ("pierś z kurczaka", "płyn do naczyń", "fish in sauce"). */
  private val joiners = setOf("z", "ze", "w", "we", "do", "bez", "na", "dla", "pod", "o", "with", "without", "in", "for", "of")
  /** Dropped where an item starts: "kup", "we need", "some". */
  private val fillers = setOf(
    "kup", "kupic", "kupcie", "dodaj", "dopisz", "potrzebuje", "potrzebujemy", "trzeba", "musimy", "jeszcze", "prosze",
    "teraz", "tez", "takze", "jakies", "jakis", "jakas", "troche",
    "buy", "get", "add", "a", "need", "we", "please", "some", "more", "the", "an", "also", "too", "x", "razy", "times",
  )
  /** English words that take a product word before them as a description ("apple juice", "chicken soup"). */
  /** Polish adjective endings: "razowy", "żółty", "mrożone", "śląska", "gorzka". */
  private val adjective = Regex(".*(ow[yaei]|owych|owej|owego|[nltwrł][yaei]|[nt]ych|[nt]ej|[nt]ego|sk[iaie]|ck[iaie]|skie|ckie|[zd]k[iaie]|kk[iaie]|cz[yae]|z[yae])$")
  /** Polish genitive-looking endings, for what follows "do"/"z": "szyb", "naczyń", "zębów", "kolorowych". */
  private val genitive = Regex(".*([^aeiouy]|ow|ych|ich|ej)$")

  /** Whether an unknown word after a product describes it, rather than starting the next item.
   *  "proszek do prania kalesony" is two items; "płyn do mycia szyb" and "chleb razowy" are one. */
  private fun belongsToProduct(t: Word, words: List<Word>, polish: Boolean): Boolean {
    val prev = words.lastOrNull()?.norm
    if (t.norm in joiners || prev in joiners) return true
    // A product line after its brand: "Jacobs Kronung", "Coca-Cola Zero".
    if (prev != null && Matcher.all(words.map { it.norm }).lastOrNull()?.let { it.form.entry.brand && it.start + it.length == words.size } == true) return true
    if (words.isNotEmpty() && t.raw.first().isUpperCase()) return true  // a brand: "kawa Lavazza"
    if (words.isNotEmpty() && t.raw.any { it.isDigit() }) return true  // a model or size: "żarówka e27", "baterie 9v"
    if (!polish) return false  // English descriptions come before the product
    val closed = words.any { it.norm in joiners }
    return if (closed) genitive.matches(t.norm) else adjective.matches(t.norm)
  }

  /** English words ending in "s" that say who a product is for, not a product: "kids socks". */
  private val englishWho = setOf("kids", "kid's", "kids'", "childrens", "children's", "womens", "women's", "mens", "men's",
    "girls", "girls'", "boys", "boys'", "ladies", "ladies'", "babys", "baby's", "dogs", "cats", "pets")

  private val englishHeads = setOf(
    "juice", "sauce", "jam", "butter", "cheese", "chips", "crisps", "soup", "cream", "paste", "powder", "oil",
    "flakes", "salad", "cake", "pie", "sticks", "fingers", "nuggets", "fillet", "fillets", "breast", "breasts",
    "thighs", "wings", "mince", "tea", "milk", "yogurt", "yoghurt", "bread", "rolls", "bars", "spread", "food",
    "drink", "drinks", "syrup", "sausages", "burgers", "pizza", "noodles", "beans", "puree", "stock", "chocolate",
  )

  private sealed interface Tok
  /** [hyphen]: written joined to the word before by a hyphen ("usb-c" is "usb" and "c"). */
  private data class Word(val raw: String, val norm: String, val hyphen: Boolean = false) : Tok

  /** Words as written, hyphenated ones joined again. */
  private fun written(ws: List<Word>): List<String> = ws.fold(mutableListOf()) { out, w ->
    if (w.hyphen && out.isNotEmpty()) out[out.lastIndex] = out.last() + "-" + w.raw else out += w.raw
    out
  }
  private data class Num(val value: Double, val raw: String) : Tok
  private data object Sep : Tok

  private val tokenRegex = Regex("""\d+/\d+|\d+(?:[.,]\d+)?[\p{L}\p{M}]*|[\p{L}\p{M}][\p{L}\p{M}\d'’-]*|[,;.!?\n×%]""")
  private val numberThenLetters = Regex("""(\d+(?:[.,]\d+)?)([\p{L}\p{M}]+)""")

  private fun tokenize(text: String): List<Tok> {
    // "60l", "2kg" are an amount and a unit; "7up", "3d" are words.
    val raw = tokenRegex.findAll(text).map { it.value }.flatMap { t ->
      val m = numberThenLetters.matchEntire(t)
      if (m == null) sequenceOf(t)
      else if (Measure.fromSpoken(norm(m.groupValues[2])) != null) sequenceOf(m.groupValues[1], m.groupValues[2])
      else sequenceOf("\u0000$t")
    }.toList()
    return raw.flatMap { t ->
      // Hyphenated words are matched word by word, as the dictionary's forms are ("usb-c", "coca-cola").
      if ('-' in t && t.first() != '\u0000' && !t.first().isDigit()) {
        val parts = t.split('-').filter { it.isNotEmpty() }
        if (parts.size > 1) return@flatMap parts.mapIndexed { i, p -> Word(p, norm(p), hyphen = i > 0) }
      }
      listOf(when {
        t.first() == '\u0000' -> t.drop(1).let { Word(it, norm(it)) }
        t.first().isDigit() && '/' in t -> t.split('/').let { (a, b) -> Num(a.toDouble() / b.toDouble().coerceAtLeast(1.0), t) }
        t.first().isDigit() -> Num(t.replace(',', '.').toDouble(), t)
        t in setOf(",", ";", ".", "!", "?", "\n") -> Sep
        t == "×" -> Word(t, "x")
        else -> Word(t, norm(t).replace("’", "'"))
      })
    }
  }

  /**
   * Splits [text] into shopping items. [polish] is the language it was most likely said in.
   * [stores] (name → other ways it's said) are the user's stores: "mleko z Lidla" puts milk in Lidl,
   * "w Biedronce chleb i masło" puts both there.
   */
  fun parseShopping(text: String, polish: Boolean = true, stores: Map<String, List<String>> = emptyMap()): List<ParsedItem> {
    val items = mutableListOf<ParsedItem>()
    var current: String? = null
    for (part in StoreMentions.split(text, stores)) when (part) {
      is StoreMentions.Words -> items += parsePlain(part.text, polish).map { it.copy(store = current) }
      is StoreMentions.Mention ->
        if (part.leading || items.isEmpty()) current = part.store
        else items[items.lastIndex] = items.last().copy(store = part.store)
    }
    return items
  }

  private fun parsePlain(text: String, polish: Boolean): List<ParsedItem> {
    val toks = tokenize(text)
    val items = mutableListOf<ParsedItem>()
    var words = mutableListOf<Word>()
    var hasProduct = false
    var qty: Double? = null
    var unit: Measure? = null
    var lastProductWord = -1
    var chunkCats = emptySet<Category>()
    var onlyBrands = false
    var hasBrand = false

    fun flush() {
      val name = nameOf(words, polish)
      if (name != null) items += ParsedItem(name, qty, unit)
      words = mutableListOf(); hasProduct = false; qty = null; unit = null; lastProductWord = -1
      chunkCats = emptySet(); onlyBrands = false; hasBrand = false
    }

    fun isWord(i: Int, vararg w: String) = (toks.getOrNull(i) as? Word)?.norm in w

    var i = 0
    while (i < toks.size) {
      val t = toks[i]
      // An amount: a number (digits or words), "a"/"an" before a unit, or a unit alone ("kilo jabłek").
      val amount = readAmount(toks, i, polish)
      if (amount != null) {
        val (value, u, next) = amount
        val after = toks.getOrNull(next)
        val trailing = hasProduct && qty == null && (after == null || after == Sep || readAmount(toks, next, polish) != null ||
          (after is Word && after.norm in separatorWords))
        when {
          trailing -> { qty = value; unit = u }
          words.isEmpty() && qty == null -> { qty = value; unit = u }
          else -> { flush(); qty = value; unit = u }
        }
        i = next
        continue
      }
      when (t) {
        Sep -> flush()
        is Num -> {}
        is Word -> {
          if (t.norm in separatorWords && !(t.norm == "a" && !polish)) {
            if (!(t.norm == "and" && isWord(i + 1, "a") && isWord(i + 2, "half"))) flush()
            i++; continue
          }
          if (words.isEmpty() && t.norm in fillers || t.norm == "%") { i++; continue }
          // "mleko x 2", "jajka razy dwa"
          if (t.norm in setOf("x", "razy", "times") && readAmount(toks, i + 1, polish) != null) { i++; continue }
          if (t.norm == "of" && words.isEmpty()) { i++; continue }
          val all = words.map { it.norm } + toks.drop(i).takeWhile { it is Word }.map { (it as Word).norm }
          val m = Matcher.at(all, words.size)
          if (m != null) {
            val prev = words.lastOrNull()?.norm
            // A brand and a product of the same kind are one item: "kawa Lavazza", "Łaciate mleko".
            val brandPair = hasProduct && (m.form.entry.brand && !hasBrand || onlyBrands && !m.form.entry.brand) &&
              m.form.entry.categories.any { it in chunkCats }
            val joined = prev != null && prev in joiners || brandPair
            val englishCompound = !polish && hasProduct && lastProductWord == words.size - 1 && m.length == 1 &&
              m.form.words.last() in englishHeads && !prev!!.endsWith("s")
            // Unknown nouns before a product are their own item ("skarpetki chleb"); descriptions
            // are not ("pełnotłuste mleko", "goat cheese").
            val lonePrefix = !hasProduct && !joined && words.isNotEmpty() && words.any { w ->
              w.norm !in fillers && w.norm !in joiners && !w.raw.first().isUpperCase() &&
                if (polish) !adjective.matches(w.norm) else w.norm.endsWith("s") && !w.norm.endsWith("ss") && w.norm !in englishWho
            }
            if (lonePrefix) flush()
            if (hasProduct && !joined && !englishCompound) {
              // English puts descriptions before the product: "orange juice goat cheese".
              val carry = if (!polish) words.drop(lastProductWord + 1) else emptyList()
              words = words.take(words.size - carry.size).toMutableList()
              flush()
              words += carry
            }
            repeat(m.length) { words += toks[i + it] as Word }
            i += m.length
            // A number that belongs to the name: "worki na śmieci 60 litrów" → "… 60l".
            (sizeAt(toks, i, m.form.words.joinToString(" ")) ?: sizeAt(toks, i, productKey(m.form.entry.display(m.form.polish))))
              ?.let { (word, next) -> words += word; i = next }
            onlyBrands = (!hasProduct || onlyBrands) && m.form.entry.brand
            if (m.form.entry.brand) hasBrand = true
            hasProduct = true
            chunkCats = chunkCats + m.form.entry.categories
            lastProductWord = words.size - 1
            continue
          }
          if (hasProduct && !belongsToProduct(t, words, polish)) flush()
          words += t
        }
      }
      i++
    }
    flush()
    return items
  }

  /** A size said after [product] that its dictionary entry allows ("60 litrów" after "worki na
   *  śmieci"), as one word for the name, and where the rest starts. */
  private fun sizeAt(toks: List<Tok>, start: Int, product: String): Pair<Word, Int>? {
    val patterns = Dictionary.wildcards[product] ?: return null
    val (text, afterNumber) = numberAt(toks, start) ?: return null
    for (p in patterns) {
      val said = toks.drop(afterNumber).take(p.after.size).map { (it as? Word)?.norm }
      if (said == p.after) return Word(text + p.written, norm(text + p.written)) to afterNumber + p.after.size
    }
    return null
  }

  /** A number as digits or words ("60", "sześćdziesiąt"), written with digits. */
  private fun numberAt(toks: List<Tok>, i: Int): Pair<String, Int>? {
    val t = toks.getOrNull(i)
    if (t is Num) return t.raw to i + 1
    val (v, next) = wordsNumber(toks, i)?.takeIf { it.first >= 1 && it.first % 1.0 == 0.0 } ?: return null
    return "${v.toInt()}" to next
  }

  /** The unit a word names; "pączki" (doughnuts) isn't "paczki" (packs) even without its "ą". */
  private fun unitOf(t: Tok?): Measure? =
    (t as? Word)?.takeIf { !it.raw.lowercase().startsWith("pączk") }?.let { Measure.fromSpoken(it.norm) }

  private data class Amount(val value: Double, val unit: Measure?, val next: Int)

  private fun readAmount(toks: List<Tok>, start: Int, polish: Boolean): Amount? {
    fun word(i: Int) = (toks.getOrNull(i) as? Word)?.norm
    var i = start
    var value: Double? = null
    val w = word(i)
    when {
      toks.getOrNull(i) is Num -> { value = (toks[i] as Num).value; i++ }
      w != null && w in numbers -> {
        val (v, next) = wordsNumber(toks, i)!!
        value = v; i = next
      }
      // "a dozen", "a bottle of", "a half"
      w == "a" || w == "an" -> {
        val n = word(i + 1)
        if (!polish && n != null && (n in numbers || Measure.fromSpoken(n) != null)) {
          i++
          if (n in numbers) { value = numbers.getValue(n); i++ } else value = 1.0
        } else return null
      }
      // "kilo jabłek", but not a product named with the unit word ("worki na śmieci").
      w != null && unitOf(toks[i]) != null && w.length > 2 -> {
        val ahead = toks.drop(i).takeWhile { it is Word }.map { (it as Word).norm }
        if (Matcher.at(ahead, 0)?.let { it.exact && it.length > 1 } == true) return null
        value = 1.0
      }
      else -> return null
    }
    // "one and a half", "jeden i pół", "półtora"
    if (word(i) == "and" && word(i + 1) == "a" && word(i + 2) == "half") { value = value!! + 0.5; i += 3 }
    else if (word(i) == "i" && word(i + 1) == "pol") { value = value!! + 0.5; i += 2 }
    // "dozen" after a number: "two dozen eggs"
    if (word(i) == "dozen" || word(i) == "tuzin" || word(i) == "tuziny") { value = value!! * 12; i++ }
    // "pół kilo", "a half kilo"
    if (value == 1.0 && word(i) == "half") { value = 0.5; i++ }
    var unit: Measure? = null
    unitOf(toks.getOrNull(i))?.let { unit = it; i++ }
    if (word(i) == "of") i++
    return Amount(value!!, unit, i)
  }

  /** How an item is written: a known product's list name if the words are only that product
   *  ("jabłek" → "Jabłka"), otherwise the words as said. */
  private fun nameOf(words: List<Word>, polish: Boolean): String? {
    val kept = words.dropWhile { it.norm in fillers || it.norm in joiners }.dropLastWhile { it.norm in joiners }
    if (kept.isEmpty()) return null
    val norms = kept.map { it.norm }
    // Exactly something the user taught: write it their way ("kale sony" → "Kalesony").
    Matcher.at(norms, 0)?.takeIf { it.form.entry.learned && it.length == norms.size }?.let { return it.form.entry.pl.first().capitalised() }
    // A product said in another case ("farbę do ścian", "żarówek led"): write its name ("farba do ścian").
    if (polish && norms.size > 1) Matcher.at(norms, 0)?.takeIf { it.exact && !it.form.entry.brand }?.let { m ->
      val said = norms.take(m.length)
      if (said.joinToString(" ") in m.form.entry.oblique) {
        val name = m.form.entry.pl.firstOrNull { f -> productKey(f) !in m.form.entry.oblique && sameWords(productKey(f).split(" "), said) }
        if (name != null) return (listOf(name) + written(kept.drop(m.length))).joinToString(" ").capitalised()
      }
    }
    // One known word said in another grammatical form ("jabłek", "kawę"): write its list form.
    val text = if (norms.size == 1) listForm(norms[0]) ?: kept[0].raw else {
      // Brands in their own spelling ("coca cola" → "Coca-Cola"), other words as said.
      val out = mutableListOf<String>()
      var j = 0
      while (j < kept.size) {
        val m = Matcher.at(norms, j)
        if (m != null && m.exact && m.form.entry.brand) { out += m.form.entry.pl.first(); j += m.length }
        else { if (kept[j].hyphen && out.isNotEmpty()) out[out.lastIndex] += "-" + kept[j].raw else out += kept[j].raw; j++ }
      }
      (if (polish) nominative(out) else out).joinToString(" ")
    }
    return text.capitalised()
  }

  /** "mleka Łaciate" → "mleko Łaciate", "szynki konserwowej" → "szynka konserwowa": a Polish product
   *  said after an amount is in the genitive; write it as on a list. */
  private fun nominative(words: List<String>): List<String> {
    val first = norm(words[0])
    val head = listForm(first)?.takeIf { ' ' !in it && norm(it) != first } ?: return words
    // Only when the rest says genitive too ("szynki konserwowej"), or is only brands ("mleka
    // Łaciate"); "jogurty naturalne", "witamina d3" stay as said.
    val rest = words.drop(1).filter { it.first().isLowerCase() }
    if (rest.isNotEmpty() && rest.none { w -> listOf("ych", "ich", "ej", "ego").any { w.endsWith(it) } }) return words
    val gender = when (norm(head).last()) { 'a' -> 'f'; 'o', 'e' -> 'n'; 'i', 'y' -> 'p'; else -> 'm' }
    fun adjective(w: String): String = when {
      w.endsWith("ych") -> w.dropLast(3) + if (gender == 'p' && head.endsWith("i")) "i" else "e"
      w.endsWith("ich") -> w.dropLast(3) + "ie"
      w.endsWith("iej") && gender == 'f' -> w.dropLast(3) + "ia"
      w.endsWith("ej") && gender == 'f' -> w.dropLast(2) + "a"
      w.endsWith("iego") -> w.dropLast(4) + if (gender == 'n') "ie" else "i"
      w.endsWith("ego") -> w.dropLast(3) + if (gender == 'n') "e" else "y"
      else -> w
    }
    return listOf(head) + words.drop(1).map { if (it.first().isLowerCase()) adjective(it) else it }
  }

  /** Two phrases are the same words in other cases: "farbę do ścian" ~ "farba do ścian". */
  private fun sameWords(a: List<String>, b: List<String>) = a.size == b.size && a.zip(b).all { (x, y) ->
    val n = minOf(3, x.length, y.length); x.take(n) == y.take(n)
  }

  /** The first listed form of the same word: shares its beginning, unlike a synonym ("kartofle"). */
  private fun listForm(word: String): String? {
    val m = Matcher.at(listOf(word), 0) ?: return null
    if (m.form.entry.brand) return m.form.entry.pl.first()
    val side = if (m.form.polish) m.form.entry.pl else m.form.entry.en
    return side.firstOrNull { f ->
      val n = norm(f)
      val common = n.zip(word).takeWhile { (a, b) -> a == b }.size
      ' ' !in n && common >= 3 && common >= minOf(n.length, word.length) - 2
    }
  }

  /** Splits dictated text into tasks: at sentence ends, commas and "potem"/"then". */
  fun parseTodo(text: String): List<String> =
    text.split(Regex("""[,;.!?\n]+|\s+(?:a potem|potem|następnie|nastepnie|and then|then)\s+""", RegexOption.IGNORE_CASE))
      .map { it.trim() }.filter { it.isNotEmpty() }.map { it.capitalised() }
}
