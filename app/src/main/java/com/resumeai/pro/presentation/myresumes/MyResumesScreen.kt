package com.resumeai.pro.presentation.myresumes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.resumeai.pro.data.export.TemplateConfig
import com.resumeai.pro.data.export.TemplateEngine
import com.resumeai.pro.domain.model.Resume
import com.resumeai.pro.domain.repository.ResumeRepository
import com.resumeai.pro.presentation.navigation.Screen
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.HolographicCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.components.ParticleBackground
import com.resumeai.pro.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import android.util.Log
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.google.gson.Gson

@HiltViewModel
class MyResumesViewModel @Inject constructor(
    private val repository: ResumeRepository
) : ViewModel() {
    val resumes: StateFlow<List<Resume>> = repository.getAllResumes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            try {
                Log.d("MyResumesViewModel", "Refreshing resumes from cloud...")
                repository.refreshFromCloud()
            } catch (e: Exception) {
                Log.e("MyResumesViewModel", "Failed to refresh resumes from cloud: ${e.message}", e)
            }
        }
    }

    val templates: List<TemplateConfig> = TemplateEngine.getAllTemplates()
    var selectedTemplateId by mutableStateOf("ats_modern")

    fun deleteResume(id: String) {
        viewModelScope.launch { repository.deleteResume(id) }
    }

    fun startNewResume(onNavigate: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteDraft()
            } catch (e: Exception) {}
            onNavigate()
        }
    }

    fun loadDraftResume(resume: Resume, onNavigate: () -> Unit) {
        viewModelScope.launch {
            try {
                val gson = Gson()
                val draft = com.resumeai.pro.data.local.DraftEntity(
                    name = resume.personalInfo.fullName.ifEmpty { "Draft" },
                    templateId = resume.templateId,
                    personalInfoJson = gson.toJson(resume.personalInfo),
                    experiencesJson = gson.toJson(resume.experiences),
                    educationsJson = gson.toJson(resume.educations),
                    skillsJson = gson.toJson(resume.skills),
                    suggestedSkillsJson = gson.toJson(emptyList<String>()),
                    projectsJson = gson.toJson(resume.projects),
                    summary = resume.summary,
                    jobDescription = resume.jobDescription,
                    jobDescriptionUrl = resume.jobDescriptionUrl,
                    selectedTone = "Professional",
                    currentStep = 0,
                    accentColor = resume.accentColor,
                    lastModifiedAt = System.currentTimeMillis(),
                    resumeId = resume.id
                )
                repository.saveDraft(draft)
            } catch (e: Exception) {}
            onNavigate()
        }
    }
}

// ---------------------------------------------------------------------------
// Tab enum
// ---------------------------------------------------------------------------

