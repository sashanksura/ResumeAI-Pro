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
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resumeai.pro.domain.model.Project
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.presentation.builder.BuilderUiState
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.theme.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectsStep(viewModel: BuilderViewModel) {
    val state = viewModel.formState.collectAsState().value
    val uiState = viewModel.uiState.collectAsState().value
    val aiLoadingIndex = viewModel.aiLoadingIndex.collectAsState().value
    val projects = state.projects

    var showAiSheet by remember { mutableStateOf(false) }
    var currentAiToolName by remember { mutableStateOf("") }
    var currentAiToolDesc by remember { mutableStateOf("") }
    var activeProjIndex by remember { mutableStateOf(-1) }
    var newTechInput by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()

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

    // Listen for AI results to launch preview sheet
    LaunchedEffect(uiState, aiLoadingIndex) {
        if (aiLoadingIndex >= 0 && (uiState is BuilderUiState.Loading || uiState is BuilderUiState.AiResult)) {
            activeProjIndex = aiLoadingIndex
            showAiSheet = true
        }
    }

    // Helper functions for Project Type encoding
    fun getProjectType(techs: String): String {
        return when {
            techs.startsWith("[Type: ") -> {
                val endIdx = techs.indexOf("]")
                if (endIdx >= 0) techs.substring(7, endIdx) else "Personal"
            }
            else -> "Personal"
        }
    }

    fun getCleanTechs(techs: String): String {
        return if (techs.startsWith("[Type: ")) {
            val endIdx = techs.indexOf("]")
            if (endIdx >= 0) techs.substring(endIdx + 1).trim() else techs
        } else techs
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
                text = "Projects",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Showcase your portfolio, academic work, and open-source contributions.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (projects.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No projects added yet. Tap + Add Project to start.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            projects.forEachIndexed { index, proj ->
                val projectType = getProjectType(proj.technologies)
                val cleanTechs = getCleanTechs(proj.technologies)
                val techList = cleanTechs.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                
                var isScoreExpanded by remember { mutableStateOf(false) }
                var showGithubBadge by remember { mutableStateOf(proj.link.contains("github.com/")) }

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card Header with Trophy icon and Close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(24.dp))
                                Text(
                                    text = "Project #${index + 1}",
                                    color = CyanAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (showGithubBadge) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Success.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, Success.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "GitHub ✓",
                                            color = Success,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { viewModel.removeProject(index) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete",
                                    tint = Error
                                )
                            }
                        }

                        // Project Name (Full Width)
                        OutlinedTextField(
                            value = proj.name,
                            onValueChange = { viewModel.updateProject(index, proj.copy(name = it)) },
                            label = { Text("Project Name") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        // Project Type Chip Selector
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Project Type", color = TextSecondary, fontSize = 12.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Personal", "Open Source", "Academic", "Professional", "Freelance").forEach { type ->
                                    val isSelected = projectType == type
                                    Surface(
                                        onClick = {
                                            viewModel.updateProject(
                                                index, 
                                                proj.copy(technologies = "[Type: $type] $cleanTechs")
                                            )
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) PurplePrimary else BgCard2,
                                        border = BorderStroke(1.dp, if (isSelected) PurplePrimary else BorderDefault),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = type,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Project URL + Auto-Fetch GitHub Integration
                        OutlinedTextField(
                            value = proj.link,
                            onValueChange = { newUrl ->
                                viewModel.updateProject(index, proj.copy(link = newUrl))
                                if (newUrl.contains("github.com/")) {
                                    showGithubBadge = true
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val parts = newUrl.substringAfter("github.com/").split("/")
                                        if (parts.size >= 2) {
                                            val owner = parts[0]
                                            val repo = parts[1].substringBefore("?").substringBefore("#")
                                            try {
                                                val responseJson = java.net.URL("https://api.github.com/repos/$owner/$repo").readText()
                                                val nameValue = responseJson.substringAfter("\"name\":\"").substringBefore("\"")
                                                val descValue = responseJson.substringAfter("\"description\":\"").substringBefore("\"").replace("\\n", " ").replace("\\r", "")
                                                val langValue = responseJson.substringAfter("\"language\":\"").substringBefore("\"")
                                                
                                                withContext(Dispatchers.Main) {
                                                    viewModel.updateProject(index, proj.copy(
                                                        name = nameValue,
                                                        description = descValue,
                                                        technologies = "[Type: $projectType] $langValue",
                                                        link = newUrl
                                                    ))
                                                }
                                            } catch (e: Exception) {
                                                // Fail silently
                                            }
                                        }
                                    }
                                } else {
                                    showGithubBadge = false
                                }
                            },
                            label = { Text("Project Link / GitHub URL") },
                            leadingIcon = {
                                val urlIcon = when {
                                    proj.link.contains("github.com") -> Icons.Default.Code
                                    proj.link.contains("play.google") || proj.link.contains("apps.apple") -> Icons.AutoMirrored.Filled.Launch
                                    else -> Icons.Default.Link
                                }
                                Icon(urlIcon, contentDescription = null, tint = TextSecondary)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        // Tech Stack Chip Input
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tech Stack", color = TextSecondary, fontSize = 12.sp)
                            
                            // Visual Chips
                            if (techList.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    techList.forEach { tech ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = BgCard2,
                                            border = BorderStroke(1.dp, BorderDefault)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(text = tech, color = TextPrimary, fontSize = 11.sp)
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove Tech",
                                                    tint = TextSecondary,
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clickable {
                                                            val updatedList = techList.toMutableList().apply { remove(tech) }
                                                            viewModel.updateProject(index, proj.copy(technologies = "[Type: $projectType] ${updatedList.joinToString(", ")}"))
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Sub-textfield to append new tech
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newTechInput,
                                    onValueChange = { newTechInput = it },
                                    placeholder = { Text("E.g. Room, Dagger Hilt") },
                                    modifier = Modifier.weight(1f),
                                    colors = textFieldColors,
                                    shape = fieldShape,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        if (newTechInput.isNotBlank()) {
                                            val newList = techList + newTechInput.trim()
                                            viewModel.updateProject(index, proj.copy(technologies = "[Type: $projectType] ${newList.joinToString(", ")}"))
                                            newTechInput = ""
                                        }
                                    })
                                )
                                IconButton(
                                    onClick = {
                                        if (newTechInput.isNotBlank()) {
                                            val newList = techList + newTechInput.trim()
                                            viewModel.updateProject(index, proj.copy(technologies = "[Type: $projectType] ${newList.joinToString(", ")}"))
                                            newTechInput = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(BgCard, RoundedCornerShape(12.dp))
                                        .border(1.dp, BorderDefault, RoundedCornerShape(12.dp))
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Tech", tint = CyanAccent)
                                }
                            }
                        }

                        // Project Description Textarea
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Description & Impact", color = TextSecondary, fontSize = 12.sp)
                            OutlinedTextField(
                                value = proj.description,
                                onValueChange = { viewModel.updateProject(index, proj.copy(description = it)) },
                                placeholder = { Text("Describe your project, features, and achievements...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 200.dp),
                                colors = textFieldColors,
                                shape = fieldShape
                            )
                        }

                        // Project AI Tools Strip
                        Text("AI Project Helpers", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Enhance
                            Surface(
                                onClick = {
                                    currentAiToolName = "✦ AI Enhance"
                                    currentAiToolDesc = "Rewrites with impact-driven technical verbs."
                                    viewModel.improveProject(index)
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

                            // 2. ATS Optimize
                            Surface(
                                onClick = {
                                    currentAiToolName = "⟳ ATS Optimize"
                                    currentAiToolDesc = "Embeds ATS keywords from target job description."
                                    viewModel.improveProject(index)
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
                                    Icon(Icons.Default.LockReset, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(14.dp))
                                    Text("ATS Keywords", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Project Scoring Widget (collapsed by default)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isScoreExpanded = !isScoreExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isScoreExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isScoreExpanded) "Hide Project Score" else "▲ Score this project",
                                    color = CyanAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (isScoreExpanded) {
                                // Simple score heuristic
                                var score = 40
                                if (proj.description.length > 80) score += 30
                                if (techList.size >= 2) score += 20
                                if (proj.link.isNotEmpty()) score += 10

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(BgDeep, RoundedCornerShape(12.dp))
                                        .border(1.dp, BorderDefault, RoundedCornerShape(12.dp))
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { score / 100f },
                                            color = if (score >= 80) Success else if (score >= 60) Warning else Error,
                                            trackColor = BorderDefault,
                                            strokeWidth = 6.dp,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Text(
                                            text = "$score",
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Project Score Tips", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        if (proj.description.length < 80) {
                                            Text(
                                                text = "• Description too short. Tap to add details.",
                                                color = Warning,
                                                fontSize = 11.sp,
                                                modifier = Modifier.clickable {
                                                    viewModel.updateProject(
                                                        index, 
                                                        proj.copy(description = "${proj.description.trim()}\n• Engineered application frontend using Jetpack Compose.")
                                                    )
                                                }
                                            )
                                        }
                                        if (techList.isEmpty()) {
                                            Text("• Add technologies used.", color = Warning, fontSize = 11.sp)
                                        }
                                        if (proj.link.isEmpty()) {
                                            Text("• Link to live code or store deployment.", color = Warning, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Project Main Action Button below cards
        NeonButton(
            text = "+ Add Project",
            isOutlined = true,
            onClick = { viewModel.addProject(Project()) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    }

    // AI Output Bottom Sheet (Writers preview)
    if (showAiSheet && activeProjIndex >= 0) {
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

                HorizontalDivider(color = BorderDefault)

                // Output stream box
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
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = CyanAccent, modifier = Modifier.size(32.dp))
                                Text("AI rewriting...", color = TextSecondary, fontSize = 13.sp)
                            }
                        }
                        is BuilderUiState.AiResult -> {
                            var displayedText by remember { mutableStateOf("") }
                            LaunchedEffect(uiState.result) {
                                displayedText = ""
                                for (char in uiState.result) {
                                    displayedText += char
                                    kotlinx.coroutines.delay(4)
                                }
                            }
                            Text(text = displayedText, color = TextPrimary, fontSize = 14.sp)
                        }
                        is BuilderUiState.Error -> {
                            Text(text = uiState.message, color = Error, fontSize = 14.sp)
                        }
                        else -> {
                            val currentDesc = projects.getOrNull(activeProjIndex)?.description ?: ""
                            Text(text = currentDesc, color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.undo()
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
            }
        }
    }
}
