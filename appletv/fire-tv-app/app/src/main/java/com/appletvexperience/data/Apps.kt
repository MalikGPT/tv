package com.appletvexperience.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class AppEntry(val label: String, val packageName: String, val launchIntent: Intent)

object Apps {
    /** Lists apps Fire OS lets us see (LEANBACK + regular launcher activities), excluding ourselves. */
    fun discover(ctx: Context): List<AppEntry> {
        val pm = ctx.packageManager
        val result = LinkedHashMap<String, AppEntry>()
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val q = Intent(Intent.ACTION_MAIN).addCategory(cat)
            for (ri in pm.queryIntentActivities(q, 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg == ctx.packageName || result.containsKey(pkg)) continue
                val launch = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: continue
                result[pkg] = AppEntry(ri.loadLabel(pm).toString(), pkg, launch)
            }
        }
        return result.values.sortedBy { it.label.lowercase() }
    }

    fun icon(ctx: Context, pkg: String): Drawable? = try {
        val pm = ctx.packageManager
        pm.getApplicationBanner(pkg) ?: pm.getApplicationIcon(pkg)
    } catch (e: PackageManager.NameNotFoundException) { null }

    /** Square launcher icon (not the wide banner), for the macOS-style tiles. */
    fun squareIcon(ctx: Context, pkg: String): Drawable? = try {
        ctx.packageManager.getApplicationIcon(pkg)
    } catch (e: PackageManager.NameNotFoundException) { null }
}
