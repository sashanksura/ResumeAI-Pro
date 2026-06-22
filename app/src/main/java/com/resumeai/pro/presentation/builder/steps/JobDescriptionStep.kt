package com.resumeai.pro.presentation.builder.steps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.presentation.builder.BuilderUiState
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.components.JobDescriptionExtractionCard
import com.resumeai.pro.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobDescriptionStep(viewModel: BuilderViewModel) {
    val state = viewModel.formState.collectAsState().value
    val uiState = viewModel.uiState.collectAsState().value
    val cachedJd by viewModel.cachedJdState.collectAsState()
    val showFailureSheet by viewModel.showExtractionFailureSheet.collectAsState()
    val isExtracting by viewModel.isExtracting.collectAsState()
    val showFailureBanner by viewModel.showExtractionFailureBannerState.collectAsState()
    val showPartialBanner by viewModel.showPartialExtractionBannerState.collectAsState()

    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    
    var urlInput by remember { mutableStateOf(state.jobDescriptionUrl) }

    LaunchedEffect(urlInput) {
        viewModel.checkCache(urlInput)
    }

    LaunchedEffect(viewModel) {
        viewModel.scrollToTextEvent.collect {
            scrollState.animateScrollTo(scrollState.maxValue)
            focusRequester.requestFocus()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Target Job Description",
                color = StarWhite,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Paste the job posting or provide a URL for AI extraction",
                color = MoonGray,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        JobDescriptionExtractionCard(
            urlInput = urlInput,
            onUrlInputChange = { urlInput = it },
            isExtracting = isExtracting,
            cachedJd = cachedJd,
            extractionProgress = if (uiState is BuilderUiState.ExtractionProgressState) uiState.progress else null,
            extractionError = if (uiState is BuilderUiState.Error) uiState.message else null,
            isSuccess = uiState is BuilderUiState.AiResult,
            showFailureBanner = showFailureBanner,
            showPartialBanner = showPartialBanner,
            onExtractClick = { bypassCache ->
                viewModel.extractJobDescription(urlInput, bypassCache = bypassCache)
            },
            onCancelClick = {
                viewModel.cancelExtraction()
            },
            onCancelAiClick = {
                viewModel.cancelAiOperation()
            }
        )


        // Card 2: Manual Entry
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                        contentDescription = "Clipboard Icon",
                        tint = CyberCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Paste Job Description",
                        color = StarWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = state.jobDescription,
                    onValueChange = { viewModel.updateJobDescription(it) },
                    label = { Text("Job Description Details") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp)
                        .focusRequester(focusRequester),
                    colors = textFieldColors,
                    shape = fieldShape,
                    maxLines = 15
                )
            }
        }
    }

    // Extraction failure bottom sheet
    if (showFailureSheet) {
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
                        coroutineScope.launch {
                            scrollState.animateScrollTo(scrollState.maxValue)
                            focusRequester.requestFocus()
                        }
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
