package app.lws.launcherc.han

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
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
     *
     * v2.1: v2 read as flat dark gray on dark wallpapers because the tint
     * was nearly opaque. Real liquid glass is mostly transparent with a
     * bright specular edge and a soft top highlight, letting the wallpaper
     * show through. Dark glass is therefore a white-tinted veil (alpha
     * ~64 -> 28) over whatever is behind; light glass stays brighter for
     * label readability. A second layer adds the top highlight streak.
     * True backdrop blur for dock/folder is not safely available to a
     * non-system launcher (RenderEffect blurs the view's own content, not
     * what is behind it), so translucency + highlight carry the effect;
     * window blur (below) still applies while the drawer is open.
     *
     * @param radiusDp corner radius
     * @param strength 0f..1f translucency strength of the glass tint
     */
    fun background(context: Context, radiusDp: Float, strength: Float = 1f): Drawable {
        val density = context.resources.displayMetrics.density
        val dark = isDark(context)
        val bw = HanPrefs.bwSaverEnabled(context)
        val glass = HanPrefs.glassEnabled(context) && !bw
        val accent = accentColor(context)

        // v2.2: user-adjustable glass (settings sliders). Defaults
        // (opacity 50, border 50, radius 30dp) reproduce the v2.1 look.
        val opacityFactor = HanPrefs.glassOpacity(context) / 50f
        val borderFactor = HanPrefs.glassBorder(context) / 50f
        val radiusScale = HanPrefs.glassRadiusDp(context) / 30f
        val effRadiusDp = (radiusDp * radiusScale).coerceIn(4f, 48f)

        val base = GradientDrawable()
        base.shape = GradientDrawable.RECTANGLE
        base.cornerRadius = effRadiusDp * density
        if (!glass) {
            val solid = when {
                bw && dark -> Color.BLACK
                bw -> Color.WHITE
                dark -> Color.rgb(30, 30, 34)
                else -> Color.rgb(242, 242, 245)
            }
            base.setColor(solid)
            base.setStroke(
                (density * (0.5f + borderFactor * 0.5f)).toInt().coerceAtLeast(1),
                if (dark) Color.argb((70 * borderFactor).toInt().coerceIn(0, 255), 255, 255, 255)
                else Color.argb((50 * borderFactor).toInt().coerceIn(0, 255), 0, 0, 0),
            )
            return base
        }

        // Veil color: near-white in dark mode so the surface lightens what
        // is behind it like frosted glass; near-white fill in light mode.
        var veil = if (dark) Color.rgb(235, 238, 245) else Color.rgb(255, 255, 255)
        if (HanPrefs.materialYouEnabled(context)) {
            veil = blend(veil, accent, if (dark) 46 else 30)
        }
        val topAlpha = ((if (dark) 66 else 150) * strength * opacityFactor).toInt().coerceIn(0, 255)
        val bottomAlpha = ((if (dark) 30 else 105) * strength * opacityFactor).toInt().coerceIn(0, 255)
        base.colors = intArrayOf(
            Color.argb(topAlpha, Color.red(veil), Color.green(veil), Color.blue(veil)),
            Color.argb(bottomAlpha, Color.red(veil), Color.green(veil), Color.blue(veil)),
        )
        base.orientation = GradientDrawable.Orientation.TOP_BOTTOM
        // Specular edge: brighter than v2 so the pill outline reads as glass.
        base.setStroke(
            (density * (0.5f + borderFactor * 0.5f)).toInt().coerceAtLeast(1),
            if (dark) Color.argb((150 * borderFactor).toInt().coerceIn(0, 255), 255, 255, 255)
            else Color.argb((190 * borderFactor).toInt().coerceIn(0, 255), 255, 255, 255),
        )

        // Top highlight streak, inset from the edges.
        val highlight = GradientDrawable()
        highlight.shape = GradientDrawable.RECTANGLE
        highlight.cornerRadius = (effRadiusDp * 0.7f) * density
        highlight.colors = intArrayOf(
            Color.argb(((if (dark) 52 else 90) * borderFactor).toInt().coerceIn(0, 255), 255, 255, 255),
            Color.argb(0, 255, 255, 255),
        )
        highlight.orientation = GradientDrawable.Orientation.TOP_BOTTOM

        val layers = LayerDrawable(arrayOf(base, highlight))
        val sideInset = (14f * density).toInt()
        layers.setLayerInset(1, sideInset, (1.5f * density).toInt(), sideInset,
            (effRadiusDp * 0.9f * density).toInt())
        return layers
    }

    /**
     * Apply the user's glass settings to an existing GradientDrawable
     * (folder background must stay a GradientDrawable for Folder.java).
     * Rebuilds colors/stroke/radius from the same recipe as [background].
     */
    fun applyToGradient(context: Context, drawable: GradientDrawable, radiusDp: Float) {
        try {
            val fresh = background(context, radiusDp, 1f)
            val baseLayer = if (fresh is LayerDrawable) {
                fresh.getDrawable(0) as? GradientDrawable
            } else {
                fresh as? GradientDrawable
            } ?: return
            drawable.mutate()
            drawable.shape = GradientDrawable.RECTANGLE
            drawable.cornerRadius = baseLayer.cornerRadius
            val colors = baseLayer.colors
            if (colors != null) {
                drawable.colors = colors
                drawable.orientation = GradientDrawable.Orientation.TOP_BOTTOM
            } else {
                drawable.setColor(baseLayer.color?.defaultColor ?: Color.TRANSPARENT)
            }
            val density = context.resources.displayMetrics.density
            val borderFactor = HanPrefs.glassBorder(context) / 50f
            val dark = isDark(context)
            drawable.setStroke(
                (density * (0.5f + borderFactor * 0.5f)).toInt().coerceAtLeast(1),
                if (dark) Color.argb((150 * borderFactor).toInt().coerceIn(0, 255), 255, 255, 255)
                else Color.argb((190 * borderFactor).toInt().coerceIn(0, 255), 255, 255, 255),
            )
        } catch (e: Exception) {
            // Decorative; keep the XML drawable on any failure.
        }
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
