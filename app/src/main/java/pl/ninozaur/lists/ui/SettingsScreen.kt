package pl.ninozaur.lists.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.filled.Close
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
  val polish by repo.prefs.voicePolish.collectAsState()
  val learned by repo.dao.learnedFlow().collectAsState(initial = emptyList())
  val aliases by repo.dao.aliasesFlow().collectAsState(initial = emptyList())
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val activity = context as? android.app.Activity
  var appLanguage by remember { mutableStateOf(AppLanguage.get(context)) }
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
        val options = listOf(null to stringResource(R.string.phone_language), "pl" to stringResource(R.string.polish), "en" to stringResource(R.string.english))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
          options.forEachIndexed { i, (lang, label) ->
            SegmentedButton(appLanguage == lang, {
              appLanguage = lang
              // Speak in the language the app is in; PL/EN by the mic still switches it.
              repo.prefs.setVoicePolish((lang ?: java.util.Locale.getDefault().language) == "pl")
              AppLanguage.set(context, lang, activity)
            }, SegmentedButtonDefaults.itemShape(i, options.size)) { Text(label, maxLines = 1) }
          }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.voice_language), style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
          SegmentedButton(polish, { repo.prefs.setVoicePolish(true) }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.polish)) }
          SegmentedButton(!polish, { repo.prefs.setVoicePolish(false) }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.english)) }
        }
        Spacer(Modifier.height(16.dp))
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
}
