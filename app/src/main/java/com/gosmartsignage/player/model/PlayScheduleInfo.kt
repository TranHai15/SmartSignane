package com.gosmartsignage.player.model

import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.data.model.Schedule

class PlayScheduleInfo(private var scheduleInfo: Schedule) {

    private var indexOfMedia = -1

    fun hasNextMedia(): Boolean {
        return indexOfMedia < (scheduleInfo.listMedia?.size ?: 0) - 1
    }

    fun nextMedia(): Media? {
        return if (hasNextMedia()) {
            scheduleInfo.listMedia?.getOrNull(++indexOfMedia)
        } else {
            null
        }
    }

    fun getAllMedia(): List<Media> {
        return scheduleInfo.listMedia ?: mutableListOf()
    }

    fun resetPlay(){
        indexOfMedia = -1
    }
}