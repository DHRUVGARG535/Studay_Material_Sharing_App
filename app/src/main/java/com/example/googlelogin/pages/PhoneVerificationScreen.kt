package com.example.googlelogin.pages

import GoogleAuthClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import com.example.googlelogin.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PhoneVerificationScreen(
    googleAuthClient: GoogleAuthClient,
    navController: NavController,
    onVerificationSuccess: () -> Unit
) {
    val activity = LocalContext.current as ComponentActivity

    // States for user inputs and UI controls
    var phoneNumber by remember { mutableStateOf("+91") }
    var verificationCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var isCodeSent by remember { mutableStateOf(false) }
    var resendAvailable by remember { mutableStateOf(false) }
    var countdown by remember { mutableStateOf(30) } // Countdown for resend button

    // Phone number and verification code validation functions
    fun isValidPhoneNumber(phone: String): Boolean = phone.matches(Regex("^[+]?\\d{10,13}\$"))
    fun isValidVerificationCode(code: String): Boolean = code.length == 6 && code.all { it.isDigit() }

    // Countdown timer logic to enable resend button after a delay
    LaunchedEffect(isCodeSent) {
        if (isCodeSent) {
            resendAvailable = false
            countdown = 30
            while (countdown > 0) {
                delay(1000L) // 1-second interval
                countdown-- // Decrement countdown
            }
            resendAvailable = true // Enable resend button
        }
    }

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
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Phone Verification",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Phone Number", color = Color.White) },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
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

            Spacer(modifier = Modifier.height(12.dp))

            if (isCodeSent) {
                OutlinedTextField(
                    value = verificationCode,
                    onValueChange = { verificationCode = it },
                    label = { Text("Enter Verification Code", color = Color.White) },
                    keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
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
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                if (!isCodeSent) {
                    Button(
                        onClick = {
                            if (isValidPhoneNumber(phoneNumber)) {
                                loading = true
                                activity.lifecycleScope.launch {
                                    googleAuthClient.sendVerificationCode(phoneNumber, activity)
                                        .collect { response ->
                                            loading = false
                                            message = when (response) {
                                                is AuthResponse.CodeSent -> {
                                                    isCodeSent = true
                                                    "Verification code sent!"
                                                }
                                                is AuthResponse.Error -> "Error: ${response.message}"
                                                else -> "Unexpected response. Please try again."
                                            }
                                        }
                                }
                            } else {
                                message = "Invalid phone number format."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White
                        )
                    ) {
                        Text("Send Verification Code", color = MaterialTheme.colorScheme.primary)
                    }
                } else {

                    Button(
                        onClick = {
                            if (isValidVerificationCode(verificationCode)) {
                                loading = true
                                activity.lifecycleScope.launch {
                                    googleAuthClient.verifyCode(verificationCode)
                                        .collect { response ->
                                            loading = false
                                            message = when (response) {
                                                is AuthResponse.Success -> {
                                                    onVerificationSuccess()
                                                    "Phone verification successful!"
                                                }
                                                is AuthResponse.Error -> "Error: ${response.message}"
                                                else -> "Unexpected response. Please try again."
                                            }
                                        }
                                }
                            } else {
                                message = "Invalid verification code format."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White
                        )
                    ) {
                        Text("Verify Code", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isCodeSent) {
                if (!resendAvailable) {
                    Text(
                        text = "Resend the code in $countdown seconds",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Button(
                        onClick = {
                            if (isValidPhoneNumber(phoneNumber)) {
                                loading = true
                                activity.lifecycleScope.launch {
                                    googleAuthClient.sendVerificationCode(phoneNumber, activity)
                                        .collect { response ->
                                            loading = false
                                            message = when (response) {
                                                is AuthResponse.CodeSent -> {
                                                    resendAvailable = false
                                                    countdown = 30 // Restart timer
                                                    "Verification code resent!"
                                                }
                                                is AuthResponse.Error -> "Error: ${response.message}"
                                                else -> "Unexpected response. Please try again."
                                            }
                                        }
                                }
                            } else {
                                message = "Invalid phone number format."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White
                        )
                    ) {
                        Text("Resend Code", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Already have an account? Sign In",
                modifier = Modifier
                    .padding(top = 16.dp)
                    .clickable { navController.navigate("signIn") },
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )

            Text(text = message, color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
    }
}
