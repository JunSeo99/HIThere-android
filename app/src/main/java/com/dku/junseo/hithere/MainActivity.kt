package com.dku.junseo.hithere

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dku.junseo.hithere.presentation.auth.login.LoginScreen
import com.dku.junseo.hithere.presentation.auth.register.RegisterScreen
import com.dku.junseo.hithere.presentation.auth.session.SessionViewModel
import com.dku.junseo.hithere.presentation.chatlist.ChatListScreen
import com.dku.junseo.hithere.presentation.chatroom.ChatRoomScreen
import com.dku.junseo.hithere.presentation.home.HomeScreen
import com.dku.junseo.hithere.ui.theme.HIThereTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HIThereTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val sessionViewModel: SessionViewModel = hiltViewModel()
                    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
                    val chatListViewModel: com.dku.junseo.hithere.presentation.chatlist.ChatListViewModel = hiltViewModel()
                    var currentScreen by remember { mutableStateOf(AuthScreen.Login) }
                    var selectedRoomId by remember { mutableStateOf("") }
                    var selectedNickname by remember { mutableStateOf("") }

                    LaunchedEffect(sessionState.isLoggedIn) {
                        currentScreen = if (sessionState.isLoggedIn) {
                            when (currentScreen) {
                                AuthScreen.ChatList,
                                AuthScreen.ChatRoom -> currentScreen
                                else -> AuthScreen.Home
                            }
                        } else {
                            AuthScreen.Login
                        }
                    }

                    when {
                        sessionState.isLoggedIn -> {
                            when (currentScreen) {
                                AuthScreen.ChatList -> {
                                    ChatListScreen(
                                        onNavigateBack = { currentScreen = AuthScreen.Home },
                                        onNavigateToRoom = { roomId, nickname ->
                                            selectedRoomId = roomId
                                            selectedNickname = nickname
                                            currentScreen = AuthScreen.ChatRoom
                                        },
                                        viewModel = chatListViewModel
                                    )
                                }
                                AuthScreen.ChatRoom -> {
                                    ChatRoomScreen(
                                        roomId = selectedRoomId,
                                        otherNickname = selectedNickname,
                                        onNavigateBack = { currentScreen = AuthScreen.ChatList }
                                    )
                                }
                                else -> {
                                    HomeScreen(
                                        onNavigateToProfile = {
                                            // TODO: Navigate to profile
                                        },
                                        onNavigateToChat = {
                                            currentScreen = AuthScreen.ChatList
                                        },
                                        onStartMatching = {
                                            // TODO: Start matching process
                                        }
                                    )
                                }
                            }
                        }
                        currentScreen == AuthScreen.Login -> {
                            LoginScreen(
                                onNavigateToHome = {
                                    currentScreen = AuthScreen.Home
                                },
                                onNavigateToRegister = {
                                    currentScreen = AuthScreen.Register
                                }
                            )
                        }
                        currentScreen == AuthScreen.Register -> {
                            RegisterScreen(
                                onNavigateBack = { currentScreen = AuthScreen.Login },
                                onNavigateToHome = { currentScreen = AuthScreen.Home }
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

private enum class AuthScreen {
    Login,
    Register,
    Home,
    ChatList,
    ChatRoom
}
