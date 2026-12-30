package com.avatar1dev.remember

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

// Pip the pangolin, drawn as a small doodle inside a 140 x 96 box.
object PipArt {
    const val MOOD_HAPPY = 0
    const val MOOD_WAITING = 1
    const val MOOD_SLEEP = 2
    const val MOOD_SHRUG = 3
    const val BOX_W = 140f
    const val BOX_H = 96f

    private val ORANGE = 0xFFE8933A.toInt()
    private val DARK = 0xFFC4652A.toInt()
    private val CREAM = 0xFFF7CC7A.toInt()
    private val INK = 0xFF3B2414.toInt()
    private val CHEEK = 0x55FF6A8A.toInt()
    private val BELLY_LINE = 0x44A8551A.toInt()

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val tail = Path()
    private val tmp = RectF()

    // Draws Pip with the top-left of the 140 x 96 box at (left, top), scaled by `scale`.
    fun draw(canvas: Canvas, left: Float, top: Float, scale: Float, mood: Int = MOOD_HAPPY) {
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        drawPip(canvas, mood)
        canvas.restore()
    }

    private fun drawPip(canvas: Canvas, mood: Int) {
        // Curled tail behind the body.
        stroke.color = DARK
        stroke.strokeWidth = 11f
        tail.reset()
        tail.moveTo(46f, 66f)
        tail.cubicTo(30f, 72f, 16f, 60f, 13f, 44f)
        canvas.drawPath(tail, stroke)
        canvas.drawCircle(13f, 43f, 6f, fill.apply { color = DARK })

        // Feet.
        fill.color = DARK
        canvas.drawOval(RectF(44f, 78f, 66f, 90f), fill)
        canvas.drawOval(RectF(88f, 70f, 106f, 82f), fill)

        // Body, belly.
        fill.color = ORANGE
        canvas.drawOval(RectF(34f, 34f, 112f, 86f), fill)
        fill.color = CREAM
        canvas.drawOval(RectF(44f, 56f, 102f, 84f), fill)

        // Scales on the back.
        stroke.color = DARK
        stroke.strokeWidth = 2.4f
        canvas.drawArc(RectF(46f, 34f, 72f, 54f), 200f, 120f, false, stroke)
        canvas.drawArc(RectF(64f, 30f, 90f, 50f), 200f, 120f, false, stroke)
        canvas.drawArc(RectF(82f, 30f, 104f, 48f), 210f, 100f, false, stroke)

        // Belly lines.
        stroke.color = BELLY_LINE
        stroke.strokeWidth = 2f
        canvas.drawLine(54f, 68f, 88f, 68f, stroke)
        canvas.drawLine(58f, 75f, 84f, 75f, stroke)

        // Ear.
        fill.color = DARK
        canvas.drawCircle(104f, 30f, 6.5f, fill)

        // Head and snout.
        fill.color = ORANGE
        canvas.drawCircle(108f, 46f, 15f, fill)
        stroke.color = ORANGE
        stroke.strokeWidth = 9f
        canvas.drawLine(119f, 49f, 131f, 52f, stroke)
        fill.color = INK
        canvas.drawCircle(133f, 52f, 2.2f, fill)

        // Eye.
        if (mood == MOOD_SLEEP) {
            stroke.color = INK
            stroke.strokeWidth = 2.2f
            canvas.drawArc(RectF(107f, 38f, 117f, 46f), 200f, 140f, false, stroke)
        } else {
            fill.color = INK
            canvas.drawCircle(112f, 42f, 2.8f, fill)
            fill.color = Color.WHITE
            canvas.drawCircle(113f, 41f, 0.9f, fill)
        }

        // Cheek.
        fill.color = CHEEK
        canvas.drawCircle(105f, 50f, 3.4f, fill)

        // Small mood marks above the head.
        when (mood) {
            MOOD_WAITING -> {
                stroke.color = Color.WHITE
                stroke.strokeWidth = 2f
                canvas.drawLine(116f, 30f, 128f, 30f, stroke)
            }
            MOOD_SHRUG -> {
                fill.color = Color.WHITE
                canvas.drawCircle(120f, 28f, 2f, fill)
                canvas.drawCircle(126f, 28f, 2f, fill)
                canvas.drawCircle(132f, 28f, 2f, fill)
            }
            MOOD_HAPPY -> {
                stroke.color = 0xFFFFE08A.toInt()
                stroke.strokeWidth = 2.2f
                canvas.drawLine(126f, 24f, 126f, 34f, stroke)
                canvas.drawLine(121f, 29f, 131f, 29f, stroke)
            }
        }
    }
}
