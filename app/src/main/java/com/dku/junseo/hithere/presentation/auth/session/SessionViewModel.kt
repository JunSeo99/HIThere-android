package com.dku.junseo.hithere.presentation.auth.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authPreferences: AuthPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            authPreferences.getAuthToken().collectLatest { token ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        isLoggedIn = !token.isNullOrBlank()
                    )
                }
            }
        }
    }
}

data class SessionState(
    val isLoading: Boolean = true,
    val isLoggedIn: Boolean = false
)
