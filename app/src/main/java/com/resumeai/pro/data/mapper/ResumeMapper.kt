package com.resumeai.pro.data.mapper

import com.google.gson.Gson
import com.resumeai.pro.data.local.ResumeEntity
import com.resumeai.pro.domain.model.*

object ResumeMapper {
    private val gson = Gson()

    fun toEntity(resume: Resume): ResumeEntity {
        return ResumeEntity(
            id = resume.id,
            userId = resume.userId,
            title = resume.name,
            targetRole = resume.personalInfo.jobTitle,
            atsScore = resume.completionPercent,
            status = resume.status,
            updatedAt = resume.updatedAt,
            syncStatus = resume.syncStatus,
            dataJson = gson.toJson(resume)
        )
    }

    fun toDomain(entity: ResumeEntity): Resume {
        return try {
            val resume = gson.fromJson(entity.dataJson, Resume::class.java)
            resume.copy(
                id = entity.id,
                userId = entity.userId,
                name = entity.title,
                status = entity.status,
                updatedAt = entity.updatedAt,
                syncStatus = entity.syncStatus
            )
        } catch (e: Exception) {
            Resume(
                id = entity.id,
                name = entity.title,
                templateId = "ats_modern",
                personalInfo = PersonalInfo(jobTitle = entity.targetRole ?: ""),
                experiences = emptyList(),
                educations = emptyList(),
                skills = emptyList(),
                projects = emptyList(),
                summary = "",
                accentColor = "#2563EB",
                fontPair = "Default",
                completionPercent = entity.atsScore ?: 0,
                status = entity.status,
                createdAt = entity.updatedAt,
                updatedAt = entity.updatedAt,
                userId = entity.userId,
                syncStatus = entity.syncStatus
            )
        }
    }
}
