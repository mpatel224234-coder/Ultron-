package com.ultron.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UltronApp() }
    }
}

@Composable
private fun UltronApp() {
    var message by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf("ULTRON initialized. AI provider connection is not configured yet.")) }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("ULTRON", style = MaterialTheme.typography.headlineLarge)
                Text("HYBRID PERSONAL AI", style = MaterialTheme.typography.labelMedium)
                HorizontalDivider()
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(messages) { item -> Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Text(item, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    } }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Message ULTRON") },
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (message.isNotBlank()) {
                            messages = messages + "You: $message" + "ULTRON: App shell is ready. Connect an AI provider in the next development stage."
                            message = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Send") }
                Text("Prototype foundation • No cloud connection configured", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
