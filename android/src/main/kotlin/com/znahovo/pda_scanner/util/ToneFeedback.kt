package com.znahovo.pda_scanner.util

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * 原生“嘟嘟”提示音。
 *
 * 懒创建 [ToneGenerator]，避免在无音频服务的设备上初始化即崩溃。
 */
class ToneFeedback {

    private val lock = Any()
    private var generator: ToneGenerator? = null

    fun beepError() {
        synchronized(lock) {
            try {
                val target = generator ?: create()
                if (target == null) {
                    return
                }
                generator = target
                target.startTone(ToneGenerator.TONE_PROP_ACK, DURATION_MS)
            } catch (t: Throwable) {
                Log.e(TAG, "提示音播放失败: " + t.message)
            }
        }
    }

    fun release() {
        synchronized(lock) {
            try {
                generator?.release()
            } catch (t: Throwable) {
                Log.w(TAG, "提示音资源释放失败: " + t.message)
            }
            generator = null
        }
    }

    private fun create(): ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, VOLUME)
    } catch (t: Throwable) {
        Log.e(TAG, "提示音初始化失败: " + t.message)
        null
    }

    private companion object {
        const val TAG = "PDA_SCANNER#tone"
        const val VOLUME = 100
        const val DURATION_MS = 800
    }
}
