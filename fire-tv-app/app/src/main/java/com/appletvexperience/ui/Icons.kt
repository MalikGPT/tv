package com.appletvexperience.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.appletvexperience.data.AppEntry
import com.appletvexperience.data.Apps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Glyph { Settings, Finder, Photos, AppStore, Safari, Spotlight, Calendar, Calculator, Clock, Music, Weather, TV, AirPlay, Downloads, Mic, Wifi, Bluetooth, Speaker, Video, LiveTV }

private class Look(val top: Color, val bottom: Color)
private val looks = mapOf(
    Glyph.Settings to Look(Color(0xFFC9CCD3), Color(0xFF8A8F9B)),
    Glyph.Finder to Look(Color(0xFF6CCBFF), Color(0xFF3FA5F5)),
    Glyph.Photos to Look(Color(0xFFFFFFFF), Color(0xFFEDEDF0)),
    Glyph.AppStore to Look(Color(0xFF2AC3FF), Color(0xFF1366F2)),
    Glyph.Safari to Look(Color(0xFF5CC8FF), Color(0xFF1A6FE8)),
    Glyph.Spotlight to Look(Color(0xFF6B6F78), Color(0xFF34363C)),
    Glyph.Calendar to Look(Color(0xFFFFFFFF), Color(0xFFF2F2F4)),
    Glyph.Calculator to Look(Color(0xFF3A3A3E), Color(0xFF1B1B1D)),
    Glyph.Clock to Look(Color(0xFF2A2A2D), Color(0xFF000000)),
    Glyph.Music to Look(Color(0xFFFF6A7F), Color(0xFFF2183F)),
    Glyph.Weather to Look(Color(0xFF4FB4FF), Color(0xFF2F6FD6)),
    Glyph.TV to Look(Color(0xFF38383B), Color(0xFF000000)),
    Glyph.AirPlay to Look(Color(0xFF3B3B40), Color(0xFF141416)),
    Glyph.Downloads to Look(Color(0xFF3DB8FF), Color(0xFF0A6CE0)),
)
private val moreLooks = mapOf(
    Glyph.Mic to Look(Color(0xFF7D7AFF), Color(0xFF3634A3)),
    Glyph.Wifi to Look(Color(0xFF4DA8FF), Color(0xFF0A6CE0)),
    Glyph.Bluetooth to Look(Color(0xFF4DA8FF), Color(0xFF0A55C0)),
    Glyph.Speaker to Look(Color(0xFFFF6A7F), Color(0xFFD6163A)),
    Glyph.Video to Look(Color(0xFF3A3D4A), Color(0xFF101118)),
    Glyph.LiveTV to Look(Color(0xFFFF8A5B), Color(0xFFD63A2F)),
)
private val tilePalette = listOf(
    Look(Color(0xFFFF8A5B), Color(0xFFE5483B)), Look(Color(0xFFFFC94D), Color(0xFFF09A1A)), Look(Color(0xFF63E08A), Color(0xFF1FA55A)),
    Look(Color(0xFF5CD6E6), Color(0xFF1C98B8)), Look(Color(0xFF6AA8FF), Color(0xFF2F5FE0)), Look(Color(0xFFB387FF), Color(0xFF6E3FD6)),
    Look(Color(0xFFFF7EB6), Color(0xFFD63A86)), Look(Color(0xFF8E8E95), Color(0xFF4A4A50)),
)
val folderColors: List<Color> = tilePalette.map { it.bottom }

/** Maps Fire TV system apps (by package or label) to an Apple-style glyph. Purely visual: launching is unchanged. */
fun glyphFor(pkg: String, label: String): Glyph? {
    val p = pkg.lowercase(); val l = label.lowercase()
    return when {
        "bluetooth" in p || "bluetooth" in l -> Glyph.Bluetooth
        "wifi" in p || l.startsWith("network") || "wi-fi" in l -> Glyph.Wifi
        l.startsWith("sound") -> Glyph.Speaker
        "alexa" in l -> Glyph.Mic
        "avod" in p || "prime video" in l -> Glyph.Video
        "livetv" in p || l == "live tv" || l == "live" -> Glyph.LiveTV
        "settings" in p || l == "settings" -> Glyph.Settings
        "filebrowser" in p || "filemanager" in p || "documentsui" in p || l.startsWith("files") -> Glyph.Finder
        "photos" in p || "gallery" in p || l.contains("photos") -> Glyph.Photos
        "venezia" in p || l.contains("app store") || l.contains("appstore") -> Glyph.AppStore
        "cloud9" in p || "silk" in l || l.contains("browser") -> Glyph.Safari
        "search" in p || l == "search" -> Glyph.Spotlight
        "calendar" in p || l.contains("calendar") -> Glyph.Calendar
        "calculator" in p || l.contains("calculator") -> Glyph.Calculator
        "clock" in p || l == "clock" -> Glyph.Clock
        "music" in p || l.contains("music") -> Glyph.Music
        "weather" in p || l.contains("weather") -> Glyph.Weather
        "mediaplayer" in p || l.contains("media player") -> Glyph.TV
        "mirror" in p || l.contains("mirroring") -> Glyph.AirPlay
        "download" in p || l.contains("download") -> Glyph.Downloads
        else -> null
    }
}

