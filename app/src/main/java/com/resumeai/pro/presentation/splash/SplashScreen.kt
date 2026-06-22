package com.resumeai.pro.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.resumeai.pro.R
import com.resumeai.pro.presentation.navigation.Screen
import com.resumeai.pro.ui.components.ParticleBackground
import com.resumeai.pro.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(navController: NavController) {
    var navigated by remember { mutableStateOf(false) }
    val navigateToNext = {
        if (!navigated) {
            navigated = true
            val isLoggedIn = com.resumeai.pro.data.local.TokenManager.isLoggedIn()
            val targetRoute = if (isLoggedIn) Screen.Home.route else Screen.Auth.route
            navController.navigate(targetRoute) {
                popUpTo(Screen.Splash.route) { inclusive = true }
            }
        }
    }

    val particleAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.6f) }
    val glowScale = remember { Animatable(1.0f) }
    val glowAlpha = remember { Animatable(0.8f) }
    val rapAlpha = remember { Animatable(0f) }
    val appNameAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val taglineOffset = remember { Animatable(4f) }
    var activeDot by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        // 0–200ms: Background particles fade in
        particleAlpha.animateTo(1f, tween(200))

        // 200–400ms: Logo container scales 0.6 → 1.0, spring easing
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f)
        )

        // 400–550ms: CyanAccent glow ring pulses outward (scale 1 → 1.15 → 1.0), opacity 80% → 0%
        launch {
            glowScale.animateTo(1.15f, tween(150))
            glowScale.animateTo(1.0f, tween(100))
        }
        launch {
            glowAlpha.animateTo(0f, tween(250))
        }
        delay(150)

        // 550–700ms: "RAP" lettermark fades up, app name fades in 80ms later
        launch {
            rapAlpha.animateTo(1f, tween(150))
        }
        delay(80)
        launch {
            appNameAlpha.animateTo(1f, tween(150))
        }
        delay(70)

        // 700–900ms: Tagline slides up from 4dp below + fade-in
        launch {
            taglineOffset.animateTo(0f, tween(200))
        }
        launch {
            taglineAlpha.animateTo(1f, tween(200))
        }
        delay(200)

        // 900–1200ms: Loading dots animate
        launch {
            while (true) {
                activeDot = 0
                delay(250)
                activeDot = 1
                delay(250)
                activeDot = 2
                delay(250)
            }
        }
        delay(300)

        // 1200–1600ms: Entire screen delay then crossfade
        delay(400)
        navigateToNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                navigateToNext()
            },
        contentAlignment = Alignment.Center
    ) {
        // Particles background
        ParticleBackground(
            modifier = Modifier.alpha(particleAlpha.value),
            alpha = 0.4f
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(120.dp)
            ) {
                // Outer pulsing/glow ring
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(logoScale.value * glowScale.value)
                        .alpha(glowAlpha.value)
                        .border(2.dp, CyanAccent.copy(alpha = 0.5f), CircleShape)
                )

                // Logo container
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(logoScale.value)
                        .drawBehind {
                            drawCircle(
                                color = CyanAccent.copy(alpha = 0.3f),
                                radius = 80.dp.toPx() / 2 + 12.dp.toPx()
                            )
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BgDeep, Color(0xFF1A2540)),
                                start = Offset(0f, 0f),
                                end = Offset.Infinite
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.splash_logo),
                        contentDescription = "App Logo",
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // RAP Lettermark
            Text(
                text = "RAP",
                color = CyanAccent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                modifier = Modifier.alpha(rapAlpha.value)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // App Name
            Text(
                text = "ResumeAI Pro",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.alpha(appNameAlpha.value)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Tagline
            Text(
                text = "AI-Powered Career Intelligence",
                color = TextMuted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .offset(y = taglineOffset.value.dp)
                    .alpha(taglineAlpha.value)
            )
        }

        // Loading dots at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val isActive = activeDot == index
                    val width = animateDpAsState(if (isActive) 20.dp else 6.dp, label = "dot_width")
                    Box(
                        modifier = Modifier
                            .size(width = width.value, height = 3.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isActive) CyanAccent else BorderDefault)
                    )
                }
            }
        }
    }
}
