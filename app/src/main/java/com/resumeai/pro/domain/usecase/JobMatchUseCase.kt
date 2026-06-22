package com.resumeai.pro.domain.usecase

import com.google.gson.Gson
import com.resumeai.pro.data.api.AIService
import com.resumeai.pro.domain.model.Resume
import javax.inject.Inject

class JobMatchUseCase @Inject constructor(
    private val aiService: AIService
) {
    suspend operator fun invoke(resume: Resume, jobDescription: String): Result<String> {
        val optimizedResume = PromptOptimizer.cleanResume(resume)
        val context = buildString {
            append("Name: ${optimizedResume.personalInfo.fullName}\n")
            append("Title: ${optimizedResume.personalInfo.jobTitle}\n")
            append("Summary: ${optimizedResume.summary}\n")
            append("Skills: ${optimizedResume.skills.joinToString(", ") { it.name }}\n")
            append("Experience:\n")
            optimizedResume.experiences.forEach { append("• ${optimizedResume.personalInfo.jobTitle} at ${it.company}: ${it.description}\n") }
        }

        val userPrompt = """
            Analyze how well this resume matches the target job description.
            
            Resume:
            $context
            
            Target Job Description:
            ${jobDescription.take(1000)}
            
            Provide a JSON response with exactly this structure:
            {
              "matchPercentage": 75,
              "strengths": ["strength1", "strength2"],
              "weaknesses": ["weakness1", "weakness2"],
              "recommendations": ["rec1", "rec2"]
            }
            Return ONLY the JSON. No markdown blocks, no other text.
        """.trimIndent()

        val result = aiService.generateWithSystem(
            systemPrompt = PromptTemplates.SYSTEM_PROMPT,
            userPrompt = userPrompt,
            requestId = "job_match",
            maxTokens = 512,
            temperature = 0.3f
        )
        
        return result.mapCatching { json ->
            val cleanJson = json.replace("```json", "").replace("```", "").trim()
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
            val map: Map<String, Any> = Gson().fromJson(cleanJson, type)
            
            buildString {
                append("Match Score: ${map["matchPercentage"] ?: "N/A"}%\n")
                append("\nStrengths:\n")
                (map["strengths"] as? List<*>)?.forEach { append("• $it\n") }
                append("\nWeaknesses:\n")
                (map["weaknesses"] as? List<*>)?.forEach { append("• $it\n") }
                append("\nRecommendations:\n")
                (map["recommendations"] as? List<*>)?.forEach { append("• $it\n") }
            }
        }
    }
}
