package app.lws.launcherc.han

import android.content.Context
import com.android.launcher3.LauncherAppState
import com.android.launcher3.LauncherSettings
import com.android.launcher3.allapps.AppInfoComparator
import com.android.launcher3.model.AllAppsList
import com.android.launcher3.model.BaseModelUpdateTask
import com.android.launcher3.model.BgDataModel
import com.android.launcher3.model.data.ItemInfo
import com.android.launcher3.model.data.ItemInfoWithIcon
import com.android.launcher3.model.data.WorkspaceItemInfo
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.GridOccupancy
import com.android.launcher3.util.IntArray
import java.util.function.Predicate

/**
 * Han Launcher Mode Standar reconcile (v2.2), idempotent.
 *
 * Standard mode: every installed app (not hidden, not already placed
 * anywhere) is placed on home screens, alphabetical, filling vacant
 * cells of existing screens first, then new screens. Auto-added item
 * ids are tracked in prefs; leaving Standard mode removes ONLY those
 * ids still on the desktop, so the manual layout is never touched.
 * Items the user moved into a folder/hotseat are adopted (kept).
 *
 * Occupancy and new screen ids are managed locally: ModelWriter
 * inserts asynchronously, so re-reading the model in a loop would see
 * stale occupancy and colliding screen ids.
 */
class HanStandardModeTask : BaseModelUpdateTask() {

    override fun execute(app: LauncherAppState, dataModel: BgDataModel, apps: AllAppsList) {
        val ctx = app.context
        try {
            if (HanPrefs.isStandardMode(ctx)) populate(ctx, app, dataModel, apps)
            else removeAuto(ctx)
        } catch (e: Exception) {
            // Never let a mode reconcile crash the launcher; the next
            // trigger (resume / package change) retries idempotently.
        }
    }

    private fun populate(
        ctx: Context,
        app: LauncherAppState,
        dataModel: BgDataModel,
        apps: AllAppsList,
    ) {
        val hidden = HanPrefs.hiddenApps(ctx)
        val added = ArrayList<ItemInfo>()
        val newScreens = IntArray()
        synchronized(dataModel) {
            val placed = HashSet<ComponentKey>()
            val occupancy = HashMap<Int, GridOccupancy>()
            val idp = app.invariantDeviceProfile
            for (item in dataModel.itemsIdMap) {
                if (item is WorkspaceItemInfo &&
                    item.itemType == LauncherSettings.Favorites.ITEM_TYPE_APPLICATION
                ) {
                    item.targetComponent?.let { placed.add(ComponentKey(it, item.user)) }
                }
                if (item.container == LauncherSettings.Favorites.CONTAINER_DESKTOP) {
                    occupancy.getOrPut(item.screenId) {
                        GridOccupancy(idp.numColumns, idp.numRows)
                    }.markCells(item, true)
                }
            }
            val screens = ArrayList<Int>()
            val existing = dataModel.collectWorkspaceScreens()
            for (i in 0 until existing.size()) screens.add(existing.get(i))
            if (screens.isEmpty()) screens.add(0)
            var nextScreenId = (screens.maxOrNull() ?: 0) + 1

            val candidates = ArrayList(apps.data).filter { a ->
                ComponentKey(a.componentName, a.user) !in placed &&
                    a.componentName.flattenToString() !in hidden &&
                    (a.runtimeStatusFlags and
                        ItemInfoWithIcon.FLAG_INSTALL_SESSION_ACTIVE) == 0
            }.sortedWith(AppInfoComparator(ctx))

            val xy = kotlin.IntArray(2)
            val writer = modelWriter
            for (a in candidates) {
                var screenId: Int? = null
                for (s in screens) {
                    val occ = occupancy.getOrPut(s) {
                        GridOccupancy(idp.numColumns, idp.numRows)
                    }
                    if (occ.findVacantCell(xy, 1, 1)) {
                        screenId = s
                        break
                    }
                }
                if (screenId == null) {
                    screenId = nextScreenId++
                    screens.add(screenId)
                    newScreens.add(screenId)
                    occupancy[screenId] = GridOccupancy(idp.numColumns, idp.numRows)
                    if (!occupancy[screenId]!!.findVacantCell(xy, 1, 1)) continue
                }
                val wii = a.makeWorkspaceItem(ctx)
                writer.addItemToDatabase(
                    wii,
                    LauncherSettings.Favorites.CONTAINER_DESKTOP,
                    screenId,
                    xy[0],
                    xy[1],
                )
                occupancy[screenId]!!.markCells(xy[0], xy[1], 1, 1, true)
                added.add(wii)
            }
        }
        if (added.isEmpty()) return
        val ids = HanPrefs.autoItemIds(ctx).toMutableSet()
        added.forEach { ids.add(it.id.toString()) }
        HanPrefs.setAutoItemIds(ctx, ids)
        scheduleCallbackTask { it.preAddApps() }
        scheduleCallbackTask { it.bindAppsAdded(newScreens, added, ArrayList()) }
    }

    private fun removeAuto(ctx: Context) {
        val ids = HanPrefs.autoItemIds(ctx).mapNotNull { it.toIntOrNull() }.toSet()
        if (ids.isEmpty()) return
        deleteAndBindComponentsRemoved(
            Predicate { item: ItemInfo ->
                item.id in ids &&
                    item.container == LauncherSettings.Favorites.CONTAINER_DESKTOP
            },
            "han standard mode off",
        )
        HanPrefs.setAutoItemIds(ctx, emptySet())
    }
}
