package com.example.calculator.data.repository

import com.google.firebase.auth.FirebaseAuth

class AuthRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    fun ensureSignedIn(onResult: (Result<String>) -> Unit) {
        auth.currentUser?.uid?.let {
            onResult(Result.success(it))
            return
        }
        auth.signInAnonymously()
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: return@addOnSuccessListener onResult(Result.failure(IllegalStateException("No UID")))
                onResult(Result.success(uid))
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}
