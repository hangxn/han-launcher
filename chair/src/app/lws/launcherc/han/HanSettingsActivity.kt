package app.lws.launcherc.han

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.FrameLayout
import android.widget.Toast
import com.example.liquidglass.LiquidGlassView
import com.android.launcher3.InvariantDeviceProfile
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Han Launcher settings: modes (Standar/Laci/Sederhana), style presets,
 * liquid glass, Material You, icon packs, hidden apps, gestures, local
 * backup/restore, and an optional clearly-labeled Root section.
 * Programmatic UI, black-and-white, Indonesian labels.
 */
class HanSettingsActivity : Activity() {

    private lateinit var root: LinearLayout
    private val refreshers = ArrayList<() -> Unit>()
    private var category: String? = null
    private var activeCat: String = "hub"

    private fun cat(c: String) { activeCat = c }
    private fun showCat(): Boolean = category != null && category == activeCat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(40))
        }
        scroll.addView(root)
        scroll.setBackgroundColor(if (HanGlass.isDark(this)) Color.BLACK else Color.WHITE)
        setContentView(scroll)
        category = intent?.getStringExtra(EXTRA_CATEGORY)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshers.forEach { it() }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun fg(): Int = if (HanGlass.isDark(this)) Color.WHITE else Color.BLACK
    private fun sub(): Int = if (HanGlass.isDark(this)) Color.rgb(170, 170, 170)
        else Color.rgb(90, 90, 90)

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (category != null) {
            category = null
            buildUi()
        } else {
            @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    private fun categoryCard(icon: String, name: String, sub: String, catId: String) {
        val dark = HanGlass.isDark(this)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = HanGlass.background(this@HanSettingsActivity, 28f, 1f)
            isClickable = true
            setOnClickListener { category = catId; buildUi() }
        }
        val chip = TextView(this).apply {
            text = icon; textSize = 22f; gravity = Gravity.CENTER
            setTextColor(if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (dark) android.graphics.Color.WHITE else android.graphics.Color.BLACK)
            }
        }
        card.addView(chip, LinearLayout.LayoutParams(dp(54), dp(54)))
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, 0, 0)
        }
        texts.addView(TextView(this).apply {
            text = name; textSize = 20f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(fg())
        })
        texts.addView(TextView(this).apply {
            text = sub; textSize = 13f; setTextColor(sub())
        })
        card.addView(texts, LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(TextView(this).apply {
            text = "›"; textSize = 26f; setTextColor(sub())
        })
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(12)
        card.layoutParams = lp
        root.addView(card)
    }

    private fun buildUi() {
        if (isFinishing || isDestroyed) return
        root.removeAllViews()
        refreshers.clear()
        activeCat = "hub"

        if (category == null) {
            title("Han Launcher")
            subtitle("Pengaturan v2.4.0 — pilih kategori")
            categoryCard("◐", "Ikon", "Paket ikon, ikon bertema, label & grid", "ikon")
            categoryCard("⌂", "Layar Utama", "Model, preset, info sekilas & pencarian", "layar")
            categoryCard("◍", "Dock & Kaca", "Liquid glass asli, border dock & atmosfer", "dock")
            categoryCard("▦", "Laci Aplikasi", "Sembunyikan aplikasi dari laci", "laci")
            categoryCard("✦", "Gerakan & Animasi", "Gestur, sidebar tepi & efek gulir", "gerakan")
            categoryCard("⚙", "Lainnya", "Cadangan, hemat daya, root & tentang", "lainnya")
        } else {
            val names = mapOf(
                "ikon" to "Ikon", "layar" to "Layar Utama",
                "dock" to "Dock & Kaca", "laci" to "Laci Aplikasi",
                "gerakan" to "Gerakan & Animasi", "lainnya" to "Lainnya")
            choiceRowAlways("‹ Kembali", "Semua kategori") {
                category = null; buildUi()
            }
            title(names[category] ?: "Pengaturan")
            subtitle("Han Launcher v2.5.0")
        }

        cat("layar")
        section("Mode layar utama")
        choiceRow("Model launcher", modeLabel(HanPrefs.mode(this))) {
            val labels = arrayOf(
                "Standar — semua aplikasi di layar utama, tanpa laci",
                "Laci — layar utama + laci aplikasi (klasik)",
                "Sederhana — ikon & teks besar, grid 3×3",
            )
            val values = arrayOf(HanPrefs.MODE_STANDARD, HanPrefs.MODE_DRAWER, HanPrefs.MODE_SIMPLE)
            AlertDialog.Builder(this)
                .setTitle("Model launcher")
                .setItems(labels) { _, which -> applyMode(values[which]) }
                .show()
        }
        choiceRow("Preset gaya", HanPrefs.prefs(this).getString(HanPrefs.KEY_PRESET, "Han") ?: "Han") {
            val presets = arrayOf("Han (hitam-putih)", "Kaca cair", "Minimal (tanpa label)", "Warna dinamis")
            AlertDialog.Builder(this)
                .setTitle("Preset gaya")
                .setItems(presets) { _, which -> applyPreset(presets[which]) }
                .show()
        }
        cat("ikon")
        choiceRow("Grid layar utama", currentGridLabel()) { showGridPicker() }
        sliderRow(
            "Radius sudut ikon (-1 = bentuk sistem)",
            HanPrefs.KEY_ICON_CORNER, -1, 50, "%", -1,
        )

        cat("dock")
        section("Dock & kaca cair")
        switchRow("Efek kaca cair (liquid glass)", "Laci, folder, dock & pencarian tembus cahaya",
            HanPrefs.KEY_GLASS, true)
        glassPreview()
        sliderRow("Opasitas kaca", HanPrefs.KEY_GLASS_OPACITY, 50, 100, "%")
        sliderRow("Intensitas border kaca", HanPrefs.KEY_GLASS_BORDER, 50, 100, "%")
        sliderRow("Radius sudut kaca", HanPrefs.KEY_GLASS_RADIUS, 30, 40, "dp", 8)
        sliderRow("Kekuatan refraksi kaca", HanPrefs.KEY_GLASS_REFRACTION, 50, 100, "%")
        switchRow("Sorotan sensor kaca", "Kilau mengikuti kemiringan HP (sedikit baterai)",
            HanPrefs.KEY_GLASS_SENSOR, false)
        choiceRow("Efek Atmosfer", atmosphereLabel()) {
            val labels = arrayOf("Mati", "Redup", "Vignette", "Cahaya", "Kabut")
            val values = arrayOf("mati", "redup", "vignette", "cahaya", "kabut")
            AlertDialog.Builder(this)
                .setTitle("Efek Atmosfer")
                .setItems(labels) { _, which ->
                    HanPrefs.prefs(this).edit()
                        .putString(HanPrefs.KEY_ATMOSPHERE, values[which]).apply()
                    toast("Atmosfer: ${labels[which]}")
                    buildUi()
                }
                .show()
        }
        sliderRow("Intensitas atmosfer", HanPrefs.KEY_ATMOSPHERE_INTENSITY, 50, 100, "%")
        switchRow("Border dock ala iOS", "Pill kaca melayang mengelilingi ikon dock",
            HanPrefs.KEY_DOCK_BORDER, true)
        cat("dock")
        switchRow("Material You", "Warna aksen mengikuti wallpaper (Android 12+)",
            HanPrefs.KEY_MATERIAL_YOU, true)
        cat("ikon")
        switchRow("Ikon bertema", "Ikon monokrom mengikuti warna sistem",
            "themed_icons", false)
        switchRow("Tampilkan label aplikasi", "Nama di bawah ikon",
            HanPrefs.KEY_LABELS, true) { toast("Label berubah setelah launcher dimuat ulang") }
        cat("lainnya")
        switchRow("Mode hemat hitam-putih", "Material monokrom, blur mati, lebih ringan",
            HanPrefs.KEY_BW_SAVER, false)
        cat("layar")
        switchRow("Bilah pencarian Google", "Pill pencarian di bawah dock, ketuk untuk mencari",
            HanPrefs.KEY_GOOGLE_SEARCH, true)
        switchRow("Info sekilas", "Tanggal, alarm berikutnya & baterai di atas layar utama",
            HanPrefs.KEY_INFO_WIDGET, false)
        sliderRow("Transparansi widget", HanPrefs.KEY_WIDGET_OPACITY, 100, 100, "%", 10)
        choiceRow("Folder besar", "Tekan lama folder: ukuran 1×1 / 2×1 / 1×2 / 2×2") {
            AlertDialog.Builder(this)
                .setTitle("Folder besar")
                .setMessage(
                    "Tekan lama folder di layar utama, lalu pilih Ukuran. " +
                        "Folder 2×2, 2×1, atau 1×2 menampilkan isinya sebagai ikon " +
                        "yang bisa langsung diketuk untuk membuka aplikasi. " +
                        "Ketuk area kosong atau sel +N untuk membuka folder penuh. " +
                        "Menu yang sama juga berisi Nama otomatis, Ganti nama, dan Pindah folder.",
                )
                .setPositiveButton("Mengerti", null)
                .show()
        }
        // Upstream RotationHelper key: same prefs file, listener fires
        // immediately, no restart needed.
        switchRow("Putar layar utama (landscape)", "Tata letak menyesuaikan saat HP dimiringkan",
            "pref_allowRotation", false)
        cat("gerakan")
        choiceRow("Efek gulir halaman", scrollEffectLabel()) {
            val labels = arrayOf("Klasik", "Kubus", "Kartu", "Lipatan", "Zoom", "Putar", "Pudar")
            val values = arrayOf("klasik", "kubus", "kartu", "lipatan", "zoom", "putar", "pudar")
            AlertDialog.Builder(this)
                .setTitle("Efek gulir halaman")
                .setItems(labels) { _, which ->
                    HanPrefs.prefs(this).edit()
                        .putString(HanPrefs.KEY_SCROLL_EFFECT, values[which]).apply()
                    toast("Efek gulir: ${labels[which]}")
                    buildUi()
                }
                .show()
        }
        sliderRow("Kecepatan gulir", HanPrefs.KEY_SCROLL_SPEED, 50, 100, "%")

        cat("ikon")
        section("Paket ikon")
        choiceRow("Paket ikon (icon pack)", iconPackLabel()) { pickIconPack() }
        cat("laci")
        switchRow("Kategori otomatis laci",
            "Chip Semua/Sosial/Game/Produktivitas/Lainnya di bawah laci",
            HanPrefs.KEY_DRAWER_CATEGORIES, true)
        choiceRow("Grid laci aplikasi", drawerColumnsLabel()) {
            val labels = arrayOf("Otomatis (ikut grid utama)", "3 kolom", "4 kolom", "5 kolom", "6 kolom")
            val values = intArrayOf(0, 3, 4, 5, 6)
            AlertDialog.Builder(this)
                .setTitle("Grid laci aplikasi")
                .setItems(labels) { _, which ->
                    HanPrefs.prefs(this).edit()
                        .putInt(HanPrefs.KEY_DRAWER_COLUMNS, values[which]).apply()
                    toast("Grid laci: ${labels[which]} — berlaku setelah launcher dimulai ulang")
                    buildUi()
                }
                .show()
        }
        choiceRow("Sembunyikan aplikasi", "${HanPrefs.hiddenApps(this).size} tersembunyi") {
            pickHiddenApps()
        }

        cat("gerakan")
        section("Gestur")
        switchRow("Ketuk dua kali untuk tidur",
            "Butuh layanan aksesibilitas Han atau root",
            HanPrefs.KEY_DOUBLE_TAP_SLEEP, false) { enabled ->
            if (enabled && !HanSleepService.isEnabled() && !HanPrefs.rootEnabled(this)) {
                AlertDialog.Builder(this)
                    .setTitle("Aktifkan aksesibilitas")
                    .setMessage(
                        "Untuk mematikan layar tanpa root, aktifkan layanan " +
                            "\"Han Launcher\" di Pengaturan > Aksesibilitas. " +
                            "Layanan ini hanya mengunci layar, tidak membaca isi layar.",
                    )
                    .setPositiveButton("Buka pengaturan") { _, _ ->
                        try {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        } catch (e: Exception) {
                            toast("Pengaturan aksesibilitas tidak tersedia")
                        }
                    }
                    .setNegativeButton("Nanti", null)
                    .show()
            }
        }
        switchRow("Geser ke bawah: notifikasi", "Dari area atas layar utama",
            HanPrefs.KEY_SWIPE_DOWN_NOTIF, true)
        section("Sidebar tepi")
        switchRow("Sidebar tepi (edge panel)",
            "Handle tipis di tepi layar: ketuk/geser ke dalam untuk panel " +
                "aplikasi pin + aksi cepat. Panel juga bisa dibuka dari " +
                "tekan lama layar utama",
            HanPrefs.KEY_SIDEBAR, true)
        choiceRow("Sisi sidebar", sidebarSideLabel()) {
            val labels = arrayOf("Kanan", "Kiri")
            val values = arrayOf("kanan", "kiri")
            AlertDialog.Builder(this)
                .setTitle("Sisi sidebar")
                .setItems(labels) { _, which ->
                    HanPrefs.prefs(this).edit()
                        .putString(HanPrefs.KEY_SIDEBAR_SIDE, values[which]).apply()
                    toast("Sidebar di sisi ${labels[which].lowercase()}")
                    buildUi()
                }
                .show()
        }
        sliderRow("Posisi vertikal handle", HanPrefs.KEY_SIDEBAR_Y, 50, 80, "%", 20)
        choiceRow("Aplikasi di sidebar",
            "${HanPrefs.sidebarApps(this).size} aplikasi terpin (maks 12)") {
            pickSidebarApps()
        }

        cat("lainnya")
        section("Cadangan")
        choiceRow("Cadangkan tata letak & pengaturan", "Simpan ke berkas zip lokal") {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/zip"
                putExtra(Intent.EXTRA_TITLE, "han-launcher-backup.zip")
            }
            startActivityForResult(intent, REQ_BACKUP)
        }
        choiceRow("Pulihkan dari cadangan", "Launcher akan dimulai ulang setelah pulih") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/zip"
            }
            startActivityForResult(intent, REQ_RESTORE)
        }

        cat("lainnya")
        section("Root (opsional)")
        subtitle(
            "Fitur root mati secara bawaan. Hanya aktifkan jika HP sudah di-root. " +
                "Semua aksi meminta konfirmasi dulu dan tidak menghapus aplikasi sistem.",
        )
        rootSwitchRow()
        val rootOn = HanPrefs.rootEnabled(this)
        choiceRow("Bekukan / cairkan aplikasi", "pm disable-user, bisa dibatalkan", rootOn) {
            pickApp("Pilih aplikasi") { app -> confirmFreeze(app) }
        }
        choiceRow("Paksa berhenti aplikasi", "am force-stop", rootOn) {
            pickApp("Pilih aplikasi") { app ->
                confirm("Paksa berhenti ${app.label}?") {
                    runRoot { RootActions.forceStop(app.packageName) }
                }
            }
        }
        choiceRow("Bersihkan cache aplikasi", "Hanya cache, bukan data", rootOn) {
            pickApp("Pilih aplikasi") { app ->
                confirm("Bersihkan cache ${app.label}?") {
                    runRoot { RootActions.clearCache(app.packageName) }
                }
            }
        }
        choiceRow("Skala animasi sistem", "Desimal, mis. 0.5× lebih cepat", rootOn) {
            val scales = arrayOf(0f, 0.25f, 0.5f, 0.75f, 1f, 1.5f)
            val labels = scales.map { if (it == 0f) "Mati (0×)" else "$it×" }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Skala animasi sistem")
                .setItems(labels) { _, which ->
                    confirm("Terapkan skala animasi ${labels[which]} ke seluruh sistem?") {
                        runRoot { RootActions.setAnimationScale(scales[which]) }
                    }
                }
                .show()
        }
        choiceRow("Mulai ulang SystemUI", "Status bar & panel notifikasi dimuat ulang", rootOn) {
            confirm("Mulai ulang SystemUI sekarang?") {
                runRoot { RootActions.restartSystemUi() }
            }
        }
        choiceRow("Menu reboot lanjutan", "Normal / recovery / bootloader", rootOn) {
            val labels = arrayOf("Reboot normal", "Reboot ke recovery", "Reboot ke bootloader")
            val modes = arrayOf("normal", "recovery", "bootloader")
            AlertDialog.Builder(this)
                .setTitle("Menu reboot")
                .setItems(labels) { _, which ->
                    confirm("${labels[which]} sekarang? Pastikan pekerjaan tersimpan.") {
                        runRoot { RootActions.reboot(modes[which]) }
                    }
                }
                .show()
        }

        cat("lainnya")
        section("Tentang")
        subtitle(
            "Han Launcher berbasis AOSP Launcher3 (Apache-2.0) via port Gradle " +
                "LauncherC. Lihat ROADMAP.md di repo untuk rencana fitur bertahap.",
        )
    }

    // ---- modes & presets ----

    private fun modeLabel(mode: String): String = when (mode) {
        HanPrefs.MODE_STANDARD -> "Standar (tanpa laci)"
        HanPrefs.MODE_SIMPLE -> "Sederhana (ikon besar)"
        else -> "Laci aplikasi"
    }

    private fun applyMode(mode: String) {
        val prefs = HanPrefs.prefs(this)
        val previous = HanPrefs.mode(this)
        prefs.edit().putString(HanPrefs.KEY_MODE, mode).apply()
        when (mode) {
            HanPrefs.MODE_STANDARD -> {
                // Reconcile task places all apps (marked); disable the
                // unmarked SessionCommitReceiver path while in Standar.
                prefs.edit().putBoolean("pref_add_icon_to_home", false).apply()
                toast("Mode Standar: semua aplikasi dipindah ke layar utama")
            }
            HanPrefs.MODE_SIMPLE -> {
                val current = InvariantDeviceProfile.getCurrentGridName(this)
                if (current != null && current != "3_by_3") {
                    prefs.edit().putString(HanPrefs.KEY_PREV_GRID, current).apply()
                }
                InvariantDeviceProfile.INSTANCE.get(this).setCurrentGrid(this, "3_by_3")
                prefs.edit().putBoolean(HanPrefs.KEY_LABELS, true).apply()
                toast("Mode Sederhana: grid 3×3, ikon & teks besar")
            }
            else -> {
                if (previous == HanPrefs.MODE_SIMPLE) {
                    val prev = prefs.getString(HanPrefs.KEY_PREV_GRID, null)
                    if (prev != null) {
                        InvariantDeviceProfile.INSTANCE.get(this).setCurrentGrid(this, prev)
                    }
                }
                toast("Mode Laci aplikasi aktif")
            }
        }
        if (mode != HanPrefs.MODE_STANDARD) {
            prefs.edit().putBoolean("pref_add_icon_to_home", true).apply()
        }
        // Populate (Standar) or remove auto-added only (other modes).
        try {
            com.android.launcher3.LauncherAppState.getInstance(this).model
                .enqueueModelUpdateTask(HanStandardModeTask())
        } catch (e: Exception) {
            // Launcher.onResume reconcile will retry.
        }
        buildUi()
    }

    private fun applyPreset(name: String) {
        val edit = HanPrefs.prefs(this).edit()
        edit.putString(HanPrefs.KEY_PRESET, name)
        when {
            name.startsWith("Kaca") -> {
                edit.putBoolean(HanPrefs.KEY_GLASS, true)
                edit.putBoolean(HanPrefs.KEY_MATERIAL_YOU, true)
                edit.putBoolean(HanPrefs.KEY_LABELS, true)
                edit.putBoolean(HanPrefs.KEY_BW_SAVER, false)
            }
            name.startsWith("Minimal") -> {
                edit.putBoolean(HanPrefs.KEY_GLASS, false)
                edit.putBoolean(HanPrefs.KEY_LABELS, false)
                edit.putBoolean(HanPrefs.KEY_BW_SAVER, false)
            }
            name.startsWith("Warna") -> {
                edit.putBoolean(HanPrefs.KEY_GLASS, true)
                edit.putBoolean(HanPrefs.KEY_MATERIAL_YOU, true)
                edit.putBoolean("themed_icons", true)
                edit.putBoolean(HanPrefs.KEY_LABELS, true)
            }
            else -> {
                edit.putBoolean(HanPrefs.KEY_GLASS, true)
                edit.putBoolean(HanPrefs.KEY_MATERIAL_YOU, false)
                edit.putBoolean(HanPrefs.KEY_LABELS, true)
                edit.putBoolean(HanPrefs.KEY_BW_SAVER, false)
            }
        }
        edit.apply()
        toast("Preset $name diterapkan")
        buildUi()
    }

    private fun currentGridLabel(): String {
        val name = InvariantDeviceProfile.getCurrentGridName(this) ?: return "otomatis"
        val label = name.replace("_by_", " × ")
        return if (name == "4_by_6") "$label · iOS" else label
    }

    private fun drawerColumnsLabel(): String {
        val cols = HanPrefs.drawerColumns(this)
        return if (cols == 0) "Otomatis" else "$cols kolom"
    }

    /** Mini dot-grid preview drawn for each grid option. */
    private inner class GridPreviewView(
        private val cols: Int,
        private val rows: Int,
        private val dock: Int,
    ) : View(this@HanSettingsActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val dark = HanGlass.isDark(context)
            paint.color = if (dark) Color.WHITE else Color.BLACK
            val w = width.toFloat()
            val h = height.toFloat()
            val cellW = w / cols
            val gridH = h * 0.82f
            val cellH = gridH / rows
            val r = minOf(cellW, cellH) * 0.30f
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    val cx = cellW * col + cellW / 2f
                    val cy = cellH * row + cellH / 2f
                    canvas.drawRoundRect(
                        RectF(cx - r, cy - r, cx + r, cy + r),
                        r * 0.45f, r * 0.45f, paint,
                    )
                }
            }
            // Dock pill with its icons.
            paint.alpha = 70
            canvas.drawRoundRect(
                RectF(2f, h * 0.86f, w - 2f, h - 2f),
                h * 0.07f, h * 0.07f, paint,
            )
            paint.alpha = 255
            val dockCellW = w / dock
            val dr = minOf(dockCellW, h * 0.14f) * 0.32f
            for (col in 0 until dock) {
                val cx = dockCellW * col + dockCellW / 2f
                val cy = h * 0.93f
                canvas.drawRoundRect(
                    RectF(cx - dr, cy - dr, cx + dr, cy + dr),
                    dr * 0.45f, dr * 0.45f, paint,
                )
            }
        }
    }

    private data class GridOption(
        val name: String, val cols: Int, val rows: Int, val dock: Int,
        val label: String, val subtitle: String,
    )

    private fun showGridPicker() {
        val options = listOf(
            GridOption("3_by_3", 3, 3, 3, "3 × 3", "Sederhana, ikon besar"),
            GridOption("4_by_4", 4, 4, 4, "4 × 4", "Klasik ringkas"),
            GridOption("4_by_5", 4, 5, 4, "4 × 5", "Klasik lega"),
            GridOption("4_by_6", 4, 6, 4, "4 × 6 · iOS",
                "Ala iOS: 6 baris, dock 4 ikon, label tampil"),
            GridOption("5_by_5", 5, 5, 5, "5 × 5", "Padat seimbang"),
            GridOption("5_by_6", 5, 6, 5, "5 × 6", "Padat maksimal"),
            GridOption("6_by_5", 6, 5, 6, "6 × 5", "Lebar, gaya tablet"),
        )
        val current = InvariantDeviceProfile.getCurrentGridName(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(16))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Grid layar utama")
            .setView(ScrollView(this).apply { addView(container) })
            .setNegativeButton("Batal", null)
            .create()
        options.forEach { option ->
            val selected = option.name == current
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = HanGlass.background(
                    this@HanSettingsActivity, 24f, if (selected) 1.6f else 0.8f,
                )
                isClickable = true
                setOnClickListener {
                    InvariantDeviceProfile.INSTANCE.get(this@HanSettingsActivity)
                        .setCurrentGrid(this@HanSettingsActivity, option.name)
                    if (option.name == "4_by_6") {
                        // iOS preset: labels on + floating dock border on.
                        // Reversible any time from their own toggles.
                        HanPrefs.prefs(this@HanSettingsActivity).edit()
                            .putBoolean(HanPrefs.KEY_LABELS, true)
                            .putBoolean(HanPrefs.KEY_DOCK_BORDER, true)
                            .apply()
                    }
                    toast("Grid ${option.label} diterapkan — tata letak tiap grid tersimpan sendiri")
                    dialog.dismiss()
                    buildUi()
                }
            }
            row.addView(
                GridPreviewView(option.cols, option.rows, option.dock),
                LinearLayout.LayoutParams(dp(54), dp(76)),
            )
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), 0, 0, 0)
            }
            texts.addView(TextView(this).apply {
                text = option.label
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(fg())
            })
            texts.addView(TextView(this).apply {
                text = option.subtitle
                textSize = 13f
                setTextColor(sub())
            })
            row.addView(texts, LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (selected) {
                row.addView(TextView(this).apply {
                    text = "✓"
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(fg())
                })
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            lp.topMargin = dp(10)
            container.addView(row, lp)
        }
        dialog.show()
    }

    // ---- icon pack & hidden apps ----

    private fun iconPackLabel(): String {
        val pkg = HanPrefs.iconPack(this)
        if (pkg.isEmpty()) return "Bawaan"
        return try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(pkg, 0),
            ).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    private fun pickIconPack() {
        toast("Mencari paket ikon…")
        Thread {
            val packs = IconPackManager.discover(this)
            runOnUiThread {
                if (packs.isEmpty()) {
                    AlertDialog.Builder(this)
                        .setTitle("Paket ikon")
                        .setMessage(
                            "Belum ada paket ikon terpasang. Pasang aplikasi icon pack " +
                                "apa pun (format ADW/Nova/GO), lalu pilih di sini.",
                        )
                        .setPositiveButton("Oke", null)
                        .show()
                    return@runOnUiThread
                }
                val labels = (listOf("Bawaan (tanpa paket ikon)") + packs.map { it.label })
                    .toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("Paket ikon")
                    .setItems(labels) { _, which ->
                        val selected = if (which == 0) "" else packs[which - 1].packageName
                        IconPackManager.clearCache()
                        HanPrefs.prefs(this).edit()
                            .putString(HanPrefs.KEY_ICON_PACK, selected).apply()
                        toast("Paket ikon diterapkan, ikon dimuat ulang")
                        buildUi()
                    }
                    .show()
            }
        }.start()
    }

    private data class AppEntry(
        val label: String,
        val component: ComponentName,
        val packageName: String,
        val enabled: Boolean,
    )

    private fun loadApps(): List<AppEntry> {
        val launcherApps = getSystemService(LauncherApps::class.java)
        val list = launcherApps.getActivityList(null, Process.myUserHandle())
        return list.map {
            AppEntry(
                label = it.label?.toString() ?: it.componentName.packageName,
                component = it.componentName,
                packageName = it.componentName.packageName,
                enabled = it.applicationInfo.enabled,
            )
        }.sortedBy { it.label.lowercase() }
    }

    private fun pickHiddenApps() {
        Thread {
            val apps = loadApps()
            val hidden = HanPrefs.hiddenApps(this).toMutableSet()
            val checked = apps.map { hidden.contains(it.component.flattenToString()) }
                .toBooleanArray()
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Sembunyikan aplikasi")
                    .setMultiChoiceItems(
                        apps.map { it.label }.toTypedArray(), checked,
                    ) { _, which, isChecked ->
                        val key = apps[which].component.flattenToString()
                        if (isChecked) hidden.add(key) else hidden.remove(key)
                    }
                    .setPositiveButton("Simpan") { _, _ ->
                        HanPrefs.setHiddenApps(this, hidden)
                        toast("${hidden.size} aplikasi disembunyikan")
                        buildUi()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }.start()
    }

    private fun sidebarSideLabel(): String =
        if (HanPrefs.sidebarSide(this) == "kiri") "Kiri" else "Kanan"

    private fun pickSidebarApps() {
        Thread {
            val apps = loadApps()
            val pinned = HanPrefs.sidebarApps(this).toMutableList()
            val checked = apps.map {
                pinned.contains(it.component.flattenToString())
            }.toBooleanArray()
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Aplikasi di sidebar (maks 12)")
                    .setMultiChoiceItems(
                        apps.map { it.label }.toTypedArray(), checked,
                    ) { _, which, isChecked ->
                        val key = apps[which].component.flattenToString()
                        if (isChecked) {
                            if (!pinned.contains(key)) pinned.add(key)
                        } else {
                            pinned.remove(key)
                        }
                    }
                    .setPositiveButton("Simpan") { _, _ ->
                        HanPrefs.setSidebarApps(this, pinned.take(12))
                        toast("${pinned.take(12).size} aplikasi di sidebar")
                        buildUi()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }.start()
    }

    private fun pickApp(title: String, onPick: (AppEntry) -> Unit) {
        Thread {
            val apps = loadApps()
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setItems(apps.map {
                        if (it.enabled) it.label else "${it.label} (beku)"
                    }.toTypedArray()) { _, which -> onPick(apps[which]) }
                    .show()
            }
        }.start()
    }

    // ---- root ----

    private fun rootSwitchRow() {
        if (!showCat()) return
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(this).apply {
            text = "Aktifkan fitur root"
            textSize = 16f
            setTextColor(fg())
        })
        val status = TextView(this).apply {
            textSize = 13f
            setTextColor(sub())
        }
        texts.addView(status)
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val switch = Switch(this)
        row.addView(switch)
        root.addView(row)

        fun refresh() {
            if (switch.isChecked != HanPrefs.rootEnabled(this)) {
                switch.setOnCheckedChangeListener(null)
                switch.isChecked = HanPrefs.rootEnabled(this)
                attachRootListener(switch, status)
            }
            status.text = when {
                HanPrefs.rootEnabled(this) -> "Aktif — aksi root tersedia di bawah"
                RootActions.hasSuBinary() -> "Biner su terdeteksi, belum diaktifkan"
                else -> "Tidak ada biner su terdeteksi di HP ini"
            }
        }
        attachRootListener(switch, status)
        refresh()
        refreshers.add { refresh() }
    }

    private fun attachRootListener(switch: Switch, status: TextView) {
        switch.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked) {
                HanPrefs.prefs(this).edit()
                    .putBoolean(HanPrefs.KEY_ROOT_ENABLED, false).apply()
                buildUi()
                return@setOnCheckedChangeListener
            }
            switch.isEnabled = false
            status.text = "Meminta akses root…"
            Thread {
                val granted = RootActions.requestRoot()
                runOnUiThread {
                    switch.isEnabled = true
                    if (granted) {
                        HanPrefs.prefs(this).edit()
                            .putBoolean(HanPrefs.KEY_ROOT_ENABLED, true).apply()
                        toast("Akses root diberikan")
                    } else {
                        toast("Akses root ditolak / tidak tersedia")
                    }
                    buildUi()
                }
            }.start()
        }
    }

    private fun confirmFreeze(app: AppEntry) {
        if (app.enabled) {
            confirm(
                "Bekukan ${app.label}? Aplikasi dinonaktifkan untuk pengguna ini " +
                    "dan bisa dicairkan lagi dari sini. Data tidak dihapus.",
            ) { runRoot { RootActions.freezeApp(app.packageName) } }
        } else {
            confirm("Cairkan ${app.label}?") {
                runRoot { RootActions.unfreezeApp(app.packageName) }
            }
        }
    }

    private fun runRoot(action: () -> Pair<Int, String>) {
        Thread {
            val (code, output) = action()
            runOnUiThread {
                toast(
                    if (code == 0) "Berhasil" else "Gagal: ${output.take(120)}",
                )
                buildUi()
            }
        }.start()
    }

    // ---- backup / restore ----

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            REQ_BACKUP -> Thread {
                val ok = backupTo(uri)
                runOnUiThread {
                    toast(if (ok) "Cadangan tersimpan" else "Cadangan gagal")
                }
            }.start()
            REQ_RESTORE -> confirm(
                "Pulihkan cadangan ini? Tata letak & pengaturan saat ini ditimpa, " +
                    "lalu launcher dimulai ulang.",
            ) {
                Thread {
                    val ok = restoreFrom(uri)
                    runOnUiThread {
                        if (ok) {
                            toast("Pulih, launcher dimulai ulang…")
                            restartProcess()
                        } else {
                            toast("Pemulihan gagal, berkas tidak valid")
                        }
                    }
                }.start()
            }
        }
    }

    private fun backupFiles(): List<File> {
        val files = ArrayList<File>()
        val dbDir = getDatabasePath("launcher.db").parentFile
        dbDir?.listFiles()?.filter {
            it.name.startsWith("launcher") && it.name.endsWith(".db")
        }?.let { files.addAll(it) }
        val prefsDir = File(dataDir, "shared_prefs")
        prefsDir.listFiles()?.filter { it.name.endsWith(".xml") }
            ?.let { files.addAll(it) }
        return files
    }

    private fun backupTo(uri: Uri): Boolean {
        return try {
            contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(out).use { zip ->
                    for (file in backupFiles()) {
                        val entryName = if (file.name.endsWith(".db")) {
                            "databases/${file.name}"
                        } else {
                            "shared_prefs/${file.name}"
                        }
                        zip.putNextEntry(ZipEntry(entryName))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            } != null
        } catch (e: Exception) {
            false
        }
    }

    private fun restoreFrom(uri: Uri): Boolean {
        // Avoid stale auto-added ids pointing at restored items.
        HanPrefs.setAutoItemIds(this, emptySet())
        return try {
            var restored = 0
            contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        val target = when {
                            name.startsWith("databases/") &&
                                name.endsWith(".db") &&
                                !name.contains("..") ->
                                File(getDatabasePath("launcher.db").parentFile,
                                    File(name).name)
                            name.startsWith("shared_prefs/") &&
                                name.endsWith(".xml") &&
                                !name.contains("..") ->
                                File(File(dataDir, "shared_prefs"), File(name).name)
                            else -> null
                        }
                        if (target != null) {
                            target.parentFile?.mkdirs()
                            target.outputStream().use { zip.copyTo(it) }
                            restored++
                        }
                        entry = zip.nextEntry
                    }
                }
            }
            restored > 0
        } catch (e: Exception) {
            false
        }
    }

    private fun restartProcess() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    // ---- small UI helpers ----

    private fun title(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(fg())
        })
    }

    private fun subtitle(text: String) {
        if (activeCat != "hub" && !showCat()) return
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(sub())
            setPadding(0, dp(4), 0, dp(8))
        })
    }

    private fun section(text: String) {
        if (!showCat()) return
        root.addView(TextView(this).apply {
            this.text = text.uppercase()
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(HanGlass.accentColor(this@HanSettingsActivity))
            setPadding(0, dp(22), 0, dp(6))
        })
    }


    private var glassPreviewView: TextView? = null

    private fun glassPreview() {
        if (!showCat()) return
        // Real liquid-glass preview (QWEA0) with label inside.
        val glass = LiquidGlassView(this)
        val label = TextView(this).apply {
            text = "Pratinjau kaca cair asli"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(fg())
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        glass.addView(label, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (!HanLiquidGlass.configure(glass, 30f)) {
            glass.background = HanGlass.background(this, 30f, 1f)
        }
        val glp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        glp.topMargin = dp(8); glp.bottomMargin = dp(4)
        glass.layoutParams = glp
        root.addView(glass)
        glassPreviewView = label
        val preview = TextView(this).apply {
            text = ""
            visibility = android.view.View.GONE
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(fg())
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = HanGlass.background(this@HanSettingsActivity, 30f, 1f)
        }
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8); lp.bottomMargin = dp(4)
        preview.layoutParams = lp
        root.addView(preview)
        glassPreviewView = preview
    }

    private fun refreshGlassPreview() {
        glassPreviewView?.background = HanGlass.background(this, 30f, 1f)
    }

    private fun atmosphereLabel(): String = when (HanPrefs.atmosphere(this)) {
        "redup" -> "Redup"; "vignette" -> "Vignette"
        "cahaya" -> "Cahaya"; "kabut" -> "Kabut"; else -> "Mati"
    }

    private fun scrollEffectLabel(): String = when (HanPrefs.scrollEffect(this)) {
        "kubus" -> "Kubus"
        "kartu" -> "Kartu"
        "lipatan" -> "Lipatan"
        "zoom" -> "Zoom"
        "putar" -> "Putar"
        "pudar" -> "Pudar"
        else -> "Klasik"
    }

    private fun sliderRow(
        label: String,
        key: String,
        default: Int,
        max: Int,
        unit: String,
        min: Int = 0,
    ) {
        if (!showCat()) return
        val value = HanPrefs.prefs(this).getInt(key, default).coerceIn(min, max)
        val titleView = TextView(this).apply {
            text = "$label: $value$unit"
            textSize = 16f
            setTextColor(fg())
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(titleView)
        val seek = SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val v = progress + min
                    titleView.text = "$label: $v$unit"
                    HanPrefs.prefs(this@HanSettingsActivity).edit().putInt(key, v).apply()
                    refreshGlassPreview()
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        root.addView(seek)
    }

    private fun switchRow(
        label: String,
        summary: String,
        key: String,
        default: Boolean,
        onChanged: ((Boolean) -> Unit)? = null,
    ) {
        if (!showCat()) return
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(this).apply {
            text = label
            textSize = 16f
            setTextColor(fg())
        })
        texts.addView(TextView(this).apply {
            text = summary
            textSize = 13f
            setTextColor(sub())
        })
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val switch = Switch(this)
        switch.isChecked = HanPrefs.prefs(this).getBoolean(key, default)
        switch.setOnCheckedChangeListener { _, isChecked ->
            HanPrefs.prefs(this).edit().putBoolean(key, isChecked).apply()
            onChanged?.invoke(isChecked)
        }
        row.addView(switch)
        root.addView(row)
        refreshers.add {
            val value = HanPrefs.prefs(this).getBoolean(key, default)
            if (switch.isChecked != value) {
                switch.setOnCheckedChangeListener(null)
                switch.isChecked = value
                switch.setOnCheckedChangeListener { _, isChecked ->
                    HanPrefs.prefs(this).edit().putBoolean(key, isChecked).apply()
                    onChanged?.invoke(isChecked)
                }
            }
        }
    }

    private fun choiceRow(
        label: String,
        value: String,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        if (!showCat()) return
        choiceRowAlways(label, value, enabled, onClick)
    }

    private fun choiceRowAlways(
        label: String,
        value: String,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.4f
            if (enabled) setOnClickListener { onClick() }
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 16f
            setTextColor(fg())
        })
        row.addView(TextView(this).apply {
            text = value
            textSize = 13f
            setTextColor(sub())
        })
        root.addView(row)
    }

    private fun confirm(message: String, action: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton("Ya") { _, _ -> action() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_CATEGORY = "han_category"
        private const val REQ_BACKUP = 4101
        private const val REQ_RESTORE = 4102
    }
}
