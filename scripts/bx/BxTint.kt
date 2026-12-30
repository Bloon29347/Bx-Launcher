package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PorterDuff
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import com.movtery.zalithlauncher.R

/**
 * Applies the chosen colour to every panel and button of the launcher. SRC_ATOP keeps each
 * background's shape and transparency, and removing the tint restores the original look.
 */
object BxTint {
    private fun accent(): Int? = runCatching { Color.parseColor(BxPrefs.get("accent")) }.getOrNull()

    /** Call on every resume; views created later are painted on the next layout pass. */
    @JvmStatic
    fun install(activity: Activity) {
        val root = activity.findViewById<View>(android.R.id.content) ?: return
        var color = accent()
        paint(root, color)
        if (root.getTag(R.id.bx_tint_listener) == null) {
            val listener = ViewTreeObserver.OnGlobalLayoutListener { paint(root, color) }
            root.setTag(R.id.bx_tint_listener, listener)
            root.viewTreeObserver.addOnGlobalLayoutListener(listener)
        }
        // Choosing a colour in Settings repaints at once.
        BxPrefs.onChange = {
            root.post {
                color = accent()
                root.viewTreeObserver.removeOnGlobalLayoutListener(
                    root.getTag(R.id.bx_tint_listener) as ViewTreeObserver.OnGlobalLayoutListener)
                root.setTag(R.id.bx_tint_listener, null)
                install(activity)
            }
        }
    }

    private fun paint(view: View, accent: Int?) {
        if (view.id == R.id.background_view) return
        if (view.background != null) {
            val wanted = accent?.let {
                val alpha = if (view.id == R.id.play_button) 235 else 130
                Color.argb(alpha, Color.red(it), Color.green(it), Color.blue(it))
            }
            if (view.getTag(R.id.bx_tint) != wanted) {
                view.backgroundTintMode = PorterDuff.Mode.SRC_ATOP
                view.backgroundTintList = wanted?.let { ColorStateList.valueOf(it) }
                view.setTag(R.id.bx_tint, wanted)
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) paint(view.getChildAt(index), accent)
        }
    }
}
