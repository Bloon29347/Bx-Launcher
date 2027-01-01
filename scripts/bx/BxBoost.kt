package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import com.movtery.zalithlauncher.feature.version.VersionsManager
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.setting.Settings
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest

/** One tap: graphics, memory and garbage collector settings plus performance mods from Modrinth. */
object BxBoost {
    private const val API = "https://api.modrinth.com/v2"
    private val client = OkHttpClient()

    private val mods = listOf(
        "sodium" to "renderizado y chunks",
        "lithium" to "lógica del juego y del mundo",
        "ferrite-core" to "menos RAM",
        "entityculling" to "no dibuja lo que no se ve",
        "immediatelyfast" to "interfaz y entidades",
        "krypton" to "red en servidores",
        "moreculling" to "bloques ocultos",
        "ebe" to "cofres y carteles",
        "badoptimizations" to "micro tirones",
        "modernfix" to "carga y memoria"
    )

    private const val GC = "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:MaxGCPauseMillis=40 " +
        "-XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:G1HeapRegionSize=8M " +
        "-XX:+ParallelRefProcEnabled -XX:+DisableExplicitGC"

    /** Launcher menus at the highest refresh rate of the screen, keeping its resolution. */
    @JvmStatic
    @Suppress("DEPRECATION")
    fun smoothMenus(activity: Activity) {
        val display = activity.windowManager.defaultDisplay
        val now = display.mode
        val best = display.supportedModes
            .filter { it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        activity.window.attributes = activity.window.attributes.apply { preferredDisplayModeId = best.modeId }
    }

    /** Installs CustomSkinLoader in the selected version, so local skins and capes show in game. */
    fun skinMod(activity: Activity, done: (String) -> Unit) {
        val version = VersionsManager.getCurrentVersion()
        val info = version?.getVersionInfo()
        val loaders = info?.loaderInfo?.map { it.name.lowercase() }.orEmpty()
        val loader = listOf("neoforge", "fabric", "quilt", "forge").firstOrNull { wanted ->
            loaders.any { it.startsWith(wanted) }
        }
        if (version == null || info == null || loader == null) {
            done("Selecciona una versión con Fabric o Forge.")
            return
        }
        val folder = File(version.getGameDir(), "mods")
        val minecraft = info.minecraftVersion
        Thread {
            val result = runCatching {
                install(folder, loader, minecraft, false, listOf("customskinloader" to "skins y capas"))
            }.getOrElse { "No se pudo descargar CustomSkinLoader. Revisa tu internet." }
            activity.runOnUiThread { if (!activity.isFinishing) done(result) }
        }.start()
    }

    /** Runs on the UI thread; downloads continue in the background and report through done. */
    fun run(activity: Activity, extreme: Boolean, done: (String) -> Unit) {
        // maxFps saves the "Antes de Máx. FPS" profile before anything changes.
        BxTools.maxFps(extreme)
        val report = BxTools.detect(activity)
        Settings.Manager.put("allocation", report.ram).save()
        val ownArgs = AllSettings.javaArgs.getValue()
        if (ownArgs.isBlank()) Settings.Manager.put(AllSettings.javaArgs.key, GC).save()
        val summary = StringBuilder("Memoria: ${report.ram} MB · resolución ${if (extreme) 50 else 70} % · gráficos ligeros.\n")
        summary.append(if (ownArgs.isBlank()) "Limpieza de memoria de Java optimizada.\n"
            else "No cambié tus argumentos de Java.\n")

        val version = VersionsManager.getCurrentVersion()
        val info = version?.getVersionInfo()
        val loaders = info?.loaderInfo?.map { it.name.lowercase() }.orEmpty()
        val loader = listOf("neoforge", "fabric", "quilt", "forge").firstOrNull { wanted ->
            loaders.any { it.startsWith(wanted) }
        }
        if (version == null || info == null || loader == null) {
            done(summary.append("\nMods: selecciona una versión con Fabric y vuelve a pulsar.").toString())
            return
        }
        val folder = File(version.getGameDir(), "mods")
        val minecraft = info.minecraftVersion
        Thread {
            val result = runCatching { install(folder, loader, minecraft, extreme) }
                .getOrElse { "No se pudieron descargar los mods. Revisa tu internet y vuelve a pulsar." }
            activity.runOnUiThread { if (!activity.isFinishing) done(summary.append('\n').append(result).toString()) }
        }.start()
    }

    private fun body(request: Request): String = client.newCall(request).execute().use {
        check(it.isSuccessful) { "HTTP ${it.code}" }
        it.body!!.string()
    }

    private fun get(url: String) = body(Request.Builder().url(url).header("User-Agent", "BxLauncher").build())

    private fun sha1(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Modrinth project ids of the jars already in the folder, so nothing is added twice. */
    private fun installed(files: List<File>): MutableSet<String> {
        if (files.isEmpty()) return mutableSetOf()
        val query = JSONObject().put("algorithm", "sha1")
            .put("hashes", JSONArray(files.map { sha1(it.readBytes()) }))
        val answer = JSONObject(body(Request.Builder().url("$API/version_files").header("User-Agent", "BxLauncher")
            .post(query.toString().toRequestBody("application/json".toMediaType())).build()))
        return answer.keys().asSequence().map { answer.getJSONObject(it).getString("project_id") }.toMutableSet()
    }

    private fun install(folder: File, loader: String, minecraft: String, extreme: Boolean,
                        only: List<Pair<String, String>>? = null): String {
        folder.mkdirs()
        val files = folder.listFiles()?.filter { it.isFile }.orEmpty()
        val present = installed(files)
        val optifine = files.any { it.name.contains("optifine", true) }
        val added = mutableListOf<String>()
        val missing = mutableListOf<String>()

        fun add(project: String): Boolean {
            val id = JSONObject(get("$API/project/$project")).getString("id")
            if (id in present) return true
            fun encode(value: String) = URLEncoder.encode("[\"$value\"]", "UTF-8")
            val versions = JSONArray(get("$API/project/$id/version?loaders=${encode(loader)}&game_versions=${encode(minecraft)}"))
            val list = (0 until versions.length()).map { versions.getJSONObject(it) }
            val chosen = list.firstOrNull { it.getString("version_type") == "release" } ?: list.firstOrNull() ?: return false
            present.add(id)
            val needs = chosen.getJSONArray("dependencies")
            for (i in 0 until needs.length()) {
                val need = needs.getJSONObject(i)
                val other = need.optString("project_id")
                if (need.getString("dependency_type") == "required" && other.isNotEmpty() && other != "null") {
                    if (!add(other)) return false
                }
            }
            val all = chosen.getJSONArray("files")
            val entries = (0 until all.length()).map { all.getJSONObject(it) }
            val file = entries.firstOrNull { it.optBoolean("primary") } ?: entries.first()
            val bytes = client.newCall(Request.Builder().url(file.getString("url")).build()).execute().use {
                check(it.isSuccessful) { "HTTP ${it.code}" }
                it.body!!.bytes()
            }
            check(sha1(bytes) == file.getJSONObject("hashes").getString("sha1")) { "Descarga dañada" }
            val name = File(file.getString("filename")).name
            File(folder, name).writeBytes(bytes)
            added.add(name)
            return true
        }

        // Chunk generation mods change more of the game, so only the extreme mode adds them.
        val chunkMods = if (extreme) listOf("noisium" to "generar chunks", "c2me-fabric" to "cargar chunks en varios núcleos") else emptyList()
        (only ?: (mods + chunkMods)).forEach { (slug, use) ->
            if (slug == "sodium" && optifine) return@forEach
            if (!add(slug)) missing.add("$slug ($use)")
        }
        val text = StringBuilder(
            if (added.isEmpty()) "No hizo falta añadir mods." else "Mods añadidos:\n• " + added.joinToString("\n• ")
        )
        if (missing.isNotEmpty()) text.append("\n\nSin versión para $minecraft ($loader): ").append(missing.joinToString())
        text.append("\n\nSi el juego no abre, desactiva en Gestión de mods los que se acaban de añadir.")
        return text.toString()
    }
}
