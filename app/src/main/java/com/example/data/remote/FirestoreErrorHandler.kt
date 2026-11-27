package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String?
): String {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val currentUser = auth?.currentUser
    val payload = JSONObject().apply {
        put("error", exception.localizedMessage ?: exception.message ?: "Unknown Firestore error")
        put("operationType", operationType.name)
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", currentUser?.uid ?: "")
                put("email", currentUser?.email ?: "")
                put("emailVerified", currentUser?.isEmailVerified ?: false)
            }
        )
    }
    val json = payload.toString()
    Log.e("FirestoreError", json, exception)
    return json
}
