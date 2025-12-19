package com.dku.junseo.hithere.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.domain.usecase.auth.LogoutUseCase
import com.dku.junseo.hithere.domain.usecase.match.RequestMatchUseCase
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
import kotlin.random.Random

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val logoutUseCase: LogoutUseCase,
    private val updateLocationUseCase: UpdateLocationUseCase,
    private val requestMatchUseCase: RequestMatchUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<HomeEvent>()
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    private var locationJob: Job? = null

    fun requestMatch() {
        viewModelScope.launch {
            _state.update { it.copy(isMatching = true) }
            requestMatchUseCase().onSuccess { matched ->
                _state.update { it.copy(isMatching = false, lastMatchSuccess = matched) }
                _events.emit(
                    if (matched) {
                        HomeEvent.MatchFound
                    } else {
                        HomeEvent.MatchNotFound
                    }
                )
            }.onFailure { error ->
                _state.update { it.copy(isMatching = false) }
                _events.emit(HomeEvent.ShowError(error.message ?: "매칭에 실패했습니다"))
            }
        }
    }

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
                // 사용자 마커 생성
                val markers = generateUserMarkers(
                    totalCount = response.nearbyCount,
                    connectedCount = response.existingRoomCount.toInt()
                )

                _state.update {
                    it.copy(
                        nearbyUsersCount = response.nearbyCount,
                        userMarkers = markers
                    )
                }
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

    /**
     * API 응답 데이터로부터 사용자 마커 생성
     * @param totalCount 전체 근처 사용자 수
     * @param connectedCount 이미 연결된 사용자 수
     * @return 생성된 마커 리스트
     */
    private fun generateUserMarkers(totalCount: Int, connectedCount: Int): List<UserMarker> {
        if (totalCount <= 0) return emptyList()

        return List(totalCount) { index ->
            UserMarker(
                // 거리: 0.3 ~ 1.0 사이 랜덤 (너무 중심에 가깝지 않게)
                distance = Random.nextFloat() * 0.7f + 0.3f,
                // 각도: 0 ~ 360도 랜덤
                angle = Random.nextFloat() * 360f,
                // 처음 connectedCount개는 연결된 사용자
                isConnected = index < connectedCount
            )
        }
    }
}

sealed class HomeEvent {
    data class ShowError(val message: String) : HomeEvent()
    object MatchFound : HomeEvent()
    object MatchNotFound : HomeEvent()
}

data class HomeUiState(
    val nearbyUsersCount: Int = 0,
    val userMarkers: List<UserMarker> = emptyList(),
    val isMatching: Boolean = false,
    val lastMatchSuccess: Boolean? = null
)
