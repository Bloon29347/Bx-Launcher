package com.movtery.zalithlauncher.ui.skin

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.movtery.zalithlauncher.feature.version.VersionsManager
import com.movtery.zalithlauncher.utils.path.PathManager
import net.kdt.pojavlaunch.value.MinecraftAccount
import java.io.File

/** Capes for non premium accounts and the files that make skin and cape visible in game. */
object OfflineCosmetics {
    fun capeFile(account: MinecraftAccount) = File(PathManager.DIR_USER_SKIN, "${account.uniqueUUID}.cape.png")

    /** Original Bx designs: name to top and bottom colour. */
    val designs = listOf(
        "Bx Violeta" to intArrayOf(0xFFB08CFF.toInt(), 0xFF2A1458.toInt()),
        "Bx Atardecer" to intArrayOf(0xFFFFC857.toInt(), 0xFF8A2C4A.toInt()),
        "Bx Océano" to intArrayOf(0xFF6FE3E1.toInt(), 0xFF0B2E6B.toInt()),
        "Bx Bosque" to intArrayOf(0xFFB8E06B.toInt(), 0xFF12401F.toInt()),
        "Bx Carmesí" to intArrayOf(0xFFFF6B6B.toInt(), 0xFF3B0A12.toInt()),
        "Bx Noche" to intArrayOf(0xFF3A3A55.toInt(), 0xFF07070F.toInt())
    )

    fun design(colors: IntArray): Bitmap {
        val bitmap = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fill = Paint().apply { shader = LinearGradient(0f, 1f, 0f, 17f, colors[0], colors[1], Shader.TileMode.CLAMP) }
        canvas.drawRect(0f, 0f, 22f, 17f, fill)
        // A small diamond in the middle of the visible side.
        val mark = Paint().apply { color = 0xFFFFFFFF.toInt() }
        listOf(0 to 2, 1 to 4, 2 to 6, 3 to 4, 4 to 2).forEach { (row, size) ->
            canvas.drawRect(6f - size / 2, 6f + row, 6f + size / 2, 7f + row, mark)
        }
        return bitmap
    }

    fun isCape(bitmap: Bitmap) = bitmap.width >= 64 && bitmap.width % 64 == 0 && bitmap.height * 2 == bitmap.width

    /**
     * Copies skin and cape where the CustomSkinLoader mod reads local files, for the selected version.
     * Returns false when there is no version selected.
     */
    fun sync(account: MinecraftAccount): Boolean {
        val root = File(VersionsManager.getCurrentVersion()?.getGameDir() ?: return false, "CustomSkinLoader")
        fun copy(from: File, folder: String) {
            val to = File(root, "LocalSkin/$folder/${account.username}.png")
            if (from.exists()) {
                to.parentFile?.mkdirs()
                from.copyTo(to, overwrite = true)
            } else to.delete()
        }
        copy(SkinPreviewLoader.skinFile(account), "skins")
        copy(capeFile(account), "capes")
        val config = File(root, "CustomSkinLoader.json")
        if (!config.exists()) {
            root.mkdirs()
            config.writeText(
                """{"version":"14.22","enable":true,"loadlist":[
{"name":"LocalSkin","type":"Legacy","checkPNG":false,"skin":"LocalSkin/skins/{USERNAME}.png","model":"auto",
"cape":"LocalSkin/capes/{USERNAME}.png","elytra":"LocalSkin/elytras/{USERNAME}.png"},
{"name":"Mojang","type":"MojangAPI"}]}"""
            )
        }
        return true
    }
}
