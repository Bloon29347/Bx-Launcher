package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Full screen theme picker: live preview, name, thumbnail strip and confirm button. */
class BxThemePickerActivity : Activity() {
    private var chosen = BxThemes.current()

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun label(value: String, size: Float) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(8f, 0f, 2f, Color.BLACK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString("chosen")?.let { id -> chosen = BxThemes.all.first { it.id == id } }
        val preview = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        val shade = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.argb(220, 8, 6, 20), Color.TRANSPARENT, Color.argb(120, 8, 6, 20)))
        }
        val name = label("", 30f)
        val use = label("Usar este tema", 14f).apply {
            gravity = Gravity.CENTER
            setShadowLayer(0f, 0f, 0f, 0)
            setPadding(dp(22), dp(14), dp(22), dp(14))
        }
        val strip = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val thumbs = mutableListOf<ImageView>()

        fun show() {
            preview.setImageResource(chosen.image)
            name.text = chosen.title
            val accent = Color.parseColor(chosen.accent.ifEmpty { "#B08CFF" })
            use.background = shape(accent, 30)
            use.setTextColor(Color.rgb(18, 12, 34))
            thumbs.forEachIndexed { index, thumb ->
                val selected = BxThemes.all[index] === chosen
                thumb.layoutParams = LinearLayout.LayoutParams(dp(if (selected) 96 else 48), dp(48))
                    .apply { marginEnd = dp(10) }
                thumb.foreground = if (selected) shape(Color.TRANSPARENT, 14).apply { setStroke(dp(3), Color.WHITE) } else null
            }
        }

        BxThemes.all.forEach { theme ->
            val thumb = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                // Small decode: the full wallpapers are large.
                setImageBitmap(BitmapFactory.decodeResource(resources, theme.image,
                    BitmapFactory.Options().apply { inSampleSize = 8 }))
                background = shape(Color.BLACK, 14)
                clipToOutline = true
                contentDescription = theme.title
                setOnClickListener { chosen = theme; show() }
            }
            thumbs.add(thumb)
            strip.addView(thumb)
        }

        use.setOnClickListener {
            BxThemes.select(chosen)
            if (BxVideoBackground.file(this).isFile) {
                Toast.makeText(this, "Tienes un vídeo de fondo: quítalo en Tema para ver la imagen", Toast.LENGTH_LONG).show()
            }
            finish()
        }

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(30), 0, dp(30), dp(20))
            addView(name)
            addView(LinearLayout(this@BxThemePickerActivity).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, 0)
                addView(HorizontalScrollView(this@BxThemePickerActivity).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(strip)
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(use)
            })
        }
        val close = label("✕", 18f).apply {
            gravity = Gravity.CENTER
            background = shape(Color.argb(90, 255, 255, 255), 22)
            contentDescription = "Cerrar"
            setOnClickListener { finish() }
        }
        setContentView(FrameLayout(this).apply {
            addView(preview, FrameLayout.LayoutParams(-1, -1))
            addView(shade, FrameLayout.LayoutParams(-1, -1))
            addView(label("¿Cómo quieres que se vea el launcher?", 17f),
                FrameLayout.LayoutParams(-2, -2).apply { setMargins(dp(30), dp(24), dp(80), 0) })
            addView(close, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.TOP or Gravity.END)
                .apply { setMargins(0, dp(14), dp(24), 0) })
            addView(bottom, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        })
        show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("chosen", chosen.id)
        super.onSaveInstanceState(outState)
    }
}
