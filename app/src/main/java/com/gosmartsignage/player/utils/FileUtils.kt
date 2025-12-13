package com.gosmartsignage.player.utils

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.gosmartsignage.player.AppPreferences
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader

object FileUtils {
    @Throws(Exception::class)
    fun convertStreamToString(inputStream: InputStream?): String {
        val reader = BufferedReader(InputStreamReader(inputStream))
        val sb = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            sb.append(line).append("\n")
        }
        reader.close()
        return sb.toString()
    }

    fun downloadUrlFile(
        context: Context,
        url: String,
        onComplete: (Boolean) -> Unit
    ) {
        // Normalize URL: replace backslashes with forward slashes
        val normalizedUrl = url.replace("\\", "/")
        var filename = normalizedUrl.substringAfterLast("/")
        
        // Decode URL encoding để lấy filename đúng
        try {
            filename = java.net.URLDecoder.decode(filename, "UTF-8")
        } catch (e: Exception) {
            Log.w("FileUtils", "Failed to decode filename: $filename", e)
        }
        
        // Dùng OkHttp cho tất cả file download (Coil chỉ dùng cho image display/preload)
        downloadFileWithOkHttp(context, normalizedUrl, filename, onComplete)
    }
    
    /**
     * Download file bằng OkHttp (dùng cho tất cả file types)
     */
    private fun downloadFileWithOkHttp(
        context: Context,
        url: String,
        filename: String,
        onComplete: (Boolean) -> Unit
    ) {
        try {
            val request = Request.Builder()
                .url(url)
                .build()
            
            OkHttpClient().newCall(request).enqueue(object : Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    Log.e("FileUtils", "Download failed: ${e.message}", e)
                    onComplete(false)
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    if (response.isSuccessful) {
                        try {
                            val bytes = response.body?.bytes()
                            if (bytes != null) {
                                saveUrlToFile(context, bytes, filename)
                                Log.d("FileUtils", "File downloaded and saved: $filename")
                                onComplete(true)
                            } else {
                                Log.e("FileUtils", "Download: response body is null")
                                onComplete(false)
                            }
                        } catch (e: Exception) {
                            Log.e("FileUtils", "Save failed: ${e.message}", e)
                            onComplete(false)
                        }
                    } else {
                        Log.e("FileUtils", "Download failed: ${response.code} ${response.message}")
                        onComplete(false)
                    }
                }
            })
        } catch (e: Exception) {
            Log.e("FileUtils", "Download error: ${e.message}", e)
            onComplete(false)
        }
    }
    

//    fun saveUrlToFile(context: Context, bytes: ByteArray?, fileName: String?) {
//        val fos: FileOutputStream?
//        try {
//            val customDownloadDirectory = File(context.filesDir, "GoSmartSignage")
//            if (!customDownloadDirectory.exists()) {
//                customDownloadDirectory.mkdirs()
//            }
//
//            if (customDownloadDirectory.exists()) {
//                val file = fileName?.let { File(customDownloadDirectory, it) }
//                fos = FileOutputStream(file)
//                fos.write(bytes)
//                fos.flush()
//                fos.close()
//                if (file != null) {
//                    Log.d("scp", "file save to ${file.absolutePath}")
//                }
//            }
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
//    }

    fun saveUrlToFile(context: Context, bytes: ByteArray?, fileName: String?) {
        try {
            val systemPath = AppPreferences.systemPath

            if (systemPath.isNullOrBlank() || fileName.isNullOrBlank()) {
                Log.e("scp", "System path or file name is not set. Cannot save file.")
                return
            }

            val uri = Uri.parse(systemPath)

            if (systemPath.startsWith("content://")) {
                val folderUri = DocumentsContract.buildDocumentUriUsingTree(
                    uri,
                    DocumentsContract.getTreeDocumentId(uri)
                )
                val fileUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    folderUri,
                    "application/octet-stream",
                    fileName
                )

                if (fileUri == null) {
                    Log.e("scp", "Failed to create file URI in: $folderUri")
                    return
                }

                context.contentResolver.openOutputStream(fileUri)?.use { outputStream ->
                    bytes?.let { outputStream.write(it) }
                    Log.d("scp", "File saved to URI: $fileUri")
                } ?: Log.e("scp", "Failed to open output stream for URI: $fileUri")

            } else {
                val targetDirectory = File(systemPath)

                if (!targetDirectory.exists()) {
                    val created = targetDirectory.mkdirs()
                    if (!created) {
                        Log.e("scp", "Failed to create directory: ${targetDirectory.absolutePath}")
                        return
                    }
                    Log.d("scp", "Directory created: ${targetDirectory.absolutePath}")
                }

                val file = File(targetDirectory, fileName)
                FileOutputStream(file).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                }
                Log.d("scp", "File saved to ${file.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e("scp", "Error saving file", e)
        }
    }

    fun getBytesFromFile(file: File): ByteArray {
        val length = file.length()
        if (length > Int.MAX_VALUE) {
            throw IOException("File is too large!")
        }
        val bytes = ByteArray(length.toInt())
        var offset = 0
        var numRead = 0
        val inputStream: InputStream = FileInputStream(file)
        inputStream.use { it ->
            while (offset < bytes.size
                && it.read(bytes, offset, bytes.size - offset).also { numRead = it } >= 0
            ) {
                offset += numRead
            }
        }
        if (offset < bytes.size) {
            throw IOException("Could not completely read file " + file.name)
        }
        return bytes
    }

