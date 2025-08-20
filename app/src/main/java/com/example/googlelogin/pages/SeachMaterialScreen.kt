package com.example.googlelogin.pages

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.googlelogin.R
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class SearchStudyMaterial(
    val title: String,
    val description: String,
    val subject: String,
    val fileUrl: String
)

@Composable
fun SearchMaterialScreen(
    searchMaterialsList: List<SearchStudyMaterial>,
    isLoading: Boolean,
    errorMessage: String?
) {
    val subjects = listOf(
        "All",
        "Database Management System",
        "Web Application Development",
        "Probability and Statistics",
        "Digital Logic Design",
        "Python Programming",
        "Career Skills"
    )
    var selectedSubject by remember { mutableStateOf("Select Subject") }
    var searchText by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // Filter materials based on selected subject and search text
    val filteredMaterials = searchMaterialsList.filter {
        (selectedSubject == "All" || selectedSubject == "Select Subject" || it.subject == selectedSubject) &&
                (searchText.isEmpty() || it.title.contains(searchText, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Dropdown for selecting subject
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(8.dp)
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = selectedSubject,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Dropdown Icon",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                subjects.forEach { subject ->
                    DropdownMenuItem(
                        text = { Text(subject) },
                        onClick = {
                            selectedSubject = subject
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search bar for keywords
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text("Search for materials") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else {
            errorMessage?.let {
                Text(
                    text = it,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodyLarge
                )
            } ?: LazyColumn {
                items(filteredMaterials) { material ->
                    SearchMaterialItem(material = material)
                    Divider(color = Color.Gray, thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
fun SearchMaterialItem(material: SearchStudyMaterial) {
    val context = LocalContext.current
    val fileType = getFileType(material.title)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Text(
            text = material.title.substringBefore("."),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = material.description,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
        Text(
            text = "Subject: ${material.subject}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            TextButton(
                onClick = { openFile(context, material.fileUrl, fileType) },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.eye),
                    contentDescription = "View File",
                    Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "View")
            }

            TextButton(
                onClick = { downloadFile(context, material.fileUrl) },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.download_solid),
                    contentDescription = "Download File",
                    Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Download")
            }
        }
    }
}

// Fetch materials from Firebase Storage
suspend fun searchMaterials(): List<SearchStudyMaterial> {
    val storageRef = Firebase.storage.reference.child("study_materials")
    val materials = mutableListOf<SearchStudyMaterial>()

    try {
        val subjects = storageRef.listAll().await().prefixes
        for (subjectRef in subjects) {
            val subjectName = subjectRef.name
            val files = subjectRef.listAll().await().items
            for (file in files) {
                val fileName = file.name
                val downloadUrl = file.downloadUrl.await().toString()

                // Assuming description is stored in file metadata or derived from file name
                val description = "Material for $subjectName"  // Example, replace with actual metadata if available

                materials.add(SearchStudyMaterial(fileName, description, subjectName, downloadUrl))
            }
        }
    } catch (e: Exception) {
        Log.e("FetchMaterials", "Error fetching materials: ${e.localizedMessage}")
    }

    return materials
}
