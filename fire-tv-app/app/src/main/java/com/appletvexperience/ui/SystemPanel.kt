package com.appletvexperience.ui

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.appletvexperience.MainViewModel

/** Read-only device facts, plus shortcuts to the real Fire OS settings pages. */
@Composable
fun SystemPanel(vm: MainViewModel) {
    val ctx = LocalContext.current
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    val network = when {
        caps == null -> "Not connected"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        else -> "Connected"
    }
    val disk = StatFs(Environment.getDataDirectory().path)
    val pages = listOf(
        "Network" to Settings.ACTION_WIFI_SETTINGS, "Display" to Settings.ACTION_DISPLAY_SETTINGS,
        "Sound" to Settings.ACTION_SOUND_SETTINGS, "Apps" to Settings.ACTION_APPLICATION_SETTINGS,
        "Date and time" to Settings.ACTION_DATE_SETTINGS, "Language" to Settings.ACTION_LOCALE_SETTINGS,
        "All settings" to Settings.ACTION_SETTINGS)
    Panel(Modifier.fillMaxWidth()) {
        Body("System", size = 24)
        Body("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}", dim = true, size = 15)
        Body("Network: $network", dim = true, size = 15)
        Body("Storage: ${disk.availableBytes / 1_000_000_000} GB free of ${disk.totalBytes / 1_000_000_000} GB", dim = true, size = 15)
        pages.chunked(4).forEach { row ->
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, action) ->
                    GlassButton(label) {
                        try { ctx.startActivity(Intent(action)) } catch (e: Exception) { vm.say("Fire OS doesn't offer this page. Open it from Fire TV Settings.") }
                    }
                }
            }
        }
    }
}
