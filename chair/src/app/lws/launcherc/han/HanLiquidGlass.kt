package app.lws.launcherc.han

import android.content.Context
import android.graphics.Color
import android.view.View
import com.example.liquidglass.GlassMaterial
import com.example.liquidglass.LiquidGlassView
import com.android.launcher3.R

/**
 * Real liquid glass via QWEA0/Liquid-Glass-Android (MIT, see NOTICE):
 * SDF refraction + dispersion on API 33+, native backdrop blur below.
 *
 * Honest limit: the library samples views BEHIND it in the hierarchy.
 * The system wallpaper lives in a separate window behind the launcher,
 * so wallpaper itself does not refract — workspace icons/widgets behind
 * a surface do. Adaptive tint + a translucent veil keep surfaces glassy
 * over any wallpaper. Never faked: when glass is off / B/W saver / the
 * native lib is unavailable, callers fall back to HanGlass drawables.
 */
object HanLiquidGlass {

    /** True when real glass should be used for a surface. */
    fun active(context: Context): Boolean =
        HanPrefs.glassEnabled(context) && !HanPrefs.bwSaverEnabled(context)

    /**
     * Configure [view] from Han glass sliders. Returns false when the
     * caller should use the HanGlass drawable fallback instead.
     */
    fun configure(view: LiquidGlassView, radiusDp: Float): Boolean {
        val context = view.context
        if (!active(context)) return false
        return try {
            val density = context.resources.displayMetrics.density
            val opacity = HanPrefs.glassOpacity(context) / 100f
            val border = HanPrefs.glassBorder(context) / 100f
            val refraction = HanPrefs.glassRefraction(context) / 100f
            view.enableDynamicBackground = true
            view.collectFrameStats = false
            view.material = GlassMaterial.REGULAR
            view.cornerRadius = radiusDp * (HanPrefs.glassRadiusDp(context) / 30f) * density
            // Slider mapping: opacity -> tint strength + blur,
            // border -> dispersion + edge highlight, refraction -> lens.
            val tintAlpha = (30 + opacity * 90).toInt().coerceIn(0, 255)
            val veil = if (HanGlass.isDark(context)) Color.rgb(235, 238, 245)
                else Color.WHITE
            view.glassTint = Color.argb(tintAlpha, Color.red(veil), Color.green(veil), Color.blue(veil))
            view.blurAmount = 0.02f + opacity * 0.07f
            view.dispersionStrength = border * 0.22f
            view.aberrationIntensity = border * 3f
            view.edgeHighlightOpacity = 30f + border * 70f
            view.refractionHeight = refraction * 220f * density / 2f
            view.bevelWidth = (18f + refraction * 30f) * density
            view.enableSensorHighlight = HanPrefs.glassSensorEnabled(context)
            view.enableAdaptiveTint = true
            view.enablePressEffect = false
            // Sample the workspace (icons/widgets behind the surface).
            try {
                val workspace = view.rootView?.findViewById<View>(R.id.workspace)
                if (workspace != null && workspace !== view) {
                    view.backdropSource = workspace
                }
            } catch (e: Exception) {
                // Parent sampling still works.
            }
            true
        } catch (e: Throwable) {
            // Missing .so ABI / library failure: drawable fallback.
            false
        }
    }
}
