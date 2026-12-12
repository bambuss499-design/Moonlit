package com.moonlit.dreams.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Thin wrapper over Android's platform SpeechRecognizer.
 *
 * On devices with on-device recognition (Android 12+ with a supported locale)
 * audio is transcribed locally; otherwise the system service may use the
 * device's speech provider. The app itself never uploads audio: it only receives
 * the transcript the OS hands back, and only after the user taps the mic.
 */
class DictationController(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null

    val available: Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        if (!available) {
            onError("Speech recognition is not available on this device.")
            return
        }
        stop()
        val conversation = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = conversation
        conversation.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = onListeningChanged(false)
            override fun onError(error: Int) {
                onListeningChanged(false)
                onError(
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try again a little slower."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't hear anything. Tap the mic to retry."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission is needed for dictation."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "The speech service is offline right now. You can keep typing."
                        else -> "Speech recognition stopped (code $error)."
                    },
                )
            }

            override fun onResults(results: Bundle?) {
                onListeningChanged(false)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) onResult(text)
            }

            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        val languageTag = java.util.Locale.getDefault().toLanguageTag()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        runCatching { conversation.startListening(intent) }
            .onFailure { onError("Could not start dictation on this device.") }
    }

    fun stop() {
        recognizer?.let {
            runCatching { it.stopListening() }
            runCatching { it.destroy() }
        }
        recognizer = null
        onListeningChanged(false)
    }
}

@Composable
fun rememberDictation(onResult: (String) -> Unit): DictationState {
    val context = LocalContext.current
    val resultHandler by rememberUpdatedState(onResult)
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val controller = remember {
        DictationController(
            context = context,
            onResult = { resultHandler(it) },
            onError = { error = it },
            onListeningChanged = { listening = it },
        )
    }
    return object : DictationState {
        override val available: Boolean get() = controller.available
        override val isListening: Boolean get() = listening
        override val error: String? get() = error
        override fun start() {
            error = null
            controller.start()
        }
        override fun stop() = controller.stop()
        override fun clearError() {
            error = null
        }
    }
}

interface DictationState {
    val available: Boolean
    val isListening: Boolean
    val error: String?
    fun start()
    fun stop()
    fun clearError()
}
