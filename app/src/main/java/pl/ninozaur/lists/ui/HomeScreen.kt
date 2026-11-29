package pl.ninozaur.lists.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.ninozaur.lists.R
import pl.ninozaur.lists.data.ListEntity
import pl.ninozaur.lists.data.ListKind
import pl.ninozaur.lists.data.Repository

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(repo: Repository, open: (Long) -> Unit, settings: () -> Unit) {
  val lists by repo.dao.summaries().collectAsState(initial = null)
  val scope = rememberCoroutineScope()
  var creating by remember { mutableStateOf(false) }
  var menuFor by remember { mutableStateOf<ListEntity?>(null) }
  var renaming by remember { mutableStateOf<ListEntity?>(null) }
  var deleting by remember { mutableStateOf<ListEntity?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            AppLogo(Modifier.size(40.dp))
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.app_name))
          }
        },
        actions = { IconButton(settings) { Icon(Icons.Default.Settings, stringResource(R.string.settings)) } },
      )
    },
    floatingActionButton = {
      FloatingActionButton({ creating = true }) { Icon(Icons.Default.Add, stringResource(R.string.new_list)) }
    },
  ) { pad ->
    if (lists?.isEmpty() == true) {
      Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.empty_lists), style = MaterialTheme.typography.bodyLarge)
      }
    }
    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(lists.orEmpty(), key = { it.list.id }) { s ->
        Box {
          ElevatedCard(Modifier.fillMaxWidth().combinedClickable(onClick = { open(s.list.id) }, onLongClick = { menuFor = s.list })) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(if (s.list.kind == ListKind.SHOPPING) Icons.Default.ShoppingCart else Icons.Default.Checklist,
                null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(16.dp))
              Column(Modifier.weight(1f)) {
                Text(s.list.name, style = MaterialTheme.typography.titleMedium)
                if (s.total > 0) Text(stringResource(R.string.n_of_m, s.done, s.total), style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (s.done > 0) LinearProgressIndicator({ s.done.toFloat() / s.total }, Modifier.fillMaxWidth().padding(top = 6.dp))
              }
            }
          }
          DropdownMenu(menuFor?.id == s.list.id, { menuFor = null }) {
            DropdownMenuItem({ Text(stringResource(R.string.rename)) }, { renaming = s.list; menuFor = null })
            DropdownMenuItem({ Text(stringResource(R.string.delete)) }, { deleting = s.list; menuFor = null })
          }
        }
      }
    }
  }

  if (creating) NewListDialog(dismiss = { creating = false }) { name, kind ->
    creating = false
    scope.launch { open(repo.createList(name, kind)) }
  }
  renaming?.let { l ->
    NameDialog(stringResource(R.string.rename), l.name, dismiss = { renaming = null }) { n ->
      renaming = null; scope.launch { repo.dao.rename(l.id, n) }
    }
  }
  deleting?.let { l ->
    AlertDialog({ deleting = null },
      confirmButton = { TextButton({ deleting = null; scope.launch { repo.dao.delete(l.id) } }) { Text(stringResource(R.string.delete)) } },
      dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.cancel)) } },
      text = { Text(stringResource(R.string.delete_list_q, l.name)) })
  }
}

/** The launcher icon, drawn from its layers: the visible middle of the 108dp canvas fills [modifier]. */
@Composable
fun AppLogo(modifier: Modifier) {
  BoxWithConstraints(modifier.clip(RoundedCornerShape(28)), contentAlignment = Alignment.Center) {
    val full = maxWidth * 108f / 72f
    Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.requiredSize(full))
    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(full))
  }
}

@Composable
fun NewListDialog(dismiss: () -> Unit, create: (String, ListKind) -> Unit) {
  var kind by remember { mutableStateOf(ListKind.SHOPPING) }
  val defaults = mapOf(ListKind.SHOPPING to stringResource(R.string.default_shopping_name), ListKind.TODO to stringResource(R.string.default_todo_name))
  var name by remember { mutableStateOf("") }
  AlertDialog(dismiss,
    title = { Text(stringResource(R.string.new_list)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
          ListKind.entries.forEachIndexed { i, k ->
            SegmentedButton(kind == k, { kind = k }, SegmentedButtonDefaults.itemShape(i, ListKind.entries.size)) {
              Text(stringResource(if (k == ListKind.SHOPPING) R.string.shopping_list else R.string.todo_list))
            }
          }
        }
        OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.list_name)) },
          placeholder = { Text(defaults.getValue(kind)) }, singleLine = true)
      }
    },
    confirmButton = { TextButton({ create(name.trim().ifEmpty { defaults.getValue(kind) }, kind) }) { Text(stringResource(R.string.create)) } },
    dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
fun NameDialog(title: String, initial: String, dismiss: () -> Unit, save: (String) -> Unit) {
  var name by remember { mutableStateOf(initial) }
  AlertDialog(dismiss,
    title = { Text(title) },
    text = { OutlinedTextField(name, { name = it }, singleLine = true) },
    confirmButton = { TextButton({ if (name.isNotBlank()) save(name.trim()) }) { Text(stringResource(R.string.save)) } },
    dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel)) } },
  )
}
