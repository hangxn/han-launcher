package app.lws.launcherc.han

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * Wraps an icon drawable and clips it to a rounded rectangle whose
 * corner radius is [cornerPercent] % of the icon size (0 = square,
 * 50 = circle). Used by the icon corner-radius slider; when the
 * slider is at "system shape" this wrapper is not applied at all.
 */
class HanIconClipDrawable(
    private val inner: Drawable,
    private val cornerPercent: Int,
) : Drawable() {

    private val path = Path()
    private val rectF = RectF()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val radius = b.width() * cornerPercent.coerceIn(0, 50) / 100f
        rectF.set(b)
        path.reset()
        path.addRoundRect(rectF, radius, radius, Path.Direction.CW)
        val save = canvas.save()
        canvas.clipPath(path)
        inner.bounds = b
        inner.draw(canvas)
        canvas.restoreToCount(save)
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        inner.bounds = bounds
    }

    override fun setAlpha(alpha: Int) {
        inner.alpha = alpha
    }

    override fun getAlpha(): Int = inner.alpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        inner.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun isStateful(): Boolean = inner.isStateful

    override fun onStateChange(state: IntArray): Boolean = inner.setState(state)

    override fun onLevelChange(level: Int): Boolean {
        inner.level = level
        return true
    }

    override fun getIntrinsicWidth(): Int = inner.intrinsicWidth
    override fun getIntrinsicHeight(): Int = inner.intrinsicHeight
}
