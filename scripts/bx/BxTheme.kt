package com.movtery.zalithlauncher.ui.bx

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.utils.ZHTools

object BxTheme {
    val colors = listOf(
        "Original" to "", "Violeta" to "#B08CFF", "Azul" to "#5AA9FF", "Cian" to "#35E0E0",
        "Verde" to "#62E58A", "Amarillo" to "#FFD84D", "Naranja" to "#FF9A45",
        "Rojo" to "#FF5C6C", "Rosa" to "#FF7AD1", "Blanco" to "#F2F2F7"
    )

    private fun panel(view: View, color: Int, radius: Float) {
        view.background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius * view.resources.displayMetrics.density
            setStroke((view.resources.displayMetrics.density).toInt().coerceAtLeast(1), Color.argb(130, 255, 255, 255))
        }
    }

    /** Paints the home screen with the chosen accent and shows the social chip. */
    @JvmStatic
    fun applyHome(root: View) {
        val accent = runCatching { Color.parseColor(BxPrefs.get("accent")) }.getOrNull()
        val opacity = BxPrefs.get("opacity").toIntOrNull()
        if (accent != null || opacity != null) {
            val base = accent ?: Color.rgb(120, 90, 200)
            val alpha = (opacity ?: 45) * 255 / 100
            val tint = Color.argb(alpha, Color.red(base) / 3, Color.green(base) / 3, Color.blue(base) / 3)
            root.findViewById<View>(R.id.bx_top_bar)?.let { panel(it, tint, 32f) }
            root.findViewById<View>(R.id.version)?.let { panel(it, tint, 28f) }
        }
        if (accent != null) {
            root.findViewById<View>(R.id.play_button)?.let { panel(it, accent, 40f) }
            root.findViewById<TextView>(R.id.bx_title)?.setTextColor(accent)
        }
        root.findViewById<TextView>(R.id.bx_social)?.let { chip ->
            val name = BxPrefs.get("socialName")
            val url = BxPrefs.get("socialUrl")
            chip.visibility = if (name.isEmpty()) View.GONE else View.VISIBLE
            chip.text = name
            chip.setOnClickListener {
                if (url.startsWith("https://")) ZHTools.openLink(it.context, url)
            }
        }
    }
}
