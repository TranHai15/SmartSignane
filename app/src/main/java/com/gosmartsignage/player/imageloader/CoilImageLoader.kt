package com.gosmartsignage.player.imageloader

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Base64
import android.view.View
import android.widget.ImageView
import androidx.fragment.app.Fragment
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import coil.transform.CircleCropTransformation
import coil.transform.RoundedCornersTransformation
import java.io.File

/**
 * Coil Image Loader - Thay thế Glide
 * Kotlin-first, nhẹ hơn và async tốt hơn Glide
 */
internal object CoilImageLoader : IImageLoader {

    private val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(com.gosmartsignage.player.MainApplication.getApplicationContext())
            .components {
                add(GifDecoder.Factory())
            }
            .memoryCache {
                coil.memory.MemoryCache.Builder(com.gosmartsignage.player.MainApplication.getApplicationContext())
                    .maxSizePercent(0.25) // 25% RAM
                    .build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(
                        com.gosmartsignage.player.MainApplication.getApplicationContext()
                            .cacheDir.resolve("image_cache")
                    )
                    .maxSizeBytes(512 * 1024 * 1024) // 512MB
                    .build()
            }
            .build()
    }

    override fun loadImage(
        activity: Activity?,
        url: String?,
        view: ImageView?,
        ignoreCache: Boolean
    ) {
        if (activity == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(activity)
            .data(url)
            .target(view)
            .crossfade(true)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImage(activity: Activity, uri: Uri, view: ImageView, ignoreCache: Boolean) {
        val request = ImageRequest.Builder(activity)
            .data(uri)
            .target(view)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImage(
        fragment: Fragment?,
        url: String?,
        view: ImageView?,
        ignoreCache: Boolean
    ) {
        if (fragment == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(fragment.requireContext())
            .data(url)
            .target(view)
            .crossfade(true)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        errorDrawable: Drawable?,
        ignoreCache: Boolean
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .crossfade(true)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImage(
        withView: View?,
        drawable: Drawable?,
        view: ImageView?,
        errorDrawable: Drawable?,
        ignoreCache: Boolean
    ) {
        if (withView == null || view == null || drawable == null) return

        val request = ImageRequest.Builder(withView.context)
            .data(drawable)
            .target(view)
            .error(errorDrawable)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        errorDrawable: Drawable?,
        ignoreCache: Boolean,
        onError: () -> Unit,
        onComplete: () -> Unit
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(
                onStart = { _ -> },
                onError = { _ -> onError() },
                onSuccess = { _ -> onComplete() }
            )
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImage(
        withView: View?,
        uri: Uri?,
        view: ImageView?,
        errorDrawable: Drawable?,
        ignoreCache: Boolean,
        onError: () -> Unit,
        onComplete: () -> Unit
    ) {
        if (withView == null || view == null || uri == null) return

        val request = ImageRequest.Builder(withView.context)
            .data(uri)
            .target(
                onStart = { _ -> },
                onError = { _ -> onError() },
                onSuccess = { _ -> onComplete() }
            )
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImageBase64(
        fragment: Fragment?,
        base64: String?,
        view: ImageView?,
        ignoreCache: Boolean
    ) {
        if (fragment == null || view == null || base64.isNullOrBlank()) return

        val imageByteArray: ByteArray = Base64.decode(base64, Base64.DEFAULT)
        val request = ImageRequest.Builder(fragment.requireContext())
            .data(imageByteArray)
            .target(view)
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadRoundCornerImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        corner: Int
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .transformations(RoundedCornersTransformation(corner.toFloat()))
            .scale(Scale.FIT)
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadRoundCornerImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        corner: Int,
        cornerType: IImageLoader.CornerType?
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        // Coil không hỗ trợ cornerType phức tạp như Glide
        // Chỉ hỗ trợ RoundedCornersTransformation đơn giản
        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .transformations(RoundedCornersTransformation(corner.toFloat()))
            .scale(Scale.FIT)
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadRoundCornerImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        corner: Int,
        cornerType: IImageLoader.CornerType?,
        isCache: Boolean
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .transformations(RoundedCornersTransformation(corner.toFloat()))
            .scale(Scale.FIT)
            .memoryCachePolicy(
                if (isCache) coil.request.CachePolicy.ENABLED
                else coil.request.CachePolicy.DISABLED
            )
            .diskCachePolicy(
                if (isCache) coil.request.CachePolicy.ENABLED
                else coil.request.CachePolicy.DISABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadRoundCornerImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        corner: Int,
        cornerType: IImageLoader.CornerType?,
        errorDrawable: Drawable?
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .transformations(RoundedCornersTransformation(corner.toFloat()))
            .scale(Scale.FIT)
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadRoundCornerImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        corner: Int,
        cornerType: IImageLoader.CornerType?,
        errorDrawable: Drawable?,
        onError: () -> Unit,
        onComplete: () -> Unit
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(
                onStart = { _ -> },
                onError = { _ -> onError() },
                onSuccess = { _ -> onComplete() }
            )
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .transformations(RoundedCornersTransformation(corner.toFloat()))
            .scale(Scale.FIT)
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadCircleImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        ignoreCache: Boolean
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .transformations(CircleCropTransformation())
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadCircleImage(withView: View?, file: File?, view: ImageView?) {
        if (withView == null || view == null || file == null) return

        val request = ImageRequest.Builder(withView.context)
            .data(file)
            .target(view)
            .transformations(CircleCropTransformation())
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadCircleImage(withView: View?, bitmap: Bitmap?, view: ImageView?) {
        if (withView == null || view == null || bitmap == null) return

        val request = ImageRequest.Builder(withView.context)
            .data(bitmap)
            .target(view)
            .transformations(CircleCropTransformation())
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadCircleImage(
        withView: View?,
        url: String?,
        view: ImageView?,
        errorDrawable: Drawable?,
        ignoreCache: Boolean
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .transformations(CircleCropTransformation())
            .memoryCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .diskCachePolicy(
                if (ignoreCache) coil.request.CachePolicy.DISABLED
                else coil.request.CachePolicy.ENABLED
            )
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadCircleImage(
        withView: View?,
        resourceDrawable: Drawable?,
        view: ImageView?
    ) {
        if (withView == null || view == null || resourceDrawable == null) return

        val request = ImageRequest.Builder(withView.context)
            .data(resourceDrawable)
            .target(view)
            .transformations(CircleCropTransformation())
            .build()

        imageLoader.enqueue(request)
    }

    override fun loadImageNoCache(
        withView: View?,
        url: String?,
        view: ImageView?,
        errorDrawable: Drawable?
    ) {
        if (withView == null || view == null || url.isNullOrBlank()) return

        val request = ImageRequest.Builder(withView.context)
            .data(url)
            .target(view)
            .error(errorDrawable)
            .placeholder(errorDrawable)
            .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
            .diskCachePolicy(coil.request.CachePolicy.DISABLED)
            .build()

        imageLoader.enqueue(request)
    }

    /**
     * Preload image vào cache (dùng cho Double View Pattern)
     */
    suspend fun preloadImage(url: String): ImageRequest {
        val context = com.gosmartsignage.player.MainApplication.getApplicationContext()
        val request = ImageRequest.Builder(context)
            .data(url)
            .build()
        
        imageLoader.execute(request)
        return request
    }
}

