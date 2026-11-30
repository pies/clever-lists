package pl.ninozaur.lists.smart

/**
 * Known products and brands, read from `assets/products.txt`, `assets/brands.txt` (sold everywhere)
 * and `assets/brands_<country>.txt` (sold in the user's [country]: "Łaciate" in Poland, "Cathedral City" in the UK).
 *
 * products.txt: under a `# CATEGORY` heading, one product per line, "Polish forms | English forms",
 * forms separated by commas. The first form on each side is how the product is written on the
 * list; the others are how it is said ("dwa kilo jabłek" → "Jabłka"). Unlisted forms of a word are
 * matched by its stem.
 *
 * A `#` in a form stands for a number that is part of the name, with the words after it:
 * "worki na śmieci #l, worki na śmieci # litrów" turns "worki na śmieci 60 litrów" into
 * "Worki na śmieci 60l" (the first such form on the line says how it's written).
 *
 * brands.txt: under `# CATEGORY` headings, one brand per line, "Spelling, other ways it's said".
 * A brand under several headings belongs to all of them ("Hortex": drinks and frozen); brands
 * under `# ANY` (shops' own brands on everything) go with any product. Other `#` lines are comments.
 */
class Entry(val category: Category, val pl: List<String>, val en: List<String>, val brand: Boolean = false, val learned: Boolean = false) {
  /** All sections it can be in; more than one only for brands. */
  var categories: Set<Category> = setOf(category)
  /** Forms (as [productKey]s) that are another grammatical case of a name ("farbę do ścian"): said,
   *  but not how it's written. Marked "~" in products.txt. */
  var oblique: Set<String> = emptySet()

  fun display(polish: Boolean) = (if (polish) pl.firstOrNull() else en.firstOrNull()) ?: pl.firstOrNull() ?: en.first()
}

/** A number in a product's name ("worki na śmieci 60l"): the words said after the number, and how
 *  the end is written ("l" right after the number, or " l" after a space). */
class Wildcard(val after: List<String>, val written: String)

/** One spoken form: its words (normalised), whether it is Polish, and its product. */
class Form(val words: List<String>, val polish: Boolean, val entry: Entry)

object Dictionary {
  @Volatile private var loaded: Loaded? = null
  /** Gives a data file's text by its name, or null if there's none; set by the app (assets) or by tests (files). */
  @Volatile var source: ((String) -> String?)? = null

  /** Whose brands are known. Changing it reloads the brands. */
  @Volatile var country: Country = Country.PL
    set(v) { if (v != field) { field = v; loaded = null } }

  private class Loaded(
    val entries: List<Entry>, val byFirstWord: Map<String, List<Form>>, val byStem: Map<String, List<Form>>,
    val wildcards: Map<String, List<Wildcard>>,
  )

  private fun data(): Loaded = loaded ?: synchronized(this) {
    loaded ?: run {
      val read = source ?: error("Dictionary.source isn't set")
      val brands = listOfNotNull(read("brands.txt"), read("brands_${country.code}.txt")).joinToString("\n# END\n")
      parse(read("products.txt") ?: error("no products.txt"), brands).also { loaded = it }
    }
  }

  val entries: List<Entry> get() = data().entries
  /** Every form, keyed by its first word, longest first, so the longest phrase wins. */
  val byFirstWord: Map<String, List<Form>> get() = data().byFirstWord
  /** Single-word product forms by their stem, for words said in a form not listed. */
  val byStem: Map<String, List<Form>> get() = data().byStem
  /** Numbered forms by the words before the number ("worki na smieci"), longest ending first. */
  val wildcards: Map<String, List<Wildcard>> get() = data().wildcards

  /** What the user taught by correcting items: product names (kept whole and written their way)
   *  and misheard phrases with what they should be. Checked before the built-in words. */
  @Volatile private var learned: Map<String, List<Form>> = emptyMap()

  /** Learned forms keyed by their first word, longest first. */
  val learnedByFirstWord: Map<String, List<Form>> get() = learned

