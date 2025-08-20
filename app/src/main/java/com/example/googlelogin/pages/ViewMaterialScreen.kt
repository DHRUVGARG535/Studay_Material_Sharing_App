package com.example.googlelogin.pages

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.googlelogin.R
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun ViewUploadedMaterialsScreen(
    subjects: List<String>, // List of subjects
    isLoading: Boolean,
    navController: NavController
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {

        Image(
            painter = painterResource(id = R.drawable.background), // Replace with your image resource
            contentDescription = "Background Image",
            modifier = Modifier
                .fillMaxSize()
                .blur(12.dp), // Blur effect for a soft background
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Subjects",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            if (isLoading) {
                CircularProgressIndicator()
            } else if (subjects.isEmpty()) {
                Text(
                    text = "No subjects available.",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(subjects) { subject ->
                        SubjectItem(subject = subject, navController = navController)
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectItem(subject: String, navController: NavController) {
    // State to track horizontal offset during the slide gesture
    var offsetX by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Display the subject text
            Text(
                text = subject,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Add a sliding button
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.toInt(), 0) } // Apply the sliding offset
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                // Reset the offset when the drag ends
                                if (offsetX > 100) {
                                    navController.navigate("subjectDetail/$subject")
                                }
                                offsetX = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                // Update the offset during the drag
                                offsetX += dragAmount
                            }
                        )
                    }
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Slide to View",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}








// Fetches uploaded materials from Firebase Storage
suspend fun fetchUploadedMaterials(): List<MaterialData> {
    val storageRef = Firebase.storage.reference.child("study_materials")
    val materials = mutableListOf<MaterialData>()

    try {
        val subjects = storageRef.listAll().await().prefixes
        Log.d("FetchMaterials", "Found ${subjects.size} subjects")
        for (subjectRef in subjects) {
            val subjectName = subjectRef.name
            val files = subjectRef.listAll().await().items
            Log.d("FetchMaterials", "Found ${files.size} files in subject $subjectName")
            for (file in files) {
                val fileName = file.name
                val downloadUrl = file.downloadUrl.await().toString()
                materials.add(MaterialData(fileName, subjectName, downloadUrl))
                Log.d("FetchMaterials", "Added file $fileName with URL $downloadUrl")
            }
        }
    } catch (e: Exception) {
        Log.e("FetchMaterials", "Error fetching materials: ${e.localizedMessage}")
    }

    return materials
}

// Data class for each material
data class MaterialData(
    val fileName: String,    // Name of the file
    val subject: String,     // Subject or category of the material
    val downloadUrl: String  // URL to download or view the file
)


