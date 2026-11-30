package pl.ninozaur.lists.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import pl.ninozaur.lists.smart.Category
import pl.ninozaur.lists.smart.Country
import pl.ninozaur.lists.smart.StoreKind
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.StoreEntity
import pl.ninozaur.lists.data.StorePlaceEntity
import pl.ninozaur.lists.smart.Chain
import pl.ninozaur.lists.smart.Chains
import pl.ninozaur.lists.smart.productKey

private val logos = mutableMapOf<String, ImageBitmap?>()

/** A store's logo, or for a store of the user's own its first letter on a colour of its name. */
@Composable
fun StoreLogo(name: String, chain: String?, size: Dp = 24.dp) {
  val context = LocalContext.current
  val image = remember(chain) {
    chain?.let { id ->
      logos.getOrPut(id) {
        runCatching { context.assets.open("stores/$id.png").use { BitmapFactory.decodeStream(it).asImageBitmap() } }.getOrNull()
      }
    }
  }
  val shape = RoundedCornerShape(size / 4)
  if (image != null) {
    // White behind it: some logos are see-through and vanish on the dark theme (Żabka).
    Image(image, name, Modifier.size(size).clip(shape).background(Color.White))
  } else {
    val hue = (productKey(name).hashCode().mod(360)).toFloat()
    Box(Modifier.size(size).clip(shape).background(Color.hsl(hue, 0.55f, 0.45f)), contentAlignment = Alignment.Center) {
      Text(name.trim().take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold,
        fontSize = (size.value * 0.55f).sp)
    }
  }
}

/** A kind of shop's icon. */
fun kindIcon(k: StoreKind): ImageVector = when (k) {
  StoreKind.GROCERY -> Icons.Default.Storefront
  StoreKind.DRUGSTORE -> Icons.Default.Spa
  StoreKind.PHARMACY -> Icons.Default.LocalPharmacy
  StoreKind.HOME -> Icons.Default.Chair
  StoreKind.DIY -> Icons.Default.Handyman
  StoreKind.ELECTRONICS -> Icons.Default.Devices
  StoreKind.PETS -> Icons.Default.Pets
  StoreKind.OFFICE -> Icons.Default.Edit
  StoreKind.CLOTHES -> Icons.Default.Checkroom
  StoreKind.TOYS -> Icons.Default.Toys
  StoreKind.FUEL -> Icons.Default.LocalGasStation
}

@Composable
fun kindLabel(k: StoreKind): String = stringResource(when (k) {
  StoreKind.GROCERY -> R.string.kind_GROCERY
  StoreKind.DRUGSTORE -> R.string.kind_DRUGSTORE
  StoreKind.PHARMACY -> R.string.kind_PHARMACY
  StoreKind.HOME -> R.string.kind_HOME
  StoreKind.DIY -> R.string.kind_DIY
  StoreKind.ELECTRONICS -> R.string.kind_ELECTRONICS
  StoreKind.PETS -> R.string.kind_PETS
  StoreKind.OFFICE -> R.string.kind_OFFICE
  StoreKind.CLOTHES -> R.string.kind_CLOTHES
  StoreKind.TOYS -> R.string.kind_TOYS
  StoreKind.FUEL -> R.string.kind_FUEL
})

/** A generic shop's badge: its kind's icon. */
@Composable
fun KindLogo(k: StoreKind, size: Dp = 24.dp) {
  Box(Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(MaterialTheme.colorScheme.primaryContainer),
    contentAlignment = Alignment.Center) {
    Icon(kindIcon(k), null, Modifier.size(size * 0.7f), tint = MaterialTheme.colorScheme.onPrimaryContainer)
  }
}

/** Where an item is bought: one of the user's stores (id ≥ 0) or a generic shop (a [StoreKind] id). */
@Composable
fun PlaceLogo(id: Long, stores: Map<Long, StoreEntity>, size: Dp = 24.dp) {
  val store = stores[id]
  if (store != null) StoreLogo(store.name, store.chain, size) else KindLogo(StoreKind.of(id) ?: StoreKind.GROCERY, size)
}

@Composable
fun placeName(id: Long, stores: Map<Long, StoreEntity>): String =
  stores[id]?.name ?: kindLabel(StoreKind.of(id) ?: StoreKind.GROCERY)

/** Where an item is: its store if it has one (of the user's or generic), else the generic shop for its section. */
fun placeOf(storeId: Long?, category: String?, stores: Map<Long, StoreEntity>): Long =
  storeId?.takeIf { it in stores || StoreKind.of(it) != null } ?: StoreKind.forCategory(Category.of(category)).id

/** Every place to buy in, in list order: the grocery store, the user's stores, the other kinds of shop. */
fun placeOrder(stores: List<StoreEntity>): List<Long> =
  listOf(StoreKind.GROCERY.id) + stores.sortedBy { it.position }.map { it.id } + StoreKind.entries.drop(1).map { it.id }

/** Adding stores: popular chains in the user's country by kind (tap to add), or a name of one's own. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStoreSheet(country: Country, have: List<StoreEntity>, dismiss: () -> Unit, add: (String) -> Unit) {
  var name by remember { mutableStateOf("") }
  val taken = have.map { productKey(it.name) }.toSet()
  fun addOwn() { if (name.isNotBlank()) { add(name.trim()); name = "" } }
  ModalBottomSheet(dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.add_store), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        Button(dismiss) { Text(stringResource(R.string.done)) }
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(name, { name = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.store_own_name)) },
          singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { addOwn() }))
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(::addOwn, enabled = name.isNotBlank()) { Text(stringResource(R.string.add)) }
      }
      Chains.forCountry(country).filter { productKey(it.name) !in taken }.groupBy { it.kind }.forEach { (kind, chains) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(kindIcon(kind), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text(kindLabel(kind), style = MaterialTheme.typography.labelLarge)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          chains.forEach { c: Chain ->
            AssistChip({ add(c.name) }, { Text(c.name) }, leadingIcon = { StoreLogo(c.name, c.id, 20.dp) })
          }
        }
      }
    }
  }
}

/** Renaming or deleting a store, and the places it's remembered at. */
@Composable
fun StoreDialog(
  store: StoreEntity, places: List<StorePlaceEntity>, dismiss: () -> Unit, rename: (String) -> Unit, delete: () -> Unit,
  forgetPlace: (StorePlaceEntity) -> Unit, rememberHere: () -> Unit,
) {
  var name by remember { mutableStateOf(store.name) }
  AlertDialog(dismiss,
    icon = { StoreLogo(store.name, store.chain, 40.dp) },
    title = { Text(stringResource(R.string.store)) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(name, { name = it }, singleLine = true)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.places), style = MaterialTheme.typography.titleSmall)
        if (places.isEmpty()) Text(stringResource(R.string.places_none), style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
        places.forEach { p ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Place, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("%.4f, %.4f".format(p.lat, p.lng), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            IconButton({ forgetPlace(p) }) { Icon(Icons.Default.Close, stringResource(R.string.forget)) }
          }
        }
        TextButton(rememberHere) {
          Icon(Icons.Default.MyLocation, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.here_now))
        }
      }
    },
    confirmButton = { TextButton({ if (name.isNotBlank()) rename(name.trim()) }) { Text(stringResource(R.string.save)) } },
    dismissButton = {
      Row {
        TextButton(delete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
        TextButton(dismiss) { Text(stringResource(R.string.cancel)) }
      }
    },
  )
}
