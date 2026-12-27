package app.lws.launcherc.han

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Optional accessibility service whose only job is locking the screen for
 * the double-tap-to-sleep gesture (GLOBAL_ACTION_LOCK_SCREEN, API 28+).
 * It does not read window content; see han_accessibility_service.xml.
 */
class HanSleepService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally ignored: this service only locks the screen on demand.
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun lockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= 28) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    companion object {
        @Volatile var instance: HanSleepService? = null
            private set

        fun isEnabled(): Boolean = instance != null
    }
}
