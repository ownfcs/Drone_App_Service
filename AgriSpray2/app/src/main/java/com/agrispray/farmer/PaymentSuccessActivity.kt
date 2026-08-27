package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityPaymentSuccessBinding

class PaymentSuccessActivity : BaseActivity() {

    private lateinit var binding: ActivityPaymentSuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val method  = intent.getStringExtra("method")  ?: ""
        val amount  = intent.getDoubleExtra("amount",  0.0)
        val dspName = intent.getStringExtra("dspName") ?: ""

        binding.tvMethod.text  = "Paid via $method"
        binding.tvAmount.text  = "₹${"%.0f".format(amount)}"
        binding.tvDspName.text = "To: $dspName"

        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        binding.btnViewReport.setOnClickListener {
            startActivity(Intent(this, SprayReportActivity::class.java))
        }
    }
}