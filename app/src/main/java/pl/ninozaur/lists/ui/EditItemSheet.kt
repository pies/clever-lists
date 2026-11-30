package pl.ninozaur.lists.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.ItemEntity
import pl.ninozaur.lists.data.Repository
import pl.ninozaur.lists.smart.Category
import pl.ninozaur.lists.smart.StoreKind
import pl.ninozaur.lists.smart.Measure
import pl.ninozaur.lists.smart.productKey

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditItemSheet(
  repo: Repository, item: ItemEntity, shopping: Boolean,
  dismiss: () -> Unit, save: (ItemEntity, Boolean) -> Unit, delete: () -> Unit,
) {
  val polish = uiIsPolish()
  val order by repo.prefs.categoryOrder.collectAsState()
  var name by remember { mutableStateOf(item.name) }
  var qty by remember { mutableStateOf(item.quantity?.let { formatQty(it, polish) } ?: "") }
  var unit by remember { mutableStateOf(Measure.of(item.unit)) }
  var category by remember { mutableStateOf(Category.of(item.category) ?: Category.OTHER) }
  var categoryTouched by remember { mutableStateOf(false) }
  var rememberIt by remember { mutableStateOf(true) }
  val stores by repo.dao.storesFlow().collectAsState(initial = emptyList())
  var storeId by remember { mutableStateOf(item.storeId) }

  // A renamed product gets the section its new name suggests, unless one was picked by hand.
  LaunchedEffect(name) {
    if (shopping && !categoryTouched && productKey(name) != item.key && name.isNotBlank()) category = repo.guessCategory(name)
  }

  fun submit() {
    if (name.isBlank()) return
    val q = parseQty(qty)
    save(item.copy(name = name.trim(), quantity = if (shopping) q else item.quantity, unit = if (shopping) unit?.name else item.unit,
      category = if (shopping) category.name else item.category, storeId = if (shopping) storeId else item.storeId), shopping && categoryTouched && rememberIt)
  }

  ModalBottomSheet(dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp)) {
      // Save at the top: the sections below can push the bottom off the screen.
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.edit_item), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        TextButton(dismiss) { Text(stringResource(R.string.cancel)) }
        Button(::submit) { Text(stringResource(R.string.save)) }
      }
      OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.name)) }, singleLine = true,
        supportingText = if (',' in name) { { Text(stringResource(R.string.split_hint)) } } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submit() }))
      if (shopping) {
        OutlinedTextField(qty, { qty = it }, Modifier.width(140.dp), label = { Text(stringResource(R.string.amount)) }, singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Text(stringResource(R.string.unit), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(unit == null, { unit = null }, { Text(stringResource(R.string.no_unit)) })
          Measure.entries.forEach { u -> FilterChip(unit == u, { unit = u }, { Text(u.label(polish)) }) }
        }
        // Where to buy it: the generic shop for its section until another is picked.
        val storeMap = stores.associateBy { it.id }
        val place = placeOf(storeId, category.name, storeMap)
        Text(stringResource(R.string.store), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          placeOrder(stores).forEach { id ->
            FilterChip(place == id, { storeId = if (id == StoreKind.forCategory(category).id) null else id },
              { Text(placeName(id, storeMap)) }, leadingIcon = { PlaceLogo(id, storeMap, 20.dp) })
          }
        }
        Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          order.forEach { c ->
            FilterChip(category == c, { category = c; categoryTouched = true }, { Text("${categoryEmoji(c)} ${categoryLabel(c)}") })
          }
        }
        if (categoryTouched) Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(rememberIt, { rememberIt = it })
          Text(stringResource(R.string.remember_category, name.trim()))
        }
      }
      TextButton(delete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
    }
  }
}
