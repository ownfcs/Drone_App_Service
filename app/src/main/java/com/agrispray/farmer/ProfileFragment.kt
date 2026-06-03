package com.agrispray.farmer

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.agrispray.farmer.databinding.FragmentProfileBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    /*
    private var currentLat  = 0.0
    private var currentLng  = 0.0
    */
    private var savedState    = ""
    private var savedDistrict = ""

    /*
    // Location permission launcher
    private val locationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            getFreshLocation()
        } else {
            Toast.makeText(requireContext(), "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }
    */

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth                = FirebaseAuth.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(
            requireActivity()
        )

        val uid   = auth.currentUser?.uid ?: ""
        val phone = auth.currentUser?.phoneNumber ?: ""
        binding.tvPhone.text = phone

        setupStateSpinner()
        loadProfile(uid)

        /*
        binding.btnGetLocation.setOnClickListener {
            checkLocationPermission()
        }
        */

        binding.btnSaveProfile.setOnClickListener {
            saveProfile(uid)
        }

        binding.btnLanguage.setOnClickListener {
            startActivity(Intent(requireContext(), LanguageActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }
    }

    // ── Spinners ──────────────────────────────────────────────

    private fun setupStateSpinner() {
        val states = listOf(
            getString(R.string.select_state_placeholder),
            getString(R.string.state_andhra),
            getString(R.string.state_telangana),
            getString(R.string.state_karnataka),
            getString(R.string.state_tamilnadu),
            getString(R.string.state_maharashtra),
            getString(R.string.state_odisha),
            getString(R.string.state_other)
        )
        setSpinnerData(binding.spinnerState, states)

        binding.spinnerState.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?,
                    position: Int, id: Long
                ) {
                    val state = parent.getItemAtPosition(position).toString()
                    updateDistrictsForState(state)
                }
                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }

    private fun updateDistrictsForState(state: String) {
        val districts = getDistrictsForState(state)
        setSpinnerData(binding.spinnerDistrict, districts)

        // Restore saved district
        if (savedDistrict.isNotEmpty()) {
            // Find by exact match or localized match if possible
            // For now, since district names are stored in English in DB, we use them as key
            val idx = districts.indexOf(savedDistrict)
            if (idx >= 0) {
                binding.spinnerDistrict.setSelection(idx)
            }
            savedDistrict = ""
        }
    }

    private fun setSpinnerData(
        spinner: android.widget.Spinner,
        items: List<String>
    ) {
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            items
        )
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spinner.adapter = adapter
    }

    // ── Districts ─────────────────────────────────────────────

    private fun getDistrictsForState(state: String): List<String> {
        val placeholder = getString(R.string.select_district_placeholder)
        
        val arrayResId = when (state) {
            getString(R.string.state_telangana), "Telangana" -> R.array.districts_telangana
            getString(R.string.state_andhra), "Andhra Pradesh" -> R.array.districts_andhra
            getString(R.string.state_karnataka), "Karnataka" -> R.array.districts_karnataka
            getString(R.string.state_tamilnadu), "Tamil Nadu" -> R.array.districts_tamilnadu
            getString(R.string.state_maharashtra), "Maharashtra" -> R.array.districts_maharashtra
            getString(R.string.state_odisha), "Odisha" -> R.array.districts_odisha
            else -> 0
        }

        return if (arrayResId != 0) {
            resources.getStringArray(arrayResId).toList()
        } else {
            listOf(placeholder, "Other")
        }
    }

    // ── Load Profile ─────────────────────────────────────────

    private fun loadProfile(uid: String) {
        lifecycleScope.launchWhenStarted {
            try {
                val response = RetrofitClient.api.getProfile(uid)
                if (response.isSuccessful) {
                    val user = response.body()
                    _binding?.let { b ->
                        if (user != null) {
                            val name = user.name ?: ""
                            val village = user.village ?: ""
                            val mandal = user.mandal ?: ""
                            val district = user.district ?: ""
                            val state = user.state ?: ""

                            b.etName.setText(name)
                            b.etMandal.setText(mandal)
                            b.etVillage.setText(village)
                            b.tvName.text = name.ifEmpty { getString(R.string.farmer) }

                            // Save to restore after spinner triggers
                            savedDistrict = district

                            // Set state → triggers district update
                            val stateAdapter = b.spinnerState.adapter as? ArrayAdapter<String>
                            val stateIdx = (0 until (stateAdapter?.count ?: 0))
                                .firstOrNull { stateAdapter?.getItem(it) == state } ?: 0
                            b.spinnerState.setSelection(stateIdx)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PROFILE", "Error loading profile from Postgres: ${e.message}")
            }
        }
    }

    // ── Save Profile ──────────────────────────────────────────

    private fun saveProfile(uid: String) {
        val name     = binding.etName.text.toString().trim()
        val mandal   = binding.etMandal.text.toString().trim()
        val village  = binding.etVillage.text.toString().trim()
        val state    = binding.spinnerState.selectedItem?.toString()    ?: ""
        val district = binding.spinnerDistrict.selectedItem?.toString() ?: ""
        val phone    = auth.currentUser?.phoneNumber ?: ""

        if (name.isEmpty()) {
            binding.etName.error = getString(R.string.error_enter_name); return
        }
        if (state == getString(R.string.select_state_placeholder)) {
            Toast.makeText(requireContext(),
                getString(R.string.error_select_state), Toast.LENGTH_SHORT).show(); return
        }
        if (district == getString(R.string.select_district_placeholder)) {
            Toast.makeText(requireContext(),
                getString(R.string.error_select_district), Toast.LENGTH_SHORT).show(); return
        }

        binding.btnSaveProfile.isEnabled = false
        binding.btnSaveProfile.text      = getString(R.string.saving_dots)

        lifecycleScope.launchWhenStarted {
            try {
                val request = UserRequest(
                    uid = uid,
                    name = name,
                    phone = phone,
                    state = state,
                    district = district,
                    mandal = mandal,
                    village = village,
                    fcmToken = null // Token is handled during Login/OTP
                )

                val response = RetrofitClient.api.saveProfile(request)
                if (response.isSuccessful) {
                    binding.btnSaveProfile.isEnabled = true
                    binding.btnSaveProfile.text = getString(R.string.save_profile)
                    binding.tvName.text = name

                    Toast.makeText(requireContext(), getString(R.string.profile_saved_success), Toast.LENGTH_SHORT).show()

                    val homeActivity = activity as? HomeActivity
                    homeActivity?.onProfileCompleted()
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                binding.btnSaveProfile.isEnabled = true
                binding.btnSaveProfile.text = getString(R.string.save_profile)
                Toast.makeText(requireContext(), "Error saving to PostgreSQL: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}