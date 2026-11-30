package pl.ninozaur.lists.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.DpOffset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.AddResult
import pl.ninozaur.lists.data.ItemEntity
import pl.ninozaur.lists.data.ListKind
import pl.ninozaur.lists.data.ProductEntity
import pl.ninozaur.lists.data.Repository
import pl.ninozaur.lists.data.StoreEntity
import pl.ninozaur.lists.smart.Category
import pl.ninozaur.lists.smart.ItemParser
import pl.ninozaur.lists.smart.productKey
import pl.ninozaur.lists.voice.SpeechInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(repo: Repository, listId: Long, back: () -> Unit) {
  val list by repo.dao.list(listId).collectAsState(initial = null)
  val items by repo.dao.items(listId).collectAsState(initial = emptyList())
  val order by repo.prefs.categoryOrder.collectAsState()
  val voicePolish by repo.prefs.voicePolish.collectAsState()
  val shopping = list?.kind != ListKind.TODO
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }
  val context = LocalContext.current
  val uiPolish = uiIsPolish()

  var editing by remember { mutableStateOf<ItemEntity?>(null) }
  var menu by remember { mutableStateOf(false) }
  var renaming by remember { mutableStateOf(false) }
  var deleting by remember { mutableStateOf(false) }
  var showChecked by rememberSaveable { mutableStateOf(true) }
  val stores by repo.dao.storesFlow().collectAsState(initial = emptyList())
  val storeById = stores.associateBy { it.id }
  // Each item is in a store's section; those not put in one are in the grocery store.
  val storeOf = { item: ItemEntity -> placeOf(item.storeId, item.category, storeById) }
  // Ticking the first thing in a while: which store are we in?
  val askStore = rememberStoreAsk(repo)

  // Adding: text typed or said is split into items. One snackbar per add, with undo.
  val addedText = @Composable { n: Int -> pluralStringResource(R.plurals.added_n, n, n) }
  val undoLabel = stringResource(R.string.undo)
  var pendingSnack by remember { mutableStateOf<AddResult?>(null) }
  val snackText = pendingSnack?.let { addedText(it.names.size) }
  LaunchedEffect(pendingSnack) {
    val r = pendingSnack ?: return@LaunchedEffect
    if (r.names.isEmpty()) return@LaunchedEffect
    val res = snackbar.showSnackbar("$snackText: ${r.names.joinToString(", ")}", undoLabel, duration = SnackbarDuration.Short)
    if (res == SnackbarResult.ActionPerformed) repo.undo(r)
    pendingSnack = null
  }

  suspend fun add(text: String): AddResult? {
    val kind = list?.kind ?: return null
    return if (kind == ListKind.SHOPPING) {
      val parsed = repo.parseShopping(text, voicePolish)
      if (parsed.isEmpty()) null else repo.addShopping(listId, parsed, voicePolish)
    } else {
      val tasks = ItemParser.parseTodo(text)
      if (tasks.isEmpty()) null else repo.addTodo(listId, tasks)
    }
  }

  // Voice: phrases are added as they're recognised; at the end one snackbar undoes them all.
  var listening by remember { mutableStateOf(false) }
  var partial by remember { mutableStateOf("") }
  var level by remember { mutableFloatStateOf(0f) }
  val session = remember { mutableStateListOf<AddResult>() }
  val voiceError = stringResource(R.string.voice_error)
  val unavailable = stringResource(R.string.voice_unavailable)
  val fallback = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
    val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
    if (res.resultCode == Activity.RESULT_OK && text != null) scope.launch { pendingSnack = add(text) }
  }
  val speech = remember {
    SpeechInput(context, object : SpeechInput.Events {
      override fun onPartial(text: String) { partial = text }
      override fun onLevel(rmsDb: Float) { level = rmsDb }
      override fun onPhrase(text: String) {
        partial = ""
        scope.launch { add(text)?.let { session += it } }
      }
      override fun onEnd(error: Int?) {
        listening = false
        partial = ""
        val all = session.toList()
        session.clear()
        if (all.isNotEmpty()) pendingSnack = AddResult(all.flatMap { it.names }, all.flatMap { it.inserted }, all.flatMap { it.replaced })
        when {
          error != null && SpeechInput.isLanguageMissing(error) && all.isEmpty() ->
            runCatching { fallback.launch(SpeechInput.fallbackIntent(voicePolish)) }
              .onFailure { scope.launch { snackbar.showSnackbar(unavailable) } }
          error != null -> scope.launch { snackbar.showSnackbar(voiceError) }
        }
      }
    })
  }
  DisposableEffect(Unit) { onDispose { speech.cancel() } }
  fun startVoice() {
    if (!speech.available) {
      runCatching { fallback.launch(SpeechInput.fallbackIntent(voicePolish)) }
        .onFailure { scope.launch { snackbar.showSnackbar(unavailable) } }
      return
    }
    listening = true
    speech.start(voicePolish)
  }
  val micPermission = stringResource(R.string.mic_permission)
  val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
    if (ok) startVoice() else scope.launch { snackbar.showSnackbar(micPermission) }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(list?.name ?: "") },
        navigationIcon = { IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
        actions = {
          Box {
            IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.more)) }
            DropdownMenu(menu, { menu = false }) {
              DropdownMenuItem({ Text(stringResource(R.string.clear_checked)) }, { menu = false; scope.launch { repo.dao.deleteChecked(listId) } })
              DropdownMenuItem({ Text(stringResource(R.string.uncheck_all)) }, { menu = false; scope.launch { repo.dao.uncheckAll(listId) } })
              DropdownMenuItem({ Text(stringResource(R.string.rename)) }, { menu = false; renaming = true })
              DropdownMenuItem({ Text(stringResource(R.string.delete)) }, { menu = false; deleting = true })
            }
          }
        },
      )
    },
    snackbarHost = { SnackbarHost(snackbar) },
    bottomBar = {
      Column(Modifier.navigationBarsPadding().imePadding()) {
        AnimatedVisibility(listening) {
          ListeningPanel(partial, level, session.flatMap { it.names }, shopping) { speech.stop() }
        }
        InputBar(
          repo = repo, shopping = shopping, voicePolish = voicePolish, listening = listening,
          onSubmit = { text -> scope.launch { pendingSnack = add(text) } },
          onMic = {
            if (listening) speech.stop()
            else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startVoice()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
          },
          onToggleLanguage = { repo.prefs.setVoicePolish(!voicePolish) },
        )
      }
    },
  ) { pad ->
    val open = items.filter { !it.checked }
    val done = items.filter { it.checked }.sortedByDescending { it.checkedAt ?: 0 }
    if (items.isEmpty() && list != null) {
      Box(Modifier.fillMaxSize().padding(pad).padding(32.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.empty_list), style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 16.dp)) {
      val row: @Composable (ItemEntity) -> Unit = { item ->
        // Under a store's header (open shopping items) rows sit further in, so the stores stand out.
        ItemRow(item, uiPolish, if (shopping) storeById else null, storeOf(item), indent = if (shopping && !item.checked) 16.dp else 0.dp,
          move = { to -> scope.launch { repo.moveToStore(item, to) } },
          toggle = {
            if (shopping && !item.checked) askStore()
            scope.launch { repo.setChecked(item, !item.checked) }
          },
          edit = { editing = item },
          delete = { scope.launch { repo.dao.deleteItems(listOf(item.id)) } })
      }
      if (shopping) {
        // The generic grocery store, the user's stores in their order, then other kinds of shop;
        // in each, the sections in shop order.
        val byStore = open.groupBy(storeOf)
        placeOrder(stores).filter { it in byStore }.forEach { sid ->
          val inStore = byStore.getValue(sid)
          stickyHeader(key = "s-$sid") { StoreHeader(sid, storeById, inStore.size) }
          val groups = inStore.groupBy { Category.of(it.category) ?: Category.OTHER }
          order.filter { it in groups }.forEach { c ->
            item(key = "h-$sid-${c.name}") { SectionHeader("${categoryEmoji(c)}  ${categoryLabel(c)}") }
            items(groups.getValue(c), key = { it.id }) { Box(Modifier.animateItem()) { row(it) } }
          }
        }
      } else {
        items(open, key = { it.id }) { Box(Modifier.animateItem()) { row(it) } }
      }
      if (done.isNotEmpty()) {
        item(key = "done") {
          Row(Modifier.fillMaxWidth().clickable { showChecked = !showChecked }.padding(16.dp, 16.dp, 16.dp, 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (shopping) R.string.in_cart else R.string.completed, done.size),
              style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Icon(if (showChecked) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
          }
        }
        if (showChecked) items(done, key = { it.id }) { Box(Modifier.animateItem()) { row(it) } }
      }
    }
  }

  editing?.let { item ->
    EditItemSheet(repo, item, shopping, dismiss = { editing = null },
      save = { updated, remember ->
        editing = null
        scope.launch { repo.saveItem(item, updated, remember, list?.kind ?: ListKind.SHOPPING) }
      },
      delete = { editing = null; scope.launch { repo.dao.deleteItems(listOf(item.id)) } })
  }
  if (renaming) list?.let { l ->
    NameDialog(stringResource(R.string.rename), l.name, dismiss = { renaming = false }) { n ->
      renaming = false; scope.launch { repo.dao.rename(l.id, n) }
    }
  }
  if (deleting) list?.let { l ->
    AlertDialog({ deleting = false },
      confirmButton = { TextButton({ deleting = false; back(); scope.launch { repo.dao.delete(l.id) } }) { Text(stringResource(R.string.delete)) } },
      dismissButton = { TextButton({ deleting = false }) { Text(stringResource(R.string.cancel)) } },
      text = { Text(stringResource(R.string.delete_list_q, l.name)) })
  }
}

