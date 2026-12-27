package app.lws.launcherc.han

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.WindowManager

/**
 * Liquid-glass material for Han Launcher surfaces: layered translucent
 * gradient, 1dp specular highlight stroke, optional Material You tint, and
 * real window background blur on API 31+ where the surface allows it.
 * Below API 31 (or when glass is off) it degrades to a solid surface, so
 * performance never depends on per-frame blur.
 */
object HanGlass {

    fun isDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /** Material You accent (API 31+), black/white fallback below or when off. */
    fun accentColor(context: Context): Int {
        if (HanPrefs.bwSaverEnabled(context)) {
            return if (isDark(context)) Color.WHITE else Color.BLACK
        }
        if (HanPrefs.materialYouEnabled(context) && Build.VERSION.SDK_INT >= 31) {
            val resId = if (isDark(context)) {
                android.R.color.system_accent1_200
            } else {
                android.R.color.system_accent1_600
            }
            return context.getColor(resId)
        }
        return if (isDark(context)) Color.WHITE else Color.BLACK
    }

    private fun blend(base: Int, tint: Int, tintAlpha: Int): Int {
        val a = tintAlpha / 255f
        fun ch(c1: Int, c2: Int) = (c1 * (1 - a) + c2 * a).toInt().coerceIn(0, 255)
        return Color.rgb(
            ch(Color.red(base), Color.red(tint)),
            ch(Color.green(base), Color.green(tint)),
            ch(Color.blue(base), Color.blue(tint)),
        )
    }

    /**
     * Glass (or solid fallback) background drawable.
     * @param radiusDp corner radius
     * @param strength 0f..1f translucency strength of the glass tint
     */
    fun background(context: Context, radiusDp: Float, strength: Float = 1f): Drawable {
        val density = context.resources.displayMetrics.density
        val dark = isDark(context)
        val bw = HanPrefs.bwSaverEnabled(context)
        val glass = HanPrefs.glassEnabled(context) && !bw
        val accent = accentColor(context)

        val drawable = GradientDrawable()
        drawable.shape = GradientDrawable.RECTANGLE
        drawable.cornerRadius = radiusDp * density
        if (glass) {
            val base = if (dark) Color.rgb(28, 28, 32) else Color.rgb(245, 245, 248)
            val tinted = if (HanPrefs.materialYouEnabled(context)) {
                blend(base, accent, 36)
            } else {
                base
            }
            val topAlpha = (if (dark) 150 else 190) * strength
            val bottomAlpha = (if (dark) 105 else 150) * strength
            drawable.colors = intArrayOf(
                Color.argb(topAlpha.toInt(), Color.red(tinted), Color.green(tinted),
                    Color.blue(tinted)),
                Color.argb(bottomAlpha.toInt(), Color.red(tinted), Color.green(tinted),
                    Color.blue(tinted)),
            )
            drawable.orientation = GradientDrawable.Orientation.TOP_BOTTOM
            // Specular highlight edge, the defining liquid-glass cue.
            val strokeAlpha = if (dark) 110 else 160
            drawable.setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                Color.argb(strokeAlpha, 255, 255, 255),
            )
        } else {
            val solid = when {
                bw && dark -> Color.BLACK
                bw -> Color.WHITE
                dark -> Color.rgb(30, 30, 34)
                else -> Color.rgb(242, 242, 245)
            }
            drawable.setColor(solid)
            drawable.setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (dark) Color.argb(60, 255, 255, 255) else Color.argb(40, 0, 0, 0),
            )
        }
        return drawable
    }

    /**
     * Real backdrop blur behind the launcher window (API 31+). Applied while
     * the drawer/folder is open; cleared otherwise so the home screen stays
     * crisp and cheap. No-op below API 31 or when glass/B/W saver says so.
     */
    fun setWindowBlur(activity: Activity, enabled: Boolean) {
        if (Build.VERSION.SDK_INT < 31) return
        try {
            val window = activity.window ?: return
            if (enabled && HanPrefs.glassEnabled(activity) &&
                !HanPrefs.bwSaverEnabled(activity)
            ) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply {
                    blurBehindRadius = 28
                }
                window.setBackgroundBlurRadius(28)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.setBackgroundBlurRadius(0)
            }
        } catch (e: Exception) {
            // Blur is decorative; never let it break the launcher.
        }
    }
}
