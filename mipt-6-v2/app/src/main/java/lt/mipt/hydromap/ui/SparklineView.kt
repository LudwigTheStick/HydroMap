package lt.mipt.hydromap.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

/** Paprastas linijinis vandens lygio grafikas be išorinių bibliotekų. */
class SparklineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2.5f * density
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
        color = 0xFF00838F.toInt()
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; color = 0x3300838F
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00838F.toInt() }

    var values: List<Double> = emptyList()
        set(v) { field = v; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.size < 2) return
        val pad = 4 * density
        val w = width - 2 * pad; val h = height - 2 * pad
        val min = values.min(); val max = values.max()
        val span = (max - min).takeIf { it > 0.0 } ?: 1.0
        fun x(i: Int) = pad + w * i / (values.size - 1)
        fun y(v: Double) = (pad + h - h * (v - min) / span).toFloat()

        val path = Path().apply {
            moveTo(x(0), y(values[0]))
            for (i in 1 until values.size) lineTo(x(i), y(values[i]))
        }
        val area = Path(path).apply {
            lineTo(x(values.size - 1), pad + h); lineTo(x(0), pad + h); close()
        }
        canvas.drawPath(area, fill)
        canvas.drawPath(path, line)
        canvas.drawCircle(x(values.size - 1), y(values.last()), 3.5f * density, dot)
    }
}
