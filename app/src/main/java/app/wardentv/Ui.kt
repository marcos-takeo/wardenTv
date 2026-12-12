package app.wardentv

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.widget.Button
import android.widget.TextView

object Ui {
    val BG: Int = 0xFF12141A.toInt()
    val BLUE: Int = 0xFF2F6FED.toInt()
    val GRAY: Int = 0xFF2B2F3A.toInt()
    val RED: Int = 0xFFFF8A80.toInt()
    val GREEN: Int = 0xFF81C784.toInt()

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    private fun rect(c: Context, color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(c, 10).toFloat()
    }

    fun button(c: Context, label: String, size: Float = 22f, onClick: () -> Unit): Button {
        val b = Button(c)
        b.text = label
        b.textSize = size
        b.isAllCaps = false
        b.setTextColor(Color.WHITE)
        val bg = StateListDrawable()
        bg.addState(intArrayOf(android.R.attr.state_focused), rect(c, BLUE))
        bg.addState(intArrayOf(android.R.attr.state_pressed), rect(c, BLUE))
        bg.addState(intArrayOf(), rect(c, GRAY))
        b.background = bg
        b.setOnClickListener { onClick() }
        return b
    }

    fun label(c: Context, s: String, size: Float, color: Int = Color.WHITE): TextView {
        val t = TextView(c)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        return t
    }
}
