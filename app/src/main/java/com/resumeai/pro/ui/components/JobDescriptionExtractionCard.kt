package com.resumeai.pro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resumeai.pro.data.api.ExtractionProgress
import androidx.compose.ui.text.style.TextAlign
import com.resumeai.pro.ui.theme.*

@Composable
fun JobDescriptionExtractionCard(
    urlInput: String,
    onUrlInputChange: (String) -> Unit,
    isExtracting: Boolean,
    cachedJd: Pair<Long, String>?,
    extractionProgress: ExtractionProgress?,
    extractionError: String?,
    isSuccess: Boolean,
    showFailureBanner: Boolean,
    showPartialBanner: Boolean,
    onExtractClick: (bypassCache: Boolean) -> Unit,
    onCancelClick: () -> Unit,
    onCancelAiClick: () -> Unit
) {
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
                        imageVector = Icons.Default.Link,
                        contentDescription = "Link Icon",
                        tint = CyberCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Paste Job Link",
                        color = StarWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = onUrlInputChange,
                    label = { Text("Job Board URL") },
                    modifier = Modifier.fillMaxWidth().alpha(if (isExtracting) 0.6f else 1f),
                    colors = textFieldColors,
                    shape = fieldShape,
                    singleLine = true,
                    enabled = !isExtracting
                )

                // Caching Chip State
                if (cachedJd != null && !isExtracting) {
                    val timestamp = cachedJd.first
                    val diffMs = System.currentTimeMillis() - timestamp
                    val diffMins = diffMs / (60 * 1000)
                    val diffHours = diffMins / 60
                    val timeAgoText = when {
                        diffHours > 0 -> "${diffHours}h ago"
                        else -> "${diffMins}m ago"
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Warning.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Warning),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cached · $timeAgoText",
                                    color = Warning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            IconButton(
                                onClick = { onExtractClick(true) },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh",
                                    tint = Warning,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onExtractClick(false) },
                    enabled = urlInput.isNotBlank() && !isExtracting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF22283E),
                        contentColor = StarWhite,
                        disabledContainerColor = MoonGray.copy(alpha = 0.2f),
                        disabledContentColor = StarWhite.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, MoonGray.copy(alpha = 0.2f))
                ) {
                    if (isExtracting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Reading page...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = "Extract Icon",
                            tint = Color.Yellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Extract from URL", fontWeight = FontWeight.Bold)
                    }
                }

                if (isExtracting) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Usually takes 5–15 seconds",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Cancel",
                            color = StarWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clickable { onCancelClick() }
                                .padding(vertical = 4.dp)
                        )
                    }
                }

                // Status messages inside extraction card
                if (!isExtracting) {
                    if (extractionProgress != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Extracting: ${extractionProgress.message}",
                                color = CyberCyan,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(onClick = onCancelAiClick) {
                                Text("Cancel", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (extractionError != null) {
                        Text(
                            text = extractionError,
                            color = ErrorRed,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else if (isSuccess) {
                        Text(
                            text = "Job description extracted successfully!",
                            color = SuccessGreen,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Divider: "— or —"
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = MoonGray.copy(alpha = 0.2f)
            )
            Text(
                text = "— or —",
                color = MoonGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
                textAlign = TextAlign.Center
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = MoonGray.copy(alpha = 0.2f)
            )
        }

        if (showFailureBanner) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(vertical = 4.dp),
                color = Warning.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, Warning),
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }

        if (showPartialBanner) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(vertical = 4.dp),
                color = Warning.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, Warning),
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "We could only partially extract this posting — please review and add any missing details below.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}
