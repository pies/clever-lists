package pl.ninozaur.lists.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Listens until stopped: every phrase is handed over as soon as it's recognised and listening
 * starts again, so a whole shopping list can be said with pauses. Two silent rounds in a row
 * end it. Uses the phone's speech service (Google's, which knows Polish and English).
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

  val available get() = SpeechRecognizer.isRecognitionAvailable(context)

  fun start(polish: Boolean) {
    language = if (polish) "pl-PL" else "en-US"
    active = true
    stopping = false
    silentRounds = 0
    listen()
  }

  /** Stops listening; what was being said is still recognised and delivered. */
  fun stop() {
    if (!active) return
    stopping = true
    recognizer?.stopListening()
    // If the service never answers, end anyway.
    main.postDelayed({ if (active && stopping) finish(null) }, 3000)
  }

  fun cancel() {
    active = false
    recognizer?.destroy()
    recognizer = null
  }

  private fun listen() {
    recognizer?.destroy()
    recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
      setRecognitionListener(listener)
      startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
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
  }

  private fun finish(error: Int?) {
    if (!active) return
    active = false
    recognizer?.destroy()
    recognizer = null
    events.onEnd(error)
  }

  private val listener = object : RecognitionListener {
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) = events.onLevel(rmsdB)
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    override fun onPartialResults(partialResults: Bundle?) {
      partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
        ?.takeIf { it.isNotBlank() }?.let(events::onPartial)
    }

    override fun onResults(results: Bundle?) {
      val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
      if (!text.isNullOrBlank()) { silentRounds = 0; events.onPhrase(text) } else silentRounds++
      if (active && !stopping && silentRounds < 2) listen() else finish(null)
    }

    override fun onError(error: Int) {
      if (!active) return
      when {
        stopping -> finish(null)
        error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
          silentRounds++
          if (silentRounds < 2) listen() else finish(null)
        }
        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> main.postDelayed({ if (active) listen() }, 300)
        else -> finish(error)
      }
    }
  }

  companion object {
    /** Errors after which the system's own speech screen may still work. */
    fun shouldFallBack(error: Int) = error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
      error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE || error == SpeechRecognizer.ERROR_SERVER ||
      error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED || error == SpeechRecognizer.ERROR_CLIENT

    fun fallbackIntent(polish: Boolean) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      val lang = if (polish) "pl-PL" else "en-US"
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang)
    }
  }
}
