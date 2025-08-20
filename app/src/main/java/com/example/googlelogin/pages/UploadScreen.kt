package com.example.googlelogin.pages

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun UploadMaterialScreen() {
    var fileName by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("Select Subject") }
    var customSubject by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadMessage by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    val subjects = remember { mutableStateListOf(
        "Database Management System",
        "Web Application Development",
        "Probability and Statistics",
        "Digital Logic Design",
        "Python Programming",
        "Career Skills",
        "Other"
    )}

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri -> fileUri = uri }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                Text(
                    text = "Upload Study Material",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Subject Dropdown
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = true }
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedSubject,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Dropdown Icon",
                            tint = Color.Black
                        )
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier
                            .width(300.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp)
                            )
                    ) {
                        subjects.forEach { subject ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = subject,
                                        color = if (subject == selectedSubject) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (subject == selectedSubject) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedSubject = subject
                                    expanded = false
                                    // Clear custom subject if "Other" is not selected
                                    if (subject != "Other") customSubject = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            )
                            if (subject != subjects.last()) {
                                Divider(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }

                // Show custom subject text field if "Other" is selected
                if (selectedSubject == "Other") {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = customSubject,
                        onValueChange = { customSubject = it },
                        label = { Text("Enter Subject Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { filePickerLauncher.launch("*/*") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUploading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = if (fileUri != null) "File Selected" else "Select File")
                }

                Spacer(modifier = Modifier.height(20.dp))
                val context = LocalContext.current
                Button(

                    onClick = {
                        if (fileUri != null && fileName.isNotBlank() && (selectedSubject != "Select Subject" || customSubject.isNotBlank())) {
                            coroutineScope.launch {
                                isUploading = true
                                val subject = if (selectedSubject == "Other") {
                                    // Add custom subject to the list if it doesn't already exist
                                    if (customSubject.isNotBlank() && !subjects.contains(customSubject)) {
                                        subjects.add(customSubject)
                                    }
                                    customSubject
                                } else selectedSubject
                               // Get context
                                uploadFileToFirebase(context, fileUri, fileName, subject) { message ->
                                    isUploading = false
                                    uploadMessage = message
                                    if (message.contains("successfully")) {
                                        // Reset fields on successful upload
                                        fileUri = null
                                        fileName = ""
                                        selectedSubject = "Select Subject"
                                        customSubject = ""
                                    }
                                }
                            }
                        } else {
                            uploadMessage = "Please select a file, enter a name, and choose a subject."
                        }
                    },
                    enabled = !isUploading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = if (isUploading) "Uploading..." else "Upload File")
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (uploadMessage.isNotEmpty()) {
                    Text(
                        text = uploadMessage,
                        color = if (uploadMessage.contains("successfully")) Color.Black else Color.Red,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

suspend fun uploadFileToFirebase(
    context: Context,  // Add context parameter
    fileUri: Uri?,
    fileName: String,
    subject: String,
    onResult: (String) -> Unit
) {
    if (fileUri == null) {
        onResult("File selection failed")
        return
    }

    // Get the file extension from the URI
    val fileExtension = getFileExtension(context, fileUri)  // Pass context here

    // Modify the fileName to include its extension
    val fileNameWithExtension = "$fileName.$fileExtension"

    // Reference to Firebase storage with the new file name
    val storageRef = Firebase.storage.reference.child("study_materials/$subject/$fileNameWithExtension")

    try {
        storageRef.putFile(fileUri).await()
        val downloadUrl = storageRef.downloadUrl.await()
        onResult("File uploaded successfully!")
        Log.d("Upload", "File uploaded successfully!")
    } catch (e: Exception) {
        onResult("Failed to upload file: ${e.localizedMessage}")
    }
}

fun getFileExtension(context: Context, uri: Uri): String {
    return try {
        val mimeType = context.contentResolver.getType(uri)
        mimeType?.substringAfter("/") ?: "unknown" // Return extension if available, otherwise "unknown"
    } catch (e: Exception) {
        "unknown" // Fallback if there is an error
    }
}


