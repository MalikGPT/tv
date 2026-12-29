package com.appletvexperience.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appletvexperience.MainViewModel
import com.appletvexperience.data.importWallpaperUrl

private data class WpTile(val id: String, val name: String, val category: String)

@Composable
fun WallpapersScreen(vm: MainViewModel, pickImage: () -> Unit) {
    val pal = LocalPalette.current
    var preview by remember { mutableStateOf(vm.effectiveWallpaper) }
    var url by remember { mutableStateOf("") }
    val tiles = wallpaperDefs.map { WpTile(it.id, it.name, it.category) } + (if (vm.store.localWallpaperFile != null) listOf(WpTile("custom", "My Image", "Imported")) else emptyList())
    Box(Modifier.fillMaxSize()) {
        WallpaperView(preview, vm.store.localWallpaperFile, vm.wallpaperRevision)   // live preview behind the controls
        Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 36.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Title("Wallpapers")
            Panel(Modifier.fillMaxWidth(), padding = 16.dp) {
                Body(if (vm.wallpaperOverride == null) "Using the default wallpaper" else "Chosen on this TV", dim = true, size = 14)
                LazyVerticalGrid(GridCells.Fixed(4), Modifier.heightIn(max = 200.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(8.dp)) {
                    items(tiles, key = { it.id }) { t ->
                        FocusCard(Modifier.height(80.dp), RoundedCornerShape(16.dp), 0.06f, onClick = { preview = t.id }) {
                            Column(Modifier.padding(12.dp)) { Text(t.name, color = pal.text, fontSize = 16.sp, maxLines = 1); Text(t.category + if (t.id == preview) " · previewing" else "", color = pal.textDim, fontSize = 12.sp) }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton("Apply this wallpaper", primary = true) { vm.setWallpaperOverride(preview); vm.say("Wallpaper applied") }
                GlassButton("Reset to default") { vm.setWallpaperOverride(null); preview = vm.settings.wallpaper }
                GlassButton("Random") { preview = wallpaperDefs.random().id }
            }
            ToggleRow("Rotate wallpapers automatically", vm.rotateWallpapers, { vm.setRotate(it) }, "Changes every 5 minutes with a smooth transition")
            Panel(Modifier.fillMaxWidth(), padding = 16.dp) {
                Body("Import your own image", dim = true, size = 14)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton("Pick a file") { pickImage() }
                    Box(Modifier.weight(1f)) { TextRow(url, { url = it }, "…or paste an https:// image link") }
                    GlassButton("Import link") { if (url.isNotBlank()) { vm.importWallpaperUrl(url.trim()); url = "" } }
                }
                Body("Not every Fire TV has a file picker; the link option always works. Imported images stay on this TV.", dim = true, size = 13)
            }
        }
    }
}
