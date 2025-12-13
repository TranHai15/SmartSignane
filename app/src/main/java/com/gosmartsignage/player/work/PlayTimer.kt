package com.gosmartsignage.player.work

import android.os.CountDownTimer
import android.util.Log

class PlayTimer(duration: Long, private val onDone: (() -> Unit)) :
    CountDownTimer(duration, 1000L) {
    override fun onTick(p0: Long) {

    }

    override fun onFinish() {
        Log.e("TAG", "onFinish: ")
        onDone()
    }
}