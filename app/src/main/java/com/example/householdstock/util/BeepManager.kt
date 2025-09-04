// BeepManager.kt
package com.example.householdstock.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean

class BeepManager(
    context: Context,
    @RawRes soundResId: Int,
    private val minIntervalMs: Long = 500,
    usageForcesMedia: Boolean = false // <- opcional: true para salir por volumen multimedia
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioAttrs = AudioAttributes.Builder()
        .setUsage(
            if (usageForcesMedia) AudioAttributes.USAGE_MEDIA
            else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
        )
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(audioAttrs)
        .build()

    private val loaded = AtomicBoolean(false)
    private val canBeep = AtomicBoolean(true)
    private val pendingBeep = AtomicBoolean(false)
    private val soundId: Int

    init {
        soundId = soundPool.load(context, soundResId, 1)
        soundPool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0 && id == soundId) {
                loaded.set(true)
                // si alguien pidió beep antes de cargar, lo disparamos ahora
                if (pendingBeep.getAndSet(false)) {
                    internalBeep(1.0f)
                }
            }
        }
    }

    fun beep(volume: Float = 1.0f) {
        if (!loaded.get()) {
            // marcamos pendiente para que suene apenas termine de cargar
            pendingBeep.set(true)
            return
        }
        internalBeep(volume)
    }

    private fun internalBeep(volume: Float) {
        if (!canBeep.getAndSet(false)) return
        soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
        scope.launch {
            delay(minIntervalMs)
            canBeep.set(true)
        }
    }

    fun release() {
        scope.cancel()
        soundPool.release()
    }
}
