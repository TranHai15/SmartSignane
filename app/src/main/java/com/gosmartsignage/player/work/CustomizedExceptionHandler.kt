package com.gosmartsignage.player.work

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.ui.MainViewModel
import com.gosmartsignage.player.utils.DeviceUtils
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.io.Writer
import java.lang.Thread.UncaughtExceptionHandler
import java.text.SimpleDateFormat
import java.util.Date


class CustomizedExceptionHandler(
    private val localPath: String?,
    private val context: Context
) : UncaughtExceptionHandler {
    private val defaultUEH: UncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler() as UncaughtExceptionHandler

    init {
        //Getting the the default exception handler
        //that's executed when uncaught exception terminates a thread
    }

    override fun uncaughtException(t: Thread, e: Throwable) {

        //Write a printable representation of this Throwable
        //The StringWriter gives the lock used to synchronize access to this writer.
        val stringBuffSync: Writer = StringWriter()
        val printWriter = PrintWriter(stringBuffSync)
        e.printStackTrace(printWriter)
        val stacktrace: String = stringBuffSync.toString()
        printWriter.close()

        val viewModel = if (context is ViewModelStoreOwner) {
            ViewModelProvider(context)[MainViewModel::class.java]
        } else {
            Log.e("scp", "Context is not a ViewModelStoreOwner.")
            null
        }

        val hardwareKey = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
        val type = 1

        if (viewModel != null) {
            viewModel.logSystem(hardwareKey, stacktrace, type)
        } else {
            if (localPath != null) {
                writeToFile(stacktrace)
            }
        }

        defaultUEH.uncaughtException(t, e)
    }

    @SuppressLint("SimpleDateFormat")
    private fun writeToFile(currentStacktrace: String) {
        try {

            //Gets the Android external storage directory & Create new folder Crash_Reports
            val dir = File(
                MainApplication.getApplicationContext().getExternalFilesDir(null), "Crash_Reports/"
            )
            Log.e("ExceptionHandler", "writeToFile: ${dir.path}")
            if (!dir.exists()) {
                val mkdirs = dir.mkdirs()
                Log.e("ExceptionHandler", "writeToFile: $mkdirs ${dir.exists()}")
            }
            val dateFormat = SimpleDateFormat(
                "yyyy_MM_dd_HH_mm_ss"
            )
            val date = Date()
            val filename: String = dateFormat.format(date) + ".txt"

            // Write the file into the folder
            val reportFile = File(dir, filename)
            if (!reportFile.exists()) {
                Log.e("ExceptionHandler", "writeToFile: ${dir.exists()}")
                reportFile.createNewFile()
            }
            val fileWriter = FileWriter(reportFile)
            fileWriter.append(currentStacktrace)
            fileWriter.flush()
            fileWriter.close()
        } catch (e: Exception) {
            Log.e("ExceptionHandler", e.message!!)
        }
    }
}