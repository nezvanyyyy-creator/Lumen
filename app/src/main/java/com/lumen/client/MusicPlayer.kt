package com.lumen.client

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri

/** Простой плеер: играет файлы из плейлиста (Uri из выбора файлов), внутрь APK ничего не вшито. */
class MusicPlayer(private val ctx: Context, private val cfg: Config) {
    private var mp: MediaPlayer? = null
    var index = 0
    var playing = false
        private set
    var onChange: (() -> Unit)? = null

    private fun vol(): Float = cfg.int("music.volume", 80) / 100f

    fun play(i: Int) {
        val n = cfg.playlist.size
        if (n == 0) return
        index = ((i % n) + n) % n
        release()
        var m: MediaPlayer? = null
        try {
            m = MediaPlayer()
            m.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            m.setDataSource(ctx, Uri.parse(cfg.playlist[index].uri))
            m.setOnCompletionListener { next() }
            m.prepare()
            m.setVolume(vol(), vol())
            m.start()
            mp = m
            playing = true
        } catch (e: Exception) {
            try { m?.release() } catch (_: Exception) { }
            mp = null
            playing = false
        }
        onChange?.invoke()
    }

    fun toggle() {
        val m = mp
        if (m == null) { play(index); return }
        try {
            if (m.isPlaying) { m.pause(); playing = false } else { m.start(); playing = true }
        } catch (_: Exception) { }
        onChange?.invoke()
    }

    fun next() = play(index + 1)
    fun prev() = play(index - 1)

    fun stop() {
        release()
        playing = false
        onChange?.invoke()
    }

    fun setVolume(v: Int) {
        val f = v / 100f
        try { mp?.setVolume(f, f) } catch (_: Exception) { }
    }

    fun release() {
        try { mp?.release() } catch (_: Exception) { }
        mp = null
    }
}
