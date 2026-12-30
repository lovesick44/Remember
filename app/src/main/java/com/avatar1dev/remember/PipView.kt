package com.avatar1dev.remember

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

// Small view that shows Pip. Set `mood` to one of PipArt.MOOD_*.
class PipView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    var mood: Int = PipArt.MOOD_HAPPY
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val scale = min(w / PipArt.BOX_W, h / PipArt.BOX_H)
        val left = (w - PipArt.BOX_W * scale) / 2f
        val top = (h - PipArt.BOX_H * scale) / 2f
        PipArt.draw(canvas, left, top, scale, mood)
    }
}
