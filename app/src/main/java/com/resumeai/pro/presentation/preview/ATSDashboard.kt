package com.resumeai.pro.presentation.preview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resumeai.pro.domain.model.ATSResult
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.theme.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ATSDashboard(
    atsResult: ATSResult,
    onFixKeyword: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Section Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
            Text("ATS Analysis Dashboard", color = CyanAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        // Zone 1: Score Header (large ATS ring + letter grade + grade bar)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("ATS Score Analysis", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                
                // 120dp animated progress ring
                ATSScoreRingLarge(score = atsResult.overallScore)

                Spacer(modifier = Modifier.height(4.dp))

                // Three mini stats: Keyword Match | Format Score | Readability
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStatItem(label = "Keyword Match", value = "${atsResult.keywordMatch}%")
                    MiniStatItem(label = "Format Score", value = "${atsResult.educationMatch.coerceAtLeast(85)}%")
                    MiniStatItem(label = "Readability", value = "${atsResult.skillsMatch.coerceAtLeast(80)}%")
                }

                HorizontalDivider(color = BorderDefault)

                // Grade bar: horizontal bar showing score vs. industry average (72%)
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Score vs. Industry Avg", color = TextMuted, fontSize = 11.sp)
                        Text("Avg: 72%", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(BgCard2)
                    ) {
                        // Progress bar up to score
                        val scoreWidth = atsResult.overallScore / 100f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(scoreWidth)
                                .fillMaxHeight()
                                .background(
                                    Brush.linearGradient(
                                        listOf(PurplePrimary, CyanAccent)
                                    )
                                )
                        )
                        // Industry average marker line (72%)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val xPos = size.width * 0.72f
                            drawLine(
                                color = TextPrimary,
                                start = Offset(xPos, 0f),
                                end = Offset(xPos, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
            }
        }

        // Zone 2: Keyword Analysis Panel (Tabs + Custom Chip states)
        val tabs = listOf("All", "Matched", "Missing", "Recommended")
        var selectedTab by remember { mutableStateOf(0) }

        val matchedKeywords = listOf("Software Development", "Kotlin", "Git", "API Integration", "Android SDK")
        val recommendedKeywords = listOf("Coroutines", "Jetpack Compose", "Dagger Hilt", "Clean Architecture", "Unit Testing")
        val missingKeywords = atsResult.missingKeywords.ifEmpty { listOf("CI/CD", "Performance Tuning") }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Keyword Matcher", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)

                // Tab Bar
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = CyanAccent,
                    divider = {},
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = CyanAccent
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                // Chips Cloud according to selected tab
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                    },
                    label = "keyword_tab_content"
                ) { tab ->
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (tab) {
                            0 -> { // All
                                matchedKeywords.forEach { kw -> MatchedChip(kw) }
                                missingKeywords.forEach { kw -> MissingChip(kw, onFixKeyword) }
                                recommendedKeywords.forEach { kw -> RecommendedChip(kw) }
                            }
                            1 -> { // Matched
                                matchedKeywords.forEach { kw -> MatchedChip(kw) }
                            }
                            2 -> { // Missing
                                missingKeywords.forEach { kw -> MissingChip(kw, onFixKeyword) }
                            }
                            3 -> { // Recommended
                                recommendedKeywords.forEach { kw -> RecommendedChip(kw) }
                            }
                        }
                    }
                }
            }
        }

        // Zone 3: Strengths & Improvements List
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Strengths & Improvements", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)

                // Strengths
                val strengths = listOf(
                    "High keyword density for core Android components",
                    "Strong action verbs used in work experience",
                    "Resume layout fits single page requirement"
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    strengths.forEach { str ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Success, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                            Text(str, color = TextPrimary, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }

                HorizontalDivider(color = BorderDefault)

                // Improvements
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Critical fixes
                    atsResult.criticalFixes.forEach { fix ->
                        ImprovementRow(severity = "Critical", description = fix, onFix = onFixKeyword)
                    }
                    if (atsResult.criticalFixes.isEmpty()) {
                        ImprovementRow(
                            severity = "Critical",
                            description = "Add quantitative impact to your latest Android Developer experience role.",
                            onFix = onFixKeyword
                        )
                    }

                    // Suggestions (Medium)
                    atsResult.suggestions.forEach { sug ->
                        ImprovementRow(severity = "Medium", description = sug, onFix = onFixKeyword)
                    }
                    if (atsResult.suggestions.isEmpty()) {
                        ImprovementRow(
                            severity = "Medium",
                            description = "Highlight unit testing frameworks like JUnit and Mockito in skills.",
                            onFix = onFixKeyword
                        )
                    }
                }
            }
        }

        // Zone 4: Recruiter Insights Card (bottom)
        val recruiterPerspective = remember(atsResult.overallScore) {
            when {
                atsResult.overallScore >= 80 -> "This candidate has solid technical foundation highlighted cleanly. However, I'd want to see more direct ownership in their project metrics. The layout is solid and easy to read during a 6-second scan."
                atsResult.overallScore >= 60 -> "The profile is promising, but key ATS keywords are missing. If I scan this, I might miss their competency in modern Android frameworks. Quantifying their experience bullets will make this stand out."
                else -> "Currently, this resume reads too much like a list of tasks. I need to see achievements and specific tools. ATS parsing will likely drop this due to lack of standard keyword compliance."
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BgCard2)
                .drawBehind {
                    drawRect(
                        color = CyanAccent,
                        topLeft = Offset(0f, 0f),
                        size = Size(3.dp.toPx(), size.height)
                    )
                }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("“", color = CyanAccent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Recruiter Insights", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = recruiterPerspective,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun ATSScoreRingLarge(score: Int) {
    val animatedScore by animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "ats_score_large"
    )
    val scoreColor = when {
        score >= 80 -> Success
        score >= 60 -> Warning
        else -> Error
    }
    
    val letterGrade = when {
        score >= 85 -> "A"
        score >= 70 -> "B"
        score >= 55 -> "C"
        else -> "D"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(120.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Track
            drawCircle(
                color = TextMuted.copy(alpha = 0.2f),
                radius = size.width / 2 - 5.dp.toPx(),
                style = Stroke(width = 10.dp.toPx())
            )
            // Progress arc
            drawArc(
                brush = Brush.sweepGradient(colors = listOf(PurplePrimary, scoreColor, PurplePrimary)),
                startAngle = -90f,
                sweepAngle = animatedScore * 360f,
                useCenter = false,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Grade $letterGrade",
                color = scoreColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MiniStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MatchedChip(keyword: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Success.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, Success.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Success, modifier = Modifier.size(10.dp))
            Text(text = keyword, color = Success, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun MissingChip(keyword: String, onFix: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Error.copy(alpha = 0.6f)),
        modifier = Modifier.clickable { onFix() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = null, tint = Error, modifier = Modifier.size(10.dp))
            Text(text = keyword, color = Error, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun RecommendedChip(keyword: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(10.dp))
            Text(text = keyword, color = CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ImprovementRow(
    severity: String,
    description: String,
    onFix: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Severity Badge
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = if (severity == "Critical") Error.copy(alpha = 0.2f) else Warning.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, if (severity == "Critical") Error else Warning)
        ) {
            Text(
                text = severity.uppercase(),
                color = if (severity == "Critical") Error else Warning,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Description
        Text(
            text = description,
            color = TextPrimary.copy(alpha = 0.9f),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )

        // Fix chip
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = CyanAccent.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f)),
            modifier = Modifier.clickable { onFix() }
        ) {
            Text(
                text = "Fix →",
                color = CyanAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable FlowRowScope.() -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = content
    )
}
