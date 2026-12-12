package app.wardentv

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.LinearLayout

/** Full-screen "locked" screen: enter PIN, then choose how long to allow the app. */
class LockActivity : Activity() {

    companion object { const val EXTRA_PKG = "pkg" }

    private var pkg: String = ""
    private var pad: PinPad? = null
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setBackgroundColor(Ui.BG)
        setContentView(root)
        pkg = intent.getStringExtra(EXTRA_PKG) ?: ""
        if (pkg.isEmpty()) { finish(); return }
        showPin()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pkg = intent.getStringExtra(EXTRA_PKG) ?: pkg
        showPin()
    }

    private fun showPin() {
        root.removeAllViews()
        val name = Apps.label(this, pkg)
        val p = PinPad(this, "$name is locked\nEnter PIN to continue") { pin ->
            val wait = Store.lockoutRemainingMs(this)
            if (wait > 0) {
                pad?.setMessage("Too many attempts. Try again in ${wait / 1000}s")
                pad?.reset()
            } else if (Store.checkPin(this, pin)) {
                showDurations(name)
            } else {
                Store.registerFail(this)
                pad?.setMessage("Wrong PIN")
                pad?.reset()
            }
        }
        pad = p
        root.addView(p)
        p.focusFirst()
    }

    private fun showDurations(name: String) {
        pad = null
        root.removeAllViews()
        root.addView(Ui.label(this, "Allow $name for how long?", 26f, Color.WHITE).also { it.gravity = Gravity.CENTER })
        var first: android.view.View? = null
        for ((label, minutes) in listOf("15 minutes" to 15, "30 minutes" to 30, "1 hour" to 60, "2 hours" to 120)) {
            val b = Ui.button(this, label, 24f) {
                Store.grant(this, pkg, minutes)
                finish()
            }
            val lp = LinearLayout.LayoutParams(Ui.dp(this, 320), Ui.dp(this, 64))
            lp.setMargins(0, Ui.dp(this, 10), 0, 0)
            root.addView(b, lp)
            if (first == null) first = b
        }
        val cancel = Ui.button(this, "Cancel", 22f) { goHome() }
        val lp = LinearLayout.LayoutParams(Ui.dp(this, 320), Ui.dp(this, 56))
        lp.setMargins(0, Ui.dp(this, 24), 0, 0)
        root.addView(cancel, lp)
        first?.requestFocus()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { goHome() }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (pad?.onKey(keyCode) == true) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onStop() {
        super.onStop()
        finish() // never leave a stale lock screen behind
    }
}
