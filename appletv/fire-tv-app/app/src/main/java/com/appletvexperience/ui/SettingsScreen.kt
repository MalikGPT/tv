package com.appletvexperience.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appletvexperience.BuildConfig
import com.appletvexperience.MainViewModel
import kotlin.math.roundToInt

private val ssChoices = listOf(0, 1, 2, 5, 10, 15)
private val accents = listOf("Blue" to "#0a84ff", "Purple" to "#bf5af2", "Pink" to "#ff375f", "Orange" to "#ff9f0a", "Green" to "#30d158")

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val pal = LocalPalette.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(48.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        item { Title("Settings") }

        // ---- Appearance ----
        item {
            Panel(Modifier.fillMaxWidth()) {
                Text("Appearance", color = pal.text, fontSize = 24.sp)
                Spacer(Modifier.height(10.dp))
                Body("Mode", dim = true, size = 14)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("auto", "dark", "light").forEach { t -> GlassButton(t.replaceFirstChar { it.uppercase() }, primary = vm.settings.theme == t) { vm.setTheme(t) } }
                }
                Spacer(Modifier.height(10.dp)); Body("Accent colour", dim = true, size = 14)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accents.forEach { (n, hex) -> GlassButton(n, primary = vm.settings.accent.equals(hex, true)) { vm.setAccent(hex) } }
                }
                Spacer(Modifier.height(6.dp))
                val pct = (vm.settings.animationIntensity * 10).roundToInt()
                Stepper("Animation intensity", "${pct * 10}%", { vm.setAnimation((pct - 1) / 10f) }, { vm.setAnimation((pct + 1) / 10f) })
                Spacer(Modifier.height(6.dp)); GlassButton("Wallpaper…") { vm.screen = com.appletvexperience.Screen.Wallpapers }
            }
        }

        // ---- Screensaver ----
        item {
            Panel(Modifier.fillMaxWidth()) {
                Text("Screensaver", color = pal.text, fontSize = 24.sp)
                var mins by remember { mutableStateOf(vm.store.screensaverMinutes) }
                var clock by remember { mutableStateOf(vm.store.screensaverClock) }
                Stepper("Start after", if (mins == 0) "Off" else "$mins min of inactivity",
                    { mins = ssChoices[(ssChoices.indexOf(mins).coerceAtLeast(0) - 1).coerceAtLeast(0)]; vm.store.screensaverMinutes = mins },
                    { mins = ssChoices[(ssChoices.indexOf(mins).coerceAtLeast(0) + 1).coerceAtMost(ssChoices.lastIndex)]; vm.store.screensaverMinutes = mins })
                ToggleRow("Show clock and date", clock, { clock = it; vm.store.screensaverClock = it })
                Spacer(Modifier.height(8.dp)); GlassButton("Preview screensaver") { vm.screensaverActive = true }
                Body("The screensaver runs inside this app only, while it is open.", dim = true, size = 13)
            }
        }

        // ---- Home / launcher ----
        item {
            Panel(Modifier.fillMaxWidth()) {
                Text("Home screen", color = pal.text, fontSize = 24.sp)
                Stepper("Icon size", "${vm.iconSizeStep + 1} of 5", { vm.setIconSize(vm.iconSizeStep - 1) }, { vm.setIconSize(vm.iconSizeStep + 1) })
                Stepper("Icon spacing", "${vm.iconSpacingStep + 1} of 5", { vm.setIconSpacing(vm.iconSpacingStep - 1) }, { vm.setIconSpacing(vm.iconSpacingStep + 1) })
                ToggleRow("Single-row layout", vm.rowLayout, { vm.setRowLayout(it) }, "Shows apps in one scrolling row instead of a grid")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassButton("Rescan apps") { vm.refreshApps(); vm.say("${vm.apps.size} apps found") }
                    if (vm.hidden.isNotEmpty()) GlassButton("Restore ${vm.hidden.size} hidden") { vm.unhideAll() }
                }
                Spacer(Modifier.height(10.dp))
                var alias by remember { mutableStateOf(vm.homeAliasEnabled()) }
                ToggleRow("Experimental: offer as Home app", alias, { alias = it; vm.setHomeAliasEnabled(it) },
                    "Fire OS usually doesn't let apps replace its home screen, so this may do nothing. Otherwise use the app in standalone mode.")
            }
        }

        item { SystemPanel(vm) }

        item {
            Panel(Modifier.fillMaxWidth()) {
                Text("About", color = pal.text, fontSize = 24.sp)
                Body("Apple TV Experience ${BuildConfig.VERSION_NAME}", dim = true, size = 15)
                Body("Independent project inspired by tvOS; not affiliated with Apple. It does not replace Fire OS or intercept the Alexa button.", dim = true, size = 14)
            }
        }
    }
}

@Composable
fun TextRow(value: String, onChange: (String) -> Unit, hint: String) {
    val pal = LocalPalette.current; var focused by remember { mutableStateOf(false) }
    BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = pal.text, fontSize = 18.sp), cursorBrush = SolidColor(pal.accent),
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.background(pal.glass, RoundedCornerShape(14.dp)).border(if (focused) 3.dp else 1.dp, if (focused) pal.accent else pal.border, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        decorationBox = { inner -> if (value.isEmpty()) Text(hint, color = pal.textDim, fontSize = 18.sp); inner() })
}
