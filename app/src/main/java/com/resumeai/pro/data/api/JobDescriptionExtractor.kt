package com.resumeai.pro.data.api

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.util.concurrent.TimeUnit
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import com.google.gson.JsonParser
import com.google.gson.JsonElement

/**
 * Extraction progress states for UI feedback.
 */
enum class ExtractionProgress(val message: String) {
    FETCHING("Fetching page content..."),
    STRIPPING("Extracting relevant text..."),
    ANALYZING("AI analyzing job requirements..."),
    COMPLETE("Job description extracted!"),
    ERROR("Extraction failed")
}

/**
 * User-Agent spoofing interceptor to bypass job portal bot blocks (LinkedIn/Indeed).
 */
class UserAgentInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.5")
            .build()
        return chain.proceed(request)
    }
}

/**
 * Sealed class representing the result of job description extraction.
 */
sealed class ExtractionResult {
    data class Success(val text: String) : ExtractionResult()
    data class Partial(val text: String) : ExtractionResult()
    data class Failure(val exception: Throwable) : ExtractionResult()
}

/**
 * Extracts job description content from a URL using OkHttp.
 * Strips HTML and uses the AI to parse structured JD text.
 * Features: Room database caching, parallel fallback fetching (direct + Google Cache),
 * streaming range parsing to stop early and prevent timeouts.
 */
