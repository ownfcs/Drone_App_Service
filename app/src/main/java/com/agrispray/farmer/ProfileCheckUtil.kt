package com.agrispray.farmer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ProfileCheckUtil {

    // Check if farmer has completed profile using PostgreSQL
    fun isProfileComplete(
        uid: String,
        onResult: (Boolean) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.api.getProfile(uid)
                if (response.isSuccessful) {
                    val user = response.body()
                    val name = user?.name ?: ""
                    val state = user?.state ?: ""
                    val district = user?.district ?: ""

                    val isComplete = name.isNotEmpty() &&
                            state.isNotEmpty() &&
                            !state.contains("Select", ignoreCase = true) &&
                            district.isNotEmpty() &&
                            !district.contains("Select", ignoreCase = true)
                    
                    withContext(Dispatchers.Main) {
                        onResult(isComplete)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onResult(false)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PROFILE_CHECK", "Postgres check failed: ${e.message}")
                withContext(Dispatchers.Main) {
                    onResult(false)
                }
            }
        }
    }
}
