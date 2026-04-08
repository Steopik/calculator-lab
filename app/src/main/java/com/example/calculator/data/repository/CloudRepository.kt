package com.example.calculator.data.repository

import com.example.calculator.data.model.HistoryEntry
import com.example.calculator.data.model.ThemeConfig
import com.google.firebase.firestore.FirebaseFirestore

class CloudRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun saveTheme(uid: String, config: ThemeConfig, onDone: (Result<Unit>) -> Unit) {
        val data = mapOf(
            "primaryColor" to config.primaryColor,
            "darkMode" to config.darkMode,
            "updatedAt" to System.currentTimeMillis()
        )
        firestore.collection("users").document(uid)
            .collection("settings").document("theme")
            .set(data)
            .addOnSuccessListener { onDone(Result.success(Unit)) }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun loadTheme(uid: String, onDone: (Result<ThemeConfig>) -> Unit) {
        firestore.collection("users").document(uid)
            .collection("settings").document("theme")
            .get()
            .addOnSuccessListener { doc ->
                val config = ThemeConfig(
                    primaryColor = (doc.getLong("primaryColor") ?: 0xFF2563EB.toLong()).toInt(),
                    darkMode = doc.getBoolean("darkMode") ?: true
                )
                onDone(Result.success(config))
            }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun addHistory(uid: String, entry: HistoryEntry, onDone: (Result<Unit>) -> Unit) {
        firestore.collection("users").document(uid)
            .collection("history")
            .add(entry)
            .addOnSuccessListener { onDone(Result.success(Unit)) }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun loadHistory(uid: String, onDone: (Result<List<HistoryEntry>>) -> Unit) {
        firestore.collection("users").document(uid)
            .collection("history")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(30)
            .get()
            .addOnSuccessListener { snapshot ->
                val items = snapshot.documents.mapNotNull { it.toObject(HistoryEntry::class.java) }
                onDone(Result.success(items))
            }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun saveMessagingToken(uid: String, token: String) {
        val data = mapOf("fcmToken" to token, "updatedAt" to System.currentTimeMillis())
        firestore.collection("users").document(uid)
            .collection("settings").document("device")
            .set(data)
    }
}
