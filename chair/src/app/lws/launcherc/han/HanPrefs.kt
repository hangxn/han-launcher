package app.lws.launcherc.han

import android.content.Context
import android.content.SharedPreferences
import com.android.launcher3.LauncherPrefs

/**
 * Han Launcher preferences. Stored in the same shared-preferences file the
 * launcher already uses (via [LauncherPrefs.getPrefs]) so the existing
 * preference-change listeners in LauncherAppState can react to icon-pack and
 * hidden-app changes without a second store.
 */
object HanPrefs {
    const val KEY_MODE = "han_mode"
    const val KEY_PRESET = "han_preset"
    const val KEY_GLASS = "han_liquid_glass"
    const val KEY_MATERIAL_YOU = "han_material_you"
    const val KEY_LABELS = "han_show_labels"
    const val KEY_BW_SAVER = "han_bw_saver"
    const val KEY_ICON_PACK = "han_icon_pack"
    const val KEY_HIDDEN_APPS = "han_hidden_apps"
    const val KEY_DOUBLE_TAP_SLEEP = "han_double_tap_sleep"
    const val KEY_SWIPE_DOWN_NOTIF = "han_swipe_down_notif"
    const val KEY_ROOT_ENABLED = "han_root_enabled"
    const val KEY_PREV_GRID = "han_prev_grid"
    const val KEY_GOOGLE_SEARCH = "han_google_search"
    const val KEY_INFO_WIDGET = "han_info_widget"
    const val KEY_ALLOW_ROTATION = "han_allow_rotation"

    const val MODE_STANDARD = "standard"
    const val MODE_DRAWER = "drawer"
    const val MODE_SIMPLE = "simple"

    @Suppress("DEPRECATION")
    fun prefs(context: Context): SharedPreferences = LauncherPrefs.getPrefs(context)

    fun mode(context: Context): String =
        prefs(context).getString(KEY_MODE, MODE_DRAWER) ?: MODE_DRAWER

    fun isStandardMode(context: Context): Boolean = mode(context) == MODE_STANDARD

    fun glassEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GLASS, true)

    fun materialYouEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MATERIAL_YOU, true)

    fun labelsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LABELS, true)

    fun bwSaverEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BW_SAVER, false)

    fun doubleTapSleepEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DOUBLE_TAP_SLEEP, false)

    fun swipeDownNotifEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SWIPE_DOWN_NOTIF, true)

    fun rootEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ROOT_ENABLED, false)

    /** Google search bar on home. Default ON (restored in v2.1). */
    fun googleSearchEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GOOGLE_SEARCH, true)

    fun infoWidgetEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INFO_WIDGET, false)

    fun allowRotationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ALLOW_ROTATION, false)

    fun iconPack(context: Context): String =
        prefs(context).getString(KEY_ICON_PACK, "") ?: ""

    @Volatile private var hiddenCache: Set<String> = emptySet()
    @Volatile private var hiddenCacheStamp: Int = 0

    /** Flattened component names the user hid from the drawer/home lists. */
    fun hiddenApps(context: Context): Set<String> {
        val raw = prefs(context).getStringSet(KEY_HIDDEN_APPS, emptySet()) ?: emptySet()
        val stamp = raw.hashCode()
        if (stamp != hiddenCacheStamp) {
            hiddenCache = HashSet(raw)
            hiddenCacheStamp = stamp
        }
        return hiddenCache
    }

    fun setHiddenApps(context: Context, hidden: Set<String>) {
        prefs(context).edit().putStringSet(KEY_HIDDEN_APPS, HashSet(hidden)).apply()
        hiddenCacheStamp = 0
    }
}
