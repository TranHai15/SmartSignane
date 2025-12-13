package com.gosmartsignage.player.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        Log.e("BOOT_TAG", "BootCompletedReceiver: ${intent?.action}")
//        Toast.makeText(context, "BootCompletedReceiver: ${intent?.action}", Toast.LENGTH_SHORT)
//            .show()

        val startIntent: Intent? =
            context?.packageManager?.getLaunchIntentForPackage(context.applicationContext.packageName)
        startIntent?.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        Log.e("BOOT_TAG", "onReceive: $startIntent ${context?.applicationContext?.packageName}")
        context?.startActivity(startIntent)
    }

}