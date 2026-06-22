package com.resumeai.pro.presentation.onboarding

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.resumeai.pro.domain.model.Resume
import com.resumeai.pro.presentation.navigation.Screen
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.HolographicCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.theme.*

@Composable
fun OnboardingScreen(
    navController: NavController,
    onNavigateToPreview: (String) -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val recentResumes by viewModel.recentResumes.collectAsState()

    // Handle navigation when generation succeeds
    LaunchedEffect(state.generatedResumeId) {
        state.generatedResumeId?.let { id ->
            onNavigateToPreview(id)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpace)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Bar — step 0 shows the app title + My Resumes + Settings icons
            OnboardingHeader(
                currentStep = state.currentStep,
                onBackClick = { viewModel.goBack() },
                onMyResumesClick = { navController.navigate(Screen.MyResumes.route) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) }
            )

            // Step Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (state.currentStep) {
                    0 -> HomeChoiceStep(
                        recentResumes = recentResumes,
                        onChoiceSelected = { choice -> viewModel.selectChoice(choice) },
                        onResumeClicked = { resume ->
                            if (resume.status == "draft") {
                                viewModel.loadResumeAsDraft(resume) {
                                    navController.navigate(Screen.Builder.route)
                                }
                            } else {
                                navController.navigate(Screen.Preview.createRoute(resume.id))
                            }
                        }
                    )
                    1 -> {
                        if (state.choice == OnboardingChoice.FRESH) {
                            FreshIntakeStep(
                                state = state,
                                viewModel = viewModel,
                                onContinue = { viewModel.setStep(2) }
                            )
                        } else {
                            TailorUploadStep(
                                state = state,
                                viewModel = viewModel,
                                onContinue = { viewModel.setStep(2) }
                            )
                        }
                    }
                    2 -> JobDescriptionStep(
                        state = state,
                        viewModel = viewModel,
                        onGenerate = { viewModel.generateResume() }
                    )
                    3 -> OnboardingLoadingStep(state = state)
                }
            }
        }

        // Global Error Alert
        state.error?.let { err ->
            AlertDialog(
                onDismissRequest = { viewModel.clearError() },
                title = { Text("Error", color = ErrorRed) },
                text = { Text(err, color = StarWhite) },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text("OK", color = CyberCyan)
                    }
                },
                containerColor = CosmicCard,
                textContentColor = StarWhite
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Top Bar
// ---------------------------------------------------------------------------