@Composable
private fun StoreHeader(id: Long, stores: Map<Long, StoreEntity>, count: Int) {
  Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
    Row(Modifier.padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
      PlaceLogo(id, stores, 28.dp)
      Spacer(Modifier.width(12.dp))
      Text(placeName(id, stores), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold)
      Text("$count", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun SectionHeader(text: String) {
  Text(text, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(32.dp, 14.dp, 16.dp, 4.dp),
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemRow(
  item: ItemEntity, polish: Boolean,
  /** Stores it can be moved to, by holding it; null on to-do lists. */
  stores: Map<Long, StoreEntity>?, place: Long, indent: Dp, move: (Long) -> Unit,
  toggle: () -> Unit, edit: () -> Unit, delete: () -> Unit,
) {
  val state = rememberSwipeToDismissBoxState()
  var moving by remember { mutableStateOf(false) }
  val haptics = LocalHapticFeedback.current
  SwipeToDismissBox(state,
    backgroundContent = {
      Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp),
        contentAlignment = if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd) {
        Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onErrorContainer)
      }
    },
    onDismiss = { delete() },
  ) {
    Box {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
      .combinedClickable(onClick = edit, onLongClick = if (stores == null) null else ({
        haptics.performHapticFeedback(HapticFeedbackType.LongPress); moving = true }))
      .padding(start = 4.dp + indent, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
      Checkbox(item.checked, { toggle() })
      Text(item.name, Modifier.weight(1f).padding(vertical = 12.dp), style = MaterialTheme.typography.bodyLarge,
        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
        color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
      val amount = amountText(item.quantity, item.unit, polish)
      if (amount.isNotEmpty()) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
          Text(amount, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelLarge)
        }
      }
    }
    if (stores != null) DropdownMenu(moving, { moving = false }, offset = DpOffset(48.dp, 0.dp)) {
      Text(stringResource(R.string.move_to), Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
      placeOrder(stores.values.toList()).filter { it != place }.forEach { id ->
        DropdownMenuItem({ Text(placeName(id, stores)) }, { moving = false; move(id) },
          leadingIcon = { PlaceLogo(id, stores, 24.dp) })
      }
    }
    }
  }
}

@Composable
private fun ListeningPanel(partial: String, level: Float, added: List<String>, shopping: Boolean, done: () -> Unit) {
  val pulse by animateFloatAsState(1f + (level.coerceIn(0f, 10f) / 25f), label = "pulse")
  Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).scale(pulse).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
          Icon(Icons.Default.Mic, null, tint = MaterialTheme.colorScheme.onPrimary)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
          Text(stringResource(R.string.listening), style = MaterialTheme.typography.titleMedium)
          Text(partial.ifEmpty { stringResource(if (shopping) R.string.listening_hint_shopping else R.string.listening_hint_todo) },
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(done) { Text(stringResource(R.string.done)) }
      }
      if (added.isNotEmpty()) {
        LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(added) { AssistChip({}, { Text(it) }) }
        }
      }
    }
  }
}

