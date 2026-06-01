package com.example.data

import com.example.data.local.AirisDao
import com.example.data.models.Automation
import com.example.data.models.Message
import com.example.data.models.Note
import kotlinx.coroutines.flow.Flow

class AirisRepository(private val airisDao: AirisDao) {
    val allMessages: Flow<List<Message>> = airisDao.getAllMessages()
    val allNotes: Flow<List<Note>> = airisDao.getAllNotes()
    val allAutomations: Flow<List<Automation>> = airisDao.getAllAutomations()

    suspend fun insertMessage(message: Message) = airisDao.insertMessage(message)
    suspend fun clearMessages() = airisDao.clearMessages()

    suspend fun insertNote(note: Note) = airisDao.insertNote(note)
    suspend fun deleteNote(note: Note) = airisDao.deleteNote(note)

    suspend fun insertAutomation(automation: Automation) = airisDao.insertAutomation(automation)
    suspend fun deleteAutomation(automation: Automation) = airisDao.deleteAutomation(automation)
}
