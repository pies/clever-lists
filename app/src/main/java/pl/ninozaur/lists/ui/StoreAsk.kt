package pl.ninozaur.lists.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.Repository
import pl.ninozaur.lists.data.StoreEntity
import pl.ninozaur.lists.places.StorePlaces

/**
 * Asking which store we're in, the first time an item is ticked in a while: the answer remembers the
 * place, for a reminder when we're back. Not asked when the place is already known, nor after
 * "Never ask". Returns what to call when an item is ticked; draws its own dialogs.
 */
@Composable
fun rememberStoreAsk(repo: Repository): () -> Unit {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val stores by repo.dao.storesFlow().collectAsState(initial = emptyList())
  val currentStores by rememberUpdatedState(stores)
  var asking by remember { mutableStateOf(false) }
  var waitingForLocation by remember { mutableStateOf<StoreEntity?>(null) }
  var remindersFor by remember { mutableStateOf<StoreEntity?>(null) }
  val addedText = stringResource(R.string.place_added)

  suspend fun save(store: StoreEntity) {
    val at = StorePlaces.here(context) ?: return
    StorePlaces.remember(context, repo, store.id, at)
    Toast.makeText(context, String.format(addedText, store.name), Toast.LENGTH_SHORT).show()
    if (repo.prefs.storeNotifications && (!StorePlaces.hasBackground(context) || !StorePlaces.hasNotifications(context))) remindersFor = store
  }

  val background = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    scope.launch { StorePlaces.sync(context, repo) }
  }
  fun askBackground() {
    if (Build.VERSION.SDK_INT >= 29 && !StorePlaces.hasBackground(context)) background.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    else scope.launch { StorePlaces.sync(context, repo) }
  }
  val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { askBackground() }
  val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
    val store = waitingForLocation
    waitingForLocation = null
    if (store != null && res.values.any { it }) scope.launch { save(store) }
  }

  fun pick(store: StoreEntity) {
    asking = false
    if (StorePlaces.hasLocation(context)) scope.launch { save(store) }
    else {
      waitingForLocation = store
      location.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
  }

  if (asking) AlertDialog({ asking = false },
    title = { Text(stringResource(R.string.which_store)) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.which_store_hint), style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        stores.forEach { s ->
          Row(Modifier.fillMaxWidth().clickable { pick(s) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            StoreLogo(s.name, s.chain, 32.dp)
            Spacer(Modifier.width(14.dp))
            Text(s.name, style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
    },
    confirmButton = { TextButton({ asking = false }) { Text(stringResource(R.string.not_now)) } },
    dismissButton = { TextButton({ asking = false; repo.prefs.neverAskStore = true }) { Text(stringResource(R.string.never_ask)) } },
  )

  remindersFor?.let { s ->
    AlertDialog({ remindersFor = null },
      icon = { StoreLogo(s.name, s.chain, 40.dp) },
      title = { Text(stringResource(R.string.background_title)) },
      text = { Text(stringResource(R.string.background_hint, s.name)) },
      confirmButton = {
        TextButton({
          remindersFor = null
          if (Build.VERSION.SDK_INT >= 33 && !StorePlaces.hasNotifications(context)) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
          else askBackground()
        }) { Text(stringResource(R.string.allow)) }
      },
      dismissButton = { TextButton({ remindersFor = null }) { Text(stringResource(R.string.not_now)) } },
    )
  }

  return remember {
    ask@{
      val now = System.currentTimeMillis()
      if (repo.prefs.neverAskStore || currentStores.isEmpty() || now - repo.prefs.lastStoreAsk < repo.prefs.storeAskGap) return@ask
      repo.prefs.lastStoreAsk = now
      scope.launch {
        // Already in a remembered store: nothing to ask.
        val at = StorePlaces.here(context)
        if (at != null && StorePlaces.placeAt(repo.dao.places(), at) != null) return@launch
        asking = true
      }
    }
  }
}
