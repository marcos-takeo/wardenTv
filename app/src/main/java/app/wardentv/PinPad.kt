package app.wardentv

import android.content.Context
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/** D-pad friendly numeric keypad. Remote number keys work too. */
class PinPad(
    ctx: Context,
    title: String,
    private val onSubmit: (String) -> Unit
) : LinearLayout(ctx) {

    private val entry: TextView = Ui.label(ctx, "", 36f)
    private val message: TextView = Ui.label(ctx, "", 16f, Ui.RED)
    private val titleView: TextView = Ui.label(ctx, title, 26f)
    private val sb = StringBuilder()
    private var centerButton: android.view.View? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        titleView.gravity = Gravity.CENTER
        entry.gravity = Gravity.CENTER
        message.gravity = Gravity.CENTER
        addView(titleView)
        addView(entry, lp(0, 16, 0, 8))
        addView(message, lp(0, 0, 0, 12))

        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Clear", "0", "OK")
        for (r in 0 until 4) {
            val row = LinearLayout(ctx)
            row.orientation = HORIZONTAL
            for (cIdx in 0 until 3) {
                val k = keys[r * 3 + cIdx]
                val b = Ui.button(ctx, k, 24f) { press(k) }
                if (k == "5") centerButton = b
                val params = LayoutParams(Ui.dp(ctx, 96), Ui.dp(ctx, 64))
                params.setMargins(Ui.dp(ctx, 5), Ui.dp(ctx, 5), Ui.dp(ctx, 5), Ui.dp(ctx, 5))
                row.addView(b, params)
            }
            addView(row)
        }
        refresh()
    }

    private fun lp(l: Int, t: Int, r: Int, b: Int): LayoutParams {
        val p = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.setMargins(Ui.dp(context, l), Ui.dp(context, t), Ui.dp(context, r), Ui.dp(context, b))
        return p
    }

    private fun press(k: String) {
        when (k) {
            "Clear" -> { sb.setLength(0); message.text = "" }
            "OK" -> {
                if (sb.length < 4) message.text = "PIN must have at least 4 digits"
                else onSubmit(sb.toString())
            }
            else -> if (sb.length < 8) sb.append(k)
        }
        refresh()
    }

    private fun refresh() {
        entry.text = if (sb.isEmpty()) "- - - -" else "•".repeat(sb.length).toCharArray().joinToString(" ")
    }

    fun setMessage(m: String) { message.text = m }
    fun reset() { sb.setLength(0); refresh() }
    fun focusFirst() { centerButton?.requestFocus() }

    fun onKey(keyCode: Int): Boolean {
        val digit = when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> keyCode - KeyEvent.KEYCODE_0
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> keyCode - KeyEvent.KEYCODE_NUMPAD_0
            else -> -1
        }
        if (digit >= 0) { press(digit.toString()); return true }
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            if (sb.isNotEmpty()) sb.setLength(sb.length - 1)
            refresh(); return true
        }
        return false
    }
}
