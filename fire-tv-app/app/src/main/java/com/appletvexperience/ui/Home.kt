package com.appletvexperience.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appletvexperience.MainViewModel
import com.appletvexperience.Screen
import com.appletvexperience.data.AppEntry
import com.appletvexperience.data.Folder
import com.appletvexperience.data.ICON_STYLES
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

private class Prompt(val title: String, val initial: String, val onOk: (String) -> Unit)
private enum class Mode { Main, MoveTo, Icon }

@Composable
fun HomeScreen(vm: MainViewModel) {
    val pal = LocalPalette.current
    var optionsFor by remember { mutableStateOf<AppEntry?>(null) }
    var tabMenu by remember { mutableStateOf<String?>(null) }
    var prompt by remember { mutableStateOf<Prompt?>(null) }
    var searching by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(300); runCatching { first.requestFocus() } }

    if (showHidden) BackHandler { showHidden = false }
    if (tabMenu != null) BackHandler { tabMenu = null }
    if (optionsFor != null) BackHandler { optionsFor = null }
    if (searching) BackHandler { searching = false }
    if (prompt != null) BackHandler { prompt = null }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, pal.scrim)))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 28.dp)) {
            TopBar(vm, onSearch = { searching = true }, onHidden = { showHidden = true })
            Spacer(Modifier.height(10.dp))
            TabBar(vm, onManage = { tabMenu = it }, onNew = {
                prompt = Prompt("New folder", "") { name -> vm.tab = vm.createFolder(name) }
            })
            val apps = vm.tabApps()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (apps.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Body(if (vm.tab == null) "No apps on Home. Apps you hide or move into folders won't appear here." else "This folder is empty. Hold Select on an app and choose “Move to folder”.", dim = true)
                } else AppGrid(vm, apps, first) { optionsFor = it }
            }
            Body("Hold Select on an app for options  ·  Select on a folder tab to edit it", dim = true, size = 13)
        }

        if (searching) SearchOverlay(vm, onOptions = { optionsFor = it }) { searching = false }
        if (showHidden) HiddenOverlay(vm) { showHidden = false }
        tabMenu?.let { id -> TabMenu(vm, id, askRename = { f -> prompt = Prompt("Rename folder", f.name) { vm.renameFolder(f.id, it) } }) { tabMenu = null } }
        optionsFor?.let { e ->
            AppOptions(vm, e, vm.tabApps(), askRename = { prompt = Prompt("Rename app", vm.displayName(e)) { vm.renameApp(e.packageName, it) } }) { optionsFor = null }
        }
        prompt?.let { p -> TextPrompt(p) { prompt = null } }
    }
}

@Composable
private fun TopBar(vm: MainViewModel, onSearch: () -> Unit, onHidden: () -> Unit) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(20_000) } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(now), color = LocalPalette.current.text, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Body(DateFormat.getDateInstance(DateFormat.FULL).format(now), dim = true)
        }
        GlassButton("Search", onClick = onSearch)
        if (vm.hidden.isNotEmpty()) { Spacer(Modifier.width(12.dp)); GlassButton("Hidden (${vm.hidden.size})", onClick = onHidden) }
        Spacer(Modifier.width(12.dp)); GlassButton("Control Center") { vm.screen = Screen.ControlCenter }
        Spacer(Modifier.width(12.dp)); GlassButton("HDMI") { vm.screen = Screen.Hdmi }
        Spacer(Modifier.width(12.dp)); GlassButton("Settings") { vm.screen = Screen.Settings }
    }
}

// ---------------- tabs ----------------

@Composable
private fun TabBar(vm: MainViewModel, onManage: (String) -> Unit, onNew: () -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)) {
        item(key = "home") { TabPill("Home", vm.tab == null, null, onFocus = { vm.tab = null }, onClick = {}) }
        items(vm.folders, key = { it.id }) { f ->
            TabPill(f.name, vm.tab == f.id, folderColors[f.color.mod(folderColors.size)], onFocus = { vm.tab = f.id }, onClick = { onManage(f.id) }, onLong = { onManage(f.id) })
        }
        item(key = "new") { TabPill("＋ New", false, null, onFocus = {}, onClick = onNew) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabPill(label: String, selected: Boolean, dot: Color?, onFocus: () -> Unit, onClick: () -> Unit, onLong: (() -> Unit)? = null) {
    val pal = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus() }
            .clip(shape)
            .background(if (selected) pal.glassStrong else Color.Transparent)
            .then(if (focused) Modifier.border(3.dp, pal.accent, shape) else Modifier.border(1.dp, pal.border, shape))
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) { Box(Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(dot)); Spacer(Modifier.width(10.dp)) }
        Text(label.uppercase(), color = if (selected || focused) pal.text else pal.textDim, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, maxLines = 1)
    }
}

