package com.lagradost.quicknovel.util

import android.util.Log
import coil3.EventListener
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.util.DebugLogger
import com.lagradost.nicehttp.ignoreAllSSLErrors
import com.lagradost.quicknovel.BuildConfig
import com.lagradost.quicknovel.network.CloudflareKiller
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okio.Path.Companion.toOkioPath

// Taken from cs3

/**
 * Options for dynamic interceptor behavior per-request
 */

class DynamicInterceptor : Interceptor {
    private val cloudflareKiller by lazy { CloudflareKiller() }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        val useCloudflare = request.header(CommonHeaders.useCloudflareKillerHeader) == "true"
        val useIgnore500 = request.header(CommonHeaders.useIgnore500Header.first) == "true"

        val response = if (useCloudflare) {
            cloudflareKiller.intercept(chain)
        } else {
            chain.proceed(request.newBuilder()
                .removeHeader(CommonHeaders.useCloudflareKillerHeader)
                .removeHeader(CommonHeaders.useIgnore500Header.first)
                .build())
        }
        return if (useIgnore500 && response.code == 500) {
            response.newBuilder()
                .code(200)
                .message("Forced OK from 500")
                .build()
        } else {
            response
        }
    }
}


object ImageLoader {
    private const val TAG = "CoilImgLoader"

    internal fun buildImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .crossfade(200)
        .allowHardware(false) // SDK_INT >= 28, cant use hardware bitmaps for Palette Builder
        .diskCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .memoryCache {
            MemoryCache.Builder().maxSizePercent(context, 0.1) // Use 10 % of the app's available memory for caching
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("qn_image_cache").toOkioPath())
                .maxSizeBytes(512L * 1024 * 1024) // 512 MB
                .maxSizePercent(0.04) // Use 4 % of the device's storage space for disk caching
                .build()
        }
        /** Pass interceptors with care, unnecessary passing tokens to servers
        or image hosting services causes unauthorized exceptions **/
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = {
                OkHttpClient()
                    .newBuilder()
                    .ignoreAllSSLErrors()
                    .addInterceptor(DynamicInterceptor())
                    .build()
            }))
        }
        .also {
            it.setupCoilLogger()
            Log.d(TAG, "buildImageLoader: Setting COIL Image Loader.")
        }
        .build()

    /** Use DebugLogger on debug builds which won't slow down release builds & use EventListener for
    Errors on release builds. **/
    internal fun ImageLoader.Builder.setupCoilLogger() {
        if (BuildConfig.DEBUG) {
            logger(DebugLogger())
            Log.d(TAG, "setupCoilLogger: Activated DEBUG_LOGGER FOR COIL")
        } else {
            eventListener(object : EventListener() {
                override fun onError(request: ImageRequest, result: ErrorResult) {
                    super.onError(request, result)
                    Log.e(TAG, "Error loading image: ${result.throwable}")
                }
            })
            Log.d(TAG, "setupCoilLogger: Activated EVENT_LISTENER FOR COIL")
        }
    }
}
