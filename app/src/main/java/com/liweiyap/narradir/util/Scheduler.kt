package com.liweiyap.narradir.util

import android.os.Handler
import android.os.Looper

object Scheduler {
    private val sHandlerMain = Handler(Looper.getMainLooper())

    fun post(runnable: Runnable) {
        sHandlerMain.post(runnable)
    }

    fun postDelayed(runnable: Runnable, delayMillis: Long) {
        sHandlerMain.postDelayed(runnable, delayMillis)
    }
}