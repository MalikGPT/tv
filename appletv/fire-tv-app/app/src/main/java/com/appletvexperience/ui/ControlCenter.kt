package com.appletvexperience.ui

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appletvexperience.MainViewModel
import com.appletvexperience.Screen

private val sleepChoices = listOf(0, 15, 30, 60, 120)

private fun openSettings(ctx: Context, vm: MainViewModel, action: String) {
    for (a in listOf(action, Settings.ACTION_SETTINGS)) {
        try { ctx.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
    }
    vm.say("Couldn't open system settings on this TV")
}

private fun networkText(ctx: Context): String {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "Offline"
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi connected"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet connected"
        else -> "Connected"
    }
}

private fun bluetoothText(ctx: Context): String = try {
    val a = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    if (a == null) "Not available" else if (a.isEnabled) "On" else "Off"
} catch (e: SecurityException) { "Unknown" }

@Composable
fun ControlCenterScreen(vm: MainViewModel) {
    val ctx = LocalContext.current; val pal = LocalPalette.current
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var vol by remember { mutableStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    fun adjust(d: Int) {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (d > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        val nv = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (nv == vol) vm.say("Volume didn't change. Your TV or sound system may control volume itself.")
        vol = nv
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Title("Control Center")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Tile("Network", networkText(ctx), "Network settings", Modifier.weight(1f)) { openSettings(ctx, vm, Settings.ACTION_WIFI_SETTINGS) }
            Tile("Bluetooth", bluetoothText(ctx), "Bluetooth settings", Modifier.weight(1f)) { openSettings(ctx, vm, Settings.ACTION_BLUETOOTH_SETTINGS) }
            Tile("Brightness", "Set in system settings", "Display settings", Modifier.weight(1f)) { openSettings(ctx, vm, Settings.ACTION_DISPLAY_SETTINGS) }
            Tile("Apps", "${vm.apps.size} found", "Rescan", Modifier.weight(1f)) { vm.refreshApps(); vm.say("${vm.apps.size} apps found") }
        }
        Panel(Modifier.fillMaxWidth(), padding = 18.dp) {
            Stepper("Volume", "$vol / $maxVol", { adjust(-1) }, { adjust(1) })
            Stepper("Sleep timer", if (vm.sleepMinutes == 0) "Off · closes this app when it ends" else "Closes this app in ${vm.sleepMinutes} min",
                { vm.setSleepTimer(sleepChoices[(sleepChoices.indexOf(vm.sleepMinutes).coerceAtLeast(0) - 1).coerceAtLeast(0)]) },
                { vm.setSleepTimer(sleepChoices[(sleepChoices.indexOf(vm.sleepMinutes).coerceAtLeast(0) + 1).coerceAtMost(sleepChoices.lastIndex)]) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Tile("Wallpaper", "Choose, preview, import", "Open", Modifier.weight(1f)) { vm.screen = Screen.Wallpapers }
            Tile("Screensaver", if (vm.store.screensaverMinutes == 0) "Off" else "After ${vm.store.screensaverMinutes} min", "Start now", Modifier.weight(1f)) { vm.screensaverActive = true }
            Tile("Appearance", "${vm.settings.theme} · animation ${(vm.settings.animationIntensity * 100).roundToInt()}%", "Customize", Modifier.weight(1f)) { vm.screen = Screen.Settings }
        }
        Body("Brightness and Bluetooth open Fire OS settings because apps can't change them.", dim = true, size = 14)
    }
}

private fun Float.roundToInt() = Math.round(this)

@Composable
private fun Tile(title: String, value: String, action: String, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPalette.current
    FocusCard(modifier.height(130.dp), RoundedCornerShape(24.dp), 0.06f, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column { Text(title, color = pal.text, fontSize = 20.sp); Text(value, color = pal.textDim, fontSize = 14.sp, maxLines = 2) }
            Text(action, color = pal.accent, fontSize = 14.sp)
        }
    }
}
