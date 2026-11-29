package pl.ninozaur.lists.smart

import java.text.Normalizer

/** Lower case without Polish (or other) diacritics: the form all matching is done on. */
fun norm(s: String): String {
  val lower = s.lowercase().replace('ł', 'l')
  return Normalizer.normalize(lower, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
}

/** A product's identity: its normalised words, single spaced. */
fun productKey(name: String): String = norm(name).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.joinToString(" ")

fun String.capitalised(): String = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
