package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.agrispray.farmer.databinding.ActivityPaymentBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import org.json.JSONObject

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.UUID

class PaymentActivity : BaseActivity(), PaymentResultWithDataListener {

    private lateinit var binding: ActivityPaymentBinding
    private lateinit var auth: FirebaseAuth

    private var bookingId   = ""
    private var dspName     = ""
    private var amount      = 0.0
    private var cropType    = ""
    private var acres       = ""
    private var farmerName  = ""
    private var farmerPhone = ""
    private var village     = ""
    private var district    = ""
    private var state       = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        bookingId = intent.getStringExtra("bookingId")  ?: ""
        dspName   = intent.getStringExtra("dspName")    ?: ""
        amount    = intent.getDoubleExtra("estimate",    0.0)
        cropType  = intent.getStringExtra("crop")       ?: ""
        
        // Correctly get acres as double and convert to string
        val acresVal = intent.getDoubleExtra("acres", 0.0)
        acres = if (acresVal > 0) acresVal.toString() else ""

        binding.btnBack.setOnClickListener { finish() }

        // Preload Razorpay SDK
        Checkout.preload(applicationContext)

        if (amount <= 0 && bookingId.isNotEmpty()) {
            loadBookingAndSetupUI()
        } else {
            loadFarmerAndSetupUI()
        }
    }

    private fun loadBookingAndSetupUI() {
        binding.progressPayment.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getBookingDetails(bookingId)
                if (response.isSuccessful) {
                    val booking = response.body()
                    if (booking != null) {
                        dspName = booking.dspName ?: ""
                        amount = booking.estimate ?: 0.0
                        cropType = booking.cropType ?: ""
                        acres = (booking.acres ?: 0.0).toString()
                    }
                }
                loadFarmerAndSetupUI()
            } catch (e: Exception) {
                loadFarmerAndSetupUI()
            }
        }
    }

    private fun loadFarmerAndSetupUI() {
        val uid = auth.currentUser?.uid ?: run {
            setupUI()
            return
        }

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getProfile(uid)
                if (response.isSuccessful) {
                    val user = response.body()
                    farmerName = user?.name ?: ""
                    farmerPhone = user?.phone ?: ""
                    village = user?.village ?: ""
                    district = user?.district ?: ""
                    state = user?.state ?: ""
                }
                setupUI()
            } catch (e: Exception) {
                setupUI()
            }
        }
    }

    private fun setupUI() {
        binding.progressPayment.visibility = View.GONE

        binding.tvDspName.text   = "Paying to: $dspName"
        binding.tvAmount.text    = "₹${"%.0f".format(amount)}"
        binding.tvCropAcres.text =
            if (cropType.isNotEmpty() && acres.isNotEmpty())
                "$cropType • $acres acres"
            else ""

        binding.btnPayUpi.setOnClickListener {
            openRazorpay("upi")
        }

        binding.btnPayCard.setOnClickListener {
            openRazorpay("card")
        }

        binding.btnPayWallet.setOnClickListener {
            openRazorpay("wallet")
        }

        binding.btnPayCash.setOnClickListener {
            confirmCashPayment()
        }
    }

    // ── Razorpay ──────────────────────────────────────────────

    private var pendingRazorpayOrderId = ""

    private fun openRazorpay(method: String) {
        if (amount <= 0) {
            Toast.makeText(this,
                "Invalid amount", Toast.LENGTH_SHORT).show()
            return
        }
        if (bookingId.isEmpty()) {
            Toast.makeText(this,
                "Missing booking reference", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressPayment.visibility = View.VISIBLE

        // Ask the server to create the Razorpay order. The server holds the
        // key secret and decides the real amount — the app never sets the
        // amount or key directly, so a tampered client can't change what
        // actually gets charged or fake a "success".
        lifecycleScope.launch {
            try {
                val orderResponse = RetrofitClient.api.createOrder(
                    CreateOrderRequest(bookingId = bookingId, amount = amount)
                )

                if (!orderResponse.isSuccessful || orderResponse.body() == null) {
                    binding.progressPayment.visibility = View.GONE
                    val serverMessage = orderResponse.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    Toast.makeText(this@PaymentActivity,
                        serverMessage ?: "Could not start payment. Try again.", Toast.LENGTH_LONG).show()
                    return@launch
                }

                val order = orderResponse.body()!!
                pendingRazorpayOrderId = order.orderId
                launchCheckout(order, method)

            } catch (e: Exception) {
                binding.progressPayment.visibility = View.GONE
                Toast.makeText(this@PaymentActivity,
                    "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun launchCheckout(order: CreateOrderResponse, method: String) {
        try {
            val checkout = Checkout()
            checkout.setKeyID(order.keyId)

            val options = JSONObject()

            options.put("name",     "Superbee Aeronautics")
            options.put("currency", order.currency)
            options.put("amount",   order.amount)
            options.put("order_id", order.orderId)
            options.put("description", "Drone Spray Service")

            val prefill = JSONObject()
            if (farmerPhone.isNotEmpty()) {
                prefill.put("contact", farmerPhone)
            }
            if (farmerName.isNotEmpty()) {
                prefill.put("name", farmerName)
            }
            prefill.put("email", "farmer@agrispray.com")
            options.put("prefill", prefill)

            val theme = JSONObject()
            theme.put("color", "#FFC107")
            options.put("theme", theme)

            if (method == "upi" || method == "card" || method == "wallet") {
                options.put("method", method)
            }

            checkout.open(this, options)

        } catch (e: Exception) {
            binding.progressPayment.visibility = View.GONE
            Toast.makeText(this,
                "Error: ${e.message}",
                Toast.LENGTH_LONG).show()
        }
    }

    // ── Razorpay Success ──────────────────────────────────────
    // paymentData carries razorpay_order_id + razorpay_signature, which the
    // server needs to verify the payment actually happened before we trust it.

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val orderId   = paymentData?.orderId ?: pendingRazorpayOrderId
        val signature = paymentData?.signature ?: ""
        val paymentId = razorpayPaymentId ?: paymentData?.paymentId ?: ""

        if (paymentId.isEmpty() || orderId.isEmpty() || signature.isEmpty()) {
            binding.progressPayment.visibility = View.GONE
            Toast.makeText(this,
                "Payment could not be verified. If money was deducted, contact support with your payment ID.",
                Toast.LENGTH_LONG).show()
            return
        }

        verifyPaymentOnServer(orderId, paymentId, signature)
    }

    private fun verifyPaymentOnServer(orderId: String, paymentId: String, signature: String) {
        val uid = auth.currentUser?.uid ?: return

        lifecycleScope.launch {
            try {
                val request = VerifyPaymentRequest(
                    bookingId = bookingId,
                    farmerId = uid,
                    dspName = dspName,
                    amount = amount,
                    cropType = cropType,
                    acres = acres,
                    farmerName = farmerName,
                    farmerPhone = farmerPhone,
                    village = village,
                    district = district,
                    state = state,
                    razorpayOrderId = orderId,
                    razorpayPaymentId = paymentId,
                    razorpaySignature = signature
                )

                val response = RetrofitClient.api.verifyPayment(request)
                binding.progressPayment.visibility = View.GONE

                if (response.isSuccessful) {
                    Toast.makeText(this@PaymentActivity, "✅ Payment successful!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this@PaymentActivity, HomeActivity::class.java)
                    startActivity(intent)
                    finishAffinity()
                } else {
                    Toast.makeText(this@PaymentActivity,
                        "Payment verification failed. If money was deducted, contact support with payment ID: $paymentId",
                        Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                binding.progressPayment.visibility = View.GONE
                Toast.makeText(this@PaymentActivity,
                    "Could not confirm payment: ${e.message}. If money was deducted, contact support with payment ID: $paymentId",
                    Toast.LENGTH_LONG).show()
            }
        }
    }

    // ── Razorpay Failure ──────────────────────────────────────

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        binding.progressPayment.visibility = View.GONE

        val msg = when (code) {
            Checkout.NETWORK_ERROR  -> "Network error. Check internet."
            Checkout.INVALID_OPTIONS -> "Invalid payment options."
            else                    -> "Payment cancelled or failed."
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    // ── Cash Payment ──────────────────────────────────────────

    private fun confirmCashPayment() {
        android.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.cash_payment_title))
            .setMessage(
                getString(R.string.cash_payment_confirm_msg, "%.0f".format(amount), dspName)
            )
            .setPositiveButton(getString(R.string.confirm_action)) { _, _ ->
                savePaymentAndMarkComplete(
                    paymentMethod = "Cash",
                    status        = "CASH_PENDING",
                    razorpayId    = ""
                )
            }
            .setNegativeButton(getString(R.string.cancel_action), null)
            .show()
    }

    // ── Save to Firestore ─────────────────────────────────────

    private fun savePaymentAndMarkComplete(
        paymentMethod: String,
        status: String,
        razorpayId: String
    ) {
        val uid = auth.currentUser?.uid ?: return

        binding.progressPayment.visibility = View.VISIBLE

        val payment = Payment(
            paymentId = UUID.randomUUID().toString(),
            bookingId = bookingId,
            farmerId = uid,
            dspName = dspName,
            amount = amount,
            method = paymentMethod,
            status = status,
            razorpayId = razorpayId,
            cropType = cropType,
            acres = acres,
            farmerName = farmerName,
            farmerPhone = farmerPhone,
            village = village,
            district = district,
            state = state,
            createdAt = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.savePayment(payment)
                binding.progressPayment.visibility = View.GONE

                if (response.isSuccessful) {
                    android.util.Log.d("PAYMENT", "Payment saved in Postgres")
                    // Cash isn't actually confirmed until the DSP taps "Received Cash"
                    // on their end — don't tell the farmer it succeeded yet.
                    Toast.makeText(this@PaymentActivity,
                        "⏳ Recorded. Waiting for the operator to confirm your cash payment.",
                        Toast.LENGTH_LONG).show()

                    // Go to Home and Clear Task
                    val intent = Intent(this@PaymentActivity, HomeActivity::class.java)
                    startActivity(intent)
                    finishAffinity()
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                binding.progressPayment.visibility = View.GONE
                Toast.makeText(this@PaymentActivity, getString(R.string.error_saving_payment, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }
}