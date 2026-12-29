package com.appletvexperience.ui

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.appletvexperience.MainViewModel

@Composable
fun HdmiScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hdmi", Context.MODE_PRIVATE) }
    var order by remember { mutableStateOf(prefs.getString("order", "1234")!!) }
    var hidden by remember { mutableStateOf(prefs.getString("hidden", "")!!) }
    val inputs = remember {
        (ctx.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager)?.tvInputList
            ?.filter { it.type == TvInputInfo.TYPE_HDMI && it.parentId == null }?.sortedBy { it.id }.orEmpty()
    }
    fun open(intent: Intent) = try { ctx.startActivity(intent) } catch (e: Exception) { vm.say("Fire OS blocked this. Use your TV remote's Input button.") }
    fun save() = prefs.edit().putString("order", order).putString("hidden", hidden).apply()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(48.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Title("HDMI inputs") }
        if (inputs.isEmpty()) item { Body("This device reports no switchable HDMI inputs. Fire TV Sticks have none; use your TV remote's Input button.") }
        items(order.toList(), key = { it }) { n ->
            val input = inputs.getOrNull(n - '1')
            var name by remember { mutableStateOf(prefs.getString("name$n", "")!!) }
            if (n !in hidden) TextRow(name, { name = it.take(24); prefs.edit().putString("name$n", name).apply() }, "Name for HDMI $n")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (n !in hidden) GlassButton(name.ifBlank { "HDMI $n" } + if (input == null) " (not detected)" else "", primary = input != null) {
                    if (input == null) open(Intent(Settings.ACTION_SETTINGS))
                    else open(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.id)))
                }
                GlassButton(if (n in hidden) "Show HDMI $n" else "Hide") { hidden = if (n in hidden) hidden.replace("$n", "") else hidden + n; save() }
                GlassButton("Move up") {
                    val i = order.indexOf(n)
                    if (i > 0) { order = order.toMutableList().apply { add(i - 1, removeAt(i)) }.joinToString(""); save() }
                }
            }
        }
    }
}
