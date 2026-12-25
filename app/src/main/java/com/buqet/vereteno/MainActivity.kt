package com.buqet.vereteno

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

private val Purple = Color(0xFF9B5CFF)
private val PurpleDark = Color(0xFFD7B8FF)
private val Lavender = Color(0xCC17112F)
private val PageBackground = Color(0xFF060413)
private val TextPrimary = Color(0xFFF3EAFF)
private val TextSecondary = Color(0xFFC9B8E8)
private val ActiveGreen = Color(0xFF65D37E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VeretenoScreen() }
    }

    @Composable
    private fun VeretenoScreen() {
        var running by remember { mutableStateOf(false) }
        var port by remember { mutableStateOf("1443") }
        var secretInput by remember { mutableStateOf("") }
        var links by remember { mutableStateOf("") }
        var secretVisible by remember { mutableStateOf(false) }
        val context = LocalContext.current

        LaunchedEffect(running) {
            while (running) {
                val currentLinks = NativeBridge.links()
                if (currentLinks.isNotBlank()) links = currentLinks
                delay(500)
            }
        }

        val generatedSecret = links.lineSequence()
            .firstOrNull()
            ?.substringAfter("secret=", "")
            .orEmpty()
        val primaryLink = links.lineSequence().firstOrNull().orEmpty()

        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Purple,
                secondary = Purple,
                background = PageBackground,
                surface = Color(0xFF100B22),
                onPrimary = Color.White,
                onBackground = TextPrimary,
                onSurface = TextPrimary
            )
        ) {
            Surface(color = Color.Transparent, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(R.drawable.vereteno_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x66060413),
                                        Color(0x99060413),
                                        Color(0xDD060413)
                                    )
                                )
                            )
                    )
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Header(onSettings = {
                            Toast.makeText(context, "Настройки появятся в следующей версии", Toast.LENGTH_SHORT).show()
                        })
                        StatusCard(running = running, port = port)
                        InputCard(
                            icon = Icons.Default.Power,
                            label = "Порт",
                            value = port,
                            onValueChange = { port = it.filter(Char::isDigit) },
                            keyboardSecret = false
                        )
                        InputCard(
                            icon = Icons.Default.Lock,
                            label = "Secret (необязательно)",
                            value = secretInput,
                            onValueChange = { secretInput = it },
                            keyboardSecret = true,
                            secretVisible = secretVisible,
                            onToggleSecret = { secretVisible = !secretVisible }
                        )
                        Button(
                            onClick = {
                                if (running) {
                                    context.stopService(Intent(context, ProxyService::class.java))
                                    running = false
                                } else {
                                    val intent = Intent(context, ProxyService::class.java).apply {
                                        putExtra("port", port.toIntOrNull() ?: 1443)
                                        putExtra("secret", secretInput)
                                    }
                                    ContextCompat.startForegroundService(context, intent)
                                    running = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(58.dp),
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Purple)
                        ) {
                            Icon(if (running) Icons.Default.Power else Icons.Default.Radio, null)
                            Spacer(Modifier.width(12.dp))
                            Text(if (running) "Остановить" else "Запустить", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }

                        if (generatedSecret.isNotBlank()) {
                            Text("Сгенерированный secret", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            CopyCard(
                                value = generatedSecret,
                                onCopy = { copy(context, generatedSecret, "Secret скопирован") }
                            )
                            Text("Прокси-ссылка", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            CopyCard(
                                value = primaryLink,
                                onCopy = { copy(context, primaryLink, "Ссылка скопирована") }
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(primaryLink))) }
                                        .onFailure { Toast.makeText(context, "Telegram не найден", Toast.LENGTH_SHORT).show() }
                                },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Purple)
                            ) {
                                Icon(Icons.Default.Send, null)
                                Spacer(Modifier.width(10.dp))
                                Text("Открыть в Telegram", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            }
                            ConnectionsCard(NativeBridge.activeConnections())
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun Header(onSettings: () -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Purple),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Radio, null, tint = Color.White, modifier = Modifier.size(42.dp)) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Vereteno", fontSize = 31.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Прокси работает", fontSize = 18.sp, color = TextSecondary)
            }
            IconButton(onClick = onSettings, modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0x661F1240))) {
                Icon(Icons.Default.Settings, "Настройки", tint = PurpleDark)
            }
        }
    }

    @Composable
    private fun StatusCard(running: Boolean, port: String) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = if (running) Color(0xCC142D27) else Lavender),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(if (running) ActiveGreen else Color(0xFFB7A9D8)))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (running) "Прокси активен" else "Прокси остановлен", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Порт: ${port.ifBlank { "1443" }}", fontSize = 18.sp, color = TextSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                    repeat(5) { index ->
                        Box(Modifier.width(8.dp).height((14 + index * 9).dp).clip(RoundedCornerShape(5.dp)).background(if (running) ActiveGreen else Color(0xFF5A467D)))
                    }
                }
            }
        }
    }

    @Composable
    private fun InputCard(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        label: String,
        value: String,
        onValueChange: (String) -> Unit,
        keyboardSecret: Boolean,
        secretVisible: Boolean = false,
        onToggleSecret: (() -> Unit)? = null
    ) {
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Lavender), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Purple, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    label = { Text(label) },
                    singleLine = true,
                    visualTransformation = if (keyboardSecret && !secretVisible) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.Transparent, focusedContainerColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedBorderColor = Color.Transparent)
                )
                if (keyboardSecret) {
                    IconButton(onClick = onToggleSecret ?: {}) { Icon(Icons.Default.VisibilityOff, "Показать secret", tint = Purple) }
                } else {
                    Icon(Icons.Default.Edit, null, tint = Purple, modifier = Modifier.size(26.dp))
                }
            }
        }
    }

    @Composable
    private fun CopyCard(value: String, onCopy: () -> Unit) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Lavender), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(start = 18.dp, top = 14.dp, bottom = 14.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(value, modifier = Modifier.weight(1f), fontSize = 16.sp, color = TextSecondary)
                IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, "Копировать", tint = Purple) }
            }
        }
    }

    @Composable
    private fun ConnectionsCard(active: Long) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Lavender), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Group, null, tint = Purple, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(16.dp))
                Text("Активных подключений: $active", fontSize = 17.sp, color = TextSecondary)
            }
        }
    }

    private fun copy(context: android.content.Context, value: String, message: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Vereteno", value))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
