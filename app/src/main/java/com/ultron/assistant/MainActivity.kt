package com.ultron.assistant

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UltronApp() }
    }
}

@Composable
private fun UltronApp() {
    var endpoint by remember { mutableStateOf("https://api.openai.com/v1/chat/completions") }
    var model by remember { mutableStateOf("gpt-4o-mini") }
    var apiKey by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf("ULTRON online. Connect an AI provider using its HTTPS API endpoint, model and API key. Internet connection is required.")) }
    var busy by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("ULTRON", style = MaterialTheme.typography.headlineLarge)
                        Text("ONLINE PERSONAL AI", style = MaterialTheme.typography.labelMedium)
                    }
                    AssistChip(onClick = {}, label = { Text(if (busy) "THINKING" else "ONLINE MODE") })
                }
                HorizontalDivider()
                Text("AI PROVIDER", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = endpoint, onValueChange = { endpoint = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("HTTPS chat completions URL") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = model, onValueChange = { model = it },
                        modifier = Modifier.weight(1f), label = { Text("Model") }, singleLine = true
                    )
                    OutlinedTextField(
                        value = apiKey, onValueChange = { apiKey = it },
                        modifier = Modifier.weight(1.4f), label = { Text("API key (session only)") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }
                Text("Online AI requires internet and a provider API key. The key is kept in memory only and is not saved in the app or repository.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CONVERSATION", style = MaterialTheme.typography.titleSmall)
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
                        Thread {
                            val answer = try {
                                requestAssistantReply(url, selectedModel, key, conversation)
                            } catch (e: Exception) {
                                "Connection error: ${e.message ?: "Unknown error"}. Check internet, HTTPS endpoint, model and API key."
                            }
                            mainHandler.post {
                                messages = messages + "ULTRON: $answer"
                                busy = false
                            }
                        }.start()
                    }
                ) { Text(if (busy) "Connecting…" else "Send message") }
                Text("ONLINE ONLY • OpenAI-compatible API • Internet and provider limits/charges apply", style = MaterialTheme.typography.labelSmall)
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
        val payload = JSONObject()
            .put("model", model)
            .put("messages", apiMessages)
            .put("temperature", 0.7)
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            val detail = try { JSONObject(body).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
            throw IllegalStateException("HTTP $status${if (!detail.isNullOrBlank()) ": $detail" else ""}")
        }
        val json = JSONObject(body)
        return json.getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
    } finally {
        connection.disconnect()
    }
}
