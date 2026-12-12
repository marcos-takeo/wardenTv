package app.wardentv

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager

/**
 * Watches which app comes to the foreground. If it is locked and has no active
 * time grant, shows the PIN screen on top. Re-checks when a grant expires.
 */
class GuardService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var current: String? = null
    private val recheck = Runnable { current?.let { check(it) } }

    private val alwaysIgnored = setOf("com.android.systemui", "android")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (isIgnored(pkg)) return
        current = pkg
        handler.removeCallbacks(recheck)
        check(pkg)
    }

    private fun isIgnored(pkg: String): Boolean {
        if (pkg == packageName || pkg in alwaysIgnored) return true
        return try {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.enabledInputMethodList.any { it.packageName == pkg }
        } catch (e: Exception) { false }
    }

    private fun check(pkg: String) {
        if (!Store.hasPin(this) || !Store.isLocked(this, pkg)) return
        val remaining = Store.grantRemaining(this, pkg)
        if (remaining > 0) {
            handler.removeCallbacks(recheck)
            handler.postDelayed(recheck, remaining + 300)
            return
        }
        Store.clearGrant(this, pkg)
        val i = Intent(this, LockActivity::class.java)
            .putExtra(LockActivity.EXTRA_PKG, pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(i)
    }

    override fun onInterrupt() {}
}
