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


//        val logsDirectory: File = AndroidLogger.getDefaultLogFilesDirectory(this)
//        val logFileMaxSizeBytes = 2 * 1024 * 1024 // 2Mb
//
//        try {
//            AndroidLogger.initialize(
//                this,
//                logsDirectory,
//                "Log_File_Name",
//                logFileMaxSizeBytes,
//                false
//            )
//        } catch (e: IOException) {
//            // Some error happened - most likely there is no free space on the system
//        }
    }
}