private enum class MyResumesTab { RESUMES, TEMPLATES }

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyResumesScreen(
    navController: NavController,
    viewModel: MyResumesViewModel = hiltViewModel()
) {
    val resumes = viewModel.resumes.collectAsState()
    var activeTab by remember { mutableStateOf(MyResumesTab.RESUMES) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("My Library", color = StarWhite, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = StarWhite)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepSpace)
                )
                // Tab Row
                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = DeepSpace,
                    contentColor = CyberCyan,
                    indicator = { tabPositions ->
                        val tabPosition = tabPositions[activeTab.ordinal]
                        Box(
                            Modifier
                                .tabIndicatorOffset(tabPosition)
                                .height(2.dp)
                                .background(CyberCyan)
                        )
                    }
                ) {
                    Tab(
                        selected = activeTab == MyResumesTab.RESUMES,
                        onClick = { activeTab = MyResumesTab.RESUMES },
                        text = {
                            Text(
                                "Resumes",
                                color = if (activeTab == MyResumesTab.RESUMES) CyberCyan else MoonGray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    )
                    Tab(
                        selected = activeTab == MyResumesTab.TEMPLATES,
                        onClick = { activeTab = MyResumesTab.TEMPLATES },
                        text = {
                            Text(
                                "Templates",
                                color = if (activeTab == MyResumesTab.TEMPLATES) CyberCyan else MoonGray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    )
                }
            }
        },
        containerColor = DeepSpace
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(DeepSpace)
        ) {
            ParticleBackground(alpha = 0.2f)

            when (activeTab) {
                MyResumesTab.RESUMES -> ResumesTab(
                    resumes = resumes.value,
                    onResumeClick = { resume ->
                        if (resume.status == "draft") {
                            viewModel.loadDraftResume(resume) {
                                navController.navigate(Screen.Builder.route)
                            }
                        } else {
                            navController.navigate(Screen.Preview.createRoute(resume.id))
                        }
                    },
                    onDeleteResume = { viewModel.deleteResume(it) },
                    onCreateResume = { viewModel.startNewResume { navController.navigate(Screen.Builder.route) } }
                )
                MyResumesTab.TEMPLATES -> TemplatesTab(
                    templates = viewModel.templates,
                    selectedId = viewModel.selectedTemplateId,
                    onSelect = { viewModel.selectedTemplateId = it }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Resumes tab
// ---------------------------------------------------------------------------

@Composable
private fun ResumesTab(
    resumes: List<Resume>,
    onResumeClick: (Resume) -> Unit,
    onDeleteResume: (String) -> Unit,
    onCreateResume: () -> Unit
) {
    if (resumes.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Description, contentDescription = null, tint = MoonGray, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text("No resumes yet", color = StarWhite, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Start building your first resume", color = MoonGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            NeonButton(text = "Create Resume", onClick = onCreateResume)
        }
    } else {
        LazyColumn(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(resumes) { resume ->
                HolographicCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onResumeClick(resume) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = resume.name.ifEmpty { "Untitled" },
                                    color = StarWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (resume.status == "draft") {
                                    Box(
                                        modifier = Modifier
                                            .background(Warning.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Draft", color = Warning, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(resume.templateId, color = CyberCyan, fontSize = 12.sp)
                                val syncIcon = when (resume.syncStatus) {
                                    "synced"  -> Icons.Outlined.CloudDone
                                    "pending" -> Icons.Outlined.Sync
                                    "failed"  -> Icons.Outlined.CloudOff
                                    else      -> null
                                }
                                val syncIconColor = when (resume.syncStatus) {
                                    "synced"  -> MoonGray
                                    "pending" -> CyberCyan
                                    "failed"  -> ErrorRed
                                    else      -> MoonGray
                                }
                                if (syncIcon != null) {
                                    Icon(
                                        imageVector = syncIcon,
                                        contentDescription = resume.syncStatus,
                                        tint = syncIconColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { resume.completionPercent / 100f },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = CyberCyan,
                                trackColor = MoonGray.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${resume.completionPercent}% complete", color = MoonGray, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onDeleteResume(resume.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Templates tab (folded in from TemplatesScreen)
// ---------------------------------------------------------------------------

@Composable
private fun TemplatesTab(
    templates: List<TemplateConfig>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Choose a layout", color = StarWhite, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text("${templates.size} templates", color = MoonGray, fontSize = 12.sp)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(templates) { template ->
                val isSelected = selectedId == template.id
                val gradientColors = template.gradientColors.map { hex ->
                    try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { NebulaPurple }
                }.ifEmpty { listOf(NebulaPurple, CyberCyan) }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (isSelected) Modifier.border(2.dp, CyberCyan, RoundedCornerShape(16.dp))
                            else Modifier.border(1.dp, MoonGray.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        )
                        .clickable { onSelect(template.id) },
                    color = CosmicCard,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        // Gradient preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(gradientColors)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.8f)))
                                Box(Modifier.fillMaxWidth(0.4f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.5f)))
                                Spacer(Modifier.height(6.dp))
                                repeat(4) {
                                    Box(Modifier.fillMaxWidth(0.9f).height(3.dp).clip(RoundedCornerShape(1.5.dp)).background(Color.White.copy(alpha = 0.3f)))
                                }
                                Spacer(Modifier.height(4.dp))
                                repeat(3) {
                                    Box(Modifier.fillMaxWidth(0.8f).height(3.dp).clip(RoundedCornerShape(1.5.dp)).background(Color.White.copy(alpha = 0.2f)))
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = CyberCyan,
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = template.name,
                            color = if (isSelected) CyberCyan else StarWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(text = template.description, color = MoonGray, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
