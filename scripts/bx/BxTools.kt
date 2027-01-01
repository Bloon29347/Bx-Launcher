package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.opengl.EGL14
import android.opengl.GLES20
import android.os.Build
import com.movtery.zalithlauncher.feature.version.VersionsManager
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.setting.Settings
import com.movtery.zalithlauncher.utils.path.PathManager
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile

object BxTools {
    // ---- AutoDetect ----
    class Report(val text: String, val ram: Int, val scale: Int)

    private fun gpuName(): String = runCatching {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(display, version, 0, version, 1)
        val configs = arrayOfNulls<android.opengl.EGLConfig>(1)
        EGL14.eglChooseConfig(display, intArrayOf(EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE), 0, configs, 0, 1, IntArray(1), 0)
        val context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        val surface = EGL14.eglCreatePbufferSurface(display, configs[0],
            intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        EGL14.eglMakeCurrent(display, surface, surface, context)
        val name = GLES20.glGetString(GLES20.GL_RENDERER) ?: "desconocida"
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, surface)
        EGL14.eglDestroyContext(display, context)
        name
    }.getOrDefault("desconocida")

    fun detect(activity: Activity): Report {
        val memory = ActivityManager.MemoryInfo()
        (activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        val totalMb = (memory.totalMem / 1048576L).toInt()
        val gpu = gpuName()
        val vulkan = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x401000)
        val ram = when {
            totalMb < 3500 -> 1024
            totalMb < 5500 -> 1800
            totalMb < 7500 -> 2560
            else -> 3584
        }
        val scale = when {
            totalMb < 3500 -> 60
            totalMb < 5500 -> 75
            totalMb < 7500 -> 90
            else -> 100
        }
        val adreno = gpu.contains("Adreno", true)
        val text = "Android ${Build.VERSION.RELEASE} · ${Build.SUPPORTED_ABIS.first()}\n" +
            "Núcleos: ${Runtime.getRuntime().availableProcessors()} · RAM: $totalMb MB\n" +
            "GPU: $gpu\nVulkan 1.1: ${if (vulkan) "sí" else "no"}\n\n" +
            "Recomendado: $ram MB de memoria y resolución al $scale %.\n" +
            if (adreno) "Con Adreno puedes probar Zink con el controlador Turnip."
            else "Turnip es solo para Adreno: usa un renderizador OpenGL ES."
        return Report(text, ram, scale)
    }

    fun applyReport(report: Report) {
        Settings.Manager.put("allocation", report.ram).save()
        Settings.Manager.put("resolutionRatio", report.scale).save()
        BxPrefs.set("height", "")
    }

    // ---- Max FPS ----
    fun maxFps(extreme: Boolean = false): String {
        // Keep the first copy: a second tap must not overwrite the original settings.
        if ("Antes de Máx. FPS" !in profileNames()) saveProfile("Antes de Máx. FPS")
        listOf<Pair<String, Any>>(
            AllSettings.resolutionRatio.key to (if (extreme) 50 else 70), AllSettings.forceVsync.key to false,
            AllSettings.vsyncInZink.key to false, AllSettings.sustainedPerformance.key to false,
            AllSettings.bigCoreAffinity.key to true, AllSettings.bxForceRefreshRate.key to true
        ).forEach { (key, value) -> Settings.Manager.put(key, value).save() }
        BxPrefs.set("height", "")
        BxPrefs.set("presentMode", "immediate")

        val options = VersionsManager.getCurrentVersion()?.let { File(it.getGameDir(), "options.txt") }
        if (options == null || !options.isFile)
            return "Ajustes del launcher aplicados. Abre el juego una vez y vuelve a pulsar para ajustar sus gráficos."
        val backup = File(options.parentFile, "options.txt.antes-fps")
        if (!backup.exists()) options.copyTo(backup)
        val wanted = mutableMapOf(
            "renderDistance" to (if (extreme) "4" else "6"), "simulationDistance" to "5", "enableVsync" to "false",
            "maxFps" to "260", "entityShadows" to "false", "particles" to "2", "mipmapLevels" to "0",
            "prioritizeChunkUpdates" to "0", "entityDistanceScaling" to "0.75", "biomeBlendRadius" to "0",
            "renderClouds" to "\"false\"", "ao" to "false", "graphicsMode" to "0", "menuBackgroundBlurriness" to "0"
        )
        val lines = options.readLines().map { line ->
            val key = line.substringBefore(':')
            wanted.remove(key)?.let { "$key:$it" } ?: line
        }
        options.writeText((lines + wanted.map { "${it.key}:${it.value}" }).joinToString("\n", postfix = "\n"))
        return "Aplicado. Para volver, usa QuickSwitch → Antes de Máx. FPS (gráficos: options.txt.antes-fps)."
    }

    // ---- SafeLaunch ----
    private val causes = listOf(
        "OutOfMemoryError|Could not reserve enough space" to "Falta memoria o asignaste demasiada. Ajusta la memoria con AutoDetect y quita mods pesados.",
        "UnsupportedClassVersionError" to "La versión de Java es demasiado antigua. Usa la selección automática de Java.",
        "ngetPageSize|Incompatible Java and native library" to "Esta versión de Minecraft pide librerías LWJGL más nuevas que las del launcher.",
        "UnsatisfiedLinkError" to "Falta una librería nativa o no es compatible. Suele pasar con mods que solo funcionan en PC.",
        "Incompatible mods found|Missing or unsupported mandatory dependencies|requires .* which is missing" to "Falta una dependencia de un mod o hay mods incompatibles.",
        "Mixin apply failed|MixinApplyError|InvalidMixinException" to "Un mod choca con la versión del juego o con otro mod.",
        "VK_ERROR|vkCreate.* failed" to "Falló Vulkan. Cambia de renderizador o de controlador y deja las opciones Vulkan en automático.",
        "GLFW error|OpenGL .* is not supported|Failed to create window" to "El renderizador no sirve para esta versión. Prueba otro.",
        "No space left on device" to "No queda espacio libre en el teléfono.",
        "SocketTimeoutException|UnknownHostException" to "Falló la conexión a internet."
    )

