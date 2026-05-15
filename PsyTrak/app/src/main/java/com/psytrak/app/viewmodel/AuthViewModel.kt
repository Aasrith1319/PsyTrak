package com.psytrak.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.psytrak.app.data.repository.MainRepository
import com.psytrak.app.model.UserProfile
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MainRepository(application)

    private val _authState = MutableLiveData<AuthState>()
    val authState: LiveData<AuthState> = _authState

    fun isLoggedIn() = repo.isLoggedIn()

    fun login(email: String, password: String) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            repo.login(email, password)
                .onSuccess { uid ->
                    _authState.value = AuthState.Success(uid)
                    com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                        val currentUserUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                        if (currentUserUid != null && token != null) {
                            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("users")
                                .document(currentUserUid)
                                .update("fcmToken", token)
                        }
                    }
                }
                .onFailure { e ->
                    _authState.value = AuthState.Error(e.message ?: "Login failed")
                }
        }
    }

    fun signUp(email: String, password: String, name: String) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            repo.signUp(email, password)
                .onSuccess { uid ->
                    val profile = UserProfile(
                        uid = uid,
                        name = name,
                        email = email
                    )
                    repo.saveProfile(profile)
                    _authState.value = AuthState.Success(uid)
                }
                .onFailure { e ->
                    _authState.value = AuthState.Error(e.message ?: "Sign up failed")
                }
        }
    }

    fun sendPasswordReset(email: String) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            repo.sendPasswordReset(email)
                .onSuccess { _authState.value = AuthState.ResetEmailSent }
                .onFailure { e ->
                    _authState.value = AuthState.Error(e.message ?: "Failed to send reset email")
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _authState.value = AuthState.LoggedOut
        }
    }

    sealed class AuthState {
        object Loading : AuthState()
        object LoggedOut : AuthState()
        object ResetEmailSent : AuthState()
        data class Success(val uid: String) : AuthState()
        data class Error(val message: String) : AuthState()
    }
}
