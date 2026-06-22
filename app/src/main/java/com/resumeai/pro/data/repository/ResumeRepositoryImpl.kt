package com.resumeai.pro.data.repository

import android.content.Context
import android.util.Log
import androidx.work.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.gson.Gson
import com.resumeai.pro.data.local.ResumeDao
import com.resumeai.pro.data.local.ResumeEntity
import com.resumeai.pro.data.local.TokenManager
import com.resumeai.pro.data.mapper.ResumeMapper
import com.resumeai.pro.data.worker.ResumeSyncWorker
import com.resumeai.pro.domain.model.ATSResult
import com.resumeai.pro.domain.model.Resume
import com.resumeai.pro.domain.repository.ResumeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ResumeRepositoryImpl @Inject constructor(
    private val dao: ResumeDao,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val workManager: WorkManager,
    private val context: Context
) : ResumeRepository {

    private val gson = Gson()
    private val coroutineScope = CoroutineScope(Dispatchers.IO)

    override fun getAllResumes(): Flow<List<Resume>> {
        val userId = TokenManager.getUserId() ?: return emptyFlow()
        return dao.getAllResumes(userId).map { entities ->
            entities.map { ResumeMapper.toDomain(it) }
        }
    }

    override suspend fun getResumeById(id: String): Resume? {
        val entity = dao.getResumeById(id)
        return entity?.let { ResumeMapper.toDomain(it) }
    }

    override suspend fun insertResume(resume: Resume) {
        val userId = TokenManager.getUserId() ?: ""
        val initialResume = resume.copy(userId = userId, syncStatus = "pending")
        dao.insertResume(ResumeMapper.toEntity(initialResume))

        // Trigger background sync to Firestore
        enqueueSyncWork(resume.id)
    }

    override suspend fun updateResume(resume: Resume) {
        insertResume(resume)
    }

    override suspend fun deleteResume(id: String) {
        dao.deleteResume(id)
        coroutineScope.launch {
            try {
                firestore.collection("resumes").document(id).delete().await()
                firestore.collection("ats_analyses").document(id).delete().await()
            } catch (e: Exception) {
                // Silently fail remote deletion
            }
        }
    }

    override fun getResumeCount(): Flow<Int> {
        val userId = TokenManager.getUserId() ?: ""
        return dao.getResumeCount(userId)
    }

    override suspend fun saveDraft(draft: com.resumeai.pro.data.local.DraftEntity) {
        dao.insertDraft(draft)
    }

    override suspend fun getDraft(): com.resumeai.pro.data.local.DraftEntity? {
        return dao.getDraft()
    }

    override suspend fun deleteDraft() {
        dao.deleteDraft()
    }

    override suspend fun saveJobDescriptionCache(url: String, text: String, timestamp: Long) {
        dao.insertJobDescriptionCache(com.resumeai.pro.data.local.JobDescriptionCacheEntity(url, text, timestamp))
    }

    override suspend fun getJobDescriptionCache(url: String): com.resumeai.pro.data.local.JobDescriptionCacheEntity? {
        return dao.getJobDescriptionCache(url)
    }

    override suspend fun deleteJobDescriptionCache(url: String) {
        dao.deleteJobDescriptionCache(url)
    }

    override suspend fun clearLocalCache() {
        dao.clearAllResumes()
    }

    // --- Sync Operations ---

    suspend fun syncToCloud(resumeId: String) {
        try {
            val entity = dao.getResumeById(resumeId) ?: return
            val resume = ResumeMapper.toDomain(entity)
            syncResumeToCloud(resume)
        } catch (e: Exception) {
            dao.updateSyncStatus(resumeId, "failed")
            throw e
        }
    }

    override suspend fun syncResumeToCloud(resume: Resume) {
        val token = TokenManager.getToken()
        val TAG = "FirebaseSync"

        if (token.isNullOrBlank()) {
            Log.e(TAG, "SYNC FAILED — auth token is null or blank. User may not be logged in.")
            dao.updateSyncStatus(resume.id, "failed")
            return
        }
        Log.d(TAG, "SYNC START — resumeId=${resume.id}, userId=${TokenManager.getUserId()}")

        try {
            val userId = TokenManager.getUserId() ?: return

            // Storage upload skipped — local URI is used directly (Firebase Storage not enabled)
            val finalResume = resume

            // 3. Convert Resume to Map via Gson (handles all nested structures seamlessly)
            val jsonStr = gson.toJson(finalResume)
            val mapType = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
            val resumeMap = gson.fromJson<Map<String, Any>>(jsonStr, mapType).toMutableMap()
            
            // Add metadata fields explicitly
            resumeMap["userId"] = userId
            resumeMap["ownerUid"] = userId
            resumeMap["status"] = finalResume.status
            resumeMap["jobTitle"] = finalResume.personalInfo.jobTitle ?: ""
            resumeMap["extraNotes"] = ""
            
            // Store structured inputs and outputs for complete schema coverage
            val contentMap = resumeMap.filterKeys { it != "id" && it != "userId" && it != "syncStatus" }
            resumeMap["baseContent"] = contentMap
            resumeMap["generatedOutput"] = contentMap

            // 4. Save to Firestore under /resumes/{resumeId}
            firestore.collection("resumes")
                .document(finalResume.id)
                .set(resumeMap)
                .await()

            // 5. Update local Room entity to set syncStatus as "synced"
            dao.insertResume(ResumeMapper.toEntity(finalResume.copy(syncStatus = "synced")))
            Log.d(TAG, "SYNC COMPLETE — resumeId=${finalResume.id}")

        } catch (e: Exception) {
            Log.e(TAG, "SYNC EXCEPTION — ${e.message}", e)
            dao.updateSyncStatus(resume.id, "failed")
        }
    }

    override suspend fun refreshFromCloud() {
        val userId = TokenManager.getUserId()
        Log.d("FirebaseSync", "refreshFromCloud: Starting refresh query for userId=$userId")
        if (userId == null) {
            Log.w("FirebaseSync", "refreshFromCloud: Cancelled refresh because userId is null")
            return
        }
        try {
            Log.d("FirebaseSync", "refreshFromCloud: Querying Firestore collection 'resumes' where ownerUid = $userId")
            val snapshot = firestore.collection("resumes")
                .whereEqualTo("ownerUid", userId)
                .get()
                .await()
            Log.d("FirebaseSync", "refreshFromCloud: Query successful, fetched ${snapshot.documents.size} documents")

            for (doc in snapshot.documents) {
                val data = doc.data ?: continue
                try {
                    val docId = doc.id
                    val ownerUid = doc.getString("ownerUid") ?: doc.getString("userId") ?: userId
                    val status = doc.getString("status") ?: "draft"

                    // Parse via a temp ResumeEntity so ResumeMapper's defensive fallback handles
                    // any missing/null fields — avoids NPE from gson.fromJson<Resume>().copy().
                    val json = gson.toJson(data)
                    val tempEntity = com.resumeai.pro.data.local.ResumeEntity(
                        id          = docId,
                        userId      = ownerUid,
                        title       = data["name"]?.toString() ?: (data["personalInfo"] as? Map<*, *>)?.get("fullName")?.toString() ?: "Resume",
                        targetRole  = (data["personalInfo"] as? Map<*, *>)?.get("jobTitle")?.toString() ?: "",
                        atsScore    = (data["completionPercent"] as? Number)?.toInt() ?: 0,
                        status      = status,
                        updatedAt   = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        syncStatus  = "synced",
                        dataJson    = json
                    )
                    // toDomain has a try/catch with a fully safe fallback, so it never throws
                    val resume = ResumeMapper.toDomain(tempEntity)
                    dao.insertResume(ResumeMapper.toEntity(resume))
                } catch (e: Exception) {
                    Log.e("FirebaseSync", "Failed to parse resume from cloud document: ${doc.id}", e)
                }
            }
        } catch (e: Exception) {
            Log.e("FirebaseSync", "refreshFromCloud: Failed to refresh from cloud. Exception: ${e.message}", e)
        }
    }

    private fun enqueueSyncWork(resumeId: String) {
        val request = OneTimeWorkRequestBuilder<ResumeSyncWorker>()
            .setInputData(workDataOf("resume_id" to resumeId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(
            "sync_$resumeId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override suspend fun uploadProfilePhoto(photoUriStr: String, resumeId: String): String {
        // Firebase Storage not enabled — photos are kept on-device only
        return photoUriStr
    }

    override suspend fun uploadResumeFile(fileUriStr: String, fileName: String): String {
        // Firebase Storage not enabled — files are kept on-device only
        return fileUriStr
    }

    override suspend fun cacheAtsAnalysis(resumeId: String, result: ATSResult, formattedText: String) {
        val userId = TokenManager.getUserId() ?: return
        coroutineScope.launch {
            try {
                val data = mapOf(
                    "resumeId" to resumeId,
                    "ownerUid" to userId,
                    "score" to result.overallScore,
                    "matchedKeywords" to (result.keywordMatch.let { listOf("Match Level: $it") } ?: emptyList()),
                    "missingKeywords" to result.missingKeywords,
                    "strengths" to result.suggestions,
                    "improvements" to mapOf(
                        "criticalFixes" to result.criticalFixes,
                        "formattedText" to formattedText
                    ),
                    "createdAt" to System.currentTimeMillis()
                )
                firestore.collection("ats_analyses")
                    .document(resumeId)
                    .set(data)
                    .await()
            } catch (e: Exception) {
                Log.e("FirebaseSync", "Failed to cache ATS analysis: ${e.message}", e)
            }
        }
    }

    override suspend fun getCachedAtsAnalysis(resumeId: String): Pair<ATSResult, String>? {
        return try {
            val doc = firestore.collection("ats_analyses")
                .document(resumeId)
                .get()
                .await()
            if (!doc.exists()) return null

            val score = doc.getLong("score")?.toInt() ?: 0
            val matchedKeywords = doc.get("matchedKeywords") as? List<String> ?: emptyList()
            val missingKeywords = doc.get("missingKeywords") as? List<String> ?: emptyList()
            val strengths = doc.get("strengths") as? List<String> ?: emptyList()

            val improvements = doc.get("improvements") as? Map<String, Any>
            val criticalFixes = (improvements?.get("criticalFixes") as? List<*>)?.map { it.toString() } ?: emptyList()
            val formattedText = improvements?.get("formattedText")?.toString() ?: ""

            val result = ATSResult(
                overallScore = score,
                skillsMatch = score,
                keywordMatch = score,
                experienceMatch = score,
                educationMatch = score,
                missingSkills = emptyList(),
                missingKeywords = missingKeywords,
                suggestions = strengths,
                criticalFixes = criticalFixes
            )
            Pair(result, formattedText)
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Failed to fetch cached ATS analysis: ${e.message}", e)
            null
        }
    }

    override fun subscribeToRealtimeUpdates(userId: String): Flow<ResumeEntity> = callbackFlow {
        val listener = firestore.collection("resumes")
            .whereEqualTo("ownerUid", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    for (change in snapshot.documentChanges) {
                        val doc = change.document
                        try {
                            val data = doc.data
                            val json = gson.toJson(data)
                            // Use ResumeEntity + ResumeMapper so its defensive fallback handles
                            // any missing/null fields from Firestore without crashing.
                            val tempEntity = com.resumeai.pro.data.local.ResumeEntity(
                                id          = doc.id,
                                userId      = data["userId"]?.toString() ?: userId,
                                title       = data["name"]?.toString() ?: (data["personalInfo"] as? Map<*, *>)?.get("fullName")?.toString() ?: "Resume",
                                targetRole  = (data["personalInfo"] as? Map<*, *>)?.get("jobTitle")?.toString() ?: "",
                                atsScore    = (data["completionPercent"] as? Number)?.toInt() ?: 0,
                                status      = data["status"]?.toString() ?: "draft",
                                updatedAt   = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                                syncStatus  = "synced",
                                dataJson    = json
                            )
                            val resume = ResumeMapper.toDomain(tempEntity)
                            val entity = ResumeMapper.toEntity(resume)
                            trySend(entity)
                        } catch (e: Exception) {
                            Log.e("FirebaseSync", "Error parsing real-time resume change: ${e.message}", e)
                        }
                    }
                }
            }
        awaitClose {
            listener.remove()
        }
    }
}
