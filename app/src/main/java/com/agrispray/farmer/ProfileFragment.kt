package com.agrispray.farmer

import android.Manifest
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
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentLat  = 0.0
    private var currentLng  = 0.0
    private var savedState    = ""
    private var savedDistrict = ""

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
        db                  = FirebaseFirestore.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(
            requireActivity()
        )

        val uid   = auth.currentUser?.uid ?: ""
        val phone = auth.currentUser?.phoneNumber ?: ""
        binding.tvPhone.text = phone

        setupStateSpinner()
        loadProfile(uid)

        binding.btnGetLocation.setOnClickListener {
            checkLocationPermission()
        }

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
            "Select State", "Andhra Pradesh", "Telangana",
            "Karnataka", "Tamil Nadu", "Maharashtra",
            "Odisha", "Chhattisgarh", "Madhya Pradesh",
            "Gujarat", "Rajasthan", "Uttar Pradesh",
            "Punjab", "Haryana", "Bihar", "West Bengal", "Other"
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
        return when (state) {
            "Telangana" -> listOf(
                "Select District",
                "Adilabad", "Bhadradri Kothagudem", "Hyderabad",
                "Jagtial", "Jangaon", "Jayashankar Bhupalpally",
                "Jogulamba Gadwal", "Kamareddy", "Karimnagar",
                "Khammam", "Kumuram Bheem", "Mahabubabad",
                "Mahabubnagar", "Mancherial", "Medak",
                "Medchal Malkajgiri", "Mulugu", "Nagarkurnool",
                "Nalgonda", "Narayanpet", "Nirmal", "Nizamabad",
                "Peddapalli", "Rajanna Sircilla", "Rangareddy",
                "Sangareddy", "Siddipet", "Suryapet",
                "Vikarabad", "Wanaparthy", "Warangal Rural",
                "Warangal Urban", "Yadadri Bhuvanagiri"
            )
            "Andhra Pradesh" -> listOf(
                "Select District",
                "Anakapalli", "Anantapur", "Bapatla", "Chittoor",
                "East Godavari", "Eluru", "Guntur", "Kakinada",
                "Konaseema", "Krishna", "Kurnool", "Manyam",
                "N T Rama Rao", "Nandyal", "Nellore", "Palnadu",
                "Prakasam", "Sri Balaji", "Sri Sathya Sai",
                "Srikakulam", "Tirupati", "Visakhapatnam",
                "Vizianagaram", "West Godavari", "YSR Kadapa"
            )
            "Karnataka" -> listOf(
                "Select District",
                "Bagalkot", "Ballari", "Belagavi", "Bengaluru Rural",
                "Bengaluru Urban", "Bidar", "Chamarajanagar",
                "Chikballapur", "Chikmagalur", "Chitradurga",
                "Dakshina Kannada", "Davanagere", "Dharwad",
                "Gadag", "Hassan", "Haveri", "Kalaburagi",
                "Kodagu", "Kolar", "Koppal", "Mandya", "Mysuru",
                "Raichur", "Ramanagara", "Shivamogga", "Tumakuru",
                "Udupi", "Uttara Kannada", "Vijayapura", "Yadgir"
            )
            "Tamil Nadu" -> listOf(
                "Select District",
                "Ariyalur", "Chengalpattu", "Chennai", "Coimbatore",
                "Cuddalore", "Dharmapuri", "Dindigul", "Erode",
                "Kallakurichi", "Kancheepuram", "Kanyakumari",
                "Karur", "Krishnagiri", "Madurai", "Mayiladuthurai",
                "Nagapattinam", "Namakkal", "Nilgiris", "Perambalur",
                "Pudukkottai", "Ramanathapuram", "Ranipet", "Salem",
                "Sivaganga", "Tenkasi", "Thanjavur", "Theni",
                "Thoothukudi", "Tiruchirappalli", "Tirunelveli",
                "Tirupathur", "Tiruppur", "Tiruvallur",
                "Tiruvannamalai", "Tiruvarur", "Vellore",
                "Viluppuram", "Virudhunagar"
            )
            "Maharashtra" -> listOf(
                "Select District",
                "Ahmednagar", "Akola", "Amravati", "Aurangabad",
                "Beed", "Bhandara", "Buldhana", "Chandrapur",
                "Dhule", "Gadchiroli", "Gondia", "Hingoli",
                "Jalgaon", "Jalna", "Kolhapur", "Latur",
                "Mumbai City", "Mumbai Suburban", "Nagpur",
                "Nanded", "Nandurbar", "Nashik", "Osmanabad",
                "Palghar", "Parbhani", "Pune", "Raigad",
                "Ratnagiri", "Sangli", "Satara", "Sindhudurg",
                "Solapur", "Thane", "Wardha", "Washim", "Yavatmal"
            )
            "Odisha" -> listOf(
                "Select District",
                "Angul", "Balangir", "Balasore", "Bargarh",
                "Bhadrak", "Boudh", "Cuttack", "Deogarh",
                "Dhenkanal", "Gajapati", "Ganjam", "Jagatsinghpur",
                "Jajpur", "Jharsuguda", "Kalahandi", "Kandhamal",
                "Kendrapara", "Kendujhar", "Khordha", "Koraput",
                "Malkangiri", "Mayurbhanj", "Nabarangpur",
                "Nayagarh", "Nuapada", "Puri", "Rayagada",
                "Sambalpur", "Subarnapur", "Sundargarh"
            )
            "Madhya Pradesh" -> listOf(
                "Select District",
                "Agar Malwa", "Alirajpur", "Anuppur", "Ashoknagar",
                "Balaghat", "Barwani", "Betul", "Bhind", "Bhopal",
                "Burhanpur", "Chhatarpur", "Chhindwara", "Damoh",
                "Datia", "Dewas", "Dhar", "Dindori", "Guna",
                "Gwalior", "Harda", "Hoshangabad", "Indore",
                "Jabalpur", "Jhabua", "Katni", "Khandwa",
                "Khargone", "Mandla", "Mandsaur", "Morena",
                "Narsinghpur", "Neemuch", "Niwari", "Panna",
                "Raisen", "Rajgarh", "Ratlam", "Rewa", "Sagar",
                "Satna", "Sehore", "Seoni", "Shahdol", "Shajapur",
                "Sheopur", "Shivpuri", "Sidhi", "Singrauli",
                "Tikamgarh", "Ujjain", "Umaria", "Vidisha"
            )
            else -> listOf("Select District", "Other")
        }
    }

    // ── Load Profile ─────────────────────────────────────────

    private fun loadProfile(uid: String) {
        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                _binding?.let { b ->
                    if (doc != null && doc.exists()) {
                        val name     = doc.getString("name")     ?: ""
                        val village  = doc.getString("village")  ?: ""
                        val mandal   = doc.getString("mandal")   ?: ""
                        val district = doc.getString("district") ?: ""
                        val state    = doc.getString("state")    ?: ""
                        val lat      = doc.getDouble("latitude")  ?: 0.0
                        val lng      = doc.getDouble("longitude") ?: 0.0

                        b.etName.setText(name)
                        b.etMandal.setText(mandal)
                        b.etVillage.setText(village)
                        b.tvName.text = name.ifEmpty { "Farmer" }

                        // Save to restore after spinner triggers
                        savedDistrict = district

                        // Set state → triggers district update
                        val stateAdapter = b.spinnerState.adapter
                                as? ArrayAdapter<String>
                        val stateIdx = (0 until (stateAdapter?.count ?: 0))
                            .firstOrNull {
                                stateAdapter?.getItem(it) == state
                            } ?: 0
                        b.spinnerState.setSelection(stateIdx)

                        // Show saved location
                        if (lat != 0.0 && lng != 0.0) {
                            currentLat = lat
                            currentLng = lng
                            b.tvLocation.text =
                                "%.4f, %.4f".format(lat, lng)
                        }
                    }
                }
            }
    }

    // ── Location — gets FRESH GPS not cached ─────────────────

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> getFreshLocation()
            else -> locationPermLauncher.launch(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    private fun getFreshLocation() {
        binding.btnGetLocation.isEnabled = false
        binding.btnGetLocation.text      = "Getting..."
        binding.tvLocation.text          = "Getting fresh location..."

        try {
            // Request fresh location — not cached
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 1000
            ).setMaxUpdates(1).build()

            val locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val location = result.lastLocation
                    if (location != null) {
                        currentLat = location.latitude
                        currentLng = location.longitude
                        binding.tvLocation.text =
                            "📍 %.6f, %.6f".format(currentLat, currentLng)
                        binding.btnGetLocation.isEnabled = true
                        binding.btnGetLocation.text      = "📍 Get"
                        Toast.makeText(requireContext(),
                            "✅ Fresh location captured!",
                            Toast.LENGTH_SHORT).show()

                        // Stop updates after getting location
                        fusedLocationClient.removeLocationUpdates(this)
                    }
                }
            }

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )

        } catch (e: SecurityException) {
            binding.btnGetLocation.isEnabled = true
            binding.btnGetLocation.text      = "📍 Get"
            Toast.makeText(requireContext(),
                "Permission denied", Toast.LENGTH_SHORT).show()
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
            binding.etName.error = "Enter your name"; return
        }
        if (state == "Select State") {
            Toast.makeText(requireContext(),
                "Please select state", Toast.LENGTH_SHORT).show(); return
        }
        if (district == "Select District") {
            Toast.makeText(requireContext(),
                "Please select district", Toast.LENGTH_SHORT).show(); return
        }

        binding.btnSaveProfile.isEnabled = false
        binding.btnSaveProfile.text      = "Saving..."

        val data = hashMapOf(
            "uid"       to uid,
            "name"      to name,
            "state"     to state,
            "district"  to district,
            "mandal"    to mandal,
            "village"   to village,
            "phone"     to phone,
            "latitude"  to currentLat,
            "longitude" to currentLng
        )

        db.collection("users").document(uid)
            .set(data)
            .addOnSuccessListener {
                binding.btnSaveProfile.isEnabled = true
                binding.btnSaveProfile.text      = "💾 Save Profile"
                binding.tvName.text              = name

                Toast.makeText(requireContext(),
                    "✅ Profile saved!", Toast.LENGTH_SHORT).show()

                // ← ADD THIS: Unlock all tabs after profile complete
                val homeActivity = activity as? HomeActivity
                homeActivity?.onProfileCompleted()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}