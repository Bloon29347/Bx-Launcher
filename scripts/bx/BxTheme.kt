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
        "Rojo" to "#FF5C6C", "Rosa" to "#FF7AD1", "Blanco" to "#F2F2F7",
        "Índigo" to "#6C7BFF", "Turquesa" to "#2DD4BF", "Lima" to "#B8F24A",
        "Dorado" to "#E8B64C", "Coral" to "#FF7F6E", "Lavanda" to "#D6C2FF"
    )

    /** name to (accent, panel opacity, corner radius) */
    val schemes = listOf(
        "Original" to Triple("", "", ""),
        "Galaxia" to Triple("#B08CFF", "40", "28"),
        "Océano" to Triple("#5AA9FF", "60", "20"),
        "Bosque" to Triple("#62E58A", "60", "14"),
        "Atardecer" to Triple("#FF9A45", "40", "32"),
        "Sakura" to Triple("#FF7AD1", "40", "36"),
        "Carmesí" to Triple("#FF5C6C", "80", "8"),
        "Cristal" to Triple("#F2F2F7", "20", "28")
    )

    /** name to "startColor,endColor" */
    val titleStyles = listOf(
        "Galaxia" to "", "Hielo" to "#FFFFFF,#7FD4FF", "Fuego" to "#FFE27A,#FF5C6C",
        "Esmeralda" to "#D9FFE8,#2DD4BF", "Sakura" to "#FFFFFF,#FF7AD1", "Blanco" to "#FFFFFF,#FFFFFF"
    )

    private fun styleTitle(title: TextView) {
        val size = BxPrefs.get("titleSize").toFloatOrNull() ?: 30f
        title.visibility = if (size == 0f) View.GONE else View.VISIBLE
        title.text = BxPrefs.get("titleText").ifEmpty { "Bx Launcher" }
        title.textSize = size
        title.typeface = android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.ITALIC)
        title.letterSpacing = 0.06f
        val pair = BxPrefs.get("titleStyle").ifEmpty { "#FFFFFF,#C49BFF" }.split(",")
        title.setTextColor(Color.WHITE)
        title.paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, title.textSize * 1.2f,
            Color.parseColor(pair[0]), Color.parseColor(pair[1]), android.graphics.Shader.TileMode.CLAMP)
        title.setShadowLayer(18f, 0f, 4f, Color.argb(200, 60, 20, 110))
        title.invalidate()
    }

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
        val corner = BxPrefs.get("corner").toFloatOrNull()
        // Panel colour comes from BxTint; here only the custom opacity and corners.
        val tint = Color.argb((opacity ?: 45) * 255 / 100, 40, 30, 66)
        val custom = opacity != null || corner != null
        listOf(R.id.bx_top_bar to 32f, R.id.version to 28f).forEach { (id, radius) ->
            val view = root.findViewById<View>(id) ?: return@forEach
            if (view.getTag(R.id.bx_tint_original) == null) view.setTag(R.id.bx_tint_original, view.background)
            if (custom) panel(view, tint, corner ?: radius)
            else view.background = view.getTag(R.id.bx_tint_original) as? android.graphics.drawable.Drawable
            view.setTag(R.id.bx_tint, null)
        }
        val dark = accent != null && Color.luminance(accent) > 0.3f
        root.findViewById<TextView>(R.id.play_button)?.setTextColor(if (dark) Color.rgb(22, 13, 43) else Color.WHITE)
        root.findViewById<TextView>(R.id.bx_title)?.let { styleTitle(it) }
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
