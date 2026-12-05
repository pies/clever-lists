package pl.ninozaur.lists.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import pl.ninozaur.lists.places.StorePlaces
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import pl.ninozaur.lists.data.StoreEntity
import pl.ninozaur.lists.smart.Country
import kotlinx.coroutines.launch
import pl.ninozaur.lists.smart.Category
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import pl.ninozaur.lists.AppLanguage
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.Repository

@Composable
private fun LearnedRow(text: String, forget: () -> Unit) {
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    IconButton(forget) { Icon(Icons.Default.Close, stringResource(R.string.forget)) }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(repo: Repository, back: () -> Unit) {
  val order by repo.prefs.categoryOrder.collectAsState()
  val learned by repo.dao.learnedFlow().collectAsState(initial = emptyList())
  val aliases by repo.dao.aliasesFlow().collectAsState(initial = emptyList())
  val stores by repo.dao.storesFlow().collectAsState(initial = emptyList())
  var addingStore by remember { mutableStateOf(false) }
  val country by repo.prefs.country.collectAsState()
  var editingStore by remember { mutableStateOf<StoreEntity?>(null) }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val activity = context as? android.app.Activity
  val places by repo.dao.placesFlow().collectAsState(initial = emptyList())
  var askStore by remember { mutableStateOf(!repo.prefs.neverAskStore) }
  var reminders by remember { mutableStateOf(repo.prefs.storeNotifications) }
  // Rechecked when coming back from the system's permission screens.
  var permissionsChecked by remember { mutableIntStateOf(0) }
  val hasBackground = remember(permissionsChecked) { StorePlaces.hasLocation(context) && StorePlaces.hasBackground(context) }
  var hereFor by remember { mutableStateOf<StoreEntity?>(null) }
  // The disclosure comes before any of the permission screens for reminders.
  var disclosing by remember { mutableStateOf(false) }
  suspend fun rememberHere(store: StoreEntity) {
    StorePlaces.here(context)?.let { StorePlaces.remember(context, repo, store.id, it) }
  }
  val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    permissionsChecked++; scope.launch { StorePlaces.sync(context, repo) }
  }
  val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    if (Build.VERSION.SDK_INT >= 29) backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
  }
  val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
    permissionsChecked++
    val store = hereFor; hereFor = null
    if (res.values.any { it }) {
      if (store != null) scope.launch { rememberHere(store) }
      else if (Build.VERSION.SDK_INT >= 33 && !StorePlaces.hasNotifications(context)) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      else if (Build.VERSION.SDK_INT >= 29) backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }
  }
  fun allowReminders() {
    when {
      !StorePlaces.hasLocation(context) -> locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
      Build.VERSION.SDK_INT >= 33 && !StorePlaces.hasNotifications(context) -> notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      Build.VERSION.SDK_INT >= 29 -> backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }
  }
  if (disclosing) BackgroundLocationDisclosure(allow = { disclosing = false; allowReminders() }, dismiss = { disclosing = false })
  var appLanguage by remember { mutableStateOf(AppLanguage.effective(context).takeIf { it == "pl" } ?: "en") }
  val listState = rememberLazyListState()
  var listBounds by remember { mutableStateOf(Rect.Zero) }
  Scaffold(topBar = {
    TopAppBar(title = { Text(stringResource(R.string.settings)) },
      navigationIcon = { IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
  }) { pad ->
    LazyColumn(Modifier.fillMaxSize().padding(pad).onGloballyPositioned { listBounds = it.boundsInRoot() },
      state = listState, contentPadding = PaddingValues(16.dp)) {
      item {
        Text(stringResource(R.string.app_language), style = MaterialTheme.typography.titleMedium)
        val options = listOf("pl" to stringResource(R.string.polish), "en" to stringResource(R.string.english))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
          options.forEachIndexed { i, (lang, label) ->
            SegmentedButton(appLanguage == lang, {
              appLanguage = lang
              // One language for the app and the voice; PL/EN by the mic switches only the voice, to dictate in the other.
              repo.prefs.setVoicePolish(lang == "pl")
              AppLanguage.set(context, lang, activity)
            }, SegmentedButtonDefaults.itemShape(i, options.size)) { Text(label, maxLines = 1) }
          }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.country), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.country_hint), style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
        val countries = listOf(Country.PL to R.string.country_PL, Country.GB to R.string.country_GB, Country.US to R.string.country_US)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
          countries.forEachIndexed { i, (c, label) ->
            SegmentedButton(country == c, { repo.setCountry(c) }, SegmentedButtonDefaults.itemShape(i, countries.size)) {
              Text(stringResource(label), maxLines = 1)
            }
          }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(stringResource(R.string.stores), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
          TextButton({ addingStore = true }) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.add_store))
          }
        }
        Text(stringResource(R.string.stores_hint), style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
      }
      item(key = "stores") {
        DragOrder(stores, key = { it.id }, listState = listState, viewport = listBounds,
          onMoved = { scope.launch { repo.reorderStores(it) } }, onClick = { editingStore = it },
          leading = { StoreLogo(it.name, it.chain, 28.dp) }) { s ->
          val n = places.count { it.storeId == s.id }
          if (n > 0) "${s.name}  ·  📍$n" else s.name
        }
      }
      item(key = "store-location") {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(stringResource(R.string.ask_store), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
          Switch(askStore, { askStore = it; repo.prefs.neverAskStore = !it; if (it) repo.prefs.lastStoreAsk = 0 })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(stringResource(R.string.store_reminders), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
          Switch(reminders, {
            reminders = it; repo.prefs.storeNotifications = it
            scope.launch { StorePlaces.sync(context, repo) }
            if (it && !hasBackground) disclosing = true
          })
        }
        if (reminders && !hasBackground) Row(verticalAlignment = Alignment.CenterVertically) {
          Text(stringResource(R.string.reminders_need_location), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error)
          TextButton({ disclosing = true }) { Text(stringResource(R.string.allow)) }
        }
      }
      item {
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(stringResource(R.string.category_order), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
          TextButton({ repo.prefs.resetCategoryOrder() }) { Text(stringResource(R.string.reset)) }
        }
        Text(stringResource(R.string.category_order_hint), style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
      }
      item(key = "order") {
        DragOrder(order, key = { it.name }, listState = listState, viewport = listBounds,
          onMoved = { repo.prefs.setCategoryOrder(it) }) { c -> "${categoryEmoji(c)}  ${categoryLabel(c)}" }
      }
      item {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.learned_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.learned_hint), style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (learned.isEmpty() && aliases.isEmpty()) Text(stringResource(R.string.learned_empty), Modifier.padding(vertical = 12.dp),
          style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
      }
      items(aliases, key = { "a-" + it.key }) { a ->
        LearnedRow("„${a.said}” → ${a.name}") { scope.launch { repo.forgetAlias(a.key) } }
      }
      items(learned, key = { "p-" + it.key }) { p ->
        val c = Category.of(p.category) ?: Category.OTHER
        LearnedRow("${p.name}  ·  ${categoryEmoji(c)} ${categoryLabel(c)}") { scope.launch { repo.forgetProduct(p.key) } }
      }
    }
  }
  if (addingStore) AddStoreSheet(country, stores, dismiss = { addingStore = false }) { name -> scope.launch { repo.addStore(name) } }
  editingStore?.let { st ->
    StoreDialog(st, places.filter { it.storeId == st.id }, dismiss = { editingStore = null },
      rename = { n -> editingStore = null; scope.launch { repo.renameStore(st, n) } },
      delete = { editingStore = null; scope.launch { repo.deleteStore(st.id); StorePlaces.sync(context, repo) } },
      forgetPlace = { p -> scope.launch { repo.dao.deletePlace(p.id); StorePlaces.sync(context, repo) } },
      rememberHere = {
        if (StorePlaces.hasLocation(context)) scope.launch { rememberHere(st) }
        else { hereFor = st; locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
      })
  }
}
