package pl.ninozaur.lists.smart

/** One thing to buy, as said: "2 kg jabłek" → Jabłka, 2.0, KG. */
data class ParsedItem(val name: String, val quantity: Double? = null, val unit: Measure? = null)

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
    "czterdziesci" to 40.0, "piecdziesiat" to 50.0, "sto" to 100.0, "pol" to 0.5, "poltora" to 1.5, "poltorej" to 1.5,
    "tuzin" to 12.0, "para" to 2.0, "pare" to 2.0,
    "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0, "six" to 6.0, "seven" to 7.0,
    "eight" to 8.0, "nine" to 9.0, "ten" to 10.0, "eleven" to 11.0, "twelve" to 12.0, "thirteen" to 13.0,
    "fourteen" to 14.0, "fifteen" to 15.0, "sixteen" to 16.0, "seventeen" to 17.0, "eighteen" to 18.0,
    "nineteen" to 19.0, "twenty" to 20.0, "thirty" to 30.0, "forty" to 40.0, "fifty" to 50.0, "hundred" to 100.0,
    "half" to 0.5, "dozen" to 12.0, "couple" to 2.0, "pair" to 2.0,
  )
  private val tens = setOf(20.0, 30.0, 40.0, 50.0)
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
    if (words.isNotEmpty() && t.raw.first().isUpperCase()) return true  // a brand: "kawa Lavazza"
    if (!polish) return false  // English descriptions come before the product
    val closed = words.any { it.norm in joiners }
    return if (closed) genitive.matches(t.norm) else adjective.matches(t.norm)
  }

  private val englishHeads = setOf(
    "juice", "sauce", "jam", "butter", "cheese", "chips", "crisps", "soup", "cream", "paste", "powder", "oil",
    "flakes", "salad", "cake", "pie", "sticks", "fingers", "nuggets", "fillet", "fillets", "breast", "breasts",
    "thighs", "wings", "mince", "tea", "milk", "yogurt", "yoghurt", "bread", "rolls", "bars", "spread", "food",
    "drink", "drinks", "syrup", "sausages", "burgers", "pizza", "noodles", "beans", "puree", "stock", "chocolate",
  )

  private sealed interface Tok
  private data class Word(val raw: String, val norm: String) : Tok
  private data class Num(val value: Double) : Tok
  private data object Sep : Tok

  private val tokenRegex = Regex("""\d+/\d+|\d+(?:[.,]\d+)?|[\p{L}\p{M}'’-]+|[,;.!?\n×]""")

  private fun tokenize(text: String): List<Tok> {
    val raw = tokenRegex.findAll(text).map { it.value }.toList()
    return raw.map { t ->
      when {
        t.first().isDigit() && '/' in t -> t.split('/').let { (a, b) -> Num(a.toDouble() / b.toDouble().coerceAtLeast(1.0)) }
        t.first().isDigit() -> Num(t.replace(',', '.').toDouble())
        t in setOf(",", ";", ".", "!", "?", "\n") -> Sep
        t == "×" -> Word(t, "x")
        else -> Word(t, norm(t).replace("’", "'"))
      }
    }
  }

  /** Splits [text] into shopping items. [polish] is the language it was most likely said in. */
  fun parseShopping(text: String, polish: Boolean = true): List<ParsedItem> {
    val toks = tokenize(text)
    val items = mutableListOf<ParsedItem>()
    var words = mutableListOf<Word>()
    var hasProduct = false
    var qty: Double? = null
    var unit: Measure? = null
    var lastProductWord = -1

    fun flush() {
      val name = nameOf(words, polish)
      if (name != null) items += ParsedItem(name, qty, unit)
      words = mutableListOf(); hasProduct = false; qty = null; unit = null; lastProductWord = -1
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
          if (words.isEmpty() && t.norm in fillers) { i++; continue }
          // "mleko x 2", "jajka razy dwa"
          if (t.norm in setOf("x", "razy", "times") && readAmount(toks, i + 1, polish) != null) { i++; continue }
          if (t.norm == "of" && words.isEmpty()) { i++; continue }
          val all = words.map { it.norm } + toks.drop(i).takeWhile { it is Word }.map { (it as Word).norm }
          val m = Matcher.at(all, words.size)
          if (m != null) {
            val prev = words.lastOrNull()?.norm
            val joined = prev != null && prev in joiners
            val englishCompound = !polish && hasProduct && lastProductWord == words.size - 1 &&
              m.form.words.last() in englishHeads && !prev!!.endsWith("s")
            // Unknown nouns before a product are their own item ("skarpetki chleb"); descriptions
            // are not ("pełnotłuste mleko", "goat cheese").
            val lonePrefix = !hasProduct && !joined && words.isNotEmpty() && words.any { w ->
              w.norm !in fillers && w.norm !in joiners && !w.raw.first().isUpperCase() &&
                if (polish) !adjective.matches(w.norm) else w.norm.endsWith("s") && !w.norm.endsWith("ss")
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
            hasProduct = true
            lastProductWord = words.size - 1
            i += m.length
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

  private data class Amount(val value: Double, val unit: Measure?, val next: Int)

  private fun readAmount(toks: List<Tok>, start: Int, polish: Boolean): Amount? {
    fun word(i: Int) = (toks.getOrNull(i) as? Word)?.norm
    var i = start
    var value: Double? = null
    val w = word(i)
    when {
      toks.getOrNull(i) is Num -> { value = (toks[i] as Num).value; i++ }
      w != null && w in numbers -> {
        value = numbers.getValue(w); i++
        // "dwadzieścia pięć"
        if (value in tens) word(i)?.let { numbers[it] }?.takeIf { it in 1.0..9.0 }?.let { value = value!! + it; i++ }
      }
      // "a dozen", "a bottle of", "a half"
      w == "a" || w == "an" -> {
        val n = word(i + 1)
        if (!polish && n != null && (n in numbers || Measure.fromSpoken(n) != null)) {
          i++
          if (n in numbers) { value = numbers.getValue(n); i++ } else value = 1.0
        } else return null
      }
      w != null && Measure.fromSpoken(w) != null && w.length > 2 -> value = 1.0  // "kilo jabłek"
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
    word(i)?.let { Measure.fromSpoken(it) }?.let { unit = it; i++ }
    if (word(i) == "of") i++
    return Amount(value!!, unit, i)
  }

  /** How an item is written: a known product's list name if the words are only that product
   *  ("jabłek" → "Jabłka"), otherwise the words as said. */
  private fun nameOf(words: List<Word>, polish: Boolean): String? {
    val kept = words.dropWhile { it.norm in fillers || it.norm in joiners }.dropLastWhile { it.norm in joiners }
    if (kept.isEmpty()) return null
    val norms = kept.map { it.norm }
    // One known word said in another grammatical form ("jabłek", "kawę"): write its list form.
    val text = if (norms.size == 1) listForm(norms[0]) ?: kept[0].raw else kept.joinToString(" ") { it.raw }
    return text.capitalised()
  }

  /** The first listed form of the same word: shares its beginning, unlike a synonym ("kartofle"). */
  private fun listForm(word: String): String? {
    val m = Matcher.at(listOf(word), 0) ?: return null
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
