package com.gosmartsignage.player.model

class DisplayInfo {
    var displayId: Long = -1L
    var severKey: String? = null
    var hardwareKey: String? = null
    var displayStatus: Int = -1
    var displayName: String? = null
    var macAddress: String? = null

    fun getDisplayStatus(): DISPLAY_STATUS {
        return when (displayStatus) {
            0 -> {
                DISPLAY_STATUS.CONNECTED
            }
            1 -> {
                DISPLAY_STATUS.ADDED
            }
            2->{
                DISPLAY_STATUS.WAITING
            }
            else -> {
                DISPLAY_STATUS.UN_CONNECT
            }
        }
    }

    enum class DISPLAY_STATUS {
        UN_CONNECT, ADDED, WAITING, CONNECTED
    }
}