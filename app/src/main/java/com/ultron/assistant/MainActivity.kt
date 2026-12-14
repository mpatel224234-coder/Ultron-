package com.ultron.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private data class ProviderPreset(val label: String, val endpoint: String, val model: String)

private val providerPresets = listOf(
    ProviderPreset("OpenAI", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
    ProviderPreset("Groq", "https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile"),
    ProviderPreset("OpenRouter", "https://openrouter.ai/api/v1/chat/completions", "openai/gpt-4o-mini"),
    ProviderPreset("DeepSeek", "https://api.deepseek.com/chat/completions", "deepseek-chat"),
    ProviderPreset("Together AI", "https://api.together.xyz/v1/chat/completions", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
    ProviderPreset("Custom", "", "")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UltronApp() }
    }
}

@Composable
private fun UltronApp() {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("ultron_settings", Context.MODE_PRIVATE) }
    var endpoint by remember { mutableStateOf(preferences.getString("endpoint", providerPresets[0].endpoint) ?: providerPresets[0].endpoint) }
    var model by remember { mutableStateOf(preferences.getString("model", providerPresets[0].model) ?: providerPresets[0].model) }
    var apiKey by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf("ULTRON online. Select a provider, add its API key, then chat. Voice input and spoken replies are available.")) }
    var busy by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var providerMenu by remember { mutableStateOf(false) }
    var providerName by remember { mutableStateOf("OpenAI") }
    var status by remember { mutableStateOf("Ready") }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) { TextToSpeech(context) {} }

    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    fun beginListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            status = "Speech recognition is unavailable on this device."
            return
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status = "Listening…" }
            override fun onBeginningOfSpeech() { listening = true }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false; status = "Processing voice…" }
            override fun onError(error: Int) {
                listening = false
                status = "Voice input stopped (error $error). Try again."
                recognizer.destroy()
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) message = listOf(message, spoken).filter { it.isNotBlank() }.joinToString(" ")
                listening = false
                status = "Voice captured"
                recognizer.destroy()
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer.startListening(intent)
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginListening() else status = "Microphone permission was not granted."
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF55E6FF),
        secondary = Color(0xFFB58CFF),
        background = Color(0xFF070B14),
        surface = Color(0xFF101827),
        surfaceVariant = Color(0xFF172438),
        primaryContainer = Color(0xFF123447),
        onSurface = Color(0xFFEAF4FF)
    )) {
        Scaffold(containerColor = Color(0xFF070B14)) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101C32), Color(0xFF070B14), Color(0xFF090D18)))).padding(padding).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("ULTRON", style = MaterialTheme.typography.headlineLarge, color = Color(0xFFF0FAFF))
                        Text("PERSONAL INTELLIGENCE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF71DDF2))
                    }
                    AssistChip(onClick = {}, label = { Text(if (busy) "THINKING" else "ONLINE") })
                }
                Text(status.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(0xFF8EAFC8))
                HorizontalDivider()
                Text("AI CONNECTION", style = MaterialTheme.typography.titleSmall, color = Color(0xFF55E6FF))
                Box {
                    OutlinedButton(onClick = { providerMenu = true }) { Text("Provider: $providerName  ▾") }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        providerPresets.forEach { preset ->
                            DropdownMenuItem(text = { Text(preset.label) }, onClick = {
                                providerName = preset.label
                                if (preset.endpoint.isNotBlank()) endpoint = preset.endpoint
                                if (preset.model.isNotBlank()) model = preset.model
                                providerMenu = false
                            })
                        }
                    }
                }
                OutlinedTextField(
                    value = endpoint, onValueChange = { endpoint = it; preferences.edit().putString("endpoint", it).apply() },
                    modifier = Modifier.fillMaxWidth(), label = { Text("HTTPS chat completions URL") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = model, onValueChange = { model = it; preferences.edit().putString("model", it).apply() },
                        modifier = Modifier.weight(1f), label = { Text("Model") }, singleLine = true
                    )
                    OutlinedTextField(
                        value = apiKey, onValueChange = { apiKey = it },
                        modifier = Modifier.weight(1.4f), label = { Text("API key (session only)") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }
                Text("Your API key is not saved to disk or GitHub. Provider usage limits and charges may apply.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LIVE CONVERSATION", style = MaterialTheme.typography.titleSmall, color = Color(0xFF55E6FF))
                    TextButton(onClick = { if (!busy) messages = emptyList() }, enabled = !busy) { Text("Clear chat") }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { line ->
                        Surface(
                            color = if (line.startsWith("You:")) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(line, modifier = Modifier.fillMaxWidth().padding(12.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = message, onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Message ULTRON") }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        enabled = !busy && !listening,
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                beginListening()
                            } else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    ) { Text(if (listening) "Listening…" else "🎙 Voice") }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        enabled = messages.any { it.startsWith("ULTRON: ") },
                        onClick = {
                            val lastReply = messages.lastOrNull { it.startsWith("ULTRON: ") }?.removePrefix("ULTRON: ")
                            if (!lastReply.isNullOrBlank()) {
                                tts.language = Locale.getDefault()
                                tts.speak(lastReply, TextToSpeech.QUEUE_FLUSH, null, "ultron_reply")
                            }
                        }
                    ) { Text("🔊 Speak") }
                }
                Button(
                    enabled = !busy && message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val prompt = message.trim()
                        val url = endpoint.trim()
                        val selectedModel = model.trim()
                        val key = apiKey.trim()
                        val conversation = messages + "You: $prompt"
                        messages = conversation
                        message = ""
                        busy = true
                        status = "Connecting to $providerName…"
                        Thread {
                            val answer = try {
                                requestAssistantReply(url, selectedModel, key, conversation)
                            } catch (e: Exception) {
                                "Connection error: ${e.message ?: "Unknown error"}. Check internet, HTTPS endpoint, model and API key."
                            }
                            mainHandler.post {
                                messages = messages + "ULTRON: $answer"
                                busy = false
                                status = "Ready"
                            }
                        }.start()
                    }
                ) { Text(if (busy) "Connecting…" else "Send message") }
                Text("ULTRON CORE  •  ONLINE MODE  •  SECURE HTTPS", style = MaterialTheme.typography.labelSmall, color = Color(0xFF71DDF2))
            }
        }
    }
}

private fun requestAssistantReply(endpoint: String, model: String, apiKey: String, history: List<String>): String {
    require(endpoint.startsWith("https://")) { "Use a secure HTTPS endpoint." }
    require(model.isNotBlank()) { "Model name is required." }
    require(apiKey.isNotBlank()) { "Enter your provider API key." }

    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20000
        readTimeout = 60000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Authorization", "Bearer $apiKey")
    }

    try {
        val apiMessages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "You are ULTRON, an online personal AI assistant. Be useful, honest, concise and safety-conscious. You may only claim an action was completed if it actually was. Ask for user permission before any device action."))
        history.takeLast(20).forEach { line ->
            when {
                line.startsWith("You: ") -> apiMessages.put(JSONObject().put("role", "user").put("content", line.removePrefix("You: ")))
                line.startsWith("ULTRON: ") -> apiMessages.put(JSONObject().put("role", "assistant").put("content", line.removePrefix("ULTRON: ")))
            }
        }
        val payload = JSONObject().put("model", model).put("messages", apiMessages).put("temperature", 0.7)
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val statusCode = connection.responseCode
        val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (statusCode !in 200..299) {
            val detail = try { JSONObject(body).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
            throw IllegalStateException("HTTP $statusCode${if (!detail.isNullOrBlank()) ": $detail" else ""}")
        }
        return JSONObject(body).getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
    } finally {
        connection.disconnect()
    }
}
