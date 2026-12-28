package app.lws.launcherc.han

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.android.launcher3.BubbleTextView
import com.android.launcher3.Launcher
import com.android.launcher3.LauncherSettings
import com.android.launcher3.folder.FolderIcon
import com.android.launcher3.model.data.FolderInfo
import com.android.launcher3.touch.ItemLongClickListener

/**
 * Han enlarged folders (v2.5): a folder may span 1x1 (default), 2x1, 1x2 or
 * 2x2 workspace cells. The span lives in the layout DB (ItemInfo.spanX/spanY
 * are persisted by the base), so it survives restart, backup/restore and
 * per-grid layout DBs. Enlarged folders render their first contents as real
 * tappable icons inside a liquid-glass card; tapping empty space or the
 * "+N" cell opens the full folder.
 */
object HanEnlargedFolder {

    fun isEnlarged(info: FolderInfo?): Boolean =
        info != null && (info.spanX > 1 || info.spanY > 1)

    /** Long-press menu for a folder on the workspace. */
    fun showMenu(icon: FolderIcon) {
        val context = icon.context
        val info = icon.mInfo ?: return
        val sizes = arrayOf(
            intArrayOf(1, 1), intArrayOf(2, 1), intArrayOf(1, 2), intArrayOf(2, 2),
        )
        val labels = mutableListOf("Buka folder")
        for (s in sizes) {
            val mark = if (info.spanX == s[0] && info.spanY == s[1]) " ✓" else ""
            labels.add("Ukuran ${s[0]} × ${s[1]}$mark")
        }
        labels.add("Nama otomatis")
        labels.add("Ganti nama")
        labels.add("Pindah folder")
        AlertDialog.Builder(context)
            .setTitle(info.title?.toString()?.ifBlank { "Folder" } ?: "Folder")
            .setItems(labels.toTypedArray()) { _, which ->
                when {
                    which == 0 -> icon.performClick()
                    which in 1..4 -> resize(icon, sizes[which - 1][0], sizes[which - 1][1])
                    which == 5 -> autoName(icon)
                    which == 6 -> rename(icon)
                    else -> {
                        val launcher = Launcher.getLauncher(context)
                        ItemLongClickListener.beginDrag(
                            icon, launcher, info, launcher.defaultWorkspaceDragOptions,
                        )
                    }
                }
            }
            .show()
    }

    /**
     * Resize in place. Occupancy is checked against the real CellLayout grid:
     * the folder first tries to grow from its current cell, otherwise it
     * moves to the first vacant area of the new span on the same screen.
     * If the screen has no room, nothing changes.
     */
    fun resize(icon: FolderIcon, spanX: Int, spanY: Int) {
        val context = icon.context
        val info = icon.mInfo ?: return
        if (info.spanX == spanX && info.spanY == spanY) return
        if (info.container == LauncherSettings.Favorites.CONTAINER_HOTSEAT && spanX * spanY > 1) {
            toast(context, "Folder besar tidak bisa di dock — pindahkan ke layar utama dulu")
            return
        }
        val launcher = Launcher.getLauncher(context)
        val layout = launcher.getCellLayout(info.container, info.screenId)
        if (layout == null) {
            toast(context, "Folder tidak ditemukan di layar ini")
            return
        }
        val occupied = layout.occupied
        // Free our own cells, then look for room for the new span.
        occupied.markCells(info.cellX, info.cellY, info.spanX, info.spanY, false)
        var targetX = info.cellX
        var targetY = info.cellY
        if (!occupied.isRegionVacant(targetX, targetY, spanX, spanY)) {
            val vacant = kotlin.IntArray(2)
            if (occupied.findVacantCell(vacant, spanX, spanY)) {
                targetX = vacant[0]
                targetY = vacant[1]
            } else {
                occupied.markCells(info.cellX, info.cellY, info.spanX, info.spanY, true)
                toast(context, "Tidak ada ruang $spanX × $spanY di layar ini")
                return
            }
        }
        // Detach (marks old cells unoccupied via the old layout params),
        // update the model, persist, and re-add with the new span.
        layout.removeView(icon)
        info.cellX = targetX
        info.cellY = targetY
        info.spanX = spanX
        info.spanY = spanY
        launcher.modelWriter.updateItemInDatabase(info)
        launcher.workspace.addInScreen(icon, info)
        icon.refreshHanEnlarged()
        icon.requestLayout()
        toast(context, "Folder ${spanX} × $spanY")
    }

