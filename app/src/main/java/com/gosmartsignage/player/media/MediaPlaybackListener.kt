package com.gosmartsignage.player.media

import com.gosmartsignage.player.data.model.Media

/**
 * Media Playback Listener - Callback cho các events trong playback
 */
interface MediaPlaybackListener {
    
    /**
     * Khi media bắt đầu play
     */
    fun onMediaStarted(media: Media) {}
    
    /**
     * Khi media kết thúc
     */
    fun onMediaCompleted(media: Media) {}
    
    /**
     * Khi có lỗi xảy ra
     */
    fun onMediaError(media: Media, error: Throwable) {}
    
    /**
     * Khi media được preload thành công
     */
    fun onMediaPreloaded(media: Media) {}
    
    /**
     * Khi preload thất bại
     */
    fun onPreloadFailed(media: Media, error: Throwable) {}
    
    /**
     * Khi transition bắt đầu
     */
    fun onTransitionStarted(fromMedia: Media, toMedia: Media) {}
    
    /**
     * Khi transition hoàn thành
     */
    fun onTransitionCompleted(fromMedia: Media, toMedia: Media) {}
}

/**
 * Default implementation - không làm gì cả
 */
object EmptyMediaPlaybackListener : MediaPlaybackListener

