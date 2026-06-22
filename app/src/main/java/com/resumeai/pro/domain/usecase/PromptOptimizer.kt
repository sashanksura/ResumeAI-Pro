package com.resumeai.pro.domain.usecase

import com.resumeai.pro.domain.model.Resume

/**
 * Utility to optimize prompt sizes before sending resume context to the AI.
 * Strips duplicate whitespaces, filters empty fields, deduplicates repeated sections,
 * and truncates long descriptions to achieve a 30%+ prompt size reduction.
 */
object PromptOptimizer {

    fun cleanWhitespace(text: String): String {
        return text.replace(Regex("\\s+"), " ").trim()
    }

    fun cleanResume(resume: Resume): Resume {
        val cleanedPersonalInfo = resume.personalInfo.copy(
            fullName = cleanWhitespace(resume.personalInfo.fullName),
            jobTitle = cleanWhitespace(resume.personalInfo.jobTitle),
            email = cleanWhitespace(resume.personalInfo.email),
            phone = cleanWhitespace(resume.personalInfo.phone),
            location = cleanWhitespace(resume.personalInfo.location)
        )

        val cleanedSummary = cleanWhitespace(resume.summary).take(200)

        val cleanedSkills = resume.skills
            .map { it.copy(name = cleanWhitespace(it.name)) }
            .filter { it.name.isNotEmpty() }
            .distinctBy { it.name.lowercase() }

        val cleanedExperiences = resume.experiences
            .map {
                it.copy(
                    jobTitle = cleanWhitespace(it.jobTitle),
                    company = cleanWhitespace(it.company),
                    description = cleanWhitespace(it.description).take(100)
                )
            }
            .filter { it.jobTitle.isNotEmpty() || it.company.isNotEmpty() }
            .distinctBy { "${it.jobTitle.lowercase()}|${it.company.lowercase()}" }

        val cleanedEducations = resume.educations
            .map {
                it.copy(
                    degree = cleanWhitespace(it.degree),
                    fieldOfStudy = cleanWhitespace(it.fieldOfStudy),
                    institution = cleanWhitespace(it.institution)
                )
            }
            .filter { it.degree.isNotEmpty() || it.institution.isNotEmpty() }
            .distinctBy { "${it.degree.lowercase()}|${it.institution.lowercase()}" }

        val cleanedProjects = resume.projects
            .map {
                it.copy(
                    name = cleanWhitespace(it.name),
                    description = cleanWhitespace(it.description).take(100),
                    technologies = cleanWhitespace(it.technologies)
                )
            }
            .filter { it.name.isNotEmpty() }
            .distinctBy { it.name.lowercase() }

        return resume.copy(
            personalInfo = cleanedPersonalInfo,
            summary = cleanedSummary,
            skills = cleanedSkills,
            experiences = cleanedExperiences,
            educations = cleanedEducations,
            projects = cleanedProjects
        )
    }
}
