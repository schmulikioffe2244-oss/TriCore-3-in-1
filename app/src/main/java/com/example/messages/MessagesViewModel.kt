package com.example.messages

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FutureMessageEntity
import com.example.data.TrioBoxRepository
import com.example.notifications.FutureMessageScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MessagesViewModel(private val repository: TrioBoxRepository) : ViewModel() {

    val messages: StateFlow<List<FutureMessageEntity>> = repository.futureMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _openedMessage = MutableStateFlow<FutureMessageEntity?>(null)
    val openedMessage: StateFlow<FutureMessageEntity?> = _openedMessage.asStateFlow()

    fun openMessageById(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            repository.markMessageOpened(id)
            _openedMessage.value = repository.getMessageById(id)
        }
    }

    fun openMessage(message: FutureMessageEntity) {
        viewModelScope.launch {
            if (!message.isOpened) {
                repository.markMessageOpened(message.id)
            }
            _openedMessage.value = message.copy(isDelivered = true, isOpened = true)
        }
    }

    fun closeOpenedMessage() {
        _openedMessage.value = null
    }

    fun createAndScheduleMessage(
        context: Context,
        title: String,
        body: String,
        scheduledAtMillis: Long,
        accentTag: String
    ) {
        viewModelScope.launch {
            val entity = FutureMessageEntity(
                title = title.trim(),
                body = body.trim(),
                scheduledAtMillis = scheduledAtMillis,
                accentTag = accentTag
            )
            val id = repository.saveFutureMessage(entity)
            val saved = entity.copy(id = id)
            FutureMessageScheduler.scheduleMessage(context, saved)
        }
    }

    fun deleteMessage(context: Context, messageId: Long) {
        viewModelScope.launch {
            FutureMessageScheduler.cancelMessage(context, messageId)
            repository.deleteFutureMessage(messageId)
            if (_openedMessage.value?.id == messageId) {
                _openedMessage.value = null
            }
        }
    }

    class Factory(private val repository: TrioBoxRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MessagesViewModel(repository) as T
        }
    }
}
