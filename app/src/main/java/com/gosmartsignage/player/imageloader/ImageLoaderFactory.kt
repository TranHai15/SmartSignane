package com.gosmartsignage.player.imageloader

internal object ImageLoaderFactory {

    /**
     * Glide Image Loader (CŨ - sẽ deprecated)
     * @deprecated Sử dụng coil() thay thế
     */
    @Deprecated("Sử dụng coil() thay thế", ReplaceWith("coil()"))
    fun glide(): IImageLoader {
        return GlideImageLoader
    }

    /**
     * Coil Image Loader (MỚI - Kotlin-first, nhẹ hơn)
     */
    fun coil(): IImageLoader {
        return CoilImageLoader
    }

    /**
     * Default: Coil (mới)
     */
    fun default(): IImageLoader {
        return coil()
    }

}