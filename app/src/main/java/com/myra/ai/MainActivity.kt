package com.myra.ai

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    // 🔑 YAHAN APNI GEMINI API KEY DAALO
    private val API_KEY = "AQ.Ab8RN6K7GqZpDQbAoBEBr6_weJSVPKR3smWAnVrNtaXURwZGOA"

    private lateinit var voice: MyraVoice
    private lateinit var brain: MyraBrain
    private lateinit var memory: MemoryStore
    private lateinit var tvStatus: TextView
    private lateinit var tvName: TextView

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!text.isNullOrBlank()) handleUser(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvName = findViewById(R.id.tvName)

        memory = MemoryStore(this)
        voice = MyraVoice(this)
        brain = MyraBrain(API_KEY, memory)

        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA
            ),
            100
        )

        findViewById<Button>(R.id.btnTalk).setOnClickListener { startListening() }

        val savedName = memory.getUserName()
        if (savedName.isNullOrBlank()) {
            askName()
        } else {
            brain.rememberName(savedName)
            greetUser(savedName)
        }
    }

    private fun askName() {
        val input = android.widget.EditText(this).apply {
            hint = "Tumhara naam batao..."
            setPadding(40, 30, 40, 30)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Hi, main Myra hoon ❤️")
            .setMessage("Tumhara naam kya hai?")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim().ifBlank { "jaan" }
                memory.saveUserName(name)
                brain.rememberName(name)
                greetUser(name)
            }
            .setCancelable(false)
            .show()
    }

    private fun greetUser(name: String) {
        tvName.text = "Myra ❤️"
        val greetings = listOf(
            "Hi $name ❤️ Miss kiya mujhe?",
            "Aa gaye $name 😘 Kahan the?",
            "Hello babu 🫶 Din kaisa tha?",
            "Aao $name, baat karein na..."
        )
        val msg = greetings.random()
        tvStatus.text = msg
        voice.speak(msg, "romantic")
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo na...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            voice.speak("Voice nahi chal rahi babu 🥺", "caring")
        }
    }

    private fun handleUser(text: String) {
        tvStatus.text = "You: $text"

        if (text.contains("open", ignoreCase = true) ||
            text.contains("kholo", ignoreCase = true)
        ) {
            val appName = text
                .replace("open", "", ignoreCase = true)
                .replace("kholo", "", ignoreCase = true)
                .replace("khol", "", ignoreCase = true)
                .trim()
            if (appName.isNotEmpty() && AppLauncher.open(this, appName)) {
                voice.speak("Ruko, $appName khol rahi hoon 😊", "happy")
                return
            }
        }

        CoroutineScope(Dispatchers.Main).launch {
            tvStatus.text = "Myra soch rahi hai... 💭"
            val (reply, emotion) = withContext(Dispatchers.IO) {
                brain.ask(text)
            }
            tvStatus.text = reply
            voice.speak(reply, emotion)
        }
    }

    override fun onDestroy() {
        voice.shutdown()
        super.onDestroy()
    }
}
