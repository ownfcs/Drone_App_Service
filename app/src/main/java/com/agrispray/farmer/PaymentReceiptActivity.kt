package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityPaymentReceiptBinding
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentReceiptActivity : BaseActivity() {

    private lateinit var binding: ActivityPaymentReceiptBinding
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        val paymentId = intent.getStringExtra("paymentId") ?: ""

        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        binding.btnViewBookings.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        if (paymentId.isEmpty()) {
            finish()
            return
        }

        loadReceipt(paymentId)
    }

    private fun loadReceipt(paymentId: String) {
        binding.progressReceipt.visibility = View.VISIBLE

        db.collection("payments")
            .document(paymentId)
            .get()
            .addOnSuccessListener { doc ->
                binding.progressReceipt.visibility = View.GONE

                if (doc == null || !doc.exists()) return@addOnSuccessListener

                val amount      = doc.getDouble("amount")      ?: 0.0
                val method      = doc.getString("method")      ?: ""
                val status      = doc.getString("status")      ?: ""
                val dspName     = doc.getString("dspName")     ?: ""
                val farmerName  = doc.getString("farmerName")  ?: ""
                val farmerPhone = doc.getString("farmerPhone") ?: ""
                val cropType    = doc.getString("cropType")    ?: ""
                val acres       = doc.getString("acres")       ?: ""
                val village     = doc.getString("village")     ?: ""
                val district    = doc.getString("district")    ?: ""
                val state       = doc.getString("state")       ?: ""
                val razorpayId  = doc.getString("razorpayId")  ?: ""
                val createdAt   = doc.getLong("createdAt")     ?: 0L

                // Format date
                val dateStr = SimpleDateFormat(
                    "dd MMM yyyy, hh:mm a",
                    Locale.getDefault()
                ).format(Date(createdAt))

                // Status icon
                val isSuccess = status == "SUCCESS" ||
                        status == "CASH_PENDING"

                if (isSuccess) {
                    binding.ivPaymentStatus.text  = "✅"
                    binding.tvPaymentTitle.text   = "Payment Successful!"
                    binding.tvPaymentTitle.setTextColor(
                        android.graphics.Color.parseColor("#2E7D32"))
                } else {
                    binding.ivPaymentStatus.text  = "❌"
                    binding.tvPaymentTitle.text   = "Payment Failed"
                    binding.tvPaymentTitle.setTextColor(
                        android.graphics.Color.parseColor("#D32F2F"))
                }

                // Amount
                binding.tvReceiptAmount.text =
                    "₹${"%.0f".format(amount)}"

                // Payment method
                binding.tvReceiptMethod.text = when (method) {
                    "Cash"   -> "💵 Cash Payment"
                    "Online" -> "📱 Online Payment"
                    else     -> method
                }

                // Receipt details
                binding.tvReceiptId.text      =
                    "Receipt ID: ${paymentId.take(12).uppercase()}"
                binding.tvReceiptDate.text    = "Date: $dateStr"
                binding.tvReceiptDsp.text     = "Operator: $dspName"
                binding.tvReceiptFarmer.text  = "Farmer: $farmerName"
                binding.tvReceiptPhone.text   = "Phone: $farmerPhone"
                binding.tvReceiptCrop.text    = "Crop: $cropType"
                binding.tvReceiptAcres.text   = "Area: $acres acres"
                binding.tvReceiptLocation.text =
                    "Location: $village, $district, $state"

                if (razorpayId.isNotEmpty()) {
                    binding.tvRazorpayId.visibility = View.VISIBLE
                    binding.tvRazorpayId.text =
                        "Transaction ID: $razorpayId"
                }

                // Cash pending note
                if (status == "CASH_PENDING") {
                    binding.tvCashNote.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener { e ->
                binding.progressReceipt.visibility = View.GONE
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }
}