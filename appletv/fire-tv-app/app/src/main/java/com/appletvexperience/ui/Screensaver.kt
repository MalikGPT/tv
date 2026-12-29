package com.appletvexperience.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appletvexperience.MainViewModel
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

/** Full-screen cinematic slideshow. Only composed while active, so no animation runs when it's dismissed. */
@Composable
fun Screensaver(vm: MainViewModel) {
    val ids = remember(vm.wallpaperRevision) { wallpaperDefs.map { it.id } + (if (vm.store.localWallpaperFile != null) listOf("custom") else emptyList()) }
    var idx by remember { mutableStateOf(ids.indices.random()) }
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); idx = (idx + 1) % ids.size } }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(15_000) } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(ids[idx], animationSpec = tween(2500), label = "ss") { WallpaperView(it, vm.store.localWallpaperFile, vm.wallpaperRevision) }
        if (vm.store.screensaverClock) Column(Modifier.align(Alignment.BottomStart).padding(64.dp)) {
            Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(now), color = Color.White.copy(alpha = 0.92f), fontSize = 72.sp, fontWeight = FontWeight.Light)
            Text(DateFormat.getDateInstance(DateFormat.FULL).format(now), color = Color.White.copy(alpha = 0.75f), fontSize = 22.sp)
        }
    }
}
