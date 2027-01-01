package com.movtery.zalithlauncher.ui.skin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.movtery.zalithlauncher.feature.accounts.AccountType
import com.movtery.zalithlauncher.feature.accounts.AccountsManager
import com.movtery.zalithlauncher.feature.log.Logging
import com.movtery.zalithlauncher.task.TaskExecutors
import com.movtery.zalithlauncher.utils.path.PathManager
import net.kdt.pojavlaunch.value.MinecraftAccount
import java.io.File

/** Fills a [SkinModelView] with the current account's skin and, for premium accounts, its active cape. */
object SkinPreviewLoader {
    fun skinFile(account: MinecraftAccount) = File(PathManager.DIR_USER_SKIN, "${account.uniqueUUID}.png")

    fun localSkin(context: Context, account: MinecraftAccount?): Bitmap {
        account?.let { skinFile(it) }?.takeIf { it.exists() }
            ?.let { BitmapFactory.decodeFile(it.absolutePath) }
            ?.takeIf { isValidSize(it) }
            ?.let { return it }
        return context.assets.open("steve.png").use { BitmapFactory.decodeStream(it) }
    }

    fun isValidSize(bitmap: Bitmap) = bitmap.width == 64 && (bitmap.height == 64 || bitmap.height == 32)

    /** Slim skins leave the fourth column of the arm texture empty. */
    fun isSlim(skin: Bitmap) = skin.height == 64 && (skin.getPixel(54, 20) ushr 24) == 0

    @JvmStatic
    fun load(view: SkinModelView) {
        val account = AccountsManager.currentAccount
        val local = localSkin(view.context, account)
        val ownCape = account?.takeIf { it.accountType == AccountType.LOCAL.type }
            ?.let { BitmapFactory.decodeFile(OfflineCosmetics.capeFile(it).absolutePath) }
        view.setModel(local, isSlim(local), ownCape)
        if (account == null || account.accountType != AccountType.MICROSOFT.type) return

        val id = account.uniqueUUID
        view.tag = id
        Thread {
            runCatching {
                val profile = MojangProfileApi.profile(account.accessToken)
                val skinInfo = profile.skins.firstOrNull { it.active }
                val skin = skinInfo?.let { MojangProfileApi.image(it.url) }?.takeIf { isValidSize(it) } ?: local
                val slim = skinInfo?.slim ?: isSlim(skin)
                val cape = profile.capes.firstOrNull { it.active }?.let { MojangProfileApi.image(it.url) }
                TaskExecutors.runInUIThread {
                    if (view.tag == id) view.setModel(skin, slim, cape)
                }
            }.onFailure { Logging.e("SkinPreviewLoader", "Could not load the profile", it) }
        }.start()
    }
}
