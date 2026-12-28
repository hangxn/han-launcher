package app.lws.launcherc.han

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import com.example.liquidglass.LiquidGlassView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Han Launcher "info sekilas" (at-a-glance style, own implementation):
 * date, next alarm, and battery level in a liquid-glass pill at the top
 * of the home screen. Permission-free sources only (AlarmManager
 * nextAlarmClock, sticky battery intent). Off by default; toggle in
 * Han settings. Generic function only — not a copy of any OEM widget.
 */
class HanInfoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0,
) : LiquidGlassView(context, attrs, defStyle) {

    private val label = TextView(context)

    init {
        val density = resources.displayMetrics.density
        fun dp(v: Float) = (v * density).toInt()
        label.textSize = 14f
        label.setTextColor(if (HanGlass.isDark(context)) Color.WHITE else Color.rgb(32, 33, 36))
        label.setShadowLayer(4f, 0f, 1f, Color.argb(90, 0, 0, 0))
        label.gravity = Gravity.CENTER
        addView(label, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(16f), dp(10f), dp(16f), dp(10f))
        })
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refresh()
    }

    fun refresh() {
        if (HanLiquidGlass.configure(this, 22f)) {
            background = null
        } else {
            background = HanGlass.background(context, 22f, 1f)
        }
        visibility = if (HanPrefs.infoWidgetEnabled(context)) VISIBLE else GONE
        if (visibility != VISIBLE) return
        val parts = ArrayList<String>()
        parts.add(
            SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(Date()),
        )
        try {
            val alarm = (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
                ?.nextAlarmClock
            if (alarm != null) {
                parts.add(
                    "Alarm " + SimpleDateFormat("HH.mm", Locale("id", "ID"))
                        .format(Date(alarm.triggerTime)),
                )
            }
        } catch (e: Exception) {
            // Decorative info; never break the home screen.
        }
        try {
            val battery = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                parts.add("Baterai ${level * 100 / scale}%")
            }
        } catch (e: Exception) {
            // Ignore.
        }
        label.text = parts.joinToString("  ·  ")
    }
}
