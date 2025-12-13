package com.gosmartsignage.player.utils

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.Log
import android.view.View
import androidx.annotation.RequiresApi
import com.gosmartsignage.player.BuildConfig
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.data.request.RequestModel
import java.io.File
import java.io.FileOutputStream
import java.net.NetworkInterface
import java.util.Collections


object DeviceUtils {
    fun getMacAddress(): String {
        try {
            val all: List<NetworkInterface> =
                Collections.list(NetworkInterface.getNetworkInterfaces())
            for (networkInterface in all) {
                if (!networkInterface.name.equals("wlan0", true)) continue
                val macBytes: ByteArray = networkInterface.hardwareAddress ?: return ""
                val res1 = StringBuilder()
                Log.e("Get MAC address", "getMacAddr: $res1")
                for (b in macBytes) {
                    // res1.append(Integer.toHexString(b & 0xFF) + ":");
                    res1.append(String.format("%02X:", b))
                }
                if (res1.isNotEmpty()) {
                    res1.deleteCharAt(res1.length - 1)
                }
                return res1.toString().replace(":", "-")
            }
        } catch (ex: Exception) {
            Log.e("TAG", "getMacAddr: ", ex)
        }
        return ""
    }

    fun getDeviceId(context: Context): String {
        // Luôn lấy Android ID thật từ device, không hardcode
        val deviceId: String =
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )
        return deviceId
    }

    fun getInternalContentUri(): String? {
        val externalFile = MainApplication.getApplicationContext().externalCacheDir?.path

//        val newFile = File(externalFile?.path, "test.txt")
//        newFile.createNewFile()
//        Log.e("TAG", "newFile: ${newFile.path} ${newFile.exists()}")
//        val uriForFile = FileProvider.getUriForFile(
//            MainApplication.getApplicationContext(),
//            "com.android.externalstorage.documents",
//            externalFile!!val uriArray = getSafUris(MainApplication.getApplicationContext(), externalFile!!)
////        val context = MainApplication.getApplicationContext()
////        val uri = uriArray?.getOrNull(0)
////
////        context.grantUriPermission(
////            context.packageName,
////            uri,
////            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
////        )
//////            context.getContentResolver().takePersistableUriPermission(
//////                it!!,
//////                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
//////            )
////        val uriPath = uri?.encodedPath
////        Log.e("TAG", "getInternalContentUri: ${uriPath}")
////
////        try {
////            val documentFile = DocumentFile.fromTreeUri(context, Uri.parse(uriPath))
////            Log.e(
////                "TAG",
////                "getInternalContentUri: tree ${documentFile?.uri?.encodedPath} canRead: ${documentFile?.canRead()} ${documentFile?.canWrite()}"
////            )
////            val file = documentFile?.createFile("text/*", "test.txt")
////            Log.e("TAG", "getInternalContentUri: ${file != null}")
////        } catch (e: Exception) {
////            e.printStackTrace()
////        }
//        )
//        Log.e("TAG", "uriForFile: ${uriForFile?.encodedPath}")
        Log.e("TAG", "default dir: ${externalFile}")
        return externalFile
    }

    /**
     * Ing.N.Nyerges 2019 V2.0
     *
     * Storage Access Framework(SAF) Uri's creator from File (java.IO),
     * for removable external storages
     *
     * @param context Application Context
     * @param file File path + file name
     * @return Uri[]:
     * uri[0] = SAF TREE Uri
     * uri[1] = SAF DOCUMENT Uri
     */
    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    fun getSafUris(context: Context?, file: File): Array<Uri?>? {
        val uri = arrayOfNulls<Uri>(2)
        val scheme = "content"
        val authority = "${MainApplication.getApplicationContext().packageName}.provider"

        // Separate each element of the File path
        // File format: "/storage/XXXX-XXXX/sub-folder1/sub-folder2..../filename"
        // (XXXX-XXXX is external removable number
        val ele = file.path.split(File.separator.toRegex()).dropLastWhile { it.isEmpty() }
            .toTypedArray()
        //  ele[0] = not used (empty)
        //  ele[1] = not used (storage name)
        //  ele[2] = storage number
        //  ele[3 to (n-1)] = folders
        //  ele[n] = file name

        // Construct folders strings using SAF format
        val folders = java.lang.StringBuilder()
        if (ele.size > 4) {
            folders.append(ele[3])
            for (i in 4 until ele.size - 1) folders.append("%2F").append(ele[i])
        }
        var common = ele[2] + "%3A" + folders.toString()

        // Construct TREE Uri
        var builder = Uri.Builder()
        builder.scheme(scheme)
        builder.authority(authority)
        builder.encodedPath("/tree/$common")
        uri[0] = builder.build()

        // Construct DOCUMENT Uri
        builder = Uri.Builder()
        builder.scheme(scheme)
        builder.authority(authority)
        if (ele.size > 4) common = "$common%2F"
        builder.encodedPath("/document/" + common + file.name)
        uri[1] = builder.build()
        return uri
    }

    fun getScreenShotFromView(v: View): Bitmap? {
        var screenshot: Bitmap? = null
        try {
            screenshot =
                Bitmap.createBitmap(v.measuredWidth, v.measuredHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(screenshot)
            v.draw(canvas)
        } catch (e: Exception) {
            Log.e("GFG", "Failed to capture screenshot because:" + e.message)
        }
        return screenshot
    }

    fun bitmapToFile(bitmap: Bitmap, context: Context): File {
        val filesDir = context.cacheDir
        val imageFile = File(filesDir, "screenshot_${System.currentTimeMillis()}.jpg")

        val fos = FileOutputStream(imageFile)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos)
        fos.flush()
        fos.close()

        return imageFile
    }

    fun getDeviceInfo(context: Context): RequestModel {
        val temperature = getBatteryTemperature(context)
        val (usedRam, totalRam) = getRamUsage(context)
        val (usedSSD, totalSSD) = getStorageUsage()

        return if (temperature > 0) {
            RequestModel(
                temperature = "$temperature°C",
                ram = "$usedRam/$totalRam MB",
                ssd = "$usedSSD/$totalSSD GB"
            )
        } else {
            RequestModel(
                temperature = "N/A",
                ram = "$usedRam/$totalRam MB",
                ssd = "$usedSSD/$totalSSD GB"
            )
        }
    }

    private fun getBatteryTemperature(context: Context): Float {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = context.registerReceiver(null, intentFilter)

        val temp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        return temp / 10f
    }

    private fun getRamUsage(context: Context): Pair<Long, Long> {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val totalRam = memInfo.totalMem / (1024 * 1024)
        val usedRam = (memInfo.totalMem - memInfo.availMem) / (1024 * 1024)

        return Pair(usedRam, totalRam)
    }

    private fun getStorageUsage(): Pair<Long, Long> {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)

        val totalBytes = stat.blockSizeLong * stat.blockCountLong
        val freeBytes = stat.blockSizeLong * stat.availableBlocksLong
        val usedBytes = totalBytes - freeBytes

        val totalGB = totalBytes / (1024 * 1024 * 1024)
        val usedGB = usedBytes / (1024 * 1024 * 1024)

        return Pair(usedGB, totalGB)
    }

    fun getCpuTemperature(): Float {
        val thermalPath = "/sys/class/thermal/"
        val thermalZones =
            File(thermalPath).listFiles { file -> file.name.startsWith("thermal_zone") }
                ?.mapNotNull { it.name.removePrefix("thermal_zone").toIntOrNull() } ?: return -1f

        for (zone in thermalZones) {
            val typePath = "$thermalPath/thermal_zone$zone/type"
            val tempPath = "$thermalPath/thermal_zone$zone/temp"

            val type = File(typePath).takeIf { it.exists() }?.readText()?.trim() ?: continue
            val temp = File(tempPath).takeIf { it.exists() }?.readText()?.trim()?.toFloatOrNull()
                ?: continue

            if (type.contains("cpu", ignoreCase = true)) {
                return if (temp > 10000) temp / 1000 else temp / 10
            }
        }
        return -1f
    }
}