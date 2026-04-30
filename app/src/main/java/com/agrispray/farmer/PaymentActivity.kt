package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityPaymentBinding

class PaymentActivity : BaseActivity() {

    private lateinit var binding: ActivityPaymentBinding
    private var dspName  = ""
    private var estimate = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dspName  = intent.getStringExtra("dspName")  ?: ""
        estimate = intent.getDoubleExtra("estimate", 0.0)

        binding.tvDspName.text = "${getString(R.string.paying_to)}$dspName"
        binding.tvAmount.text   = "₹${"%.0f".format(estimate)}"

        binding.btnBack.setOnClickListener { finish() }

        // UPI Payment
        binding.btnPayUpi.setOnClickListener {
            processPayment("UPI")
        }

        // Card Payment
        binding.btnPayCard.setOnClickListener {
            processPayment("Card")
        }

        // Wallet Payment
        binding.btnPayWallet.setOnClickListener {
            processPayment("Wallet")
        }

        // Cash Payment
        binding.btnPayCash.setOnClickListener {
            processPayment("Cash")
        }
    }

    private fun processPayment(method: String) {
        // Real Razorpay / UPI integration comes in Step 9
        Toast.makeText(this,
            "Payment via $method successful! ✅", Toast.LENGTH_SHORT).show()

        // Go to success screen
        val intent = Intent(this, PaymentSuccessActivity::class.java)
        intent.putExtra("method",   method)
        intent.putExtra("amount",   estimate)
        intent.putExtra("dspName",  dspName)
        startActivity(intent)
        finish()
    }
}