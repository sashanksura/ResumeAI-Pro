package com.resumeai.pro.presentation.builder.steps

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resumeai.pro.domain.model.Education
import com.resumeai.pro.presentation.builder.BuilderViewModel
import com.resumeai.pro.ui.components.GlassCard
import com.resumeai.pro.ui.components.NeonButton
import com.resumeai.pro.ui.theme.*

@Composable
fun EducationStep(viewModel: BuilderViewModel) {
    val state = viewModel.formState.collectAsState().value
    val educations = state.educations

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyberCyan,
        unfocusedBorderColor = MoonGray.copy(alpha = 0.2f),
        focusedTextColor = StarWhite,
        unfocusedTextColor = StarWhite,
        focusedContainerColor = DeepSpace, // Slightly darker nested background inside CosmicCard
        unfocusedContainerColor = DeepSpace,
        cursorColor = CyberCyan,
        focusedLabelColor = CyberCyan,
        unfocusedLabelColor = MoonGray
    )
    val fieldShape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Education",
                color = StarWhite,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add your educational background",
                color = MoonGray,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Education Cards List
        if (educations.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No educational background added yet. Tap + Add Education to start.",
                        color = MoonGray,
                        fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            educations.forEachIndexed { index, edu ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card Header with Delete (X) button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Education #${index + 1}",
                                color = CyberCyan,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { viewModel.removeEducation(index) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete",
                                    tint = ErrorRed
                                )
                            }
                        }

                        // Fields inside Card
                        OutlinedTextField(
                            value = edu.institution,
                            onValueChange = { viewModel.updateEducation(index, edu.copy(institution = it)) },
                            label = { Text("School / Institution") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = edu.degree,
                            onValueChange = { viewModel.updateEducation(index, edu.copy(degree = it)) },
                            label = { Text("Degree (e.g. Bachelor of Science)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = edu.fieldOfStudy,
                            onValueChange = { viewModel.updateEducation(index, edu.copy(fieldOfStudy = it)) },
                            label = { Text("Field of Study") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = edu.startYear,
                                onValueChange = { viewModel.updateEducation(index, edu.copy(startYear = it)) },
                                label = { Text("Start Year") },
                                modifier = Modifier.weight(1f),
                                colors = textFieldColors,
                                shape = fieldShape,
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = edu.endYear,
                                onValueChange = { viewModel.updateEducation(index, edu.copy(endYear = it)) },
                                label = { Text("End Year") },
                                modifier = Modifier.weight(1f),
                                colors = textFieldColors,
                                shape = fieldShape,
                                singleLine = true
                            )
                        }

                        OutlinedTextField(
                            value = edu.gpa,
                            onValueChange = { viewModel.updateEducation(index, edu.copy(gpa = it)) },
                            label = { Text("GPA (Optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            shape = fieldShape,
                            singleLine = true
                        )
                    }
                }
            }
        }

        // Add Education Main Action Button (Dark bg, Cyan outline and text)
        NeonButton(
            text = "+ Add Education",
            isOutlined = true,
            onClick = { viewModel.addEducation(Education()) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    }
}
