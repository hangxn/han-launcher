package app.lws.launcherc.han

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.os.Build
import android.util.Log
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Third-party icon pack support (ADW/GO/Nova style `appfilter.xml`).
 *
 * Discovery uses the standard theme intents icon packs declare. Parsing is
 * fully guarded: a malformed pack yields no icons, never a crash, and every
 * lookup falls back to the app's own icon.
 */
object IconPackManager {
    private const val TAG = "HanIconPack"

    private val THEME_INTENTS = listOf(
        "org.adw.launcher.THEMES",
        "com.gau.go.launcherex.theme",
        "com.dlto.atom.launcher.THEME",
        "com.novalauncher.THEME",
    )

    data class Pack(val packageName: String, val label: String)

    private class PackData(
        val packageName: String,
        val resources: Resources,
        val componentToDrawable: Map<String, String>,
        val iconBack: List<String>,
        val iconMask: String?,
        val iconUpon: String?,
        val scale: Float,
    )

    @Volatile private var cached: PackData? = null
    @Volatile private var cachedFor: String = ""

    fun discover(context: Context): List<Pack> {
        val pm = context.packageManager
        val found = LinkedHashMap<String, String>()
        for (action in THEME_INTENTS) {
            try {
                val intent = Intent(action)
                @Suppress("DEPRECATION")
                val resolved = pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
                for (ri in resolved) {
                    val pkg = ri.activityInfo.packageName ?: continue
                    if (pkg == context.packageName) continue
                    if (!found.containsKey(pkg)) {
                        found[pkg] = ri.loadLabel(pm)?.toString() ?: pkg
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "discovery failed for $action", e)
            }
        }
        // Some packs only declare the category form.
        try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME")
            @Suppress("DEPRECATION")
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val pkg = ri.activityInfo.packageName ?: continue
                if (pkg != context.packageName && !found.containsKey(pkg)) {
                    found[pkg] = ri.loadLabel(pm)?.toString() ?: pkg
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "category discovery failed", e)
        }
        return found.entries.map { Pack(it.key, it.value) }
            .sortedBy { it.label.lowercase() }
    }

