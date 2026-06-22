package com.resumeai.pro.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resumes WHERE userId = :userId ORDER BY updatedAt DESC")
    fun getAllResumes(userId: String): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resumes WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeResumes(userId: String): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resumes WHERE id = :id LIMIT 1")
    suspend fun getResumeById(id: String): ResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResume(resume: ResumeEntity)

    @Update
    suspend fun updateResume(resume: ResumeEntity)

    @Query("UPDATE resumes SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("DELETE FROM resumes WHERE id = :id")
    suspend fun deleteResume(id: String)

    @Query("SELECT COUNT(*) FROM resumes WHERE userId = :userId")
    fun getResumeCount(userId: String): Flow<Int>

    @Query("DELETE FROM resumes")
    suspend fun clearAllResumes()

    // --- Draft Operations ---

    @Query("SELECT * FROM drafts WHERE id = 'current_draft' LIMIT 1")
    suspend fun getDraft(): DraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: DraftEntity)

    @Query("DELETE FROM drafts WHERE id = 'current_draft'")
    suspend fun deleteDraft()

    // --- Job Description Cache Operations ---

    @Query("SELECT * FROM job_description_cache WHERE url = :url LIMIT 1")
    suspend fun getJobDescriptionCache(url: String): JobDescriptionCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJobDescriptionCache(cache: JobDescriptionCacheEntity)

    @Query("DELETE FROM job_description_cache WHERE url = :url")
    suspend fun deleteJobDescriptionCache(url: String)
}
