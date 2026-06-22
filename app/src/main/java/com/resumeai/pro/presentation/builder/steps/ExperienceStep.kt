package com.resumeai.pro.presentation.builder.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.resumeai.pro.domain.model.Experience
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.presentation.builder.BuilderUiState
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperienceStep(viewModel: BuilderViewModel, @Suppress("UNUSED_PARAMETER") navController: androidx.navigation.NavController) {
    val state = viewModel.formState.collectAsState().value
    val uiState = viewModel.uiState.collectAsState().value
    val aiLoadingIndex = viewModel.aiLoadingIndex.collectAsState().value
    val experiences = state.experiences

    var showAiSheet by remember { mutableStateOf(false) }
    var currentAiToolName by remember { mutableStateOf("") }
    var currentAiToolDesc by remember { mutableStateOf("") }
    var activeExpIndex by remember { mutableStateOf(-1) }
    var showMetricsDialog by remember { mutableStateOf(false) }
    var metricsInput by remember { mutableStateOf("") }

    // Text field color setup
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

    // Listen to AI response to trigger bottom sheet display
    LaunchedEffect(uiState, aiLoadingIndex) {
        if (aiLoadingIndex >= 0 && (uiState is BuilderUiState.Loading || uiState is BuilderUiState.AiResult)) {
            activeExpIndex = aiLoadingIndex
            showAiSheet = true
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
                text = "Work Experience",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add your work history and use AI tools to optimize bullet points.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (experiences.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No work experience added yet. Tap + Add Experience to start.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            experiences.forEachIndexed { index, exp ->
                val cleanCompany = exp.company.removeSuffix(" (Remote)").removeSuffix(" (Hybrid)").removeSuffix(" (On-site)")
                val currentLocType = when {
                    exp.company.endsWith(" (Remote)") -> "Remote"
                    exp.company.endsWith(" (Hybrid)") -> "Hybrid"
                    else -> "On-site"
                }

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card Header with Delete (X) button and Company Logo
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Attempt Logo fetch
                                val cleanName = cleanCompany.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
                                if (cleanName.isNotEmpty()) {
                                    AsyncImage(
                                        model = "https://logo.clearbit.com/$cleanName.com",
                                        contentDescription = "Logo",
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.White.copy(alpha = 0.1f)),
                                        contentScale = ContentScale.Fit,
                                        error = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Default.Business)
                                    )
                                } else {
                                    Icon(Icons.Default.Business, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(24.dp))
                                }
                                Text(
                                    text = "Experience #${index + 1}",
                                    color = CyanAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { viewModel.removeExperience(index) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete",
                                    tint = Error
                                )
                            }
                        }

                        // Form Fields
                        OutlinedTextField(
                            value = exp.jobTitle,
                            onValueChange = { viewModel.updateExperience(index, exp.copy(jobTitle = it)) },
                            label = { Text("Job Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = cleanCompany,
                            onValueChange = { 
                                val suffix = if (currentLocType == "On-site") "" else " ($currentLocType)"
                                viewModel.updateExperience(index, exp.copy(company = it + suffix)) 
                            },
                            label = { Text("Company Name") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        // Location Chips (City / Remote / Hybrid)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Workplace Type", color = TextSecondary, fontSize = 12.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("On-site", "Remote", "Hybrid").forEach { type ->
                                    val isSelected = currentLocType == type
                                    Surface(
                                        onClick = {
                                            val suffix = if (type == "On-site") "" else " ($type)"
                                            viewModel.updateExperience(index, exp.copy(company = cleanCompany + suffix))
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) PurplePrimary else BgCard2,
                                        border = BorderStroke(1.dp, if (isSelected) PurplePrimary else BorderDefault),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = type,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Dates side-by-side with Present toggle
                        val isPresent = exp.endDate.trim().lowercase() == "present"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = exp.startDate,
                                onValueChange = { viewModel.updateExperience(index, exp.copy(startDate = it)) },
                                label = { Text("Start Date") },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("MM/YYYY") },
                                colors = textFieldColors,
                                shape = fieldShape,
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = if (isPresent) "" else exp.endDate,
                                onValueChange = { viewModel.updateExperience(index, exp.copy(endDate = it)) },
                                label = { Text(if (isPresent) "Present" else "End Date") },
                                modifier = Modifier.weight(1f),
                                enabled = !isPresent,
                                placeholder = { Text("MM/YYYY") },
                                colors = textFieldColors,
                                shape = fieldShape,
                                singleLine = true
                            )
                        }

                        // Present Toggle Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = isPresent,
                                onCheckedChange = { checked ->
                                    viewModel.updateExperience(index, exp.copy(endDate = if (checked) "Present" else ""))
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = PurplePrimary,
                                    uncheckedColor = BorderDefault,
                                    checkmarkColor = TextPrimary
                                )
                            )
                            Text("I currently work here", color = TextPrimary, fontSize = 13.sp)
                        }

                        // Description Textarea
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Responsibilities & Achievements", color = TextSecondary, fontSize = 12.sp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        // Auto-format bullets toggle
                                        val bullets = exp.description.split("\n")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .map { if (it.startsWith("•")) it else "• $it" }
                                            .joinToString("\n")
                                        viewModel.updateExperience(index, exp.copy(description = bullets))
                                    }
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Format Bullets", tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bullet Mode", color = CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedTextField(
                                value = exp.description,
                                onValueChange = { viewModel.updateExperience(index, exp.copy(description = it)) },
                                placeholder = { Text("Describe your role, responsibilities, and achievements...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 200.dp),
                                colors = textFieldColors,
                                shape = fieldShape
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tip: Start with action verbs (Led, Built, Improved...)",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${exp.description.length} chars",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Horizontal AI Tools Strip
                        Text("AI Writing Tools", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Enhance
                            Surface(
                                onClick = {
                                    activeExpIndex = index
                                    showAiSheet = true
                                    currentAiToolName = "✦ AI Enhance"
                                    currentAiToolDesc = "Rewrites bullets using strong action verbs and metrics."
                                    viewModel.enhanceBulletPoints(index)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = BgCard2,
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(14.dp))
                                    Text("Enhance", color = CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 2. Rewrite STAR
                            Surface(
                                onClick = {
                                    activeExpIndex = index
                                    showAiSheet = true
                                    currentAiToolName = "⟳ STAR Rewrite"
                                    currentAiToolDesc = "Reformats bullets using Situation, Task, Action, and Result."
                                    viewModel.rewriteExperience(index)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = BgCard2,
                                border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(14.dp))
                                    Text("STAR Format", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 3. Generate
                            Surface(
                                onClick = {
                                    activeExpIndex = index
                                    showAiSheet = true
                                    currentAiToolName = "✦ Generate Bullets"
                                    currentAiToolDesc = "Generates description bullets from scratch based on company and job title."
                                    viewModel.rewriteExperience(index) // utilizes the use case to generate base bullets
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = BgCard2,
                                border = BorderStroke(1.dp, PurpleLight.copy(alpha = 0.5f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = PurpleLight, modifier = Modifier.size(14.dp))
                                    Text("Generate", color = PurpleLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 4. Add Metrics
                            Surface(
                                onClick = {
                                    activeExpIndex = index
                                    showMetricsDialog = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = BgCard2,
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(14.dp))
                                    Text("Add Metrics", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Experience main action button below cards
        NeonButton(
            text = "+ Add Experience",
            isOutlined = true,
            onClick = { viewModel.addExperience(Experience()) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    }

    // AI Output Bottom Sheet
    if (showAiSheet && activeExpIndex >= 0) {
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
                        Text(text = currentAiToolName, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(text = currentAiToolDesc, color = TextSecondary, fontSize = 12.sp)
                    }
                }

                // Divider
                HorizontalDivider(color = BorderDefault)

                // Output Area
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
                                com.resumeai.pro.ui.components.ShimmerBox(modifier = Modifier.fillMaxWidth(1f), height = 16.dp)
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
                            StreamedBulletPoints(text = uiState.result)
                        }
                        is BuilderUiState.Error -> {
                            Text(text = uiState.message, color = Error, fontSize = 14.sp)
                        }
                        else -> {
                            // Render current description if available
                            val currentDesc = experiences.getOrNull(activeExpIndex)?.description ?: ""
                            Text(text = currentDesc, color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                }

                // Bottom Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Revert / Cancel Button
                    Button(
                        onClick = {
                            viewModel.undo() // reverts the last change made by AI
                            showAiSheet = false
                            viewModel.clearUiState()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Error),
                        border = BorderStroke(1.5.dp, Error),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Undo / Reject")
                    }

                    // Accept Button
                    Button(
                        onClick = {
                            showAiSheet = false
                            viewModel.clearUiState()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary, contentColor = TextPrimary),
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Use This", fontWeight = FontWeight.Bold)
                    }
                }

                // Text link to close and edit manually
                Text(
                    text = "Edit before using",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            showAiSheet = false
                            viewModel.clearUiState()
                        }
                )
            }
        }
    }

    // Add Metrics input dialog
    if (showMetricsDialog && activeExpIndex >= 0) {
        AlertDialog(
            onDismissRequest = { showMetricsDialog = false },
            title = { Text("Add Metrics to Bullet", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Recruiters love numbers. Add metrics like 'reduced latency by 30%' or 'scaled to 5M users'.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = metricsInput,
                        onValueChange = { metricsInput = it },
                        label = { Text("E.g. boosted click-rate by 15%, led team of 4") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors,
                        shape = fieldShape
                    )
                }
            },
            confirmButton = {
                NeonButton(
                    text = "Apply",
                    onClick = {
                        showMetricsDialog = false
                        val exp = experiences.getOrNull(activeExpIndex)
                        if (exp != null && metricsInput.isNotBlank()) {
                            // Append metric and trigger AI enhancement
                            val updatedDesc = if (exp.description.isBlank()) {
                                metricsInput
                            } else {
                                "${exp.description.trim()}\n• $metricsInput"
                            }
                            viewModel.updateExperience(activeExpIndex, exp.copy(description = updatedDesc))
                            currentAiToolName = "📊 Add Metrics & Optimize"
                            currentAiToolDesc = "Weaving metrics into high-impact bullets."
                            viewModel.enhanceBulletPoints(activeExpIndex)
                            metricsInput = ""
                        }
                    }
                )
            },
            dismissButton = {
                NeonButton(
                    text = "Cancel",
                    isOutlined = true,
                    onClick = { showMetricsDialog = false }
                )
            },
            containerColor = BgCard,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
private fun StreamedBulletPoints(text: String) {
    val bullets = text.split("\n").filter { it.isNotBlank() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bullets.forEach { bullet ->
            Row(verticalAlignment = Alignment.Top) {
                Text("• ", color = Success, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                val cleanBullet = bullet.trim().removePrefix("•").trim()
                val words = cleanBullet.split(" ")
                if (words.isNotEmpty()) {
                    val firstWord = words.first()
                    val restOfText = words.drop(1).joinToString(" ")
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            append(
                                androidx.compose.ui.text.AnnotatedString(
                                    text = "$firstWord ",
                                    spanStyle = androidx.compose.ui.text.SpanStyle(color = Success, fontWeight = FontWeight.Bold)
                                )
                            )
                            append(restOfText)
                        },
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                } else {
                    Text(cleanBullet, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        }
    }
}