    /** Identity string folded into the icon system state for cache invalidation. */
    fun identity(context: Context): String {
        val pkg = HanPrefs.iconPack(context)
        if (pkg.isEmpty()) return "iconpack=none"
        val version = try {
            val info = context.packageManager.getPackageInfo(pkg, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (e: Exception) {
            -1L
        }
        return "iconpack=$pkg@$version"
    }

    fun clearCache() {
        synchronized(this) {
            cached = null
            cachedFor = ""
        }
    }

    /**
     * Returns the pack drawable for [component], or null to fall back to the
     * app's own icon. Safe to call from icon-loading threads.
     */
    fun getIcon(context: Context, component: ComponentName, iconDpi: Int): Drawable? {
        val pkg = HanPrefs.iconPack(context)
        if (pkg.isEmpty()) return null
        return try {
            val data = loadPack(context, pkg) ?: return null
            val drawableName = data.componentToDrawable[component.flattenToString()]
                ?: data.componentToDrawable[component.flattenToShortString()]
                ?: return null
            val base = loadDrawable(data, drawableName, iconDpi) ?: return null
            wrap(context, data, base, iconDpi)
        } catch (e: Exception) {
            Log.w(TAG, "getIcon failed for $component", e)
            null
        }
    }

    private fun loadPack(context: Context, pkg: String): PackData? {
        cached?.let { if (cachedFor == pkg) return it }
        synchronized(this) {
            cached?.let { if (cachedFor == pkg) return it }
            val data = try {
                parsePack(context, pkg)
            } catch (e: Exception) {
                Log.w(TAG, "parsePack failed for $pkg", e)
                null
            }
            cached = data
            cachedFor = pkg
            return data
        }
    }

    private fun parsePack(context: Context, pkg: String): PackData? {
        val pm = context.packageManager
        val res = try {
            pm.getResourcesForApplication(pkg)
        } catch (e: Exception) {
            return null
        }
        val map = HashMap<String, String>()
        val backs = ArrayList<String>()
        var mask: String? = null
        var upon: String? = null
        var scale = 1f

        fun handle(parser: XmlPullParser) {
            var type = parser.eventType
            while (type != XmlPullParser.END_DOCUMENT) {
                if (type == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "item" -> {
                            val comp = parser.getAttributeValue(null, "component")
                            val drawable = parser.getAttributeValue(null, "drawable")
                            if (comp != null && drawable != null) {
                                val cn = parseComponent(comp)
                                if (cn != null) {
                                    map[cn.flattenToString()] = drawable
                                    map[cn.flattenToShortString()] = drawable
                                }
                            }
                        }
                        "iconback" -> {
                            for (i in 1..5) {
                                parser.getAttributeValue(null, "img$i")?.let { backs.add(it) }
                            }
                        }
                        "iconmask" -> mask = parser.getAttributeValue(null, "img1")
                        "iconupon" -> upon = parser.getAttributeValue(null, "img1")
                        "scale" -> scale =
                            parser.getAttributeValue(null, "factor")?.toFloatOrNull() ?: 1f
                    }
                }
                type = parser.next()
            }
        }

        var parsed = false
        val xmlId = res.getIdentifier("appfilter", "xml", pkg)
        if (xmlId != 0) {
            try {
                val parser = res.getXml(xmlId)
                try {
                    handle(parser)
                } finally {
                    parser.close()
                }
                parsed = true
            } catch (e: Exception) {
                Log.w(TAG, "appfilter xml parse failed", e)
            }
        }
        if (!parsed) {
            try {
                val factory = XmlPullParserFactory.newInstance()
                factory.isNamespaceAware = false
                val parser = factory.newPullParser()
                res.assets.open("appfilter.xml").use { input ->
                    parser.setInput(input, "UTF-8")
                    handle(parser)
                }
                parsed = true
            } catch (e: Exception) {
                Log.w(TAG, "appfilter asset parse failed", e)
            }
        }
        if (!parsed || map.isEmpty()) return null
        return PackData(pkg, res, map, backs, mask, upon, scale.coerceIn(0.5f, 1.5f))
    }

    private fun parseComponent(raw: String): ComponentName? {
        var s = raw.trim()
        if (s.startsWith("ComponentInfo{") && s.endsWith("}")) {
            s = s.substring("ComponentInfo{".length, s.length - 1)
        }
        return try {
            ComponentName.unflattenFromString(s)
        } catch (e: Exception) {
            null
        }
    }

    private fun loadDrawable(data: PackData, name: String, iconDpi: Int): Drawable? {
        val id = data.resources.getIdentifier(name, "drawable", data.packageName)
        if (id == 0) return null
        return try {
            if (iconDpi > 0) {
                data.resources.getDrawableForDensity(id, iconDpi, null)
            } else {
                @Suppress("DEPRECATION") data.resources.getDrawable(id)
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Applies iconback/iconmask/iconupon compositing when the pack provides
     * them, then wraps the result so the launcher's adaptive-icon masking
     * does not shrink an already-shaped pack icon.
     */
    private fun wrap(context: Context, data: PackData, base: Drawable, iconDpi: Int): Drawable {
        val needsComposite = data.iconBack.isNotEmpty() || data.iconMask != null ||
            data.iconUpon != null
        val drawable: Drawable = if (needsComposite) {
            composite(data, base, iconDpi) ?: base
        } else {
            base
        }
        if (drawable is AdaptiveIconDrawable) return drawable
        // Negative inset counteracts the adaptive-icon safe-zone shrink.
        val fg = InsetDrawable(drawable.mutate(), -0.22f)
        return AdaptiveIconDrawable(ColorDrawable(Color.TRANSPARENT), fg)
    }

    private fun composite(data: PackData, base: Drawable, iconDpi: Int): Drawable? {
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val full = Rect(0, 0, size, size)
        try {
            data.iconBack.firstOrNull()?.let { name ->
                loadDrawable(data, name, iconDpi)?.let {
                    it.bounds = full
                    it.draw(canvas)
                }
            }
            val inset = ((1f - data.scale) * size / 2f).toInt()
            base.bounds = Rect(inset, inset, size - inset, size - inset)
            base.draw(canvas)
            data.iconMask?.let { name ->
                loadDrawable(data, name, iconDpi)?.let { maskDrawable ->
                    val maskBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val maskCanvas = Canvas(maskBitmap)
                    maskDrawable.bounds = full
                    maskDrawable.draw(maskCanvas)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                    canvas.drawBitmap(maskBitmap, 0f, 0f, paint)
                    maskBitmap.recycle()
                }
            }
            data.iconUpon?.let { name ->
                loadDrawable(data, name, iconDpi)?.let {
                    it.bounds = full
                    it.draw(canvas)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "composite failed", e)
            return null
        }
        return BitmapDrawable(data.resources, bitmap)
    }
}
