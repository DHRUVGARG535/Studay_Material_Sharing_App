package com.example.googlelogin.pages

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import android.widget.Toast
import com.example.googlelogin.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun SubjectDetailScreen(
    subject: String,
    materials: List<MaterialData>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Title
        Text(
            text = "Materials for $subject",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Empty state or list
        if (materials.isEmpty()) {
            Text(
                text = "No materials available for this subject.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(materials) { material ->
                    MaterialItem(material = material)
                }
            }
        }
    }
}

@Composable
fun MaterialItem(material: MaterialData) {
    val context = LocalContext.current
    val fileNameWithoutExtension = material.fileName.substringBefore(".")
    val fileUrl = material.downloadUrl
    val fileType = getFileType(material.fileName)

    Log.d("MaterialItem", "File type for ${material.fileName}: $fileType")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            // File name
            Text(
                text = fileNameWithoutExtension,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Action buttons
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { openFile(context, fileUrl, fileType) },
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
                    onClick = { downloadFile(context, fileUrl) },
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
}

fun openFile(context: Context, url: String, fileType: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))

        // Handle specific file types with correct MIME types
        when (fileType) {
            "application/pdf" -> {
                intent.setDataAndType(Uri.parse(url), "application/pdf")
                intent.flags = Intent.FLAG_ACTIVITY_NO_HISTORY
            }
            "image/*" -> {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    intent.setDataAndType(Uri.parse(url), "image/*")
                    context.startActivity(Intent.createChooser(intent, "Open Image"))
                } catch (e: Exception) {
                    Log.e("MaterialItem", "Error opening image: ${e.message}")
                    Toast.makeText(context, "Error opening image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
            "video/*" -> {
                intent.setDataAndType(Uri.parse(url), "video/*")
            }
            "audio/*" -> {
                intent.setDataAndType(Uri.parse(url), "audio/*")
            }
            "text/plain" -> {
                intent.setDataAndType(Uri.parse(url), "text/plain")
            }
            "application/vnd.ms-excel" -> {
                intent.setDataAndType(Uri.parse(url), "application/vnd.ms-excel")
            }
            "application/msword" -> {
                intent.setDataAndType(Uri.parse(url), "application/msword")
            }
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> {
                // For Word documents (.docx)
                intent.setDataAndType(Uri.parse(url), "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
            }
            "application/zip" -> {
                intent.setDataAndType(Uri.parse(url), "application/zip")
            }
            "application/vnd.android.package-archive" -> {
                // APK files
                intent.setDataAndType(Uri.parse(url), "application/vnd.android.package-archive")
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            else -> {
                // Handle unsupported file types
                Toast.makeText(context, "Unsupported file type", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Try to open the file
        context.startActivity(Intent.createChooser(intent, "Open File"))

    } catch (e: Exception) {
        // Handle errors gracefully
        Toast.makeText(context, "Error opening file: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}


fun getFileType(fileName: String): String {
    return when (fileName.substringAfter('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "jpg", "jpeg", "png" -> "image/*"
        "mp3" -> "audio/*"
        "txt" -> "text/plain"
        "vnd.openxmlformats-officedocument.wordprocessingml.document" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else -> "*/*"
    }
}



fun downloadFile(context: Context, url: String) {
    try {
        // Create a DownloadManager request for the file URL
        val request = DownloadManager.Request(Uri.parse(url))
        request.setTitle("Downloading File")
        request.setDescription("Downloading the file...")

        // Set destination folder for the download (in this case, the app's Downloads directory)
        request.setDestinationInExternalFilesDir(
            context,
            Environment.DIRECTORY_DOWNLOADS, // Save to Downloads folder
            url.substring(url.lastIndexOf("/") + 1) // Get file name from URL
        )

        // Enable download status notifications
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)

        // Get system's DownloadManager service and enqueue the request
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)

        // Show a toast to indicate the download has started
        Toast.makeText(context, "Download started.", Toast.LENGTH_SHORT).show()

    } catch (e: Exception) {
        // Handle any errors during the download process
        Toast.makeText(context, "Error starting download: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}




@Preview(showBackground = true)
@Composable
fun PreviewSubjectDetailScreen() {
    val mockMaterialData = listOf(
        MaterialData(
            fileName = "Introduction_to_Algorithms.pdf",
            subject = "Computer Science",
            downloadUrl = "https://example.com/Introduction_to_Algorithms.pdf"
        ),
        MaterialData(
            fileName = "Linear_Algebra_Notes.docx",
            subject = "Mathematics",
            downloadUrl = "https://example.com/Linear_Algebra_Notes.docx"
        ),
        MaterialData(
            fileName = "Thermodynamics_Basics.mp3",
            subject = "Physics",
            downloadUrl = "https://example.com/Thermodynamics_Basics.mp3"
        )
    )

    MaterialTheme {
        SubjectDetailScreen(
            subject = "Computer Science",
            materials = mockMaterialData
        )
    }
}


