package ru.babushkaneyro.voiceanswerer.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object VibrationHelper {
    private const val SHORT_MS = 50L
    private const val DOUBLE_GAP_MS = 80L
    private const val LONG_MS = 200L

    fun short(context: Context) {
        vibrate(context, SHORT_MS)
    }

    fun doubleVibe(context: Context) {
        vibrate(context, SHORT_MS)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            vibrate(context, SHORT_MS)
        }, SHORT_MS + DOUBLE_GAP_MS)
    }

    fun long(context: Context) {
        vibrate(context, LONG_MS)
    }

    private fun vibrate(context: Context, ms: Long) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(ms)
        }
    }
}
