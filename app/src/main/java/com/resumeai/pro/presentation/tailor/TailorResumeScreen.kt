package com.resumeai.pro.presentation.tailor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.resumeai.pro.presentation.navigation.Screen
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.components.ParticleBackground
import com.resumeai.pro.ui.components.JobDescriptionExtractionCard
import com.resumeai.pro.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TailorResumeScreen(
    navController: NavController,
    viewModel: TailorResumeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf(state.jobDescriptionUrl) }

    // Navigate to preview when generation completes
    LaunchedEffect(state.generatedResumeId) {
        state.generatedResumeId?.let { id ->
            navController.navigate(Screen.Preview.createRoute(id)) {
                popUpTo(Screen.TailorResume.route) { inclusive = true }
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.handleDocumentSelection(context, it) }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpace)
    ) {
        ParticleBackground(alpha = 0.3f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = CyberCyan
                    )
                }
                Text(
                    text = "TAILOR RESUME",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = CyberCyan,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Title section
                Column {
                    Text(
                        text = "Tailor Your Resume",
                        color = StarWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Upload your existing resume and paste a job description. Our AI will tailor it to perfectly match the role.",
                        color = MoonGray,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }

                // ── Step 1: Upload Resume ──────────────────────────────────
                SectionLabel(number = "1", label = "Upload Your Resume")

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clickable(enabled = !state.isExtracting) {
                            fileLauncher.launch("*/*")
                        }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            state.isExtracting -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = CyberCyan,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "Extracting document content...",
                                        color = CyberCyan,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            state.documentName.isNotEmpty() -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Uploaded",
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = state.documentName,
                                        color = StarWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                    Text(
                                        text = "Tap to replace",
                                        color = MoonGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            else -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        NebulaPurple.copy(alpha = 0.25f),
                                                        CyberCyan.copy(alpha = 0.15f)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = "Upload",
                                            tint = NebulaPurple,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Text(
                                        text = "Choose PDF or DOCX",
                                        color = StarWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Max file size: 10 MB",
                                        color = MoonGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Step 2: Job Description ────────────────────────────────
                SectionLabel(number = "2", label = "Target Job Description")

                LaunchedEffect(urlInput) {
                    viewModel.checkCache(urlInput)
                }

                JobDescriptionExtractionCard(
                    urlInput = urlInput,
                    onUrlInputChange = { 
                        urlInput = it
                        viewModel.updateJobDescriptionUrl(it)
                    },
                    isExtracting = state.isExtractingJd,
                    cachedJd = state.cachedJd,
                    extractionProgress = state.extractionProgress,
                    extractionError = state.extractionError,
                    isSuccess = state.jobDescription.isNotBlank() && !state.isExtractingJd && state.extractionProgress == null && state.extractionError == null && state.jobDescriptionUrl == urlInput,
                    showFailureBanner = state.showFailureBanner,
                    showPartialBanner = state.showPartialBanner,
                    onExtractClick = { bypassCache ->
                        viewModel.extractJobDescription(urlInput, bypassCache = bypassCache)
                    },
                    onCancelClick = {
                        viewModel.cancelExtraction()
                    },
                    onCancelAiClick = {
                        viewModel.cancelExtraction()
                    }
                )

                OutlinedTextField(
                    value = state.jobDescription,
                    onValueChange = { viewModel.updateJobDescription(it) },
                    placeholder = {
                        Text(
                            text = "Paste the full job description of the role you're targeting...",
                            color = MoonGray.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    colors = textFieldColors,
                    shape = fieldShape
                )

                // ── Step 3: Extra Notes (optional) ────────────────────────
                SectionLabel(number = "3", label = "Extra Notes  (Optional)")

                OutlinedTextField(
                    value = state.extraNotes,
                    onValueChange = { viewModel.updateExtraNotes(it) },
                    placeholder = {
                        Text(
                            text = "e.g. \"Emphasize my cloud migration project and target senior level\"",
                            color = MoonGray.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    colors = textFieldColors,
                    shape = fieldShape
                )

                // ── Generate Button ────────────────────────────────────────
                val canGenerate = state.extractedText.isNotEmpty() &&
                        state.jobDescription.isNotBlank() &&
                        !state.isGenerating &&
                        !state.isExtracting

                NeonButton(
                    text = if (state.isGenerating) "Generating…" else "Generate Tailored Resume",
                    onClick = { viewModel.generateTailoredResume() },
                    enabled = canGenerate,
                    modifier = Modifier.fillMaxWidth()
                )

                // Loading indicator during generation
                if (state.isGenerating) {
                    GeneratingBanner()
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        // Global error dialog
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

        // Extraction failure bottom sheet
        if (state.showFailureSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { viewModel.resetExtractionFailureSheet() },
                sheetState = sheetState,
                containerColor = CosmicCard,
                dragHandle = { BottomSheetDefaults.DragHandle(color = MoonGray.copy(alpha = 0.5f)) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "This page is hard to access automatically.",
                        color = StarWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Button(
                        onClick = {
                            viewModel.resetExtractionFailureSheet()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                    ) {
                        Text("Paste job description text instead →", color = StarWhite, fontWeight = FontWeight.Bold)
                    }
                    
                    OutlinedButton(
                        onClick = {
                            viewModel.resetExtractionFailureSheet()
                            viewModel.extractJobDescription(urlInput, bypassCache = true)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, CyberCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan)
                    ) {
                        Text("Try again", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(number: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(NebulaPurple, CyberCyan)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = Color.Black,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = label,
            color = StarWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GeneratingBanner() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = CyberCyan.copy(alpha = alpha),
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp
            )
            Column {
                Text(
                    text = "AI is crafting your resume…",
                    color = StarWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "This can take up to a minute. Please wait.",
                    color = MoonGray,
                    fontSize = 12.sp
                )
            }
        }
    }
}