@Composable
private fun OnboardingHeader(
    currentStep: Int,
    onBackClick: () -> Unit,
    onMyResumesClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back arrow for steps 1–2; invisible placeholder on step 0 and loading step
        if (currentStep in 1..2) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = CyberCyan
                )
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }

        Text(
            text = "RESUME AI PRO",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = CyberCyan,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )

        // My Resumes + Settings icons — only visible on the home/choice step
        if (currentStep == 0) {
            Row {
                IconButton(onClick = onMyResumesClick) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "My Resumes",
                        tint = StarWhite
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = StarWhite
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }

    // Step Indicator Dot Progress (steps 0–2 only; not during loading)
    if (currentStep in 0..2) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(3) { index ->
                val active = index == currentStep
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(height = 6.dp, width = if (active) 24.dp else 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) CyberCyan else MoonGray.copy(alpha = 0.3f))
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 0 — Home / Choice Screen (the new home screen)
// ---------------------------------------------------------------------------

@Composable
private fun HomeChoiceStep(
    recentResumes: List<Resume>,
    onChoiceSelected: (OnboardingChoice) -> Unit,
    onResumeClicked: (Resume) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "What would you like to do?",
            color = StarWhite,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Build or tailor your resume in seconds with AI.",
            color = MoonGray,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Choice 1: Start Fresh
        HolographicCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            onClick = { onChoiceSelected(OnboardingChoice.FRESH) }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Create,
                    contentDescription = "Fresh Resume",
                    tint = CyberCyan,
                    modifier = Modifier.size(40.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Build a Fresh Resume",
                        color = StarWhite,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No resume yet? Start from scratch with AI guidance.",
                        color = MoonGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowForwardIos,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Choice 2: Tailor Existing
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            onClick = { onChoiceSelected(OnboardingChoice.TAILOR) }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = "Tailor Resume",
                    tint = NebulaPurple,
                    modifier = Modifier.size(40.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tailor my Existing Resume",
                        color = StarWhite,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Upload a PDF or Word file and adapt it to a job.",
                        color = MoonGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowForwardIos,
                    contentDescription = null,
                    tint = NebulaPurple,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Recent Resumes strip — only shown when the user has at least one saved resume
        if (recentResumes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Resumes",
                    color = StarWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(recentResumes) { resume ->
                    RecentResumeCard(
                        resume = resume,
                        onClick = { onResumeClicked(resume) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun RecentResumeCard(
    resume: Resume,
    onClick: () -> Unit
) {
    HolographicCard(
        modifier = Modifier
            .width(160.dp)
            .height(180.dp),
        onClick = onClick
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = resume.name.ifEmpty { "Untitled" },
                    color = StarWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (resume.status == "draft") {
                    Box(
                        modifier = Modifier
                            .background(Warning.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text("Draft", color = Warning, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = resume.templateId,
                    color = CyberCyan,
                    fontSize = 10.sp
                )
                val syncIcon = when (resume.syncStatus) {
                    "synced"  -> Icons.Outlined.CloudDone
                    "pending" -> Icons.Outlined.Sync
                    "failed"  -> Icons.Outlined.CloudOff
                    else      -> null
                }
                val syncColor = when (resume.syncStatus) {
                    "synced"  -> MoonGray
                    "pending" -> CyberCyan
                    "failed"  -> ErrorRed
                    else      -> MoonGray
                }
                if (syncIcon != null) {
                    Icon(syncIcon, contentDescription = resume.syncStatus, tint = syncColor, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            LinearProgressIndicator(
                progress = { resume.completionPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = CyberCyan,
                trackColor = MoonGray.copy(alpha = 0.3f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${resume.completionPercent}% complete",
                color = MoonGray,
                fontSize = 10.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Step 1A — Fresh Intake Form
// ---------------------------------------------------------------------------

@Composable
private fun FreshIntakeStep(
    state: OnboardingFormState,
    viewModel: OnboardingViewModel,
    onContinue: () -> Unit
) {
    val scrollState = rememberScrollState()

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Tell us about yourself",
            color = StarWhite,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Enter your contact details and a brief summary of your professional background.",
            color = MoonGray,
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = state.fullName,
            onValueChange = { viewModel.updateFullName(it) },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = state.jobTitle,
            onValueChange = { viewModel.updateJobTitle(it) },
            label = { Text("Desired Job Title") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = state.email,
                onValueChange = { viewModel.updateEmail(it) },
                label = { Text("Email") },
                modifier = Modifier.weight(1f),
                colors = textFieldColors,
                shape = fieldShape,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            OutlinedTextField(
                value = state.phone,
                onValueChange = { viewModel.updatePhone(it) },
                label = { Text("Phone") },
                modifier = Modifier.weight(1f),
                colors = textFieldColors,
                shape = fieldShape,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
        }

        OutlinedTextField(
            value = state.location,
            onValueChange = { viewModel.updateLocation(it) },
            label = { Text("Location (City, State/Country)") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = state.experienceSummary,
            onValueChange = { viewModel.updateExperienceSummary(it) },
            label = { Text("Work Experience Summary") },
            placeholder = { Text("Explain your past job titles, companies, dates, and what you accomplished...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            colors = textFieldColors,
            shape = fieldShape
        )

        OutlinedTextField(
            value = state.educationSummary,
            onValueChange = { viewModel.updateEducationSummary(it) },
            label = { Text("Education Summary") },
            placeholder = { Text("List your degrees, schools, majors, and graduation years...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            colors = textFieldColors,
            shape = fieldShape
        )

        OutlinedTextField(
            value = state.skillsText,
            onValueChange = { viewModel.updateSkillsText(it) },
            label = { Text("Skills") },
            placeholder = { Text("Kotlin, Java, Android, Project Management, etc. (Comma separated)") },
            modifier = Modifier.fillMaxWidth(),
            colors = textFieldColors,
            shape = fieldShape,
            singleLine = true
        )

        OutlinedTextField(
            value = state.projectsText,
            onValueChange = { viewModel.updateProjectsText(it) },
            label = { Text("Key Projects (Optional)") },
            placeholder = { Text("Provide project names, descriptions, and technologies used...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            colors = textFieldColors,
            shape = fieldShape
        )

        Spacer(modifier = Modifier.height(16.dp))

        NeonButton(
            text = "Continue",
            onClick = onContinue,
            enabled = state.fullName.isNotBlank() && state.jobTitle.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------------------------------------------------------------------------
// Step 1B — Upload existing resume
// ---------------------------------------------------------------------------

@Composable
private fun TailorUploadStep(
    state: OnboardingFormState,
    viewModel: OnboardingViewModel,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val name = getFileName(context, it) ?: "document.pdf"
            viewModel.handleDocumentSelection(context, it, name)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Upload your resume",
                color = StarWhite,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Select a PDF or DOCX file to extract background data.",
                color = MoonGray,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(40.dp))

            // Upload Area Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clickable { launcher.launch("*/*") }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (state.isExtractingText) {
                        CircularProgressIndicator(color = CyberCyan)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Extracting text content...",
                            color = CyberCyan,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (state.documentName.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = SuccessGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.documentName,
                            color = StarWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        if (state.isUploadingFile) {
                            Text(
                                text = "Uploading file to storage...",
                                color = MoonGray,
                                fontSize = 12.sp
                            )
                        } else {
                            Text(
                                text = "Ready to tailor",
                                color = CyberCyan,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Upload",
                            tint = MoonGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Choose PDF or DOCX file",
                            color = StarWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Max file size: 10MB",
                            color = MoonGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        NeonButton(
            text = "Continue",
            onClick = onContinue,
            enabled = state.extractedText.isNotEmpty() && !state.isExtractingText,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------------------------------------------------------------------------
// Step 2 — Job Description
// ---------------------------------------------------------------------------

@Composable
private fun JobDescriptionStep(
    state: OnboardingFormState,
    viewModel: OnboardingViewModel,
    onGenerate: () -> Unit
) {
    val scrollState = rememberScrollState()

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Role Customization",
            color = StarWhite,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Paste the target job description. Provide any extra notes for custom edits or updates.",
            color = MoonGray,
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = state.jobDescription,
            onValueChange = { viewModel.updateJobDescription(it) },
            label = { Text("Paste Target Job Description (Required)") },
            placeholder = { Text("Paste the job description of the role you are targeting...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            colors = textFieldColors,
            shape = fieldShape
        )

        OutlinedTextField(
            value = state.extraNotes,
            onValueChange = { viewModel.updateExtraNotes(it) },
            label = { Text("Extra Notes / Specific Updates (Optional)") },
            placeholder = { Text("e.g. 'Emphasize my cloud migration project and target senior developer level'") },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            colors = textFieldColors,
            shape = fieldShape
        )

        Spacer(modifier = Modifier.height(16.dp))

        NeonButton(
            text = "Generate Tailored Resume",
            onClick = onGenerate,
            enabled = state.jobDescription.isNotBlank() && !state.isGenerating,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------------------------------------------------------------------------
// Step 3 — Loading
// ---------------------------------------------------------------------------

@Composable
private fun OnboardingLoadingStep(state: OnboardingFormState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = CyberCyan,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Tailoring Your Resume",
            color = StarWhite,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Our AI writer is structuring and optimizing your career points. This can take up to a minute.",
            color = MoonGray,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// ---------------------------------------------------------------------------
// Utility
// ---------------------------------------------------------------------------

private fun getFileName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        try {
            if (cursor != null && cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    result = cursor.getString(nameIndex)
                }
            }
        } finally {
            cursor?.close()
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/') ?: -1
        if (cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result
}
