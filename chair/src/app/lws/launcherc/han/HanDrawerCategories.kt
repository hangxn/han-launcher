package app.lws.launcherc.han

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.android.launcher3.model.data.ItemInfo
import java.util.function.IntConsumer

/**
 * Han Launcher drawer auto-categories (app-library style chips):
 * Semua / Sosial / Game / Produktivitas / Lainnya.
 *
 * Classification uses ApplicationInfo.category (declared by the app)
 * first, then package/label keyword heuristics for apps that declare
 * nothing. Results are cached per package. Own implementation.
 */
object HanDrawerCategories {

    const val CAT_ALL = 0
    const val CAT_SOCIAL = 1
    const val CAT_GAME = 2
    const val CAT_PRODUCTIVITY = 3
    const val CAT_OTHER = 4

    @JvmField
    val LABELS = arrayOf("Semua", "Sosial", "Game", "Produktivitas", "Lainnya")

    private val cache = HashMap<String, Int>()

    private val SOCIAL_KEYS = listOf(
        "whatsapp", "telegram", "instagram", "facebook", "messenger",
        "twitter", "tiktok", "discord", "signal", "threads", "snapchat",
        "wechat", ".line.", "chat", "sosial", "social",
    )
    private val GAME_KEYS = listOf(
        "game", "mobilelegends", "mlbb", "pubg", "freefire", "roblox",
        "minecraft", "genshin", "arena", "battle", "racing", "puzzle",
        "candy", "clash", "legends", "shooter", "rpg",
    )
    private val PRODUCTIVITY_KEYS = listOf(
        "docs", "sheets", "slides", "drive", "gmail", "mail", "calendar",
        "kalender", "notes", "catatan", "office", "notion", "todo",
        "kantor", "bank", "wallet", "dompet", "pay", "shop", "belanja",
        "store", "file", "berkas", "pdf", "scan", "translate",
    )

    @JvmStatic
    fun classify(context: Context, packageName: String, label: String): Int {
        cache[packageName]?.let { return it }
        val hay = (packageName + " " + label).lowercase()
        var result = when {
            SOCIAL_KEYS.any { hay.contains(it) } -> CAT_SOCIAL
            GAME_KEYS.any { hay.contains(it) } -> CAT_GAME
            PRODUCTIVITY_KEYS.any { hay.contains(it) } -> CAT_PRODUCTIVITY
            else -> CAT_OTHER
        }
        if (result == CAT_OTHER) {
            try {
                val info = context.packageManager.getApplicationInfo(packageName, 0)
                result = when (info.category) {
                    ApplicationInfo.CATEGORY_GAME -> CAT_GAME
                    ApplicationInfo.CATEGORY_SOCIAL -> CAT_SOCIAL
                    ApplicationInfo.CATEGORY_PRODUCTIVITY,
                    ApplicationInfo.CATEGORY_MAPS,
                    ApplicationInfo.CATEGORY_NEWS -> CAT_PRODUCTIVITY
                    else -> CAT_OTHER
                }
            } catch (e: Exception) {
                // Package vanished mid-filter; keep Lainnya.
            }
        }
        cache[packageName] = result
        return result
    }

    /** Filter predicate for AlphabeticalAppsList; called from Java. */
    @JvmStatic
    fun matches(context: Context, item: ItemInfo?, category: Int): Boolean {
        if (category == CAT_ALL || item == null) return true
        val component = item.getTargetComponent() ?: return category == CAT_OTHER
        val label = item.title?.toString() ?: ""
        return classify(context, component.packageName, label) == category
    }

    /** Horizontal chip row for the drawer header area. */
    @JvmStatic
    fun buildChips(context: Context, selected: Int, onPick: IntConsumer): View {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val dark = HanGlass.isDark(context)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(6), dp(16), dp(6))
        }
        LABELS.forEachIndexed { index, label ->
            val isSelected = index == selected
            val chip = TextView(context).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding(dp(16), dp(8), dp(16), dp(8))
                setTextColor(
                    when {
                        isSelected && dark -> Color.BLACK
                        isSelected -> Color.WHITE
                        dark -> Color.WHITE
                        else -> Color.BLACK
                    },
                )
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(
                        when {
                            isSelected && dark -> Color.WHITE
                            isSelected -> Color.BLACK
                            dark -> Color.argb(70, 255, 255, 255)
                            else -> Color.argb(28, 0, 0, 0)
                        },
                    )
                    setStroke(
                        dp(1),
                        if (dark) Color.argb(90, 255, 255, 255)
                        else Color.argb(60, 0, 0, 0),
                    )
                }
                isClickable = true
                setOnClickListener { onPick.accept(index) }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            if (index > 0) lp.leftMargin = dp(8)
            row.addView(chip, lp)
        }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
    }
}
