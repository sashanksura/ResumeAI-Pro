package com.resumeai.pro.presentation.generation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.resumeai.pro.presentation.navigation.Screen
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.components.ParticleBackground
import com.resumeai.pro.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun GenerationScreen(
    navController: NavController,
    resumeId: String,
    viewModel: GenerationViewModel = hiltViewModel()
) {
    LaunchedEffect(resumeId) {
        viewModel.startGeneration(resumeId)
    }

    val state = viewModel.state.collectAsState().value
    val haptic = LocalHapticFeedback.current
    var showCancelConfirm by remember { mutableStateOf(false) }
    var secondsRemaining by remember { mutableStateOf(45) }

    // Time estimate count down updates every 5 seconds
    LaunchedEffect(state.isComplete) {
        if (!state.isComplete) {
            while (secondsRemaining > 5) {
                delay(5000)
                if (secondsRemaining > 5) {
                    secondsRemaining -= 5
                }
            }
        } else {
            secondsRemaining = 0
        }
    }

    // Trigger haptic feedback on stage completion
    LaunchedEffect(state.stepIndex) {
        if (state.stepIndex > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Navigate to preview once complete
    LaunchedEffect(state.isComplete) {
        if (state.isComplete) {
            delay(1200)
            navController.navigate(Screen.Preview.createRoute(resumeId)) {
                popUpTo(Screen.Generation.route) { inclusive = true }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep),
        contentAlignment = Alignment.Center
    ) {
        ParticleBackground(alpha = 0.3f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Title
            Text(
                text = if (state.isComplete) "Resume Ready! 🎉" else "Building Your Resume",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            // Progress ring
            Box(
                modifier = Modifier.height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!state.isComplete) {
                    GenerationProgressRing(progress = state.progress, currentStep = state.currentStep)
                } else {
                    // Success icon
                    val infiniteTransition = rememberInfiniteTransition(label = "success_pulse")
                    val scale by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.1f,
                        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
                        label = "success_scale"
                    )
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Complete",
                        tint = Success,
                        modifier = Modifier
                            .size(100.dp)
                            .scale(scale)
                    )
                }
            }

            // Time estimate indicator
            if (!state.isComplete) {
                Text(
                    text = "About $secondsRemaining seconds remaining",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = "Processing complete",
                    color = Success,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Steps checklist (LazyColumn for dynamic list of stages)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                val allSteps = listOf(
                    "Analyzing Candidate Profile",
                    "Extracting Skills",
                    "Reading Job Description",
                    "Calculating ATS Keywords",
                    "Generating Resume Content",
                    "Formatting Document",
                    "Finalizing"
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(allSteps) { index, step ->
                        val isDone = index < state.stepIndex
                        val isCurrent = index == state.stepIndex
                        val simulatedTimes = listOf("(1.2s)", "(1.0s)", "(1.2s)", "(1.5s)", "(2.0s)", "(1.2s)", "(0.8s)")
                        val timeTaken = if (index < simulatedTimes.size) simulatedTimes[index] else "(1.0s)"

                        GenerationStepRow(
                            step = step,
                            isDone = isDone,
                            isCurrent = isCurrent,
                            timeTaken = timeTaken
                        )
                    }
                }
            }

            // Rotating Tip Cards
            TipCardRotator()

            Spacer(modifier = Modifier.height(8.dp))

            // Navigation Button / Cancel safety
            if (state.isComplete) {
                NeonButton(
                    text = "Preview Resume →",
                    onClick = {
                        navController.navigate(Screen.Preview.createRoute(resumeId)) {
                            popUpTo(Screen.Generation.route) { inclusive = true }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Cancel",
                    color = TextMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { showCancelConfirm = true }
                        .padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Cancel Confirm Dialog
        if (showCancelConfirm) {
            AlertDialog(
                onDismissRequest = { showCancelConfirm = false },
                title = {
                    Text(
                        text = "Cancel Generation?",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Are you sure you want to cancel building your resume? You will lose all current progress.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Error),
                        shape = RoundedCornerShape(100.dp),
                        onClick = {
                            showCancelConfirm = false
                            navController.popBackStack()
                        }
                    ) {
                        Text("Yes, Cancel", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showCancelConfirm = false }
                    ) {
                        Text("Keep Building", color = TextSecondary, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = BgCard,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
private fun GenerationProgressRing(progress: Float, currentStep: String) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 100f),
        label = "gen_progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(160.dp)
    ) {
        // Background track (BgCard2 with 60% opacity)
        Canvas(modifier = Modifier.size(160.dp)) {
            drawCircle(
                color = BgCard2.copy(alpha = 0.6f),
                radius = size.width / 2,
                style = Stroke(width = 8.dp.toPx())
            )
        }

        // Animated progress arc with sweep gradient and shadow/glow effect
        Canvas(modifier = Modifier.size(160.dp)) {
            val sweepAngle = animatedProgress * 360f
            
            // Glow effect
            drawArc(
                brush = Brush.sweepGradient(listOf(CyanAccent, PurplePrimary, CyanAccent)),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
                alpha = 0.3f
            )

            // Primary progress arc
            drawArc(
                brush = Brush.sweepGradient(listOf(CyanAccent, PurplePrimary, CyanAccent)),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = currentStep,
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun GenerationStepRow(
    step: String,
    isDone: Boolean,
    isCurrent: Boolean,
    timeTaken: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isDone -> {
                    var visible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { visible = true }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = visible,
                        enter = scaleIn(animationSpec = spring(dampingRatio = 0.5f)) + fadeIn()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Success),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = BgDeep,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                isCurrent -> {
                    val infiniteTransition = rememberInfiniteTransition(label = "spinning_arc")
                    val angle by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
                        label = "angle"
                    )
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawArc(
                            color = CyanAccent.copy(alpha = 0.2f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawArc(
                            color = CyanAccent,
                            startAngle = angle,
                            sweepAngle = 90f,
                            useCenter = false,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                else -> {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawCircle(
                            color = TextMuted,
                            radius = 8.dp.toPx(),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = step,
                color = when {
                    isDone -> TextMuted
                    isCurrent -> TextPrimary
                    else -> TextMuted.copy(alpha = 0.4f)
                },
                fontSize = if (isCurrent) 16.sp else 13.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                style = if (isDone) TextStyle(textDecoration = TextDecoration.LineThrough) else TextStyle.Default
            )

            if (isDone) {
                Text(
                    text = timeTaken,
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun TipCardRotator() {
    val tips = listOf(
        "Resumes with quantified achievements get 40% more callbacks.",
        "ATS scans for exact keyword matches, not synonyms.",
        "Highlight impact, not just responsibilities, using action verbs.",
        "Keep education details concise; recruiters scan it in 2 seconds.",
        "Adding projects with GitHub links increases callback rates by 25%."
    )
    var currentTipIndex by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        while (true) {
            delay(6000)
            currentTipIndex = (currentTipIndex + 1) % tips.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BgCard2)
            .drawBehind {
                drawRect(
                    color = CyanAccent,
                    topLeft = Offset(0f, 0f),
                    size = Size(3.dp.toPx(), size.height)
                )
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        AnimatedContent(
            targetState = tips[currentTipIndex],
            transitionSpec = {
                fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
            },
            label = "tip_transition"
        ) { tipText ->
            Text(
                text = tipText,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp
            )
        }
    }
}
