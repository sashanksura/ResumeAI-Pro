package com.resumeai.pro.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.resumeai.pro.data.local.TokenManager
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {

    // ── Email Auth ────────────────────────────────────────────────────────────

    suspend fun signInWithEmail(email: String, password: String): Result<Unit> {
        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val user = authResult.user ?: return Result.failure(Exception("Sign in failed: User is null"))
            syncUserProfile(user.uid, email)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Sign-in failed"))
        }
    }

    suspend fun signUpWithEmail(email: String, password: String): Result<Unit> {
        android.util.Log.d("AuthRepository", "signUpWithEmail: Starting signup flow for email: $email")
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            val user = authResult.user ?: return Result.failure(Exception("Sign up failed: User is null"))
            android.util.Log.d("AuthRepository", "signUpWithEmail: User created successfully. UID: ${user.uid}")
            try {
                android.util.Log.d("AuthRepository", "signUpWithEmail: Sending verification email to ${user.email}...")
                user.sendEmailVerification().await()
                android.util.Log.d("AuthRepository", "signUpWithEmail: Verification email sent successfully.")
            } catch (e: Exception) {
                android.util.Log.e("AuthRepository", "signUpWithEmail: Failed to send verification email: ${e.message}", e)
                throw Exception("Sign-up succeeded, but failed to send verification email: ${e.localizedMessage}")
            }
            syncUserProfile(user.uid, email)
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "signUpWithEmail: Signup exception: ${e.message}", e)
            Result.failure(Exception(e.localizedMessage ?: "Sign-up failed"))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        android.util.Log.d("AuthRepository", "sendPasswordResetEmail: Requesting reset email for: $email")
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            android.util.Log.d("AuthRepository", "sendPasswordResetEmail: Reset email sent successfully.")
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "sendPasswordResetEmail: Failed to send reset email: ${e.message}", e)
            Result.failure(Exception(e.localizedMessage ?: "Password reset failed"))
        }
    }

    /** Keep this for compilation compatibility with legacy UI flow; returns success automatically. */
    suspend fun verifyEmailOtp(email: String, otp: String): Result<Unit> {
        return Result.success(Unit)
    }

    // ── Google OAuth (Firebase Provider flow) ─────────────────────────────────

    /**
     * Start the native Firebase Google sign in flow by opening Chrome Custom Tabs.
     */
    suspend fun startGoogleSignIn(activity: android.app.Activity): Result<Unit> {
        return try {
            val provider = com.google.firebase.auth.OAuthProvider.newBuilder("google.com")
            val authResult = firebaseAuth.startActivityForSignInWithProvider(activity, provider.build()).await()
            val user = authResult.user ?: return Result.failure(Exception("Google Sign-in failed: User is null"))
            syncUserProfile(user.uid, user.email ?: "")
            Result.success(Unit)
        } catch (e: Exception) {
            val friendlyMsg = when {
                e.message?.contains("cancelled", ignoreCase = true) == true ||
                e.message?.contains("canceled", ignoreCase = true) == true -> "Google Sign-In was cancelled by user."
                e.message?.contains("network", ignoreCase = true) == true -> "Network connection failed. Please check your internet connection and try again."
                e.message?.contains("conflict", ignoreCase = true) == true -> "An account conflict occurred. Please try a different login method."
                else -> e.localizedMessage ?: "Google Sign-In failed. Please try again."
            }
            Result.failure(Exception(friendlyMsg))
        }
    }

    /** Keep for compilation compatibility. Deprecated in favor of startGoogleSignIn(activity). */
    suspend fun getGoogleOAuthUrl(): Result<String> {
        return Result.failure(Exception("Deprecated flow. Use activity-based Google sign in."))
    }

    /** Keep for compilation compatibility. */
    suspend fun handleGoogleOAuthCallback(code: String): Result<Unit> {
        return Result.success(Unit)
    }

    // ── Sign Out ──────────────────────────────────────────────────────────────

    suspend fun signOut(): Result<Unit> {
        return try {
            firebaseAuth.signOut()
            TokenManager.clearSession()
            Result.success(Unit)
        } catch (e: Exception) {
            TokenManager.clearSession()
            Result.success(Unit)
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private suspend fun syncUserProfile(userId: String, email: String) {
        try {
            val userDoc = firestore.collection("users").document(userId)
            val snapshot = userDoc.get().await()
            if (!snapshot.exists()) {
                val data = mapOf(
                    "id" to userId,
                    "email" to email,
                    "displayName" to email.substringBefore("@"),
                    "photoUrl" to null,
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "lastActive" to com.google.firebase.Timestamp.now()
                )
                userDoc.set(data).await()
            } else {
                userDoc.update("lastActive", com.google.firebase.Timestamp.now()).await()
            }
        } catch (_: Exception) {}
    }
}
