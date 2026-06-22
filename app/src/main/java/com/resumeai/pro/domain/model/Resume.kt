package com.resumeai.pro.domain.model

data class Resume(
    // App-managed metadata fields — given safe defaults so Gson deserialization can never
    // produce null in a non-nullable field (Gson does not respect Kotlin nullability).
    val id: String = "",
    val name: String = "",
    val templateId: String = "ats_modern",
    val personalInfo: PersonalInfo = PersonalInfo(),
    val experiences: List<Experience> = emptyList(),
    val educations: List<Education> = emptyList(),
    val skills: List<Skill> = emptyList(),
    val projects: List<Project> = emptyList(),
    val summary: String = "",
    val jobDescription: String = "",
    val jobDescriptionUrl: String = "",
    val accentColor: String = "#2563EB",
    val fontPair: String = "Default",
    val completionPercent: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val userId: String = "",
    val status: String = "draft",
    val syncStatus: String = "synced"
)
