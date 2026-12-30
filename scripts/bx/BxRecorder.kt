package com.movtery.zalithlauncher.ui.bx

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
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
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

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && data != null) {
            val intent = Intent(this, BxRecordService::class.java).putExtra("code", resultCode).putExtra("data", data)
            startForegroundService(intent)
        }
        finish()
    }
}

class BxRecordService : Service() {
    companion object {
        const val STOP = "bx.record.stop"
    }

    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var output: ParcelFileDescriptor? = null
    private var saved: Uri? = null

    override fun onBind(intent: Intent?): IBinder? = null

    @Suppress("DEPRECATION")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (recorder != null) return START_NOT_STICKY
        runCatching {
            showNotification()
            val data: Intent = intent.getParcelableExtra("data")!!
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val screen = manager.getMediaProjection(intent.getIntExtra("code", 0), data)!!
            projection = screen
            screen.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopSelf() }
            }, Handler(Looper.getMainLooper()))

            val metrics = DisplayMetrics()
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            // The game is landscape: record landscape, 720 pixels high.
            val long = maxOf(metrics.widthPixels, metrics.heightPixels)
            val short = minOf(metrics.widthPixels, metrics.heightPixels)
            val height = 720
            val width = (long * height / short) / 16 * 16

            val media = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            recorder = media
            media.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            media.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            media.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            media.setVideoSize(width, height)
            media.setVideoFrameRate(30)
            media.setVideoEncodingBitRate(6_000_000)
            val name = "Bx_" + System.currentTimeMillis() + ".mp4"
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/BxLauncher")
                }
                saved = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                output = contentResolver.openFileDescriptor(saved!!, "w")
                media.setOutputFile(output!!.fileDescriptor)
            } else {
                media.setOutputFile(File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), name).absolutePath)
            }
            media.prepare()
            display = screen.createVirtualDisplay("BxRecord", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, media.surface, null, null)
            media.start()
            Toast.makeText(this, "Grabando", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(this, "No se pudo grabar", Toast.LENGTH_LONG).show()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun showNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel("bx_record", "Grabación", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, BxRecordService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, "bx_record")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle("Bx está grabando").setContentText("Toca para detener")
            .setContentIntent(stop).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7301, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(7301, notification)
    }

    override fun onDestroy() {
        val ok = runCatching { recorder?.stop() }.isSuccess
        recorder?.release()
        recorder = null
        display?.release()
        output?.close()
        projection?.stop()
        if (!ok) saved?.let { contentResolver.delete(it, null, null) }
        super.onDestroy()
    }
}
