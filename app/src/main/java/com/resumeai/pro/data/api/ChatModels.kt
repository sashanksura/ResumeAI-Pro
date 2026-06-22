package com.resumeai.pro.data.api

import com.google.gson.annotations.SerializedName

data class ChatRequest(
    val model: String = AIConfig.MODEL_PRIMARY,
    val messages: List<ChatMessage>,
    val temperature: Float = AIConfig.TEMPERATURE,
    @SerializedName("top_p")
    val topP: Float = AIConfig.TOP_P,
    @SerializedName("max_tokens")
    val maxTokens: Int = AIConfig.MAX_TOKENS_GENERATE,
    val stream: Boolean = false,
    @SerializedName("extra_body")
    val extraBody: Map<String, Any>? = null
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class Usage(
    @SerializedName("prompt_tokens")
    val promptTokens: Int,
    @SerializedName("completion_tokens")
    val completionTokens: Int,
    @SerializedName("total_tokens")
    val totalTokens: Int
)

data class ChatResponse(
    val id: String?,
    val choices: List<Choice>?,
    val usage: Usage? = null,
    val error: ApiError? = null
)

data class Choice(
    val index: Int?,
    val message: ChatMessage?,
    @SerializedName("finish_reason")
    val finishReason: String? = null
)

data class ApiError(
    val message: String?,
    val type: String? = null,
    val code: String? = null
)
