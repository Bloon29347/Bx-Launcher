package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.feature.background.BackgroundManager
import com.movtery.zalithlauncher.feature.background.BackgroundType

/** Full themes: wallpaper plus accent colour. */
object BxThemes {
    class Theme(val id: String, val title: String, val image: Int, val accent: String, val style: Int)

    val all = listOf(
        Theme("end", "El End", R.drawable.bx_end, "", R.style.BxAccentEnd),
        Theme("blackhole", "Agujero negro", R.drawable.bx_theme_blackhole, "#E58A5C", R.style.BxAccentBlackhole),
        Theme("lake", "Lago dorado", R.drawable.bx_theme_lake, "#FFC857", R.style.BxAccentLake),
        Theme("valley", "Valle al atardecer", R.drawable.bx_theme_valley, "#9CCB6B", R.style.BxAccentValley),
        Theme("nebula", "Nebulosa", R.drawable.bx_theme_nebula, "#8FA2FF", R.style.BxAccentNebula)
    )

    @JvmStatic
    fun current(): Theme = all.firstOrNull { it.id == BxPrefs.get("bgTheme") } ?: all[0]

    @JvmStatic
    fun image(): Int = current().image

    /** Accent used by system dialogs and switches. */
    @JvmStatic
    fun applyStyle(activity: Activity) = activity.theme.applyStyle(current().style, true)

    fun select(theme: Theme) {
        BxPrefs.set("bgTheme", theme.id)
        BxPrefs.set("accent", theme.accent)
        BxPrefs.set("opacity", if (theme.accent.isEmpty()) "" else "30")
        BxPrefs.set("corner", "")
        // A custom menu image would hide the theme, so go back to "no custom image".
        val saved = BackgroundManager.properties
        BackgroundManager.saveProperties(BackgroundType.values().associateWith {
            if (it == BackgroundType.MAIN_MENU) BackgroundManager.NULL
            else saved.getProperty(it.name, BackgroundManager.NULL)
        })
    }

    /** The first-run install screen uses the same wallpaper, dimmed for reading. */
    @JvmStatic
    fun paintSplash(activity: Activity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) ?: return
        val picture = ContextCompat.getDrawable(activity, current().image) ?: return
        root.background = LayerDrawable(arrayOf(picture, ColorDrawable(Color.argb(150, 10, 8, 22))))
    }
}
