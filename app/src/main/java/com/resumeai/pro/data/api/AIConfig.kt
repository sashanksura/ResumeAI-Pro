package com.resumeai.pro.data.api

import com.resumeai.pro.BuildConfig

object AIConfig {
    const val NIM_BASE_URL = "https://integrate.api.nvidia.com/v1"

    // Key and models are injected from BuildConfig (set in local.properties)
    // To update the key: edit local.properties → NIM_API_KEY=your-new-key → rebuild
    val NIM_API_KEY       = BuildConfig.NIM_API_KEY
    val MODEL_PRIMARY     = BuildConfig.NIM_MODEL_PRIMARY
    val MODEL_FALLBACK    = BuildConfig.NIM_MODEL_FALLBACK

    // Per-feature token limits
    const val MAX_TOKENS_ENHANCE  = 512
    const val MAX_TOKENS_STAR     = 600
    const val MAX_TOKENS_GENERATE = 400
    const val MAX_TOKENS_SUMMARY  = 300
    const val MAX_TOKENS_ATS      = 800
    const val MAX_TOKENS_SKILLS   = 400

    // Sampling
    const val TEMPERATURE = 0.2f
    const val TOP_P       = 0.7f
}
