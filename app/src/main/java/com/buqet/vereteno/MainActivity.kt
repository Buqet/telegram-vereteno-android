package com.buqet.vereteno

import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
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
        val context = LocalContext.current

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
                        Button(onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard.setPrimaryClip(ClipData.newPlainText("Vereteno secret", generatedSecret))
                            Toast.makeText(context, "Secret скопирован", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("Копировать secret") }
                        Text("Proxy-ссылка", style = MaterialTheme.typography.titleMedium)
                        Text(links, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = {
                            val proxyLink = links.lineSequence().firstOrNull().orEmpty()
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard.setPrimaryClip(ClipData.newPlainText("Vereteno proxy link", proxyLink))
                            Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("Копировать ссылку") }
                        Button(onClick = {
                            val proxyLink = links.lineSequence().firstOrNull().orEmpty()
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(proxyLink)))
                            }.onFailure {
                                Toast.makeText(context, "Telegram не найден", Toast.LENGTH_SHORT).show()
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Открыть в Telegram") }
                    }
                    if (running) Text("Активных подключений: ${NativeBridge.activeConnections()}")
                }
            }
        }
    }
}
