package com.dku.junseo.hithere.presentation.chatroom

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.ChatSocketManager
import com.dku.junseo.hithere.data.source.remote.SocketEvent
import com.dku.junseo.hithere.domain.usecase.room.GetMessagesUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatRoomViewModel(
    private val roomId: String,
    private val otherNickname: String,
    private val getMessagesUseCase: GetMessagesUseCase,
    private val chatSocketManager: ChatSocketManager,
    private val authPreferences: AuthPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(ChatRoomState())
    val state: StateFlow<ChatRoomState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ChatRoomEvent>()
    val events: SharedFlow<ChatRoomEvent> = _events.asSharedFlow()

    private var currentUserId: String? = null

    init {
        loadCurrentUser()
        loadMessages()
        observeSocketEvents()
        connectAndSubscribe()
    }

    fun refreshMessages() {
        _state.update { it.copy(messages = emptyList(), hasMore = false, nextCursor = null) }
        loadMessages()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            currentUserId = authPreferences.getUserId().first()
        }
    }

    private fun loadMessages(cursor: String? = null) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            getMessagesUseCase(roomId, cursor).onSuccess { response ->
                val messages = response.messages.map { msg ->
                    val isMine = msg.senderId != null && msg.senderId == currentUserId
                    ChatMessageUi(
                        id = msg.messageId,
                        isMine = isMine,
                        content = msg.content,
                        time = formatTime(msg.createdAt),
                        isNotice = msg.senderId == null,  // senderId가 null이면 공지
                        unreadCount = if (isMine) msg.unreadCount else 0  // 상대방 메시지는 무조건 0
                    )
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        messages = if (cursor == null) messages else it.messages + messages,
                        hasMore = response.hasMore,
                        nextCursor = response.nextCursor,
                        otherNickname = otherNickname
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(isLoading = false) }
                _events.emit(ChatRoomEvent.ShowError(error.message ?: "메시지 로드에 실패했습니다"))
            }
        }
    }

    fun loadMoreMessages() {
        val cursor = _state.value.nextCursor
        if (!_state.value.isLoading && _state.value.hasMore && cursor != null) {
            loadMessages(cursor)
        }
    }

    private fun connectAndSubscribe() {
        viewModelScope.launch {
            chatSocketManager.connect(SOCKET_URL)
            chatSocketManager.subscribe(roomId)
        }
    }

    fun onEnterRoom() {
        viewModelScope.launch {
            if (chatSocketManager.getActiveRoom() != roomId) return@launch
            // 소켓 연결 대기 후 입장
            kotlinx.coroutines.delay(500)
            chatSocketManager.enterRoom(roomId)
        }
    }

    private fun observeSocketEvents() {
        viewModelScope.launch {
            chatSocketManager.events.collect { event ->

                when (event) {
                    is SocketEvent.ChatMessage -> {
                        if (event.roomId == roomId) {
                            if (chatSocketManager.getActiveRoom() != roomId) return@collect
                            handleIncomingMessage(event)
                            // 상대방 메시지면 자동으로 읽음 처리
                            if (event.senderId != currentUserId && event.senderId.isNotBlank()) {
                                chatSocketManager.sendRead(roomId, event.messageId)
                            }
                        }
                    }
                    is SocketEvent.ReadReceipt -> {
                        if (event.roomId == roomId) {
                            if (chatSocketManager.getActiveRoom() != roomId) return@collect
                            handleReadReceipt(event)
                        }
                    }
                    is SocketEvent.ReadAllReceipt -> {
                        Log.e("what!!!", "다 읽음")
                        if (event.roomId == roomId) {
                            if (chatSocketManager.getActiveRoom() != roomId) return@collect
                            handleReadAllReceipt(event)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun handleIncomingMessage(event: SocketEvent.ChatMessage) {
        val isMine = event.senderId.isNotBlank() && event.senderId == currentUserId
        val newMessage = ChatMessageUi(
            id = event.messageId,
            isMine = isMine,
            content = event.content,
            time = formatTime(event.createdAt),
            isNotice = event.senderId.isBlank(),  // senderId가 빈 문자열이면 공지
            unreadCount = if (isMine) 1 else 0  // 내 메시지만 읽지 않음 표시
        )

        _state.update { current ->
            val existingIndex = current.messages.indexOfFirst { it.id == newMessage.id }
            val updatedMessages = if (existingIndex >= 0) {
                val mutable = current.messages.toMutableList()
                mutable[existingIndex] = newMessage
                if (existingIndex != 0) {
                    mutable.removeAt(existingIndex)
                    mutable.add(0, newMessage)
                }
                mutable.toList()
            } else {
                listOf(newMessage) + current.messages
            }
            current.copy(messages = updatedMessages)

        }
    }

    private fun handleReadReceipt(event: SocketEvent.ReadReceipt) {
        // 읽음 처리: 해당 메시지의 unreadCount를 0으로 변경
        _state.update { current ->
            val updatedMessages = current.messages.map { msg ->
                if (msg.id == event.messageId) {
                    msg.copy(unreadCount = 0)
                } else {
                    msg
                }
            }
            current.copy(messages = updatedMessages)
        }
    }

    private fun handleReadAllReceipt(event: SocketEvent.ReadAllReceipt) {
        // 전체 읽음 처리: 모든 내 메시지의 unreadCount를 0으로 변경
        _state.update { current ->
            val updatedMessages = current.messages.map { msg ->
                if (msg.isMine) {
                    msg.copy(unreadCount = 0)
                } else {
                    msg
                }
            }
            current.copy(messages = updatedMessages)
        }
    }

    fun sendMessage(content: String) {
        if (content.isBlank()) return

        viewModelScope.launch {
            try {
                chatSocketManager.sendMessage(roomId, content, "TEXT")
                _state.update { it.copy(inputText = "") }
            } catch (e: Exception) {
                _events.emit(ChatRoomEvent.ShowError("메시지 전송에 실패했습니다"))
            }
        }
    }

    fun updateInputText(text: String) {
        _state.update { it.copy(inputText = text) }
    }

    private fun formatTime(value: String): String {
        // ISO 8601 형식: "2025-01-19T14:20:30"
        val parts = value.split("T")
        if (parts.size < 2) return value
        val time = parts[1].split(":")
        if (time.size < 2) return value
        return "${time[0]}:${time[1]}"
    }

    override fun onCleared() {
        super.onCleared()
        chatSocketManager.setActiveRoom(null)
        // ViewModel이 소멸될 때 소켓 연결 해제는 하지 않음 (다른 화면에서도 사용)
    }
}

data class ChatRoomState(
    val messages: List<ChatMessageUi> = emptyList(),
    val isLoading: Boolean = false,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val inputText: String = "",
    val otherNickname: String = ""
)

sealed class ChatRoomEvent {
    data class ShowError(val message: String) : ChatRoomEvent()
}

private const val SOCKET_URL = "ws://10.0.2.2:8080/api/v1/ws"
