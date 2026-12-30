package com.movtery.zalithlauncher.ui.bx

import com.movtery.zalithlauncher.utils.path.PathManager
import java.io.File
import java.util.Properties

/** Bx options. A plain file, so the launcher and game processes both read the latest values. */
object BxPrefs {
    private fun file() = File(PathManager.DIR_DATA, "bx.properties")

    private fun load() = Properties().apply {
        runCatching { file().inputStream().use { load(it) } }
    }

    @JvmStatic
    fun get(key: String): String = load().getProperty(key, "")

    @JvmStatic
    @JvmName("intValue")
    fun int(key: String): Int = get(key).toIntOrNull() ?: 0

    /** Lets the screen repaint as soon as an option changes. */
    @Volatile
    var onChange: (() -> Unit)? = null

    @Synchronized
    fun set(key: String, value: String) {
        val all = load()
        if (value.isEmpty()) all.remove(key) else all.setProperty(key, value)
        file().outputStream().use { all.store(it, null) }
        onChange?.invoke()
    }

    /** Extra environment for the game. Empty options leave the driver defaults. */
    @JvmStatic
    fun addEnv(env: MutableMap<String, String>) {
        get("presentMode").takeIf { it.isNotEmpty() }?.let { env["MESA_VK_WSI_PRESENT_MODE"] = it }
        get("tuDebug").takeIf { it.isNotEmpty() }?.let { env["TU_DEBUG"] = it }
    }
}
