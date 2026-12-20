package com.loki.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var recognizer: SpeechRecognizer
    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView
    private lateinit var helmet: ImageView

    private val appMap = mapOf(
        "instagram" to "com.instagram.android",
        "whatsapp" to "com.whatsapp",
        "youtube" to "com.google.android.youtube",
        "chrome" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm"
    )

    private val openLines = listOf(
        "Behold. I have opened it. You are welcome.",
        "Done. Such a small task for a god.",
        "Opening it now. Try not to waste your time there.",
        "As you wish, mortal. I am burdened with glorious purpose."
    )
    private val failLines = listOf(
        "That app is not installed. Even gods cannot open what does not exist.",
        "I could not find it. Perhaps you imagined it."
    )
    private val confusedLines = listOf(
        "I did not understand. Speak clearly. I am not a mind reader. Mostly.",
        "Hmm. That made no sense. Try again, mortal."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        helmet = findViewById(R.id.helmet)

        tts = TextToSpeech(this, this)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), 1
            )
        }

        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                stopPulse()
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull() ?: return
                statusText.text = "You said: $text"
                handleCommand(text.lowercase())
            }
            override fun onError(error: Int) {
                stopPulse()
                say(confusedLines.random())
            }
            override fun onReadyForSpeech(params: Bundle?) {
                statusText.text = "I am listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        helmet.setOnClickListener {
            startPulse()
            startListening()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.UK
            tts.setPitch(0.7f)
            tts.setSpeechRate(0.95f)
            say("I am Loki. Of Asgard. What do you desire?")
        }
    }

    private fun say(line: String) {
        statusText.text = line
        tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "loki")
    }

    private fun startPulse() {
        val anim = AlphaAnimation(1f, 0.4f).apply {
            duration = 500
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }
        helmet.startAnimation(anim)
    }

    private fun stopPulse() {
        helmet.clearAnimation()
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        }
        recognizer.startListening(intent)
    }

    private fun handleCommand(command: String) {
        if (command.contains("open")) {
            for ((name, pkg) in appMap) {
                if (command.contains(name)) {
                    openApp(pkg)
                    return
                }
            }
        }
        if (command.contains("call")) {
            val number = command.filter { it.isDigit() }
            if (number.isNotEmpty()) {
                say("Dialing. Do not say anything foolish.")
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                return
            }
        }
        if (command.contains("search")) {
            val q = command.substringAfter("search").trim()
            say("Searching for $q. The mortals do love their questions.")
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))
            )
            return
        }
        if (command.contains("alarm")) {
            val nums = Regex("\\d+").findAll(command).map { it.value.toInt() }.toList()
            if (nums.isNotEmpty()) {
                val hour = nums[0]
                val minute = if (nums.size > 1) nums[1] else 0
                val i = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, minute)
                }
                say("An alarm. Because you cannot wake yourself. Pathetic.")
                startActivity(i)
                return
            }
        }
        say(confusedLines.random())
    }

    private fun openApp(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            say(openLines.random())
            startActivity(launchIntent)
        } else {
            say(failLines.random())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        recognizer.destroy()
        tts.shutdown()
    }
}
