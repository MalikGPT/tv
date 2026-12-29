package com.appletvexperience.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Local persistence (SharedPreferences). Everything is saved immediately. */
class Store(ctx: Context) {
    private val prefs: SharedPreferences = ctx.getSharedPreferences("atv", Context.MODE_PRIVATE)

    init {
        // One-time cleanup of data left behind by the removed AI assistant / dashboard features.
        prefs.edit().remove("backend").remove("settings").remove("lastSync").remove("cfgVersion")
            .remove("voiceOverride").remove("history").apply()
        runCatching { ctx.deleteSharedPreferences("atv_secure") }
    }

    // Appearance
    var theme: String get() = prefs.getString("theme", "auto") ?: "auto"; set(v) = prefs.edit().putString("theme", v).apply()
    var accent: String get() = prefs.getString("accent", "#0a84ff") ?: "#0a84ff"; set(v) = prefs.edit().putString("accent", v).apply()
    var animation: Float get() = prefs.getFloat("anim", 0.7f); set(v) = prefs.edit().putFloat("anim", v).apply()
    var defaultWallpaper: String get() = prefs.getString("wpDefault", "aerial-coast") ?: "aerial-coast"; set(v) = prefs.edit().putString("wpDefault", v).apply()

    var screensaverMinutes: Int
        get() = prefs.getInt("ssMinutes", 5)
        set(v) = prefs.edit().putInt("ssMinutes", v).apply()
    var screensaverClock: Boolean
        get() = prefs.getBoolean("ssClock", true)
        set(v) = prefs.edit().putBoolean("ssClock", v).apply()
    var rotateWallpapers: Boolean
        get() = prefs.getBoolean("rotate", false)
        set(v) = prefs.edit().putBoolean("rotate", v).apply()
    /** Wallpaper chosen on the TV; null means the built-in default. */
    var wallpaperOverride: String?
        get() = prefs.getString("wpOverride", null)
        set(v) = prefs.edit().apply { if (v == null) remove("wpOverride") else putString("wpOverride", v) }.apply()
    var localWallpaperFile: String?
        get() = prefs.getString("localWp", null)
        set(v) = prefs.edit().putString("localWp", v).apply()

    // Home layout: hidden apps, ordering, recents.
    private fun strList(key: String): MutableList<String> {
        val a = JSONArray(prefs.getString(key, "[]")); return MutableList(a.length()) { a.getString(it) }
    }
    private fun saveList(key: String, l: List<String>) = prefs.edit().putString(key, JSONArray(l).toString()).apply()
    var hidden: List<String> get() = strList("hidden"); set(v) = saveList("hidden", v)
    var order: List<String> get() = strList("order"); set(v) = saveList("order", v)
    var recents: List<String> get() = strList("recents"); set(v) = saveList("recents", v.take(12))

    // Folders (each is a tab), app->folder assignment, custom names, icon styles, layout
    var folders: List<Folder>
        get() { val a = JSONArray(prefs.getString("folders", "[]")); return List(a.length()) { val o = a.getJSONObject(it); Folder(o.getString("id"), o.getString("name"), o.optInt("color", 0)) } }
        set(v) = prefs.edit().putString("folders", JSONArray().also { a -> v.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)) } }.toString()).apply()
    private fun strMap(key: String): Map<String, String> { val o = JSONObject(prefs.getString(key, "{}")); return o.keys().asSequence().associateWith { o.getString(it) } }
    private fun saveMap(key: String, m: Map<String, String>) = prefs.edit().putString(key, JSONObject(m).toString()).apply()
    var appFolder: Map<String, String> get() = strMap("appFolder"); set(v) = saveMap("appFolder", v)
    var customNames: Map<String, String> get() = strMap("names"); set(v) = saveMap("names", v)
    var iconStyles: Map<String, String> get() = strMap("iconStyles"); set(v) = saveMap("iconStyles", v)
    var rowLayout: Boolean get() = prefs.getBoolean("rowLayout", false); set(v) = prefs.edit().putBoolean("rowLayout", v).apply()
    var iconSizeStep: Int get() = prefs.getInt("iconSize", 2); set(v) = prefs.edit().putInt("iconSize", v).apply()
    var iconSpacingStep: Int get() = prefs.getInt("iconSpacing", 2); set(v) = prefs.edit().putInt("iconSpacing", v).apply()
}
