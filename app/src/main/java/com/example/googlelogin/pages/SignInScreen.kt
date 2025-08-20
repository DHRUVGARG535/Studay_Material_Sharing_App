package com.example.googlelogin.pages

import GoogleAuthClient
import AuthResponse
import android.widget.ImageButton
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import com.example.googlelogin.R
import kotlinx.coroutines.launch

@Composable
fun SignInScreen(
    googleAuthClient: GoogleAuthClient,
    navController: NavController,
    onSignInSuccess: (Boolean) -> Unit
) {
    val activity = LocalContext.current as ComponentActivity

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("+91") }
    var verificationCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isCodeSent by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var loadingGoogleSignIn by remember { mutableStateOf(false) }



    fun isValidEmail(email: String): Boolean = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    fun isValidPassword(password: String): Boolean = password.length >= 8
    fun isValidPhoneNumber(phone: String): Boolean = phone.matches(Regex("^[+]?\\d{10,13}\$"))
    fun isValidVerificationCode(code: String): Boolean = code.length == 6 && code.all { it.isDigit() }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.g46fz9),
            contentDescription = "Background Image",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Welcome!",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email", color = Color.White) },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.White,
                    unfocusedIndicatorColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password", color = Color.White) },
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.White,
                    unfocusedIndicatorColor = Color.White
                ),
                trailingIcon = {
                    if (password.isNotEmpty()) {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        val visibilityIcon =
                            if (isPasswordVisible)R.drawable.eye_slash_regular else R.drawable.eye_regular
                        Icon(
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                            painter = painterResource(id = visibilityIcon),
                            contentDescription = if (isPasswordVisible) "Hide Password" else "Show Password"
                        )
                    }
                        }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    when {
                        email.isBlank() || password.isBlank() -> message = "Please enter both email and password."
                        !isValidEmail(email) -> message = "Invalid email format."
                        !isValidPassword(password) -> message = "Password must be at least 8 characters."
                    else-> {
                        activity.lifecycleScope.launch {
                            googleAuthClient.loginWithEmail(email, password).collect { response ->
                                message = when (response) {
                                    is AuthResponse.Success -> {
                                        onSignInSuccess(true)
                                        "Logged in successfully!"
                                    }

                                    is AuthResponse.Error -> "Error: ${response.message}"
                                    else -> "Unexpected response. Please try again."
                                }
                            }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White
                )
            ) {
                Text(
                    "Login",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Text(
                text = "Forgot Password?",
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { showForgotPasswordDialog = true }, // Show the dialog when clicked
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )

            // Forgot Password Dialog
            if (showForgotPasswordDialog) {
                ForgotPasswordDialog(
                    email = email,
                    onDismiss = { showForgotPasswordDialog = false },
                    onResetPassword = { enteredEmail ->
                        activity.lifecycleScope.launch {
                            googleAuthClient.resetPassword(enteredEmail).collect { response ->
                                message = when (response) {
                                    is AuthResponse.Success -> "Password reset email sent!"
                                    is AuthResponse.Error -> "Error: ${response.message}"
                                    else -> "Unexpected response. Please try again."
                                }
                            }
                            showForgotPasswordDialog = false
                        }
                    }
                )
            }



            Spacer(modifier = Modifier.height(16.dp))

            Text(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                text = "Or Continue With",
                color = Color.White
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                // First Image Button
                Button(onClick = {
                    navController.navigate("phoneVerification")
                                 }
                    ,colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White
                )) {
                    Image(
                        painter = painterResource(id = R.drawable.phone),
                        contentDescription = "First Button",
                        modifier = Modifier.size(48.dp)
                    )
                }


                Spacer(modifier = Modifier.width(16.dp))

                // Second Image Button
                Button(onClick = {  loadingGoogleSignIn = true
                    activity.lifecycleScope.launch {
                        val signInResult = googleAuthClient.signIn(activity)
                        loadingGoogleSignIn = false
                        onSignInSuccess(signInResult)
                    } },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White
                    )

                    ) {
                    if (loadingGoogleSignIn) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img),
                            contentDescription = "Second Button",
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }


            Text(
                text = "Don't have any account? Sign Up",
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable { navController.navigate("createAccount") },
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Text(text = message, fontSize = 12.sp, color = Color.White)
        }
    }
}

@Composable
fun ForgotPasswordDialog(
    email: String,
    onDismiss: () -> Unit,
    onResetPassword: (String) -> Unit
) {
    var enteredEmail by remember { mutableStateOf(email) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = { onResetPassword(enteredEmail) }) {
                Text("Send Reset Email")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        title = { Text("Forgot Password") },
        text = {
            Column {
                Text("Enter your email to receive a password reset link.")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = enteredEmail,
                    onValueChange = { enteredEmail = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    )
                )
            }
        }
    )
}