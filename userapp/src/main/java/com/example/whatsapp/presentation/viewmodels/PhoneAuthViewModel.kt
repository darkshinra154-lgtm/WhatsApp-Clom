package com.example.whatsapp.presentation.viewmodels

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.whatsapp.models.PhoneAuthUser
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.database.FirebaseDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

import android.util.Base64
import android.util.Patterns
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

@HiltViewModel
class PhoneAuthViewModel @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val database: FirebaseDatabase

) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Ideal)
    val authState = _authState.asStateFlow()

    private val userRef = database.reference.child("users")


    // fun for send verification code
    fun sendVerificationCode(phoneNumber: String, activity: Activity) {

        _authState.value = AuthState.Loading

        val option = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                super.onCodeSent(id, token)
                Log.d("PhoneAuth", "onCodeSend triggered. varification ID: $id")
                _authState.value = AuthState.CodeSent(verificationId = id)
            }

            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signWithCredential(credential, context = activity)
            }

            override fun onVerificationFailed(exception: FirebaseException) {
                Log.e("PhoneAuth", "Verification Failed: ${exception.message}")
                _authState.value = AuthState.Error(mapAuthError(exception, "Phone verification failed"))
            }
        }

        val phoneAuthOptions = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(option)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(phoneAuthOptions)
    }

    fun signUpWithEmail(email: String, password: String, confirmPassword: String, context: Context) {
        val trimmedEmail = email.trim()
        when {
            trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                _authState.value = AuthState.Error("Please enter a valid email address.")
                return
            }
            password.length < 6 -> {
                _authState.value = AuthState.Error("Password must be at least 6 characters.")
                return
            }
            password != confirmPassword -> {
                _authState.value = AuthState.Error("Passwords do not match.")
                return
            }
        }

        _authState.value = AuthState.Loading
        firebaseAuth.createUserWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = firebaseAuth.currentUser
                    val authUser = PhoneAuthUser(
                        userId = user?.uid ?: "",
                        email = user?.email ?: trimmedEmail,
                        phoneNumber = user?.phoneNumber ?: ""
                    )
                    markUserAsSignedIn(context)
                    _authState.value = AuthState.Success(authUser, isNewUser = true)
                } else {
                    _authState.value = AuthState.Error(
                        mapAuthError(task.exception, "Could not create account. Please try again.")
                    )
                }
            }
    }

    fun signInWithEmail(email: String, password: String, context: Context) {
        val trimmedEmail = email.trim()
        when {
            trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                _authState.value = AuthState.Error("Please enter a valid email address.")
                return
            }
            password.isEmpty() -> {
                _authState.value = AuthState.Error("Please enter your password.")
                return
            }
        }

        _authState.value = AuthState.Loading
        firebaseAuth.signInWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = firebaseAuth.currentUser
                    val userId = user?.uid ?: ""
                    val authUser = PhoneAuthUser(
                        userId = userId,
                        email = user?.email ?: trimmedEmail,
                        phoneNumber = user?.phoneNumber ?: ""
                    )
                    markUserAsSignedIn(context)

                    if (userId.isNotEmpty()) {
                        userRef.child(userId).get()
                            .addOnSuccessListener { snapshot ->
                                val hasProfile = snapshot.exists() &&
                                    !(snapshot.child("name").value as? String).isNullOrBlank()
                                _authState.value = AuthState.Success(authUser, isNewUser = !hasProfile)
                            }
                            .addOnFailureListener {
                                _authState.value = AuthState.Success(authUser, isNewUser = false)
                            }
                    } else {
                        _authState.value = AuthState.Success(authUser, isNewUser = true)
                    }
                } else {
                    _authState.value = AuthState.Error(
                        mapAuthError(task.exception, "Sign in failed. Check your email and password.")
                    )
                }
            }
    }

    fun sendPasswordResetEmail(email: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _authState.value = AuthState.Error("Enter a valid email address first to reset your password.")
            return
        }

        _authState.value = AuthState.Loading
        firebaseAuth.sendPasswordResetEmail(trimmedEmail)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _authState.value = AuthState.PasswordResetSent(trimmedEmail)
                } else {
                    _authState.value = AuthState.Error(
                        mapAuthError(task.exception, "Could not send password reset email.")
                    )
                }
            }
    }

    fun continueAsGuest(context: Context) {
        val sharedPreferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        sharedPreferences.edit()
            .putBoolean("isGuestMode", true)
            .putBoolean("isSignedIn", false)
            .apply()
        _authState.value = AuthState.GuestSuccess
    }

    private fun mapAuthError(exception: Exception?, fallback: String): String {
        return when (exception) {
            is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
            is FirebaseAuthUserCollisionException -> "An account with this email already exists. Try signing in."
            is FirebaseAuthInvalidUserException -> "No account found with this email address."
            is FirebaseAuthInvalidCredentialsException -> "Invalid email or password. Please check and try again."
            is FirebaseNetworkException -> "Network error. Please check your internet connection."
            is FirebaseAuthException -> when (exception.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method is not enabled in Firebase Console yet."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please try again later."
                else -> exception.localizedMessage ?: fallback
            }
            else -> exception?.localizedMessage ?: fallback
        }
    }

    // fun for sign user or not
    private fun signWithCredential(credential: PhoneAuthCredential, context: Context) {

        _authState.value = AuthState.Loading

        firebaseAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {
                    val user = firebaseAuth.currentUser
                    val userId = user?.uid ?: ""
                    val phoneAuthUser = PhoneAuthUser(
                        userId = userId,
                        phoneNumber = user?.phoneNumber ?: "",
                        email = user?.email ?: ""
                    )

                    markUserAsSignedIn(context)
                    if (userId.isNotEmpty()) {
                        userRef.child(userId).get()
                            .addOnSuccessListener { snapshot ->
                                val hasProfile = snapshot.exists() &&
                                    !(snapshot.child("name").value as? String).isNullOrBlank()
                                _authState.value = AuthState.Success(phoneAuthUser, isNewUser = !hasProfile)
                            }
                            .addOnFailureListener {
                                _authState.value = AuthState.Success(phoneAuthUser, isNewUser = true)
                            }
                    } else {
                        _authState.value = AuthState.Success(phoneAuthUser, isNewUser = true)
                    }
                } else {
                    _authState.value = AuthState.Error(mapAuthError(task.exception, "Sign In Failed"))
                }
            }
    }

    // fun for user is signed in
    private fun markUserAsSignedIn(context: Context) {
        val sharedPreferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        sharedPreferences.edit()
            .putBoolean("isSignedIn", true)
            .putBoolean("isGuestMode", false)
            .apply()
    }

    // Public function to fetch user profile with callback
    fun getUserProfile(userId: String, callback: (PhoneAuthUser?) -> Unit) {
        val userRef = database.reference.child("users").child(userId)
        userRef.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                val userProfile = snapshot.getValue(PhoneAuthUser::class.java)
                callback(userProfile)
            } else {
                callback(null)
            }
        }.addOnFailureListener { error ->
            Log.e("PhoneAuth", "Profile fetch failed: ${error.message}")
            callback(null)
        }
    }

    // fun for verify otp
    fun verifyCode(otp: String, context: Context) {
        val currentAuthState = _authState.value

        if (currentAuthState !is AuthState.CodeSent || currentAuthState.verificationId.isEmpty()) {
            Log.e("PhoneAuth", "Attempting to Verify OTP Without a valid Verification ID")
            _authState.value = AuthState.Error("Verification not started or invalid ID")
            return
        }

        val credential = PhoneAuthProvider.getCredential(currentAuthState.verificationId, otp)
        signWithCredential(credential, context)
    }

    // fun for save user profile
    fun saveUserProfile(
        userId: String,
        name: String,
        status: String,
        profileImage: Bitmap?,
        phoneNumber: String = "",
        email: String = ""
    ) {
        if (userId.isBlank()) return

        val databaseRef = database.reference
        val encodedImage = profileImage?.let { convertBitmapToBase64(it) }
        val currentUser = Firebase.auth.currentUser
        val resolvedPhone = phoneNumber.trim().ifEmpty { currentUser?.phoneNumber ?: "" }
        val resolvedEmail = email.trim().ifEmpty { currentUser?.email ?: "" }
        val userProfile = PhoneAuthUser(
            userId = userId,
            name = name.trim(),
            status = status.trim(),
            phoneNumber = resolvedPhone,
            email = resolvedEmail,
            profileImage = encodedImage
        )

        databaseRef.child("users").child(userId).setValue(userProfile)
    }

    // fun for convert bitmap to base64
    private fun convertBitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    // fun for convert base64 to bitmap
    fun base64ToBitmap(base64String: String): Bitmap? {
        return try {
            val decodedByte = Base64.decode(base64String, Base64.DEFAULT)
            val inputStream: InputStream = ByteArrayInputStream(decodedByte)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            Log.e("PhoneAuthViewModel", "Error converting base64 to bitmap: ${e.message}")
            null
        }
    }

    // fun for reset auth state
    fun resetAuthState() {
        _authState.value = AuthState.Ideal
    }

    // fun for sign out
    fun signOut(context: Context) {
        firebaseAuth.signOut()
        val sharedPreferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        sharedPreferences.edit()
            .putBoolean("isSignedIn", false)
            .putBoolean("isGuestMode", false)
            .apply()
    }
}

sealed class AuthState {
    object Ideal : AuthState()
    object Loading : AuthState()
    data class CodeSent(val verificationId: String) : AuthState()
    data class Success(val user: PhoneAuthUser, val isNewUser: Boolean = true) : AuthState()
    object GuestSuccess : AuthState()
    data class PasswordResetSent(val email: String) : AuthState()
    data class Error(val message: String) : AuthState()
}


