package com.resumeai.pro.domain.usecase

/**
 * Centralized object containing all AI prompt templates.
 * Extremely concise to reduce latency and token usage.
 * Strict rules to prevent conversational output and markdown formatting.
 */
object PromptTemplates {

    const val SYSTEM_PROMPT = """You are a strict text processor. Output EXACTLY the requested resume content and nothing else. NO explanations, NO conversational text, NO markdown formatting, NO headers. NEVER fabricate facts or metrics.
    
    CRITICAL ANTI-FABRICATION RULES:
    - Never invent specific numbers, percentages, metrics, dates, or quantities that were not present in the user's original input.
    - Rephrasing or reformatting a number the user already provided is fine; introducing a new number that wasn't there is not.
    - If a bullet would read more impressively with a metric but none was given, improve clarity and impact through wording alone — do not insert a placeholder or invented statistic.
    - An honest, well-written bullet without a number is always preferable to a fabricated one."""

    const val STAR_SYSTEM_PROMPT = """You are a strict text processor. Rewrite into STAR-method bullets. Output ONLY the bullets. NO explanations, NO markdown, NO labels, NO conversational text."""

    fun suggestSkillsPrompt(
        jobTitle: String,
        existingSkills: List<String>,
        experiences: String,
        jobDescription: String
    ): String {
        return """Suggest 10 ATS-friendly skills.
Title: $jobTitle
Current: ${existingSkills.joinToString(", ").ifEmpty { "None" }}
Exp: $experiences
JD: ${jobDescription.take(800)}
RULES: Return ONLY a comma-separated list. NO explanations."""
    }

    fun rewriteExperiencePrompt(
        jobTitle: String,
        company: String,
        description: String,
        jobDescription: String
    ): String {
        return """
            You are a professional resume writer.
            Role being applied for: $jobTitle at $company
            ${if (jobDescription.isNotBlank()) "Target Job Description context: ${jobDescription.take(800)}" else ""}
            Rewrite this work experience description into high-impact STAR-method bullets. Never invent or fabricate new numbers, percentages, metrics, dates, or quantities.
            Keep it under 4 bullet points. Be concise.

            Description to rewrite:
            $description

            Respond with ONLY the rewritten bullet points starting with '•'. No preamble.
        """.trimIndent()
    }

    fun enhanceBulletPointsPrompt(
        jobTitle: String,
        company: String,
        description: String,
        jobDescription: String
    ): String {
        return """
            You are a professional resume writer.
            Role being applied for: $jobTitle at $company
            ${if (jobDescription.isNotBlank()) "Target Job Description context: ${jobDescription.take(800)}" else ""}
            Enhance ONLY this work experience description using strong action verbs. Incorporate metrics ONLY if they are already present in the original description; never invent or fabricate new numbers, percentages, dates, or quantities.
            Keep it under 4 bullet points. Be concise.

            Description to enhance:
            $description

            Respond with ONLY the enhanced bullet points starting with '•'. No preamble.
        """.trimIndent()
    }

    fun generateSummaryPrompt(
        name: String,
        jobTitle: String,
        years: String,
        skills: String,
        achievement: String,
        tone: String,
        jobDescription: String
    ): String {
        return """Write a professional summary (60-80 words).
Name: $name
Title: $jobTitle
Years: $years
Skills: $skills
Context: $achievement
Tone: $tone
${if (jobDescription.isNotBlank()) "JD: ${jobDescription.take(800)}" else ""}
RULES: Focus on facts. Return ONLY the summary text."""
    }

    fun improveProjectsPrompt(
        projectName: String,
        description: String,
        technologies: String
    ): String {
        return """Improve project description.
Project: $projectName
Tech: $technologies
Original: $description
RULES: Do not invent metrics. Return ONLY 3-4 bullets starting with '•'."""
    }
}
