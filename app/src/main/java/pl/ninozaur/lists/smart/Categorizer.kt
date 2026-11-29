package pl.ninozaur.lists.smart

/** A product phrase found in a list of words: where, how long, and whether the words matched exactly. */
class Match(val start: Int, val length: Int, val form: Form, val exact: Boolean)

object Matcher {
  private val adjectiveEndings = Regex("^(ow|n[aeyio]|sk|cz).*")

  /** The longest product phrase that starts at word [i], or null. */
  fun at(words: List<String>, i: Int): Match? {
    fun fits(f: Form) = i + f.words.size <= words.size && f.words.indices.all { words[i + it] == f.words[it] }
    // What the user taught wins over the built-in words when at least as long.
    val learned = Dictionary.learnedByFirstWord[words[i]]?.firstOrNull(::fits)
    val builtIn = Dictionary.byFirstWord[words[i]]?.firstOrNull(::fits)
    val best = if (learned != null && (builtIn == null || learned.words.size >= builtIn.words.size)) learned else builtIn
    best?.let { return Match(i, it.words.size, it, true) }
    return stemAt(words[i])?.let { Match(i, 1, it, false) }
  }

  /** A single-word product the word is an unlisted form of ("pomidorków" → pomidory), not counting
   *  adjectives made from it ("pomidorowa"). */
  fun stemAt(word: String): Form? {
    for (cut in word.length downTo 3) {
      val stem = word.substring(0, cut)
      val forms = Dictionary.byStem[stem] ?: continue
      val rest = word.substring(cut)
      if (rest.length > 3 || adjectiveEndings.matches(rest)) return null
      return forms.first()
    }
    return null
  }

  /** All product phrases in [words], left to right, without overlaps. */
  fun all(words: List<String>): List<Match> {
    val out = mutableListOf<Match>()
    var i = 0
    while (i < words.size) {
      val m = at(words, i)
      if (m != null) { out += m; i += m.length } else i++
    }
    return out
  }
}

class Categorizer(private val learned: (String) -> Category? = { null }) {
  private val frozen = Regex("^(mrozon|mrozn|frozen).*")

  /** Which shop section [name] belongs in. [polish] says how to read word order when the words
   *  themselves don't tell: Polish puts the product first ("ser żółty"), English last ("goat cheese"). */
  fun categorize(name: String, polish: Boolean = true): Category {
    val key = productKey(name)
    learned(key)?.let { return it }
    val words = key.split(" ").filter { it.isNotEmpty() }
    if (words.isEmpty()) return Category.OTHER
    val matches = Matcher.all(words)
    if (words.any { frozen.matches(it) } && matches.none { it.form.entry.category == Category.FROZEN }) return Category.FROZEN
    if (matches.isEmpty()) return Category.OTHER
    return head(matches, polish).form.entry.category
  }

  companion object {
    /** The match that names the product: the longest phrase; then exact over guessed; then by
     *  language, the first (Polish) or last (English). */
    fun head(all: List<Match>, polishHint: Boolean): Match {
      // A product names the section better than its brand ("Lavazza kawa" → coffee).
      val matches = all.filter { !it.form.entry.brand }.ifEmpty { all }
      val polish = languageOf(matches) ?: polishHint
      val best = matches.maxOf { it.length }
      val candidates = matches.filter { it.length == best }.let { c -> c.filter { it.exact }.ifEmpty { c } }
      return if (polish) candidates.first() else candidates.last()
    }

    /** True if the products found are only Polish words, false if only English, null if unclear. */
    fun languageOf(matches: List<Match>): Boolean? {
      val words = matches.filter { !it.form.entry.brand }
      val pl = words.any { m -> m.form.polish && !hasOtherSide(m, false) }
      val en = words.any { m -> !m.form.polish && !hasOtherSide(m, true) }
      return if (pl && !en) true else if (en && !pl) false else null
    }

    private fun hasOtherSide(m: Match, polish: Boolean): Boolean {
      val words = m.form.words
      return Dictionary.byFirstWord[words.first()].orEmpty().any { it.polish == polish && it.words == words }
    }
  }
}