private fun DrawScope.text(t: String, x: Float, y: Float, px: Float, color: Int, bold: Boolean) = drawIntoCanvas { cv ->
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.textAlign = android.graphics.Paint.Align.CENTER; p.color = color; p.textSize = px; p.isFakeBoldText = bold
    cv.nativeCanvas.drawText(t, x, y, p)
}

private fun DrawScope.drawGlyph(g: Glyph) {
    val s = size.minDimension; val c = center; val white = Color.White; val round = StrokeCap.Round
    when (g) {
        Glyph.Settings -> {
            val dark = Color(0xFF3A3D45)
            repeat(8) { i -> rotate(i * 45f, c) { drawRoundRect(dark, Offset(c.x - s * 0.06f, c.y - s * 0.33f), Size(s * 0.12f, s * 0.66f), CornerRadius(s * 0.03f)) } }
            drawCircle(dark, s * 0.24f, c); drawCircle(Color(0xFFB0B4BC), s * 0.1f, c)
        }
        Glyph.Finder -> {
            drawRect(Color(0xFF1C6FE0), Offset(s * 0.5f, 0f), Size(s * 0.5f, s))
            val eye = Color(0xFF0B2A5B)
            drawRoundRect(eye, Offset(s * 0.29f, s * 0.27f), Size(s * 0.05f, s * 0.17f), CornerRadius(s * 0.025f))
            drawRoundRect(eye, Offset(s * 0.66f, s * 0.27f), Size(s * 0.05f, s * 0.17f), CornerRadius(s * 0.025f))
            drawArc(white, 20f, 140f, false, Offset(s * 0.22f, s * 0.38f), Size(s * 0.56f, s * 0.36f), style = Stroke(s * 0.035f, cap = round))
        }
        Glyph.Photos -> {
            val cols = listOf(0xFFFF453A, 0xFFFF9F0A, 0xFFFFD60A, 0xFF32D74B, 0xFF64D2FF, 0xFF0A84FF, 0xFFBF5AF2, 0xFFFF375F)
            cols.forEachIndexed { i, k -> rotate(i * 45f, c) { drawCircle(Color(k).copy(alpha = 0.78f), s * 0.17f, Offset(c.x, c.y - s * 0.17f)) } }
        }
        Glyph.AppStore -> {
            val w = s * 0.07f
            drawLine(white, Offset(s * 0.5f, s * 0.2f), Offset(s * 0.3f, s * 0.74f), w, round)
            drawLine(white, Offset(s * 0.5f, s * 0.2f), Offset(s * 0.7f, s * 0.74f), w, round)
            drawLine(white, Offset(s * 0.34f, s * 0.58f), Offset(s * 0.66f, s * 0.58f), w, round)
        }
        Glyph.Safari -> {
            drawCircle(white, s * 0.34f, c, style = Stroke(s * 0.03f))
            rotate(45f, c) {
                val red = Path().apply { moveTo(c.x, c.y - s * 0.27f); lineTo(c.x + s * 0.06f, c.y); lineTo(c.x - s * 0.06f, c.y); close() }
                val wh = Path().apply { moveTo(c.x, c.y + s * 0.27f); lineTo(c.x + s * 0.06f, c.y); lineTo(c.x - s * 0.06f, c.y); close() }
                drawPath(red, Color(0xFFFF3B30)); drawPath(wh, white)
            }
        }
        Glyph.Spotlight -> {
            drawCircle(white, s * 0.2f, Offset(s * 0.44f, s * 0.44f), style = Stroke(s * 0.07f))
            drawLine(white, Offset(s * 0.58f, s * 0.58f), Offset(s * 0.76f, s * 0.76f), s * 0.08f, round)
        }
        Glyph.Calendar -> {
            text(SimpleDateFormat("MMM", Locale.getDefault()).format(Date()).uppercase(), c.x, s * 0.28f, s * 0.16f, 0xFFFF3B30.toInt(), true)
            text(SimpleDateFormat("d", Locale.getDefault()).format(Date()), c.x, s * 0.8f, s * 0.52f, 0xFF1C1C1E.toInt(), false)
        }
        Glyph.Calculator -> {
            drawRoundRect(Color(0xFF2C2C2E), Offset(s * 0.14f, s * 0.14f), Size(s * 0.72f, s * 0.2f), CornerRadius(s * 0.04f))
            for (r in 0..2) for (k in 0..3) drawCircle(if (k == 3) Color(0xFFFF9F0A) else Color(0xFF636366), s * 0.075f, Offset(s * (0.22f + 0.187f * k), s * (0.47f + 0.19f * r)))
        }
        Glyph.Clock -> {
            val ink = Color(0xFF1C1C1E)
            drawCircle(white, s * 0.4f, c)
            repeat(12) { i -> rotate(i * 30f, c) { drawLine(ink, Offset(c.x, c.y - s * 0.37f), Offset(c.x, c.y - s * 0.32f), s * 0.015f) } }
            rotate(305f, c) { drawLine(ink, c, Offset(c.x, c.y - s * 0.17f), s * 0.035f, round) }
            rotate(60f, c) { drawLine(ink, c, Offset(c.x, c.y - s * 0.27f), s * 0.025f, round) }
            rotate(200f, c) { drawLine(Color(0xFFFF9F0A), c, Offset(c.x, c.y - s * 0.28f), s * 0.012f, round) }
            drawCircle(Color(0xFFFF9F0A), s * 0.02f, c)
        }
        Glyph.Music -> {
            drawCircle(white, s * 0.1f, Offset(s * 0.38f, s * 0.68f)); drawCircle(white, s * 0.1f, Offset(s * 0.68f, s * 0.62f))
            drawLine(white, Offset(s * 0.46f, s * 0.68f), Offset(s * 0.46f, s * 0.28f), s * 0.05f)
            drawLine(white, Offset(s * 0.76f, s * 0.62f), Offset(s * 0.76f, s * 0.22f), s * 0.05f)
            drawLine(white, Offset(s * 0.46f, s * 0.28f), Offset(s * 0.76f, s * 0.22f), s * 0.07f, round)
        }
        Glyph.Weather -> {
            drawCircle(Color(0xFFFFD60A), s * 0.18f, Offset(s * 0.36f, s * 0.34f))
            drawCircle(white, s * 0.14f, Offset(s * 0.42f, s * 0.62f)); drawCircle(white, s * 0.17f, Offset(s * 0.58f, s * 0.56f)); drawCircle(white, s * 0.12f, Offset(s * 0.7f, s * 0.66f))
            drawRoundRect(white, Offset(s * 0.3f, s * 0.62f), Size(s * 0.5f, s * 0.16f), CornerRadius(s * 0.08f))
        }
        Glyph.TV -> {
            drawPath(Path().apply { moveTo(s * 0.42f, s * 0.26f); lineTo(s * 0.64f, s * 0.42f); lineTo(s * 0.42f, s * 0.58f); close() }, white)
            text("tv", c.x, s * 0.82f, s * 0.2f, 0xFFFFFFFF.toInt(), true)
        }
        Glyph.AirPlay -> {
            drawRoundRect(white, Offset(s * 0.2f, s * 0.22f), Size(s * 0.6f, s * 0.38f), CornerRadius(s * 0.04f), style = Stroke(s * 0.04f))
            drawPath(Path().apply { moveTo(c.x, s * 0.54f); lineTo(s * 0.72f, s * 0.78f); lineTo(s * 0.28f, s * 0.78f); close() }, white)
        }
        Glyph.Mic -> {
            drawRoundRect(white, Offset(s * 0.4f, s * 0.2f), Size(s * 0.2f, s * 0.38f), CornerRadius(s * 0.1f))
            drawArc(white, 0f, 180f, false, Offset(s * 0.3f, s * 0.3f), Size(s * 0.4f, s * 0.38f), style = Stroke(s * 0.05f))
            drawLine(white, Offset(c.x, s * 0.68f), Offset(c.x, s * 0.8f), s * 0.05f, round)
        }
        Glyph.Wifi -> {
            listOf(0.2f, 0.34f, 0.48f).forEach { r -> drawArc(white, 225f, 90f, false, Offset(c.x - s * r, s * (0.72f - r)), Size(s * r * 2, s * r * 2), style = Stroke(s * 0.07f, cap = round)) }
            drawCircle(white, s * 0.06f, Offset(c.x, s * 0.72f))
        }
        Glyph.Bluetooth -> {
            val pts = listOf(0.34f to 0.34f, 0.66f to 0.66f, 0.5f to 0.8f, 0.5f to 0.2f, 0.66f to 0.34f, 0.34f to 0.66f)
            pts.zipWithNext().forEach { (a, b) -> drawLine(white, Offset(s * a.first, s * a.second), Offset(s * b.first, s * b.second), s * 0.055f, round) }
        }
        Glyph.Speaker -> {
            drawPath(Path().apply { moveTo(s * 0.2f, s * 0.4f); lineTo(s * 0.34f, s * 0.4f); lineTo(s * 0.52f, s * 0.24f); lineTo(s * 0.52f, s * 0.76f); lineTo(s * 0.34f, s * 0.6f); lineTo(s * 0.2f, s * 0.6f); close() }, white)
            listOf(0.14f, 0.26f).forEach { r -> drawArc(white, -45f, 90f, false, Offset(s * (0.52f - r), c.y - s * r), Size(s * r * 2, s * r * 2), style = Stroke(s * 0.05f, cap = round)) }
        }
        Glyph.Video -> {
            drawCircle(white, s * 0.32f, c, style = Stroke(s * 0.05f))
            drawPath(Path().apply { moveTo(s * 0.42f, s * 0.35f); lineTo(s * 0.67f, s * 0.5f); lineTo(s * 0.42f, s * 0.65f); close() }, white)
        }
        Glyph.LiveTV -> {
            drawRoundRect(white, Offset(s * 0.18f, s * 0.34f), Size(s * 0.64f, s * 0.44f), CornerRadius(s * 0.08f), style = Stroke(s * 0.05f))
            drawLine(white, Offset(s * 0.34f, s * 0.16f), Offset(c.x, s * 0.34f), s * 0.045f, round)
            drawLine(white, Offset(s * 0.66f, s * 0.16f), Offset(c.x, s * 0.34f), s * 0.045f, round)
        }
        Glyph.Downloads -> {
            drawLine(white, Offset(c.x, s * 0.22f), Offset(c.x, s * 0.58f), s * 0.08f, round)
            drawLine(white, Offset(c.x, s * 0.66f), Offset(s * 0.34f, s * 0.5f), s * 0.08f, round)
            drawLine(white, Offset(c.x, s * 0.66f), Offset(s * 0.66f, s * 0.5f), s * 0.08f, round)
            drawLine(white, Offset(s * 0.28f, s * 0.8f), Offset(s * 0.72f, s * 0.8f), s * 0.06f, round)
        }
    }
}

