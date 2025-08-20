import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class GoogleAuthClient(private val context: Context) {
    private val tag = "GoogleAuthClient: "
    private val credentialManager = CredentialManager.create(context)
    private val firebaseAuth = FirebaseAuth.getInstance()

    // Callback for phone verification events
    private var verificationCallback: PhoneAuthProvider.OnVerificationStateChangedCallbacks? = null
    private var verificationId: String? = null

    fun isSignedIn(): Boolean {
        if (firebaseAuth.currentUser != null) {
            println(tag + "already signed in")
            return true
        }
        return false
    }

    // Accept `Activity` as the parameter for `signIn` and pass it to `buildCredentialRequest`
    suspend fun signIn(activity: Activity): Boolean {
        if (isSignedIn()) {
            return true
        }

        try {
            val result = buildCredentialRequest(activity)
            return handleSignIn(result)
        } catch (e: Exception) {
            e.printStackTrace()
            if (e is CancellationException) throw e

            println(tag + "signIn error: ${e.message}")
            return false
        }
    }

    private suspend fun handleSignIn(result: GetCredentialResponse): Boolean {
        val credential = result.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            try {
                val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                println(tag + "name : ${tokenCredential.displayName}")
                println(tag + "email : ${tokenCredential.id}")
                println(tag + "photo : ${tokenCredential.profilePictureUri}")

                val authCredential = GoogleAuthProvider.getCredential(
                    tokenCredential.idToken, null
                )

                val authResult = firebaseAuth.signInWithCredential(authCredential).await()
                return authResult.user != null

            } catch (e: GoogleIdTokenParsingException) {
                println(tag + "GoogleIdTokenParsingException: ${e.message}")
                return false
            }
        } else {
            println(tag + "credential is not GoogleIdTokenCredential")
            return false
        }
    }

    // Modify `buildCredentialRequest` to use `Activity` context
    private suspend fun buildCredentialRequest(activity: Activity): GetCredentialResponse {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(
                        "444461974499-69s55k12t4ktunu3hud2mub11oov5vv7.apps.googleusercontent.com"
                    )
                    .setAutoSelectEnabled(false)
                    .build()
            )
            .build()
        return credentialManager.getCredential(request = request, context = activity)
    }

    private val auth = FirebaseAuth.getInstance()

    fun createAccountWithEmail(email: String, password: String): Flow<AuthResponse> = callbackFlow {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    trySend(AuthResponse.Success)
                } else {
                    trySend(AuthResponse.Error(message = task.exception?.message ?: "Unknown error"))
                }
            }
        awaitClose {}
    }

    fun loginWithEmail(email: String, password: String): Flow<AuthResponse> = callbackFlow {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener {
                if (it.isSuccessful) {
                    trySend(AuthResponse.Success)
                } else {
                    trySend(AuthResponse.Error(message = it.exception?.message ?: "Unknown error"))
                }
            }
        awaitClose {}
    }

    // Send verification code to the specified phone number
    fun sendVerificationCode(phoneNumber: String, activity: Activity): Flow<AuthResponse> = callbackFlow {
        verificationCallback = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                // Auto-retrieval succeeded, complete sign-in directly
                trySend(AuthResponse.Success)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                // Verification failed
                trySend(AuthResponse.Error(e.message ?: "Verification failed"))
            }

            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                // Verification code sent, save verificationId for later verification
                this@GoogleAuthClient.verificationId = verificationId
                trySend(AuthResponse.CodeSent)
            }
        }

        val options = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(verificationCallback!!)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
        awaitClose { verificationCallback = null }
    }

    // Verify the code entered by the user
    fun verifyCode(code: String): Flow<AuthResponse> = callbackFlow {
        val credential = verificationId?.let { PhoneAuthProvider.getCredential(it, code) }
        if (credential != null) {
            firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        trySend(AuthResponse.Success)
                    } else {
                        trySend(AuthResponse.Error(task.exception?.message ?: "Verification failed"))
                    }
                }
        } else {
            trySend(AuthResponse.Error("Verification ID not found"))
        }
        awaitClose {}
    }
    suspend fun resetPassword(email: String): Flow<AuthResponse> = flow {
        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email).await()
            emit(AuthResponse.Success)
        } catch (e: Exception) {
            emit(AuthResponse.Error(e.message ?: "Failed to send reset email"))
        }
    }
    suspend fun signOut() {
        credentialManager.clearCredentialState(
            ClearCredentialStateRequest()
        )
        firebaseAuth.signOut()
    }

}

interface AuthResponse {
    data object Success : AuthResponse
    data object CodeSent : AuthResponse  // New status for code sent
    data class Error(val message: String) : AuthResponse
}
