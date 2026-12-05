package pl.ninozaur.lists.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

/**
 * Listens until stopped: every phrase is handed over as soon as it's recognised and listening
 * starts again, so a whole shopping list can be said with pauses. A silent round after
 * something was said ends it (two before anything was said). One recognizer serves the whole session. Uses the phone's speech service (Google's, which knows Polish and English).
 */
class SpeechInput(private val context: Context, private val events: Events) {
  interface Events {
    fun onPartial(text: String)
    fun onPhrase(text: String)
    fun onLevel(rmsDb: Float)
    /** Listening ended. [error] is a [SpeechRecognizer] error code, or null when it ended normally. */
    fun onEnd(error: Int?)
  }

  private val main = Handler(Looper.getMainLooper())
  private var recognizer: SpeechRecognizer? = null
  private var language = "pl-PL"
  private var active = false
  private var stopping = false
  private var silentRounds = 0
  private var heardSomething = false
  private var retries = 0
  /** A round is one startListening; callbacks outside a round are leftovers and ignored. */
  private var round = 0
  private var roundOpen = false

  val available get() = SpeechRecognizer.isRecognitionAvailable(context)

  fun start(polish: Boolean) {
    language = if (polish) "pl-PL" else englishTag()
    active = true
    stopping = false
    silentRounds = 0
    heardSomething = false
    retries = 0
    listen()
  }

  /** Stops listening; what was being said is still recognised and delivered. */
  fun stop() {
    if (!active) return
    stopping = true
    if (roundOpen) recognizer?.stopListening() else finish(null)
    // If the service never answers, end anyway.
    main.postDelayed({ if (active && stopping) finish(null) }, 3000)
  }

  fun cancel() {
    active = false
    roundOpen = false
    recognizer?.destroy()
    recognizer = null
  }

  /** Silent rounds before it stops: one once something was said (you've finished), two before
   *  (time to think of the first thing). */
  private fun silenceAllowed() = if (heardSomething) 1 else 2

  /** Starts a round, on the same recognizer as the last one unless [fresh]. */
  private fun listen(fresh: Boolean = false) {
    if (!active) return
    if (fresh) { recognizer?.destroy(); recognizer = null }
    val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
      it.setRecognitionListener(listener)
      recognizer = it
    }
    round++
    roundOpen = true
    r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
      putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
      // Lists are said slowly, with pauses to think.
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
    })
  }

  private fun finish(error: Int?) {
    if (!active) return
    active = false
    roundOpen = false
    recognizer?.destroy()
    recognizer = null
    events.onEnd(error)
  }

  private val listener = object : RecognitionListener {
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) { if (roundOpen) events.onLevel(rmsdB) }
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    override fun onPartialResults(partialResults: Bundle?) {
      if (!roundOpen) return
      partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
        ?.takeIf { it.isNotBlank() }?.let(events::onPartial)
    }

    override fun onResults(results: Bundle?) {
      if (!active || !roundOpen) return
      roundOpen = false
      retries = 0
      val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
      if (!text.isNullOrBlank()) { silentRounds = 0; heardSomething = true; events.onPhrase(text) } else silentRounds++
      if (!stopping && silentRounds < silenceAllowed()) listen() else finish(null)
    }

    override fun onError(error: Int) {
      Log.i(TAG, "error $error in round $round (open=$roundOpen, stopping=$stopping, active=$active)")
      if (!active || !roundOpen) return
      roundOpen = false
      when {
        stopping -> finish(null)
        error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
          silentRounds++
          if (silentRounds < silenceAllowed()) listen() else finish(null)
        }
        isLanguageMissing(error) -> finish(error)
        error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> finish(error)
        // Busy, client, server, network: try again a couple of times on a new recognizer.
        retries < 2 -> { retries++; main.postDelayed({ listen(fresh = true) }, 400) }
        else -> finish(error)
      }
    }
  }

  companion object {
    private const val TAG = "CleverVoice"

    /** The phone's speech service lacks the language; the system's own speech screen may have it. */
    fun isLanguageMissing(error: Int) = error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
      error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE

    fun fallbackIntent(polish: Boolean) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      val lang = if (polish) "pl-PL" else englishTag()
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang)
    }
  }
}

/** English as spoken where the phone is set: en-GB, en-US, en-IE… (en-US when the phone isn't in English). */
private fun englishTag(): String = java.util.Locale.getDefault().let { if (it.language == "en" && it.country.isNotEmpty()) "en-${it.country}" else "en-US" }
