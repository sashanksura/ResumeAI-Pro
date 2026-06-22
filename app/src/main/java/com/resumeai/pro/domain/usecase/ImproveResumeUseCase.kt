package com.resumeai.pro.domain.usecase

import com.google.gson.Gson
import com.resumeai.pro.data.api.AIService
import com.resumeai.pro.domain.model.Resume
import javax.inject.Inject

class ImproveResumeUseCase @Inject constructor(
    private val aiService: AIService
) {
    suspend operator fun invoke(resume: Resume): Result<String> {
        val optimizedResume = PromptOptimizer.cleanResume(resume)

        val context = buildString {
            append("Name: ${optimizedResume.personalInfo.fullName}\n")
            append("Title: ${optimizedResume.personalInfo.jobTitle}\n")
            append("Summary: ${optimizedResume.summary}\n")
            append("Skills: ${optimizedResume.skills.joinToString(", ") { it.name }}\n")
            append("Experience:\n")
            optimizedResume.experiences.forEach { append("• ${it.jobTitle} at ${it.company}: ${it.description}\n") }
            append("Education:\n")
            optimizedResume.educations.forEach { append("• ${it.degree} in ${it.fieldOfStudy} from ${it.institution}\n") }
        }

        val userPrompt = """
            Review this resume and provide actionable improvement feedback.
            
            Resume:
            $context
            
            Provide a JSON response with exactly this structure:
            {
              "summary": "a brief suggested professional summary improvement",
              "skillsToAdd": ["suggested skill 1", "suggested skill 2"],
              "experienceImprovements": ["improvement suggestion for experience 1", "improvement suggestion for experience 2"],
              "projectImprovements": ["improvement suggestion for project 1", "improvement suggestion for project 2"]
            }
            Return ONLY the JSON. No markdown blocks, no other text.
        """.trimIndent()

        val result = aiService.generateWithSystem(
            systemPrompt = PromptTemplates.SYSTEM_PROMPT,
            userPrompt = userPrompt,
            requestId = "improve_resume",
            maxTokens = 512,
            temperature = 0.4f
        )
        
        return result.mapCatching { json ->
            val cleanJson = json.replace("```json", "").replace("```", "").trim()
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
            val map: Map<String, Any> = Gson().fromJson(cleanJson, type)
            
            val summary = map["summary"] as? String ?: ""
            val skillsToAdd = (map["skillsToAdd"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val experienceImprovements = (map["experienceImprovements"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val projectImprovements = (map["projectImprovements"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            
            buildString {
                if (summary.isNotEmpty()) {
                    append("Suggested Summary:\n$summary\n\n")
                }
                if (skillsToAdd.isNotEmpty()) {
                    append("Skills to Add:\n")
                    skillsToAdd.forEach { append("• $it\n") }
                    append("\n")
                }
                if (experienceImprovements.isNotEmpty()) {
                    append("Experience Improvements:\n")
                    experienceImprovements.forEach { append("• $it\n") }
                    append("\n")
                }
                if (projectImprovements.isNotEmpty()) {
                    append("Project Improvements:\n")
                    projectImprovements.forEach { append("• $it\n") }
                }
            }
        }
    }
}

