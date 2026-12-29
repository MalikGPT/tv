package com.appletvexperience.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sin

data class WallpaperDef(val id: String, val name: String, val category: String)

/** Ids match shared/wallpapers.json (the dashboard picker). These are original procedurally drawn scenes; real photos can be imported. */
val wallpaperDefs = listOf(
    WallpaperDef("aerial-coast", "Aerial Coast", "Beaches"), WallpaperDef("alpine-dawn", "Alpine Dawn", "Mountains"),
    WallpaperDef("city-night", "City Night", "Cities"), WallpaperDef("forest-mist", "Forest Mist", "Nature"),
    WallpaperDef("aurora-gradient", "Aurora Gradient", "Abstract"), WallpaperDef("midnight", "Midnight", "Dark"),
    WallpaperDef("autumn-ridge", "Autumn Ridge", "Seasonal"),
)

private fun c(v: Long) = Color(v)

@Composable
fun SceneCanvas(id: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun sky(top: Color, bottom: Color) = drawRect(Brush.verticalGradient(listOf(top, bottom)))
        fun ridge(color: Color, base: Float, amp: Float, freq: Float, phase: Float) {
            val p = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 20f) { lineTo(x, h * base - amp * h * (0.5f + 0.5f * sin(x / w * freq * 6.28f + phase))); x += 20f }
                lineTo(w, h); close()
            }
            drawPath(p, color)
        }
        when (id) {
            "aerial-coast" -> { sky(c(0xFF7FD3F7), c(0xFFE8F7FF)); ridge(c(0xFF1FA3C9), 0.62f, 0.05f, 1.5f, 0f); ridge(c(0xFF4FC3D9), 0.72f, 0.04f, 2f, 1f); ridge(c(0xFFF2DFB0), 0.86f, 0.05f, 1f, 2f) }
            "alpine-dawn" -> { sky(c(0xFF30305F), c(0xFFFFB27A)); drawCircle(c(0xFFFFE0B0), h * 0.12f, Offset(w * 0.7f, h * 0.45f)); ridge(c(0xFF5A5F8F), 0.55f, 0.18f, 2.2f, 0.5f); ridge(c(0xFF3A3F6A), 0.7f, 0.14f, 3f, 2f); ridge(c(0xFF1F2345), 0.85f, 0.1f, 4f, 4f) }
            "city-night" -> {
                sky(c(0xFF0B0B2B), c(0xFF3B2A6B))
                var x = 0f; var i = 0
                while (x < w) { val bw = w * (0.04f + 0.03f * ((i * 7) % 5) / 5f); val bh = h * (0.2f + 0.35f * (((i * 13) % 9) / 9f)); drawRect(c(0xFF14122E), Offset(x, h - bh), androidx.compose.ui.geometry.Size(bw, bh))
                    var wy = h - bh + 14f; while (wy < h - 10f) { if ((wy.toInt() / 14 + i) % 3 != 0) drawRect(c(0xFFFFD27A), Offset(x + bw * 0.25f, wy), androidx.compose.ui.geometry.Size(bw * 0.2f, 6f)); wy += 26f }
                    x += bw + 4f; i++ }
            }
            "forest-mist" -> { sky(c(0xFFB9D8C2), c(0xFFEAF3E7)); ridge(c(0xFF6FA583), 0.55f, 0.1f, 3f, 0f); ridge(c(0xFF4A8566), 0.68f, 0.09f, 4f, 1f); ridge(c(0xFF2F6A4B), 0.8f, 0.08f, 5f, 2f); ridge(c(0xFF1E4D36), 0.92f, 0.06f, 6f, 3f) }
            "aurora-gradient" -> { drawRect(c(0xFF0B1030)); drawCircle(Brush.radialGradient(listOf(c(0xAA00E0A0), Color.Transparent), Offset(w * 0.3f, h * 0.35f), w * 0.5f), w * 0.5f, Offset(w * 0.3f, h * 0.35f)); drawCircle(Brush.radialGradient(listOf(c(0xAA8A5CFF), Color.Transparent), Offset(w * 0.75f, h * 0.55f), w * 0.55f), w * 0.55f, Offset(w * 0.75f, h * 0.55f)) }
            "autumn-ridge" -> { sky(c(0xFFF7B267), c(0xFFFFE8C2)); ridge(c(0xFFD9772B), 0.58f, 0.12f, 2f, 0f); ridge(c(0xFFB8501F), 0.72f, 0.1f, 3f, 1f); ridge(c(0xFF7A2E14), 0.88f, 0.08f, 4f, 2f) }
            else -> { sky(c(0xFF050507), c(0xFF1B1B26)) } // midnight
        }
    }
}

/** Decodes the imported wallpaper off the main thread. */
@Composable
private fun rememberCustomBitmap(path: String?, revision: Int): androidx.compose.ui.graphics.ImageBitmap? {
    val state = produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path, revision) {
        value = if (path == null) null else withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
    }
    return state.value
}

/** Full-screen wallpaper with an optional slow pan/zoom (disabled when animation intensity is 0). */
@Composable
fun WallpaperView(id: String, customPath: String?, revision: Int, drift: Boolean = true, modifier: Modifier = Modifier.fillMaxSize()) {
    val k = LocalIntensity.current
    val zoom = if (drift && k > 0.05f) {
        val t = rememberInfiniteTransition(label = "drift")
        t.animateFloat(1.03f, 1.03f + 0.08f * k, infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Reverse), label = "zoom").value
    } else 1f
    Box(modifier.graphicsLayer { scaleX = zoom; scaleY = zoom }) {
        val bmp = if (id == "custom") rememberCustomBitmap(customPath, revision) else null
        if (id == "custom" && bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else SceneCanvas(if (id == "custom") "midnight" else id, Modifier.fillMaxSize())
    }
}

/** Optionally rotates through all built-in wallpapers every few minutes with a crossfade. */
@Composable
fun RotatingWallpaper(baseId: String, rotate: Boolean, customPath: String?, revision: Int, rotateMillis: Long = 5 * 60_000L) {
    var current by remember(baseId, rotate) { mutableStateOf(baseId) }
    if (rotate) LaunchedEffect(rotate) {
        while (true) { kotlinx.coroutines.delay(rotateMillis); current = wallpaperDefs.map { it.id }.filter { it != current }.random() }
    }
    Crossfade(current, animationSpec = tween(1500), label = "wp") { WallpaperView(it, customPath, revision) }
}
