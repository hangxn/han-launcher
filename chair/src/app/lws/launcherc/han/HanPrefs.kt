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
    const val KEY_DOCK_BORDER = "han_dock_border"
    const val KEY_GLASS_OPACITY = "han_glass_opacity"
    const val KEY_GLASS_BORDER = "han_glass_border"
    const val KEY_GLASS_RADIUS = "han_glass_radius"
    const val KEY_SCROLL_EFFECT = "han_scroll_effect"
    const val KEY_SCROLL_SPEED = "han_scroll_speed"
    const val KEY_AUTO_ITEM_IDS = "han_auto_item_ids"
    const val KEY_GLASS_REFRACTION = "han_glass_refraction"
    const val KEY_GLASS_SENSOR = "han_glass_sensor"
    const val KEY_ATMOSPHERE = "han_atmosphere"
    const val KEY_ATMOSPHERE_INTENSITY = "han_atmosphere_intensity"
    const val KEY_DRAWER_CATEGORIES = "han_drawer_categories"
    const val KEY_DRAWER_CATEGORY = "han_drawer_category"
    const val KEY_DRAWER_COLUMNS = "han_drawer_columns"
    const val KEY_ICON_CORNER = "han_icon_corner"
    const val KEY_WIDGET_OPACITY = "han_widget_opacity"
    const val KEY_SIDEBAR = "han_sidebar"
    const val KEY_SIDEBAR_SIDE = "han_sidebar_side"
    const val KEY_SIDEBAR_Y = "han_sidebar_y"
    const val KEY_SIDEBAR_APPS = "han_sidebar_apps"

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


    /** iOS-style floating dock pill border. Default ON. */
    fun dockBorderEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DOCK_BORDER, true)

    /** Liquid-glass opacity slider 0..100, 50 = v2.1 look. */
    fun glassOpacity(context: Context): Int =
        prefs(context).getInt(KEY_GLASS_OPACITY, 50).coerceIn(0, 100)

    /** Liquid-glass border/highlight intensity 0..100, 50 = v2.1 look. */
    fun glassBorder(context: Context): Int =
        prefs(context).getInt(KEY_GLASS_BORDER, 50).coerceIn(0, 100)

    /** Liquid-glass corner radius in dp, 30 = v2.1 dock look. */
    fun glassRadiusDp(context: Context): Int =
        prefs(context).getInt(KEY_GLASS_RADIUS, 30).coerceIn(8, 40)

    /** Workspace page scroll effect id, see HanScrollEffect. */
    fun scrollEffect(context: Context): String =
        prefs(context).getString(KEY_SCROLL_EFFECT, "klasik") ?: "klasik"

    /** Scroll/settle speed slider 0..100, 50 = default. */
    fun scrollSpeed(context: Context): Int =
        prefs(context).getInt(KEY_SCROLL_SPEED, 50).coerceIn(0, 100)

    /** Ids of items auto-added by Mode Standar (see HanStandardModeTask). */
    fun autoItemIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_AUTO_ITEM_IDS, emptySet()) ?: emptySet()

    fun setAutoItemIds(context: Context, ids: Set<String>) {
        // commit(), not apply(): marking must survive a crash right after
        // the items were added, or they would become unmarked manual items.
        prefs(context).edit().putStringSet(KEY_AUTO_ITEM_IDS, HashSet(ids)).commit()
    }

    /** Real liquid-glass refraction strength 0..100, 50 = default. */
    fun glassRefraction(context: Context): Int =
        prefs(context).getInt(KEY_GLASS_REFRACTION, 50).coerceIn(0, 100)

    /** Sensor-driven specular highlight. Default off (battery). */
    fun glassSensorEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GLASS_SENSOR, false)

    /** Atmosphere overlay preset id: mati/redup/vignette/cahaya/kabut. */
    fun atmosphere(context: Context): String =
        prefs(context).getString(KEY_ATMOSPHERE, "mati") ?: "mati"

    fun atmosphereIntensity(context: Context): Int =
        prefs(context).getInt(KEY_ATMOSPHERE_INTENSITY, 50).coerceIn(0, 100)

    /** Drawer auto-category chips (Semua/Sosial/Game/…). Default ON. */
    fun drawerCategoriesEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DRAWER_CATEGORIES, true)

    /** Selected drawer category id, see HanDrawerCategories. 0 = Semua. */
    fun drawerCategory(context: Context): Int =
        prefs(context).getInt(KEY_DRAWER_CATEGORY, 0).coerceIn(0, 4)

    /** Separate drawer columns; 0 = follow home grid, else 3..6. */
    fun drawerColumns(context: Context): Int =
        prefs(context).getInt(KEY_DRAWER_COLUMNS, 0).coerceIn(0, 6)

    /** Icon corner radius as % of icon size; -1 = system shape. */
    fun iconCornerPercent(context: Context): Int =
        prefs(context).getInt(KEY_ICON_CORNER, -1).coerceIn(-1, 50)

    /** Widget opacity 10..100, 100 = fully opaque (default). */
    fun widgetOpacity(context: Context): Int =
        prefs(context).getInt(KEY_WIDGET_OPACITY, 100).coerceIn(10, 100)

    /** Edge sidebar handle. Default ON (right edge); panel also opens
     *  from the long-press home menu when the handle is off. */
    fun sidebarEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SIDEBAR, true)

    /** Sidebar side: "kanan" (default) or "kiri". */
    fun sidebarSide(context: Context): String =
        prefs(context).getString(KEY_SIDEBAR_SIDE, "kanan") ?: "kanan"

    /** Sidebar handle vertical position, % of screen height, 20..80. */
    fun sidebarY(context: Context): Int =
        prefs(context).getInt(KEY_SIDEBAR_Y, 50).coerceIn(20, 80)

    /** Pinned sidebar apps as flattened component names, in user order.
     *  Stored newline-joined (a StringSet would lose the order). */
    fun sidebarApps(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_SIDEBAR_APPS, "") ?: ""
        return raw.split("\n").filter { it.isNotBlank() }
    }

    fun setSidebarApps(context: Context, apps: List<String>) {
        prefs(context).edit()
            .putString(KEY_SIDEBAR_APPS, apps.distinct().joinToString("\n"))
            .apply()
    }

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