//    fun getUrlFromFile(context: Context, url: String): String {
//        val filename = url.substringAfterLast("/")
//        val filePath = File(context.filesDir, "GoSmartSignage/$filename")
//        return Uri.fromFile(filePath).toString()
//    }

    fun getUrlFromFile(context: Context, url: String): String {
        // Normalize URL: replace backslashes with forward slashes
        val normalizedUrl = url.replace("\\", "/")
        var filename = normalizedUrl.substringAfterLast("/")
        
        Log.d("scp", "getUrlFromFile - Original URL: $url")
        Log.d("scp", "getUrlFromFile - Normalized URL: $normalizedUrl")
        Log.d("scp", "getUrlFromFile - Filename before decode: $filename")
        
        // Decode URL encoding (ví dụ: %20 -> space, %C3%A0 -> à)
        try {
            filename = java.net.URLDecoder.decode(filename, "UTF-8")
            Log.d("scp", "getUrlFromFile - Filename after decode: $filename")
        } catch (e: Exception) {
            Log.w("scp", "Failed to decode filename: $filename", e)
        }

        val systemPath = AppPreferences.systemPath

        if (systemPath.isNullOrBlank()) {
            Log.e("scp", "System path is not set.")
            return ""
        }

        return if (systemPath.startsWith("content://")) {
            val uri = Uri.parse(systemPath)
            val directory = DocumentFile.fromTreeUri(context, uri)
            if (directory != null && directory.exists()) {
                val targetFile = directory.findFile(filename)
                if (targetFile != null && targetFile.exists()) {
                    return targetFile.uri.toString()
                }
            }
            Log.e("scp", "File not found in content:// directory: $filename")
            ""
        } else {
            val filePath = File(systemPath, filename)
            Log.d("scp", "getUrlFromFile - Checking file: ${filePath.absolutePath}, exists: ${filePath.exists()}")
            
            if (filePath.exists()) {
                // Trả về absolute path với prefix file:// để Coil có thể load
                // Không dùng Uri.fromFile() vì nó tự encode filename
                val result = "file://${filePath.absolutePath}"
                Log.d("scp", "getUrlFromFile - Returning: $result")
                result
            } else {
                // Thử tìm file với tên khác (có thể có vấn đề encoding)
                Log.w("scp", "File not found: ${filePath.absolutePath}")
                // List tất cả files trong directory để debug
                try {
                    val dir = File(systemPath)
                    if (dir.exists() && dir.isDirectory) {
                        val files = dir.listFiles()
                        Log.d("scp", "Files in directory (${files?.size ?: 0}):")
                        files?.take(10)?.forEach { file ->
                            Log.d("scp", "  - ${file.name}")
                        }
                    }
                } catch (e: Exception) {
                    Log.e("scp", "Error listing directory: ${e.message}", e)
                }
                ""
            }
        }
    }
}