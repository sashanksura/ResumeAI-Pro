package com.resumeai.pro.domain.usecase

import com.google.gson.Gson
import com.resumeai.pro.data.api.AIService
import com.resumeai.pro.domain.model.ATSResult
import com.resumeai.pro.domain.model.Resume
import javax.inject.Inject

class ATSOptimizeUseCase @Inject constructor(
    private val aiService: AIService
) {
    suspend operator fun invoke(resume: Resume, jobDescription: String = ""): Result<Pair<ATSResult, String>> {
        val optimizedResume = PromptOptimizer.cleanResume(resume)

        val context = buildString {
            append("Title: ${optimizedResume.personalInfo.jobTitle}\n")
            append("Skills: ${optimizedResume.skills.joinToString(", ") { it.name }}\n")
            append("Experience Titles:\n")
            optimizedResume.experiences.forEach { append("• ${it.jobTitle} at ${it.company}\n") }
        }

        val userPrompt = """
            Analyze this resume for ATS (Applicant Tracking System) optimization against the target job description.
            
            Resume:
            $context
            
            Target Job Description:
            ${jobDescription.take(1000).ifBlank { "General industry standards" }}
            
            Provide a JSON response with EXACTLY this structure:
            {
              "atsScore": 78,
              "missingKeywords": ["keyword1", "keyword2"],
              "matchedKeywords": ["keyword3", "keyword4"],
              "strengths": ["strength1", "strength2"],
              "improvements": ["improvement1", "improvement2"]
            }
            Return ONLY the JSON. No markdown blocks, no explanatory text.
        """.trimIndent()

        val result = aiService.generateWithSystem(
            systemPrompt = PromptTemplates.SYSTEM_PROMPT,
            userPrompt = userPrompt,
            requestId = "ats_optimize",
            maxTokens = 512,
            temperature = 0.3f
        )
        
        return result.mapCatching { json ->
            val cleanJson = json.replace("```json", "").replace("```", "").trim()
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
            val map: Map<String, Any> = Gson().fromJson(cleanJson, type)
            
            val atsScore = (map["atsScore"] as? Double)?.toInt() ?: 0
            val missingKeywords = (map["missingKeywords"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val matchedKeywords = (map["matchedKeywords"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val strengths = (map["strengths"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val improvements = (map["improvements"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            
            val keywordMatchScore = if (matchedKeywords.size + missingKeywords.size > 0) {
                (matchedKeywords.size * 100) / (matchedKeywords.size + missingKeywords.size)
            } else {
                atsScore
            }

            val atsResult = ATSResult(
                overallScore = atsScore,
                skillsMatch = atsScore,
                keywordMatch = keywordMatchScore,
                experienceMatch = atsScore,
                educationMatch = atsScore,
                missingSkills = emptyList(),
                missingKeywords = missingKeywords,
                suggestions = improvements,
                criticalFixes = improvements
            )

            val formattedText = buildString {
                append("ATS Score: $atsScore/100\n")
                append("\nMatched Keywords:\n")
                matchedKeywords.forEach { append("• $it\n") }
                append("\nMissing Keywords:\n")
                missingKeywords.forEach { append("• $it\n") }
                append("\nStrengths:\n")
                strengths.forEach { append("• $it\n") }
                append("\nImprovements:\n")
                improvements.forEach { append("• $it\n") }
            }

            Pair(atsResult, formattedText)
        }
    }

    /** Parse raw AI JSON into a structured ATSResult for dashboard display. */
    fun parseATSResult(json: String): ATSResult? {
        return try {
            val cleanJson = json.replace("```json", "").replace("```", "").trim()
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
            val map: Map<String, Any> = Gson().fromJson(cleanJson, type)
            
            val atsScore = (map["atsScore"] as? Double)?.toInt() ?: 0
            val missingKeywords = (map["missingKeywords"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val matchedKeywords = (map["matchedKeywords"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val improvements = (map["improvements"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

            // Calculate derived keyword match percentage
            val keywordMatchScore = if (matchedKeywords.size + missingKeywords.size > 0) {
                (matchedKeywords.size * 100) / (matchedKeywords.size + missingKeywords.size)
            } else {
                atsScore
            }

            ATSResult(
                overallScore = atsScore,
                skillsMatch = atsScore,
                keywordMatch = keywordMatchScore,
                experienceMatch = atsScore,
                educationMatch = atsScore,
                missingSkills = emptyList(),
                missingKeywords = missingKeywords,
                suggestions = improvements,
                criticalFixes = improvements
            )
        } catch (e: Exception) {
            null
        }
    }
}

