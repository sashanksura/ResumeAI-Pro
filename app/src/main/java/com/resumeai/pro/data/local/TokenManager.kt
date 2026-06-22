package com.resumeai.pro.data.local

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

object TokenManager {

    fun init(context: Context) {
        // No-op for Firebase migration; FirebaseApp manages its own initialization.
    }

    fun saveSession(token: String, refreshToken: String?, userId: String, email: String) {
        // No-op since Firebase SDK automatically manages session persistence on Android.
    }

    fun getToken(): String? {
        return if (isLoggedIn()) "firebase_token" else null
    }

    fun getUserId(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    fun getEmail(): String? {
        return FirebaseAuth.getInstance().currentUser?.email
    }

    fun isLoggedIn(): Boolean {
        return FirebaseAuth.getInstance().currentUser != null
    }

    fun saveCodeVerifier(verifier: String) {
        // No-op for PKCE OAuth flow under Firebase
    }

    fun getCodeVerifier(): String? {
        return null
    }

    fun clearCodeVerifier() {
        // No-op
    }

    fun clearSession() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}
    }
}
