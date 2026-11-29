package pl.ninozaur.lists.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Close
import kotlinx.coroutines.launch
import pl.ninozaur.lists.smart.Category
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
  Scaffold(topBar = {
    TopAppBar(title = { Text(stringResource(R.string.settings)) },
      navigationIcon = { IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
  }) { pad ->
    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp)) {
      item {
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
      itemsIndexed(order, key = { _, c -> c.name }) { i, c ->
        Row(Modifier.fillMaxWidth().animateItem(), verticalAlignment = Alignment.CenterVertically) {
          Text("${categoryEmoji(c)}  ${categoryLabel(c)}", Modifier.weight(1f))
          IconButton({ repo.prefs.setCategoryOrder(order.toMutableList().apply { add(i - 1, removeAt(i)) }) }, enabled = i > 0) {
            Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.move_up))
          }
          IconButton({ repo.prefs.setCategoryOrder(order.toMutableList().apply { add(i + 1, removeAt(i)) }) }, enabled = i < order.lastIndex) {
            Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.move_down))
          }
        }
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
