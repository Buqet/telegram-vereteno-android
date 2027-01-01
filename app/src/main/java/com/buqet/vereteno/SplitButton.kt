package com.buqet.vereteno

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Corner = 22.dp // как у блоков «Порт», «Secret», «Proxy-ссылка»
private val Gap = 10.dp
private val Height = 56.dp

/** «Запустить», которая расплывается на «Открыть» и «Остановить». */
@Composable
fun SplitButton(
    theme: AppTheme,
    running: Boolean,
    ready: Boolean,
    onStart: () -> Unit,
    onOpen: () -> Unit,
    onStop: () -> Unit,
) {
    val progress by animateFloatAsState(
        targetValue = if (running) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 200f),
        label = "split",
    )
    val p = progress.coerceIn(0f, 1f)
    val middle = lerp(theme.buttonStart, theme.buttonEnd, 0.5f)
    val inner = Corner * p
    val leftShape = RoundedCornerShape(topStart = Corner, bottomStart = Corner, topEnd = inner, bottomEnd = inner)
    val rightShape = RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = Corner, bottomEnd = Corner)

    BoxWithConstraints(Modifier.fillMaxWidth().height(Height)) {
        val gap = Gap * p
        val half = (maxWidth - gap) / 2

        // Перетяжка, которая истончается, пока половинки расходятся.
        if (p > 0f && p < 0.7f) {
            val color = lerp(middle, theme.card, p)
            Canvas(Modifier.offset(x = half - 1.dp).width(gap + 2.dp).fillMaxHeight()) {
                val edge = size.height * p / 1.4f
                val waist = size.height * (0.5f - 0.5f * (0.7f - p) / 0.7f)
                val path = Path().apply {
                    moveTo(0f, edge)
                    quadraticBezierTo(size.width / 2, waist, size.width, edge)
                    lineTo(size.width, size.height - edge)
                    quadraticBezierTo(size.width / 2, size.height - waist, 0f, size.height - edge)
                    close()
                }
                drawPath(path, color)
            }
        }

        Box(
            Modifier
                .width(half)
                .fillMaxHeight()
                .clip(leftShape)
                .background(Brush.horizontalGradient(listOf(theme.buttonStart, lerp(middle, theme.buttonEnd, p))))
                .clickable(enabled = running && ready, onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            if (running) {
                Label(
                    Icons.AutoMirrored.Filled.Send,
                    if (ready) "Открыть" else "Запуск…",
                    Modifier.alpha(p),
                )
            }
        }

        Box(
            Modifier
                .offset(x = half + gap)
                .width(half)
                .fillMaxHeight()
                .clip(rightShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(lerp(middle, theme.card, p), lerp(theme.buttonEnd, theme.card, p))
                    )
                )
                .border(1.dp, theme.accent.copy(alpha = 0.6f * p), rightShape)
                .clickable(enabled = running, onClick = onStop),
            contentAlignment = Alignment.Center,
        ) {
            if (running) Label(Icons.Default.Stop, "Остановить", Modifier.alpha(p))
        }

        // Пока прокси выключен, вся ширина работает как одна кнопка.
        if (!running) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(Corner))
                    .clickable(onClick = onStart),
                contentAlignment = Alignment.Center,
            ) {
                Label(Icons.Default.PlayArrow, "Запустить", Modifier.alpha(1f - p))
            }
        }
    }
}

@Composable
private fun Label(icon: ImageVector, text: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.width(10.dp))
        Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