  /** Replaces the learned layer. [products]: name → section; [aliases]: misheard phrase → name. */
  fun setLearned(products: Map<String, Category>, aliases: Map<String, String>) {
    val forms = mutableListOf<Form>()
    val entries = products.mapValues { (name, c) -> Entry(c, listOf(name), listOf(name), learned = true) }
    fun add(phrase: String, e: Entry) {
      val words = productKey(phrase).split(" ").filter { it.isNotEmpty() }
      if (words.isNotEmpty()) { forms += Form(words, true, e); forms += Form(words, false, e) }
    }
    entries.forEach { (name, e) -> add(name, e) }
    aliases.forEach { (said, name) ->
      add(said, entries[name] ?: Entry(products[name] ?: Category.OTHER, listOf(name), listOf(name), learned = true))
    }
    learned = forms.groupBy { it.words.first() }.mapValues { (_, v) -> v.sortedByDescending { it.words.size } }
  }

  /** True if [name] is exactly one built-in product ("Mleko", "jabłek"), not words it doesn't know. */
  fun isKnownProduct(name: String): Boolean {
    val words = productKey(name).split(" ").filter { it.isNotEmpty() }
    if (words.isEmpty()) return false
    return byFirstWord[words[0]]?.any { it.words == words && !it.entry.brand } == true || (words.size == 1 && Matcher.stemAt(words[0]) != null)
  }

  /** The word without its final vowels: "kawa" → "kaw", "pomidor" → "pomidor". */
  fun stem(word: String): String = word.trimEnd('a', 'e', 'i', 'o', 'u', 'y')

  private fun parse(products: String, brands: String): Loaded {
    val entries = mutableListOf<Entry>()
    val wildcards = mutableMapOf<String, MutableList<Wildcard>>()
    var category = Category.OTHER
    for (raw in products.lines()) {
      val line = raw.trim()
      if (line.isEmpty()) continue
      if (line.startsWith("#")) { category = Category.of(line.drop(1).trim()) ?: Category.OTHER; continue }
      val sides = line.split("|").map { side -> side.split(",").map { it.trim() }.filter { it.isNotEmpty() } }.map { forms ->
        // "worki na śmieci #l": the words before the number are a form; the rest is remembered.
        val numbered = forms.filter { '#' in it }
        val written = numbered.firstOrNull()?.substringAfter('#')?.trimEnd() ?: ""
        for (f in numbered) {
          val before = productKey(f.substringBefore('#'))
          val after = norm(f.substringAfter('#')).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
          if (before.isNotEmpty()) wildcards.getOrPut(before) { mutableListOf() } += Wildcard(after, written)
        }
        forms.map { if ('#' in it) it.substringBefore('#').trim() else it }.distinct()
      }
      val oblique = sides[0].filter { it.startsWith("~") }.map { productKey(it) }.toSet()
      entries += Entry(category, sides[0].map { it.removePrefix("~") }, sides.getOrElse(1) { emptyList() }).also { it.oblique = oblique }
    }
    val brandEntries = linkedMapOf<String, Entry>()
    var anyCategory = false
    for (raw in brands.lines()) {
      val line = raw.trim()
      if (line.isEmpty()) continue
      if (line.startsWith("#")) {
        val heading = line.drop(1).trim()
        anyCategory = heading == "ANY"
        category = Category.of(heading) ?: category
        continue
      }
      val names = line.split(",").map { it.trim() }.filter { it.isNotEmpty() }
      val key = productKey(names[0])
      val known = brandEntries[key]
      // "# ANY": shop brands on everything ("Carrefour Classic"): they go with any product.
      val cats = if (anyCategory) Category.entries.toSet() else setOf(category)
      val c = if (anyCategory) Category.OTHER else category
      if (known != null) known.categories += cats
      else brandEntries[key] = Entry(c, names, names, brand = true).also { it.categories = cats }
    }
    entries += brandEntries.values

    fun forms(e: Entry) = if (e.brand) e.pl.map { Form(productKey(it).split(" "), true, e) }
      else e.pl.map { Form(productKey(it).split(" "), true, e) } + e.en.map { Form(productKey(it).split(" "), false, e) }
    val all = entries.flatMap(::forms).filter { it.words.first().isNotEmpty() }
    val byFirst = all.groupBy { it.words.first() }.mapValues { (_, v) -> v.sortedByDescending { it.words.size } }
    // Brands are matched only as written: their stems would catch ordinary words.
    // English forms are listed whole (-s/-es plurals): stems would turn "bolognese" into "bologna".
    val byStem = all.filter { it.words.size == 1 && !it.entry.brand && it.polish }.groupBy { stem(it.words[0]) }.filterKeys { it.length >= 3 }
    return Loaded(entries, byFirst, byStem, wildcards.mapValues { (_, v) -> v.distinctBy { it.after }.sortedByDescending { it.after.size } })
  }
}
