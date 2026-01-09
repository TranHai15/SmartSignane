package com.gosmartsignage.player

import android.app.Application
import android.content.Context
import com.gosmartsignage.player.work.CustomizedExceptionHandler
import java.io.File


class MainApplication : Application() {

    companion object {
        private var INSTANCE: MainApplication? = null

        fun getApplicationContext(): Context {
            return INSTANCE?.applicationContext ?: throw IllegalStateException("Application not initialized")
        }
    }

    override fun onCreate() {
        super.onCreate()

        val dexOutputDir: File = codeCacheDir
        dexOutputDir.setReadOnly()

        INSTANCE = this

        AppPreferences.init(this)
        AppData.getInstance().loadData()

        Thread.setDefaultUncaughtExceptionHandler(
            CustomizedExceptionHandler(
                "HandleCrash",
                this
            )
        )
    }
}