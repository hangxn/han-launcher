package app.lws.launcherc.han

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/**
 * Efek Atmosfer: static ambient overlay over the wallpaper, under the
 * workspace icons. Own implementation; no per-frame work, no touches.
 * Presets: mati / redup (dim) / vignette / cahaya (top glow) / kabut
 * (frosted veil). Intensity from Han settings; B/W saver forces off.
 */
class HanAmbientView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0,
) : View(context, attrs, defStyle) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refresh()
    }

    fun refresh() {
        visibility = if (HanPrefs.atmosphere(context) == "mati" ||
            HanPrefs.bwSaverEnabled(context)) GONE else VISIBLE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val t = HanPrefs.atmosphereIntensity(context) / 100f
        val dark = HanGlass.isDark(context)
        when (HanPrefs.atmosphere(context)) {
            "redup" -> canvas.drawColor(Color.argb((t * 140).toInt(), 0, 0, 0))
            "kabut" -> {
                val c = if (dark) 20 else 245
                canvas.drawColor(Color.argb((t * 110).toInt(), c, c, c))
            }
            "cahaya" -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h * 0.55f,
                    Color.argb((t * 120).toInt(), 255, 255, 255),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h * 0.55f, paint)
                paint.shader = null
            }
            "vignette" -> {
                val radius = maxOf(w, h) * 0.75f
                paint.shader = RadialGradient(w / 2f, h / 2f, radius,
                    Color.TRANSPARENT,
                    Color.argb((t * 180).toInt(), 0, 0, 0),
                    Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null
            }
        }
    }
}
