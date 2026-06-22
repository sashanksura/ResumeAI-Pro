package com.resumeai.pro.presentation.builder.steps

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.ui.theme.*

@Composable
fun PersonalInfoStep(viewModel: BuilderViewModel) {
    val state = viewModel.formState.collectAsState().value
    val info = state.personalInfo

    var imageUri by remember { mutableStateOf(info.photoUri) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imageUri = it.toString()
            viewModel.updatePhotoUri(it.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Personal Information",
                color = StarWhite,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tell us about yourself",
                color = MoonGray,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Profile Photo: Circular upload placeholder with cyan border and purple '+' badge
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clickable { launcher.launch("image/*") }
            ) {
                if (!imageUri.isNullOrEmpty()) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Profile Photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.dp, CyberCyan, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(CosmicCard)
                            .border(2.dp, CyberCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Upload Photo",
                            tint = MoonGray,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                
                // Small purple '+' badge
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(NebulaPurple)
                        .align(Alignment.BottomEnd)
                        .border(2.dp, DeepSpace, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Photo",
                        tint = StarWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        val textFieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberCyan,
            unfocusedBorderColor = MoonGray.copy(alpha = 0.2f),
            focusedTextColor = StarWhite,
            unfocusedTextColor = StarWhite,
            focusedContainerColor = CosmicCard,
            unfocusedContainerColor = CosmicCard,
            cursorColor = CyberCyan,
            focusedLabelColor = CyberCyan,
            unfocusedLabelColor = MoonGray
        )
        val fieldShape = RoundedCornerShape(12.dp)

        OutlinedTextField(
            value = info.fullName,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(fullName = it)) },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.jobTitle,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(jobTitle = it)) },
            label = { Text("Desired Job Title") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.email,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(email = it)) },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.phone,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(phone = it)) },
            label = { Text("Phone") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.linkedinUrl,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(linkedinUrl = it)) },
            label = { Text("LinkedIn URL") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.githubUrl,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(githubUrl = it)) },
            label = { Text("GitHub URL") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.location,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(location = it)) },
            label = { Text("City/Location") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = info.portfolioUrl,
            onValueChange = { viewModel.updatePersonalInfo(info.copy(portfolioUrl = it)) },
            label = { Text("Portfolio URL") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )
    }
}
