package com.buqet.vereteno

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

private val TextPrimary = Color(0xFFF3F0FA)

private enum class Editing { Port, Secret }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent { VeretenoScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VeretenoScreen() {
    val context = LocalContext.current
    val settings = remember { Settings(context) }

    var theme by remember { mutableStateOf(settings.theme) }
    var port by remember { mutableStateOf(settings.port) }
    var secret by remember { mutableStateOf(settings.secret) }
    var running by remember { mutableStateOf(NativeBridge.status() == 1) }
    var link by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(0L) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    var showThemes by remember { mutableStateOf(false) }

    fun stop() {
        context.stopService(Intent(context, ProxyService::class.java))
        running = false
        link = ""
        active = 0
    }

    LaunchedEffect(running) {
        while (running) {
            val error = ProxyService.lastError
            if (error != null) {
                Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                stop()
                break
            }
            link = NativeBridge.links().lineSequence().firstOrNull().orEmpty()
            active = NativeBridge.activeConnections()
            delay(500)
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = theme.accent,
            onPrimary = Color.White,
            surface = theme.card,
            surfaceContainer = theme.card,
            surfaceContainerHigh = theme.card,
            surfaceContainerLow = theme.card,
            onSurface = TextPrimary,
            onSurfaceVariant = theme.muted,
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(theme.background)) {
            val header = maxHeight * 0.48f
            Image(
                painter = painterResource(theme.image),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, theme.focusY),
                modifier = Modifier.fillMaxWidth().height(header),
            )
            Box(
                Modifier.fillMaxWidth().height(header).background(
                    Brush.verticalGradient(0.6f to Color.Transparent, 1f to theme.background)
                )
            )
            Snowfall(theme == AppTheme.NewYear)

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(Modifier.height(header * 0.8f))

                SettingCard(
                    theme, Icons.Default.Terminal, "Порт", port.toString(),
                    action = Icons.Default.Edit, actionLabel = "Изменить порт",
                    valueSize = 22,
                    onClick = { if (!running) { editing = Editing.Port } else { toastStopFirst(context) } },
                    onAction = { if (!running) { editing = Editing.Port } else { toastStopFirst(context) } },
                )
                SettingCard(
                    theme, Icons.Default.Lock, "Secret (необязательно)", "•".repeat(10),
                    action = Icons.Default.ContentCopy, actionLabel = "Копировать secret",
                    onClick = { if (!running) { editing = Editing.Secret } else { toastStopFirst(context) } },
                    onAction = { copy(context, secret, "Secret скопирован") },
                )
                SettingCard(
                    theme, Icons.Default.Link, "Proxy-ссылка",
                    link.ifBlank { "Появится после запуска" },
                    action = Icons.Default.ContentCopy, actionLabel = "Копировать ссылку",
                    onClick = null,
                    onAction = { if (link.isNotBlank()) copy(context, link, "Ссылка скопирована") },
                )

                Spacer(Modifier.height(4.dp))
                MainButton(
                    theme,
                    icon = if (running) Icons.AutoMirrored.Filled.Send else Icons.Default.PlayArrow,
                    text = when {
                        !running -> "Запустить"
                        link.isBlank() -> "Запуск…"
                        else -> "Открыть в Telegram"
                    },
                ) {
                    if (!running) {
                        ProxyService.lastError = null
                        ContextCompat.startForegroundService(context, Intent(context, ProxyService::class.java))
                        running = true
                    } else if (link.isNotBlank()) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                            .onFailure { Toast.makeText(context, "Telegram не найден", Toast.LENGTH_SHORT).show() }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(Modifier.weight(1f), color = theme.muted.copy(alpha = 0.2f))
                    Icon(Icons.Default.Group, null, tint = theme.muted, modifier = Modifier.padding(horizontal = 12.dp))
                    Text("Активных подключений: ", color = theme.muted, fontSize = 15.sp)
                    Text(active.toString(), color = TextPrimary, fontSize = 15.sp)
                    HorizontalDivider(Modifier.weight(1f).padding(start = 12.dp), color = theme.muted.copy(alpha = 0.2f))
                }
            }

            Row(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (running) RoundButton(theme, Icons.Default.Stop, "Остановить") { stop() }
                RoundButton(theme, Icons.Default.Settings, "Настройки") { showThemes = true }
            }
        }

