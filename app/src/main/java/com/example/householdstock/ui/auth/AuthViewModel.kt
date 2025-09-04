package com.example.householdstock.ui.auth

import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {
    private val auth = Firebase.auth
    val user: FirebaseUser? get() = auth.currentUser

    suspend fun signIn(email: String, pass: String): FirebaseUser? =
        auth.signInWithEmailAndPassword(email, pass).await().user

    suspend fun signUp(email: String, pass: String): FirebaseUser? =
        auth.createUserWithEmailAndPassword(email, pass).await().user

    fun signOut() = auth.signOut()
}