package app.lws.launcherc.han

import android.util.Log
import java.io.File

/**
 * Optional root actions. Everything here is off by default, only reachable
 * after the user explicitly enables the Root section in Han settings, and
 * every action is confirmed in the UI before it runs. No destructive
 * commands: freeze uses `pm disable-user` (reversible), never uninstall of
 * system apps, never writes to system partitions.
 *
 * All functions block; call from a background thread.
 */
object RootActions {
    private const val TAG = "HanRoot"
    private val PACKAGE_REGEX = Regex("^[A-Za-z0-9_.]+$")

    /** True if a su binary exists. Does not prompt. */
    fun hasSuBinary(): Boolean {
        val paths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
            "/data/adb/magisk/magisk", "/data/adb/ksu/bin/ksud",
        )
        return paths.any { File(it).exists() }
    }

    /** Runs `su -c id`; this is the one place a root prompt may appear. */
    fun requestRoot(): Boolean {
        val (code, out) = run("id")
        return code == 0 && out.contains("uid=0")
    }

    fun run(command: String): Pair<Int, String> {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val code = process.waitFor()
            code to output.trim()
        } catch (e: Exception) {
            Log.w(TAG, "root command failed: $command", e)
            -1 to (e.message ?: "error")
        }
    }

    private fun validPackage(pkg: String): Boolean = PACKAGE_REGEX.matches(pkg)

    fun freezeApp(pkg: String): Pair<Int, String> =
        if (validPackage(pkg)) run("pm disable-user --user 0 $pkg") else -1 to "invalid package"

    fun unfreezeApp(pkg: String): Pair<Int, String> =
        if (validPackage(pkg)) run("pm enable $pkg") else -1 to "invalid package"

    fun forceStop(pkg: String): Pair<Int, String> =
        if (validPackage(pkg)) run("am force-stop $pkg") else -1 to "invalid package"

    fun clearCache(pkg: String): Pair<Int, String> =
        if (validPackage(pkg)) {
            // --cache-only exists on newer Android; on older versions this
            // fails cleanly instead of clearing every app's cache.
            run("pm clear --cache-only $pkg")
        } else {
            -1 to "invalid package"
        }

    fun sleepNow(): Pair<Int, String> = run("input keyevent 223")

    fun restartSystemUi(): Pair<Int, String> = run("killall com.android.systemui")

    /** mode: "normal", "recovery", "bootloader", "soft" (SystemUI restart). */
    fun reboot(mode: String): Pair<Int, String> = when (mode) {
        "recovery" -> run("reboot recovery")
        "bootloader" -> run("reboot bootloader")
        "soft" -> restartSystemUi()
        else -> run("reboot")
    }

    /** Decimal animation scales via global settings (root). */
    fun setAnimationScale(scale: Float): Pair<Int, String> {
        val value = scale.coerceIn(0f, 2f).toString()
        return run(
            "settings put global window_animation_scale $value; " +
                "settings put global transition_animation_scale $value; " +
                "settings put global animator_duration_scale $value",
        )
    }
}
