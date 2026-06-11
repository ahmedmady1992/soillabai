package com.example.soillab.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.BuildConfig
import com.example.soillab.data.ChatDao
import com.example.soillab.data.ChatMessageEntity
import com.example.soillab.data.remote.GroqApiService
import com.example.soillab.data.remote.GroqMessage
import com.example.soillab.data.remote.GroqRequest
import com.example.soillab.repository.UniversalReportRepository
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.data.repository.LanguageRepository
import com.example.soillab.ui.ai.request.TestAnalysisRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatMessage(val text: String, val isUser: Boolean)

@HiltViewModel
class SpecAdvisorViewModel @Inject constructor(
    private val apiService: GroqApiService,
    private val chatDao: ChatDao,
    private val userManager: UserManager,
    private val universalReportRepository: UniversalReportRepository,
    private val languageRepository: LanguageRepository
) : ViewModel() {

    private val groqApiKey = BuildConfig.GROQ_API_KEY
    private var currentLangCode = "en"

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val chatHistory = mutableListOf<GroqMessage>()

    private val userId: String
        get() = userManager.userId ?: "anonymous"

    private val systemPrompt: String
        get() = if (currentLangCode == "ar") {
            "أنت خبير جيوتقني محترف. أجب دائماً بالعربية الفصحى."
        } else {
            "You are a Senior Geotechnical Expert. Provide technical analysis using professional terminology."
        }

    init {
        viewModelScope.launch {
            languageRepository.languageFlow.collect { lang ->
                currentLangCode = lang.code
            }
        }
        loadChatHistory()
    }

    private fun loadChatHistory() {
        viewModelScope.launch {
            val history = chatDao.getChatHistory(userId).first()
            if (history.isNotEmpty()) {
                _messages.value = history.map { ChatMessage(it.text, it.isUser) }
                history.forEach { 
                    chatHistory.add(GroqMessage(if (it.isUser) "user" else "assistant", it.text))
                }
            }
        }
    }

    /**
     * Unified Technical Analysis Entry Point
     */
    fun analyzeTest(request: TestAnalysisRequest) {
        val technicalPrompt = AiPromptGenerator.generatePrompt(request, currentLangCode)
        sendMessage(technicalPrompt)
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        
        val hasArabic = userText.any { it in '\u0600'..'\u06FF' }
        val effectiveLang = if (hasArabic) "ar" else currentLangCode
        val languageDirective = "\n\n[MANDATORY: Respond in ${if(effectiveLang == "ar") "Arabic" else "English"} Only]"
        
        val userMsg = ChatMessage(userText, true)
        _messages.value = _messages.value + userMsg
        chatHistory.add(GroqMessage("user", userText + languageDirective))
        _isLoading.value = true

        viewModelScope.launch {
            chatDao.insertMessage(ChatMessageEntity(userId = userId, text = userText, isUser = true))
            
            if (userText.contains("BH-", ignoreCase = true) || userText.contains("جسة", ignoreCase = true)) {
                val boreholeId = extractBoreholeId(userText)
                if (boreholeId != null) {
                    val data = universalReportRepository.getFullReportMarkdown(boreholeId, userId)
                    if (data != null) {
                        chatHistory.add(GroqMessage("system", "سياق إضافي من قاعدة البيانات للتقرير المطلوب:\n$data"))
                    }
                }
            }
            
            executeGroqRequest()
        }
    }

    private fun extractBoreholeId(text: String): String? {
        val words = text.split(" ", "-", "_")
        return words.find { it.startsWith("BH", ignoreCase = true) || it.all { c -> c.isDigit() } }
    }

    private fun executeGroqRequest() {
        viewModelScope.launch {
            try {
                val finalHistory = chatHistory.toMutableList()
                if (finalHistory.none { it.role == "system" }) {
                    finalHistory.add(0, GroqMessage("system", systemPrompt))
                } else {
                    val sysIdx = finalHistory.indexOfFirst { it.role == "system" }
                    if (sysIdx != -1) finalHistory[sysIdx] = GroqMessage("system", systemPrompt)
                }

                val request = GroqRequest(model = "llama-3.3-70b-versatile", messages = finalHistory)
                val response = apiService.getCompletion(authHeader = "Bearer $groqApiKey", request = request)
                val aiText = response.choices.firstOrNull()?.message?.content
                
                if (aiText != null) {
                    _messages.value = _messages.value + ChatMessage(aiText, false)
                    chatHistory.add(GroqMessage("assistant", aiText))
                    chatDao.insertMessage(ChatMessageEntity(userId = userId, text = aiText, isUser = false))
                }
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage("Error: ${e.localizedMessage}", false)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
