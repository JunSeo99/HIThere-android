package com.dku.junseo.hithere.presentation.auth.register

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dku.junseo.hithere.ui.theme.BackgroundDark
import com.dku.junseo.hithere.ui.theme.Error
import com.dku.junseo.hithere.ui.theme.Primary400
import com.dku.junseo.hithere.ui.theme.Primary500
import com.dku.junseo.hithere.ui.theme.SurfaceWhite
import com.dku.junseo.hithere.ui.theme.TextDark
import com.dku.junseo.hithere.ui.theme.TextPrimary
import com.dku.junseo.hithere.ui.theme.TextSecondary
import com.dku.junseo.hithere.ui.theme.TextTertiary

@Composable
fun RegisterScreen(
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val viewState by viewModel.viewState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RegisterEvent.ShowError -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                RegisterEvent.NavigateToLogin -> {
                    onNavigateBack()
                }
                RegisterEvent.NavigateToHome -> {
                    onNavigateToHome()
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
                Text(
                    text = "회원가입",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "이메일과 비밀번호만 입력하면 됩니다",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedTextField(
                            value = viewState.email,
                            onValueChange = viewModel::onEmailChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("이메일", color = TextSecondary) },
                            placeholder = { Text("xxx@dankook.ac.kr", color = TextTertiary) },
                            leadingIcon = {
                                androidx.compose.material3.Icon(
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

                        var passwordVisible by remember { mutableStateOf(false) }

                        OutlinedTextField(
                            value = viewState.password,
                            onValueChange = viewModel::onPasswordChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("비밀번호", color = TextSecondary) },
                            placeholder = { Text("비밀번호를 입력하세요", color = TextTertiary) },
                            leadingIcon = {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Primary500
                                )
                            },
                            trailingIcon = {
                                androidx.compose.material3.IconButton(
                                    onClick = { passwordVisible = !passwordVisible }
                                ) {
                                    androidx.compose.material3.Icon(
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
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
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

                        var confirmVisible by remember { mutableStateOf(false) }

                        OutlinedTextField(
                            value = viewState.confirmPassword,
                            onValueChange = viewModel::onConfirmPasswordChanged,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("비밀번호 재입력", color = TextSecondary) },
                            placeholder = { Text("비밀번호를 다시 입력하세요", color = TextTertiary) },
                            leadingIcon = {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Primary500
                                )
                            },
                            trailingIcon = {
                                androidx.compose.material3.IconButton(
                                    onClick = { confirmVisible = !confirmVisible }
                                ) {
                                    androidx.compose.material3.Icon(
                                        imageVector = if (confirmVisible)
                                            Icons.Default.Add
                                        else
                                            Icons.Default.Share,
                                        contentDescription = if (confirmVisible) "비밀번호 숨기기" else "비밀번호 보기",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (confirmVisible)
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
                                    viewModel.onRegisterClick()
                                }
                            ),
                            isError = !viewState.isConfirmValid,
                            supportingText = {
                                if (!viewState.isConfirmValid) {
                                    Text("비밀번호가 일치하지 않습니다", color = Error)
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

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.onRegisterClick()
                            },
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
                                    "회원가입",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "이미 계정이 있으신가요? ",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = viewModel::onLoginClick) {
                        Text(
                            "로그인",
                            color = Primary400,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
