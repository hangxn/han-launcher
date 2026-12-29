package app.lws.launcherc.han

import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.android.launcher3.Launcher
import com.android.launcher3.LauncherState
import com.example.liquidglass.LiquidGlassView

/**
 * Han smart sidebar (v2.6): a thin edge handle on the home screen; tap or
 * swipe it inward and a liquid-glass panel slides in with the user's pinned
 * apps (tap to launch, long-press to unpin, "+" to pin more, max 12) plus
 * quick actions (flashlight, Han settings, app drawer, wallpaper).
 *
 * Lives entirely inside the launcher window (child of the DragLayer), so it
 * needs no overlay permission and never floats over other apps. Own design,
 * B/W + liquid glass; no OEM assets. Side, vertical position, and on/off
 * are in Han settings (Gerakan & Animasi). The long-press home menu can
 * also open the panel even when the handle is turned off.
 */
object HanSidebar {

    private const val TAG_HANDLE = "han_sidebar_handle"
    private const val TAG_PANEL = "han_sidebar_panel"
    private const val MAX_PINNED = 12

    private var panel: View? = null
    private var torchOn = false
    private var torchCallbackRegistered = false

    /** Re-attach (or remove) the edge handle from current settings. */
    fun refresh(launcher: Launcher) {
        try {
            dismissPanel()
            val layer = launcher.dragLayer ?: return
            removeByTag(layer, TAG_HANDLE)
            if (!HanPrefs.sidebarEnabled(launcher)) return
            layer.addView(buildHandle(launcher), handleLayoutParams(launcher))
        } catch (e: Exception) {
            // Decorative entry point; never break onResume.
        }
    }

    fun dismissPanel() {
        val p = panel ?: return
        panel = null
        (p.parent as? ViewGroup)?.removeView(p)
    }

    private fun removeByTag(parent: ViewGroup, tag: String) {
        for (i in parent.childCount - 1 downTo 0) {
            if (parent.getChildAt(i).tag == tag) parent.removeViewAt(i)
        }
    }

    private fun handleLayoutParams(launcher: Launcher): FrameLayout.LayoutParams {
        val density = launcher.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val right = HanPrefs.sidebarSide(launcher) != "kiri"
        val lp = FrameLayout.LayoutParams(
            dp(16), dp(120),
            Gravity.TOP or (if (right) Gravity.END else Gravity.START),
        )
        // Vertical position as % of screen height (settings slider 20..80).
        val screenH = launcher.resources.displayMetrics.heightPixels
        lp.topMargin = (screenH * HanPrefs.sidebarY(launcher) / 100 - dp(60))
            .coerceAtLeast(dp(24))
        return lp
    }

