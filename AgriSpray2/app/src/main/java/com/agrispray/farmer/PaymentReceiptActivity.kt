package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import androidx.lifecycle.lifecycleScope
import com.agrispray.farmer.databinding.ActivityPaymentReceiptBinding
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class PaymentReceiptActivity : BaseActivity() {

    private lateinit var binding: ActivityPaymentReceiptBinding
    private var paymentId = ""
    private var currentPayment: Payment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)

        paymentId = intent.getStringExtra("paymentId") ?: ""

        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        binding.btnViewBookings.setOnClickListener {
            // Reusing this for PDF download
            currentPayment?.let { generatePdfReceipt(it) }
        }

        if (paymentId.isEmpty()) {
            finish()
            return
        }

        loadReceipt(paymentId)
    }

    private fun loadReceipt(paymentId: String) {
        binding.progressReceipt.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getPaymentDetails(paymentId)
                binding.progressReceipt.visibility = View.GONE
                
                if (response.isSuccessful) {
                    val payment = response.body()
                    if (payment != null) {
                        currentPayment = payment
                        displayReceiptDetails(payment)
                    }
                }
            } catch (e: Exception) {
                binding.progressReceipt.visibility = View.GONE
                Toast.makeText(this@PaymentReceiptActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun displayReceiptDetails(payment: Payment) {
        val amount      = payment.amount
        val method      = payment.method
        val status      = payment.status
        val dspName     = payment.dspName
        val farmerName  = payment.farmerName
        val farmerPhone = payment.farmerPhone
        val cropType    = payment.cropType
        val acres       = payment.acres
        val village     = payment.village
        val district    = payment.district
        val state       = payment.state
        val razorpayId  = payment.razorpayId
        val createdAt   = payment.createdAt

        // Format date
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(createdAt))

        // Status icon
        val isSuccess = status == "SUCCESS" || status == "CASH_PENDING"

        if (isSuccess) {
            binding.ivPaymentStatus.text  = "✅"
            binding.tvPaymentTitle.text   = "Payment Successful!"
            binding.tvPaymentTitle.setTextColor(android.graphics.Color.parseColor("#2E7D32"))
        } else {
            binding.ivPaymentStatus.text  = "❌"
            binding.tvPaymentTitle.text   = "Payment Failed"
            binding.tvPaymentTitle.setTextColor(android.graphics.Color.parseColor("#D32F2F"))
        }

        // Amount
        binding.tvReceiptAmount.text = "₹${"%.0f".format(amount)}"

        // Payment method
        binding.tvReceiptMethod.text = when (method) {
            "Cash"   -> "💵 Cash Payment"
            "Online" -> "📱 Online Payment"
            else     -> method
        }

        // Receipt details
        binding.tvReceiptId.text      = "Receipt ID: ${paymentId.take(12).uppercase()}"
        binding.tvReceiptDate.text    = "Date: $dateStr"
        binding.tvReceiptDsp.text     = "Operator: $dspName"
        binding.tvReceiptFarmer.text  = "Farmer: $farmerName"
        binding.tvReceiptPhone.text   = "Phone: $farmerPhone"
        binding.tvReceiptCrop.text    = "Crop: $cropType"
        binding.tvReceiptAcres.text   = "Area: $acres acres"
        binding.tvReceiptLocation.text = "Location: $village, $district, $state"

        if (razorpayId.isNotEmpty()) {
            binding.tvRazorpayId.visibility = View.VISIBLE
            binding.tvRazorpayId.text = "Transaction ID: $razorpayId"
        }

        if (status == "CASH_PENDING") {
            binding.tvCashNote.visibility = View.VISIBLE
        }
    }

    private fun generatePdfReceipt(payment: Payment) {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val titlePaint = Paint()

        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        titlePaint.textAlign = Paint.Align.CENTER
        titlePaint.textSize = 20f
        titlePaint.isFakeBoldText = true
        canvas.drawText("AgriSpray Service Receipt", 297f, 50f, titlePaint)

        paint.textSize = 14f
        var yPos = 100f
        val xPos = 50f
        val lineSpacing = 30f

        canvas.drawText("Receipt ID: ${payment.paymentId.uppercase()}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("Date: ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(payment.createdAt))}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("------------------------------------------", xPos, yPos, paint); yPos += lineSpacing
        
        canvas.drawText("Farmer: ${payment.farmerName}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("Phone: ${payment.farmerPhone}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("Location: ${payment.village}, ${payment.district}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("------------------------------------------", xPos, yPos, paint); yPos += lineSpacing

        canvas.drawText("Operator: ${payment.dspName}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("Crop: ${payment.cropType}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("Area: ${payment.acres} acres", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("------------------------------------------", xPos, yPos, paint); yPos += lineSpacing

        paint.isFakeBoldText = true
        canvas.drawText("TOTAL PAID: ₹${"%.0f".format(payment.amount)}", xPos, yPos, paint); yPos += lineSpacing
        paint.isFakeBoldText = false
        canvas.drawText("Method: ${payment.method}", xPos, yPos, paint); yPos += lineSpacing
        canvas.drawText("Status: ${payment.status}", xPos, yPos, paint); yPos += lineSpacing

        pdfDocument.finishPage(page)

        val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AgriSpray_Receipt_${payment.paymentId.take(8)}.pdf")
        try {
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(this, "✅ PDF Saved to Downloads", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
        }
        pdfDocument.close()
    }
}