    fun diagnose(): String {
        val log = File(PathManager.DIR_GAME_HOME, "latestlog.txt")
        if (!log.isFile) return "Todavía no hay un registro. Inicia el juego una vez."
        val text = runCatching {
            RandomAccessFile(log, "r").use {
                val size = minOf(it.length(), 400_000L)
                it.seek(it.length() - size)
                ByteArray(size.toInt()).apply { it.readFully(this) }.toString(Charsets.UTF_8)
            }
        }.getOrElse { return "No se pudo leer el registro." }
        val found = causes.filter { Regex(it.first).containsMatchIn(text) }.map { "• " + it.second }
        return if (found.isEmpty()) "No reconozco ningún error conocido en el último registro."
        else "Posibles causas:\n\n" + found.joinToString("\n\n")
    }

    // ---- Compatibility ----
    fun compatibility(): String {
        val version = VersionsManager.getCurrentVersion() ?: return "Selecciona una versión primero."
        val info = version.getVersionInfo() ?: return "No se pudo leer la información de la versión."
        val mc = info.minecraftVersion
        val parts = mc.split(".", "-").map { it.toIntOrNull() ?: 0 }
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        val release = Regex("""\d+\.\d+(\.\d+)?""").matches(mc)
        val java = when {
            !release -> "no determinado (snapshot o versión especial)"
            major >= 26 -> "25"
            minor > 20 || (minor == 20 && patch >= 5) -> "21"
            minor >= 17 -> "17"
            else -> "8"
        }
        val warnings = StringBuilder()
        if (release && (major > 26 || (major == 26 && minor >= 3)))
            warnings.append("\n\n⚠ 26.3 o posterior: este launcher no trae las librerías nativas que necesita. No se espera que arranque.")
        val loaders = info.loaderInfo?.joinToString { it.name + " " + it.version } ?: "ninguno (Vanilla)"
        return "Minecraft: $mc\nLoader: $loaders\nJava necesario: $java\n" +
            "Selección de Java: ${AllSettings.selectRuntimeMode.getValue()}\n" +
            "Renderizador: ${AllSettings.renderer.getValue()}" + warnings +
            "\n\nEsta comprobación usa reglas generales; no garantiza que el juego arranque."
    }

    // ---- QuickSwitch ----
    private fun units() = listOf(
        AllSettings.renderer, AllSettings.driver, AllSettings.resolutionRatio, AllSettings.ramAllocation.value,
        AllSettings.sustainedPerformance, AllSettings.forceVsync, AllSettings.vsyncInZink,
        AllSettings.zinkPreferSystemDriver, AllSettings.bigCoreAffinity, AllSettings.bxForceRefreshRate,
        AllSettings.javaArgs, AllSettings.selectRuntimeMode
    )
    private val bxKeys = listOf("height", "presentMode", "tuDebug")

    private fun profiles() = runCatching { JSONObject(BxPrefs.get("profiles")) }.getOrDefault(JSONObject())

    fun profileNames(): List<String> = profiles().keys().asSequence().toList().sorted()

    fun saveProfile(name: String) {
        val data = JSONObject()
        units().forEach { data.put(it.key, it.getValue()) }
        bxKeys.forEach { data.put("bx." + it, BxPrefs.get(it)) }
        BxPrefs.set("profiles", profiles().put(name, data).toString())
    }

    fun applyProfile(name: String) {
        val data = profiles().optJSONObject(name) ?: return
        units().forEach { unit -> data.opt(unit.key)?.let { Settings.Manager.put(unit.key, it).save() } }
        bxKeys.forEach { BxPrefs.set(it, data.optString("bx." + it)) }
    }

    fun deleteProfile(name: String) {
        BxPrefs.set("profiles", profiles().apply { remove(name) }.toString())
    }

    // ---- Resource Manager (only caches and old logs, never game files) ----
    private fun size(dir: File?): Long = dir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    private fun mb(bytes: Long) = "%.1f MB".format(bytes / 1048576.0)

    fun usage(): String = "Caché interna: ${mb(size(PathManager.DIR_CACHE))}\n" +
        "Caché externa: ${mb(size(PathManager.DIR_APP_CACHE))}\n" +
        "Registros: ${mb(size(File(PathManager.DIR_LAUNCHER_LOG)))}\n\n" +
        "Se borra la caché y los registros de más de 7 días. Mundos, mods y cuentas no se tocan."

    fun clean() {
        listOf(PathManager.DIR_CACHE, PathManager.DIR_APP_CACHE).forEach { dir ->
            dir.listFiles()?.forEach { it.deleteRecursively() }
        }
        val limit = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        File(PathManager.DIR_LAUNCHER_LOG).listFiles()
            ?.filter { it.isFile && it.lastModified() < limit }?.forEach { it.delete() }
    }
}
