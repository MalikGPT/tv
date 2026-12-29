package com.appletvexperience.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.appletvexperience.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

private fun saveDownsampled(ctx: Context, bytes: ByteArray): String? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 2200) sample *= 2
    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    val f = File(ctx.filesDir, "wallpaper_custom.jpg")
    FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    return f.absolutePath
}

private fun MainViewModel.finishImport(path: String?) {
    if (path == null) { say("That file isn't a readable image"); return }
    store.localWallpaperFile = path; setWallpaperOverride("custom"); wallpaperRevision++; say("Wallpaper imported")
}

fun MainViewModel.importWallpaperUri(uri: Uri) {
    val ctx = getApplication<android.app.Application>()
    viewModelScope.launch {
        val path = withContext(Dispatchers.IO) {
            runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let { saveDownsampled(ctx, it) } }.getOrNull()
        }
        finishImport(path)
    }
}

fun MainViewModel.importWallpaperUrl(url: String) {
    val ctx = getApplication<android.app.Application>()
    viewModelScope.launch {
        val path = withContext(Dispatchers.IO) {
            runCatching {
                require(url.startsWith("https://")) { "Only https:// links are supported" }
                OkHttpClient().newCall(Request.Builder().url(url).build()).execute().use { r ->
                    val b = r.body?.bytes()
                    if (!r.isSuccessful || b == null || b.size > 25_000_000) null else saveDownsampled(ctx, b)
                }
            }.getOrNull()
        }
        finishImport(path)
    }
}