    private fun buildHandle(launcher: Launcher): View {
        val density = launcher.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val right = HanPrefs.sidebarSide(launcher) != "kiri"
        val dark = HanGlass.isDark(launcher)

        val handle = FrameLayout(launcher).apply {
            tag = TAG_HANDLE
            contentDescription = "Sidebar tepi Han"
        }
        val pill = View(launcher).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(3).toFloat()
                setColor(
                    if (dark) Color.argb(150, 255, 255, 255)
                    else Color.argb(130, 0, 0, 0),
                )
            }
        }
        val pillLp = FrameLayout.LayoutParams(
            dp(5), dp(84),
            Gravity.CENTER_VERTICAL or (if (right) Gravity.END else Gravity.START),
        )
        if (right) pillLp.marginEnd = dp(2) else pillLp.marginStart = dp(2)
        handle.addView(pill, pillLp)

        var downX = 0f
        var downY = 0f
        var downTime = 0L
        handle.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    downTime = event.eventTime
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val inward = if (right) downX - event.rawX
                    else event.rawX - downX
                    if (inward > dp(28)) {
                        show(launcher)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = Math.abs(event.rawX - downX) +
                        Math.abs(event.rawY - downY)
                    if (moved < dp(24) && event.eventTime - downTime < 400) {
                        show(launcher)
                    }
                    true
                }
                else -> true
            }
        }
        return handle
    }

    /** Open the sidebar panel (handle tap/swipe or long-press menu). */
    fun show(launcher: Launcher) {
        try {
            dismissPanel()
            val context = launcher
            val density = context.resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()
            val right = HanPrefs.sidebarSide(context) != "kiri"
            val dark = HanGlass.isDark(context)
            val fg = if (dark) Color.WHITE else Color.BLACK

            val scrim = FrameLayout(context).apply {
                tag = TAG_PANEL
                setBackgroundColor(Color.argb(70, 0, 0, 0))
                isClickable = true
                isFocusable = true
                isFocusableInTouchMode = true
                setOnClickListener { dismissPanel() }
                setOnKeyListener { _, keyCode, event ->
                    if (keyCode == KeyEvent.KEYCODE_BACK &&
                        event.action == KeyEvent.ACTION_UP
                    ) {
                        dismissPanel(); true
                    } else false
                }
            }

            val column = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(8), dp(14), dp(8), dp(14))
            }
            val scroll = ScrollView(context).apply {
                isVerticalScrollBarEnabled = false
                addView(column)
            }

            fun label(text: String): TextView = TextView(context).apply {
                this.text = text
                textSize = 10f
                setTextColor(fg)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }

            // onTap last so trailing-lambda calls bind to it, not onLong.
            fun cell(iconView: View, text: String,
                     onLong: (() -> Unit)? = null, onTap: () -> Unit) {
                val box = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(2), dp(7), dp(2), dp(7))
                    isClickable = true
                    setOnClickListener { onTap() }
                    if (onLong != null) {
                        setOnLongClickListener { onLong(); true }
                    }
                }
                box.addView(iconView, LinearLayout.LayoutParams(dp(46), dp(46)))
                box.addView(label(text), LinearLayout.LayoutParams(
                    dp(62), ViewGroup.LayoutParams.WRAP_CONTENT))
                column.addView(box)
            }

            fun glyph(symbol: String): TextView = TextView(context).apply {
                text = symbol
                textSize = 24f
                setTextColor(fg)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(
                        if (dark) Color.argb(46, 255, 255, 255)
                        else Color.argb(36, 0, 0, 0),
                    )
                }
            }

            // Pinned apps, in the user's order. Stale entries (uninstalled)
            // are skipped and pruned from the stored list.
            val pm = context.packageManager
            val pinned = HanPrefs.sidebarApps(context)
            val alive = ArrayList<String>()
            for (flat in pinned) {
                val component = ComponentName.unflattenFromString(flat) ?: continue
                val icon = try {
                    pm.getActivityIcon(component)
                } catch (e: Exception) {
                    try {
                        pm.getApplicationIcon(component.packageName)
                    } catch (e2: Exception) {
                        null
                    }
                } ?: continue
                val name = try {
                    pm.getActivityInfo(component, 0).loadLabel(pm).toString()
                } catch (e: Exception) {
                    component.packageName
                }
                alive.add(flat)
                val img = ImageView(context).apply { setImageDrawable(icon) }
                cell(img, name, onTap = {
                    dismissPanel()
                    launch(launcher, component)
                }, onLong = {
                    AlertDialog.Builder(context)
                        .setTitle("Lepas dari sidebar?")
                        .setMessage("\"$name\" akan dilepas dari sidebar tepi.")
                        .setPositiveButton("Lepas") { _, _ ->
                            HanPrefs.setSidebarApps(
                                context,
                                HanPrefs.sidebarApps(context) - flat,
                            )
                            show(launcher)
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                })
            }
            if (alive.size != pinned.size) {
                HanPrefs.setSidebarApps(context, alive)
            }
            if (alive.isEmpty()) {
                column.addView(label("Belum ada aplikasi").apply {
                    textSize = 11f
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                })
            }
            if (alive.size < MAX_PINNED) {
                cell(glyph("+"), "Tambah") { pickApp(launcher) }
            }

            // Divider between pinned apps and quick actions.
            column.addView(View(context).apply {
                setBackgroundColor(
                    if (dark) Color.argb(70, 255, 255, 255)
                    else Color.argb(60, 0, 0, 0),
                )
            }, LinearLayout.LayoutParams(dp(44), dp(1)).apply {
                topMargin = dp(8); bottomMargin = dp(8)
            })

            cell(glyph(if (torchOn) "◉" else "◎"),
                if (torchOn) "Senter nyala" else "Senter") {
                toggleTorch(launcher)
                show(launcher)
            }
            cell(glyph("⚙"), "Pengaturan") {
                dismissPanel()
                context.startActivity(Intent(context, HanSettingsActivity::class.java)
                    .putExtra(HanSettingsActivity.EXTRA_CATEGORY, "gerakan"))
            }
            cell(glyph("☰"), "Semua aplikasi") {
                dismissPanel()
                launcher.stateManager.goToState(LauncherState.ALL_APPS)
            }
            cell(glyph("◐"), "Wallpaper") {
                dismissPanel()
                try {
                    context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
                } catch (e: Exception) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                    } catch (e2: Exception) {
                        toast(launcher, "Wallpaper tidak tersedia")
                    }
                }
            }

            val glass = LiquidGlassView(context)
            glass.addView(scroll)
            if (!HanLiquidGlass.configure(glass, 26f)) {
                glass.background = HanGlass.background(context, 26f, 1f)
            }
            val panelLp = FrameLayout.LayoutParams(
                dp(84), ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_VERTICAL or
                    (if (right) Gravity.END else Gravity.START),
            )
            panelLp.topMargin = dp(24)
            panelLp.bottomMargin = dp(24)
            if (right) panelLp.marginEnd = dp(10) else panelLp.marginStart = dp(10)
            scrim.addView(glass, panelLp)

            launcher.dragLayer.addView(scrim, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ))
            panel = scrim
            scrim.requestFocus()
            glass.translationX = (if (right) dp(60) else -dp(60)).toFloat()
            glass.alpha = 0f
            glass.animate().translationX(0f).alpha(1f).setDuration(220).start()
        } catch (e: Exception) {
            toast(launcher, "Sidebar tidak tersedia")
        }
    }

    private fun launch(launcher: Launcher, component: ComponentName) {
        try {
            val apps = launcher.getSystemService(LauncherApps::class.java)
            apps.startMainActivity(component, Process.myUserHandle(), null, null)
        } catch (e: Exception) {
            try {
                val intent = launcher.packageManager
                    .getLaunchIntentForPackage(component.packageName)
                if (intent != null) launcher.startActivity(intent)
                else toast(launcher, "Aplikasi tidak bisa dibuka")
            } catch (e2: Exception) {
                toast(launcher, "Aplikasi tidak bisa dibuka")
            }
        }
    }

    private fun pickApp(launcher: Launcher) {
        Thread {
            try {
                val apps = launcher.getSystemService(LauncherApps::class.java)
                    .getActivityList(null, Process.myUserHandle())
                    .sortedBy { (it.label?.toString() ?: "").lowercase() }
                val pinned = HanPrefs.sidebarApps(launcher).toSet()
                val candidates = apps.filter {
                    it.componentName.flattenToString() !in pinned
                }
                launcher.runOnUiThread {
                    if (candidates.isEmpty()) {
                        toast(launcher, "Semua aplikasi sudah di sidebar")
                        return@runOnUiThread
                    }
                    AlertDialog.Builder(launcher)
                        .setTitle("Tambah ke sidebar")
                        .setItems(candidates.map {
                            it.label?.toString() ?: it.componentName.packageName
                        }.toTypedArray()) { _, which ->
                            val flat = candidates[which].componentName
                                .flattenToString()
                            HanPrefs.setSidebarApps(
                                launcher,
                                HanPrefs.sidebarApps(launcher) + flat,
                            )
                            show(launcher)
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            } catch (e: Exception) {
                launcher.runOnUiThread {
                    toast(launcher, "Daftar aplikasi tidak tersedia")
                }
            }
        }.start()
    }

    private fun toggleTorch(launcher: Launcher) {
        try {
            val cm = launcher.getSystemService(CameraManager::class.java)
            if (!torchCallbackRegistered) {
                torchCallbackRegistered = true
                cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        torchOn = enabled
                    }
                }, null)
            }
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                toast(launcher, "Senter tidak tersedia di HP ini")
                return
            }
            cm.setTorchMode(cameraId, !torchOn)
            torchOn = !torchOn
        } catch (e: Exception) {
            toast(launcher, "Senter tidak bisa diubah")
        }
    }

    private fun toast(launcher: Launcher, message: String) {
        Toast.makeText(launcher, message, Toast.LENGTH_SHORT).show()
    }
}
