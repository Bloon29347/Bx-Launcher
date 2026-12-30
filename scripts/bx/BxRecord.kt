package com.movtery.zalithlauncher.ui

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import com.movtery.zalithlauncher.R
import java.io.File

/** Asks Android for permission to capture the screen. */
class BxRecordActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(manager.createScreenCaptureIntent(), 1)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && data != null) {
            val intent = Intent(this, BxRecordService::class.java)
                .putExtra("code", resultCode).putExtra("data", data)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        }
        finish()
    }
}

/** Video only: no microphone permission is requested. */
class BxRecordService : Service() {
    companion object {
        private var recording = false

        @JvmStatic
        fun toggle(context: Context) {
            if (recording) {
                context.startService(Intent(context, BxRecordService::class.java).setAction("stop"))
            } else {
                context.startActivity(Intent(context, BxRecordActivity::class.java))
            }
        }
    }

    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var file: ParcelFileDescriptor? = null
    private var uri: Uri? = null
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == "stop") {
            stopSelf()
            return START_NOT_STICKY
        }
        if (recording) return START_NOT_STICKY
        try {
            showNotification()
            start(intent)
            recording = true
            toast("Grabando. Pulsa la cámara o la notificación para detener.")
        } catch (e: Exception) {
            toast("No se pudo grabar: ${e.message}")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun showNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("bx_record", "Grabación Bx", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, BxRecordService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, "bx_record")
            .setSmallIcon(R.drawable.bx_record_icon)
            .setContentTitle("Grabando pantalla")
            .setContentText("Toca para detener")
            .setContentIntent(stop)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(7301, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(7301, notification)
        }
    }

    @Suppress("DEPRECATION")
    private fun start(intent: Intent) {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val data = intent.getParcelableExtra<Intent>("data")!!
        val current = manager.getMediaProjection(intent.getIntExtra("code", 0), data)!!
        projection = current
        current.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopSelf()
            }
        }, Handler(Looper.getMainLooper()))

        val metrics = resources.displayMetrics
        val scale = minOf(1f, 1280f / maxOf(metrics.widthPixels, metrics.heightPixels))
        val width = (metrics.widthPixels * scale).toInt() / 16 * 16
        val height = (metrics.heightPixels * scale).toInt() / 16 * 16
        val name = "BxLauncher_${System.currentTimeMillis()}.mp4"

        val output = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        recorder = output
        output.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        output.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/BxLauncher")
            }
            uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            file = contentResolver.openFileDescriptor(uri!!, "w")
            output.setOutputFile(file!!.fileDescriptor)
        } else {
            output.setOutputFile(File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), name).absolutePath)
        }
        output.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        output.setVideoSize(width, height)
        output.setVideoFrameRate(30)
        output.setVideoEncodingBitRate(8_000_000)
        output.prepare()
        display = current.createVirtualDisplay(
            "BxRecord", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, output.surface, null, null
        )
        output.start()
        started = true
    }

    override fun onDestroy() {
        val saved = started && runCatching { recorder?.stop() }.isSuccess
        started = false
        recording = false
        runCatching { display?.release() }
        runCatching { recorder?.release() }
        runCatching { file?.close() }
        runCatching { projection?.stop() }
        if (saved) toast("Grabación guardada") else uri?.let { runCatching { contentResolver.delete(it, null, null) } }
        super.onDestroy()
    }

    private fun toast(text: String) = Toast.makeText(applicationContext, text, Toast.LENGTH_LONG).show()
}
