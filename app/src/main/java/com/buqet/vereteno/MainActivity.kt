package com.buqet.vereteno

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VeretenoScreen() }
    }

    @Composable
    private fun VeretenoScreen() {
        var running by remember { mutableStateOf(false) }
        var port by remember { mutableStateOf("1443") }
        var secret by remember { mutableStateOf("") }
        var links by remember { mutableStateOf("") }

        LaunchedEffect(running) {
            while (running) {
                val currentLinks = NativeBridge.links()
                if (currentLinks.isNotBlank()) links = currentLinks
                delay(500)
            }
        }

        MaterialTheme {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Vereteno", style = MaterialTheme.typography.headlineLarge)
                    Text(if (running) "Прокси работает" else "Прокси остановлен")
                    OutlinedTextField(port, { port = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Порт") })
                    OutlinedTextField(secret, { secret = it }, Modifier.fillMaxWidth(), label = { Text("Secret (необязательно)") })
                    Button(onClick = {
                        if (running) {
                            stopService(Intent(this@MainActivity, ProxyService::class.java))
                            running = false
                        } else {
                            val intent = Intent(this@MainActivity, ProxyService::class.java).apply {
                                putExtra("port", port.toIntOrNull() ?: 1443); putExtra("secret", secret)
                            }
                            ContextCompat.startForegroundService(this@MainActivity, intent)
                            running = true
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Остановить" else "Запустить") }
                    if (links.isNotBlank()) {
                        val generatedSecret = links.lineSequence()
                            .firstOrNull()
                            ?.substringAfter("secret=", "")
                            .orEmpty()
                        Text("Сгенерированный secret", style = MaterialTheme.typography.titleMedium)
                        Text(generatedSecret, style = MaterialTheme.typography.bodyMedium)
                        Text("Proxy-ссылка", style = MaterialTheme.typography.titleMedium)
                        Text(links, style = MaterialTheme.typography.bodySmall)
                    }
                    if (running) Text("Активных подключений: ${NativeBridge.activeConnections()}")
                }
            }
        }
    }
}
