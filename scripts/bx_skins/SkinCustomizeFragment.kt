package com.movtery.zalithlauncher.ui.skin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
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
import com.movtery.zalithlauncher.ui.bx.BxBoost
import com.movtery.zalithlauncher.ui.fragment.FragmentWithAnim
import net.kdt.pojavlaunch.value.MinecraftAccount
import org.greenrobot.eventbus.EventBus

class SkinCustomizeFragment : FragmentWithAnim(R.layout.fragment_skin_customize) {
    companion object {
        const val TAG = "SkinCustomizeFragment"
    }

    private var binding: FragmentSkinCustomizeBinding? = null
    private lateinit var pickSkin: ActivityResultLauncher<Array<String>>
    private lateinit var pickCape: ActivityResultLauncher<Array<String>>
    private var account: MinecraftAccount? = null
    private var skin: Bitmap? = null
    private var slim = false
    private var capes: List<Pair<MojangProfileApi.Cape, Bitmap?>> = emptyList()

    private val isPremium get() = account?.accountType == AccountType.MICROSOFT.type
    private val isOffline get() = account?.accountType == AccountType.LOCAL.type

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pickSkin = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { upload(it) } }
        pickCape = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { uploadCape(it) } }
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
        when {
            isPremium -> refreshProfile()
            isOffline -> showOfflineCapes()
            else -> b.capesNote.setText(R.string.skin_capes_premium)
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    private fun showModel() {
        val current = skin ?: return
        val cape = if (isOffline) account?.let { BitmapFactory.decodeFile(OfflineCosmetics.capeFile(it).absolutePath) }
        else capes.firstOrNull { it.first.active }?.second
        binding?.preview?.setModel(current, slim, cape)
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
        for (i in 0 until b.capeList.childCount) {
            val row = b.capeList.getChildAt(i) as ViewGroup
            for (j in 0 until row.childCount) row.getChildAt(j).isEnabled = !busy
        }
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

    /** A card with the player seen from behind wearing the cape. Two cards per row. */
    private fun addCapeButton(name: String, texture: Bitmap?, selected: Boolean, onClick: () -> Unit) {
        val b = binding ?: return
        val context = requireContext()
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val row = (b.capeList.getChildAt(b.capeList.childCount - 1) as? LinearLayout)?.takeIf { it.childCount < 2 && it.tag != "action" }
            ?: LinearLayout(context).also {
                it.weightSum = 2f
                b.capeList.addView(it, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(10), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.argb(if (selected) 85 else 35, 255, 255, 255))
                cornerRadius = 18 * density
                setStroke(dp(if (selected) 2 else 1), Color.argb(if (selected) 255 else 90, 255, 255, 255))
            }
            setOnClickListener { onClick() }
        }
        val model = SkinModelView(context).apply {
            yaw = Math.PI.toFloat() + 0.35f
            draggable = false
            skin?.let { setModel(it, slim, texture) }
        }
        card.addView(model, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)))
        card.addView(TextView(context).apply {
            text = if (selected) "✓ $name" else name
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })
        row.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(4), dp(4), dp(4), dp(4))
        })
    }

    private fun showOfflineCapes() {
        val b = binding ?: return
        val current = account ?: return
        val file = OfflineCosmetics.capeFile(current)
        val worn = BitmapFactory.decodeFile(file.absolutePath)
        b.capeList.removeAllViews()
        b.capesNote.text = "Elige una capa o sube tu propio PNG (64×32). La verás tú en mundos y servidores " +
            "con el mod CustomSkinLoader; los demás jugadores no."
        addAction("Ver mi skin y capa en el juego") { installSkinMod() }
        addAction("Subir mi capa (PNG)") { pickCape.launch(arrayOf("image/png")) }
        addCapeButton(getString(R.string.skin_no_cape), null, worn == null) { wear(null) }
        OfflineCosmetics.designs.forEach { (name, colors) ->
            val image = OfflineCosmetics.design(colors)
            addCapeButton(name, image, worn?.sameAs(image) == true) { wear(image) }
        }
    }

    private fun addAction(title: String, onClick: () -> Unit) {
        val b = binding ?: return
        val button = TextView(requireContext()).apply {
            text = title
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bx_glass_panel)
            val pad = (12 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            setOnClickListener { onClick() }
        }
        // Wrapped in a row so setBusy can treat every child of the list alike.
        val row = LinearLayout(requireContext())
        row.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        row.tag = "action"
        b.capeList.addView(row, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun wear(image: Bitmap?) {
        val current = account ?: return
        val file = OfflineCosmetics.capeFile(current)
        if (image == null) file.delete()
        else {
            file.parentFile?.mkdirs()
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        OfflineCosmetics.sync(current)
        showModel()
        showOfflineCapes()
        toastSaved()
    }

    private fun uploadCape(uri: Uri) {
        val bitmap = context?.contentResolver?.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        if (bitmap == null || bitmap.width > 1024 || !OfflineCosmetics.isCape(bitmap)) {
            Toast.makeText(context, "La capa debe ser un PNG de 64×32 (o múltiplo)", Toast.LENGTH_LONG).show()
        } else wear(bitmap)
    }

    private fun installSkinMod() {
        val current = account ?: return
        val activity = activity ?: return
        if (!OfflineCosmetics.sync(current)) {
            Toast.makeText(activity, "Primero selecciona una versión", Toast.LENGTH_LONG).show()
            return
        }
        Toast.makeText(activity, "Instalando CustomSkinLoader…", Toast.LENGTH_SHORT).show()
        BxBoost.skinMod(activity) { Toast.makeText(activity, it, Toast.LENGTH_LONG).show() }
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
            if (isOffline) {
                account?.let { OfflineCosmetics.sync(it) }
                showOfflineCapes()
            }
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
