package com.gosmartsignage.player

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.model.DisplayInfo
import com.gosmartsignage.player.model.LicenseInfo
import com.gosmartsignage.player.model.Logo
import com.gosmartsignage.player.model.ScheduleInfo
import com.gosmartsignage.player.utils.DeviceUtils

object AppPreferences {



    private const val MODE = Context.MODE_PRIVATE
    private lateinit var preferences: SharedPreferences
    private lateinit var gson: Gson

    private val LOGO = Pair("LOGO", "")
    private val SYSTEM_PATH = Pair("SYSTEM_PATH", "")
    private val LOGO_PATH = Pair("LOGO_PATH", "")
    private val DISPLAY_INFO = Pair("DISPLAY_INFO", "")
    private val LICENSE_INFO = Pair("LICENSE_INFO", "")
    private val SCHEDULE_INFO_LIST = Pair("SCHEDULE_INFO_LIST", "")
    private val READY_SCHEDULE_INFO_LIST = Pair("READY_SCHEDULE_INFO_LIST", "")
    private val RAW_SCHEDULE_INFO_LIST = Pair("RAW_SCHEDULE_INFO_LIST", "")

    fun init(context: Context) {
        preferences = context.getSharedPreferences(
            context.packageName,
            MODE
        )
        gson = Gson()
    }

    private inline fun SharedPreferences.edit(operation: (SharedPreferences.Editor) -> Unit) {
        val editor = edit()
        operation(editor)
        editor.apply()
    }

    private inline fun SharedPreferences.commit(operation: (SharedPreferences.Editor) -> Unit) {
        val editor = edit()
        operation(editor)
        editor.commit()
    }

    var logo: Logo?
        set(value) {
            preferences.edit {
                it.putString(LOGO.first, gson.toJson(value))
            }
        }
        get() {
            val jsonString = preferences.getString(
                LOGO.first,
                LOGO.second
            )
            return try {
                if (!jsonString.isNullOrBlank()) {
                    val logo = gson.fromJson(jsonString, Logo::class.java)
                    logo
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    var systemPath: String?
        set(value) {
            Log.e("TAG", "Save systemPath $value")
            preferences.edit {
                it.putString(SYSTEM_PATH.first, value)
            }
        }
        get() {
            val result = preferences.getString(
                SYSTEM_PATH.first,
                SYSTEM_PATH.second
            )
            Log.e("TAG", "Get systemPath $result")
            return result
        }

    var logoPath: String?
        set(value) {
            preferences.edit {
                it.putString(LOGO_PATH.first, value)
            }
        }
        get() {
            return preferences.getString(
                LOGO_PATH.first,
                LOGO_PATH.second
            )
        }

    var currentDisplay: DisplayInfo?
        set(value) {
            preferences.edit {
                it.putString(DISPLAY_INFO.first, gson.toJson(value))
            }
        }
        get() {
            val jsonString = preferences.getString(
                DISPLAY_INFO.first,
                DISPLAY_INFO.second
            )
            return try {
                if (!jsonString.isNullOrBlank()) {
                    val displayInfo = gson.fromJson(jsonString, DisplayInfo::class.java)
                    displayInfo
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    var licenseInfo: LicenseInfo?
        set(value) {
            preferences.edit {
                it.putString(LICENSE_INFO.first, gson.toJson(value))
            }
        }
        get() {
            val jsonString = preferences.getString(
                LICENSE_INFO.first,
                LICENSE_INFO.second
            )
            return try {
                if (!jsonString.isNullOrBlank()) {
                    val licenseInfo = gson.fromJson(jsonString, LicenseInfo::class.java)
                    licenseInfo
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }



    var rawScheduleList: List<Schedule>?
        set(value) {
            preferences.edit {
                val toJson = gson.toJson(value)
                Log.e("TAG", "save rawCurrentSchedule: $toJson")
                it.putString(RAW_SCHEDULE_INFO_LIST.first, toJson)
            }
        }
        get() {
            val jsonString = preferences.getString(
                RAW_SCHEDULE_INFO_LIST.first, RAW_SCHEDULE_INFO_LIST.second
            )
            return try {
                if (!jsonString.isNullOrBlank()) {
                    Log.e("TAG", "get rawCurrentSchedule: $jsonString")
                    val scheduleInfo = gson.fromJson<List<Schedule>>(
                        jsonString,
                        object : TypeToken<List<Schedule>>() {}.type
                    )
                    scheduleInfo
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }


    var currentScheduleList: List<Schedule>?
        set(value) {
            preferences.edit {
                val toJson = gson.toJson(value)
                Log.e("TAG", "save currentSchedule: $toJson")
                it.putString(SCHEDULE_INFO_LIST.first, toJson)
            }
        }
        get() {
            val jsonString = preferences.getString(
                SCHEDULE_INFO_LIST.first, SCHEDULE_INFO_LIST.second
            )
            return try {
                if (!jsonString.isNullOrBlank()) {
                    Log.e("TAG", "get currentSchedule: $jsonString")
                    val scheduleInfo = gson.fromJson<List<Schedule>>(jsonString, object : TypeToken<List<Schedule>>(){}.type)
                    scheduleInfo
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    var readyScheduleList: List<Schedule>?
        set(value) {
            preferences.edit {
                val toJson = gson.toJson(value)
                Log.e("TAG", "save readyScheduleList: $toJson")
                it.putString(READY_SCHEDULE_INFO_LIST.first, toJson)
            }
        }
        get() {
            val jsonString = preferences.getString(
                READY_SCHEDULE_INFO_LIST.first, READY_SCHEDULE_INFO_LIST.second
            )
            return try {
                if (!jsonString.isNullOrBlank()) {
                    Log.e("TAG", "get readyScheduleList: $jsonString")
                    val scheduleInfo = gson.fromJson<List<Schedule>>(jsonString, object : TypeToken<List<Schedule>>(){}.type)
                    scheduleInfo
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
}
