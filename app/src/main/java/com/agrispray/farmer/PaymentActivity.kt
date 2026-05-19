package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.agrispray.farmer.databinding.ActivityPaymentBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject

class PaymentActivity : BaseActivity(), PaymentResultListener {

    private lateinit var binding: ActivityPaymentBinding
    private lateinit var db: FirebaseFirestore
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

    // ⚠️ Replace with your Razorpay TEST key
    private val RAZORPAY_KEY = "rzp_test_Smr6msCHsFitBF"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        bookingId = intent.getStringExtra("bookingId")  ?: ""
        dspName   = intent.getStringExtra("dspName")    ?: ""
        amount    = intent.getDoubleExtra("estimate",    0.0)
        cropType  = intent.getStringExtra("crop")       ?: ""
        acres     = intent.getStringExtra("acres")      ?: ""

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
        db.collection("bookings").document(bookingId).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    dspName  = doc.getString("dspName")   ?: ""
                    amount   = doc.getDouble("estimate")  ?: 0.0
                    cropType = doc.getString("cropType")  ?: ""
                    acres    = doc.getString("acres")     ?: ""
                }
                loadFarmerAndSetupUI()
            }
            .addOnFailureListener {
                loadFarmerAndSetupUI()
            }
    }

    private fun loadFarmerAndSetupUI() {
        val uid = auth.currentUser?.uid ?: run {
            setupUI()
            return
        }

        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                farmerName  = doc?.getString("name")     ?: ""
                farmerPhone = doc?.getString("phone")    ?: ""
                village     = doc?.getString("village")  ?: ""
                district    = doc?.getString("district") ?: ""
                state       = doc?.getString("state")    ?: ""
                setupUI()
            }
            .addOnFailureListener {
                setupUI()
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

    private fun openRazorpay(method: String) {
        if (amount <= 0) {
            Toast.makeText(this,
                "Invalid amount", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressPayment.visibility = View.VISIBLE

        try {
            val checkout = Checkout()
            checkout.setKeyID("rzp_test_Smr6msCHsFitBF")

            val options = JSONObject()

            // Required fields
            options.put("name",     "Superbee Aeronautics")
            options.put("currency", "INR")

            // Amount MUST be in paise (multiply by 100)
            // Minimum amount = 100 paise = ₹1
            val amountInPaise = (amount * 100).toInt()
            options.put("amount", amountInPaise)

            // Description
            options.put("description",
                "Drone Spray Service")

            // Prefill — only add if not empty
            val prefill = JSONObject()
            if (farmerPhone.isNotEmpty()) {
                prefill.put("contact", farmerPhone)
            }
            if (farmerName.isNotEmpty()) {
                prefill.put("name", farmerName)
            }
            // Email is optional but Razorpay sometimes needs it
            prefill.put("email", "farmer@agrispray.com")
            options.put("prefill", prefill)

            // Theme
            val theme = JSONObject()
            theme.put("color", "#FFC107")
            options.put("theme", theme)

            // Suggest/Force the selected method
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

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        binding.progressPayment.visibility = View.GONE

        val payId = razorpayPaymentId ?: ""

        savePaymentAndMarkComplete(
            paymentMethod = "Online",
            status        = "SUCCESS",
            razorpayId    = payId
        )
    }

    // ── Razorpay Failure ──────────────────────────────────────

    override fun onPaymentError(code: Int, response: String?) {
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
            .setTitle("💵 Cash Payment")
            .setMessage(
                "Confirm cash payment of " +
                        "₹${"%.0f".format(amount)} to $dspName " +
                        "after service completion?"
            )
            .setPositiveButton("Confirm") { _, _ ->
                savePaymentAndMarkComplete(
                    paymentMethod = "Cash",
                    status        = "CASH_PENDING",
                    razorpayId    = ""
                )
            }
            .setNegativeButton("Cancel", null)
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

        val paymentRef = db.collection("payments").document()

        val payment = Payment(
            paymentId   = paymentRef.id,
            bookingId   = bookingId,
            farmerId    = uid,
            dspName     = dspName,
            amount      = amount,
            method      = paymentMethod,
            status      = status,
            razorpayId  = razorpayId,
            cropType    = cropType,
            acres       = acres,
            farmerName  = farmerName,
            farmerPhone = farmerPhone,
            village     = village,
            district    = district,
            state       = state,
            createdAt   = System.currentTimeMillis()
        )

        paymentRef.set(payment)
            .addOnSuccessListener {
                // UPDATE booking with payment status
                val bookingUpdates = if (paymentMethod == "Online") {
                    mapOf(
                        "paymentStatus" to "PAID",
                        "paymentMethod" to paymentMethod,
                        "paymentId"     to paymentRef.id
                    )
                } else {
                    mapOf(
                        "paymentStatus" to status,
                        "paymentMethod" to paymentMethod,
                        "paymentId"     to paymentRef.id
                    )
                }

                db.collection("bookings")
                    .document(bookingId)
                    .update(bookingUpdates)
                    .addOnSuccessListener {
                        binding.progressPayment.visibility = View.GONE
                        
                        android.util.Log.d("PAYMENT", "Payment marked as PAID")
                        
                        Toast.makeText(this, "✅ Payment successful!", Toast.LENGTH_SHORT).show()

                        // Go to Home and Clear Task
                        val intent = Intent(this, HomeActivity::class.java)
                        startActivity(intent)
                        finishAffinity()
                    }
                    .addOnFailureListener { e ->
                        binding.progressPayment.visibility = View.GONE
                        Toast.makeText(this,
                            "Error: ${e.message}",
                            Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                binding.progressPayment.visibility = View.GONE
                Toast.makeText(this,
                    "Error saving payment: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }
}