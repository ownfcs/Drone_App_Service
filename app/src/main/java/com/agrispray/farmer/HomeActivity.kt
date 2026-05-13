package com.agrispray.farmer

import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.agrispray.farmer.databinding.ActivityHomeBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class HomeActivity : BaseActivity() {

    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        binding.bottomNav.setupWithNavController(navController)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        // Check profile on every app open
        checkProfileAndSetup(uid, navController)

        // Always refresh FCM token on app open
        refreshFcmToken()
    }

    fun onProfileCompleted() {
        // Enable all tabs
        binding.bottomNav.menu.findItem(R.id.homeFragment)
            .isEnabled = true
        binding.bottomNav.menu.findItem(R.id.bookingsFragment)
            .isEnabled = true

        // Hide banner
        binding.tvProfileBanner.visibility = View.GONE

        // Navigate to Home tab
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        navController.navigate(R.id.homeFragment)
        binding.bottomNav.selectedItemId = R.id.homeFragment

        Toast.makeText(
            this,
            "✅ Profile complete! Welcome to AgriSpray! 🚁",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun checkProfileAndSetup(
        uid: String,
        navController: androidx.navigation.NavController
    ) {
        ProfileCheckUtil.isProfileComplete(uid) { isComplete ->
            runOnUiThread {
                if (!isComplete) {
                    // Profile not complete → go to profile tab
                    binding.bottomNav.selectedItemId = R.id.profileFragment
                    navController.navigate(R.id.profileFragment)

                    // Disable Home and Bookings tabs
                    binding.bottomNav.menu.findItem(R.id.homeFragment).isEnabled = false
                    binding.bottomNav.menu.findItem(R.id.weatherFragment).isEnabled = false
                    binding.bottomNav.menu.findItem(R.id.bookingsFragment).isEnabled = false

                    // Show banner
                    binding.tvProfileBanner.visibility = View.VISIBLE
                    binding.tvProfileBanner.text =
                        "⚠️ Please complete your profile to access all features"

                } else {
                    // Profile complete → full access
                    binding.bottomNav.menu.findItem(R.id.homeFragment)
                        .isEnabled = true
                    binding.bottomNav.menu.findItem(R.id.bookingsFragment)
                        .isEnabled = true
                    binding.tvProfileBanner.visibility = View.GONE
                }
            }
        }
    }

    private fun refreshFcmToken() {
        val uid = com.google.firebase.auth.FirebaseAuth
            .getInstance().currentUser?.uid ?: return

        com.google.firebase.messaging.FirebaseMessaging
            .getInstance().token
            .addOnSuccessListener { token ->
                android.util.Log.d(
                    "FCM_TOKEN",
                    "Token: ${token.take(30)}..."
                )

                com.google.firebase.firestore.FirebaseFirestore
                    .getInstance()
                    .collection("users")
                    .document(uid)
                    .set(
                        mapOf("fcmToken" to token),
                        com.google.firebase.firestore.SetOptions.merge()
                    )
                    .addOnSuccessListener {
                        android.util.Log.d(
                            "FCM_TOKEN",
                            "✅ Token saved!"
                        )
                    }
            }
            .addOnFailureListener {
                // Token expired — delete and get new one
                com.google.firebase.messaging.FirebaseMessaging
                    .getInstance().deleteToken()
                    .addOnSuccessListener {
                        refreshFcmToken() // retry
                    }
            }
    }
}