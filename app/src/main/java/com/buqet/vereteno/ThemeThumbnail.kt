package com.buqet.vereteno

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Уменьшенные превью остаются в памяти, чтобы не декодироваться при каждой прокрутке. */
private val thumbnails = ConcurrentHashMap<AppTheme, ImageBitmap>()

private fun thumbnail(resources: Resources, theme: AppTheme): ImageBitmap =
    thumbnails.getOrPut(theme) {
        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeResource(resources, theme.image, options).asImageBitmap()
    }

/** Заранее готовит все превью в фоне. */
suspend fun preloadThumbnails(resources: Resources) = withContext(Dispatchers.Default) {
    AppTheme.entries.forEach { thumbnail(resources, it) }
}

@Composable
fun ThemeThumbnail(theme: AppTheme, modifier: Modifier) {
    val resources = LocalContext.current.resources
    val image by produceState(thumbnails[theme], theme) {
        value = withContext(Dispatchers.Default) { thumbnail(resources, theme) }
    }
    val bitmap = image
    if (bitmap == null) {
        Box(modifier.background(theme.card))
    } else {
        Image(
            bitmap = bitmap,
            contentDescription = theme.title,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, theme.focusY),
            modifier = modifier,
        )
    }
}
