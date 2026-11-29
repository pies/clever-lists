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
import androidx.compose.material.icons.filled.Storefront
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

/** Items not put in a store go to a generic grocery store. */
const val GROCERY = -1L

/** The generic grocery store's badge: a shop front. */
@Composable
fun GroceryLogo(size: Dp = 24.dp) {
  Box(Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(MaterialTheme.colorScheme.primaryContainer),
    contentAlignment = Alignment.Center) {
    Icon(Icons.Default.Storefront, null, Modifier.size(size * 0.7f), tint = MaterialTheme.colorScheme.onPrimaryContainer)
  }
}

/** A store's badge, the grocery store's for null. */
@Composable
fun StoreLogo(store: StoreEntity?, size: Dp = 24.dp) {
  if (store == null) GroceryLogo(size) else StoreLogo(store.name, store.chain, size)
}

/** Adding stores: popular chains for the app's language (tap to add), or a name of one's own. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStoreSheet(have: List<StoreEntity>, dismiss: () -> Unit, add: (String) -> Unit) {
  val polish = uiIsPolish()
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
      Text(stringResource(R.string.popular_stores), style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chains.forLanguage(polish).filter { productKey(it.name) !in taken }.forEach { c: Chain ->
          AssistChip({ add(c.name) }, { Text(c.name) }, leadingIcon = { StoreLogo(c.name, c.id, 20.dp) })
        }
      }
    }
  }
}

/** Renaming or deleting a store. */
@Composable
fun StoreDialog(store: StoreEntity, dismiss: () -> Unit, rename: (String) -> Unit, delete: () -> Unit) {
  var name by remember { mutableStateOf(store.name) }
  AlertDialog(dismiss,
    icon = { StoreLogo(store, 40.dp) },
    title = { Text(stringResource(R.string.store)) },
    text = { OutlinedTextField(name, { name = it }, singleLine = true) },
    confirmButton = { TextButton({ if (name.isNotBlank()) rename(name.trim()) }) { Text(stringResource(R.string.save)) } },
    dismissButton = {
      Row {
        TextButton(delete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
        TextButton(dismiss) { Text(stringResource(R.string.cancel)) }
      }
    },
  )
}
