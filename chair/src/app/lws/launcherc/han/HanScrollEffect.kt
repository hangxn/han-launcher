package app.lws.launcherc.han

import android.content.Context
import android.view.View
import kotlin.math.abs

/**
 * Han Launcher workspace page scroll transition effects (v2.2).
 * Own implementation: per-page View transforms driven by the signed
 * scroll progress p in [-1,1] from PagedView.getScrollProgress
 * (0 = centered, +1 = exited left, -1 = incoming from right).
 * Finger tracking stays 1:1; only the visual transform changes.
 */
object HanScrollEffect {

    fun reset(page: View) {
        page.rotation = 0f
        page.rotationX = 0f
        page.rotationY = 0f
        page.scaleX = 1f
        page.scaleY = 1f
        page.alpha = 1f
        page.translationX = 0f
        page.translationY = 0f
        page.translationZ = 0f
        if (page.width > 0) page.pivotX = page.width / 2f
        if (page.height > 0) page.pivotY = page.height / 2f
    }

    fun apply(context: Context, page: View, progress: Float, effect: String) {
        val p = progress.coerceIn(-1f, 1f)
        val a = abs(p)
        val w = page.width.toFloat()
        val h = page.height.toFloat()
        if (w <= 0f || h <= 0f || a < 0.001f) {
            reset(page)
            return
        }
        val density = context.resources.displayMetrics.density
        // Start from identity every frame so switching effects never
        // leaves stale transform components behind.
        reset(page)
        when (effect) {
            "pudar" -> page.alpha = 1f - 0.85f * a
            "zoom" -> {
                val s = 1f - 0.25f * a
                page.scaleX = s; page.scaleY = s
                page.alpha = 1f - 0.5f * a
            }
            "kartu" -> {
                val s = 1f - 0.12f * a
                page.scaleX = s; page.scaleY = s
                page.translationX = p * w * 0.30f
                page.alpha = 1f - 0.35f * a
                page.translationZ = (1f - a) * 8f * density
            }
            "kubus" -> {
                page.pivotX = if (p < 0f) 0f else w
                page.pivotY = h / 2f
                page.cameraDistance = 9000f * density
                page.rotationY = 90f * p
                page.alpha = 1f - 0.2f * a
            }
            "lipatan" -> {
                page.pivotX = if (p < 0f) 0f else w
                page.pivotY = h / 2f
                page.cameraDistance = 9000f * density
                page.rotationY = 55f * p
                page.scaleX = 1f - 0.08f * a
                page.alpha = 1f - 0.3f * a
            }
            "putar" -> {
                page.rotation = -12f * p
                page.translationY = a * a * h * 0.04f
                val s = 1f - 0.08f * a
                page.scaleX = s; page.scaleY = s
                page.alpha = 1f - 0.25f * a
            }
            else -> reset(page) // klasik
        }
    }
}
