package com.movtery.zalithlauncher.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.movtery.zalithlauncher.feature.version.VersionsManager
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.setting.Settings
import com.movtery.zalithlauncher.utils.path.PathManager
import java.io.File
import java.io.RandomAccessFile

object BxTools {
    @JvmStatic
    fun open(activity: Activity, onChanged: Runnable) {
        val names = arrayOf(
            "Bx AutoDetect", "Bx SafeLaunch", "Bx QuickSwitch",
            "Bx Resource Manager", "Bx Theme Studio", "Bx Compatibility Engine"
        )
        AlertDialog.Builder(activity).setTitle("Herramientas Bx").setItems(names) { _, which ->
            when (which) {
                0 -> autoDetect(activity)
                1 -> safeLaunch(activity)
                2 -> quickSwitch(activity, onChanged)
                3 -> resources(activity)
                4 -> themes(activity, onChanged)
                else -> compatibility(activity)
            }
        }.show()
    }

    private fun info(activity: Activity, title: String, message: String) {
        AlertDialog.Builder(activity).setTitle(title).setMessage(message)
            .setPositiveButton("Cerrar", null).show()
    }

    private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    private fun totalMemoryMb(context: Context): Long {
        val memory = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        return memory.totalMem / 1048576
    }

    private fun autoDetect(activity: Activity) {
        val total = totalMemoryMb(activity)
        val ram = when {
            total < 3500 -> 1024
            total < 5500 -> 1536
            total < 7500 -> 2560
            else -> 3072
        }
        val resolution = when {
            total < 3500 -> 60
            total < 5500 -> 75
            else -> 100
        }
        val gles = (activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
            .deviceConfigurationInfo.glEsVersion
        val vulkan = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val message = "Modelo: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "Android: ${Build.VERSION.RELEASE}\n" +
            "Arquitectura: ${Build.SUPPORTED_ABIS.firstOrNull()}\n" +
            "Núcleos: ${Runtime.getRuntime().availableProcessors()}\n" +
            "Memoria: $total MB\n" +
            "OpenGL ES: $gles\n" +
            "Vulkan: ${if (vulkan) "sí" else "no detectado"}\n" +
            "Pantalla: hasta ${BxRefreshRate.maxHz(activity)} Hz\n\n" +
            "Recomendado (orientativo): $ram MB de memoria y resolución al $resolution %."
        AlertDialog.Builder(activity).setTitle("Bx AutoDetect").setMessage(message)
            .setNegativeButton("Cerrar", null)
            .setPositiveButton("Aplicar") { _, _ ->
                Settings.Manager.put(AllSettings.ramAllocation.value, ram)
                    .put(AllSettings.resolutionRatio, resolution)
                    .save()
                toast(activity, "Recomendación aplicada")
            }.show()
    }

    /** Reads the end of the last game log and explains known errors. */
    private fun safeLaunch(activity: Activity) {
        val log = File(PathManager.DIR_GAME_HOME, "latestlog.txt")
        if (!log.isFile) return info(activity, "Bx SafeLaunch", "Todavía no hay un registro de juego. Abre Minecraft una vez.")
        val text = runCatching {
            RandomAccessFile(log, "r").use { file ->
                val size = minOf(file.length(), 262144L)
                file.seek(file.length() - size)
                ByteArray(size.toInt()).also { file.readFully(it) }.toString(Charsets.UTF_8)
            }
        }.getOrElse { return info(activity, "Bx SafeLaunch", "No se pudo leer el registro: ${it.message}") }

        val causes = listOf(
            listOf("OutOfMemoryError", "Could not reserve enough space") to
                "Problema de memoria. Ajusta la memoria asignada (Ajustes > Juego) con Bx AutoDetect y cierra otras apps.",
            listOf("UnsupportedClassVersionError") to
                "La versión de Java es demasiado antigua para este juego o mod. Revisa Bx Compatibility Engine.",
            listOf("UnsatisfiedLinkError") to
                "Falta una librería nativa compatible. Puede ser una versión de Minecraft o un mod aún no soportado en Android.",
            listOf("Mixin apply failed", "MixinApplyError", "InvalidMixinException") to
                "Un mod está fallando al modificar el juego. Desactiva los mods añadidos recientemente.",
            listOf("Incompatible mods found", "Missing or unsupported mandatory dependencies", "requires any version of") to
                "Faltan dependencias o hay mods incompatibles con esta versión o loader.",
            listOf("GLFW error", "Pixel format not accelerated", "Failed to create window") to
                "El renderizador no pudo iniciar. Prueba otro en Ajustes > Vídeo.",
            listOf("SIGSEGV") to
                "Cierre nativo, a menudo por renderizador o controlador. Prueba otro renderizador."
        ).filter { (signs, _) -> signs.any { text.contains(it, ignoreCase = true) } }
            .joinToString("\n\n") { "• ${it.second}" }
        info(
            activity, "Bx SafeLaunch",
            if (causes.isEmpty()) "No encontré errores conocidos en el último registro."
            else "Posibles causas:\n\n$causes"
        )
    }

    private fun quickSwitch(activity: Activity, onChanged: Runnable) {
        val prefs = activity.getSharedPreferences("bx_profiles", Context.MODE_PRIVATE)
        val names = Array(3) { i ->
            val version = prefs.getString("$i.version", null)
            "Perfil ${i + 1}: " + if (prefs.contains("$i.ram")) version ?: "solo ajustes" else "vacío"
        }
        AlertDialog.Builder(activity).setTitle("Bx QuickSwitch").setItems(names) { _, i ->
            val dialog = AlertDialog.Builder(activity).setTitle("Perfil ${i + 1}")
                .setMessage("Guarda la versión y los ajustes de rendimiento actuales, o carga los guardados.")
                .setPositiveButton("Guardar actual") { _, _ ->
                    prefs.edit()
                        .putString("$i.version", VersionsManager.getCurrentVersion()?.getVersionName())
                        .putString("$i.renderer", AllSettings.renderer.getValue())
                        .putString("$i.args", AllSettings.javaArgs.getValue())
                        .putInt("$i.ram", AllSettings.ramAllocation.value.getValue())
                        .putInt("$i.resolution", AllSettings.resolutionRatio.getValue())
                        .putBoolean("$i.vsync", AllSettings.forceVsync.getValue())
                        .putBoolean("$i.sustained", AllSettings.sustainedPerformance.getValue())
                        .putBoolean("$i.hz", AllSettings.bxForceRefreshRate.getValue())
                        .apply()
                    toast(activity, "Perfil guardado")
                }
            if (prefs.contains("$i.ram")) dialog.setNegativeButton("Cargar") { _, _ ->
                Settings.Manager.put(AllSettings.renderer, prefs.getString("$i.renderer", null) ?: AllSettings.renderer.getValue())
                    .put(AllSettings.javaArgs, prefs.getString("$i.args", "") ?: "")
                    .put(AllSettings.ramAllocation.value, prefs.getInt("$i.ram", 1024))
                    .put(AllSettings.resolutionRatio, prefs.getInt("$i.resolution", 100))
                    .put(AllSettings.forceVsync, prefs.getBoolean("$i.vsync", false))
                    .put(AllSettings.sustainedPerformance, prefs.getBoolean("$i.sustained", false))
                    .put(AllSettings.bxForceRefreshRate, prefs.getBoolean("$i.hz", false))
                    .save()
                prefs.getString("$i.version", null)?.let {
                    if (VersionsManager.checkVersionExistsByName(it)) VersionsManager.saveCurrentVersion(it)
                }
                BxRefreshRate.apply(activity)
                onChanged.run()
                toast(activity, "Perfil cargado")
            }
            dialog.show()
        }.show()
    }

    private fun size(file: File): Long = file.walkBottomUp().filter { it.isFile }.sumOf { it.length() }

    /** Only touches the cache and old launcher logs; never worlds, mods or versions. */
    private fun resources(activity: Activity) {
        val limit = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val logs = File(PathManager.DIR_LAUNCHER_LOG).listFiles()
            ?.filter { it.isFile && it.lastModified() < limit }.orEmpty()
        val cache = size(PathManager.DIR_CACHE) / 1048576
        val oldLogs = logs.sumOf { it.length() } / 1024
        AlertDialog.Builder(activity).setTitle("Bx Resource Manager")
            .setMessage("Caché y temporales: $cache MB\nRegistros del launcher con más de 7 días: $oldLogs KB\n\nNo se borran mundos, mods ni versiones. No limpies con una descarga en curso.")
            .setNegativeButton("Cerrar", null)
            .setPositiveButton("Limpiar") { _, _ ->
                PathManager.DIR_CACHE.listFiles()?.forEach { it.deleteRecursively() }
                logs.forEach { it.delete() }
                toast(activity, "Limpieza terminada")
            }.show()
    }

    private val colors = listOf(
        "Original" to 0, "Violeta" to Color.rgb(142, 107, 234), "Azul" to Color.rgb(45, 110, 220),
        "Verde" to Color.rgb(30, 140, 100), "Rojo" to Color.rgb(180, 55, 80), "Negro" to Color.rgb(12, 12, 18)
    )

    private fun themes(activity: Activity, onChanged: Runnable) {
        val prefs = activity.getSharedPreferences("bx_theme", Context.MODE_PRIVATE)
        AlertDialog.Builder(activity).setTitle("Bx Theme Studio: color")
            .setItems(colors.map { it.first }.toTypedArray()) { _, color ->
                val levels = arrayOf("Muy transparente", "Transparente", "Intermedio", "Opaco")
                val alphas = intArrayOf(70, 130, 190, 245)
                AlertDialog.Builder(activity).setTitle("Transparencia").setItems(levels) { _, level ->
                    prefs.edit().putInt("color", colors[color].second).putInt("alpha", alphas[level]).apply()
                    onChanged.run()
                }.show()
            }.show()
    }

    @JvmStatic
    fun applyTheme(vararg views: View) {
        val prefs = views.first().context.getSharedPreferences("bx_theme", Context.MODE_PRIVATE)
        val color = prefs.getInt("color", 0)
        val tint = if (color == 0) null else ColorStateList.valueOf(
            Color.argb(prefs.getInt("alpha", 190), Color.red(color), Color.green(color), Color.blue(color))
        )
        views.forEach { it.backgroundTintList = tint }
    }

    private fun compatibility(activity: Activity) {
        val version = VersionsManager.getCurrentVersion()
        val details = version?.getVersionInfo()
            ?: return info(activity, "Bx Compatibility Engine", "Selecciona primero una versión instalada.")
        val minecraft = details.minecraftVersion
        val parts = minecraft.split(".", "-").map { it.toIntOrNull() ?: -1 }
        val major = parts.getOrElse(0) { -1 }
        val minor = parts.getOrElse(1) { -1 }
        val patch = parts.getOrElse(2) { 0 }
        val java = when {
            major >= 26 -> 25
            major != 1 || minor < 0 -> null
            minor <= 16 -> 8
            minor < 20 || (minor == 20 && patch < 5) -> 17
            else -> 21
        }
        val notes = mutableListOf<String>()
        notes += if (java == null) "Java: no puedo deducirlo (¿snapshot?)." else "Java necesario: $java."
        notes += "Loader: " + (details.loaderInfo?.joinToString { "${it.name} ${it.version}" } ?: "ninguno (vanilla)")
        notes += "Renderizador global: ${AllSettings.renderer.getValue()}"
        if ((major >= 26 || (major == 1 && minor >= 17)) && AllSettings.renderer.getValue().contains("opengles2")) {
            notes += "Aviso: GL4ES puede fallar en 1.17 o posterior. Si no arranca, prueba otro renderizador."
        }
        if (major == 26 && minor >= 3) {
            notes += "Aviso: Bx todavía no incluye las librerías que Minecraft 26.3 necesita. No se espera que arranque."
        }
        info(activity, "Compatibilidad: $minecraft", notes.joinToString("\n\n"))
    }
}
