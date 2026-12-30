package com.avatar1dev.remember

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

// Thin wrapper around the phone's speech recognizer.
// On Android 12+ it prefers on-device recognition and falls back to the default recognizer
// when the phone has no offline model for the language.
class VoiceHelper(
    context: Context,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onUnavailable: () -> Unit,
    private val onError: (Int) -> Unit,
    private val onState: (State) -> Unit
) {
    enum class State { LISTENING, PROCESSING, IDLE }

    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var onDevice = false
    private var wantOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    private var running = false
    private var destroyed = false

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (running) onState(State.LISTENING)
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            if (running) onState(State.PROCESSING)
        }

        override fun onError(error: Int) {
            if (!running) return
            if (onDevice && error != SpeechRecognizer.ERROR_NO_MATCH &&
                error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            ) {
                // No offline model (or offline engine failed): retry once with the default recognizer.
                wantOnDevice = false
                resetRecognizer()
                if (startWithCurrent(State.LISTENING)) return
            }
            running = false
            onState(State.IDLE)
            onError(error)
        }

        override fun onResults(results: Bundle?) {
            if (!running) return
            running = false
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty().trim()
            onState(State.IDLE)
            if (text.isEmpty()) onError(SpeechRecognizer.ERROR_NO_MATCH) else onFinal(text)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!running) return
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty().trim()
            if (text.isNotEmpty()) onPartial(text)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun onDeviceAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        return try {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
    }

    private fun ensure(): Boolean {
        if (recognizer != null) return true
        if (wantOnDevice && onDeviceAvailable()) {
            try {
                recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                onDevice = true
            } catch (_: Exception) {
                recognizer = null
            }
        }
        if (recognizer == null) {
            try {
                recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                onDevice = false
            } catch (_: Exception) {
                recognizer = null
            }
        }
        val rec = recognizer ?: return false
        rec.setRecognitionListener(listener)
        return true
    }

    private fun resetRecognizer() {
        val old = recognizer
        recognizer = null
        onDevice = false
        if (old != null) {
            try {
                old.cancel()
                old.destroy()
            } catch (_: Exception) {
            }
        }
    }

    private fun intent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        val tag = Locale.getDefault().toLanguageTag()
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
    }

    // Starts a fresh listening session. Must be called on the main thread.
    private fun startWithCurrent(initial: State): Boolean {
        if (destroyed) return false
        if (!ensure()) return false
        running = true
        onState(initial)
        return try {
            recognizer?.startListening(intent())
            true
        } catch (_: Exception) {
            running = false
            onState(State.IDLE)
            false
        }
    }

    fun start() {
        if (destroyed || running) return
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onUnavailable()
            return
        }
        if (!startWithCurrent(State.LISTENING)) onUnavailable()
    }

    fun stop() {
        if (!running) return
        running = false
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        onState(State.IDLE)
    }

    fun destroy() {
        destroyed = true
        running = false
        resetRecognizer()
    }
}