@Composable
private fun InputBar(
  repo: Repository, shopping: Boolean, voicePolish: Boolean, listening: Boolean,
  onSubmit: (String) -> Unit, onMic: () -> Unit, onToggleLanguage: () -> Unit,
) {
  var text by rememberSaveable { mutableStateOf("") }
  var suggestions by remember { mutableStateOf(emptyList<ProductEntity>()) }
  LaunchedEffect(text, shopping) {
    // Suggest products used before for the last thing being typed ("mleko, ja" → jajka).
    val last = productKey(text.substringAfterLast(',').trim())
    suggestions = if (shopping && last.length >= 2) repo.dao.suggest(last).filter { it.key != last } else emptyList()
  }
  fun submit() { if (text.isNotBlank()) { onSubmit(text); text = "" } }

  Surface(tonalElevation = 2.dp) {
    Column {
      if (suggestions.isNotEmpty()) {
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(suggestions, key = { it.key }) { p ->
            SuggestionChip({
              val head = text.substringBeforeLast(',', "").trim()
              onSubmit(if (head.isEmpty()) p.name else "$head, ${p.name}")
              text = ""
            }, { Text(p.name) })
          }
        }
      }
      Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(text, { text = it }, Modifier.weight(1f),
          placeholder = { Text(stringResource(if (shopping) R.string.hint_shopping else R.string.hint_todo)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { submit() }),
          trailingIcon = if (text.isNotBlank()) {
            { IconButton(::submit) { Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.add)) } }
          } else null,
        )
        Spacer(Modifier.width(6.dp))
        TextButton(onToggleLanguage, contentPadding = PaddingValues(horizontal = 6.dp)) {
          Text(if (voicePolish) "PL" else "EN", fontWeight = FontWeight.Bold)
        }
        FilledIconButton(onMic, Modifier.size(52.dp),
          colors = if (listening) IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.error) else IconButtonDefaults.filledIconButtonColors()) {
          Icon(Icons.Default.Mic, stringResource(R.string.speak))
        }
      }
    }
  }
}
