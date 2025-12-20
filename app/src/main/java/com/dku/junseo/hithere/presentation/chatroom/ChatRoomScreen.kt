package com.dku.junseo.hithere.presentation.chatroom

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dku.junseo.hithere.di.ChatRoomViewModelEntryPoint
import com.dku.junseo.hithere.ui.theme.BackgroundDark
import dagger.hilt.android.EntryPointAccessors
import com.dku.junseo.hithere.ui.theme.Primary400
import com.dku.junseo.hithere.ui.theme.Primary500
import com.dku.junseo.hithere.ui.theme.SurfaceDark
import com.dku.junseo.hithere.ui.theme.SurfaceWhite
import com.dku.junseo.hithere.ui.theme.TextPrimary
import com.dku.junseo.hithere.ui.theme.TextSecondary

data class ChatMessageUi(
    val id: String,
    val isMine: Boolean,
    val content: String,
    val time: String,
    val isNotice: Boolean = false,  // 공지 여부
    val unreadCount: Int = 1  // 읽지 않은 수 (0: 읽음, 1: 읽지 않음)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    roomId: String,
    otherNickname: String,
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val entryPoint = remember {
        EntryPointAccessors.fromActivity(
            context as android.app.Activity,
            ChatRoomViewModelEntryPoint::class.java
        )
    }

    val viewModel: ChatRoomViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return ChatRoomViewModel(
                    roomId = roomId,
                    otherNickname = otherNickname,
                    getMessagesUseCase = entryPoint.getMessagesUseCase(),
                    chatSocketManager = entryPoint.chatSocketManager(),
                    authPreferences = entryPoint.authPreferences()
                ) as T
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ChatRoomEvent.ShowError -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    // 화면이 표시될 때 activeRoom 설정, 사라질 때 해제
    DisposableEffect(roomId) {
        entryPoint.chatSocketManager().setActiveRoom(roomId)
        viewModel.refreshMessages()
        viewModel.onEnterRoom()
        onDispose {
            entryPoint.chatSocketManager().setActiveRoom(null)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = state.otherNickname.ifBlank { "채팅" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark
                )
            )
        },
        containerColor = BackgroundDark
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(paddingValues)
                .consumeWindowInsets(WindowInsets.ime)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val listState = rememberLazyListState()
            val autoScrollThresholdPx = with(LocalDensity.current) { 300.dp.toPx() }
            var wasAtBottom by remember { mutableStateOf(true) }
            val pagingThresholdIndex = 30

            LaunchedEffect(listState, autoScrollThresholdPx) {
                snapshotFlow {
                    listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                }.collect { (index, offset) ->
                    wasAtBottom = index == 0 && offset <= autoScrollThresholdPx
                }
            }

            LaunchedEffect(state.messages.size) {
                if (wasAtBottom) {
                    listState.animateScrollToItem(0)
                }
            }

            LaunchedEffect(listState, state.hasMore, state.isLoading) {
                snapshotFlow { listState.firstVisibleItemIndex }
                    .collect { index ->
                        if (index >= pagingThresholdIndex) {
                            viewModel.loadMoreMessages()
                        }
                    }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = listState,
                reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    state.messages,
                    key = { message ->
                        if (message.id.isBlank()) {
                            "${message.time}-${message.content.hashCode()}"
                        } else {
                            message.id
                        }
                    }
                ) { message ->
                    ChatBubble(message = message)
                }
            }

            val inputText = state.inputText
            val lineHeightDp = with(LocalDensity.current) {
                val lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                if (lineHeight.isUnspecified) 20.sp.toDp() else lineHeight.toDp()
            }
            var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
            val lineCount by remember {
                derivedStateOf {
                    val count = layoutResult?.lineCount ?: 1
                    count.coerceIn(1, 3)
                }
            }
            val textHeight = lineHeightDp * lineCount
            val rowVerticalPadding =
                if (lineCount >= 3) 0.dp else 8.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .defaultMinSize(minHeight = 50.dp)
                    .background(SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = rowVerticalPadding)
                    .windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    BasicTextField(
                        value = inputText,
                        onValueChange = { viewModel.updateInputText(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(textHeight),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        minLines = 1,
                        maxLines = 3,
                        onTextLayout = { layoutResult = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        cursorBrush = SolidColor(Primary400),
                        decorationBox = { innerTextField ->
                            TextFieldDefaults.DecorationBox(
                                value = inputText,
                                innerTextField = innerTextField,
                                enabled = true,
                                singleLine = false,
                                visualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                placeholder = {
                                    Text(
                                        text = "메시지 입력...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = SurfaceDark,
                                    unfocusedContainerColor = SurfaceDark,
                                    disabledContainerColor = SurfaceDark,
                                    focusedIndicatorColor = SurfaceDark,
                                    unfocusedIndicatorColor = SurfaceDark,
                                    disabledIndicatorColor = SurfaceDark,
                                    cursorColor = Primary400
                                ),
                                contentPadding = PaddingValues(0.dp)
                            )
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Primary500)
                        .clickable { viewModel.sendMessage(inputText) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.ArrowForward,
                        contentDescription = "Send",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(20.dp).rotate(-90f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessageUi) {
    // 공지 메시지는 가운데 정렬, 말풍선 없이 텍스트만
    if (message.isNotice) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        return
    }

    val alignment = if (message.isMine) Alignment.End else Alignment.Start
    val bubbleColor = if (message.isMine) Primary500 else SurfaceDark
    val textColor = if (message.isMine) SurfaceWhite else TextPrimary
    val timeColor = TextSecondary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start
        ) {
            // 내 메시지인 경우: 읽음 표시 - 말풍선 - 시간
            if (message.isMine) {
                // 읽음 확인 (1/0)
                if (message.unreadCount > 0) {
                    Text(
                        text = message.unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary400,
                        modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = message.time,
                    style = MaterialTheme.typography.bodySmall,
                    color = timeColor,
                    modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)
                )
            }

            // 말풍선
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(bubbleColor)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
            }

            // 상대방 메시지인 경우: 말풍선 - 시간
            if (!message.isMine) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message.time,
                    style = MaterialTheme.typography.bodySmall,
                    color = timeColor,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
        }
    }
}
