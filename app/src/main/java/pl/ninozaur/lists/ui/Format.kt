package pl.ninozaur.lists.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import pl.ninozaur.lists.R
import pl.ninozaur.lists.smart.Category
import pl.ninozaur.lists.smart.Measure
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

@Composable
fun uiIsPolish() = LocalConfiguration.current.locales[0].language == "pl"

@Composable
fun categoryLabel(c: Category): String = stringResource(
  when (c) {
    Category.PRODUCE -> R.string.cat_PRODUCE
    Category.BAKERY -> R.string.cat_BAKERY
    Category.MEAT -> R.string.cat_MEAT
    Category.FISH -> R.string.cat_FISH
    Category.DAIRY -> R.string.cat_DAIRY
    Category.CHILLED -> R.string.cat_CHILLED
    Category.FROZEN -> R.string.cat_FROZEN
    Category.PANTRY -> R.string.cat_PANTRY
    Category.SPICES -> R.string.cat_SPICES
    Category.BREAKFAST -> R.string.cat_BREAKFAST
    Category.SNACKS -> R.string.cat_SNACKS
    Category.DRINKS -> R.string.cat_DRINKS
    Category.ALCOHOL -> R.string.cat_ALCOHOL
    Category.HOUSEHOLD -> R.string.cat_HOUSEHOLD
    Category.PERSONAL -> R.string.cat_PERSONAL
    Category.BABY -> R.string.cat_BABY
    Category.PETS -> R.string.cat_PETS
    Category.HEALTH -> R.string.cat_HEALTH
    Category.HOME -> R.string.cat_HOME
    Category.DIY -> R.string.cat_DIY
    Category.GARDEN -> R.string.cat_GARDEN
    Category.ELECTRONICS -> R.string.cat_ELECTRONICS
    Category.OFFICE -> R.string.cat_OFFICE
    Category.CLOTHES -> R.string.cat_CLOTHES
    Category.TOYS -> R.string.cat_TOYS
    Category.AUTO -> R.string.cat_AUTO
    Category.OTHER -> R.string.cat_OTHER
  }
)

fun categoryEmoji(c: Category) = when (c) {
  Category.PRODUCE -> "🥕"; Category.BAKERY -> "🥖"; Category.MEAT -> "🥩"; Category.FISH -> "🐟"
  Category.DAIRY -> "🧀"; Category.CHILLED -> "🧊"; Category.FROZEN -> "❄️"; Category.PANTRY -> "🥫"
  Category.SPICES -> "🧂"; Category.BREAKFAST -> "☕"; Category.SNACKS -> "🍫"; Category.DRINKS -> "🧃"
  Category.ALCOHOL -> "🍷"; Category.HOUSEHOLD -> "🧽"; Category.PERSONAL -> "🧴"; Category.BABY -> "🍼"
  Category.PETS -> "🐾"; Category.OTHER -> "🛒"; Category.HEALTH -> "💊"; Category.HOME -> "🏠"
  Category.DIY -> "🔨"; Category.GARDEN -> "🌱"; Category.ELECTRONICS -> "🔌"; Category.OFFICE -> "✏️"
  Category.CLOTHES -> "👕"; Category.TOYS -> "🧸"; Category.AUTO -> "🚗"
}

fun formatQty(q: Double, polish: Boolean): String =
  DecimalFormat("#.##", DecimalFormatSymbols.getInstance(if (polish) java.util.Locale("pl") else java.util.Locale.ENGLISH)).format(q)

fun parseQty(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

/** "2 kg", "3", or "" — how an amount is shown next to an item. */
fun amountText(q: Double?, unit: String?, polish: Boolean): String {
  val u = Measure.of(unit)?.label(polish)
  return when {
    q == null && u == null -> ""
    q == null -> u!!
    u == null -> formatQty(q, polish)
    else -> "${formatQty(q, polish)} $u"
  }
}
