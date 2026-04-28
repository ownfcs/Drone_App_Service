package com.agrispray.farmer

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PaymentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Full payment screen comes in Step 8
        Toast.makeText(this, "Payment screen coming in Step 8!", Toast.LENGTH_SHORT).show()
        finish()
    }
}