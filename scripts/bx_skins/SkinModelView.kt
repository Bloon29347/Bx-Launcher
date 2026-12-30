package com.movtery.zalithlauncher.ui.skin

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/** 3D preview of a player skin. Drag sideways to turn it 360°. */
class SkinModelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint()
    private val path = Path()
    private var quads: List<SkinGeometry.Quad> = emptyList()
    private var screen = FloatArray(0)
    private var order = LongArray(0)
    var yaw = 0.45f
    var draggable = true
    private var pitch = 0.12f
    private var lastX = 0f
    private var lastY = 0f

    fun setModel(skin: Bitmap, slim: Boolean, cape: Bitmap?) {
        quads = SkinGeometry.build(BitmapTexture(skin), slim, cape?.let { BitmapTexture(it) })
        screen = FloatArray(quads.size * 8)
        order = LongArray(quads.size)
        invalidate()
    }

    private class BitmapTexture(private val bitmap: Bitmap) : SkinGeometry.Texture {
        override fun width() = bitmap.width
        override fun height() = bitmap.height
        override fun pixel(x: Int, y: Int) = bitmap.getPixel(x, y)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (quads.isEmpty()) return
        val scale = min(width / 22f, height / 37f)
        val count = SkinGeometry.project(quads, yaw, pitch, scale, width / 2f, height / 2f, screen, order)
        for (i in 0 until count) {
            val n = order[i].toInt()
            val o = n * 8
            path.rewind()
            path.moveTo(screen[o], screen[o + 1])
            path.lineTo(screen[o + 2], screen[o + 3])
            path.lineTo(screen[o + 4], screen[o + 5])
            path.lineTo(screen[o + 6], screen[o + 7])
            path.close()
            paint.color = quads[n].color
            paint.style = Paint.Style.FILL_AND_STROKE
            paint.strokeWidth = 0.6f // hides hairline gaps between texels
            canvas.drawPath(path, paint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!draggable) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_MOVE -> {
                yaw += (event.x - lastX) * 0.012f
                pitch = (pitch + (event.y - lastY) * 0.006f).coerceIn(-0.6f, 0.6f)
                invalidate()
            }
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}
