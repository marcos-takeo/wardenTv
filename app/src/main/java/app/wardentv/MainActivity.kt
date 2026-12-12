package app.wardentv

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

/** Admin panel: PIN setup/login, service status, per-app lock toggles. */
class MainActivity : Activity() {

    private var unlocked = false
    private var keepSession = false
    private var pad: PinPad? = null

    override fun onResume() {
        super.onResume()
        keepSession = false
        render()
    }

    override fun onStop() {
        super.onStop()
        if (!keepSession) unlocked = false
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (pad?.onKey(keyCode) == true) return true
        return super.onKeyDown(keyCode, event)
    }

    private fun render() {
        when {
            !Store.hasPin(this) -> showSetup(null)
            !unlocked -> showLogin()
            else -> showDashboard()
        }
    }

    // ---- PIN screens ----
    private fun centered(p: PinPad) {
        pad = p
        val l = LinearLayout(this)
        l.gravity = Gravity.CENTER
        l.setBackgroundColor(Ui.BG)
        l.addView(p)
        setContentView(l)
        p.focusFirst()
    }

    private fun showSetup(first: String?) {
        val title = if (first == null) "Create an admin PIN\n(4 to 8 digits)" else "Confirm your PIN"
        centered(PinPad(this, title) { pin ->
            if (first == null) {
                showSetup(pin)
            } else if (pin == first) {
                val firstTime = !Store.hasPin(this)
                Store.setPin(this, pin)
                if (firstTime) Apps.protectSystemApps(this)
                unlocked = true
                showDashboard()
            } else {
                Toast.makeText(this, "PINs did not match. Try again.", Toast.LENGTH_LONG).show()
                showSetup(null)
            }
        })
    }

    private fun showLogin() {
        var p: PinPad? = null
        p = PinPad(this, "Warden TV\nEnter admin PIN") { pin ->
            val wait = Store.lockoutRemainingMs(this)
            if (wait > 0) {
                p?.setMessage("Too many attempts. Try again in ${wait / 1000}s"); p?.reset()
            } else if (Store.checkPin(this, pin)) {
                unlocked = true; showDashboard()
            } else {
                Store.registerFail(this); p?.setMessage("Wrong PIN"); p?.reset()
            }
        }
        centered(p)
    }

    // ---- Dashboard ----
    private fun serviceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = ComponentName(this, GuardService::class.java)
        return enabled.split(':').any {
            it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true)
        }
    }

    private fun showDashboard() {
        pad = null
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val pad48 = Ui.dp(this, 48)
        col.setPadding(pad48, Ui.dp(this, 32), pad48, pad48)

        col.addView(Ui.label(this, "Warden TV", 32f))

        val on = serviceEnabled()
        col.addView(
            Ui.label(
                this,
                if (on) "Guard service: ON - locks are being enforced"
                else "Guard service: OFF - locks will NOT work until you enable it",
                18f, if (on) Ui.GREEN else Ui.RED
            ),
            margins(0, 8, 0, 8)
        )

        var firstBtn: View? = null
        if (!on) {
            val b = Ui.button(this, "Enable guard service (Accessibility settings)") {
                keepSession = true
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Could not open settings. Enable \"Warden TV Guard\" via adb (see README).",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            col.addView(b, margins(0, 4, 0, 4)); firstBtn = b
        }
        val changePin = Ui.button(this, "Change PIN") { showSetup(null) }
        col.addView(changePin, margins(0, 4, 0, 4))
        if (firstBtn == null) firstBtn = changePin
        col.addView(Ui.button(this, "Lock this panel and exit") {
            unlocked = false; finish()
        }, margins(0, 4, 0, 16))

        col.addView(Ui.label(this, "Apps - press OK to lock / unlock", 22f), margins(0, 8, 0, 8))

        for (app in Apps.list(this)) {
            val btn = Ui.button(this, "", 20f) {}
            fun refresh() {
                val locked = Store.isLocked(this, app.pkg)
                btn.text = "${app.label}      " + if (locked) "LOCKED" else "open"
                btn.setTextColor(if (locked) Ui.RED else Color.WHITE)
            }
            btn.setOnClickListener {
                Store.setLocked(this, app.pkg, !Store.isLocked(this, app.pkg)); refresh()
            }
            btn.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            btn.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0)
            refresh()
            col.addView(btn, margins(0, 3, 0, 3))
        }

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Ui.BG)
        scroll.addView(col)
        setContentView(scroll)
        firstBtn?.requestFocus()
    }

    private fun margins(l: Int, t: Int, r: Int, b: Int): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.setMargins(Ui.dp(this, l), Ui.dp(this, t), Ui.dp(this, r), Ui.dp(this, b))
        return p
    }
}
