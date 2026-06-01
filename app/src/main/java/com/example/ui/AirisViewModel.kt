package com.example.ui

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
// ... imports
import com.example.BuildConfig
import com.example.data.AirisRepository
import com.example.data.local.AppDatabase
import com.example.data.models.Message
import com.example.data.remote.ApiClient
import com.example.data.remote.ChatCompletionRequest
import com.example.data.remote.ChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class AirisViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {
    private val repository: AirisRepository
    private var tts: TextToSpeech? = null
    
    val allMessages: StateFlow<List<Message>>
    val chatLoading = MutableStateFlow(false)

    init {
        val dao = AppDatabase.getDatabase(application).airisDao()
        repository = AirisRepository(dao)
        
        allMessages = repository.allMessages.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        
        tts = TextToSpeech(application, this)
    }
    
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
        }
    }
    
    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }

    fun sendMessage(userText: String) {
        viewModelScope.launch {
            val userMsg = Message(role = "user", content = userText)
            repository.insertMessage(userMsg)
            
            chatLoading.value = true
            try {
                // Get chat history up to 10 messages for context
                val history = allMessages.value.takeLast(10).map { 
                    ChatMessage(role = it.role, content = it.content) 
                } + ChatMessage(role = "user", content = userText)

                val request = ChatCompletionRequest(
                    model = "deepseek/deepseek-r1:free", 
                    messages = listOf(ChatMessage(role = "system", content = "You are AIRIS, An Advanced AI Android assistant. Be concise and professional.")) + history
                )
                
                val response = ApiClient.openRouterApi.createChatCompletion(
                    authorization = "Bearer ${BuildConfig.OPENROUTER_API_KEY}",
                    request = request
                )
                
                val aiText = response.choices.firstOrNull()?.message?.content ?: "No response."
                val aiMsg = Message(role = "assistant", content = aiText)
                repository.insertMessage(aiMsg)
                
                // Read response
                tts?.speak(aiText, TextToSpeech.QUEUE_FLUSH, null, "AIRIS_RESPONSE")
                
            } catch (e: Exception) {
                repository.insertMessage(Message(role = "system", content = "Error: ${e.localizedMessage}"))
            } finally {
                chatLoading.value = false
            }
        }
    }
    
    fun clearChat() {
        viewModelScope.launch { repository.clearMessages() }
    }
}
