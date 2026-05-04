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
                            state != "Select State" &&
                            district.isNotEmpty() &&
                            district != "Select District"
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