package com.buqet.vereteno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Flake(random: Random) {
    val x = random.nextFloat()
    val y = random.nextFloat()
    /** 0 далеко, 1 близко: от этого зависят размер, скорость и яркость. */
    val depth = random.nextFloat()
    val phase = random.nextFloat() * 2f * PI.toFloat()
}
/**
 * Снег для новогодней темы. Время читается только при отрисовке,
 * поэтому новые кадры не вызывают рекомпозицию.
 */
@Composable
fun Snowfall(modifier: Modifier = Modifier) {
    val flakes = remember { Random(2026).let { random -> List(70) { Flake(random) } } }
    var seconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { seconds = (it - start) / 1_000_000_000f }
        }
    }

    Canvas(modifier.fillMaxSize()) {
        val time = seconds
        val minRadius = 0.8.dp.toPx()
        val extraRadius = 1.8.dp.toPx()
        val sway = 8.dp.toPx()

        for (flake in flakes) {
            val radius = minRadius + extraRadius * flake.depth
            val fall = (flake.y + time * (0.04f + 0.07f * flake.depth)) % 1f
            drawCircle(
                color = Color.White,
                radius = radius,
                center = Offset(
                    x = flake.x * size.width + sin(time * 0.8f + flake.phase) * sway,
                    y = fall * (size.height + 2 * radius) - radius,
                ),
                alpha = 0.3f + 0.5f * flake.depth,
            )
        }
    }
}
