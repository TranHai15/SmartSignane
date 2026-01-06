package com.gosmartsignage.player.media

import android.view.ViewGroup
import com.gosmartsignage.player.data.model.Media

/**
 * Media Renderer Interface - Abstract hóa việc render các loại media
 */
interface MediaRenderer {
    /**
     * Render media vào container
     * @param container ViewGroup để chứa media
     * @param media Media object cần render
     */
    fun render(container: ViewGroup, media: Media)
    
    /**
     * Preload media (background) - dùng cho Double View Pattern
     * @param media Media object cần preload
     * @return true nếu preload thành công
     */
    suspend fun preload(media: Media): Boolean
    
    /**
     * Release resources khi không cần dùng nữa
     */
    fun release()
    
    /**
     * Pause media (nếu đang play)
     */
    fun pause()
    
    /**
     * Resume media (nếu đã pause)
     */
    fun resume()

    /**
     * Set volume (0.0f - 1.0f)
     * Dùng cho audio crossfade
     */
    fun setVolume(volume: Float)
}

