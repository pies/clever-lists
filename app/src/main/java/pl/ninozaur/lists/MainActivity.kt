package pl.ninozaur.lists

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import pl.ninozaur.lists.ui.HomeScreen
import pl.ninozaur.lists.ui.ListScreen
import pl.ninozaur.lists.ui.SettingsScreen
import pl.ninozaur.lists.ui.ListsTheme

/** Screens: home (all lists), one list, settings. [HOME] and [SETTINGS] are negative list ids. */
private const val HOME = 0L
private const val SETTINGS = -1L

class MainActivity : ComponentActivity() {
  companion object {
    /** Opens this list (from a store notification). */
    const val EXTRA_LIST = "listId"
  }

  /** A list to open, from the intent that started or reached the activity. */
  private var opened by mutableLongStateOf(0L)

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    opened = intent.getLongExtra(EXTRA_LIST, 0L)
  }

  override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val repo = (application as App).repo
    if (savedInstanceState == null) opened = intent.getLongExtra(EXTRA_LIST, 0L)
    setContent {
      ListsTheme {
        var screen by rememberSaveable { mutableLongStateOf(HOME) }
        LaunchedEffect(opened) { if (opened > 0) { screen = opened; opened = 0L } }
        BackHandler(screen != HOME) { screen = HOME }
        AnimatedContent(screen, label = "screen") { s ->
          when (s) {
            HOME -> HomeScreen(repo, open = { screen = it }, settings = { screen = SETTINGS })
            SETTINGS -> SettingsScreen(repo, back = { screen = HOME })
            else -> ListScreen(repo, s, back = { screen = HOME })
          }
        }
      }
    }
  }
}
