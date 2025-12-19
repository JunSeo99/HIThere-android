package com.dku.junseo.hithere.presentation.chatlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.data.source.remote.ChatSocketManager
import com.dku.junseo.hithere.data.source.remote.SocketEvent
import com.dku.junseo.hithere.domain.usecase.room.ListRoomsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val listRoomsUseCase: ListRoomsUseCase,
    private val chatSocketManager: ChatSocketManager
) : ViewModel() {

    private val _state = MutableStateFlow(ChatListState())
    val state: StateFlow<ChatListState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ChatListEvent>()
    val events: SharedFlow<ChatListEvent> = _events.asSharedFlow()

    init {
        loadRooms()
        observeSocketEvents()
    }

    private fun loadRooms() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            listRoomsUseCase().onSuccess { rooms ->
                val mapped = rooms.map { room ->
                    ChatRoomUi(
                        id = room.roomId,
                        nickname = room.otherNickname,
                        lastMessage = room.lastMessage ?: "공지 메시지가 있습니다",
                        time = formatTime(room.lastMessageAt.ifBlank { room.updatedAt }),
                        unreadCount = room.unreadCount.toInt()
                    )
                }
                _state.update { it.copy(isLoading = false, rooms = mapped) }
                connectAndSubscribe(rooms.map { it.roomId })
            }.onFailure { error ->
                _state.update { it.copy(isLoading = false) }
                _events.emit(ChatListEvent.ShowError(error.message ?: "채팅 목록 조회에 실패했습니다"))
            }
        }
    }

    private fun connectAndSubscribe(roomIds: List<String>) {
        viewModelScope.launch {
            chatSocketManager.connect(SOCKET_URL)
            roomIds.forEach { roomId ->
                chatSocketManager.subscribe(roomId)
            }
        }
    }

    private fun observeSocketEvents() {
        viewModelScope.launch {
            chatSocketManager.events.collectLatest { event ->
                when (event) {
                    is SocketEvent.ChatMessage -> handleIncomingMessage(event)
                    else -> Unit
                }
            }
        }
    }

    private fun handleIncomingMessage(event: SocketEvent.ChatMessage) {
        val formattedTime = formatTime(event.createdAt)
        _state.update { current ->
            val updatedRooms = current.rooms.map { room ->
                if (room.id != event.roomId) {
                    room
                } else {
                    room.copy(
                        lastMessage = event.content.ifBlank { "새 메시지" },
                        time = if (formattedTime.isBlank()) room.time else formattedTime,
                        unreadCount = room.unreadCount + 1
                    )
                }
            }
            current.copy(rooms = updatedRooms)
        }
    }

    private fun formatTime(value: String): String {
        val parts = value.split("T")
        if (parts.size < 2) return value
        val date = parts[0].split("-")
        val time = parts[1].split(":")
        if (date.size < 3 || time.size < 2) return value
        return "${date[1]}.${date[2]} ${time[0]}:${time[1]}"
    }
}

data class ChatListState(
    val rooms: List<ChatRoomUi> = emptyList(),
    val isLoading: Boolean = false
)

sealed class ChatListEvent {
    data class ShowError(val message: String) : ChatListEvent()
}

private const val SOCKET_URL = "ws://10.0.2.2:8080/api/v1/ws"
