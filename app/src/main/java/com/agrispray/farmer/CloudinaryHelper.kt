package com.agrispray.farmer

import android.content.Context
import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback

object CloudinaryHelper {

    // Same Cloudinary account as the DSP app, but this upload uses an
    // *unsigned* preset — only cloud_name + preset are needed client-side,
    // no api_key/api_secret. Create this preset once in the Cloudinary
    // dashboard: Settings → Upload → Add upload preset → Signing Mode: Unsigned.
    private const val CLOUD_NAME = "dt5c5cesh"
    private const val UPLOAD_PRESET = "farmer_profile_photos"

    fun init(context: Context) {
        val config = mapOf("cloud_name" to CLOUD_NAME)
        try {
            MediaManager.init(context, config)
        } catch (e: Exception) {
            // Already initialized
        }
    }

    fun uploadPhoto(
        context: Context,
        uri: Uri,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit,
        onProgress: (Int) -> Unit
    ) {
        init(context)

        MediaManager.get()
            .upload(uri)
            .unsigned(UPLOAD_PRESET)
            .option("folder", "agrispray/farmer_profiles")
            .option("resource_type", "image")
            .callback(object : UploadCallback {

                override fun onStart(requestId: String) {
                    onProgress(0)
                }

                override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                    val progress = if (totalBytes > 0) (100 * bytes / totalBytes).toInt() else 0
                    onProgress(progress)
                }

                override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                    val url = resultData["secure_url"] as? String ?: ""
                    onSuccess(url)
                }

                override fun onError(requestId: String, error: ErrorInfo) {
                    onFailure(error.description ?: "Upload failed")
                }

                override fun onReschedule(requestId: String, error: ErrorInfo) {}
            })
            .dispatch(context)
    }
}