// ---------------- grid ----------------

@Composable
private fun AppGrid(vm: MainViewModel, apps: List<AppEntry>, first: FocusRequester?, onOptions: (AppEntry) -> Unit) {
    val gap = vm.gapDp.dp
    if (vm.rowLayout) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
            LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 24.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
                itemsIndexed(apps, key = { _, e -> e.packageName }) { i, e ->
                    Box(Modifier.width((vm.iconDp + 36).dp)) { AppTile(vm, e, if (i == 0 && first != null) Modifier.focusRequester(first) else Modifier) { onOptions(e) } }
                }
            }
        }
        return
    }
    LazyVerticalGrid(
        GridCells.Adaptive((vm.iconDp + 36).dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(gap), horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        itemsIndexed(apps, key = { _, e -> e.packageName }) { i, e ->
            AppTile(vm, e, if (i == 0 && first != null) Modifier.focusRequester(first) else Modifier) { onOptions(e) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(vm: MainViewModel, e: AppEntry, modifier: Modifier, onOptions: () -> Unit) {
    val pal = LocalPalette.current; val k = LocalIntensity.current
    var f by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (f) 1f + 0.14f * (0.35f + 0.65f * k) else 1f, tween(if (k <= 0.05f) 0 else 160), label = "tile")
    val size = vm.iconDp.dp
    val name = vm.displayName(e)
    Column(
        modifier.fillMaxWidth()
            .onFocusChanged { f = it.isFocused }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .combinedClickable(onClick = { vm.launch(e) }, onLongClick = onOptions)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val ring = RoundedCornerShape(size * 0.225f)
        Box(if (f) Modifier.border(4.dp, pal.accent.copy(alpha = 0.9f), ring) else Modifier) { AppIcon(e, vm.styleOf(e.packageName), size, name) }
        Spacer(Modifier.height(10.dp))
        Text(name, color = if (f) pal.text else pal.textDim, fontSize = 17.sp, fontWeight = if (f) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.width(size + 24.dp))
    }
}

// ---------------- overlays ----------------

@Composable
private fun SearchOverlay(vm: MainViewModel, onOptions: (AppEntry) -> Unit, dismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Color(0xEE000000))) {
        Column(Modifier.fillMaxSize().padding(48.dp)) {
            Title("Search apps")
            Spacer(Modifier.height(14.dp))
            TextRow(q, { q = it }, "Select, then type to search installed apps")
            Spacer(Modifier.height(10.dp))
            val res = vm.search(q)
            if (res.isEmpty()) Body("No matching apps", dim = true) else AppGrid(vm, res, null) { onOptions(it) }
        }
    }
}

@Composable
private fun HiddenOverlay(vm: MainViewModel, dismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
    LaunchedEffect(vm.hidden.isEmpty()) { if (vm.hidden.isEmpty()) dismiss() }
    Box(Modifier.fillMaxSize().background(Color(0xAA000000)), contentAlignment = Alignment.Center) {
        Panel(Modifier.width(600.dp).heightIn(max = 820.dp)) {
            Text("Hidden apps", color = LocalPalette.current.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Body("Hidden apps are still installed. Restoring puts them back on Home.", dim = true, size = 14)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Restore all", Modifier.fillMaxWidth().focusRequester(first), primary = true) { vm.unhideAll() }
                vm.hiddenApps().forEach { e -> GlassButton("Restore  ${vm.displayName(e)}", Modifier.fillMaxWidth()) { vm.unhide(e.packageName) } }
                GlassButton("Close", Modifier.fillMaxWidth()) { dismiss() }
            }
        }
    }
}

@Composable
private fun TabMenu(vm: MainViewModel, id: String, askRename: (Folder) -> Unit, dismiss: () -> Unit) {
    val f = vm.folders.firstOrNull { it.id == id }
    if (f == null) { LaunchedEffect(Unit) { dismiss() }; return }
    var confirm by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color(0xAA000000)), contentAlignment = Alignment.Center) {
        Panel(Modifier.width(560.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(folderColors[f.color.mod(folderColors.size)]))
                Spacer(Modifier.width(12.dp))
                Text(f.name, color = LocalPalette.current.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Body("${vm.folderApps(f.id).size} apps", dim = true, size = 14)
            Spacer(Modifier.height(12.dp))
            GlassButton("Rename folder", Modifier.fillMaxWidth().focusRequester(first), primary = true) { dismiss(); askRename(f) }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("◀ Move left", Modifier.weight(1f)) { vm.moveFolder(f.id, -1) }
                GlassButton("Move right ▶", Modifier.weight(1f)) { vm.moveFolder(f.id, 1) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("◀ Colour", Modifier.weight(1f)) { vm.setFolderColor(f.id, f.color - 1) }
                GlassButton("Colour ▶", Modifier.weight(1f)) { vm.setFolderColor(f.id, f.color + 1) }
            }
            Spacer(Modifier.height(8.dp))
            GlassButton(if (confirm) "Press again to delete (apps return to Home)" else "Delete folder", Modifier.fillMaxWidth()) {
                if (confirm) { vm.deleteFolder(f.id); dismiss() } else confirm = true
            }
            Spacer(Modifier.height(8.dp)); GlassButton("Close", Modifier.fillMaxWidth()) { dismiss() }
        }
    }
}