    /** Smart-folder suggestion: name the folder after its majority category. */
    fun autoName(icon: FolderIcon) {
        val context = icon.context
        val info = icon.mInfo ?: return
        val counts = IntArray(5)
        for (item in info.contents) {
            val pkg = item.targetComponent?.packageName ?: continue
            val cat = HanDrawerCategories.classify(context, pkg, item.title?.toString() ?: "")
            if (cat in counts.indices) counts[cat]++
        }
        val best = counts.indices.maxByOrNull { counts[it] } ?: 0
        val name = when (best) {
            HanDrawerCategories.CAT_SOCIAL -> "Sosial"
            HanDrawerCategories.CAT_GAME -> "Game"
            HanDrawerCategories.CAT_PRODUCTIVITY -> "Produktivitas"
            else -> "Aplikasi"
        }
        applyTitle(icon, name)
        toast(context, "Nama folder: $name")
    }

    fun rename(icon: FolderIcon) {
        val context = icon.context
        val info = icon.mInfo ?: return
        val input = EditText(context).apply {
            setText(info.title?.toString() ?: "")
            setSelection(text.length)
            hint = "Nama folder"
        }
        val pad = (20 * context.resources.displayMetrics.density).toInt()
        val wrap = FrameLayout(context).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        AlertDialog.Builder(context)
            .setTitle("Ganti nama folder")
            .setView(wrap)
            .setPositiveButton("Simpan") { _, _ ->
                applyTitle(icon, input.text.toString().trim())
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun applyTitle(icon: FolderIcon, title: String) {
        val info = icon.mInfo ?: return
        val launcher = Launcher.getLauncher(icon.context)
        info.setTitle(title, launcher.modelWriter)
        icon.onTitleChanged(title)
        icon.refreshHanEnlarged()
    }

    /**
     * Build the tappable content grid for an enlarged folder. Shows
     * spanX*spanY cells; overflow collapses into a "+N" cell that opens
     * the full folder. Returns null for a plain 1x1 folder.
     */
    fun buildContentGrid(icon: FolderIcon): View? {
        val info = icon.mInfo ?: return null
        if (!isEnlarged(info)) return null
        val context = icon.context
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val cols = info.spanX
        val rows = info.spanY
        val capacity = cols * rows
        val contents = info.contents
        val overflow = contents.size > capacity
        val shown = if (overflow) capacity - 1 else minOf(contents.size, capacity)

        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        var index = 0
        for (r in 0 until rows) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until cols) {
                val cell: View = when {
                    index < shown -> miniIcon(icon, contents[index])
                    overflow && index == capacity - 1 -> moreCell(icon, contents.size - shown)
                    else -> View(context)
                }
                row.addView(
                    cell,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f),
                )
                index++
            }
            grid.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
            )
        }
        return grid
    }

    private fun miniIcon(icon: FolderIcon, item: com.android.launcher3.model.data.WorkspaceItemInfo): View {
        val context = icon.context
        val bubble = BubbleTextView(context)
        bubble.applyFromWorkspaceItem(item)
        bubble.tag = item
        bubble.setTextVisibility(icon.mInfo.spanY > 1)
        bubble.setOnClickListener { v ->
            // Launch through the same handler workspace icons use.
            Launcher.getLauncher(context).itemOnClickListener.onClick(v)
        }
        bubble.setOnLongClickListener {
            showMenu(icon)
            true
        }
        bubble.contentDescription = item.title
        return bubble
    }

    private fun moreCell(icon: FolderIcon, remaining: Int): View {
        val context = icon.context
        return TextView(context).apply {
            text = "+$remaining"
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(if (HanGlass.isDark(context)) 0xFFFFFFFF.toInt() else 0xFF111111.toInt())
            contentDescription = "Buka folder, $remaining aplikasi lainnya"
            setOnClickListener { icon.performClick() }
            setOnLongClickListener {
                showMenu(icon)
                true
            }
        }
    }

    private fun toast(context: Context, msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}
