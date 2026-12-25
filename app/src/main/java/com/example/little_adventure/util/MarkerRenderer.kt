package com.example.little_adventure.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import com.example.little_adventure.R
import com.example.little_adventure.model.PlaceCategory
import com.example.little_adventure.ui.PlaceUi
import kotlin.math.roundToInt

/**
 * Рисует метки на карте без отдельных drawable на каждый цвет:
 * цветной пин категории, янтарный «рядом» и бирюзовый с галочкой «получено».
 */
object MarkerRenderer {

    private const val NEAR_HALO = 0x33F59E0B

    fun render(
        context: Context,
        category: PlaceCategory,
        visited: Boolean,
        near: Boolean,
        sizeDp: Int = 46
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (sizeDp * density).roundToInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        val w = size.toFloat()
        val cx = w / 2f
        val cy = w * 0.42f
        val radius = w * 0.29f
        val tipY = w * 0.94f
        val outline = w * 0.055f

        val color = when {
            visited -> ContextCompat.getColor(context, R.color.brand_teal)
            near -> ContextCompat.getColor(context, R.color.brand_amber)
            else -> PlaceUi.categoryColor(context, category)
        }

        if (near && !visited) {
            paint.color = NEAR_HALO
            canvas.drawCircle(cx, cy, radius * 1.9f, paint)
        }

        // Белая обводка: те же фигуры, только чуть больше
        paint.color = Color.WHITE
        drawPin(canvas, paint, cx, cy, radius + outline, tipY + outline * 2f)
        paint.color = color
        drawPin(canvas, paint, cx, cy, radius, tipY)

        if (visited) {
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.strokeWidth = w * 0.075f
            paint.color = Color.WHITE
            val check = Path().apply {
                moveTo(cx - radius * 0.42f, cy + radius * 0.02f)
                lineTo(cx - radius * 0.10f, cy + radius * 0.34f)
                lineTo(cx + radius * 0.46f, cy - radius * 0.32f)
            }
            canvas.drawPath(check, paint)
            paint.style = Paint.Style.FILL
        } else {
            paint.color = Color.WHITE
            canvas.drawCircle(cx, cy, radius * 0.30f, paint)
        }

        return bitmap
    }

    /** Круглый бейдж кластера с числом точек. */
    fun cluster(context: Context, count: Int, sizeDp: Int = 44): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (sizeDp * density).roundToInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val w = size.toFloat()
        val radius = w * 0.42f

        paint.color = Color.WHITE
        canvas.drawCircle(w / 2f, w / 2f, radius + w * 0.045f, paint)
        paint.color = ContextCompat.getColor(context, R.color.brand_teal)
        canvas.drawCircle(w / 2f, w / 2f, radius, paint)

        val text = count.toString()
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = w * when {
            text.length >= 3 -> 0.30f
            text.length == 2 -> 0.36f
            else -> 0.42f
        }
        val metrics = paint.fontMetrics
        canvas.drawText(text, w / 2f, w / 2f - (metrics.ascent + metrics.descent) / 2f, paint)
        return bitmap
    }

    private fun drawPin(canvas: Canvas, paint: Paint, cx: Float, cy: Float, radius: Float, tipY: Float) {
        val path = Path().apply {
            moveTo(cx, tipY)
            lineTo(cx - radius * 0.86f, cy + radius * 0.30f)
            lineTo(cx + radius * 0.86f, cy + radius * 0.30f)
            close()
        }
        canvas.drawPath(path, paint)
        canvas.drawCircle(cx, cy, radius, paint)
    }
}
