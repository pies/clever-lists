package pl.ninozaur.lists

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pl.ninozaur.lists.data.ListKind
import pl.ninozaur.lists.data.Repository

class App : Application() {
  lateinit var repo: Repository
  val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  override fun onCreate() {
    super.onCreate()
    repo = Repository(this)
    // First start: one shopping list and one to-do list, so there's somewhere to add things.
    val sp = getSharedPreferences("prefs", MODE_PRIVATE)
    if (!sp.getBoolean("seeded", false)) {
      sp.edit().putBoolean("seeded", true).apply()
      scope.launch {
        repo.createList(getString(R.string.default_shopping_name), ListKind.SHOPPING)
        repo.createList(getString(R.string.default_todo_name), ListKind.TODO)
      }
    }
  }
}
