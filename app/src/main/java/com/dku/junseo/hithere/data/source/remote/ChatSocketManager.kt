package com.dku.junseo.hithere.data.source.remote

import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatSocketManager @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val authPreferences: AuthPreferences
) {
    private val _events = MutableSharedFlow<SocketEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<SocketEvent> = _events.asSharedFlow()

    private var webSocket: WebSocket? = null
    private var isConnected: Boolean = false
    private var accessToken: String? = null
    private val subscribedDestinations = linkedSetOf<String>()
    private val activeSubscriptions = linkedSetOf<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var heartbeatJob: Job? = null
    private var lastReceivedAt: Long = 0L
    private var lastWsUrl: String? = null
    private var reconnectJob: Job? = null
    private var activeRoomId: String? = null

    suspend fun connect(wsUrl: String) {
        if (webSocket != null) {
            return
        }

        val token = authPreferences.getAuthToken().first()
        if (token.isNullOrBlank()) {
            _events.tryEmit(SocketEvent.Error("인증 토큰이 없습니다"))
            return
        }

        accessToken = token
        lastWsUrl = wsUrl
        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = okHttpClient.newWebSocket(request, listener)
    }

    fun disconnect() {
        reconnectJob?.cancel()
        webSocket?.close(1000, "Normal closure")
        webSocket = null
        isConnected = false
        activeSubscriptions.clear()
        stopHeartbeat()
    }

    fun subscribe(roomId: String) {
        val destination = "/topic/rooms/$roomId"
        if (!subscribedDestinations.add(destination) && isConnected) {
            return
        }

        if (isConnected && activeSubscriptions.add(destination)) {
            sendFrame(
                buildSubscribeFrame(
                    id = "sub-$roomId",
                    destination = destination
                )
            )
        }
    }

    fun sendMessage(roomId: String, content: String, type: String = "TEXT") {
        val body = JSONObject()
            .put("roomId", roomId)
            .put("content", content)
            .put("type", type)
            .toString()

        sendFrame(
            buildSendFrame(
                destination = "/app/chat.send",
                body = body
            )
        )
    }

    fun sendRead(roomId: String, messageId: String) {
        val body = JSONObject()
            .put("roomId", roomId)
            .put("messageId", messageId)
            .toString()

        sendFrame(
            buildSendFrame(
                destination = "/app/chat.read",
                body = body
            )
        )
    }

    fun enterRoom(roomId: String) {
        val body = JSONObject()
            .put("roomId", roomId)
            .toString()

        sendFrame(
            buildSendFrame(
                destination = "/app/chat.enter",
                body = body
            )
        )
    }

    fun setActiveRoom(roomId: String?) {
        activeRoomId = roomId
    }

    fun getActiveRoom(): String? = activeRoomId

    private fun sendFrame(frame: String) {
        webSocket?.send(frame)
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            val token = accessToken ?: return
            sendFrame(
                buildConnectFrame(token)
            )
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            lastReceivedAt = System.currentTimeMillis()
            parseFrames(text).forEach { frame ->
                when (frame.command) {
                    "CONNECTED" -> {
                        isConnected = true
                        startHeartbeat()
                        activeSubscriptions.clear()
                        subscribedDestinations.forEach { destination ->
                            sendFrame(
                                buildSubscribeFrame(
                                    id = "sub-${destination.substringAfterLast("/")}",
                                    destination = destination
                                )
                            )
                            activeSubscriptions.add(destination)
                        }
                        _events.tryEmit(SocketEvent.Connected)
                    }
                    "MESSAGE" -> handleMessageFrame(frame)
                    "ERROR" -> _events.tryEmit(SocketEvent.Error(frame.body.ifBlank { "소켓 오류" }))
                }
            }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            _events.tryEmit(SocketEvent.Error(t.message ?: "소켓 연결 실패"))
            isConnected = false
            stopHeartbeat()
            scheduleReconnect()
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            isConnected = false
            stopHeartbeat()
            scheduleReconnect()
        }
    }

    private fun handleMessageFrame(frame: StompFrame) {
        val body = frame.body.ifBlank { return }
        val json = JSONObject(body)
        val roomId = json.optString("roomId", "")
        if (roomId.isBlank()) return

        when {
            json.has("content") -> {
                // 채팅 메시지
                scope.launch {
                    _events.emit(
                        SocketEvent.ChatMessage(
                            roomId = roomId,
                            messageId = json.optString("messageId", ""),
                            senderId = json.optString("senderId", ""),
                            type = json.optString("type", "TEXT"),
                            content = json.optString("content", ""),
                            createdAt = json.optString("createdAt", "")
                        )
                    )
                }
            }
            json.has("lastReadMessageId") -> {
                // 전체 읽음 처리
                scope.launch {
                    _events.emit(
                        SocketEvent.ReadAllReceipt(
                            roomId = roomId,
                            readerId = json.optString("readerId", ""),
                            lastReadMessageId = json.optString("lastReadMessageId", ""),
                            readAt = json.optString("readAt", "")
                        )
                    )
                }
            }
            json.has("messageId") -> {
                // 단일 메시지 읽음 처리
                scope.launch {
                    _events.emit(
                        SocketEvent.ReadReceipt(
                            roomId = roomId,
                            readerId = json.optString("readerId", ""),
                            messageId = json.optString("messageId", ""),
                            readAt = json.optString("readAt", "")
                        )
                    )
                }
            }
        }
    }

    private fun buildConnectFrame(token: String): String {
        return buildString {
            append("CONNECT\n")
            append("accept-version:1.2\n")
            append("heart-beat:10000,10000\n")
            append("Authorization:Bearer $token\n")
            append("\n")
            append('\u0000')
        }
    }

    private fun buildSubscribeFrame(id: String, destination: String): String {
        return buildString {
            append("SUBSCRIBE\n")
            append("id:$id\n")
            append("destination:$destination\n")
            append("\n")
            append('\u0000')
        }
    }

    private fun buildSendFrame(destination: String, body: String): String {
        return buildString {
            append("SEND\n")
            append("destination:$destination\n")
            append("content-type:application/json\n")
            append("\n")
            append(body)
            append('\u0000')
        }
    }

    private fun startHeartbeat() {
        if (heartbeatJob?.isActive == true) return
        lastReceivedAt = System.currentTimeMillis()
        heartbeatJob = scope.launch {
            while (isActive && isConnected) {
                webSocket?.send("\n")
                delay(10_000L)
                val elapsed = System.currentTimeMillis() - lastReceivedAt
                if (elapsed > 30_000L) {
                    _events.tryEmit(SocketEvent.Error("소켓 응답이 지연되고 있습니다"))
                }
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private fun scheduleReconnect() {
        val wsUrl = lastWsUrl ?: return
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            delay(3_000L)
            webSocket = null
            connect(wsUrl)
        }
    }

    private fun parseFrames(text: String): List<StompFrame> {
        return text.split('\u0000')
            .mapNotNull { raw ->
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val lines = trimmed.split("\n")
                if (lines.isEmpty()) return@mapNotNull null
                val command = lines.first()
                val headerLines = lines.drop(1)
                val headers = mutableMapOf<String, String>()
                val bodyIndex = headerLines.indexOfFirst { it.isBlank() }
                if (bodyIndex == -1) {
                    headerLines.forEach { line ->
                        val idx = line.indexOf(":")
                        if (idx > 0) headers[line.substring(0, idx)] = line.substring(idx + 1)
                    }
                    return@mapNotNull StompFrame(command, headers, "")
                }
                headerLines.take(bodyIndex).forEach { line ->
                    val idx = line.indexOf(":")
                    if (idx > 0) headers[line.substring(0, idx)] = line.substring(idx + 1)
                }
                val body = headerLines.drop(bodyIndex + 1).joinToString("\n")
                StompFrame(command, headers, body)
            }
    }
}

data class StompFrame(
    val command: String,
    val headers: Map<String, String>,
    val body: String
)

sealed class SocketEvent {
    object Connected : SocketEvent()
    data class ChatMessage(
        val roomId: String,
        val messageId: String,
        val senderId: String,
        val type: String,
        val content: String,
        val createdAt: String
    ) : SocketEvent()

    data class ReadReceipt(
        val roomId: String,
        val readerId: String,
        val messageId: String,
        val readAt: String
    ) : SocketEvent()

    data class ReadAllReceipt(
        val roomId: String,
        val readerId: String,
        val lastReadMessageId: String,
        val readAt: String
    ) : SocketEvent()

    data class Error(val message: String) : SocketEvent()
}
