package com.avatar1dev.remember

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

// One stone on the Old Road map.
data class TrailStone(
    val day: Long,
    val dayNumber: Int,
    val state: Int,
    val done: Int,
    val total: Int,
    val gate: Boolean
)

// Hand-drawn jungle map for one chapter: 15 stones on a winding path, from the bottom
// of the picture up to the gate. Green = all done, amber = missed some, grey = rest day,
// dashed = still ahead, orange ring + Pip = today. Tap a stone to see its day.
class TrailMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onStoneTap: ((Long) -> Unit)? = null

    var chapterTitle: String = ""
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var selectedDay: Long = 0L
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var todayDay: Long = 0L
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private var stones: List<TrailStone> = emptyList()
    private val pts = ArrayList<FloatArray>()
    private var stoneR = 0f

    init {
        isClickable = true
        contentDescription = context.getString(R.string.cd_trail_map)
    }

    fun setStones(list: List<TrailStone>) {
        stones = list
        pts.clear()
        stoneR = 0f
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val d = resources.displayMetrics.density
        val wantW = (320 * d).toInt()
        val wantH = (344 * d).toInt()
        val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) wantW
        else resolveSize(wantW, widthMeasureSpec)
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) wantH
        else resolveSize(wantH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity

    private fun layoutPoints(w: Float, h: Float, d: Float, left: Float, right: Float, top: Float, bottom: Float) {
        val cols = 5
        val n = stones.size
        val rows = (n + cols - 1) / cols
        val xLeft = left + 36 * d
        val xRight = right - 36 * d
        val yTop = top + 62 * d
        val yBottom = bottom - 38 * d
        val rowGap = if (rows > 1) (yBottom - yTop) / (rows - 1) else 0f
        val colGap = (xRight - xLeft) / (cols - 1)
        stoneR = min(15.5f * d, colGap * 0.30f)
        pts.clear()
        for (i in 0 until n) {
            val r = i / cols
            val c = i % cols
            val cnt = min(cols, n - r * cols)
            val step = if (cnt > 1) (xRight - xLeft) / (cnt - 1) else 0f
            val x = if (r % 2 == 0) xLeft + c * step else xRight - c * step
            val y = yBottom - r * rowGap
            pts.add(floatArrayOf(x, y))
        }
    }

    private fun addQuad(p: Path, a: FloatArray, b: FloatArray, bulge: Float) {
        val dx = b[0] - a[0]
        val dy = b[1] - a[1]
        val len = hypot(dx, dy)
        if (len < 0.01f) {
            p.lineTo(b[0], b[1])
            return
        }
        val nx = -dy / len
        val ny = dx / len
        p.quadTo((a[0] + b[0]) / 2f + nx * bulge, (a[1] + b[1]) / 2f + ny * bulge, b[0], b[1])
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val left = 6 * d
        val top = 6 * d
        val right = w - 6 * d
        val bottom = h - 6 * d
        val radius = 22 * d

        canvas.drawRoundRect(left, top, right, bottom, radius, radius, frameFill)
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, frameStroke)

        val clip = Path()
        clip.addRoundRect(RectF(left, top, right, bottom), radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)

        // Deep jungle blobs behind the trail.
        blob.color = 0xFF17352B.toInt()
        canvas.drawCircle(left + 30 * d, bottom - 46 * d, 62 * d, blob)
        canvas.drawCircle(right - 26 * d, top + 60 * d, 58 * d, blob)
        canvas.drawCircle(right - 70 * d, bottom - 20 * d, 44 * d, blob)
        canvas.drawCircle(left + 58 * d, top + 26 * d, 40 * d, blob)

        // Fireflies.
        firefly.color = 0xCCFFE08A.toInt()
        for (i in 0 until 14) {
            val fx = left + (((i * 37 + 11) % 97) / 97f) * (right - left)
            val fy = top + (((i * 53 + 23) % 89) / 89f) * (bottom - top)
            canvas.drawCircle(fx, fy, (1.1f + (i % 3) * 0.45f) * d, firefly)
        }

        val n = stones.size
        if (n == 0) {
            canvas.restore()
            return
        }
        layoutPoints(w, h, d, left, right, top, bottom)

        // Trail path: walked part, the road ahead (dashed) and a faint outline behind both.
        val colGap = (right - left - 72 * d) / 4f
        val full = Path()
        val walked = Path()
        val future = Path()
        full.moveTo(pts[0][0], pts[0][1])
        val firstWalked = stones[0].state != TrailMapView.STATE_FUTURE
        if (firstWalked) walked.moveTo(pts[0][0], pts[0][1])
        for (i in 1 until n) {
            val a = pts[i - 1]
            val b = pts[i]
            val sameRow = (i % 5) != 0
            val bulge = if (sameRow) {
                (if (i % 2 == 0) 1f else -1f) * colGap * 0.24f
            } else {
                (if ((i / 5) % 2 == 1) 1f else -1f) * colGap * 0.22f
            }
            addQuad(full, a, b, bulge)
            val aWalked = stones[i - 1].state != TrailMapView.STATE_FUTURE
            val bWalked = stones[i].state != TrailMapView.STATE_FUTURE
            if (aWalked && bWalked) {
                addQuad(walked, a, b, bulge)
            } else if (bWalked) {
                // Only possible at the very start; keep the walked path connected.
                walked.moveTo(a[0], a[1])
                addQuad(walked, a, b, bulge)
            } else {
                if (aWalked) future.moveTo(a[0], a[1])
                addQuad(future, a, b, bulge)
            }
        }

        pathPaint.pathEffect = null
        pathPaint.color = 0xFF0E1F19.toInt()
        pathPaint.strokeWidth = 7.5f * d
        canvas.drawPath(full, pathPaint)

        pathPaint.color = 0xFF3C8C6A.toInt()
        pathPaint.strokeWidth = 4.2f * d
        canvas.drawPath(walked, pathPaint)

        dashPaint.color = 0xFF48655A.toInt()
        dashPaint.strokeWidth = 3.2f * d
        canvas.drawPath(future, dashPaint)

        // Stones.
        for (i in 0 until n) drawStone(canvas, i, d)

        // Selected ring.
        val sel = stones.indexOfFirst { it.day == selectedDay }
        if (sel >= 0) {
            ringPaint.color = 0xFFFFFFFF.toInt()
            ringPaint.strokeWidth = 2.2f * d
            canvas.drawCircle(pts[sel][0], pts[sel][1], stoneR + 6.5f * d, ringPaint)
        }

        // Pip stands on today's stone.
        val todayIdx = stones.indexOfFirst { it.day == todayDay && it.state == TrailMapView.STATE_TODAY }
        if (todayIdx >= 0) {
            val s = stoneR * 3.3f / PipArt.BOX_W
            val px = pts[todayIdx][0] - PipArt.BOX_W * s / 2f
            val py = pts[todayIdx][1] - stoneR * 0.7f - 86f * s
            PipArt.draw(canvas, px, py, s, PipArt.MOOD_HAPPY)
        }

        // Chapter title.
        titlePaint.color = 0xFFEAF3EE.toInt()
        canvas.drawText(chapterTitle, left + 16 * d, top + 25 * d, titlePaint)

        canvas.restore()
    }

    private fun drawStone(canvas: Canvas, i: Int, d: Float) {
        val s = stones[i]
        val x = pts[i][0]
        val y = pts[i][1]
        val r = stoneR
        val today = s.day == todayDay
        val gate = s.gate || s.state == TrailMapView.STATE_GATE

        if (gate) {
            val gr = r + 2.5f * d
            gatePath.reset()
            gatePath.moveTo(x, y - gr)
            gatePath.lineTo(x + gr, y)
            gatePath.lineTo(x, y + gr)
            gatePath.lineTo(x - gr, y)
            gatePath.close()
            when (s.state) {
                TrailMapView.STATE_FUTURE -> {
                    fillPaint.color = 0xFF14251E.toInt()
                    canvas.drawPath(gatePath, fillPaint)
                    gateStroke.pathEffect = dash
                    gateStroke.color = 0xFF8A7434.toInt()
                    canvas.drawPath(gatePath, gateStroke)
                }
                TrailMapView.STATE_REST -> {
                    fillPaint.color = 0xFF3A4A43.toInt()
                    canvas.drawPath(gatePath, fillPaint)
                    gateStroke.pathEffect = null
                    gateStroke.color = 0xFFB9A15A.toInt()
                    canvas.drawPath(gatePath, gateStroke)
                }
                else -> {
                    fillPaint.color = 0xFFFFD166.toInt()
                    canvas.drawPath(gatePath, fillPaint)
                    gateStroke.pathEffect = null
                    gateStroke.color = 0xFFB98A1E.toInt()
                    canvas.drawPath(gatePath, gateStroke)
                }
            }
            if (s.state == TrailMapView.STATE_PARTIAL || s.state == TrailMapView.STATE_TODAY) {
                if (s.total > 0) {
                    smallPaint.color = 0xFF3B2A05.toInt()
                    canvas.drawText(s.done.toString() + "/" + s.total.toString(), x, y + sp(3.4f), smallPaint)
                }
            } else if (s.state == TrailMapView.STATE_DONE) {
                drawCheck(canvas, x, y, r * 0.62f, 0xFF3B2A05.toInt(), 2.4f * d)
            }
            if (today) {
                ringPaint.color = 0xFFFF6A3D.toInt()
                ringPaint.strokeWidth = 2.6f * d
                canvas.drawCircle(x, y, gr + 4.5f * d, ringPaint)
            }
            labelPaint.color = if (s.state == TrailMapView.STATE_FUTURE) 0xFF7E948B.toInt() else 0xFFD7E3DD.toInt()
            canvas.drawText(labelText(s), x, y + r + 17f * d, labelPaint)
            return
        }

        when (s.state) {
            TrailMapView.STATE_FUTURE -> {
                fillPaint.color = 0xFF14251E.toInt()
                canvas.drawCircle(x, y, r, fillPaint)
                stoneStroke.pathEffect = dash
                stoneStroke.color = 0xFF44594F.toInt()
                canvas.drawCircle(x, y, r, stoneStroke)
            }
            TrailMapView.STATE_REST -> {
                fillPaint.color = 0xFF35443E.toInt()
                canvas.drawCircle(x, y, r, fillPaint)
                stoneStroke.pathEffect = null
                stoneStroke.color = 0xFF6B7F76.toInt()
                canvas.drawCircle(x, y, r, stoneStroke)
                fillPaint.color = 0xFF8FA39A.toInt()
                canvas.drawCircle(x, y, r * 0.22f, fillPaint)
            }
            TrailMapView.STATE_PARTIAL -> {
                fillPaint.color = 0xFFFFB547.toInt()
                canvas.drawCircle(x, y, r, fillPaint)
                stoneStroke.pathEffect = null
                stoneStroke.color = 0xFFB87A1C.toInt()
                canvas.drawCircle(x, y, r, stoneStroke)
                if (s.total > 0) {
                    smallPaint.color = 0xFF3B2A05.toInt()
                    canvas.drawText(s.done.toString() + "/" + s.total.toString(), x, y + sp(3.4f), smallPaint)
                }
            }
            TrailMapView.STATE_DONE -> {
                fillPaint.color = 0xFF3DDC84.toInt()
                canvas.drawCircle(x, y, r, fillPaint)
                stoneStroke.pathEffect = null
                stoneStroke.color = 0xFF1E9E5A.toInt()
                canvas.drawCircle(x, y, r, stoneStroke)
                drawCheck(canvas, x, y, r * 0.55f, 0xFF0B3A22.toInt(), 2.4f * d)
            }
            else -> { // STATE_TODAY
                val base = when {
                    s.total == 0 -> 0xFFFF6A3D.toInt()
                    s.done >= s.total -> 0xFF3DDC84.toInt()
                    else -> 0xFFFFB547.toInt()
                }
                fillPaint.color = base
                canvas.drawCircle(x, y, r, fillPaint)
                if (s.total > 0) {
                    smallPaint.color = 0xFF2A1C05.toInt()
                    canvas.drawText(s.done.toString() + "/" + s.total.toString(), x, y + sp(3.4f), smallPaint)
                } else {
                    fillPaint.color = 0xFFFFF1E6.toInt()
                    canvas.drawCircle(x, y, r * 0.2f, fillPaint)
                }
                ringPaint.color = 0xFFFF6A3D.toInt()
                ringPaint.strokeWidth = 2.6f * d
                canvas.drawCircle(x, y, r + 4.5f * d, ringPaint)
            }
        }
        labelPaint.color = if (s.state == TrailMapView.STATE_FUTURE) 0xFF7E948B.toInt() else 0xFFD7E3DD.toInt()
        canvas.drawText(labelText(s), x, y + r + 17f * d, labelPaint)
    }

    private fun labelText(s: TrailStone): String = if (s.day == todayDay) "Today" else "D" + s.dayNumber

    private fun drawCheck(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, width: Float) {
        checkPaint.color = color
        checkPaint.strokeWidth = width
        checkPath.reset()
        checkPath.moveTo(x - r * 0.9f, y + r * 0.05f)
        checkPath.lineTo(x - r * 0.2f, y + r * 0.65f)
        checkPath.lineTo(x + r * 0.95f, y - r * 0.6f)
        canvas.drawPath(checkPath, checkPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                if (pts.size == stones.size) {
                    var best = -1
                    var bestDist = Float.MAX_VALUE
                    for (i in pts.indices) {
                        val dist = hypot(event.x - pts[i][0], event.y - pts[i][1])
                        if (dist < bestDist) {
                            bestDist = dist
                            best = i
                        }
                    }
                    if (best >= 0 && bestDist <= stoneR + 14f * resources.displayMetrics.density) {
                        performClick()
                        onStoneTap?.invoke(stones[best].day)
                        return true
                    }
                }
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private val frameFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF0F2019.toInt()
    }
    private val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * resources.displayMetrics.density
        color = 0xFF24443A.toInt()
    }
    private val blob = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val firefly = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dash = DashPathEffect(floatArrayOf(6f * resources.displayMetrics.density, 5f * resources.displayMetrics.density), 0f)
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        pathEffect = dash
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stoneStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * resources.displayMetrics.density
    }
    private val gateStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 2f * resources.displayMetrics.density
    }
    private val gatePath = Path()
    private val checkPath = Path()
    private val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(10.5f)
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(10f)
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(13f)
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        letterSpacing = 0.06f
    }

    companion object {
        const val STATE_FUTURE = 0
        const val STATE_REST = 1
        const val STATE_PARTIAL = 2
        const val STATE_DONE = 3
        const val STATE_TODAY = 4
        const val STATE_GATE = 5
    }
}
