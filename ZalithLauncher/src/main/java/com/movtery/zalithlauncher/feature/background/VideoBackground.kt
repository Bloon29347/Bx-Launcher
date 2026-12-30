package com.movtery.zalithlauncher.feature.background

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import com.movtery.zalithlauncher.utils.path.PathManager
import java.io.File

object VideoBackground {
    private const val MIN_MS = 15_000L
    private const val TAG = "bx_video_background"
    private fun file() = File(PathManager.DIR_DATA, "background_video")

    /** Call off the UI thread. Returns false if the video is unreadable or shorter than 15 s. */
    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val retriever = MediaMetadataRetriever()
        val duration = try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
        } finally { retriever.release() }
        if (duration < MIN_MS) return false
        val temp = File(PathManager.DIR_DATA, "background_video.tmp")
        context.contentResolver.openInputStream(uri)!!.use { input -> temp.outputStream().use { input.copyTo(it) } }
        temp.renameTo(file())
    }.getOrDefault(false)

    fun remove() { file().delete() }

    fun detach(background: View) {
        val parent = background.parent as ViewGroup
        parent.findViewWithTag<View>(TAG)?.let { parent.removeView(it) }
    }

    fun attach(background: View) {
        detach(background)
        if (!file().exists()) return
        val parent = background.parent as ViewGroup
        val view = TextureView(background.context).apply { tag = TAG }
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            private var player: MediaPlayer? = null
            override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                val surface = Surface(texture)
                player = runCatching {
                    MediaPlayer().apply {
                        setDataSource(file().absolutePath)
                        setSurface(surface)
                        isLooping = true
                        setVolume(0f, 0f)
                        setOnVideoSizeChangedListener { _, w, h -> crop(view, w, h) }
                        setOnPreparedListener { it.start() }
                        prepareAsync()
                    }
                }.getOrNull()
                surface.release()
            }
            override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
                player?.let { crop(view, it.videoWidth, it.videoHeight) }
            }
            override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                player?.release()
                player = null
                return true
            }
            override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {}
        }
        parent.addView(view, parent.indexOfChild(background) + 1, ViewGroup.LayoutParams(-1, -1))
    }

    private fun crop(view: TextureView, w: Int, h: Int) {
        if (w <= 0 || h <= 0 || view.width == 0 || view.height == 0) return
        val scale = maxOf(view.width.toFloat() / w, view.height.toFloat() / h)
        view.setTransform(Matrix().apply {
            setScale(w * scale / view.width, h * scale / view.height, view.width / 2f, view.height / 2f)
        })
    }
}
