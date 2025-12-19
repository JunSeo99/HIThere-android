package com.dku.junseo.hithere.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.domain.usecase.auth.LogoutUseCase
import com.dku.junseo.hithere.domain.usecase.user.UpdateLocationUseCase
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val logoutUseCase: LogoutUseCase,
    private val updateLocationUseCase: UpdateLocationUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<HomeEvent>()
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    private var locationJob: Job? = null

    fun startLocationPolling(client: FusedLocationProviderClient) {
        if (locationJob?.isActive == true) {
            return
        }

        locationJob = viewModelScope.launch {
            while (isActive) {
                updateLocationOnce(client)
                delay(60_000L)
            }
        }
    }

    private suspend fun updateLocationOnce(client: FusedLocationProviderClient) {
        try {
            val location = client.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                CancellationTokenSource().token
            ).await()

            if (location == null) {
                _events.emit(HomeEvent.ShowError("위치를 가져오지 못했습니다"))
                return
            }

            updateLocationUseCase(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.accuracy.toDouble()
            ).onSuccess { response ->
                _state.update { it.copy(nearbyUsersCount = response.nearbyCount) }
            }.onFailure { error ->
                _events.emit(HomeEvent.ShowError(error.message ?: "위치 업데이트에 실패했습니다"))
            }
        } catch (e: Exception) {
            _events.emit(HomeEvent.ShowError(e.message ?: "위치 정보를 가져오는 중 오류가 발생했습니다"))
        }
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            logoutUseCase().onFailure { error ->
                _events.emit(HomeEvent.ShowError(error.message ?: "로그아웃에 실패했습니다"))
            }
            locationJob?.cancel()
        }
    }
}

sealed class HomeEvent {
    data class ShowError(val message: String) : HomeEvent()
}

data class HomeUiState(
    val nearbyUsersCount: Int = 0
)
