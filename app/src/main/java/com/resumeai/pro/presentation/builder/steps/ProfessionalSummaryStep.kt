package com.resumeai.pro.presentation.builder.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.presentation.builder.BuilderUiState
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfessionalSummaryStep(
    viewModel: BuilderViewModel,
    navController: NavController
) {
    val state = viewModel.formState.collectAsState().value
    val uiState = viewModel.uiState.collectAsState().value
    
    var summaryText by remember { mutableStateOf(state.summary) }
    var showAiSheet by remember { mutableStateOf(false) }

    val fromPreview = remember {
        navController.previousBackStackEntry?.destination?.route?.contains("preview") == true
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyanAccent,
        unfocusedBorderColor = BorderDefault,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = BgDeep,
        unfocusedContainerColor = BgDeep,
        cursorColor = CyanAccent,
        focusedLabelColor = CyanAccent,
        unfocusedLabelColor = TextSecondary
    )
    val fieldShape = RoundedCornerShape(12.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = 80.dp), // Space for footer
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Professional Summary",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "A strong summary is read by 100% of recruiters. Keep it 2–4 lines.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // 1. Textarea
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = summaryText,
                    onValueChange = { if (it.length <= 600) summaryText = it },
                    placeholder = { Text("Write a 2–4 sentence summary of your career, skills, and goals...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    colors = textFieldColors,
                    shape = fieldShape
                )
                Text(
                    text = "${summaryText.length} / 600 chars",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            // 2. AI Generate Button
            Button(
                onClick = {
                    showAiSheet = true
                    viewModel.generateSummary()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PurplePrimary, PurpleLight)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "✦ Generate with AI",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // 3. Tips card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, BorderDefault, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = BgCard2)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Accent vertical line
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(100.dp)
                            .background(CyanAccent)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "What makes a great summary?",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                "Mention your years of experience and specialisation",
                                "Include 2–3 of your strongest technical skills",
                                "Name the type of role/company you're targeting",
                                "End with your unique value add"
                            ).forEach { tip ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("•", color = CyanAccent, fontSize = 14.sp)
                                    Text(
                                        text = tip,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Navigation footer (sticky pattern)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = BgDeep,
            border = BorderStroke(1.dp, BorderDefault)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Skip Button
                Text(
                    text = "Skip",
                    color = CyanAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            if (fromPreview) {
                                navController.popBackStack()
                            } else {
                                viewModel.saveResume()
                            }
                        }
                        .padding(8.dp)
                )

                // Save Button
                Button(
                    onClick = {
                        viewModel.updateSummary(summaryText)
                        if (fromPreview) {
                            viewModel.saveResume()
                            navController.popBackStack()
                        } else {
                            viewModel.saveResume()
                        }
                    },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(160.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(PurplePrimary, PurpleLight)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Summary",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }

    // AI Output Bottom Sheet
    if (showAiSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { 
                showAiSheet = false
                viewModel.clearUiState()
            },
            sheetState = sheetState,
            containerColor = BgCard,
            dragHandle = { BottomSheetDefaults.DragHandle(color = TextMuted) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(text = "AI-Generated Summary", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Review and apply your optimized summary description.", color = TextSecondary, fontSize = 12.sp)
                    }
                }

                HorizontalDivider(color = BorderDefault)

                // Output Content Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgDeep, RoundedCornerShape(12.dp))
                        .border(1.dp, BorderDefault, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                        .heightIn(min = 120.dp, max = 240.dp)
                ) {
                    when (uiState) {
                        is BuilderUiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                com.resumeai.pro.ui.components.ShimmerBox(modifier = Modifier.fillMaxWidth(1.0f), height = 16.dp)
                                com.resumeai.pro.ui.components.ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f), height = 16.dp)
                                com.resumeai.pro.ui.components.ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f), height = 16.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "AI is writing...",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                        is BuilderUiState.AiResult -> {
                            Text(text = uiState.result, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                        is BuilderUiState.Error -> {
                            Text(text = uiState.message, color = Error, fontSize = 14.sp)
                        }
                        else -> {
                            Text(text = summaryText, color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                }

                // Actions Bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Regenerate Button
                    Button(
                        onClick = { viewModel.generateSummary() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = PurplePrimary),
                        border = BorderStroke(1.5.dp, PurplePrimary),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Regenerate")
                    }

                    // Use This Button
                    Button(
                        onClick = {
                            if (uiState is BuilderUiState.AiResult) {
                                summaryText = uiState.result
                            }
                            showAiSheet = false
                            viewModel.clearUiState()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary, contentColor = TextPrimary),
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(24.dp),
                        enabled = uiState is BuilderUiState.AiResult
                    ) {
                        Text("Use This", fontWeight = FontWeight.Bold)
                    }
                }

                // Edit Before Using Text Link
                Text(
                    text = "Edit before using",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            if (uiState is BuilderUiState.AiResult) {
                                summaryText = uiState.result
                            }
                            showAiSheet = false
                            viewModel.clearUiState()
                        }
                )
            }
        }
    }
}