/** macOS-style rounded-square app icon. [style] comes from ICON_STYLES ("auto", "original", "glyph:X", "letter:N"). */
@Composable
fun AppIcon(e: AppEntry, style: String, size: Dp, label: String = e.label, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(size * 0.225f)
    val forced = if (style.startsWith("glyph:")) runCatching { Glyph.valueOf(style.removePrefix("glyph:")) }.getOrNull() else null
    val glyph = forced ?: if (style == "auto") glyphFor(e.packageName, e.label) else null
    val letterIdx = if (style.startsWith("letter:")) style.removePrefix("letter:").toIntOrNull() ?: 0 else null
    val look = glyph?.let { (looks[it] ?: moreLooks[it]) } ?: tilePalette[(letterIdx ?: Math.abs(e.packageName.hashCode())) % tilePalette.size]
    val bmp by produceState<ImageBitmap?>(null, e.packageName, glyph, letterIdx) {
        value = if (glyph != null || letterIdx != null) null
        else withContext(Dispatchers.IO) { runCatching { Apps.squareIcon(ctx, e.packageName)?.toBitmap(256, 256)?.asImageBitmap() }.getOrNull() }
    }
    Box(
        modifier.size(size).shadow(8.dp, shape).clip(shape)
            .background(Brush.verticalGradient(listOf(look.top, look.bottom)))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        when {
            glyph != null -> Canvas(Modifier.fillMaxSize()) { drawGlyph(glyph) }
            b != null -> Image(b, label, Modifier.fillMaxSize().padding(size * 0.1f))
            else -> Text(label.take(1).uppercase(), color = Color.White, fontSize = (size.value * 0.45f).sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
