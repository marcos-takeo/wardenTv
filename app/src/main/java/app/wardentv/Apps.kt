package app.wardentv

import android.content.Context
import android.content.Intent

data class AppInfo(val pkg: String, val label: String)

object Apps {
    // Settings and package-installer apps; locking these protects the guard itself.
    val SETTINGS = listOf("com.android.tv.settings", "com.android.settings")
    val INSTALLERS = listOf("com.google.android.packageinstaller", "com.android.packageinstaller")

    fun installed(c: Context, pkg: String): Boolean = try {
        c.packageManager.getApplicationInfo(pkg, 0); true
    } catch (e: Exception) { false }

    fun list(c: Context): List<AppInfo> {
        val pm = c.packageManager
        val found = linkedMapOf<String, String>()
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(cat)
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val p = ri.activityInfo.packageName
                if (p != c.packageName) found.putIfAbsent(p, ri.loadLabel(pm).toString())
            }
        }
        for (p in SETTINGS + INSTALLERS) {
            if (found.containsKey(p) || !installed(c, p)) continue
            val label = pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString()
            found[p] = "$label (system)"
        }
        return found.map { AppInfo(it.key, it.value) }.sortedBy { it.label.lowercase() }
    }

    fun label(c: Context, pkg: String): String = try {
        val pm = c.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    /** Called once when the PIN is first created. */
    fun protectSystemApps(c: Context) {
        for (p in SETTINGS + INSTALLERS) if (installed(c, p)) Store.setLocked(c, p, true)
    }
}
