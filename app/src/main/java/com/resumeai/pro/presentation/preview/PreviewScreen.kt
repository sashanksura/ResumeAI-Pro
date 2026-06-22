package com.resumeai.pro.presentation.preview

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.resumeai.pro.domain.model.ATSResult
import com.resumeai.pro.presentation.navigation.Screen
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.HolographicCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.components.ParticleBackground
import com.resumeai.pro.ui.theme.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.delay
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    navController: NavController,
    resumeId: String,
    viewModel: PreviewViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    LaunchedEffect(resumeId) {
        viewModel.loadResume(resumeId)
    }

    val resume = viewModel.resume.collectAsState().value
    val uiState = viewModel.uiState.collectAsState().value
    val atsResult = viewModel.atsResult.collectAsState().value
    var showJobDescDialog by remember { mutableStateOf(false) }
    var jobDescText by remember { mutableStateOf("") }
    var jobMatchMode by remember { mutableStateOf(false) } // false=ATS, true=JobMatch

    // Transient export success states for button feedback
    var pdfExportSuccess by remember { mutableStateOf(false) }
    var docxExportSuccess by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(resume) {
        if (resume != null && atsResult == null && resume.jobDescription.isNotEmpty()) {
            viewModel.atsOptimize(resume.jobDescription)
        }
    }

    LaunchedEffect(uiState) {
        when (uiState) {
            is PreviewUiState.ExportSuccess -> {
                if (uiState.message.contains("PDF")) {
                    pdfExportSuccess = true
                    launch {
                        delay(1500)
                        pdfExportSuccess = false
                        viewModel.clearUiState()
                    }
                } else if (uiState.message.contains("DOCX")) {
                    docxExportSuccess = true
                    launch {
                        delay(1500)
                        docxExportSuccess = false
                        viewModel.clearUiState()
                    }
                }
            }
            is PreviewUiState.Error -> {
                val format = if (uiState.message.contains("PDF")) "PDF" else "DOCX"
                val result = snackbarHostState.showSnackbar(
                    message = uiState.message,
                    actionLabel = "Retry",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    if (format == "PDF") {
                        viewModel.exportPdf(context)
                    } else {
                        viewModel.exportDocx(context)
                    }
                }
                viewModel.clearUiState()
            }
            else -> {}
        }
    }

    var pendingExportFormat by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            if (pendingExportFormat == "PDF") {
                viewModel.exportPdf(context)
            } else if (pendingExportFormat == "DOCX") {
                viewModel.exportDocx(context)
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Storage permission is required to save files.")
            }
        }
        pendingExportFormat = null
    }

    fun handleExport(format: String) {
        if (android.os.Build.VERSION.SDK_INT < 29) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                pendingExportFormat = format
                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                if (format == "PDF") viewModel.exportPdf(context) else viewModel.exportDocx(context)
            }
        } else {
            if (format == "PDF") viewModel.exportPdf(context) else viewModel.exportDocx(context)
        }
    }

    // Parse job match percentage if available, otherwise default to "82%" as in mockup
    val matchResultText = (uiState as? PreviewUiState.AiResult)?.takeIf { it.title == "Job Match Analysis" }?.result
    val matchPercent = remember(matchResultText) {
        if (matchResultText != null) {
            val match = Regex("(\\d+)%").find(matchResultText)
            match?.groupValues?.get(1)?.let { "$it%" } ?: "82%"
        } else null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resume Preview", color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.loadAsDraft(initialStep = 0)
                        navController.navigate(Screen.Builder.route)
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = CyanAccent)
                    }
                    IconButton(onClick = { /* WIP Share Feature */ }) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = CyanAccent)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDeep)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (resume != null && uiState !is PreviewUiState.Exporting) {
                val isPdfExporting = uiState is PreviewUiState.Exporting && uiState.format == "PDF"
                val isDocxExporting = uiState is PreviewUiState.Exporting && uiState.format == "DOCX"
                val isAnyExporting = uiState is PreviewUiState.Exporting

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = BgDeep,
                    border = BorderStroke(1.dp, BorderDefault)
                ) {
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { handleExport("PDF") },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            enabled = !isAnyExporting && uiState !is PreviewUiState.Loading && !pdfExportSuccess && !docxExportSuccess
                        ) {
                            if (isPdfExporting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Preparing...", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            } else if (pdfExportSuccess) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Saved!", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Export PDF", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { handleExport("DOCX") },
                            border = BorderStroke(1.5.dp, CyanAccent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            enabled = !isAnyExporting && uiState !is PreviewUiState.Loading && !pdfExportSuccess && !docxExportSuccess
                        ) {
                            if (isDocxExporting) {
                                CircularProgressIndicator(
                                    color = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Preparing...", color = CyanAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            } else if (docxExportSuccess) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Saved!", color = CyanAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Article,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Export Word", color = CyanAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        containerColor = BgDeep
    ) { padding ->
        if (resume == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                ParticleBackground(alpha = 0.2f)
                CircularProgressIndicator(color = CyanAccent, strokeWidth = 3.dp, modifier = Modifier.size(48.dp))
            }
        } else if (uiState is PreviewUiState.Exporting) {
            ExportLoadingScreen(
                modifier = Modifier.padding(padding),
                progress = uiState.progress,
                statusMessage = uiState.statusMessage,
                format = uiState.format
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                ParticleBackground(alpha = 0.15f)
                
                var isVisible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { isVisible = true }
                
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(600)) + slideInVertically(initialOffsetY = { it / 4 }),
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
                    ) {
                        item {
                            ATSScoreBanner(
                                atsResult = atsResult,
                                isLoading = uiState is PreviewUiState.Loading,
                                hasJobDescription = resume.jobDescription.isNotEmpty(),
                                isError = uiState is PreviewUiState.Error,
                                onViewAnalysis = {
                                    coroutineScope.launch {
                                        if (lazyListState.layoutInfo.totalItemsCount > 0) {
                                            lazyListState.animateScrollToItem(lazyListState.layoutInfo.totalItemsCount - 1)
                                        }
                                    }
                                },
                                onAnalyzeNow = {
                                    if (resume.jobDescription.isEmpty()) {
                                        jobMatchMode = false
                                        showJobDescDialog = true
                                    } else {
                                        viewModel.atsOptimize(resume.jobDescription)
                                    }
                                }
                            )
                        }

                        item {
                            // 2. Full-width zoomable resume preview card
                            var scale by remember { mutableStateOf(1f) }
                            var offset by remember { mutableStateOf(Offset.Zero) }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .pointerInput(Unit) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            scale = (scale * zoom).coerceIn(1f, 3f)
                                            if (scale > 1f) {
                                                offset += pan
                                            } else {
                                                offset = Offset.Zero
                                            }
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                if (scale > 1f) {
                                                    scale = 1f
                                                    offset = Offset.Zero
                                                } else {
                                                    scale = 1.8f
                                                }
                                            }
                                        )
                                    }
                            ) {
                                HolographicCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer(
                                            scaleX = scale,
                                            scaleY = scale,
                                            translationX = offset.x,
                                            translationY = offset.y
                                        )
                                        .shadow(
                                            elevation = 12.dp,
                                            shape = RoundedCornerShape(16.dp),
                                            spotColor = CyanAccent.copy(alpha = 0.12f),
                                            ambientColor = CyanAccent.copy(alpha = 0.12f)
                                        )
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.linearGradient(listOf(CyanAccent, PurplePrimary)),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(24.dp)) {
                                            // Profile photo + Header
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val photoUri = resume.personalInfo.photoUri
                                                if (!photoUri.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(Uri.parse(photoUri))
                                                            .crossfade(true)
                                                            .build(),
                                                        contentDescription = "Profile Photo",
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(CircleShape)
                                                            .border(2.dp, CyanAccent, CircleShape),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                    Spacer(modifier = Modifier.width(16.dp))
                                                }
                                                Column {
                                                    Text(
                                                        text = resume.personalInfo.fullName.ifEmpty { "Your Name" },
                                                        color = TextPrimary,
                                                        fontSize = 24.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = resume.personalInfo.jobTitle.ifEmpty { "Target Designation" },
                                                        color = CyanAccent,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = listOf(resume.personalInfo.email, resume.personalInfo.phone, resume.personalInfo.location)
                                                    .filter { it.isNotEmpty() }
                                                    .joinToString(" • "),
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )

                                            // Links
                                            val links = listOfNotNull(
                                                resume.personalInfo.linkedinUrl.takeIf { it.isNotEmpty() },
                                                resume.personalInfo.githubUrl.takeIf { it.isNotEmpty() },
                                                resume.personalInfo.portfolioUrl.takeIf { it.isNotEmpty() }
                                            )
                                            if (links.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = links.joinToString(" | "),
                                                    color = PurpleLight,
                                                    fontSize = 10.sp
                                                )
                                            }

                                            // Professional Summary
                                            Spacer(modifier = Modifier.height(16.dp))
                                            HorizontalDivider(color = BorderDefault)
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text("PROFESSIONAL SUMMARY", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            if (resume.summary.isNotEmpty()) {
                                                Text(resume.summary, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
                                            } else {
                                                Text(
                                                    text = "No professional summary added yet · Edit →",
                                                    color = TextMuted,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier
                                                        .clickable {
                                                            viewModel.loadAsDraft(initialStep = 6)
                                                            navController.navigate(Screen.Builder.route)
                                                        }
                                                        .padding(vertical = 4.dp)
                                                )
                                            }

                                            // Work Experience
                                            Spacer(modifier = Modifier.height(16.dp))
                                            HorizontalDivider(color = BorderDefault)
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text("WORK EXPERIENCE", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                            if (resume.experiences.isNotEmpty()) {
                                                resume.experiences.forEach { exp ->
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(exp.jobTitle, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    Text("${exp.company} | ${exp.startDate} – ${exp.endDate}", color = TextSecondary, fontSize = 11.sp)
                                                    if (exp.description.isNotEmpty()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(exp.description, color = TextPrimary.copy(alpha = 0.9f), fontSize = 11.sp, lineHeight = 16.sp)
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "No work experience added yet · Edit →",
                                                    color = TextMuted,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier
                                                        .clickable {
                                                            viewModel.loadAsDraft(initialStep = 3)
                                                            navController.navigate(Screen.Builder.route)
                                                        }
                                                        .padding(vertical = 4.dp)
                                                )
                                            }

                                            // Education
                                            Spacer(modifier = Modifier.height(16.dp))
                                            HorizontalDivider(color = BorderDefault)
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text("EDUCATION", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                            if (resume.educations.isNotEmpty()) {
                                                resume.educations.forEach { edu ->
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text("${edu.degree} in ${edu.fieldOfStudy}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    val eduLine = buildString {
                                                        append(edu.institution)
                                                        if (edu.startYear.isNotEmpty()) append(" | ${edu.startYear} – ${edu.endYear}")
                                                        if (edu.gpa.isNotEmpty()) append(" | GPA/Grade: ${edu.gpa}")
                                                    }
                                                    Text(eduLine, color = TextSecondary, fontSize = 11.sp)
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "No education details added yet · Edit →",
                                                    color = TextMuted,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier
                                                        .clickable {
                                                            viewModel.loadAsDraft(initialStep = 2)
                                                            navController.navigate(Screen.Builder.route)
                                                        }
                                                        .padding(vertical = 4.dp)
                                                )
                                            }

                                            // Skills
                                            Spacer(modifier = Modifier.height(16.dp))
                                            HorizontalDivider(color = BorderDefault)
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text("SKILLS", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            if (resume.skills.isNotEmpty()) {
                                                Text(
                                                    text = resume.skills.joinToString(" • ") { it.name },
                                                    color = TextPrimary,
                                                    fontSize = 11.sp
                                                )
                                            } else {
                                                Text(
                                                    text = "No skills added yet · Edit →",
                                                    color = TextMuted,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier
                                                        .clickable {
                                                            viewModel.loadAsDraft(initialStep = 4)
                                                            navController.navigate(Screen.Builder.route)
                                                        }
                                                        .padding(vertical = 4.dp)
                                                )
                                            }

                                            // Projects
                                            Spacer(modifier = Modifier.height(16.dp))
                                            HorizontalDivider(color = BorderDefault)
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text("PROJECTS", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                            if (resume.projects.isNotEmpty()) {
                                                resume.projects.forEach { proj ->
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(proj.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                        if (proj.link.isNotEmpty()) {
                                                            Text(proj.link, color = PurpleLight, fontSize = 10.sp)
                                                        }
                                                    }
                                                    if (proj.technologies.isNotEmpty()) {
                                                        Text("Technologies: ${proj.technologies}", color = TextSecondary, fontSize = 11.sp)
                                                    }
                                                    if (proj.description.isNotEmpty()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(proj.description, color = TextPrimary.copy(alpha = 0.9f), fontSize = 11.sp, lineHeight = 16.sp)
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "No projects added yet · Edit →",
                                                    color = TextMuted,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier
                                                        .clickable {
                                                            viewModel.loadAsDraft(initialStep = 5)
                                                            navController.navigate(Screen.Builder.route)
                                                        }
                                                        .padding(vertical = 4.dp)
                                                )
                                            }
                                        }

                                        // Floating edit button at bottom-right corner of card
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(12.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    viewModel.loadAsDraft(initialStep = 0)
                                                    navController.navigate(Screen.Builder.route)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                                shape = RoundedCornerShape(100.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.height(36.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextPrimary, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("AI Power Tools", color = CyanAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }

                        item {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AIToolListItem(
                                    icon = Icons.Default.AutoAwesome,
                                    title = "AI Improve",
                                    description = "Get AI feedback to enhance impact, metrics and phrasing",
                                    onClick = { viewModel.improveResume() },
                                    enabled = uiState !is PreviewUiState.Loading
                                )
                                
                                AIToolListItem(
                                    icon = Icons.Default.VerifiedUser,
                                    title = "ATS Score",
                                    description = "Analyze ATS score and identify missing keywords",
                                    stat = if (atsResult != null) "${atsResult.overallScore}%" else null,
                                    onClick = {
                                        if (resume.jobDescription.isEmpty()) {
                                            jobMatchMode = false
                                            showJobDescDialog = true
                                        } else {
                                            viewModel.atsOptimize(resume.jobDescription)
                                        }
                                    },
                                    enabled = uiState !is PreviewUiState.Loading
                                )
                                
                                AIToolListItem(
                                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                                    title = "Job Match",
                                    description = "Evaluate alignment with a target job description",
                                    stat = matchPercent,
                                    onClick = {
                                        jobMatchMode = true
                                        showJobDescDialog = true
                                    },
                                    enabled = uiState !is PreviewUiState.Loading
                                )
                                
                                AIToolListItem(
                                    icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
                                    title = "Format AI",
                                    description = "Check layout consistency, margins and structure",
                                    onClick = { viewModel.analyzeFormatting() },
                                    enabled = uiState !is PreviewUiState.Loading
                                )
                            }
                        }

                        if (uiState is PreviewUiState.Loading) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CircularProgressIndicator(color = CyanAccent, modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("AI is analyzing your resume...", color = TextSecondary, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(onClick = { viewModel.cancelAiOperation() }) {
                                            Text("Cancel", color = Error, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState is PreviewUiState.AiResult) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = uiState.title,
                                                color = CyanAccent,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = { viewModel.clearUiState() },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = uiState.result,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState is PreviewUiState.Error) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Error, contentDescription = null, tint = Error, modifier = Modifier.size(20.dp))
                                        Text(uiState.message, color = Error, fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        if (uiState is PreviewUiState.ExportSuccess) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Success, modifier = Modifier.size(20.dp))
                                        Text(uiState.message, color = Success, fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        if (atsResult != null) {
                            item {
                                ATSDashboard(
                                    atsResult = atsResult,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Job description dialog
    if (showJobDescDialog) {
        AlertDialog(
            onDismissRequest = { showJobDescDialog = false },
            title = {
                Text(
                    text = if (jobMatchMode) "Paste Job Description" else "Enter Job Description (optional)",
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = jobDescText,
                    onValueChange = { jobDescText = it },
                    label = { Text("Job Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderDefault,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = BgCard2,
                        unfocusedContainerColor = BgCard2,
                        cursorColor = CyanAccent,
                        focusedLabelColor = CyanAccent,
                        unfocusedLabelColor = TextSecondary
                    )
                )
            },
            confirmButton = {
                NeonButton(
                    text = "Analyze",
                    onClick = {
                        showJobDescDialog = false
                        if (jobMatchMode) {
                            viewModel.jobMatch(jobDescText)
                        } else {
                            viewModel.atsOptimize(jobDescText)
                        }
                    }
                )
            },
            dismissButton = {
                NeonButton(
                    text = "Cancel",
                    isOutlined = true,
                    onClick = { showJobDescDialog = false }
                )
            },
            containerColor = BgDeep,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun ATSScoreBanner(
    atsResult: ATSResult?,
    isLoading: Boolean,
    hasJobDescription: Boolean,
    isError: Boolean,
    onViewAnalysis: () -> Unit,
    onAnalyzeNow: () -> Unit
) {
    val score = atsResult?.overallScore
    val scoreProgress = remember { Animatable(0f) }
    LaunchedEffect(score) {
        if (score != null) {
            scoreProgress.animateTo(
                targetValue = score / 100f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 150f)
            )
        } else {
            scoreProgress.snapTo(0f)
        }
    }

    val bannerBgGradient = when {
        isLoading -> Brush.linearGradient(listOf(BgSurface, BgCard))
        score == null -> Brush.linearGradient(listOf(BgSurface, BgCard))
        score >= 80 -> Brush.linearGradient(listOf(Success.copy(alpha = 0.15f), Success.copy(alpha = 0.03f)))
        score >= 60 -> Brush.linearGradient(listOf(Warning.copy(alpha = 0.15f), Warning.copy(alpha = 0.03f)))
        else -> Brush.linearGradient(listOf(Error.copy(alpha = 0.15f), Error.copy(alpha = 0.03f)))
    }

    val bannerBorderColor = when {
        isLoading -> BorderDefault
        score == null -> BorderDefault
        score >= 80 -> Success.copy(alpha = 0.4f)
        score >= 60 -> Warning.copy(alpha = 0.4f)
        else -> Error.copy(alpha = 0.4f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, bannerBorderColor),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bannerBgGradient)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Left: 48dp circular score ring / loader
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = CyanAccent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = TextMuted.copy(alpha = 0.2f),
                                radius = size.width / 2 - 2.dp.toPx(),
                                style = Stroke(width = 4.dp.toPx())
                            )
                            drawArc(
                                color = when {
                                    score == null -> TextMuted
                                    score >= 80 -> Success
                                    score >= 60 -> Warning
                                    else -> Error
                                },
                                startAngle = -90f,
                                sweepAngle = scoreProgress.value * 360f,
                                useCenter = false,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = score?.toString() ?: "--",
                            color = TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Right: Text info
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isLoading) "ATS Analysis" else "ATS Score",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = when {
                            isLoading -> "Analyzing your resume compatibility..."
                            isError -> "Failed to run ATS analysis."
                            !hasJobDescription -> "Add a job description to get your ATS score"
                            score != null -> {
                                val missingCount = atsResult.missingKeywords.size
                                val matchedCount = ((atsResult.keywordMatch / 100f) * 15).toInt()
                                "$matchedCount keywords matched · $missingCount missing"
                            }
                            else -> "Optimize your resume for applicant tracking systems"
                        },
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // CTA action
                if (!isLoading) {
                    Text(
                        text = when {
                            isError -> "Retry →"
                            !hasJobDescription -> "Add JD →"
                            score != null -> "View Analysis →"
                            else -> "Analyze Now →"
                        },
                        color = CyanAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            when {
                                isError || !hasJobDescription || score == null -> onAnalyzeNow()
                                else -> onViewAnalysis()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AIToolListItem(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    description: String,
    stat: String? = null,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Card(
        onClick = if (enabled) onClick else {{}},
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = CyanAccent,
                modifier = Modifier.size(24.dp)
            )
            
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (stat != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyanAccent.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = stat,
                                color = CyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = description,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ExportLoadingScreen(
    modifier: Modifier = Modifier,
    progress: Float,
    statusMessage: String,
    format: String
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "progress_animation"
    )
    val percentValue = (animatedProgress * 100).toInt()

    val infiniteTransition = rememberInfiniteTransition(label = "export_glow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDeep),
        contentAlignment = Alignment.Center
    ) {
        ParticleBackground(alpha = 0.3f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(180.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size((160 * glowScale).dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    PurplePrimary.copy(alpha = 0.15f),
                                    CyanAccent.copy(alpha = 0.05f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )

                Canvas(modifier = Modifier.size(150.dp)) {
                    drawArc(
                        color = TextSecondary.copy(alpha = 0.2f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx())
                    )
                }

                Canvas(modifier = Modifier.size(150.dp)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(PurplePrimary, CyanAccent, PurplePrimary)
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${percentValue}%",
                        color = TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = format,
                        color = CyanAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(300))
            ) {
                Text(
                    text = statusMessage,
                    color = TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Please wait while your document is being prepared",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
    }
}
