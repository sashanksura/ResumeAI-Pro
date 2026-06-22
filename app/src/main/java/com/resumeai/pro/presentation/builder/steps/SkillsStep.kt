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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resumeai.pro.domain.model.Skill
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.presentation.builder.BuilderUiState
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.theme.*

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SkillsStep(viewModel: BuilderViewModel) {
    val state = viewModel.formState.collectAsState().value
    val uiState = viewModel.uiState.collectAsState().value

    val skills = state.skills
    val suggestedSkills = state.suggestedSkills
    val jobDesc = state.jobDescription

    var searchQuery by remember { mutableStateOf("") }

    // Reusable text field colors
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyanAccent,
        unfocusedBorderColor = BorderDefault,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = BgCard,
        unfocusedContainerColor = BgCard,
        cursorColor = CyanAccent,
        focusedLabelColor = CyanAccent,
        unfocusedLabelColor = TextSecondary
    )

    // Helper functions for categorization
    fun categorizeSkill(skill: String): String {
        val s = skill.lowercase().trim()
        val softSkills = setOf("communication", "leadership", "teamwork", "problem solving", "time management", "creativity", "collaboration", "adaptability", "critical thinking", "negotiation", "empathy", "interpersonal", "active listening", "time-management")
        val toolsAndPlatforms = setOf("git", "github", "docker", "kubernetes", "aws", "azure", "gcp", "jira", "figma", "photoshop", "vscode", "android studio", "jenkins", "slack", "trello", "confluence", "tableau", "power bi")
        val certifications = setOf("certified", "certification", "scrum", "pmp", "aws certified", "pmi", "itil", "ccna", "comptia")
        
        return when {
            softSkills.any { s.contains(it) } -> "Soft Skills"
            certifications.any { s.contains(it) } -> "Certifications"
            toolsAndPlatforms.any { s.contains(it) || it.contains(s) } -> "Tools & Platforms"
            else -> "Technical Skills"
        }
    }

    // Role-based default placeholder skills
    val placeholderSkills = remember(state.personalInfo.jobTitle) {
        val title = state.personalInfo.jobTitle.lowercase()
        when {
            title.contains("design") || title.contains("ux") || title.contains("ui") -> listOf(
                "Figma", "UI Design", "UX Research", "Wireframing", "Prototyping", 
                "Communication", "Collaboration", "Adobe Illustrator", "Design Systems"
            )
            title.contains("product") || title.contains("manager") -> listOf(
                "Product Strategy", "Agile", "Roadmapping", "Jira", "SQL",
                "Leadership", "Communication", "Scrum Master Certification", "Confluence"
            )
            title.contains("marketing") || title.contains("sales") -> listOf(
                "SEO", "Google Analytics", "Content Strategy", "Social Media", "CRM",
                "Negotiation", "Public Speaking", "HubSpot", "Copywriting"
            )
            else -> listOf( // Default Software Engineer placeholders
                "Kotlin", "Java", "Jetpack Compose", "Android SDK", "Git",
                "Problem Solving", "Teamwork", "Docker", "AWS Certified Practitioner"
            )
        }
    }

    val activeSkillsList = skills.map { it.name }
    val displaySuggested = suggestedSkills.ifEmpty { placeholderSkills }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Skills",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add skills manually or let AI suggest relevant ones based on your job description.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Warnings Check Zone
        if (jobDesc.isBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Warning.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, Warning.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Warning, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Add a job description (Step 2) for AI-tailored suggestions",
                        color = Warning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (skills.size < 3) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Error.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, Error.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = Error, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Add at least 3 skills to strengthen your resume",
                        color = Error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 1. Search & Add input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search or type a skill...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                modifier = Modifier.weight(1f),
                colors = textFieldColors,
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (searchQuery.isNotBlank()) {
                        viewModel.addSkill(Skill(name = searchQuery, category = categorizeSkill(searchQuery)))
                        searchQuery = ""
                    }
                })
            )
            IconButton(
                onClick = {
                    if (searchQuery.isNotBlank()) {
                        viewModel.addSkill(Skill(name = searchQuery, category = categorizeSkill(searchQuery)))
                        searchQuery = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(BgCard, RoundedCornerShape(12.dp))
                    .border(1.dp, BorderDefault, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Skill", tint = CyanAccent)
            }
        }

        // 2. AI Suggestions trigger button (immediately below search)
        Button(
            onClick = { viewModel.suggestSkills() },
            enabled = uiState !is BuilderUiState.Loading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PurplePrimary,
                contentColor = TextPrimary,
                disabledContainerColor = PurplePrimary.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(24.dp)
        ) {
            if (uiState is BuilderUiState.Loading) {
                CircularProgressIndicator(color = TextPrimary, modifier = Modifier.size(18.dp))
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Text("✦ AI Suggest Skills based on your job", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Status or Error logs
        if (uiState is BuilderUiState.Error) {
            Text(text = uiState.message, color = Error, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
        }

        // 3. Added Skills zone (Chip Cloud)
        if (skills.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Added Skills", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    skills.take(30).forEachIndexed { idx, skill ->
                        InputChip(
                            selected = true,
                            onClick = { viewModel.removeSkill(idx) },
                            label = { Text(skill.name, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                labelColor = TextPrimary,
                                containerColor = PurplePrimary,
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = TextPrimary
                            ),
                            border = null
                        )
                    }
                    if (skills.size > 30) {
                        Text(
                            text = "+${skills.size - 30} more",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
            HorizontalDivider(color = BorderDefault)
        }

        // 4. Suggestions zone (Categorized chip rows)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = if (suggestedSkills.isNotEmpty()) "Recommended Skills" else "Common Skills for your Role",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            val categories = listOf("Technical Skills", "Soft Skills", "Tools & Platforms", "Certifications")
            
            categories.forEach { category ->
                val categorizedChips = displaySuggested.filter { categorizeSkill(it) == category }
                if (categorizedChips.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = category, color = TextSecondary, fontSize = 12.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categorizedChips.forEach { skill ->
                                val isAdded = activeSkillsList.any { it.equals(skill, ignoreCase = true) }
                                val isAtsRecommended = suggestedSkills.isNotEmpty() // Mark as ATS recommended if suggested by AI

                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp, end = 4.dp)
                                        .animateContentSize()
                                ) {
                                    InputChip(
                                        selected = isAdded,
                                        onClick = {
                                            if (isAdded) {
                                                val existingIndex = skills.indexOfFirst { it.name.equals(skill, ignoreCase = true) }
                                                if (existingIndex >= 0) viewModel.removeSkill(existingIndex)
                                            } else {
                                                viewModel.addSkill(Skill(name = skill, category = category))
                                            }
                                        },
                                        label = { Text(skill, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                                        leadingIcon = if (isAdded) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp), tint = TextPrimary) }
                                        } else null,
                                        colors = InputChipDefaults.inputChipColors(
                                            labelColor = if (isAdded) TextPrimary else TextSecondary,
                                            containerColor = if (isAdded) PurplePrimary else BgCard2,
                                            selectedContainerColor = PurplePrimary,
                                            selectedLabelColor = TextPrimary
                                        ),
                                        border = if (isAdded) null else BorderStroke(
                                            width = 1.dp,
                                            color = if (isAtsRecommended) CyanAccent.copy(alpha = 0.5f) else BorderDefault
                                        )
                                    )

                                    if (isAtsRecommended && !isAdded) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 4.dp, y = (-4).dp)
                                                .background(CyanAccent, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "ATS",
                                                color = BgDeep,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