        if (showThemes) {
            ModalBottomSheet(onDismissRequest = { showThemes = false }, containerColor = theme.card) {
                Text(
                    "Оформление",
                    Modifier.padding(horizontal = 20.dp),
                    fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                )
                ThemePicker(theme) {
                    theme = it
                    settings.theme = it
                }
            }
        }

        editing?.let { target ->
            EditDialog(
                target = target,
                initial = if (target == Editing.Port) port.toString() else secret,
                newSecret = settings::newSecret,
                onDismiss = { editing = null },
            ) { value ->
                if (target == Editing.Port) {
                    port = value.toInt()
                    settings.port = port
                } else {
                    secret = value
                    settings.secret = value
                }
                editing = null
            }
        }
    }
}

@Composable
private fun SettingCard(
    theme: AppTheme,
    icon: ImageVector,
    label: String,
    value: String,
    action: ImageVector,
    actionLabel: String,
    onClick: (() -> Unit)?,
    onAction: () -> Unit,
    valueSize: Int = 14,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.card.copy(alpha = 0.92f))
            .border(BorderStroke(1.dp, theme.muted.copy(alpha = 0.14f)), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = theme.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = theme.muted, fontSize = 13.sp)
            Text(value, color = TextPrimary, fontSize = valueSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onAction) { Icon(action, actionLabel, tint = theme.accent) }
    }
}

@Composable
private fun MainButton(theme: AppTheme, icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.horizontalGradient(listOf(theme.buttonStart, theme.buttonEnd)))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.width(16.dp))
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RoundButton(theme: AppTheme, icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.clip(CircleShape).background(theme.card.copy(alpha = 0.7f))) {
        Icon(icon, label, tint = TextPrimary)
    }
}

@Composable
private fun ThemePicker(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(AppTheme.entries) { item ->
            Column(
                Modifier.width(92.dp).clickable { onSelect(item) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shape = RoundedCornerShape(16.dp)
                Image(
                    painter = painterResource(item.image),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, item.focusY),
                    modifier = Modifier
                        .size(width = 92.dp, height = 130.dp)
                        .clip(shape)
                        .border(2.dp, if (item == selected) item.accent else Color.Transparent, shape),
                )
                Spacer(Modifier.height(8.dp))
                if (item == AppTheme.NewYear) {
                    Text("🎄", fontSize = 14.sp)
                } else {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(item.accent))
                }
                Text(item.title, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun EditDialog(
    target: Editing,
    initial: String,
    newSecret: () -> String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    val isPort = target == Editing.Port
    val valid = if (isPort) {
        value.toIntOrNull() in 1024..65535
    } else {
        value.length == 32 && value.all { it in "0123456789abcdefABCDEF" }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPort) "Порт" else "Secret") },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.trim() },
                    singleLine = true,
                    isError = !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = if (isPort) KeyboardType.Number else KeyboardType.Ascii),
                    supportingText = { Text(if (isPort) "От 1024 до 65535" else "32 символа: 0–9, a–f") },
                )
                if (!isPort) TextButton({ value = newSecret() }) { Text("Сгенерировать новый") }
            }
        },
        confirmButton = { TextButton({ onSave(value) }, enabled = valid) { Text("Сохранить") } },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}

/**
 * Лёгкий снег только для новогодней темы.
 * Рисуем редкие снежинки на Canvas и обновляем только этот слой раз в 50 мс,
 * чтобы не возвращать тяжёлые анимации, из-за которых были фризы.
 */
@Composable
private fun Snowfall(enabled: Boolean) {
    if (!enabled) return
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(50)
            tick++
        }
    }
    val flakes = remember {
        List(28) { i ->
            val seed = (i * 37 + 11).toFloat()
            Triple(
                seed / 37f % 1f,
                (seed * 1.7f % 1f),
                1.2f + (i % 4),
            )
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        flakes.forEachIndexed { index, (x, y, r) ->
            val speed = 0.018f + (index % 5) * 0.004f
            val yy = ((y + tick * speed) % 1f) * h
            val sway = kotlin.math.sin((tick * 0.03 + index).toDouble()).toFloat() * 6f
            val xx = (x * w + sway + w) % w
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = r,
                center = Offset(xx, yy),
            )
        }
    }
}

private fun toastStopFirst(context: Context) =
    Toast.makeText(context, "Сначала остановите прокси", Toast.LENGTH_SHORT).show()

private fun copy(context: Context, value: String, message: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Vereteno", value))
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
