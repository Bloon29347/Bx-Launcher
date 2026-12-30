package com.movtery.zalithlauncher.ui.skin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.movtery.anim.AnimPlayer
import com.movtery.anim.animations.Animations
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.databinding.FragmentSkinCustomizeBinding
import com.movtery.zalithlauncher.event.single.AccountUpdateEvent
import com.movtery.zalithlauncher.feature.accounts.AccountType
import com.movtery.zalithlauncher.feature.accounts.AccountsManager
import com.movtery.zalithlauncher.feature.log.Logging
import com.movtery.zalithlauncher.task.TaskExecutors
import com.movtery.zalithlauncher.ui.fragment.FragmentWithAnim
import net.kdt.pojavlaunch.value.MinecraftAccount
import org.greenrobot.eventbus.EventBus

class SkinCustomizeFragment : FragmentWithAnim(R.layout.fragment_skin_customize) {
    companion object {
        const val TAG = "SkinCustomizeFragment"
    }

    private var binding: FragmentSkinCustomizeBinding? = null
    private lateinit var pickSkin: ActivityResultLauncher<Array<String>>
    private var account: MinecraftAccount? = null
    private var skin: Bitmap? = null
    private var slim = false
    private var capes: List<Pair<MojangProfileApi.Cape, Bitmap?>> = emptyList()

    private val isPremium get() = account?.accountType == AccountType.MICROSOFT.type
    private val isOffline get() = account?.accountType == AccountType.LOCAL.type

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pickSkin = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { upload(it) } }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return FragmentSkinCustomizeBinding.inflate(inflater, container, false).also { binding = it }.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = binding ?: return
        account = AccountsManager.currentAccount
        val local = SkinPreviewLoader.localSkin(view.context, account)
        skin = local
        slim = SkinPreviewLoader.isSlim(local)
        b.slim.isChecked = slim
        showModel()

        b.upload.setOnClickListener { pickSkin.launch(arrayOf("image/png")) }
        b.upload.isEnabled = isPremium || isOffline
        b.note.setText(
            when {
                account == null -> R.string.skin_no_account
                isPremium -> R.string.skin_loading
                isOffline -> R.string.skin_offline_note
                else -> R.string.skin_external_note
            }
        )
        if (!isPremium) b.capesNote.setText(R.string.skin_capes_premium)
        else refreshProfile()
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    private fun showModel() {
        val current = skin ?: return
        binding?.preview?.setModel(current, slim, capes.firstOrNull { it.first.active }?.second)
    }

    /** Runs [work] in the background, then [done] on the UI thread if the screen is still open. */
    private fun <T> background(work: () -> T, done: (T) -> Unit) {
        setBusy(true)
        Thread {
            val result = runCatching(work)
            TaskExecutors.runInUIThread {
                if (binding == null) return@runInUIThread
                setBusy(false)
                result.onSuccess(done).onFailure { showError(it) }
            }
        }.start()
    }

    private fun setBusy(busy: Boolean) {
        val b = binding ?: return
        b.upload.isEnabled = !busy && (isPremium || isOffline)
        for (i in 0 until b.capeList.childCount) b.capeList.getChildAt(i).isEnabled = !busy
    }

    private fun showError(error: Throwable) {
        val context = context ?: return
        Logging.e(TAG, "Skin operation failed", error)
        val message = if (error is MojangProfileApi.SessionExpiredException) getString(R.string.skin_expired)
        else getString(R.string.skin_error, error.message ?: error.javaClass.simpleName)
        binding?.note?.text = message
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    private fun refreshProfile() {
        val token = account?.accessToken ?: return
        background({
            val profile = MojangProfileApi.profile(token)
            val active = profile.skins.firstOrNull { it.active }
            val image = active?.let { MojangProfileApi.image(it.url) }?.takeIf { SkinPreviewLoader.isValidSize(it) }
            Triple(active, image, profile.capes.map { it to MojangProfileApi.image(it.url) })
        }) { (active, image, loadedCapes) ->
            if (image != null) {
                skin = image
                slim = active?.slim ?: SkinPreviewLoader.isSlim(image)
                binding?.slim?.isChecked = slim
            }
            capes = loadedCapes
            binding?.note?.text = null
            showModel()
            showCapes()
        }
    }

    private fun showCapes() {
        val b = binding ?: return
        b.capeList.removeAllViews()
        if (capes.isEmpty()) {
            b.capesNote.setText(R.string.skin_capes_empty)
            return
        }
        b.capesNote.text = null
        val hasActive = capes.any { it.first.active }
        addCapeButton(getString(R.string.skin_no_cape), null, !hasActive) { equip(null) }
        capes.forEach { (cape, image) -> addCapeButton(cape.name, image, cape.active) { equip(cape.id) } }
    }

    private fun addCapeButton(name: String, texture: Bitmap?, selected: Boolean, onClick: () -> Unit) {
        val b = binding ?: return
        val button = Button(requireContext())
        button.text = if (selected) "✓ $name" else name
        button.isAllCaps = false
        texture?.let {
            val scale = it.width / 64
            val front = Bitmap.createBitmap(it, scale, scale, 10 * scale, 16 * scale)
            val drawable = BitmapDrawable(resources, Bitmap.createScaledBitmap(front, 60, 96, false))
            drawable.setBounds(0, 0, 60, 96)
            button.setCompoundDrawables(drawable, null, null, null)
            button.compoundDrawablePadding = 24
        }
        button.setOnClickListener { onClick() }
        b.capeList.addView(button, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun equip(capeId: String?) {
        val token = account?.accessToken ?: return
        background({ MojangProfileApi.setCape(token, capeId) }) {
            capes = capes.map { (cape, image) -> cape.copy(active = cape.id == capeId) to image }
            showModel()
            showCapes()
            toastSaved()
        }
    }

    private fun upload(uri: Uri) {
        val current = account ?: return
        val resolver = context?.contentResolver ?: return
        val useSlim = binding?.slim?.isChecked == true
        background({
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            val image = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            val isPng = bytes.size > 4 && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte()
            if (image == null || !isPng || !SkinPreviewLoader.isValidSize(image)) null
            else {
                if (current.accountType == AccountType.MICROSOFT.type) {
                    MojangProfileApi.uploadSkin(current.accessToken, bytes, useSlim)
                }
                SkinPreviewLoader.skinFile(current).apply { parentFile?.mkdirs() }.writeBytes(bytes)
                image
            }
        }) { image ->
            if (image == null) {
                Toast.makeText(context, R.string.skin_invalid, Toast.LENGTH_LONG).show()
                return@background
            }
            skin = image
            slim = if (isPremium) useSlim else SkinPreviewLoader.isSlim(image)
            showModel()
            toastSaved()
            // refreshes the avatar shown in the launcher
            EventBus.getDefault().post(AccountUpdateEvent())
        }
    }

    private fun toastSaved() {
        context?.let { Toast.makeText(it, R.string.skin_saved, Toast.LENGTH_SHORT).show() }
    }

    override fun slideIn(animPlayer: AnimPlayer) {
        val b = binding ?: return
        animPlayer.apply(AnimPlayer.Entry(b.preview, Animations.BounceInRight))
            .apply(AnimPlayer.Entry(b.panel, Animations.BounceInLeft))
    }

    override fun slideOut(animPlayer: AnimPlayer) {
        val b = binding ?: return
        animPlayer.apply(AnimPlayer.Entry(b.preview, Animations.FadeOutLeft))
            .apply(AnimPlayer.Entry(b.panel, Animations.FadeOutRight))
    }
}
