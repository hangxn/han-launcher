package app.lws.launcherc.han

import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.android.launcher3.Launcher
import com.android.launcher3.LauncherState
import com.android.launcher3.views.OptionsPopupView
import com.example.liquidglass.LiquidGlassView

/**
 * Han long-press home menu: glass sheet with wallpaper thumbnails and
 * real actions. Own design (B/W + liquid glass), inspired by the
 * category/sheet pattern Farhan referenced — no OEM assets/layout copy.
 * Every row works; dismiss via outside tap or Back.
 */
object HanHomeMenu {

    private var sheet: View? = null

    fun show(launcher: Launcher) {
        dismiss()
        val context = launcher
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val dark = HanGlass.isDark(context)
        val fg = if (dark) Color.WHITE else Color.BLACK

        val scrim = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(90, 0, 0, 0))
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { dismiss() }
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK &&
                    event.action == KeyEvent.ACTION_UP) {
                    dismiss(); true
                } else false
            }
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(14))
        }

        // Wallpaper thumbnails: current (if readable) + built-in B/W
        // gradients generated in code. Tap a built-in -> confirm -> apply.
        val thumbs = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(thumbs)
        }
        content.addView(scroll)

        fun thumb(bitmap: Bitmap?, label: String, current: Boolean, onTap: () -> Unit) {
            val box = FrameLayout(context)
            val img = ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                if (bitmap != null) setImageBitmap(bitmap)
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(if (dark) Color.rgb(40, 40, 44) else Color.rgb(230, 230, 235))
                }
                clipToOutline = true
                outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: android.graphics.Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, dp(16).toFloat())
                    }
                }
            }
            box.addView(img, FrameLayout.LayoutParams(dp(72), dp(104)))
            if (current) {
                box.addView(TextView(context).apply {
                    text = "✓"
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(Color.BLACK)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.WHITE)
                    }
                }, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
            }
            box.setOnClickListener { onTap() }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.marginEnd = dp(10)
            box.layoutParams = lp
            box.contentDescription = label
            thumbs.addView(box)
        }

        // Current wallpaper thumbnail (may be null without permission).
        var currentBmp: Bitmap? = null
        try {
            val d = WallpaperManager.getInstance(context).drawable
            if (d != null) {
                currentBmp = Bitmap.createBitmap(144, 208, Bitmap.Config.ARGB_8888)
                val c = Canvas(currentBmp)
                d.setBounds(0, 0, c.width, c.height)
                d.draw(c)
            }
        } catch (e: Exception) {
            currentBmp = null
        }
        thumb(currentBmp, "Wallpaper saat ini", true) {
            toast(launcher, "Wallpaper saat ini")
        }
        val builtins = listOf(
            Triple("Hitam pekat", Color.BLACK, Color.rgb(28, 28, 32)),
            Triple("Abu kabut", Color.rgb(58, 58, 64), Color.rgb(150, 150, 158)),
            Triple("Putih kertas", Color.WHITE, Color.rgb(205, 205, 212)),
            Triple("Kontras", Color.rgb(10, 10, 12), Color.WHITE),
        )
        for ((name, top, bottom) in builtins) {
            val bmp = Bitmap.createBitmap(144, 208, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val paint = Paint()
            paint.shader = LinearGradient(0f, 0f, 0f, 208f, top, bottom,
                Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, 144f, 208f, paint)
            thumb(bmp, name, false) {
                AlertDialog.Builder(context)
                    .setTitle("Terapkan wallpaper?")
                    .setMessage("Wallpaper \"$name\" (gradien hitam-putih bawaan Han) " +
                        "akan mengganti wallpaper saat ini.")
                    .setPositiveButton("Terapkan") { _, _ ->
                        Thread {
                            try {
                                val full = Bitmap.createBitmap(1080, 1920,
                                    Bitmap.Config.ARGB_8888)
                                val fc = Canvas(full)
                                val fp = Paint()
                                fp.shader = LinearGradient(0f, 0f, 0f, 1920f,
                                    top, bottom, Shader.TileMode.CLAMP)
                                fc.drawRect(0f, 0f, 1080f, 1920f, fp)
                                WallpaperManager.getInstance(context).setBitmap(full)
                                launcher.runOnUiThread {
                                    toast(launcher, "Wallpaper diterapkan")
                                    dismiss()
                                }
                            } catch (e: Exception) {
                                launcher.runOnUiThread {
                                    toast(launcher, "Gagal menerapkan wallpaper")
                                }
                            }
                        }.start()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }

        fun row(icon: String, label: String, action: () -> Unit) {
            val r = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(6), dp(13), dp(6), dp(13))
                isClickable = true
                setOnClickListener { action() }
            }
            r.addView(TextView(context).apply {
                text = icon; textSize = 19f; setTextColor(fg); gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(40), ViewGroup.LayoutParams.WRAP_CONTENT))
            r.addView(TextView(context).apply {
                text = label; textSize = 16f; setTextColor(fg)
            })
            content.addView(r)
        }

        row("◐", "Wallpaper & gaya") {
            dismiss()
            try {
                launcher.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
            } catch (e: Exception) {
                openSettings(launcher, "dock")
            }
        }
        row("⚙", "Pengaturan Han") { dismiss(); openSettings(launcher, null) }
        row("✦", "Efek Atmosfer") { atmosphereDialog(launcher) }
        row("▦", "Widget") {
            dismiss()
            try {
                OptionsPopupView.openWidgets(launcher)
            } catch (e: Exception) {
                toast(launcher, "Pemilih widget tidak tersedia")
            }
        }
        row("✎", "Edit Layar Utama") { dismiss(); openSettings(launcher, "layar") }
        row("▥", "Sidebar tepi") {
            dismiss()
            HanSidebar.show(launcher)
        }
        row("☰", "Daftar Aplikasi") {
            dismiss()
            launcher.stateManager.goToState(LauncherState.ALL_APPS)
        }

        val glass = LiquidGlassView(context)
        glass.addView(content)
        if (!HanLiquidGlass.configure(glass, 28f)) {
            glass.background = HanGlass.background(context, 28f, 1f)
        }
        val sheetLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM)
        sheetLp.setMargins(dp(12), 0, dp(12), dp(18))
        scrim.addView(glass, sheetLp)

        launcher.dragLayer.addView(scrim, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        sheet = scrim
        scrim.requestFocus()
        scrim.alpha = 0f
        scrim.animate().alpha(1f).setDuration(180).start()
        glass.translationY = dp(40).toFloat()
        glass.animate().translationY(0f).setDuration(240).start()
    }

    fun dismiss() {
        val s = sheet ?: return
        sheet = null
        (s.parent as? ViewGroup)?.removeView(s)
    }

    private fun openSettings(launcher: Launcher, category: String?) {
        val intent = Intent(launcher, HanSettingsActivity::class.java)
        if (category != null) intent.putExtra(HanSettingsActivity.EXTRA_CATEGORY, category)
        launcher.startActivity(intent)
    }

    private fun atmosphereDialog(launcher: Launcher) {
        val labels = arrayOf("Mati", "Redup", "Vignette", "Cahaya", "Kabut")
        val values = arrayOf("mati", "redup", "vignette", "cahaya", "kabut")
        val current = values.indexOf(HanPrefs.atmosphere(launcher)).coerceAtLeast(0)
        AlertDialog.Builder(launcher)
            .setTitle("Efek Atmosfer")
            .setSingleChoiceItems(labels, current) { dialog, which ->
                HanPrefs.prefs(launcher).edit()
                    .putString(HanPrefs.KEY_ATMOSPHERE, values[which]).apply()
                refreshAmbient(launcher)
                toast(launcher, "Atmosfer: ${labels[which]}")
                dialog.dismiss()
                dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    fun refreshAmbient(launcher: Launcher) {
        try {
            val v = launcher.findViewById<View>(
                com.android.launcher3.R.id.han_ambient)
            if (v is HanAmbientView) v.refresh()
        } catch (e: Exception) {
            // Decorative.
        }
    }

    private fun toast(launcher: Launcher, message: String) {
        Toast.makeText(launcher, message, Toast.LENGTH_SHORT).show()
    }
}
