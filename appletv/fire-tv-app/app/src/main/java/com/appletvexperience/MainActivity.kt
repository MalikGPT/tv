package com.appletvexperience

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.content.ActivityNotFoundException
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appletvexperience.data.importWallpaperUri
import com.appletvexperience.ui.*

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val handler = Handler(Looper.getMainLooper())
    private var lastInput = System.currentTimeMillis()

    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importWallpaperUri(uri) }

    private val idleCheck = object : Runnable {
        override fun run() {
            val mins = vm.store.screensaverMinutes
            if (mins > 0 && !vm.screensaverActive && System.currentTimeMillis() - lastInput > mins * 60_000L) vm.screensaverActive = true
            handler.postDelayed(this, 15_000)
        }
    }

    private fun pickImage() {
        try { imagePicker.launch(arrayOf("image/*")) } catch (e: ActivityNotFoundException) { vm.say("This TV has no file picker. Use the image link option.") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppRoot(vm, ::pickImage) { finishAndRemoveTask() } }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        lastInput = System.currentTimeMillis()
        if (vm.screensaverActive) {                      // any key wakes the screensaver and is swallowed
            if (event.action == KeyEvent.ACTION_UP) vm.screensaverActive = false
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        lastInput = System.currentTimeMillis()
        handler.postDelayed(idleCheck, 15_000)
        vm.refreshApps()
    }

    override fun onPause() {
        handler.removeCallbacks(idleCheck)
        super.onPause()
    }
}

@Composable
fun AppRoot(vm: MainViewModel, pickImage: () -> Unit, finish: () -> Unit) {
    AppTheme(vm.settings.theme, vm.settings.accent, vm.settings.animationIntensity) {
        LaunchedEffect(vm.requestFinish) { if (vm.requestFinish) finish() }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (vm.screensaverActive) { Screensaver(vm); return@Box }
            if (vm.screen != Screen.Wallpapers)
                RotatingWallpaper(vm.effectiveWallpaper, vm.rotateWallpapers, vm.store.localWallpaperFile, vm.wallpaperRevision)
            if (vm.screen != Screen.Home) BackHandler { vm.screen = Screen.Home }
            if (vm.screen != Screen.Home && vm.screen != Screen.Wallpapers) Box(Modifier.fillMaxSize().background(LocalPalette.current.scrim))
            when (vm.screen) {
                Screen.Home -> HomeScreen(vm)
                Screen.Settings -> SettingsScreen(vm)
                Screen.ControlCenter -> ControlCenterScreen(vm)
                Screen.Wallpapers -> WallpapersScreen(vm, pickImage)
                Screen.Hdmi -> HdmiScreen(vm)
            }
            vm.toast?.let {
                Box(Modifier.align(Alignment.BottomCenter).padding(40.dp).background(Color(0xDD202028), RoundedCornerShape(18.dp)).padding(horizontal = 24.dp, vertical = 14.dp)) {
                    Text(it, color = Color.White, fontSize = 18.sp)
                }
            }
        }
    }
}
