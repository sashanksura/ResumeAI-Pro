package com.resumeai.pro.presentation.tailor

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.resumeai.pro.data.api.AIService
import com.resumeai.pro.data.api.JobDescriptionExtractor
import com.resumeai.pro.data.api.ExtractionProgress
import com.resumeai.pro.data.api.ExtractionResult
import com.resumeai.pro.data.local.TokenManager
import com.resumeai.pro.data.util.DocumentTextExtractor
import com.resumeai.pro.domain.model.*
import com.resumeai.pro.domain.repository.ResumeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class TailorResumeState(
    val documentName: String = "",
    val extractedText: String = "",
    val isExtracting: Boolean = false,
    val jobDescription: String = "",
    val extraNotes: String = "",
    val isGenerating: Boolean = false,
    val generatedResumeId: String? = null,
    val error: String? = null,
    val jobDescriptionUrl: String = "",
    val isExtractingJd: Boolean = false,
    val extractionProgress: ExtractionProgress? = null,
    val showFailureBanner: Boolean = false,
    val showPartialBanner: Boolean = false,
    val cachedJd: Pair<Long, String>? = null,
    val showFailureSheet: Boolean = false,
    val extractionError: String? = null
)

@HiltViewModel
class TailorResumeViewModel @Inject constructor(
    private val repository: ResumeRepository,
    private val aiService: AIService,
    private val jobDescriptionExtractor: JobDescriptionExtractor
) : ViewModel() {

    private val _state = MutableStateFlow(TailorResumeState())
    val state: StateFlow<TailorResumeState> = _state.asStateFlow()

    private val gson = Gson()

    fun handleDocumentSelection(context: Context, uri: Uri) {
        val name = getFileName(context, uri) ?: "document.pdf"
        _state.update {
            it.copy(
                documentName = name,
                extractedText = "",
                isExtracting = true,
                error = null
            )
        }
        viewModelScope.launch {
            try {
                val text = DocumentTextExtractor.extractText(context, uri)
                if (text.isBlank()) {
                    throw Exception("Document text extraction returned empty content.")
                }
                _state.update { it.copy(extractedText = text, isExtracting = false) }
            } catch (e: Exception) {
                Log.e("TailorResumeVM", "Extraction failed: ${e.message}", e)
                _state.update {
                    it.copy(
                        isExtracting = false,
                        documentName = "",
                        error = "Failed to read document: ${e.localizedMessage ?: e.message}"
                    )
                }
            }
        }
    }

    fun updateJobDescription(value: String) = _state.update { 
        it.copy(
            jobDescription = value,
            showFailureBanner = false,
            showPartialBanner = false
        ) 
    }
    fun updateExtraNotes(value: String) = _state.update { it.copy(extraNotes = value) }
    fun clearError() = _state.update { it.copy(error = null) }

    fun generateTailoredResume() {
        val s = _state.value
        if (s.extractedText.isBlank()) {
            _state.update { it.copy(error = "Please upload your resume first.") }
            return
        }
        if (s.jobDescription.isBlank()) {
            _state.update { it.copy(error = "Please paste the job description.") }
            return
        }

        _state.update { it.copy(isGenerating = true, error = null) }

        viewModelScope.launch {
            try {
                val userPrompt = """
                    Here is the candidate's extracted resume content:
                    ${s.extractedText}
                    
                    Target Job Description:
                    ${s.jobDescription}
                    
                    Extra Notes/Updates to incorporate (optional):
                    ${s.extraNotes.ifBlank { "None" }}
                """.trimIndent()

                val systemPrompt = """
                    You are a strict, expert resume-tailoring AI. Your task is to rewrite and optimize the candidate's
                    existing resume to align perfectly with the target job description, while preserving all truthful
                    information. Output ONLY a valid JSON object starting with '{' and ending with '}'.
                    Do NOT wrap the JSON inside markdown code blocks.

                    JSON Schema:
                    {
                      "personalInfo": {
                        "fullName": "Candidate's full name",
                        "jobTitle": "Target job title tailored to the job description",
                        "email": "Candidate's email",
                        "phone": "Candidate's phone number",
                        "linkedinUrl": "LinkedIn URL if present, else empty string",
                        "githubUrl": "GitHub URL if present, else empty string",
                        "location": "City, State or location",
                        "portfolioUrl": "Portfolio URL if present, else empty string"
                      },
                      "summary": "High-impact professional summary tailored to the job (3-4 sentences, ~80 words).",
                      "experiences": [
                        {
                          "company": "Company Name",
                          "jobTitle": "Job Title",
                          "startDate": "e.g. Jan 2020",
                          "endDate": "e.g. Present",
                          "description": "3-4 bullet points using action verbs and STAR method aligned to the target role. Each bullet MUST start with '• ' separated by newline."
                        }
                      ],
                      "educations": [
                        {
                          "institution": "School/University",
                          "degree": "Degree (e.g. Bachelor of Science)",
                          "fieldOfStudy": "Field of Study",
                          "startYear": "e.g. 2016",
                          "endYear": "e.g. 2020",
                          "gpa": "GPA if provided, else empty string"
                        }
                      ],
                      "skills": [
                        {
                          "name": "Skill Name",
                          "category": "Technical or Soft or Tools",
                          "proficiency": 0.8
                        }
                      ],
                      "projects": [
                        {
                          "name": "Project Name",
                          "description": "High-impact description. Each bullet MUST start with '• ' separated by newline.",
                          "technologies": "Comma-separated technologies",
                          "link": "Link if provided, else empty string"
                        }
                      ]
                    }

                    CRITICAL RULES:
                    1. Output ONLY the raw JSON object. No markdown, no preambles.
                    2. Align bullet points, skills, and summary to the job description.
                    3. Do not fabricate experience, companies, credentials, numbers, or metrics. Never invent specific numbers or percentages that were not present in the user's original input. If a bullet reads better with a metric but none was given, improve it through wording alone.
                    4. All bullet points MUST start with '• ' and be separated by newline '\\n'.
                """.trimIndent()

                val result = aiService.generateWithSystem(
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    requestId = "tailor_${UUID.randomUUID()}",
                    temperature = 0.3f,
                    maxTokens = 2500
                )

                result.onSuccess { rawResponse ->
                    val cleanJson = sanitizeJson(rawResponse)
                    val mapType = object : TypeToken<Map<String, Any>>() {}.type
                    val map: Map<String, Any> = gson.fromJson(cleanJson, mapType)
                        ?: throw Exception("AI returned an empty or unparseable JSON object.")

                    val resume = buildResumeFromMap(map, s.jobDescription)
                    repository.insertResume(resume)
                    _state.update { it.copy(isGenerating = false, generatedResumeId = resume.id) }

                }.onFailure { e ->
                    Log.e("TailorResumeVM", "Generation failed", e)
                    _state.update {
                        it.copy(
                            isGenerating = false,
                            error = "Generation failed: ${e.localizedMessage ?: e.message}"
                        )
                    }
                }

            } catch (e: Exception) {
                Log.e("TailorResumeVM", "Exception during tailoring", e)
                _state.update {
                    it.copy(
                        isGenerating = false,
                        error = "Parsing failed: ${e.localizedMessage ?: e.message}"
                    )
                }
            }
        }
    }

    private fun sanitizeJson(content: String): String {
        var text = content.trim()
        if (text.startsWith("```")) {
            text = text.replace(Regex("^```[a-zA-Z]*\\s*"), "")
            text = text.replace(Regex("\\s*```$"), "")
        }
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start != -1 && end != -1 && end > start) {
            text = text.substring(start, end + 1)
        }
        return text
    }

    @Suppress("UNCHECKED_CAST")
    private fun buildResumeFromMap(map: Map<String, Any>, jobDescription: String): Resume {
        val resumeId = UUID.randomUUID().toString()
        val userId = TokenManager.getUserId() ?: ""
        val now = System.currentTimeMillis()

        val piMap = map["personalInfo"] as? Map<String, Any> ?: emptyMap()
        val personalInfo = PersonalInfo(
            fullName     = piMap["fullName"]?.toString()     ?: "",
            jobTitle     = piMap["jobTitle"]?.toString()     ?: "",
            email        = piMap["email"]?.toString()        ?: "",
            phone        = piMap["phone"]?.toString()        ?: "",
            linkedinUrl  = piMap["linkedinUrl"]?.toString()  ?: "",
            githubUrl    = piMap["githubUrl"]?.toString()    ?: "",
            location     = piMap["location"]?.toString()     ?: "",
            portfolioUrl = piMap["portfolioUrl"]?.toString() ?: "",
            photoUri     = null
        )

        val summary = map["summary"]?.toString() ?: ""

        val experiences = (map["experiences"] as? List<*>)?.mapNotNull { item ->
            (item as? Map<*, *>)?.let { exp ->
                Experience(
                    company     = exp["company"]?.toString()     ?: "",
                    jobTitle    = exp["jobTitle"]?.toString()    ?: "",
                    startDate   = exp["startDate"]?.toString()   ?: "",
                    endDate     = exp["endDate"]?.toString()     ?: "",
                    description = exp["description"]?.toString() ?: ""
                )
            }
        } ?: emptyList()

        val educations = (map["educations"] as? List<*>)?.mapNotNull { item ->
            (item as? Map<*, *>)?.let { edu ->
                Education(
                    institution  = edu["institution"]?.toString()  ?: "",
                    degree       = edu["degree"]?.toString()       ?: "",
                    fieldOfStudy = edu["fieldOfStudy"]?.toString() ?: "",
                    startYear    = edu["startYear"]?.toString()    ?: "",
                    endYear      = edu["endYear"]?.toString()      ?: "",
                    gpa          = edu["gpa"]?.toString()          ?: ""
                )
            }
        } ?: emptyList()

        val skills = (map["skills"] as? List<*>)?.mapNotNull { item ->
            (item as? Map<*, *>)?.let { sk ->
                val name = sk["name"]?.toString() ?: return@let null
                Skill(
                    name        = name,
                    category    = sk["category"]?.toString() ?: "Technical",
                    proficiency = (sk["proficiency"] as? Double)?.toFloat() ?: 0.5f
                )
            }
        } ?: emptyList()

        val projects = (map["projects"] as? List<*>)?.mapNotNull { item ->
            (item as? Map<*, *>)?.let { proj ->
                Project(
                    name         = proj["name"]?.toString()         ?: "",
                    description  = proj["description"]?.toString()  ?: "",
                    technologies = proj["technologies"]?.toString() ?: "",
                    link         = proj["link"]?.toString()         ?: ""
                )
            }
        } ?: emptyList()

        var completion = 0
        if (personalInfo.fullName.isNotEmpty()) completion += 15
        if (experiences.isNotEmpty()) completion += 20
        if (educations.isNotEmpty()) completion += 15
        if (skills.isNotEmpty()) completion += 15
        if (projects.isNotEmpty()) completion += 15
        if (summary.isNotEmpty()) completion += 20

        return Resume(
            id                = resumeId,
            name              = personalInfo.fullName.ifEmpty { "Tailored Resume" },
            templateId        = "ats_modern",
            personalInfo      = personalInfo,
            experiences       = experiences,
            educations        = educations,
            skills            = skills,
            projects          = projects,
            summary           = summary,
            jobDescription    = jobDescription,
            accentColor       = "#00E5FF",
            fontPair          = "Default",
            completionPercent = completion,
            createdAt         = now,
            updatedAt         = now,
            userId            = userId,
            status            = "completed",
            syncStatus        = "pending"
        )
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) result = cursor.getString(idx)
                }
            } finally {
                cursor?.close()
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) result = result?.substring(cut + 1)
        }
        return result
    }

    private var extractionJob: kotlinx.coroutines.Job? = null
    var extractionAttemptCount = 0
        private set

    fun updateJobDescriptionUrl(url: String) {
        _state.update { it.copy(jobDescriptionUrl = url) }
    }

    fun dismissExtractionFailureBanner() {
        _state.update { it.copy(showFailureBanner = false) }
    }

    fun dismissPartialExtractionBanner() {
        _state.update { it.copy(showPartialBanner = false) }
    }

    fun resetExtractionFailureSheet() {
        _state.update { it.copy(showFailureSheet = false) }
    }

    fun resetExtractionAttemptCount() {
        extractionAttemptCount = 0
        _state.update { it.copy(showFailureSheet = false) }
    }

    fun cancelExtraction() {
        extractionJob?.cancel()
        _state.update { 
            it.copy(
                isExtractingJd = false,
                extractionProgress = null,
                extractionError = null
            )
        }
    }

    fun checkCache(url: String) {
        viewModelScope.launch {
            val trimmedUrl = url.trim()
            if (trimmedUrl.isBlank()) {
                _state.update { it.copy(cachedJd = null) }
                return@launch
            }
            val cache = repository.getJobDescriptionCache(trimmedUrl)
            if (cache != null && System.currentTimeMillis() - cache.timestamp <= 2 * 60 * 60 * 1000L) {
                _state.update { it.copy(cachedJd = Pair(cache.timestamp, cache.text)) }
            } else {
                _state.update { it.copy(cachedJd = null) }
            }
        }
    }

    fun extractJobDescription(url: String, bypassCache: Boolean = false) {
        if (extractionJob?.isActive == true || url.isBlank()) return
        
        extractionJob = viewModelScope.launch {
            val trimmedUrl = url.trim()

            // Check cache if not bypassing
            if (!bypassCache) {
                val cached = repository.getJobDescriptionCache(trimmedUrl)
                if (cached != null && System.currentTimeMillis() - cached.timestamp <= 2 * 60 * 60 * 1000L) {
                    _state.update { 
                        it.copy(
                            jobDescription = cached.text, 
                            jobDescriptionUrl = trimmedUrl,
                            extractionError = null,
                            extractionProgress = null
                        ) 
                    }
                    resetExtractionAttemptCount()
                    checkCache(trimmedUrl)
                    return@launch
                }
            }

            _state.update {
                it.copy(
                    isExtractingJd = true,
                    extractionProgress = ExtractionProgress.FETCHING,
                    showFailureBanner = false,
                    showPartialBanner = false,
                    extractionError = null
                )
            }

            val result = jobDescriptionExtractor.extractJobDescription(trimmedUrl)
            
            when (result) {
                is ExtractionResult.Success -> {
                    _state.update { it.copy(extractionProgress = ExtractionProgress.ANALYZING) }
                    val parseResult = jobDescriptionExtractor.parseJobDescription(result.text, trimmedUrl)
                    if (parseResult.isSuccess) {
                        val extracted = parseResult.getOrNull() ?: ""
                        _state.update { 
                            it.copy(
                                jobDescription = extracted, 
                                jobDescriptionUrl = trimmedUrl,
                                isExtractingJd = false,
                                extractionProgress = null
                            ) 
                        }
                        resetExtractionAttemptCount()
                        checkCache(trimmedUrl)
                    } else {
                        _state.update {
                            it.copy(
                                isExtractingJd = false,
                                extractionProgress = null,
                                extractionError = parseResult.exceptionOrNull()?.message ?: "We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead."
                            )
                        }
                    }
                }
                is ExtractionResult.Partial -> {
                    _state.update { it.copy(extractionProgress = ExtractionProgress.ANALYZING) }
                    val parseResult = jobDescriptionExtractor.parseJobDescription(result.text, trimmedUrl)
                    if (parseResult.isSuccess) {
                        val extracted = parseResult.getOrNull() ?: ""
                        _state.update { 
                            it.copy(
                                jobDescription = extracted, 
                                jobDescriptionUrl = trimmedUrl,
                                isExtractingJd = false,
                                extractionProgress = null,
                                showPartialBanner = true
                            ) 
                        }
                        resetExtractionAttemptCount()
                        checkCache(trimmedUrl)
                    } else {
                        _state.update {
                            it.copy(
                                isExtractingJd = false,
                                extractionProgress = null,
                                extractionError = parseResult.exceptionOrNull()?.message ?: "We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead."
                            )
                        }
                    }
                }
                is ExtractionResult.Failure -> {
                    extractionAttemptCount++
                    val showSheet = extractionAttemptCount >= 2
                    _state.update {
                        it.copy(
                            isExtractingJd = false,
                            extractionProgress = null,
                            showFailureBanner = !showSheet,
                            showFailureSheet = showSheet,
                            extractionError = result.exception.message ?: "We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead."
                        )
                    }
                }
            }
        }
    }
}
