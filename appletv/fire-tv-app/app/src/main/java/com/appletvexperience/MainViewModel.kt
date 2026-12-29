package com.appletvexperience

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.appletvexperience.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { Home, Settings, ControlCenter, Wallpapers, Hdmi }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store(app)

    // --- navigation / global ---
    var screen by mutableStateOf(Screen.Home)
    var screensaverActive by mutableStateOf(false)
    var toast by mutableStateOf<String?>(null)
    var requestFinish by mutableStateOf(false)
    var sleepMinutes by mutableStateOf(0)
    private var sleepJob: Job? = null
    /** In-app sleep timer: closes this app after N minutes. (Fire OS doesn't let apps put the TV itself to sleep.) */
    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel(); sleepMinutes = minutes
        if (minutes > 0) sleepJob = viewModelScope.launch { delay(minutes * 60_000L); requestFinish = true }
    }
    fun say(msg: String) { toast = msg; viewModelScope.launch { delay(4000); if (toast == msg) toast = null } }

    // --- appearance (stored on this TV) ---
    var settings by mutableStateOf(LocalSettings(store.theme, store.defaultWallpaper, store.accent, store.animation))
    fun setTheme(v: String) { store.theme = v; settings = settings.copy(theme = v) }
    fun setAccent(v: String) { store.accent = v; settings = settings.copy(accent = v) }
    fun setAnimation(v: Float) { val c = v.coerceIn(0f, 1f); store.animation = c; settings = settings.copy(animationIntensity = c) }

    // --- apps / layout ---
    var apps by mutableStateOf<List<AppEntry>>(emptyList())
    var hidden by mutableStateOf(store.hidden)
    var order by mutableStateOf(store.order)
    var recents by mutableStateOf(store.recents)
    var wallpaperRevision by mutableStateOf(0)
    var wallpaperOverride by mutableStateOf(store.wallpaperOverride)
    var rotateWallpapers by mutableStateOf(store.rotateWallpapers)
    val effectiveWallpaper get() = wallpaperOverride ?: settings.wallpaper
    fun setWallpaperOverride(id: String?) { wallpaperOverride = id; store.wallpaperOverride = id }
    fun setRotate(on: Boolean) { rotateWallpapers = on; store.rotateWallpapers = on }

    // --- folders / tabs, names, icon styles, layout ---
    var folders by mutableStateOf(store.folders)
    var appFolder by mutableStateOf(store.appFolder)
    var customNames by mutableStateOf(store.customNames)
    var iconStyles by mutableStateOf(store.iconStyles)
    var iconSizeStep by mutableStateOf(store.iconSizeStep)
    var rowLayout by mutableStateOf(store.rowLayout)
    fun setRowLayout(on: Boolean) { rowLayout = on; store.rowLayout = on }
    var iconSpacingStep by mutableStateOf(store.iconSpacingStep)
    /** Selected tab: null = Home, otherwise a folder id. */
    var tab by mutableStateOf<String?>(null)
    val iconDp get() = listOf(110, 130, 150, 172, 196)[iconSizeStep.coerceIn(0, 4)]
    val gapDp get() = listOf(10, 16, 22, 30, 38)[iconSpacingStep.coerceIn(0, 4)]
    fun setIconSize(step: Int) { iconSizeStep = step.coerceIn(0, 4); store.iconSizeStep = iconSizeStep }
    fun setIconSpacing(step: Int) { iconSpacingStep = step.coerceIn(0, 4); store.iconSpacingStep = iconSpacingStep }

    fun displayName(e: AppEntry) = customNames[e.packageName]?.takeIf { it.isNotBlank() } ?: e.label
    fun styleOf(pkg: String) = iconStyles[pkg] ?: "auto"
    fun hiddenApps() = apps.filter { it.packageName in hidden }
    private fun folderIds() = folders.map { it.id }.toSet()
    /** Home shows every visible app that isn't in a folder. */
    fun homeApps() = ordered(visibleApps().filter { appFolder[it.packageName] !in folderIds() })
    fun folderApps(id: String) = ordered(visibleApps().filter { appFolder[it.packageName] == id })
    fun tabApps() = tab?.let { folderApps(it) } ?: homeApps()
    fun search(q: String) = ordered(visibleApps().filter { displayName(it).contains(q.trim(), true) })
    fun folderOf(pkg: String) = folders.firstOrNull { it.id == appFolder[pkg] }

    private fun saveFolders(l: List<Folder>) { folders = l; store.folders = l }
    fun createFolder(name: String): String {
        val id = "f" + System.currentTimeMillis()
        saveFolders(folders + Folder(id, name.trim().ifEmpty { "New Folder" }.take(20), folders.size % 8)); return id
    }
    fun renameFolder(id: String, name: String) = saveFolders(folders.map { if (it.id == id && name.isNotBlank()) it.copy(name = name.trim().take(20)) else it })
    fun setFolderColor(id: String, color: Int) = saveFolders(folders.map { if (it.id == id) it.copy(color = color.mod(8)) else it })
    fun deleteFolder(id: String) {
        saveFolders(folders.filter { it.id != id })
        appFolder = appFolder.filterValues { it != id }; store.appFolder = appFolder   // apps go back to Home
        if (tab == id) tab = null
    }
    fun moveFolder(id: String, delta: Int) {
        val l = folders.toMutableList(); val i = l.indexOfFirst { it.id == id }; val j = i + delta
        if (i < 0 || j < 0 || j >= l.size) return
        l.add(j, l.removeAt(i)); saveFolders(l)
    }
    /** folderId = null moves the app back to Home. */
    fun moveToFolder(pkg: String, folderId: String?) {
        appFolder = if (folderId == null) appFolder - pkg else appFolder + (pkg to folderId); store.appFolder = appFolder
    }
    fun renameApp(pkg: String, name: String) { customNames = if (name.isBlank()) customNames - pkg else customNames + (pkg to name.trim().take(24)); store.customNames = customNames }
    fun cycleIconStyle(pkg: String, delta: Int) {
        val i = ICON_STYLES.indexOf(styleOf(pkg)).coerceAtLeast(0)
        val n = ICON_STYLES[(i + delta).mod(ICON_STYLES.size)]
        iconStyles = iconStyles + (pkg to n); store.iconStyles = iconStyles
    }
    fun unhide(pkg: String) { hidden = hidden - pkg; store.hidden = hidden }
    /** Opens Android's own uninstall prompt. Fire OS may refuse, and system apps can't be removed. */
    fun uninstall(e: AppEntry) {
        try { getApplication<Application>().startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${e.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (ex: Exception) { say("Fire OS doesn't allow uninstalling ${displayName(e)} from here") }
    }

    init { refreshApps() }

    fun refreshApps() { apps = Apps.discover(getApplication()) }
    private fun visibleApps() = apps.filter { it.packageName !in hidden }
    private fun ordered(list: List<AppEntry>): List<AppEntry> {
        val idx = order.withIndex().associate { it.value to it.index }
        return list.sortedWith(compareBy({ idx[it.packageName] ?: Int.MAX_VALUE }, { it.label.lowercase() }))
    }
    fun recentApps(): List<AppEntry> { val m = apps.associateBy { it.packageName }; return recents.mapNotNull { m[it] }.filter { it.packageName !in hidden } }

    fun launch(e: AppEntry) {
        try {
            getApplication<Application>().startActivity(e.launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            recents = (listOf(e.packageName) + recents.filter { it != e.packageName }).take(12); store.recents = recents
        } catch (ex: ActivityNotFoundException) { say("Can't open ${e.label}") } catch (ex: SecurityException) { say("Fire OS didn't allow opening ${e.label}") }
    }
    fun hide(pkg: String) { hidden = hidden + pkg; store.hidden = hidden }
    fun unhideAll() { hidden = emptyList(); store.hidden = hidden }
    fun move(pkg: String, delta: Int, within: List<AppEntry>) {
        val names = within.map { it.packageName }.toMutableList(); val i = names.indexOf(pkg); val j = i + delta
        if (i < 0 || j < 0 || j >= names.size) return
        names.removeAt(i); names.add(j, pkg)
        val rest = order.filter { it !in names }
        order = names + rest; store.order = order
    }

    // ---------------- settings helpers ----------------
    fun setHomeAliasEnabled(enabled: Boolean) {
        val pm = getApplication<Application>().packageManager
        pm.setComponentEnabledSetting(
            ComponentName(getApplication<Application>(), "com.appletvexperience.HomeAlias"),
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
    fun homeAliasEnabled(): Boolean {
        val pm = getApplication<Application>().packageManager
        return pm.getComponentEnabledSetting(ComponentName(getApplication<Application>(), "com.appletvexperience.HomeAlias")) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }
}
