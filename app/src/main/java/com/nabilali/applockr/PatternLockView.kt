package com.nabilali.applockr

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

class PatternLockView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val points = mutableListOf<Int>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var onPatternComplete: ((List<Int>) -> Unit)? = null

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val spacingX = width / 4f
        val spacingY = height / 4f
        val centers = (0..8).map { i -> Pair(spacingX * ((i % 3) + 1), spacingY * ((i / 3) + 1)) }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = 0xFF94A3B8.toInt()
        if (points.size > 1) {
            val path = Path()
            points.forEachIndexed { index, point ->
                val p = centers[point]
                if (index == 0) path.moveTo(p.first, p.second) else path.lineTo(p.first, p.second)
            }
            canvas.drawPath(path, paint)
        }
        centers.forEachIndexed { index, p ->
            paint.style = Paint.Style.FILL
            paint.color = if (index in points) 0xFF38BDF8.toInt() else 0xFFE2E8F0.toInt()
            canvas.drawCircle(p.first, p.second, 17f, paint)
            if (index in points) {
                paint.color = 0xFF0F172A.toInt()
                canvas.drawCircle(p.first, p.second, 6f, paint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val spacingX = width / 4f
        val spacingY = height / 4f
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val col = (event.x / spacingX).toInt() - 1
                val row = (event.y / spacingY).toInt() - 1
                if (col in 0..2 && row in 0..2) {
                    val index = row * 3 + col
                    val cx = spacingX * (col + 1)
                    val cy = spacingY * (row + 1)
                    if (hypot(event.x - cx, event.y - cy) < spacingX * 0.48f && index !in points) {
                        points.add(index)
                        invalidate()
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                onPatternComplete?.invoke(points.toList())
                return true
            }
        }
        return true
    }

    fun clearPattern() { points.clear(); invalidate() }
}
