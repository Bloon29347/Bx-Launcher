package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import android.widget.Toast
import com.movtery.zalithlauncher.R
import java.io.File

object BxVideoBackground {
    private const val TAG = "bx_video"

    fun file(context: Context) = File(context.filesDir, "bx_background.mp4")

    /** Frees the video decoder while the launcher is not in front. */
    @JvmStatic
    fun detach(activity: Activity) {
        val anchor = activity.findViewById<android.view.View>(R.id.background_view) ?: return
        val parent = anchor.parent as? ViewGroup ?: return
        parent.findViewWithTag<TextureView>(TAG)?.let { parent.removeView(it) }
    }

    @JvmStatic
    fun attach(activity: Activity) {
        val anchor = activity.findViewById<android.view.View>(R.id.background_view) ?: return
        val parent = anchor.parent as? ViewGroup ?: return
        val video = file(activity)
        val old = parent.findViewWithTag<TextureView>(TAG)
        val stamp = video.lastModified()
        if (old != null) {
            if (video.isFile && old.contentDescription == stamp.toString()) return
            parent.removeView(old)
        }
        if (!video.isFile) return
        val view = TextureView(activity)
        view.tag = TAG
        view.contentDescription = stamp.toString()
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            private var player: MediaPlayer? = null
            override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                runCatching {
                    player = MediaPlayer().apply {
                        setDataSource(video.absolutePath)
                        setSurface(Surface(texture))
                        isLooping = true
                        setVolume(0f, 0f)
                        setOnVideoSizeChangedListener { _, w, h ->
                            if (w > 0 && h > 0 && view.width > 0 && view.height > 0) {
                                // Fill the screen without stretching.
                                val scale = maxOf(view.width.toFloat() / w, view.height.toFloat() / h)
                                view.setTransform(Matrix().apply {
                                    setScale(w * scale / view.width, h * scale / view.height, view.width / 2f, view.height / 2f)
                                })
                            }
                        }
                        setOnPreparedListener { it.start() }
                        prepareAsync()
                    }
                }
            }
            override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {}
            override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                player?.release()
                player = null
                return true
            }
            override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {}
        }
        parent.addView(view, parent.indexOfChild(anchor) + 1, ViewGroup.LayoutParams(-1, -1))
    }
}

class BxVideoPickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"), 1)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return finish()
        Thread { val message = save(uri); runOnUiThread { Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show(); finish() } }.start()
    }

    private fun save(uri: Uri): String = runCatching {
        val retriever = MediaMetadataRetriever()
        val millis = try {
            retriever.setDataSource(this, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            retriever.release()
        }
        if (millis < 15_000) return@runCatching "El vídeo debe durar al menos 15 segundos"
        val part = File(filesDir, "bx_background.part")
        contentResolver.openInputStream(uri)!!.use { input -> part.outputStream().use { input.copyTo(it) } }
        check(part.renameTo(BxVideoBackground.file(this)))
        "Vídeo de fondo guardado"
    }.getOrDefault("No se pudo usar ese vídeo")
}
