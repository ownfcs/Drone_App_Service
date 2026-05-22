package com.agrispray.farmer

import com.google.firebase.firestore.FirebaseFirestore

object ProfileCheckUtil {

    // Check if farmer has completed profile
    fun isProfileComplete(
        uid: String,
        onResult: (Boolean) -> Unit
    ) {
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    val name     = doc.getString("name")     ?: ""
                    val state    = doc.getString("state")    ?: ""
                    val district = doc.getString("district") ?: ""

                    // Profile is complete if name + state + district filled
                    val isComplete = name.isNotEmpty() &&
                            state.isNotEmpty() &&
                            !state.contains("Select", ignoreCase = true) &&
                            district.isNotEmpty() &&
                            !district.contains("Select", ignoreCase = true)
                    onResult(isComplete)
                } else {
                    // No profile document = not complete
                    onResult(false)
                }
            }
            .addOnFailureListener {
                onResult(false)
            }
    }
}