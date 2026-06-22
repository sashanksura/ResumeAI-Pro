package com.resumeai.pro.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resumeai.pro.domain.model.Resume
import com.resumeai.pro.domain.repository.ResumeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ResumeRepository
) : ViewModel() {
    val recentResumes: StateFlow<List<Resume>> = repository.getAllResumes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            try {
                Log.d("HomeViewModel", "Refreshing resumes from cloud...")
                repository.refreshFromCloud()
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to refresh resumes from cloud: ${e.message}", e)
            }
        }
    }

    fun startNewResume(onNavigate: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteDraft()
            } catch (e: Exception) {}
            onNavigate()
        }
    }

    fun loadDraftResume(resume: Resume, onNavigate: () -> Unit) {
        viewModelScope.launch {
            try {
                val gson = Gson()
                val draft = com.resumeai.pro.data.local.DraftEntity(
                    name = resume.personalInfo.fullName.ifEmpty { "Draft" },
                    templateId = resume.templateId,
                    personalInfoJson = gson.toJson(resume.personalInfo),
                    experiencesJson = gson.toJson(resume.experiences),
                    educationsJson = gson.toJson(resume.educations),
                    skillsJson = gson.toJson(resume.skills),
                    suggestedSkillsJson = gson.toJson(emptyList<String>()),
                    projectsJson = gson.toJson(resume.projects),
                    summary = resume.summary,
                    jobDescription = resume.jobDescription,
                    jobDescriptionUrl = resume.jobDescriptionUrl,
                    selectedTone = "Professional",
                    currentStep = 0,
                    accentColor = resume.accentColor,
                    lastModifiedAt = System.currentTimeMillis(),
                    resumeId = resume.id
                )
                repository.saveDraft(draft)
            } catch (e: Exception) {}
            onNavigate()
        }
    }
}
