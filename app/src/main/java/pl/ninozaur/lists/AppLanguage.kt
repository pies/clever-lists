package pl.ninozaur.lists

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's own language: null follows the phone, or "pl" / "en". From Android 13 it's the
 * system's per-app language (also in Android Settings → Apps → Clever Lists → Language);
 * before that it's kept in the app's settings and applied to each screen.
 */
object AppLanguage {
  private const val KEY = "appLanguage"

  fun get(context: Context): String? =
    if (Build.VERSION.SDK_INT >= 33) {
      context.getSystemService(LocaleManager::class.java).applicationLocales.takeIf { !it.isEmpty }?.get(0)?.language
    } else context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getString(KEY, null)

  /** Sets the language; screens are re-created in it (by the system, or by [activity]). */
  fun set(context: Context, language: String?, activity: android.app.Activity?) {
    if (Build.VERSION.SDK_INT >= 33) {
      context.getSystemService(LocaleManager::class.java).applicationLocales =
        if (language == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(language)
    } else {
      context.getSharedPreferences("prefs", Context.MODE_PRIVATE).edit().putString(KEY, language).apply()
      activity?.recreate()
    }
  }

  /** The language in use: the app's own, or the phone's. */
  fun effective(context: Context): String = get(context) ?: Locale.getDefault().language

  /** Before Android 13: the context a screen starts with, in the chosen language. */
  fun wrap(base: Context): Context {
    if (Build.VERSION.SDK_INT >= 33) return base
    val lang = get(base) ?: return base
    val config = Configuration(base.resources.configuration).apply { setLocale(Locale(lang)) }
    return base.createConfigurationContext(config)
  }
}
