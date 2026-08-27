package com.agrispray.dsp

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.agrispray.dsp.databinding.ActivityBookingDetailDspBinding
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val REFRESH_INTERVAL_MS = 5000L

class BookingDetailActivityDSP : BaseActivity() {

    private lateinit var binding: ActivityBookingDetailDspBinding
    private lateinit var storage: FirebaseStorage
    private var bookingId = ""
    private var currentBooking: Booking? = null
    private var photoUri: Uri? = null
    private var photoFile: File? = null

    // Camera launcher
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // Show photo preview
            photoFile?.let { file ->
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                binding.ivPhotoPreview.setImageBitmap(bitmap)
                binding.ivPhotoPreview.visibility = View.VISIBLE
                binding.btnRemovePhoto.visibility = View.VISIBLE
            }
        }
    }

    // Camera permission launcher
    private val cameraPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) openCamera()
        else Toast.makeText(
            this,
            getString(R.string.camera_permission_needed), Toast.LENGTH_SHORT
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingDetailDspBinding.inflate(layoutInflater)
        setContentView(binding.root)

        storage = FirebaseStorage.getInstance()
        bookingId = intent.getStringExtra("bookingId") ?: ""

        binding.btnBack.setOnClickListener { finish() }

        loadBookingDetails()
        setupButtons()
    }

    // Polls while this screen is actually on-screen (RESUMED) so a status
    // change made elsewhere (e.g. the farmer cancelling) shows up without
    // leaving and coming back to this screen.
    private fun loadBookingDetails() {
        if (bookingId.isEmpty()) {
            Toast.makeText(this, getString(R.string.booking_id_missing), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    refreshBookingDetails()
                    delay(REFRESH_INTERVAL_MS)
                }
            }
        }
    }

    private suspend fun refreshBookingDetails() {
        try {
            val response = RetrofitClient.api.getBookingDetails(bookingId)
            if (response.isSuccessful) {
                val booking = response.body()
                if (booking != null) {
                    currentBooking = booking
                    displayBookingDetails()
                }
            } else {
                android.util.Log.e("BOOKING_DEBUG", "API Error: ${response.code()}")
            }
        } catch (e: Exception) {
            android.util.Log.e("BOOKING_DEBUG", "Error: ${e.message}")
        }
    }

    private fun displayBookingDetails() {
        val booking = currentBooking ?: return

        android.util.Log.d("BOOKING_DEBUG", "Displaying: ${booking.farmerName}, ${booking.getAcresDisplay()}")

        binding.tvFarmerName.text     = booking.farmerName ?: "N/A"
        binding.tvFarmerPhone.text    = booking.farmerPhone ?: "N/A"
        binding.tvFarmName.text       = booking.farmName ?: "N/A"
        binding.tvCropType.text       = "Crop: ${booking.cropType ?: "N/A"}"
        binding.tvAcres.text          = "${booking.getAcresDisplay()} acres"
        binding.tvChemical.text       = "Chemical: ${booking.chemical ?: "N/A"}"
        
        // Show Service Date (Farmer's chosen date)
        binding.tvDate.text           = "Spray Date: ${booking.bookingDate ?: booking.date ?: "N/A"}"
        
        binding.tvTime.text           = "Time Slot: ${booking.timeSlot ?: "N/A"}"
        binding.tvAmount.text         = "₹${"%.0f".format(booking.estimate ?: 0.0)}"

        // Show Order Received Time
        binding.tvLocationType.text = "Order Received: ${booking.createdAt ?: "--:--"}"
        
        // Display address
        val fAddress = booking.farmerAddress ?: ""
        var fullAddress = if (fAddress.isNotEmpty()) {
            fAddress
        } else {
            val addressParts = mutableListOf<String>()
            booking.village?.let { if (it.isNotEmpty()) addressParts.add(it) }
            booking.mandal?.let { if (it.isNotEmpty()) addressParts.add(it) }
            booking.district?.let { if (it.isNotEmpty()) addressParts.add(it) }
            booking.state?.let { if (it.isNotEmpty()) addressParts.add(it) }
            addressParts.joinToString(", ")
        }

        // Strip farmer name from the start
        val currentFarmerName = booking.farmerName ?: ""
        if (currentFarmerName.isNotEmpty() && fullAddress.startsWith(currentFarmerName, ignoreCase = true)) {
            fullAddress = fullAddress.substring(currentFarmerName.length)
                .trim()
                .removePrefix(",")
                .trim()
        }
        
        binding.tvFarmerAddress.text = if (fullAddress.isNotEmpty()) fullAddress else "N/A"

        // FIXED: Show both Location Type and Order Received Time separately
        binding.tvLocationType.text = (booking.locationType ?: "LIVE / MAP").ifEmpty { "LIVE / MAP" }
        binding.tvOrderReceivedTime.text = booking.createdAt ?: "--:--"

        binding.tvFarmCoordinates.text =
            String.format("%.4f, %.4f", booking.farmLatitude ?: 0.0, booking.farmLongitude ?: 0.0)

        // Navigate button
        binding.btnNavigateFarm.setOnClickListener {
            openMapNavigation(booking.farmLatitude ?: 0.0, booking.farmLongitude ?: 0.0)
        }

        // Status badge (kept for the underlying string; timeline below is the visible piece)
        val (statusText, statusColor) = getStatusStyle(booking.status ?: "REQUESTED")
        binding.tvStatus.text = statusText
        binding.tvStatus.setTextColor(android.graphics.Color.WHITE)
        binding.tvStatus.setBackgroundColor(android.graphics.Color.parseColor(statusColor))

        updateTimeline(booking.status ?: "REQUESTED")

        // Payment Status
        val (paymentText, paymentColor, paymentBg) =
            getPaymentStatusStyle(booking.paymentStatus ?: "PENDING")
        binding.tvPaymentStatus.text = paymentText
        binding.tvPaymentStatus.setTextColor(
            android.graphics.Color.parseColor(paymentColor))
        binding.tvPaymentStatus.setBackgroundColor(
            android.graphics.Color.parseColor(paymentBg))

        // Only cash payments need manual confirmation — online payments are
        // already verified server-side by the time this screen shows them.
        binding.btnReceivedCash.visibility =
            if (booking.paymentMethod == "Cash" && booking.paymentStatus != "PAID") {
                View.VISIBLE
            } else {
                View.GONE
            }

        updateButtonVisibility(booking.status ?: "REQUESTED")
    }

    private fun getStatusStyle(status: String): Pair<String, String> {
        return when (status) {
            "REQUESTED"   -> Pair("⏳ REQUESTED", "#1565C0")
            "CONFIRMED"   -> Pair("✅ CONFIRMED", "#2E7D32")
            "ON THE WAY"  -> Pair("🚗 ON THE WAY", "#6A1B9A")
            "IN PROGRESS" -> Pair("🚁 IN PROGRESS", "#E65100")
            "COMPLETED"   -> Pair("🎉 COMPLETED", "#1B5E20")
            "CANCELLED"   -> Pair("❌ CANCELLED", "#B71C1C")
            else          -> Pair(status, "#757575")
        }
    }

    private fun updateTimeline(status: String) {
        val dots = listOf(binding.stepDot1, binding.stepDot2, binding.stepDot3, binding.stepDot4, binding.stepDot5)
        val lines = listOf(binding.stepLine1, binding.stepLine2, binding.stepLine3, binding.stepLine4)

        if (status == "CANCELLED") {
            binding.layoutTimelineDots.visibility = View.GONE
            binding.layoutTimelineLabels.visibility = View.GONE
            binding.tvCancelledBanner.visibility = View.VISIBLE
            return
        }

        binding.layoutTimelineDots.visibility = View.VISIBLE
        binding.layoutTimelineLabels.visibility = View.VISIBLE
        binding.tvCancelledBanner.visibility = View.GONE

        val steps = listOf("REQUESTED", "CONFIRMED", "ON THE WAY", "IN PROGRESS", "COMPLETED")
        val currentIndex = steps.indexOf(status).let { if (it == -1) 0 else it }

        val doneColor = android.graphics.Color.parseColor("#2E7D32")
        val currentColor = android.graphics.Color.parseColor("#E65100")
        val pendingColor = android.graphics.Color.parseColor("#E0E0E0")

        dots.forEachIndexed { i, dot ->
            when {
                i < currentIndex -> {
                    dot.setBackgroundResource(R.drawable.bg_step_filled)
                    dot.background.setTint(doneColor)
                }
                i == currentIndex -> {
                    dot.setBackgroundResource(R.drawable.bg_step_filled)
                    dot.background.setTint(currentColor)
                }
                else -> {
                    dot.setBackgroundResource(R.drawable.bg_step_outline)
                }
            }
        }

        lines.forEachIndexed { i, line ->
            line.setBackgroundColor(if (i < currentIndex) doneColor else pendingColor)
        }
    }

    private fun getPaymentStatusStyle(
        paymentStatus: String
    ): Triple<String, String, String> {
        return when (paymentStatus) {
            "PAID" -> Triple(
                "💰 Payment Done",
                "#FFFFFF",
                "#2E7D32"
            )
            else   -> Triple(
                "⏳ Payment Pending",
                "#FFFFFF",
                "#E65100"
            )
        }
    }

    private fun updateButtonVisibility(status: String) {
        when (status) {
            "REQUESTED" -> {
                binding.btnAccept.visibility = View.VISIBLE
                binding.btnReject.visibility = View.VISIBLE
                binding.layoutUpdateStatus.visibility = View.GONE
            }

            "CONFIRMED" -> {
                binding.btnAccept.visibility = View.GONE
                binding.btnReject.visibility = View.GONE
                binding.layoutUpdateStatus.visibility = View.VISIBLE
                binding.btnOnTheWay.visibility = View.VISIBLE
                binding.btnStartSpraying.visibility = View.GONE
                binding.btnCompleted.visibility = View.GONE
            }

            "ON THE WAY" -> {
                binding.btnAccept.visibility = View.GONE
                binding.btnReject.visibility = View.GONE
                binding.layoutUpdateStatus.visibility = View.VISIBLE
                binding.btnOnTheWay.visibility = View.GONE
                binding.btnStartSpraying.visibility = View.VISIBLE
                binding.btnCompleted.visibility = View.GONE
            }

            "IN PROGRESS" -> {
                binding.btnAccept.visibility = View.GONE
                binding.btnReject.visibility = View.GONE
                binding.layoutUpdateStatus.visibility = View.VISIBLE
                binding.btnOnTheWay.visibility = View.GONE
                binding.btnStartSpraying.visibility = View.GONE
                binding.btnCompleted.visibility = View.VISIBLE
            }

            else -> {
                binding.btnAccept.visibility = View.GONE
                binding.btnReject.visibility = View.GONE
                binding.layoutUpdateStatus.visibility = View.GONE
            }
        }
    }

    private fun setupButtons() {

        // Call Farmer
        binding.btnCallFarmer.setOnClickListener {
            val phone = currentBooking?.farmerPhone ?: return@setOnClickListener
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            startActivity(intent)
        }

        // Message Farmer
        binding.btnMessageFarmer.setOnClickListener {
            val phone = currentBooking?.farmerPhone ?: return@setOnClickListener
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("sms:$phone")
                putExtra("sms_body", "Hi, this is your DSP operator. I'm ready to spray your farm. Please confirm the time.")
            }
            startActivity(intent)
        }

        // Received Cash
        binding.btnReceivedCash.setOnClickListener {
            confirmCashReceived()
        }

        // Take photo
        binding.btnTakePhoto.setOnClickListener {
            checkCameraPermission()
        }

        // Remove photo
        binding.btnRemovePhoto.setOnClickListener {
            photoUri = null
            photoFile = null
            binding.ivPhotoPreview.visibility = View.GONE
            binding.btnRemovePhoto.visibility = View.GONE
        }

        // Accept
        binding.btnAccept.setOnClickListener {
            updateStatus("CONFIRMED", null)
        }

        // Reject
        binding.btnReject.setOnClickListener {
            updateStatus("CANCELLED", null)
        }

        // On the way — with optional photo
        binding.btnOnTheWay.setOnClickListener {
            if (photoFile != null) {
                uploadPhotoAndUpdateStatus("ON THE WAY")
            } else {
                updateStatus("ON THE WAY", null)
            }
        }

        // Start spraying — with optional photo
        binding.btnStartSpraying.setOnClickListener {
            if (photoFile != null) {
                uploadPhotoAndUpdateStatus("IN PROGRESS")
            } else {
                updateStatus("IN PROGRESS", null)
            }
        }

        // Completed — with optional photo
        binding.btnCompleted.setOnClickListener {
            if (photoFile != null) {
                uploadPhotoAndUpdateStatus("COMPLETED")
            } else {
                updateStatus("COMPLETED", null)
            }
        }
    }

    // ── Camera ────────────────────────────────────────────────

    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> openCamera()

            else -> cameraPermLauncher.launch(
                android.Manifest.permission.CAMERA
            )
        }
    }

    private fun openCamera() {
        val timeStamp = SimpleDateFormat(
            "yyyyMMdd_HHmmss", Locale.getDefault()
        ).format(Date())

        photoFile = File.createTempFile(
            "PHOTO_${timeStamp}_",
            ".jpg",
            cacheDir
        )

        photoUri = FileProvider.getUriForFile(
            this,
            "com.agrispray.dsp.fileprovider",
            photoFile!!
        )

        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
        cameraLauncher.launch(cameraIntent)
    }

    // ── Upload Photo + Update Status ──────────────────────────
    private fun uploadPhotoAndUpdateStatus(newStatus: String) {
        val uri = photoUri

        if (uri == null) {
            updateStatus(newStatus, null)
            return
        }

        binding.layoutUploadProgress.visibility = View.VISIBLE
        binding.tvUploadProgress.text = "Uploading photo..."
        setButtonsEnabled(false)

        CloudinaryHelper.uploadPhoto(
            context = this,
            uri = uri,
            folder = "bookings/$bookingId",
            onProgress = { progress ->
                runOnUiThread {
                    binding.tvUploadProgress.text =
                        getString(R.string.uploading_progress, progress)
                }
            },
            onSuccess = { photoUrl ->
                runOnUiThread {
                    binding.layoutUploadProgress.visibility = View.GONE
                    setButtonsEnabled(true)
                    Toast.makeText(
                        this,
                        getString(R.string.photo_uploaded_msg),
                        Toast.LENGTH_SHORT
                    ).show()
                    updateStatus(newStatus, photoUrl)
                }
            },
            onFailure = { error ->

                runOnUiThread {
                    binding.layoutUploadProgress.visibility = View.GONE
                    setButtonsEnabled(true)
                    Toast.makeText(
                        this,
                        getString(R.string.upload_failed_msg, error),
                        Toast.LENGTH_SHORT
                    ).show()
                    // Still update status without photo
                    updateStatus(newStatus, null)
                }
            }
        )
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.btnOnTheWay.isEnabled = enabled
        binding.btnStartSpraying.isEnabled = enabled
        binding.btnCompleted.isEnabled = enabled
        binding.btnTakePhoto.isEnabled = enabled
    }

    // ── Update Firestore Status ───────────────────────────────

    private fun updateStatus(newStatus: String, photoUrl: String?) {
        android.util.Log.d("FCM_DEBUG", "updateStatus called: $newStatus")

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.updateBookingStatus(bookingId, newStatus)
                if (response.isSuccessful) {
                    android.util.Log.d("FCM_DEBUG", "Status updated in Postgres ✅")
                    Toast.makeText(this@BookingDetailActivityDSP, getString(R.string.status_updated_msg, newStatus), Toast.LENGTH_SHORT).show()
                    binding.tvStatus.text = getString(R.string.status_prefix, newStatus)
                    updateButtonVisibility(newStatus)
                    updateTimeline(newStatus)
                    sendNotificationToFarmer(newStatus)
                } else {
                    val serverMessage = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    android.util.Log.e("FCM_DEBUG", "Update rejected: ${response.code()} $serverMessage")
                    Toast.makeText(this@BookingDetailActivityDSP,
                        serverMessage ?: getString(R.string.could_not_update_status), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                android.util.Log.e("FCM_DEBUG", "Update failed: ${e.message}")
                Toast.makeText(this@BookingDetailActivityDSP,
                    getString(R.string.error_prefix, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    // ── Cash Payment Confirmation ─────────────────────────────

    private fun confirmCashReceived() {
        binding.btnReceivedCash.isEnabled = false

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.confirmCashPayment(bookingId)
                if (response.isSuccessful) {
                    binding.btnReceivedCash.visibility = View.GONE
                    val (paymentText, paymentColor, paymentBg) = getPaymentStatusStyle("PAID")
                    binding.tvPaymentStatus.text = paymentText
                    binding.tvPaymentStatus.setTextColor(android.graphics.Color.parseColor(paymentColor))
                    binding.tvPaymentStatus.setBackgroundColor(android.graphics.Color.parseColor(paymentBg))

                    Toast.makeText(this@BookingDetailActivityDSP, getString(R.string.cash_payment_confirmed_msg), Toast.LENGTH_SHORT).show()
                    sendNotificationToFarmer("CASH_RECEIVED")
                } else {
                    binding.btnReceivedCash.isEnabled = true
                    val serverMessage = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    Toast.makeText(this@BookingDetailActivityDSP,
                        serverMessage ?: getString(R.string.could_not_confirm_payment), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                binding.btnReceivedCash.isEnabled = true
                Toast.makeText(this@BookingDetailActivityDSP, getString(R.string.error_prefix, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun sendNotificationToFarmer(newStatus: String) {
        val booking = currentBooking ?: return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getUserProfile(booking.farmerId ?: "")
                if (response.isSuccessful) {
                    val user = response.body()
                    val fcmToken = user?.fcmToken ?: ""
                    if (fcmToken.isNotEmpty()) {
                        sendFcmToFarmer(fcmToken, newStatus, booking.dspName ?: "")
                    } else {
                        findFarmerByPhone(booking.farmerPhone ?: "", newStatus, booking.dspName ?: "")
                    }
                } else {
                    findFarmerByPhone(booking.farmerPhone ?: "", newStatus, booking.dspName ?: "")
                }
            } catch (e: Exception) {
                findFarmerByPhone(booking.farmerPhone ?: "", newStatus, booking.dspName ?: "")
            }
        }
    }

    private fun findFarmerByPhone(phone: String, status: String, dspName: String) {
        if (phone.isEmpty()) return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getUserProfileByPhone(phone)
                if (response.isSuccessful) {
                    val user = response.body()
                    val token = user?.fcmToken ?: ""
                    if (token.isNotEmpty()) {
                        sendFcmToFarmer(token, status, dspName)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("FCM_DEBUG", "Search failed: ${e.message}")
            }
        }
    }

    private fun sendFcmToFarmer(
        token: String,
        status: String,
        dspName: String
    ) {
        val (title, body) = FcmHelper.getStatusNotification(
            status = status,
            dspName = dspName
        )

        android.util.Log.d(
            "FCM_DEBUG",
            "✅ Sending FCM → $title"
        )

        FcmHelper.sendNotification(
            toToken = token,
            title = title,
            body = body,
            bookingId = bookingId,
            type = "STATUS_UPDATE"
        )
    }

    private fun openMapNavigation(lat: Double, lng: Double) {
        if (lat != 0.0 && lng != 0.0) {
            // Google Maps Directions API to show route from current location to destination
            // This shows path, directions, distance, and estimated time automatically
            val mapUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
            val mapIntent = Intent(Intent.ACTION_VIEW, mapUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                // Fallback: Open in web browser if app is not available
                startActivity(Intent(Intent.ACTION_VIEW, mapUri))
            }
        } else {
            Toast.makeText(this,
                getString(R.string.location_not_available),
                Toast.LENGTH_SHORT).show()
        }
    }
}
