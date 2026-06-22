package com.resumeai.pro.domain.repository

import com.resumeai.pro.domain.model.Resume
import kotlinx.coroutines.flow.Flow

interface ResumeRepository {
    fun getAllResumes(): Flow<List<Resume>>
    suspend fun getResumeById(id: String): Resume?
    suspend fun insertResume(resume: Resume)
    suspend fun updateResume(resume: Resume)
    suspend fun deleteResume(id: String)
    fun getResumeCount(): Flow<Int>

    suspend fun saveDraft(draft: com.resumeai.pro.data.local.DraftEntity)
    suspend fun getDraft(): com.resumeai.pro.data.local.DraftEntity?
    suspend fun deleteDraft()

    // --- Job Description Cache Operations ---
    suspend fun saveJobDescriptionCache(url: String, text: String, timestamp: Long)
    suspend fun getJobDescriptionCache(url: String): com.resumeai.pro.data.local.JobDescriptionCacheEntity?
    suspend fun deleteJobDescriptionCache(url: String)

    // --- Remote Sync Operations ---
    suspend fun refreshFromCloud()
    suspend fun clearLocalCache()
    suspend fun syncResumeToCloud(resume: Resume)

    // --- Media & Analysis ---
    suspend fun uploadProfilePhoto(photoUriStr: String, resumeId: String): String
    suspend fun uploadResumeFile(fileUriStr: String, fileName: String): String
    suspend fun cacheAtsAnalysis(resumeId: String, result: com.resumeai.pro.domain.model.ATSResult, formattedText: String)
    suspend fun getCachedAtsAnalysis(resumeId: String): Pair<com.resumeai.pro.domain.model.ATSResult, String>?
    fun subscribeToRealtimeUpdates(userId: String): Flow<com.resumeai.pro.data.local.ResumeEntity>
}
