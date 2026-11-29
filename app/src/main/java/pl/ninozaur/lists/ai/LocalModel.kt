package pl.ninozaur.lists.ai

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Gemma 4 E2B, run on the phone with LiteRT-LM: downloaded once (2.6 GB), loaded when first
 * needed, and unloaded after a few idle minutes to give the memory back.
 */
class LocalModel(private val context: Context, private val scope: CoroutineScope) {
  sealed interface State {
    data object Missing : State
    data class Downloading(val done: Long, val total: Long) : State
    data object Ready : State
    data class Failed(val message: String) : State
  }

  private val dir = context.getExternalFilesDir("models")!!
  val file = File(dir, FILE)
  private val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
  private val _state = MutableStateFlow<State>(if (file.exists()) State.Ready else State.Missing)
  val state: StateFlow<State> = _state
  private val _enabled = MutableStateFlow(prefs.getBoolean("aiEnabled", true))
  val enabled: StateFlow<Boolean> = _enabled
  /** What the AI is doing right now, for a small indicator: 0 = idle. */
  val busy = MutableStateFlow(0)

  private val mutex = Mutex()
  private var engine: Engine? = null
  private var idleClose: Job? = null

  val usable get() = _enabled.value && _state.value == State.Ready

  init {
    prefs.getLong("aiDownloadId", -1).takeIf { it >= 0 }?.let { watch(it) }
  }

  fun setEnabled(on: Boolean) {
    prefs.edit { putBoolean("aiEnabled", on) }
    _enabled.value = on
    if (!on) scope.launch { mutex.withLock { unload() } }
  }

  /** Starts (or resumes watching) the download, Wi-Fi only. */
  fun download() {
    if (_state.value is State.Downloading || file.exists()) return
    val part = File(dir, "$FILE.part").also { it.delete() }
    val request = DownloadManager.Request(Uri.parse(URL))
      .setTitle("Clever Lists: Gemma 4")
      .setDestinationUri(Uri.fromFile(part))
      .setAllowedOverMetered(false)
      .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
    val id = context.getSystemService(DownloadManager::class.java).enqueue(request)
    prefs.edit { putLong("aiDownloadId", id) }
    watch(id)
  }

  private fun watch(id: Long) {
    _state.value = State.Downloading(0, SIZE)
    scope.launch(Dispatchers.IO) {
      val dm = context.getSystemService(DownloadManager::class.java)
      while (isActive) {
        val c = dm.query(DownloadManager.Query().setFilterById(id))
        if (!c.moveToFirst()) { c.close(); _state.value = State.Missing; break }
        val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
        val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)).takeIf { it > 0 } ?: SIZE
        c.close()
        when (status) {
          DownloadManager.STATUS_SUCCESSFUL -> {
            val part = File(dir, "$FILE.part")
            _state.value = if (part.length() == SIZE && part.renameTo(file)) State.Ready
              else State.Failed("Download incomplete").also { part.delete() }
            break
          }
          DownloadManager.STATUS_FAILED -> { _state.value = State.Failed("Download failed"); break }
          else -> _state.value = State.Downloading(done, total)
        }
        delay(1000)
      }
      prefs.edit { remove("aiDownloadId") }
    }
  }

  fun cancelDownload() {
    val id = prefs.getLong("aiDownloadId", -1)
    if (id >= 0) context.getSystemService(DownloadManager::class.java).remove(id)
    prefs.edit { remove("aiDownloadId") }
    File(dir, "$FILE.part").delete()
    _state.value = State.Missing
  }

  fun delete() {
    scope.launch {
      mutex.withLock { unload(); file.delete() }
      _state.value = State.Missing
    }
  }

  /** Runs [block] with the model loaded; one request at a time. */
  suspend fun <T> use(block: (Engine) -> T): T = withContext(Dispatchers.IO) {
    mutex.withLock {
      idleClose?.cancel()
      val e = engine ?: load().also { engine = it }
      try { block(e) } finally {
        idleClose = scope.launch { delay(IDLE_MS); mutex.withLock { unload() } }
      }
    }
  }

  private fun load(): Engine {
    Engine.setNativeMinLogSeverity(LogSeverity.ERROR)
    val t0 = System.currentTimeMillis()
    // The GPU is much faster when the phone offers it; otherwise the CPU.
    for (backend in listOf(Backend.GPU(), Backend.CPU())) {
      try {
        val e = Engine(EngineConfig(modelPath = file.path, backend = backend, cacheDir = context.cacheDir.path))
        e.initialize()
        Log.i(TAG, "Loaded on ${backend.name} in ${System.currentTimeMillis() - t0} ms")
        return e
      } catch (t: Throwable) {
        Log.w(TAG, "Couldn't load on ${backend.name}: $t")
      }
    }
    error("The model couldn't be loaded")
  }

  private fun unload() {
    engine?.close()
    engine = null
  }

  companion object {
    const val TAG = "CleverAI"
    const val FILE = "gemma-4-E2B-it.litertlm"
    const val SIZE = 2_588_147_712L
    const val URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/$FILE"
    private const val IDLE_MS = 3 * 60_000L
  }
}