private fun styleLabel(s: String) = when {
    s == "auto" -> "Automatic"
    s == "original" -> "Original app icon"
    s.startsWith("glyph:") -> "Apple style · " + s.substringAfter(':')
    else -> "Colour tile " + ((s.substringAfter(':').toIntOrNull() ?: 0) + 1)
}

@Composable
private fun AppOptions(vm: MainViewModel, e: AppEntry, list: List<AppEntry>, askRename: () -> Unit, dismiss: () -> Unit) {
    var mode by remember { mutableStateOf(Mode.Main) }
    val first = remember { FocusRequester() }
    LaunchedEffect(mode) { delay(100); runCatching { first.requestFocus() } }
    val pkg = e.packageName
    Box(Modifier.fillMaxSize().background(Color(0xAA000000)), contentAlignment = Alignment.Center) {
        Panel(Modifier.width(600.dp).heightIn(max = 860.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(e, vm.styleOf(pkg), 72.dp, vm.displayName(e))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(vm.displayName(e), color = LocalPalette.current.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Body(vm.folderOf(pkg)?.let { "In folder: ${it.name}" } ?: "On Home", dim = true, size = 14)
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (mode) {
                    Mode.Main -> {
                        GlassButton("Open", Modifier.fillMaxWidth().focusRequester(first), primary = true) { dismiss(); vm.launch(e) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("◀ Move left", Modifier.weight(1f)) { vm.move(pkg, -1, list) }
                            GlassButton("Move right ▶", Modifier.weight(1f)) { vm.move(pkg, 1, list) }
                        }
                        GlassButton("Move to folder…", Modifier.fillMaxWidth()) { mode = Mode.MoveTo }
                        GlassButton("Rename", Modifier.fillMaxWidth()) { dismiss(); askRename() }
                        GlassButton("Icon style…", Modifier.fillMaxWidth()) { mode = Mode.Icon }
                        GlassButton("Hide from launcher (keeps app installed)", Modifier.fillMaxWidth()) { vm.hide(pkg); dismiss() }
                        GlassButton("Uninstall… (Android will ask to confirm)", Modifier.fillMaxWidth()) { dismiss(); vm.uninstall(e) }
                        GlassButton("Close", Modifier.fillMaxWidth()) { dismiss() }
                    }
                    Mode.MoveTo -> {
                        val cur = vm.folderOf(pkg)?.id
                        GlassButton("Home", Modifier.fillMaxWidth().focusRequester(first), primary = cur == null) { vm.moveToFolder(pkg, null); dismiss() }
                        vm.folders.forEach { f -> GlassButton(f.name, Modifier.fillMaxWidth(), primary = cur == f.id) { vm.moveToFolder(pkg, f.id); dismiss() } }
                        if (vm.folders.isEmpty()) Body("No folders yet. Use “＋ New” in the tab bar.", dim = true, size = 14)
                        GlassButton("Back", Modifier.fillMaxWidth()) { mode = Mode.Main }
                    }
                    Mode.Icon -> {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { AppIcon(e, vm.styleOf(pkg), 120.dp, vm.displayName(e)) }
                        Body(styleLabel(vm.styleOf(pkg)), dim = true, size = 15)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("◀ Previous", Modifier.weight(1f).focusRequester(first)) { vm.cycleIconStyle(pkg, -1) }
                            GlassButton("Next ▶", Modifier.weight(1f)) { vm.cycleIconStyle(pkg, 1) }
                        }
                        GlassButton("Reset to automatic", Modifier.fillMaxWidth()) { vm.cycleIconStyle(pkg, -ICON_STYLES.indexOf(vm.styleOf(pkg))) }
                        GlassButton("Done", Modifier.fillMaxWidth(), primary = true) { mode = Mode.Main }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextPrompt(p: Prompt, dismiss: () -> Unit) {
    var v by remember { mutableStateOf(p.initial) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
        Panel(Modifier.width(600.dp)) {
            Text(p.title, color = LocalPalette.current.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            TextRow(v, { v = it }, "Select the field, then type a name")
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton("Save", Modifier.focusRequester(first), primary = true) { p.onOk(v); dismiss() }
                GlassButton("Cancel") { dismiss() }
            }
        }
    }
}
