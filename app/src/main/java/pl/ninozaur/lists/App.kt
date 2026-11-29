package pl.ninozaur.lists

import android.app.Application
import android.content.res.Configuration
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pl.ninozaur.lists.data.ListKind
import pl.ninozaur.lists.data.Repository
import pl.ninozaur.lists.smart.Dictionary

class App : Application() {
  lateinit var repo: Repository
  val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  override fun onCreate() {
    super.onCreate()
    Dictionary.source = {
      assets.open("products.txt").bufferedReader().readText() to assets.open("brands.txt").bufferedReader().readText()
    }
    repo = Repository(this)
    if (!languageChosen()) firstRun(if (Locale.getDefault().language == "pl") "pl" else "en")
    scope.launch { repo.seedStores(AppLanguage.effective(this@App) == "pl") }
  }

  /** First start: the app takes the phone's language (Polish, or else English), and gets one
   *  shopping and one to-do list named in it. Settings can change the language later. */
  private fun firstRun(language: String) {
    AppLanguage.set(this, language, null)
    val sp = getSharedPreferences("prefs", MODE_PRIVATE)
    sp.edit().putBoolean("languageChosen", true).apply()
    repo.prefs.setVoicePolish(language == "pl")
    if (!sp.getBoolean("seeded", false)) {
      sp.edit().putBoolean("seeded", true).apply()
      val res = createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale(language)) }).resources
      scope.launch {
        repo.createList(res.getString(R.string.default_shopping_name), ListKind.SHOPPING)
        repo.createList(res.getString(R.string.default_todo_name), ListKind.TODO)
      }
    }
  }

  /** Whether the first-start setup ran (installs from before it count). */
  private fun languageChosen(): Boolean {
    val sp = getSharedPreferences("prefs", MODE_PRIVATE)
    return sp.getBoolean("languageChosen", false) || sp.getBoolean("seeded", false)
  }
}
