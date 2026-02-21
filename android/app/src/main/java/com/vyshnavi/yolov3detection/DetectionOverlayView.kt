package com.vyshnavi.yolov3detection

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

data class DetectionResult(
    val label: String,
    val score: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/** Face recognition result: person name + box (normalized 0-1). */
data class FaceResult(val name: String, val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Draws bounding boxes and labels on top of camera preview.
 */
class DetectionOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val boxPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 5f
        isAntiAlias = true
    }
    private val textPaint = Paint().apply {
        color = Color.RED
        textSize = 48f
        isAntiAlias = true
        isFakeBoldText = true
    }
    private val textStrokePaint = Paint().apply {
        color = Color.BLACK
        textSize = 48f
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
        isFakeBoldText = true
    }
    private val textBgPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }
    private val faceBoxPaint = Paint().apply {
        color = Color.BLUE
        style = Paint.Style.STROKE
        strokeWidth = 5f
        isAntiAlias = true
    }
    private val faceTextPaint = Paint().apply {
        color = Color.CYAN
        textSize = 48f
        isAntiAlias = true
        isFakeBoldText = true
    }

    @Volatile
    var detections: List<DetectionResult> = emptyList()
        set(value) {
            field = value
            postInvalidate()
        }

    @Volatile
    var faceResults: List<FaceResult> = emptyList()
        set(value) {
            field = value
            postInvalidate()
        }

    /** Scale from model/image coordinates to this view size. Set by MainActivity. */
    var viewScaleX: Float = 1f
    var viewScaleY: Float = 1f
    var offsetX: Float = 0f
    var offsetY: Float = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val labelHeight = 56f
        for (d in detections) {
            val left = d.left * viewScaleX + offsetX
            val top = d.top * viewScaleY + offsetY
            val right = d.right * viewScaleX + offsetX
            val bottom = d.bottom * viewScaleY + offsetY
            canvas.drawRect(RectF(left, top, right, bottom), boxPaint)
            val labelText = "${d.label} ${(d.score * 100).toInt()}%"
            val textWidth = textPaint.measureText(labelText).coerceAtLeast(1f)
            val pad = 12f
            canvas.drawRect(left, top - labelHeight, left + textWidth + pad * 2, top, textBgPaint)
            val textY = top - 14f
            canvas.drawText(labelText, left + pad, textY, textStrokePaint)
            canvas.drawText(labelText, left + pad, textY, textPaint)
        }
        for (f in faceResults) {
            val left = f.left * viewScaleX + offsetX
            val top = f.top * viewScaleY + offsetY
            val right = f.right * viewScaleX + offsetX
            val bottom = f.bottom * viewScaleY + offsetY
            canvas.drawRect(RectF(left, top, right, bottom), faceBoxPaint)
            val nameText = "Name: ${f.name}"
            val pad = 12f
            canvas.drawRect(left, top - 56f, left + faceTextPaint.measureText(nameText) + pad * 2, top, textBgPaint)
            canvas.drawText(nameText, left + pad, top - 14f, faceTextPaint)
        }
    }
}
