package com.agrispray.farmer

import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.agrispray.farmer.databinding.DialogSettingsBinding
import com.agrispray.farmer.databinding.FragmentProfileBinding
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var savedState    = ""
    private var savedDistrict = ""

    // Carried through on every save so a profile-detail edit never wipes these
    // out — the backend save endpoint overwrites the whole row.
    private var currentPhotoUrl: String? = null
    private var currentFcmToken: String? = null

    // Free, open (MIT-licensed) avatar generator — no images bundled in the app.
    // "personas" style: plain friendly people, no fantasy/RPG gear — fits a
    // farmer app better than DiceBear's "adventurer" style did. Seeds are
    // common Indian names since that's this app's actual audience; background
    // colors stay within the app's own green/yellow/earth palette.
    private val defaultAvatarUrls = listOf(
        "https://api.dicebear.com/7.x/personas/png?seed=Ravi&backgroundColor=e8f5e9",
        "https://api.dicebear.com/7.x/personas/png?seed=Lakshmi&backgroundColor=fff8e1",
        "https://api.dicebear.com/7.x/personas/png?seed=Kiran&backgroundColor=d7ccc8",
        "https://api.dicebear.com/7.x/personas/png?seed=Sita&backgroundColor=e8f5e9",
        "https://api.dicebear.com/7.x/personas/png?seed=Arjun&backgroundColor=fff8e1",
        "https://api.dicebear.com/7.x/personas/png?seed=Meena&backgroundColor=d7ccc8"
    )

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) uploadProfilePhoto(uri)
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
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(
            requireActivity()
        )

        val uid   = auth.currentUser?.uid ?: ""
        val phone = auth.currentUser?.phoneNumber ?: ""
        binding.tvPhone.text = phone

        setupStateSpinner()
        loadProfile(uid)

        binding.avatarContainer.setOnClickListener {
            showAvatarPicker(uid)
        }

        binding.btnSettings.setOnClickListener {
            showSettingsPanel(uid)
        }

        binding.btnSaveProfile.setOnClickListener {
            saveProfile(uid)
        }

        binding.btnLanguage.setOnClickListener {
            startActivity(Intent(requireContext(), LanguageActivity::class.java))
        }

        binding.btnPaymentHistory.setOnClickListener {
            startActivity(Intent(requireContext(), PaymentHistoryActivity::class.java))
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

    // ── Settings Panel ────────────────────────────────────────

    private fun showSettingsPanel(uid: String) {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val panelBinding = DialogSettingsBinding.inflate(LayoutInflater.from(requireContext()))
        dialog.setContentView(panelBinding.root)

        dialog.window?.let { window ->
            val panelWidth = (resources.displayMetrics.widthPixels * 0.85).toInt()
            window.setLayout(panelWidth, WindowManager.LayoutParams.MATCH_PARENT)
            window.setGravity(Gravity.START)
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            window.setWindowAnimations(R.style.SlideInLeftDialogAnimation)
        }

        // Pre-select current Appearance choice
        when (SettingsPrefs.getThemeMode(requireContext())) {
            "light" -> panelBinding.radioThemeLight.isChecked = true
            "dark" -> panelBinding.radioThemeDark.isChecked = true
            else -> panelBinding.radioThemeSystem.isChecked = true
        }

        // Pre-select current Font Size choice
        when (SettingsPrefs.getFontScale(requireContext())) {
            0.85f -> panelBinding.radioFontSmall.isChecked = true
            1.15f -> panelBinding.radioFontLarge.isChecked = true
            else -> panelBinding.radioFontMedium.isChecked = true
        }

        panelBinding.radioTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                panelBinding.radioThemeLight.id -> "light"
                panelBinding.radioThemeDark.id -> "dark"
                else -> "system"
            }
            SettingsPrefs.setThemeMode(requireContext(), mode)
            requireActivity().recreate()
        }

        panelBinding.radioFontSize.setOnCheckedChangeListener { _, checkedId ->
            val scale = when (checkedId) {
                panelBinding.radioFontSmall.id -> 0.85f
                panelBinding.radioFontLarge.id -> 1.15f
                else -> 1.0f
            }
            SettingsPrefs.setFontScale(requireContext(), scale)
            requireActivity().recreate()
        }

        panelBinding.btnCloseSettings.setOnClickListener { dialog.dismiss() }

        panelBinding.rowAbout.setOnClickListener {
            dialog.dismiss()
            showAboutDialog()
        }

        panelBinding.rowHelp.setOnClickListener {
            dialog.dismiss()
            showHelpDialog()
        }

        panelBinding.rowDeleteAccount.setOnClickListener {
            dialog.dismiss()
            confirmDeleteAccount(uid)
        }

        dialog.show()
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.about_agrispray_title))
            .setMessage(getString(R.string.about_agrispray_message))
            .setPositiveButton(getString(R.string.ok_action), null)
            .show()
    }

    private fun showHelpDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.help_support_title))
            .setMessage(getString(R.string.help_support_message))
            .setPositiveButton(getString(R.string.ok_action), null)
            .show()
    }

    // Deleting an account is irreversible — it wipes the farmer's bookings,
    // payments, ratings, and farms, not just the profile row. Requires
    // typing DELETE to confirm rather than a single tap.
    private fun confirmDeleteAccount(uid: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_account_confirm_title))
            .setMessage(getString(R.string.delete_account_confirm_message))
            .setPositiveButton(getString(R.string.continue_action)) { _, _ -> promptDeleteConfirmationText(uid) }
            .setNegativeButton(getString(R.string.cancel_action), null)
            .show()
    }

    private fun promptDeleteConfirmationText(uid: String) {
        val input = EditText(requireContext()).apply {
            hint = getString(R.string.type_delete_hint)
        }
        val container = android.widget.FrameLayout(requireContext())
        val padding = (16 * resources.displayMetrics.density).toInt()
        container.setPadding(padding, 0, padding, 0)
        container.addView(input)

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.confirm_deletion_title))
            .setView(container)
            .setPositiveButton(getString(R.string.delete_account_btn)) { _, _ ->
                if (input.text.toString().trim().equals("DELETE", ignoreCase = false)) {
                    performDeleteAccount(uid)
                } else {
                    Toast.makeText(requireContext(), getString(R.string.type_delete_confirm), Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(getString(R.string.cancel_action), null)
            .show()
    }

    private fun performDeleteAccount(uid: String) {
        Toast.makeText(requireContext(), getString(R.string.deleting_account_msg), Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteAccount(uid)
                if (response.isSuccessful) {
                    auth.signOut()
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    requireActivity().finish()
                } else {
                    Toast.makeText(requireContext(), getString(R.string.could_not_delete_account), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    // ── Avatar / Photo ────────────────────────────────────────

    private fun showAvatarPicker(uid: String) {
        val dialog = Dialog(requireContext())
        val dialogBinding = com.agrispray.farmer.databinding.DialogAvatarPickerBinding.inflate(
            LayoutInflater.from(requireContext())
        )
        dialog.setContentView(dialogBinding.root)

        dialogBinding.rowUploadPhoto.setOnClickListener {
            dialog.dismiss()
            pickPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        val grid = dialogBinding.avatarGrid
        val sizePx = (72 * resources.displayMetrics.density).toInt()
        for (url in defaultAvatarUrls) {
            val imageView = ImageView(requireContext()).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = sizePx
                    height = sizePx
                    setMargins(8, 8, 8, 8)
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            Glide.with(this)
                .load(url)
                .transform(CircleCrop())
                .into(imageView)

            imageView.setOnClickListener {
                dialog.dismiss()
                applyAvatarSelection(uid, url)
            }
            grid.addView(imageView)
        }

        dialog.show()
    }

    private fun applyAvatarSelection(uid: String, url: String) {
        currentPhotoUrl = url
        showAvatarImage(url)
        saveProfile(uid, silent = true)
    }

    private fun uploadProfilePhoto(uri: Uri) {
        Toast.makeText(requireContext(), getString(R.string.uploading_photo), Toast.LENGTH_SHORT).show()

        CloudinaryHelper.uploadPhoto(
            context = requireContext(),
            uri = uri,
            onProgress = {},
            onSuccess = { url ->
                _binding ?: return@uploadPhoto
                val uid = auth.currentUser?.uid ?: return@uploadPhoto
                applyAvatarSelection(uid, url)
            },
            onFailure = { error ->
                _binding ?: return@uploadPhoto
                Toast.makeText(requireContext(), getString(R.string.upload_failed_msg, error), Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showAvatarImage(url: String?) {
        if (url.isNullOrEmpty()) {
            binding.ivAvatarPhoto.visibility = View.GONE
            binding.tvAvatarInitial.visibility = View.VISIBLE
        } else {
            binding.tvAvatarInitial.visibility = View.GONE
            binding.ivAvatarPhoto.visibility = View.VISIBLE
            Glide.with(this)
                .load(url)
                .transform(CircleCrop())
                .into(binding.ivAvatarPhoto)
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
            R.layout.spinner_item_dark_text,
            items
        )
        adapter.setDropDownViewResource(
            R.layout.spinner_item_dark_text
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
        lifecycleScope.launch {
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

                            currentPhotoUrl = user.photoUrl
                            currentFcmToken = user.fcmToken

                            b.etName.setText(name)
                            b.etMandal.setText(mandal)
                            b.etVillage.setText(village)
                            b.tvName.text = name.ifEmpty { getString(R.string.farmer) }
                            b.tvAvatarInitial.text = name.trim().firstOrNull()?.uppercase() ?: "👤"
                            showAvatarImage(currentPhotoUrl)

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

    private fun saveProfile(uid: String, silent: Boolean = false) {
        val name     = binding.etName.text.toString().trim()
        val mandal   = binding.etMandal.text.toString().trim()
        val village  = binding.etVillage.text.toString().trim()
        val state    = binding.spinnerState.selectedItem?.toString()    ?: ""
        val district = binding.spinnerDistrict.selectedItem?.toString() ?: ""
        val phone    = auth.currentUser?.phoneNumber ?: ""

        if (!silent) {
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
        }

        lifecycleScope.launch {
            try {
                val request = UserRequest(
                    uid = uid,
                    name = name,
                    phone = phone,
                    state = state,
                    district = district,
                    mandal = mandal,
                    village = village,
                    fcmToken = currentFcmToken,
                    photoUrl = currentPhotoUrl
                )

                val response = RetrofitClient.api.saveProfile(request)
                if (response.isSuccessful) {
                    if (!silent) {
                        binding.btnSaveProfile.isEnabled = true
                        binding.btnSaveProfile.text = getString(R.string.save_profile)
                        binding.tvName.text = name
                        binding.tvAvatarInitial.text = name.trim().firstOrNull()?.uppercase() ?: "👤"

                        Toast.makeText(requireContext(), getString(R.string.profile_saved_success), Toast.LENGTH_SHORT).show()

                        val homeActivity = activity as? HomeActivity
                        homeActivity?.onProfileCompleted()
                    }
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                if (!silent) {
                    binding.btnSaveProfile.isEnabled = true
                    binding.btnSaveProfile.text = getString(R.string.save_profile)
                    Toast.makeText(requireContext(), getString(R.string.error_saving_postgresql, e.message), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), getString(R.string.could_not_save_photo, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