class JobDescriptionExtractor(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val aiService: AIService,
    private val resumeDao: com.resumeai.pro.data.local.ResumeDao
) {
    companion object {
        private const val MAX_HTML_LENGTH = 10_000
        private const val MAX_JD_LENGTH = 6_000
        private const val CACHE_TTL_MS = 2 * 60 * 60 * 1000L // 2 Hours TTL
    }

    private val localHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.5")
                .build()
            chain.proceed(request)
        }
        .build()

    private suspend fun getCachedDescription(url: String): String? {
        return try {
            val entry = resumeDao.getJobDescriptionCache(url) ?: return null
            val currentTime = System.currentTimeMillis()
            if (currentTime - entry.timestamp <= CACHE_TTL_MS) {
                entry.text
            } else {
                resumeDao.deleteJobDescriptionCache(url)
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun saveToCache(url: String, text: String) {
        try {
            val cache = com.resumeai.pro.data.local.JobDescriptionCacheEntity(
                url = url,
                text = text,
                timestamp = System.currentTimeMillis()
            )
            resumeDao.insertJobDescriptionCache(cache)
        } catch (_: Exception) {}
    }

    private fun isAntiBotChallenge(html: String): Boolean {
        val lower = html.lowercase()
        
        // 1. Check title tag for known challenge/blocked titles
        val titleRegex = Regex("<title>([^<]+)</title>", RegexOption.IGNORE_CASE)
        val titleMatch = titleRegex.find(html)
        if (titleMatch != null) {
            val title = titleMatch.groupValues[1].lowercase().trim()
            if (title.contains("just a moment") || 
                title.contains("attention required") || 
                title.contains("access denied") || 
                title.contains("robot check") ||
                title.contains("security challenge") ||
                title.contains("please verify you are not a robot") ||
                title.contains("verify you are a human") ||
                title == "blocked" ||
                title == "security | linkedin") {
                return true
            }
        }
        
        // 2. Check for specific Cloudflare / WAF challenge elements (not static scripts)
        return lower.contains("cf-challenge-error") ||
               lower.contains("cf-browser-verification") ||
               lower.contains("distil_ident_cookie") ||
               lower.contains("cf-challenge-form") ||
               lower.contains("cf-challenge-response")
    }

    private fun isPartialDescription(text: String): Boolean {
        if (text.isBlank()) return true
        
        // 1. Length check: less than 500 characters is likely partial/truncated
        if (text.length < 500) return true
        
        // 2. Starts with lowercase letter or ellipsis/fragment patterns
        val firstChar = text.firstOrNull()
        if (firstChar != null && firstChar.isLowerCase()) return true
        
        if (text.startsWith("...") || text.startsWith("…") || text.startsWith("..")) return true
        
        return false
    }

    private fun extractJsonLdJobDescription(doc: Document): String? {
        val scripts = doc.select("script[type=application/ld+json]")
        for (script in scripts) {
            val jsonText = script.html().trim()
            if (jsonText.isBlank()) continue
            try {
                val element = JsonParser.parseString(jsonText)
                val description = findJobPostingDescription(element)
                if (!description.isNullOrBlank()) {
                    return description
                }
            } catch (e: Exception) {
                // Ignore parsing errors for individual scripts
            }
        }
        return null
    }

    private fun findJobPostingDescription(element: JsonElement): String? {
        if (element.isJsonObject) {
            val obj = element.asJsonObject
            val type = obj.get("@type")?.asString
            if (type == "JobPosting") {
                return obj.get("description")?.asString
            }
            // Check if it's a nested graph
            val graph = obj.get("@graph")
            if (graph != null && graph.isJsonArray) {
                for (item in graph.asJsonArray) {
                    val desc = findJobPostingDescription(item)
                    if (desc != null) return desc
                }
            }
        } else if (element.isJsonArray) {
            for (item in element.asJsonArray) {
                val desc = findJobPostingDescription(item)
                if (desc != null) return desc
            }
        }
        return null
    }

    private fun extractHtmlFallbackJobDescription(doc: Document): String? {
        // Remove scripts, styles, header, footer, nav to avoid extracting noise
        val cleanDoc = doc.clone()
        cleanDoc.select("script, style, header, footer, nav, noscript, iframe").remove()

        // 1. Look for common job description containers
        val candidates = cleanDoc.select(
            "[class*=job-description], [id*=job-description], " +
            "[class*=jobDescription], [id*=jobDescription], " +
            "[class*=job_description], [id*=job_description], " +
            "[class*=posting-content], [class*=job-posting], " +
            "[class*=jobPosting], [class*=job-details], [class*=jobDetails], " +
            "article, main"
        )
        
        for (candidate in candidates) {
            val text = candidate.text().trim()
            if (text.length >= 300) {
                // Check if candidate contains keywords that suggest a job posting
                if (text.contains("requirements", ignoreCase = true) || 
                    text.contains("responsibilities", ignoreCase = true) || 
                    text.contains("qualifications", ignoreCase = true) ||
                    text.contains("about the role", ignoreCase = true)) {
                    return candidate.html()
                }
            }
        }

        // 2. Fall back to body text if candidates aren't good enough
        val bodyText = cleanDoc.body()?.html() ?: ""
        if (bodyText.isNotBlank() && bodyText.length >= 200) {
            return bodyText
        }

        return null
    }

    /**
     * Fetches the URL content directly and extracts the job description using a layered local parsing strategy.
     * @param rawUrl The job posting URL
     * @return ExtractionResult indicating success, partial success, or failure
     */
    suspend fun extractJobDescription(rawUrl: String): ExtractionResult {
        return withContext(Dispatchers.IO) {
            val trimmedUrl = rawUrl.trim()
            if (trimmedUrl.isBlank()) {
                return@withContext ExtractionResult.Failure(Exception("URL cannot be empty."))
            }
            if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                return@withContext ExtractionResult.Failure(Exception("Please enter a valid URL starting with https://"))
            }

            try {
                val request = Request.Builder()
                    .url(trimmedUrl)
                    .build()

                val response = localHttpClient.newCall(request).execute()

                // Check for blockages/failures
                if (!response.isSuccessful) {
                    val isLinkedIn = trimmedUrl.contains("linkedin.com", ignoreCase = true)
                    if (isLinkedIn) {
                        return@withContext ExtractionResult.Partial("LinkedIn job posting. Please paste the job description text here.")
                    }
                    return@withContext ExtractionResult.Failure(
                        Exception("We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead.")
                    )
                }

                val html = response.body?.string() ?: ""
                val isChallenge = isAntiBotChallenge(html)
                val isLinkedIn = trimmedUrl.contains("linkedin.com", ignoreCase = true)

                if (html.isBlank() || html.length < 200 || isChallenge) {
                    if (isLinkedIn) {
                        return@withContext ExtractionResult.Partial("LinkedIn job posting. Please paste the job description text here.")
                    }
                    return@withContext ExtractionResult.Failure(
                        Exception("We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead.")
                    )
                }

                val doc = Jsoup.parse(html, trimmedUrl)

                // Layer 1: JSON-LD Structured Data
                val jsonLdDescription = extractJsonLdJobDescription(doc)
                if (!jsonLdDescription.isNullOrBlank()) {
                    val cleanText = Jsoup.parse(jsonLdDescription).text().trim()
                    if (cleanText.length >= 100) {
                        return@withContext if (isPartialDescription(cleanText)) {
                            ExtractionResult.Partial(cleanText)
                        } else {
                            ExtractionResult.Success(cleanText)
                        }
                    }
                }

                // Layer 2: HTML Fallback
                val fallbackDescription = extractHtmlFallbackJobDescription(doc)
                if (!fallbackDescription.isNullOrBlank()) {
                    val cleanText = Jsoup.parse(fallbackDescription).text().trim()
                    if (cleanText.length >= 100) {
                        return@withContext if (isPartialDescription(cleanText)) {
                            ExtractionResult.Partial(cleanText)
                        } else {
                            ExtractionResult.Success(cleanText)
                        }
                    }
                }

                // Layer 3: No meaningful text extracted
                if (isLinkedIn) {
                    return@withContext ExtractionResult.Partial("LinkedIn job posting. Please paste the job description text here.")
                }
                ExtractionResult.Failure(
                    Exception("We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead.")
                )
            } catch (e: java.net.UnknownHostException) {
                val isLinkedIn = trimmedUrl.contains("linkedin.com", ignoreCase = true)
                if (isLinkedIn) {
                    return@withContext ExtractionResult.Partial("LinkedIn job posting. Please paste the job description text here.")
                }
                ExtractionResult.Failure(Exception("No internet connection. Please check your network and try again."))
            } catch (e: java.net.SocketTimeoutException) {
                val isLinkedIn = trimmedUrl.contains("linkedin.com", ignoreCase = true)
                if (isLinkedIn) {
                    return@withContext ExtractionResult.Partial("LinkedIn job posting. Please paste the job description text here.")
                }
                ExtractionResult.Failure(Exception("We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead."))
            } catch (e: Exception) {
                val isLinkedIn = trimmedUrl.contains("linkedin.com", ignoreCase = true)
                if (isLinkedIn) {
                    return@withContext ExtractionResult.Partial("LinkedIn job posting. Please paste the job description text here.")
                }
                ExtractionResult.Failure(Exception("We couldn't automatically read this job posting — some sites block automatic extraction. Paste the job description text below instead."))
            }
        }
    }

    /**
     * Parses the job description plain text using the AI service.
     * @param plainText The plain text fetched from Jina
     * @param url The original job posting URL for caching
     * @return Result<String> with the structured job description
     */
    suspend fun parseJobDescription(plainText: String, url: String): Result<String> = withContext(Dispatchers.IO) {
        if (url.contains("linkedin.com", ignoreCase = true) && plainText.contains("LinkedIn job posting", ignoreCase = true)) {
            return@withContext Result.success("")
        }
        try {
            val systemPrompt = """Extract ONLY the job description from the raw text. Return sections: Job Title, Company, Requirements, Skills, Responsibilities.
Reply exactly NO_JD_FOUND if not found. NO explanations."""

            val userPrompt = plainText.take(MAX_HTML_LENGTH)

            android.util.Log.i("JobExtraction", "AI Analysis Started")
            val aiStart = System.currentTimeMillis()
            val aiResult = aiService.generateWithSystem(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                requestId = "jd_extract_${url.hashCode()}",
                maxTokens = 1500,
                temperature = 0.3f
            )
            val aiDuration = (System.currentTimeMillis() - aiStart) / 1000.0
            android.util.Log.i("JobExtraction", "AI Analysis Completed (took ${String.format("%.1f", aiDuration)} seconds)")

            aiResult.mapCatching { extracted ->
                if (extracted.contains("NO_JD_FOUND", ignoreCase = true)) {
                    throw Exception("No job description found on this page. Please paste the job description manually.")
                }
                val result = extracted.trim().take(MAX_JD_LENGTH)
                
                // Cache successful extraction
                saveToCache(url, result)

                result
            }
        } catch (e: Exception) {
            if (e.message?.contains("NO_JD_FOUND") == true ||
                e.message?.contains("paste") == true ||
                e.message?.contains("manually") == true) {
                Result.failure(e)
            } else {
                Result.failure(Exception("Could not extract job description: ${e.message}. Please paste it manually."))
            }
        }
    }
}
