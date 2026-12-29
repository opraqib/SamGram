package com.exteragram.messenger.drawer

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.BatteryManager
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.exteragram.messenger.drawerBgDim
import com.exteragram.messenger.drawerBgFade
import com.exteragram.messenger.drawerBgFill
import com.exteragram.messenger.drawerBgMuteMusic
import com.exteragram.messenger.drawerBgMuteVideo
import com.exteragram.messenger.drawerBgPath
import com.exteragram.messenger.drawerBgPowerSave
import com.exteragram.messenger.drawerBgType
import org.telegram.messenger.MediaController
import java.io.File

/**
 * SamGram: native port of the "NavDrawerBackground" plugin by @ka1Plugins.
 * Custom image/video background behind the drawer account header.
 * type: 0 = none, 1 = image, 2 = video.
 */
class DrawerBackgroundController(private val context: Context) {

    val container: FrameLayout = FrameLayout(context)
    private var imageView: ImageView? = null
    private var textureView: TextureView? = null
    private var player: MediaPlayer? = null
    private var wantPlaying = false
    private var appliedKey: String? = null

    fun apply() {
        val type = drawerBgType
        val path = drawerBgPath
        val key = "$type|$path|${drawerBgDim}|$drawerBgFade|$drawerBgFill"
        if (key == appliedKey) return
        appliedKey = key
        releasePlayer()
        container.removeAllViews()
        imageView = null
        textureView = null
        if (type == 0 || path.isEmpty() || !File(path).exists()) {
            container.visibility = View.GONE
            return
        }
        container.visibility = View.VISIBLE
        if (type == 1) {
            val iv = ImageView(context).apply {
                scaleType = if (drawerBgFill) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                setImageBitmap(decodeSampled(path, 1080))
            }
            imageView = iv
            container.addView(iv, FrameLayout.LayoutParams(-1, -1))
        } else {
            val tv = TextureView(context)
            textureView = tv
            tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, w: Int, h: Int) {
                    startPlayer(path, Surface(surface))
                }
                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, w: Int, h: Int) {
                    applyVideoTransform(w, h)
                }
                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                    releasePlayer()
                    return true
                }
                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
            }
            container.addView(tv, FrameLayout.LayoutParams(-1, -1))
        }
        // Dim overlay
        val dim = drawerBgDim.coerceIn(0, 100)
        if (dim > 0) {
            val overlay = View(context).apply {
                setBackgroundColor(Color.argb((dim * 255 / 100), 0, 0, 0))
            }
            container.addView(overlay, FrameLayout.LayoutParams(-1, -1))
        }
        // Top/bottom fade
        if (drawerBgFade) {
            val fade = View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.argb(160, 0, 0, 0), Color.TRANSPARENT, Color.argb(160, 0, 0, 0))
                )
            }
            container.addView(fade, FrameLayout.LayoutParams(-1, -1))
        }
    }

    fun setPlaying(open: Boolean) {
        wantPlaying = open
        updateVideoState()
    }

    fun release() {
        releasePlayer()
        appliedKey = null
    }

    private fun updateVideoState() {
        val p = player ?: return
        try {
            if (wantPlaying && !shouldPauseForMusicOrBattery()) {
                if (!p.isPlaying) p.start()
            } else if (p.isPlaying) {
                p.pause()
            }
        } catch (_: IllegalStateException) {
        }
    }

    private fun shouldPauseForMusicOrBattery(): Boolean {
        if (drawerBgMuteMusic) {
            try {
                if (MediaController.getInstance().playingMessageObject != null) return true
            } catch (_: Exception) {
            }
        }
        val threshold = drawerBgPowerSave.coerceIn(0, 100)
        if (threshold > 0) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0 && level * 100 / scale <= threshold) return true
        }
        return false
    }

    private fun startPlayer(path: String, surface: Surface) {
        releasePlayer()
        try {
            player = MediaPlayer().apply {
                setSurface(surface)
                setDataSource(path)
                isLooping = true
                if (drawerBgMuteVideo) setVolume(0f, 0f)
                setOnPreparedListener {
                    textureView?.let { applyVideoTransform(it.width, it.height) }
                    updateVideoState()
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            releasePlayer()
        }
    }

    private fun applyVideoTransform(viewWidth: Int, viewHeight: Int) {
        val tv = textureView ?: return
        val p = player ?: return
        if (viewWidth == 0 || viewHeight == 0 || p.videoWidth == 0 || p.videoHeight == 0) return
        val scaleX = viewWidth.toFloat() / p.videoWidth
        val scaleY = viewHeight.toFloat() / p.videoHeight
        val scale = if (drawerBgFill) maxOf(scaleX, scaleY) else minOf(scaleX, scaleY)
        val matrix = Matrix().apply {
            setScale(scale / scaleX, scale / scaleY, viewWidth / 2f, viewHeight / 2f)
        }
        tv.setTransform(matrix)
    }

    private fun releasePlayer() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        player?.release()
        player = null
    }

    private fun decodeSampled(path: String, maxSize: Int): android.graphics.Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSize || bounds.outHeight / (sample * 2) >= maxSize) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    companion object {
        /** Copy a picked image/video into app storage; returns stored path or null. */
        @JvmStatic
        fun importMedia(context: Context, uri: Uri, isVideo: Boolean): String? {
            return try {
                val dir = File(context.filesDir, "drawer_bg").apply { mkdirs() }
                val dest = File(dir, if (isVideo) "background.mp4" else "background.img")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: return null
                dest.absolutePath
            } catch (_: Exception) {
                null
            }
        }
    }
}
