package com.agrispray.dsp

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.agrispray.dsp.databinding.DialogSettingsBinding
import com.agrispray.dsp.databinding.FragmentProfileBinding
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var operatorLatitude = 0.0
    private var operatorLongitude = 0.0
    private var currentPhotoUrl: String? = null

    // Free, open (MIT-licensed) avatar generator — no images bundled in the app.
    private val defaultAvatarUrls = listOf(
        "https://api.dicebear.com/7.x/personas/png?seed=Pilot1&backgroundColor=ffe0b2",
        "https://api.dicebear.com/7.x/personas/png?seed=Pilot2&backgroundColor=e8f5e9",
        "https://api.dicebear.com/7.x/personas/png?seed=Pilot3&backgroundColor=fff8e1",
        "https://api.dicebear.com/7.x/personas/png?seed=Pilot4&backgroundColor=ffe0b2",
        "https://api.dicebear.com/7.x/personas/png?seed=Pilot5&backgroundColor=e8f5e9",
        "https://api.dicebear.com/7.x/personas/png?seed=Pilot6&backgroundColor=fff8e1"
    )

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) handlePickedPhoto(uri)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        return binding.root
    }

    private fun showEditForm() {
        binding.layoutProfileInfo.visibility = View.GONE
        binding.layoutEditForm.visibility = View.VISIBLE
    }

    private fun hideEditForm() {
        binding.layoutProfileInfo.visibility = View.VISIBLE
        binding.layoutEditForm.visibility = View.GONE
    }

    // ── Settings Panel ────────────────────────────────────────

    private fun showSettingsPanel(dspId: String) {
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

        when (SettingsPrefs.getThemeMode(requireContext())) {
            "light" -> panelBinding.radioThemeLight.isChecked = true
            "dark" -> panelBinding.radioThemeDark.isChecked = true
            else -> panelBinding.radioThemeSystem.isChecked = true
        }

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
            confirmDeleteAccount(dspId)
        }

        dialog.show()
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.about_dsp_title))
            .setMessage(getString(R.string.about_dsp_message))
            .setPositiveButton(getString(R.string.ok_action), null)
            .show()
    }

    private fun showHelpDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.help_support_title))
            .setMessage(getString(R.string.help_support_message_dsp))
            .setPositiveButton(getString(R.string.ok_action), null)
            .show()
    }

    // Deleting an account is irreversible — requires typing DELETE to
    // confirm rather than a single tap.
    private fun confirmDeleteAccount(dspId: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_account_confirm_title))
            .setMessage(getString(R.string.delete_account_confirm_message_dsp))
            .setPositiveButton(getString(R.string.continue_action)) { _, _ -> promptDeleteConfirmationText(dspId) }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun promptDeleteConfirmationText(dspId: String) {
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
                    performDeleteAccount(dspId)
                } else {
                    Toast.makeText(requireContext(), getString(R.string.type_delete_confirm), Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun performDeleteAccount(dspId: String) {
        Toast.makeText(requireContext(), getString(R.string.deleting_account_msg), Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteAccount(dspId)
                if (response.isSuccessful) {
                    FirebaseAuth.getInstance().signOut()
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

    private fun showAvatarPicker() {
        val dialog = Dialog(requireContext())
        val dialogBinding = com.agrispray.dsp.databinding.DialogAvatarPickerBinding.inflate(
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
                applyAvatarSelection(url)
            }
            grid.addView(imageView)
        }

        dialog.show()
    }

    private fun applyAvatarSelection(url: String) {
        currentPhotoUrl = url
        showAvatarImage(url)
        saveProfile(silent = true)
    }

    private fun handlePickedPhoto(uri: Uri) {
        Toast.makeText(requireContext(), getString(R.string.uploading_photo), Toast.LENGTH_SHORT).show()

        CloudinaryHelper.uploadProfilePhoto(
            context = requireContext(),
            uri = uri,
            onProgress = {},
            onSuccess = { url ->
                _binding ?: return@uploadProfilePhoto
                applyAvatarSelection(url)
            },
            onFailure = { error ->
                _binding ?: return@uploadProfilePhoto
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

    private fun captureLocation() {
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                101
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                operatorLatitude = location.latitude
                operatorLongitude = location.longitude
                binding.tvLocationStatus.visibility = View.VISIBLE
                binding.tvLocationStatus.text = getString(R.string.loc_captured_auto)
                Toast.makeText(requireContext(), "📍 " + getString(R.string.loc_captured_auto), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), getString(R.string.gps_not_available), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveProfile(silent: Boolean = false) {
        val dspName = binding.etOperatorName.text.toString().trim()
        val ownerName = binding.etOwnerName.text.toString().trim()
        val phone = binding.etMobileNumber.text.toString().trim()
        val droneModel = binding.etDroneModel.text.toString().trim()
        val ratePerAcre = binding.etRatePerAcre.text.toString().trim()

        if (!silent) {
            if (dspName.isEmpty() || ownerName.isEmpty() || phone.isEmpty() ||
                droneModel.isEmpty() || ratePerAcre.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.error), Toast.LENGTH_SHORT).show()
                return
            }
            binding.btnSaveProfile.text = getString(R.string.sending)
            binding.btnSaveProfile.isEnabled = false
        }

        val rate = ratePerAcre.toDoubleOrNull() ?: 0.0
        val dspId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        lifecycleScope.launch {
            try {
                // First get existing details
                val dspResponse = RetrofitClient.api.getDspDetails(dspId)
                val existingDsp = dspResponse.body()

                val request = DspRequest(
                    id = dspId,
                    dspName = dspName.ifEmpty { existingDsp?.dspName ?: "" },
                    ownerName = ownerName.ifEmpty { existingDsp?.ownerName ?: "" },
                    phone = phone.ifEmpty { existingDsp?.phone ?: "" },
                    droneModel = droneModel.ifEmpty { existingDsp?.droneModel ?: "" },
                    ratePerAcre = if (rate > 0) rate else (existingDsp?.ratePerAcre ?: 0.0),
                    latitude = if (operatorLatitude != 0.0) operatorLatitude else (existingDsp?.latitude ?: 0.0),
                    longitude = if (operatorLongitude != 0.0) operatorLongitude else (existingDsp?.longitude ?: 0.0),
                    fcmToken = existingDsp?.fcmToken,
                    rating = existingDsp?.rating ?: 0.0f,
                    jobsCompleted = existingDsp?.jobsCompleted ?: 0,
                    photoUrl = currentPhotoUrl ?: existingDsp?.photoUrl
                )

                val response = RetrofitClient.api.saveDspProfile(request)
                if (response.isSuccessful) {
                    if (!silent) {
                        Toast.makeText(requireContext(), "✅ " + getString(R.string.save), Toast.LENGTH_SHORT).show()
                        binding.tvDspName.text = dspName
                        binding.tvPhone.text = "+91 $phone"
                        binding.tvAvatarInitial.text = dspName.trim().firstOrNull()?.uppercase() ?: "🚁"
                        hideEditForm()
                    }
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                if (!silent) {
                    Toast.makeText(requireContext(), getString(R.string.error), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), getString(R.string.could_not_save_photo, e.message), Toast.LENGTH_SHORT).show()
                }
                android.util.Log.e("PROFILE_SAVE", "Error: ${e.message}")
            } finally {
                if (!silent) {
                    binding.btnSaveProfile.text = getString(R.string.save)
                    binding.btnSaveProfile.isEnabled = true
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val auth = FirebaseAuth.getInstance()
        val dspId = auth.currentUser?.uid ?: ""

        // Load data from Postgres
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getDspDetails(dspId)
                if (response.isSuccessful) {
                    val dsp = response.body()
                    if (dsp != null) {
                        val dspName = dsp.dspName ?: "Suresh Drones Services"
                        val ownerName = dsp.ownerName ?: ""
                        val phone = dsp.phone ?: ""
                        val droneModel = dsp.droneModel ?: ""
                        val rate = dsp.ratePerAcre ?: 0.0
                        operatorLatitude = dsp.latitude ?: 0.0
                        operatorLongitude = dsp.longitude ?: 0.0
                        currentPhotoUrl = dsp.photoUrl

                        binding.tvDspName.text = dspName
                        binding.tvPhone.text = if (phone.isNotEmpty()) "+91 $phone" else ""
                        binding.tvAvatarInitial.text = dspName.trim().firstOrNull()?.uppercase() ?: "🚁"
                        showAvatarImage(currentPhotoUrl)

                        binding.etOperatorName.setText(dspName)
                        binding.etOwnerName.setText(ownerName)
                        binding.etMobileNumber.setText(phone)
                        binding.etDroneModel.setText(droneModel)
                        binding.etRatePerAcre.setText(rate.toString())

                        if (operatorLatitude != 0.0) {
                            binding.tvLocationStatus.visibility = View.VISIBLE
                            binding.tvLocationStatus.text = getString(R.string.loc_captured_auto)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PROFILE_LOAD", "Error: ${e.message}")
            }
        }

        binding.avatarContainer.setOnClickListener {
            showAvatarPicker()
        }

        binding.btnSettings.setOnClickListener {
            showSettingsPanel(dspId)
        }

        binding.btnEditProfile.setOnClickListener {
            showEditForm()
        }

        binding.btnCancelEdit.setOnClickListener {
            hideEditForm()
        }

        binding.btnUpdateLocation.setOnClickListener {
            captureLocation()
        }

        binding.btnSaveProfile.setOnClickListener {
            saveProfile()
        }

        binding.btnLanguage.setOnClickListener {
            startActivity(Intent(requireContext(), LanguageActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            captureLocation()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
