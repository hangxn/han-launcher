package app.lws.launcherc.han

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import android.widget.Toast
import kotlin.math.abs

/**
 * Observe-only gesture detection on the home screen: double-tap to sleep
 * and swipe-down for notifications. Never consumes events, so workspace
 * paging, icon taps and drag-and-drop keep their exact existing behavior.
 */
object HanGestures {
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastTapUpTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f
    private var swipeDownFired = false

    fun onTouch(activity: Activity, ev: MotionEvent, isOnHome: Boolean) {
        if (!isOnHome) return
        val context = activity.applicationContext
        val density = context.resources.displayMetrics.density
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                downTime = SystemClock.uptimeMillis()
                swipeDownFired = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!swipeDownFired && HanPrefs.swipeDownNotifEnabled(context)) {
                    val dy = ev.y - downY
                    val dx = abs(ev.x - downX)
                    val screenH = context.resources.displayMetrics.heightPixels
                    if (dy > 110 * density && dx < 60 * density &&
                        downY < screenH * 0.45f
                    ) {
                        swipeDownFired = true
                        expandNotifications(context)
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                val dt = SystemClock.uptimeMillis() - downTime
                val moved = abs(ev.x - downX) + abs(ev.y - downY)
                if (dt < 250 && moved < 24 * density &&
                    HanPrefs.doubleTapSleepEnabled(context)
                ) {
                    val now = SystemClock.uptimeMillis()
                    val nearLast = abs(ev.x - lastTapX) < 80 * density &&
                        abs(ev.y - lastTapY) < 80 * density
                    if (now - lastTapUpTime < 350 && nearLast) {
                        lastTapUpTime = 0
                        sleep(activity)
                    } else {
                        lastTapUpTime = now
                        lastTapX = ev.x
                        lastTapY = ev.y
                    }
                }
            }
        }
    }

    private fun expandNotifications(context: Context) {
        try {
            @Suppress("WrongConstant")
            val statusBar = context.getSystemService("statusbar")
            val method = statusBar.javaClass.getMethod("expandNotificationsPanel")
            method.isAccessible = true
            method.invoke(statusBar)
        } catch (e: Exception) {
            // Some OEM builds block this; the gesture simply does nothing.
        }
    }

    private fun sleep(activity: Activity) {
        val context = activity.applicationContext
        when {
            HanSleepService.isEnabled() -> HanSleepService.instance?.lockScreen()
            HanPrefs.rootEnabled(context) -> Thread { RootActions.sleepNow() }.start()
            else -> {
                Toast.makeText(
                    activity,
                    "Aktifkan layanan aksesibilitas Han Launcher untuk ketuk dua kali tidur",
                    Toast.LENGTH_LONG,
                ).show()
                try {
                    activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (e: Exception) {
                    // Settings unavailable; toast already explained.
                }
            }
        }
    }
}
