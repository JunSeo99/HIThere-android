package com.dku.junseo.hithere.presentation.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
//import androidx.compose.material.icons.filled.Visibility
//import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dku.junseo.hithere.R
import com.dku.junseo.hithere.ui.theme.*

@Composable
fun LoginScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val viewState by viewModel.viewState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Event handling
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.NavigateToHome -> {
                    onNavigateToHome()
                }
                is LoginEvent.ShowError -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                LoginEvent.NavigateToRegister -> {
                    onNavigateToRegister()
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = BackgroundDark
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Logo & Title

                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .shadow(
                            elevation = 13.dp,
                            shape = CircleShape,
                            ambientColor = Primary400,
                            spotColor = Primary500
                        )
                        .background(Primary500, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.45f),
                                        Color.Transparent
                                    ),
                                    radius = 180f
                                ),
                                shape = CircleShape
                            )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.icon_hithere),
                        contentDescription = "HIThere",
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "내 주변 학생들과 랜덤 채팅",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(48.dp))

                // 로그인 카드
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SurfaceWhite
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 8.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        // Email field
                        OutlinedTextField(
                            value = viewState.email,
                            onValueChange = viewModel::onEmailChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("이메일", color = TextSecondary) },
                            placeholder = { Text("xxx@dankook.ac.kr", color = TextTertiary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = Primary500
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            isError = !viewState.isEmailValid,
                            supportingText = {
                                if (!viewState.isEmailValid) {
                                    Text("단국대 이메일을 사용해주세요", color = Error)
                                }
                            },
                            singleLine = true,
                            enabled = !viewState.isLoading,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Primary500,
                                unfocusedBorderColor = TextTertiary,
                                focusedTextColor = TextDark,
                                unfocusedTextColor = TextDark,
                                cursorColor = Primary500
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Password field
                        var passwordVisible by remember { mutableStateOf(false) }

                        OutlinedTextField(
                            value = viewState.password,
                            onValueChange = viewModel::onPasswordChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("비밀번호", color = TextSecondary) },
                            placeholder = { Text("비밀번호를 입력하세요", color = TextTertiary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Primary500
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible)
                                            Icons.Default.Add
                                        else
                                            Icons.Default.Share,
                                        contentDescription = if (passwordVisible) "비밀번호 숨기기" else "비밀번호 보기",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible)
                                VisualTransformation.None
                            else
                                PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    viewModel.onLoginClick()
                                }
                            ),
                            isError = !viewState.isPasswordValid,
                            supportingText = {
                                if (!viewState.isPasswordValid) {
                                    Text("비밀번호는 최소 6자 이상이어야 합니다", color = Error)
                                }
                            },
                            singleLine = true,
                            enabled = !viewState.isLoading,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Primary500,
                                unfocusedBorderColor = TextTertiary,
                                focusedTextColor = TextDark,
                                unfocusedTextColor = TextDark,
                                cursorColor = Primary500
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Error message
                        if (viewState.error != null) {
                            Text(
                                text = viewState.error.toString(),
                                color = Error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                        }

                        // Login button
                        Button(
                            onClick = viewModel::onLoginClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            enabled = !viewState.isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary500,
                                contentColor = SurfaceWhite,
                                disabledContainerColor = TextTertiary,
                                disabledContentColor = SurfaceWhite
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (viewState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = SurfaceWhite
                                )
                            } else {
                                Text(
                                    "로그인",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Register link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "계정이 없으신가요? ",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = viewModel::onRegisterClick) {
                        Text(
                            "회원가입",
                            color = Primary400,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
