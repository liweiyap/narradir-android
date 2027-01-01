package com.liweiyap.narradir.util

import android.os.Handler
import android.os.Looper

internal object Scheduler {
    fun postDelayed(runnable: Runnable, delayMillis: Long) {
        Handler(Looper.getMainLooper()).postDelayed(runnable, delayMillis)
    }
}