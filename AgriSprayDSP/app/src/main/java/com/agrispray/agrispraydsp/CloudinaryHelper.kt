package com.agrispray.dsp


import android.content.Context
import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback

object CloudinaryHelper {

    // ⚠️ Replace with your Cloudinary credentials
    private const val CLOUD_NAME = "dt5c5cesh"
    private const val API_KEY    = "933132438458444"
    private const val API_SECRET = "kgtev1M3nqLoBCXAdbtaJU_OaFM"

    // Profile photo uploads use an *unsigned* preset instead of the signed
    // config above — no api_key/api_secret needed client-side for this path.
    // Create this preset once in the Cloudinary dashboard: Settings → Upload
    // → Add upload preset → name it exactly this → Signing Mode: Unsigned.
    private const val PROFILE_UPLOAD_PRESET = "dsp_profile_photos"

    fun uploadProfilePhoto(
        context: Context,
        uri: Uri,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit,
        onProgress: (Int) -> Unit
    ) {
        init(context)

        MediaManager.get()
            .upload(uri)
            .unsigned(PROFILE_UPLOAD_PRESET)
            .option("folder", "agrispray/dsp_profiles")
            .option("resource_type", "image")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String) { onProgress(0) }

                override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                    onProgress(if (totalBytes > 0) (100 * bytes / totalBytes).toInt() else 0)
                }

                override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                    onSuccess(resultData["secure_url"] as? String ?: "")
                }

                override fun onError(requestId: String, error: ErrorInfo) {
                    onFailure(error.description ?: "Upload failed")
                }

                override fun onReschedule(requestId: String, error: ErrorInfo) {}
            })
            .dispatch(context)
    }

    fun init(context: Context) {
        val config = mapOf(
            "cloud_name" to CLOUD_NAME,
            "api_key"    to API_KEY,
            "api_secret" to API_SECRET
        )
        try {
            MediaManager.init(context, config)
        } catch (e: Exception) {
            // Already initialized
        }
    }

    fun uploadPhoto(
        context  : Context,
        uri      : Uri,
        folder   : String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit,
        onProgress: (Int) -> Unit
    ) {
        init(context)

        MediaManager.get()
            .upload(uri)
            .option("folder", "agrispray/$folder")
            .option("resource_type", "image")
            .callback(object : UploadCallback {

                override fun onStart(requestId: String) {
                    onProgress(0)
                }

                override fun onProgress(
                    requestId: String,
                    bytes: Long,
                    totalBytes: Long
                ) {
                    val progress = if (totalBytes > 0)
                        (100 * bytes / totalBytes).toInt()
                    else 0
                    onProgress(progress)
                }

                override fun onSuccess(
                    requestId: String,
                    resultData: Map<*, *>
                ) {
                    val url = resultData["secure_url"] as? String ?: ""
                    onSuccess(url)
                }

                override fun onError(
                    requestId: String,
                    error: ErrorInfo
                ) {
                    onFailure(error.description ?: "Upload failed")
                }

                override fun onReschedule(
                    requestId: String,
                    error: ErrorInfo
                ) {}
            })
            .dispatch(context)
    }
}