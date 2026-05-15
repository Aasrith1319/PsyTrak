package com.psytrak.app.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.psytrak.app.model.MoodLog
import com.psytrak.app.model.UserProfile
import com.psytrak.app.model.WellnessScore
import kotlinx.coroutines.tasks.await

class FirebaseRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val currentUserId: String? get() = auth.currentUser?.uid

    // ──────────────────────────────────────────
    // AUTH
    // ──────────────────────────────────────────

    suspend fun signUp(email: String, password: String): Result<String> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        result.user?.uid ?: throw Exception("User ID is null")
    }

    suspend fun login(email: String, password: String): Result<String> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        result.user?.uid ?: throw Exception("User ID is null")
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email).await()
    }

    fun logout() = auth.signOut()

    fun isLoggedIn(): Boolean = auth.currentUser != null

    // ──────────────────────────────────────────
    // USER PROFILE
    // ──────────────────────────────────────────

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = runCatching {
        db.collection("users")
            .document(profile.uid)
            .set(profile)
            .await()
    }

    suspend fun getUserProfile(uid: String): Result<UserProfile?> = runCatching {
        val snapshot = db.collection("users").document(uid).get().await()
        snapshot.toObject(UserProfile::class.java)
    }

    // ──────────────────────────────────────────
    // MOOD LOGS
    // ──────────────────────────────────────────

    suspend fun syncMoodLog(moodLog: MoodLog): Result<Unit> = runCatching {
        val uid = currentUserId ?: throw Exception("Not authenticated")
        db.collection("users").document(uid)
            .collection("mood_logs")
            .document(moodLog.dateKey)
            .set(moodLog)
            .await()
    }

    suspend fun fetchMoodLogs(uid: String): Result<List<MoodLog>> = runCatching {
        val snapshot = db.collection("users").document(uid)
            .collection("mood_logs")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(30)
            .get().await()
        snapshot.toObjects(MoodLog::class.java)
    }

    // ──────────────────────────────────────────
    // WELLNESS SCORES
    // ──────────────────────────────────────────

    suspend fun syncWellnessScore(score: WellnessScore): Result<Unit> = runCatching {
        val uid = currentUserId ?: throw Exception("Not authenticated")
        db.collection("users").document(uid)
            .collection("wellness_history")
            .document(score.dateKey)
            .set(score)
            .await()
    }

    suspend fun fetchWellnessHistory(uid: String): Result<List<WellnessScore>> = runCatching {
        val snapshot = db.collection("users").document(uid)
            .collection("wellness_history")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(30)
            .get().await()
        snapshot.toObjects(WellnessScore::class.java)
    }
}
