package app.lws.launcherc.han

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.liquidglass.LiquidGlassView

/**
 * Han Launcher Google search bar (QSB), restored in v2.1.
 *
 * Root cause of the "Google Search disappeared" bug: the base
 * `search_container_hotseat.xml` is an empty 0dp View stub — in AOSP the
 * real QSB widget is injected by the Google app / QuickStep, which this
 * standalone launcher does not have. The hotseat still reserved QSB space,
 * which is also why the v2 glass dock looked like a tall empty pill.
 *
 * This is an own implementation: a liquid-glass pill that opens Google
 * search through official intents (Google app first, generic web search,
 * then the browser). No Google assets are bundled; the label is plain text.
 */
class HanSearchBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0,
) : LiquidGlassView(context, attrs, defStyle) {

    init {
        val density = resources.displayMetrics.density
        fun dp(v: Float) = (v * density).toInt()
        val dark = HanGlass.isDark(context)
        val fg = if (dark) Color.WHITE else Color.rgb(32, 33, 36)
        val sub = if (dark) Color.argb(200, 255, 255, 255) else Color.rgb(95, 99, 104)

        if (!HanLiquidGlass.configure(this, 26f)) {
            background = HanGlass.background(context, 26f, 1f)
        }
        isClickable = true
        isFocusable = true
        contentDescription = "Telusuri Google"
        setOnClickListener { openSearch() }

        val icon = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_menu_search)
            setColorFilter(sub)
            layoutParams = LayoutParams(dp(22f), dp(22f), Gravity.START or Gravity.CENTER_VERTICAL)
                .apply { leftMargin = dp(16f) }
        }
        addView(icon)

        val label = TextView(context).apply {
            text = "Telusuri Google"
            textSize = 16f
            setTextColor(sub)
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT,
                Gravity.START or Gravity.CENTER_VERTICAL,
            ).apply { leftMargin = dp(48f) }
        }
        addView(label)

        val mic = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_btn_speak_now)
            setColorFilter(fg)
            contentDescription = "Pencarian suara"
            isClickable = true
            isFocusable = true
            setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
            layoutParams = LayoutParams(dp(44f), dp(44f), Gravity.END or Gravity.CENTER_VERTICAL)
                .apply { rightMargin = dp(6f) }
            setOnClickListener { openVoiceSearch() }
        }
        addView(mic)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refreshGlass()
    }

    /** Re-read glass sliders after returning from Han settings. */
    fun refreshGlass() {
        if (HanLiquidGlass.configure(this, 26f)) {
            background = null
        } else {
            background = HanGlass.background(context, 26f, 1f)
        }
    }

    private fun tryStart(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    private fun openSearch() {
        val googlePkg = "com.google.android.googlequicksearchbox"
        val attempts = listOf(
            Intent(Intent.ACTION_WEB_SEARCH).setPackage(googlePkg)
                .putExtra(SearchManager.QUERY, ""),
            Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH")
                .setPackage(googlePkg),
            Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, ""),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
        )
        if (attempts.none { tryStart(it) }) {
            Toast.makeText(context, "Aplikasi pencarian tidak tersedia", Toast.LENGTH_SHORT)
                .show()
        }
    }

    private fun openVoiceSearch() {
        val googlePkg = "com.google.android.googlequicksearchbox"
        val attempts = listOf(
            Intent("android.speech.action.VOICE_SEARCH_HANDS_FREE").setPackage(googlePkg),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH).setPackage(googlePkg),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH),
        )
        if (attempts.none { tryStart(it) }) openSearch()
    }
}
