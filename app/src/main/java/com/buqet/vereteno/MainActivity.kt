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
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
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

    val colors = animatedPalette(theme)
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val gearAngle by animateFloatAsState(if (showThemes) 90f else 0f, label = "gear")

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            surface = colors.card,
            surfaceContainer = colors.card,
            surfaceContainerHigh = colors.card,
            surfaceContainerLow = colors.card,
            onSurface = TextPrimary,
            onSurfaceVariant = colors.muted,
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
            val header = maxHeight * 0.48f
            Crossfade(targetState = theme, animationSpec = tween(600), label = "background") { item ->
                Image(
                    painter = painterResource(item.image),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, item.focusY),
                    modifier = Modifier.fillMaxWidth().height(header),
                )
            }
            Box(
                Modifier.fillMaxWidth().height(header).background(
                    Brush.verticalGradient(0.6f to Color.Transparent, 1f to colors.background)
                )
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(Modifier.height(header * 0.8f))

                Appear(shown, 0) {
                    SettingCard(
                        colors, Icons.Default.Terminal, "Порт", port.toString(),
                        action = Icons.Default.Edit, actionLabel = "Изменить порт",
                        valueSize = 22,
                        onClick = { if (!running) { editing = Editing.Port } else { toastStopFirst(context) } },
                        onAction = {
                            if (!running) { editing = Editing.Port } else { toastStopFirst(context) }
                            false
                        },
                    )
                }
                Appear(shown, 1) {
                    SettingCard(
                        colors, Icons.Default.Lock, "Secret (необязательно)", "•".repeat(10),
                        action = Icons.Default.ContentCopy, actionLabel = "Копировать secret",
                        onClick = { if (!running) { editing = Editing.Secret } else { toastStopFirst(context) } },
                        onAction = {
                            copy(context, secret, "Secret скопирован")
                            true
                        },
                    )
                }
                Appear(shown, 2) {
                    SettingCard(
                        colors, Icons.Default.Link, "Proxy-ссылка",
                        link.ifBlank { "Появится после запуска" },
                        action = Icons.Default.ContentCopy, actionLabel = "Копировать ссылку",
                        onClick = null,
                        onAction = {
                            val ready = link.isNotBlank()
                            if (ready) copy(context, link, "Ссылка скопирована")
                            ready
                        },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Appear(shown, 3) {
                    MainButton(
                        colors,
                        busy = running && link.isBlank(),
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
                }

                Row(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(Modifier.weight(1f), color = colors.muted.copy(alpha = 0.2f))
                    Icon(Icons.Default.Group, null, tint = colors.muted, modifier = Modifier.padding(horizontal = 12.dp))
                    Text("Активных подключений: ", color = colors.muted, fontSize = 15.sp)
                    AnimatedContent(
                        targetState = active,
                        transitionSpec = {
                            val up = if (targetState > initialState) 1 else -1
                            (slideInVertically { it * up } + fadeIn()) togetherWith
                                (slideOutVertically { -it * up } + fadeOut())
                        },
                        label = "connections",
                    ) { count -> Text(count.toString(), color = TextPrimary, fontSize = 15.sp) }
                    HorizontalDivider(Modifier.weight(1f).padding(start = 12.dp), color = colors.muted.copy(alpha = 0.2f))
                }
            }

            Row(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(running, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                    RoundButton(colors, Icons.Default.Stop, "Остановить") { stop() }
                }
                RoundButton(colors, Icons.Default.Settings, "Настройки", Modifier.rotate(gearAngle)) { showThemes = true }
            }
        }

        if (showThemes) {
            ModalBottomSheet(onDismissRequest = { showThemes = false }, containerColor = colors.card) {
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
    theme: Palette,
    icon: ImageVector,
    label: String,
    value: String,
    action: ImageVector,
    actionLabel: String,
    onClick: (() -> Unit)?,
    onAction: () -> Boolean,
    valueSize: Int = 14,
) {
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (done) {
            delay(1200)
            done = false
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .background(theme.card.copy(alpha = 0.92f))
            .border(BorderStroke(1.dp, theme.muted.copy(alpha = 0.14f)), shape)
            .then(if (onClick != null) Modifier.clickable(interaction, LocalIndication.current, onClick = onClick) else Modifier)
            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = theme.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = theme.muted, fontSize = 13.sp)
            Text(value, color = TextPrimary, fontSize = valueSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = { if (onAction()) done = true }) {
            AnimatedContent(
                targetState = done,
                transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                label = "action",
            ) { copied ->
                Icon(if (copied) Icons.Default.Check else action, actionLabel, tint = theme.accent)
            }
        }
    }
}

@Composable
private fun MainButton(theme: Palette, busy: Boolean, icon: ImageVector, text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    // Пульсация, пока прокси запускается.
    val pulse = if (busy) {
        rememberInfiniteTransition(label = "busy").animateFloat(
            initialValue = 1f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
            label = "pulse",
        ).value
    } else {
        1f
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = pulse }
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.horizontalGradient(listOf(theme.buttonStart, theme.buttonEnd)))
            .clickable(interaction, LocalIndication.current, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = icon to text,
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
            },
            label = "button",
        ) { (image, title) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(image, null, tint = Color.White)
                Spacer(Modifier.width(16.dp))
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun RoundButton(theme: Palette, icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    IconButton(onClick, Modifier.clip(CircleShape).background(theme.card.copy(alpha = 0.7f))) {
        Icon(icon, label, tint = TextPrimary, modifier = modifier)
    }
}

@Composable
private fun ThemePicker(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(AppTheme.entries) { item ->
            val zoom by animateFloatAsState(
                if (item == selected) 1f else 0.92f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "tile",
            )
            Column(
                Modifier.width(92.dp).scale(zoom).clickable { onSelect(item) },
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
                Box(Modifier.size(12.dp).clip(CircleShape).background(item.accent))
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

private data class Palette(
    val accent: Color,
    val buttonStart: Color,
    val buttonEnd: Color,
    val background: Color,
    val card: Color,
    val muted: Color,
)

@Composable
private fun animatedPalette(theme: AppTheme): Palette {
    @Composable
    fun smooth(target: Color) = animateColorAsState(target, tween(600), label = "color").value
    return Palette(
        smooth(theme.accent), smooth(theme.buttonStart), smooth(theme.buttonEnd),
        smooth(theme.background), smooth(theme.card), smooth(theme.muted),
    )
}

/** Плавное появление снизу по очереди; место в разметке занято сразу. */
@Composable
private fun Appear(shown: Boolean, index: Int, content: @Composable () -> Unit) {
    val progress by animateFloatAsState(
        if (shown) 1f else 0f,
        tween(450, delayMillis = index * 90, easing = FastOutSlowInEasing),
        label = "appear",
    )
    Box(Modifier.graphicsLayer { alpha = progress; translationY = (1f - progress) * 40.dp.toPx() }) {
        content()
    }
}

@Composable
private fun pressScale(interaction: MutableInteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    return scale
}

private fun toastStopFirst(context: Context) =
    Toast.makeText(context, "Сначала остановите прокси", Toast.LENGTH_SHORT).show()

private fun copy(context: Context, value: String, message: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Vereteno", value))
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
