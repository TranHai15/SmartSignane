package com.gosmartsignage.player.utils

import com.gosmartsignage.player.MainApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.*

object LogUtils {
    private fun saveLog(): StringBuilder {
        val stringBuilderLog = StringBuilder()

        // 1) "logcat -d" -> Default Logcat behaviour
        // 2) "logcat -d *:V" -> Verbose
        // 3) "logcat -d *:D" -> Debug
        // 4) "logcat -d *:I" -> Info
        // 5) "logcat -d *:W" -> Warn
        // 6) "logcat -d *:E" -> Error

        //In my case i needed to print error logs to txt file.

        val command = "logcat -d *:E"

//        val command = "logcat -s \"TAG\""
        val process = Runtime.getRuntime().exec(command)
        val bufferedReader = BufferedReader(InputStreamReader(process.inputStream))
        var line: String?
        while (bufferedReader.readLine().also { line = it } != null) {
            stringBuilderLog.append(line).append("\n")
        }
        return stringBuilderLog
    }

    fun saveLogsToTxtFile() {
        /* Using coroutines for thread management, you can use other thread management ways as well ,
        but I highly recommend to use this thread management methods in asynchronous way because of performance reasons. */
        val coroutineCallLogger = CoroutineScope(Dispatchers.IO)

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)

        val sdf = SimpleDateFormat("yyyy-MM-dd")

        coroutineCallLogger.launch {
            //Internal storage directory reference from context.
            //Creating file you can change TEXT_LOGGER whatever your name but you need to give .txt at the end of name for creating txt file.
            //Checking if file exist and delete the same named file exist because it will append new logs into old logs.
//                // This run block is coroutine usage purposes.
//                runCatching {
//                    //Creating new txt file.
//
//                    //Writing my logs to txt file.
//
//                }
            withContext(Dispatchers.Default) {
                //Internal storage directory reference from context.
                val fileDirectory =
                    MainApplication.getApplicationContext().getExternalFilesDir(null)
                //Creating file you can change TEXT_LOGGER whatever your name but you need to give .txt at the end of name for creating txt file.
                val fileLog = File(fileDirectory, "${sdf.format(calendar.time)}_LOGGER_.txt")
                //Checking if file exist and delete the same named file exist because it will append new logs into old logs.
                if (!fileLog.exists()) {
//                    fileLog.delete()
                    fileLog.createNewFile()
                }
                fileLog.appendText(
                    saveLog().toString()
                )
            }
        }
    }
}