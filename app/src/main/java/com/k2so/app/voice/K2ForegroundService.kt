package com.k2so.app.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.k2so.app.R
import com.k2so.app.net.ChatClient
import kotlinx.coroutines.*
import java.util.Locale

class K2ForegroundService : Service(), TextToSpeech.OnInitListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var tts: TextToSpeech
    private var speech: SpeechRecognizer? = null
    private var listening = false
    private var activated = false
    private var awaitingUserQuery = false
    private var userQueryBuffer = StringBuilder()

    private val wakePhrases = listOf("k2so activate", "k2 activate")
    private val sleepPhrases = listOf("k2so sleep", "k2 sleep")

    private val CHANNEL_ID = "k2so_listen_channel"
    private val NOTIF_ID = 42

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification("Listening for 'K2SO Activate'"))
        tts = TextToSpeech(this, this)
        startListening()
    }

    override fun onDestroy() {
        speech?.destroy()
        tts.shutdown()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val mgr = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "K2SO Listening", NotificationManager.IMPORTANCE_LOW)
            mgr.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("K2SO")
            .setContentText(text)
            .setOngoing(true)
            .build()
    }

    private fun startListening() {
        if (listening) return
        listening = true
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf()
            return
        }

        speech = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    // Restart quick on any error to maintain "always on"
                    restartListening(200L)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.lowercase(Locale.getDefault())
                        ?: return

                    handleHeardText(text, partial = true)
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.lowercase(Locale.getDefault())
                    if (text != null) handleHeardText(text, partial = false)
                    restartListening(150L)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = RecognizerIntent.getVoiceDetailsIntent(this) ?: Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.UK)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speech?.startListening(intent)
        updateNotif()
    }

    private fun restartListening(delayMs: Long) {
        listening = false
        scope.launch {
            delay(delayMs)
            try {
                speech?.cancel()
                startListening()
            } catch (_: Exception) { startListening() }
        }
    }

    private fun handleHeardText(text: String, partial: Boolean) {
        val trimmed = text.trim()
        if (!activated) {
            if (wakePhrases.any { trimmed.contains(it) }) {
                activated = true
                awaitingUserQuery = true
                userQueryBuffer.clear()
                speak("Activated. How may I assist you?")
                updateNotif("Activated. Awaiting your request.")
            }
            return
        }

        // Activated state
        if (sleepPhrases.any { trimmed.contains(it) }) {
            activated = false
            awaitingUserQuery = false
            userQueryBuffer.clear()
            speak("Going to sleep.")
            updateNotif("Sleeping. Say 'K2SO Activate' to wake.")
            return
        }

        if (awaitingUserQuery) {
            // Build the utterance; on final results, ship it
            if (partial) {
                userQueryBuffer.clear()
                userQueryBuffer.append(trimmed)
            } else {
                val finalQuery = trimmed.ifBlank { userQueryBuffer.toString() }
                if (finalQuery.isNotBlank()) {
                    awaitingUserQuery = false
                    processQuery(finalQuery)
                }
            }
        }
    }

    private fun processQuery(query: String) {
        scope.launch {
            try {
                updateNotif("Thinking...")
                val reply = ChatClient.api.chat(ChatClient.ChatRequest(message = query)).reply
                // Voice styling: slight robot feel
                speak(reply)
                // After responding, go back to await next utterance without requiring wake again
                awaitingUserQuery = true
                updateNotif("Activated. Awaiting your next request.")
            } catch (e: Exception) {
                speak("I encountered a problem reaching the server.")
                awaitingUserQuery = true
                updateNotif("Network error. Still activated.")
            }
        }
    }

    private fun speak(text: String) {
        // Prefix with a very short pause to avoid clipping
        tts.speak(" ", TextToSpeech.QUEUE_FLUSH, null, "k2_pause")
        tts.speak(text, TextToSpeech.QUEUE_ADD, null, "k2_talk")
    }

    private fun updateNotif(text: String = "Listening for 'K2SO Activate'") {
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.UK
            tts.setPitch(0.85f)      // slightly lower pitch
            tts.setSpeechRate(0.92f) // slightly slower cadence
            speak("K two S O online.")
        }
    }
}