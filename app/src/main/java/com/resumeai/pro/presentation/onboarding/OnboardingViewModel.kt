package com.resumeai.pro.presentation.onboarding

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.resumeai.pro.data.api.AIService
import com.resumeai.pro.data.local.TokenManager
import com.resumeai.pro.data.util.DocumentTextExtractor
import com.resumeai.pro.domain.model.*
import com.resumeai.pro.domain.repository.ResumeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class OnboardingChoice {
    FRESH, TAILOR
}

data class OnboardingFormState(
    val choice: OnboardingChoice? = null,
    val currentStep: Int = 0, // 0: Choice, 1: Background, 2: Job Description & Notes, 3: Generation
    
    // Step 2A: Fresh Intake Form
    val fullName: String = "",
    val jobTitle: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val experienceSummary: String = "",
    val educationSummary: String = "",
    val skillsText: String = "",
    val projectsText: String = "",

    // Step 2B: Tailor Document Upload
    val documentUri: Uri? = null,
    val documentName: String = "",
    val extractedText: String = "",
    val isExtractingText: Boolean = false,
    val isUploadingFile: Boolean = false,

    // Step 3: Job Description & Notes
    val jobDescription: String = "",
    val extraNotes: String = "",

    // Generation State
    val isGenerating: Boolean = false,
    val error: String? = null,
    val generatedResumeId: String? = null
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: ResumeRepository,
    private val aiService: AIService
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingFormState())
    val state: StateFlow<OnboardingFormState> = _state.asStateFlow()

    /** Recent resumes shown on the home/choice screen. Hidden when empty. */
    val recentResumes: StateFlow<List<Resume>> = repository.getAllResumes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            try {
                Log.d("OnboardingViewModel", "Refreshing resumes from cloud...")
                repository.refreshFromCloud()
            } catch (e: Exception) {
                Log.e("OnboardingViewModel", "Failed to refresh resumes from cloud: ${e.message}", e)
            }
        }
    }

    private val gson = Gson()

    fun selectChoice(choice: OnboardingChoice) {
        _state.update { it.copy(choice = choice, currentStep = 1, error = null) }
    }

    fun setStep(step: Int) {
        _state.update { it.copy(currentStep = step, error = null) }
    }

    fun goBack() {
        val current = _state.value.currentStep
        if (current > 0) {
            _state.update { it.copy(currentStep = current - 1, error = null) }
        }
    }

    // Step 2A Form Updates
    fun updateFullName(value: String) = _state.update { it.copy(fullName = value) }
    fun updateJobTitle(value: String) = _state.update { it.copy(jobTitle = value) }
    fun updateEmail(value: String) = _state.update { it.copy(email = value) }
    fun updatePhone(value: String) = _state.update { it.copy(phone = value) }
    fun updateLocation(value: String) = _state.update { it.copy(location = value) }
    fun updateExperienceSummary(value: String) = _state.update { it.copy(experienceSummary = value) }
    fun updateEducationSummary(value: String) = _state.update { it.copy(educationSummary = value) }
    fun updateSkillsText(value: String) = _state.update { it.copy(skillsText = value) }
    fun updateProjectsText(value: String) = _state.update { it.copy(projectsText = value) }

    // Step 2B: File handling
    fun handleDocumentSelection(context: Context, uri: Uri, name: String) {
        _state.update { 
            it.copy(
                documentUri = uri,
                documentName = name,
                isExtractingText = true,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                // 1. Text extraction client side
                val text = DocumentTextExtractor.extractText(context, uri)
                if (text.isBlank()) {
                    throw Exception("Document text extraction returned empty contents.")
                }
                
                _state.update {
                    it.copy(
                        extractedText = text,
                        isExtractingText = false
                    )
                }

                // 2. Background upload of file to Firebase Storage
                uploadDocumentFile(uri, name)
                
            } catch (e: Exception) {
                Log.e("OnboardingViewModel", "File processing failed: ${e.message}", e)
                _state.update { 
                    it.copy(
                        isExtractingText = false,
                        error = "Failed to parse document: ${e.localizedMessage ?: e.message}"
                    )
                }
            }
        }
    }

    private suspend fun uploadDocumentFile(uri: Uri, name: String) {
        _state.update { it.copy(isUploadingFile = true) }
        try {
            // Generate clean name
            val cleanName = "${UUID.randomUUID()}_$name"
            repository.uploadResumeFile(uri.toString(), cleanName)
            _state.update { it.copy(isUploadingFile = false) }
        } catch (e: Exception) {
            Log.e("OnboardingViewModel", "Firebase Storage upload failed: ${e.message}", e)
            _state.update { 
                it.copy(
                    isUploadingFile = false
                    // We don't block flow on upload failure; local text is enough to build
                )
            }
        }
    }

    /**
     * Saves [resume] as a draft so it can be reopened in the Builder, then calls [onNavigate].
     * Mirrors the same logic in HomeViewModel / MyResumesViewModel.
     */
    fun loadResumeAsDraft(resume: Resume, onNavigate: () -> Unit) {
        viewModelScope.launch {
            try {
                val draft = com.resumeai.pro.data.local.DraftEntity(
                    name              = resume.personalInfo.fullName.ifEmpty { "Draft" },
                    templateId        = resume.templateId,
                    personalInfoJson  = gson.toJson(resume.personalInfo),
                    experiencesJson   = gson.toJson(resume.experiences),
                    educationsJson    = gson.toJson(resume.educations),
                    skillsJson        = gson.toJson(resume.skills),
                    suggestedSkillsJson = gson.toJson(emptyList<String>()),
                    projectsJson      = gson.toJson(resume.projects),
                    summary           = resume.summary,
                    jobDescription    = resume.jobDescription,
                    jobDescriptionUrl = resume.jobDescriptionUrl,
                    selectedTone      = "Professional",
                    currentStep       = 0,
                    accentColor       = resume.accentColor,
                    lastModifiedAt    = System.currentTimeMillis(),
                    resumeId          = resume.id
                )
                repository.saveDraft(draft)
            } catch (e: Exception) {
                Log.e("OnboardingViewModel", "loadResumeAsDraft failed: ${e.message}", e)
            }
            onNavigate()
        }
    }

    // Step 3 Updates
    fun updateJobDescription(value: String) = _state.update { it.copy(jobDescription = value) }
    fun updateExtraNotes(value: String) = _state.update { it.copy(extraNotes = value) }

    // Generation
    fun generateResume() {
        val currentState = _state.value
        if (currentState.jobDescription.isBlank()) {
            _state.update { it.copy(error = "Job description is required.") }
            return
        }

        _state.update { it.copy(isGenerating = true, currentStep = 3, error = null) }

        viewModelScope.launch {
            try {
                val baseResumePrompt = buildBaseResumeContext(currentState)
                val userPrompt = """
                    Here is the candidate's base resume content/background:
                    $baseResumePrompt
                    
                    Target Job Description:
                    ${currentState.jobDescription}
                    
                    Extra Notes/Updates to incorporate (optional):
                    ${currentState.extraNotes.ifBlank { "None" }}
                """.trimIndent()

                val systemPrompt = """
                    You are a strict, expert resume-generation text processor. Your task is to output a comprehensive, professionally written, and tailored resume in JSON format.
                    You MUST return ONLY a valid JSON object starting with '{' and ending with '}' conforming to the schema below.
                    Do NOT wrap the JSON inside markdown code blocks (like ```json ... ```) or output any conversational greeting or prefix/suffix.
                    
                    JSON Schema:
                    {
                      "personalInfo": {
                        "fullName": "Candidate's full name",
                        "jobTitle": "Target job title, tailored and optimized for the job description",
                        "email": "Candidate's email",
                        "phone": "Candidate's phone number",
                        "linkedinUrl": "LinkedIn URL (if provided in base info, else empty string)",
                        "githubUrl": "GitHub URL (if provided in base info, else empty string)",
                        "location": "City, State or location",
                        "portfolioUrl": "Portfolio URL (if provided in base info, else empty string)"
                      },
                      "summary": "High impact professional summary tailored to highlight relevance to the target job description (3-4 sentences, ~80 words).",
                      "experiences": [
                        {
                          "company": "Company Name",
                          "jobTitle": "Job Title",
                          "startDate": "Start date (e.g. Jan 2020)",
                          "endDate": "End date (e.g. Present or Dec 2022)",
                          "description": "3-4 high-impact bullet points using strong action verbs showcasing achievements aligned to the target job description using the STAR method. Each bullet point MUST start with '• ' and be separated by a newline."
                        }
                      ],
                      "educations": [
                        {
                          "institution": "School/University Name",
                          "degree": "Degree (e.g. Bachelor of Science)",
                          "fieldOfStudy": "Field of Study (e.g. Computer Science)",
                          "startYear": "Start year (e.g. 2016)",
                          "endYear": "End year (e.g. 2020)",
                          "gpa": "GPA (if provided, else empty string)"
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
                          "description": "High-impact description of the project highlighting technical challenges and achievements. Each bullet point MUST start with '• ' and be separated by a newline.",
                          "technologies": "Comma-separated list of technologies used (e.g. Kotlin, Compose, Firebase)",
                          "link": "Link if provided, else empty string"
                        }
                      ]
                    }

                    CRITICAL RULES:
                    1. Output ONLY the raw JSON object. No markdown, no preambles, no conversational filler.
                    2. Use the target job description to optimize bullet points, skills, and summary.
                    3. Do not invent details (like universities, companies, emails, specific numbers, or metrics) that aren't mentioned in the candidate background. Never fabricate facts, percentages, dates, or quantities not present in the original input. If personal info is missing, leave the fields empty or map them accurately from the background. If a bullet reads better with a metric but none was given, improve it through wording alone.
                    4. Ensure all bullet points in experience and projects start with '• ' and are separated by a newline '\n'.
                """.trimIndent()

                val result = aiService.generateWithSystem(
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    requestId = "onboarding_${UUID.randomUUID()}",
                    temperature = 0.3f, // lower temperature for strict JSON adherence
                    maxTokens = 2000
                )

                result.onSuccess { rawResponse ->
                    val cleanJson = sanitizeJsonText(rawResponse)

                    // Parse AI JSON into a raw map first — this avoids Gson setting missing
                    // non-nullable Kotlin String fields to null (which crashes .copy() below).
                    val mapType = object : TypeToken<Map<String, Any>>() {}.type
                    val map: Map<String, Any> = gson.fromJson(cleanJson, mapType)
                        ?: throw Exception("AI returned an empty or unparseable JSON object.")

                    // Build Resume from the map with explicit safe defaults for every field.
                    val finalResume = buildResumeFromMap(map)

                    // Insert to DB (local + background Firebase sync)
                    repository.insertResume(finalResume)

                    _state.update {
                        it.copy(
                            isGenerating = false,
                            generatedResumeId = finalResume.id
                        )
                    }
                }.onFailure { e ->
                    Log.e("OnboardingViewModel", "Generation failed", e)
                    _state.update {
                        it.copy(
                            isGenerating = false,
                            currentStep = 2,
                            error = "Generation failed: ${e.localizedMessage ?: e.message}"
                        )
                    }
                }

            } catch (e: Exception) {
                Log.e("OnboardingViewModel", "Exception during parsing/saving", e)
                _state.update {
                    it.copy(
                        isGenerating = false,
                        currentStep = 2,
                        error = "Parsing failed. The model response wasn't in the correct format. Details: ${e.localizedMessage ?: e.message}"
                    )
                }
            }
        }
    }

    private fun buildBaseResumeContext(state: OnboardingFormState): String {
        return if (state.choice == OnboardingChoice.TAILOR) {
            state.extractedText
        } else {
            """
                Personal Details:
                Name: ${state.fullName}
                Desired Title: ${state.jobTitle}
                Email: ${state.email}
                Phone: ${state.phone}
                Location: ${state.location}
                
                Work Experience:
                ${state.experienceSummary}
                
                Education:
                ${state.educationSummary}
                
                Skills:
                ${state.skillsText}
                
                Projects:
                ${state.projectsText}
            """.trimIndent()
        }
    }

    private fun sanitizeJsonText(content: String): String {
        var text = content.trim()

        // Remove markdown wrappers if any
        if (text.startsWith("```")) {
            text = text.replace(Regex("^```[a-zA-Z]*\\s*"), "")
            text = text.replace(Regex("\\s*```$"), "")
        }

        // Extract content between first '{' and last '}' to be resilient
        val startIndex = text.indexOf('{')
        val endIndex = text.lastIndexOf('}')
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            text = text.substring(startIndex, endIndex + 1)
        }

        return text
    }

    /**
     * Safely constructs a [Resume] from a raw Gson map, providing explicit defaults for every
     * non-nullable field. This avoids the NPE that occurs when Gson sets missing String fields
     * to null and Kotlin's generated .copy() then rejects them at the non-null parameter check.
     */
    @Suppress("UNCHECKED_CAST")
    private fun buildResumeFromMap(map: Map<String, Any>): Resume {
        val resumeId = UUID.randomUUID().toString()
        val userId = TokenManager.getUserId() ?: ""
        val now = System.currentTimeMillis()

        // --- personalInfo ---
        val piMap = map["personalInfo"] as? Map<String, Any> ?: emptyMap()
        val personalInfo = PersonalInfo(
            fullName   = piMap["fullName"]?.toString()   ?: "",
            jobTitle   = piMap["jobTitle"]?.toString()   ?: "",
            email      = piMap["email"]?.toString()      ?: "",
            phone      = piMap["phone"]?.toString()      ?: "",
            linkedinUrl  = piMap["linkedinUrl"]?.toString()  ?: "",
            githubUrl    = piMap["githubUrl"]?.toString()    ?: "",
            location     = piMap["location"]?.toString()     ?: "",
            portfolioUrl = piMap["portfolioUrl"]?.toString() ?: "",
            photoUri     = null
        )

        // --- summary ---
        val summary = map["summary"]?.toString() ?: ""

        // --- experiences ---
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

        // --- educations ---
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

        // --- skills ---
        val skills = (map["skills"] as? List<*>)?.mapNotNull { item ->
            (item as? Map<*, *>)?.let { sk ->
                val name = sk["name"]?.toString() ?: return@let null  // skip nameless skills
                Skill(
                    name        = name,
                    category    = sk["category"]?.toString() ?: "Technical",
                    proficiency = (sk["proficiency"] as? Double)?.toFloat() ?: 0.5f
                )
            }
        } ?: emptyList()

        // --- projects ---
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

        val resume = Resume(
            id              = resumeId,
            name            = personalInfo.fullName.ifEmpty { "My Resume" },
            templateId      = "ats_modern",
            personalInfo    = personalInfo,
            experiences     = experiences,
            educations      = educations,
            skills          = skills,
            projects        = projects,
            summary         = summary,
            accentColor     = "#00E5FF",
            fontPair        = "Default",
            completionPercent = calculateCompletionPercent(personalInfo, experiences, educations, skills, projects, summary),
            createdAt       = now,
            updatedAt       = now,
            userId          = userId,
            status          = "completed",
            syncStatus      = "pending"
        )
        Log.d("OnboardingViewModel", "Built resume id=$resumeId name=${resume.name} skills=${skills.size} exp=${experiences.size}")
        return resume
    }

    private fun calculateCompletionPercent(
        personalInfo: PersonalInfo,
        experiences: List<Experience>,
        educations: List<Education>,
        skills: List<Skill>,
        projects: List<Project>,
        summary: String
    ): Int {
        var completed = 0
        if (personalInfo.fullName.isNotEmpty()) completed += 15
        if (experiences.isNotEmpty()) completed += 20
        if (educations.isNotEmpty()) completed += 15
        if (skills.isNotEmpty()) completed += 15
        if (projects.isNotEmpty()) completed += 15
        if (summary.isNotEmpty()) completed += 20
        return completed
    }

    @Deprecated("Use overload with individual fields instead", ReplaceWith("calculateCompletionPercent(resume.personalInfo, resume.experiences, resume.educations, resume.skills, resume.projects, resume.summary)"))
    private fun calculateCompletionPercent(resume: Resume): Int {
        return calculateCompletionPercent(resume.personalInfo, resume.experiences, resume.educations, resume.skills, resume.projects, resume.summary)
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
