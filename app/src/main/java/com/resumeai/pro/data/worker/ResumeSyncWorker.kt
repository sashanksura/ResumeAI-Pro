package com.resumeai.pro.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.resumeai.pro.domain.repository.ResumeRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ResumeSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val resumeRepository: ResumeRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val resumeId = inputData.getString("resume_id") ?: return Result.failure()
        return try {
            val impl = resumeRepository as? com.resumeai.pro.data.repository.ResumeRepositoryImpl
            if (impl != null) {
                impl.syncToCloud(resumeId)
                Result.success()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
