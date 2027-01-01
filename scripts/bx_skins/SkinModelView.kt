package com.movtery.zalithlauncher.ui.skin

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 3D preview of a player skin. Drag sideways to turn it 360°.
 * Each face of the model is one textured quad (about 40 per frame instead of one path per texel).
 */
class SkinModelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint().apply { isFilterBitmap = false }
    private val matrix = Matrix()
    private val source = Rect()
    private val target = RectF()
    private val from = FloatArray(6)
    private val to = FloatArray(6)
    private val screen = Array(3) { FloatArray(2) }
    private var parts: List<Box> = emptyList()
    var yaw = 0.45f
    var draggable = true
    private var pitch = 0.12f
    private var lastX = 0f
    private var lastY = 0f

    private class Box(
        val texture: Bitmap, val cx: Float, val cy: Float, val w: Int, val h: Int, val d: Int,
        val u: Int, val v: Int, val ou: Int = -1, val ov: Int = -1, val cz: Float = 0f, val turned: Boolean = false
    ) {
        // Per face: texture rectangle and its top-left, top-right and bottom-left corners.
        fun faces(u: Int, v: Int, grow: Float): Array<Pair<IntArray, FloatArray>> {
            val x = w / 2f + grow
            val y = h / 2f + grow
            val z = d / 2f + grow
            return arrayOf(
                intArrayOf(u + d, v + d, w, h) to floatArrayOf(-x, y, z, x, y, z, -x, -y, z),
                intArrayOf(u + 2 * d + w, v + d, w, h) to floatArrayOf(x, y, -z, -x, y, -z, x, -y, -z),
                intArrayOf(u, v + d, d, h) to floatArrayOf(-x, y, -z, -x, y, z, -x, -y, -z),
                intArrayOf(u + d + w, v + d, d, h) to floatArrayOf(x, y, z, x, y, -z, x, -y, z),
                intArrayOf(u + d, v, w, d) to floatArrayOf(-x, y, -z, x, y, -z, -x, y, z),
                intArrayOf(u + d + w, v, w, d) to floatArrayOf(-x, -y, z, x, -y, z, -x, -y, -z)
            )
        }
        // Built once, not on every frame.
        val base by lazy { faces(u, v, 0f) }
        val outer by lazy { if (ou >= 0) faces(ou, ov, 0.35f) else null }
    }

    fun setModel(skin: Bitmap, slim: Boolean, cape: Bitmap?) {
        val modern = skin.height == skin.width
        val arm = if (slim && modern) 3 else 4
        val ax = 4f + arm / 2f
        val list = mutableListOf(
            Box(skin, 0f, 28f, 8, 8, 8, 0, 0, 32, 0),
            Box(skin, 0f, 18f, 8, 12, 4, 16, 16, if (modern) 16 else -1, 32),
            Box(skin, -ax, 18f, arm, 12, 4, 40, 16, if (modern) 40 else -1, 32),
            Box(skin, ax, 18f, arm, 12, 4, if (modern) 32 else 40, if (modern) 48 else 16, if (modern) 48 else -1, 48),
            Box(skin, -2f, 6f, 4, 12, 4, 0, 16, if (modern) 0 else -1, 32),
            Box(skin, 2f, 6f, 4, 12, 4, if (modern) 16 else 0, if (modern) 48 else 16, if (modern) 0 else -1, 48)
        )
        if (cape != null && cape.width >= 64) list.add(Box(cape, 0f, 16f, 10, 16, 1, 0, 0, cz = -2.8f, turned = true))
        parts = list
        invalidate()
    }

    private fun draw(canvas: Canvas, box: Box, faces: Array<Pair<IntArray, FloatArray>>, front: Boolean,
                     sy: Float, cy: Float, sp: Float, cp: Float, scale: Float) {
        val unit = box.texture.width / 64
        val flip = if (box.turned) -1f else 1f
        for ((uv, c) in faces) {
            for (i in 0..2) {
                val x = box.cx + flip * c[i * 3]
                val y = box.cy + c[i * 3 + 1] - 16f
                val z = box.cz + flip * c[i * 3 + 2]
                val rx = x * cy + z * sy
                val rz = -x * sy + z * cy
                screen[i][0] = width / 2f + rx * scale
                screen[i][1] = height / 2f - (y * cp - rz * sp) * scale
            }
            val cross = (screen[1][0] - screen[0][0]) * (screen[2][1] - screen[0][1]) -
                (screen[1][1] - screen[0][1]) * (screen[2][0] - screen[0][0])
            if ((cross > 0) != front) continue
            source.set(uv[0] * unit, uv[1] * unit, (uv[0] + uv[2]) * unit, (uv[1] + uv[3]) * unit)
            if (source.right > box.texture.width || source.bottom > box.texture.height) continue
            val sw = source.width().toFloat()
            val sh = source.height().toFloat()
            from[0] = 0f; from[1] = 0f; from[2] = sw; from[3] = 0f; from[4] = 0f; from[5] = sh
            for (i in 0..2) { to[i * 2] = screen[i][0]; to[i * 2 + 1] = screen[i][1] }
            matrix.setPolyToPoly(from, 0, to, 0, 3)
            target.set(0f, 0f, sw, sh)
            canvas.save()
            canvas.concat(matrix)
            canvas.drawBitmap(box.texture, source, target, paint)
            canvas.restore()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sy = sin(yaw)
        val cy = cos(yaw)
        val sp = sin(pitch)
        val cp = cos(pitch)
        val scale = min(width / 22f, height / 37f)
        // Far parts first, by the depth of their centre.
        parts.sortedBy { (it.cy - 16f) * sp + (-it.cx * sy + it.cz * cy) * cp }.forEach { box ->
            box.outer?.let { draw(canvas, box, it, false, sy, cy, sp, cp, scale) }
            draw(canvas, box, box.base, true, sy, cy, sp, cp, scale)
            box.outer?.let { draw(canvas, box, it, true, sy, cy, sp, cp, scale) }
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
                postInvalidateOnAnimation()
            }
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}
