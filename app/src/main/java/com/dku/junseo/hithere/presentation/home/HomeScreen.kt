package com.dku.junseo.hithere.presentation.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dku.junseo.hithere.ui.theme.*
import com.google.android.gms.location.LocationServices
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * 레이더에 표시할 사용자 마커
 * @property distance 중심으로부터의 거리 (0.0 ~ 1.0, 1.0 = 레이더 끝)
 * @property angle 각도 (0 ~ 360도)
 * @property isConnected 이미 연결된 사용자 여부 (true: 초록색, false: 파란색)
 */
data class UserMarker(
    val distance: Float,  // 0.0 ~ 1.0
    val angle: Float,     // 0 ~ 360
    val isConnected: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToProfile: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onStartMatching: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            viewModel.startLocationPolling(fusedLocationClient)
        } else {
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "근처 사용자 수를 보려면 위치 권한이 필요합니다",
                    actionLabel = "설정",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    val intent = Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.ShowError -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                HomeEvent.MatchFound -> {
                    snackbarHostState.showSnackbar(
                        message = "매칭이 완료되었습니다",
                        duration = SnackbarDuration.Short
                    )
                }
                HomeEvent.MatchNotFound -> {
                    snackbarHostState.showSnackbar(
                        message = "현재 매칭 가능한 사용자가 없습니다",
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.startLocationPolling(fusedLocationClient)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    var selectedRadius by remember { mutableStateOf(200) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                },
                navigationIcon = {
                    IconButton(onClick = { /* TODO: Open drawer */ }) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = TextPrimary
                        )
                    }
                    IconButton(onClick = viewModel::onLogoutClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout",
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Radar Animation
                AnimatedRadar(
                    isMatching = uiState.isMatching,
                    userMarkers = uiState.userMarkers
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Nearby Users Count
                Text(
                    text = "근처 활성 사용자: ${uiState.nearbyUsersCount}명",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Radius Selector Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SurfaceDark
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "반경: ${selectedRadius}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Radius Options
                        RadiusSelector(
                            selectedRadius = selectedRadius,
                            onRadiusSelected = {
                                selectedRadius = it
                                // TODO: Update nearby users count
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Matching Button
                Button(
                    onClick = {
                        onStartMatching()
                        viewModel.requestMatch()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = !uiState.isMatching,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary500,
                        contentColor = SurfaceWhite
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isMatching) "매칭 중..." else "매칭 시작하기",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Chat List Button
                OutlinedButton(
                    onClick = onNavigateToChat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Primary400
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.linearGradient(
                            colors = listOf(Primary400, Primary500)
                        )
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "내 채팅 목록",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedRadar(
    isMatching: Boolean,
    userMarkers: List<UserMarker> = emptyList()
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Twinkle animation for star markers
    val twinkle by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle"
    )

    Box(
        modifier = Modifier
            .size(200.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val centerX = size.width / 2
            val centerY = size.height / 2
            val maxRadius = size.minDimension / 2

            // Concentric circles
            for (i in 1..3) {
                val radius = maxRadius * i / 3
                drawCircle(
                    color = Primary500.copy(alpha = 0.1f),
                    radius = radius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Draw user markers (별 모양)
            userMarkers.forEach { marker ->
                val markerAngle = Math.toRadians(marker.angle.toDouble())
                val markerDistance = maxRadius * marker.distance
                val markerX = centerX + (markerDistance * cos(markerAngle)).toFloat()
                val markerY = centerY + (markerDistance * sin(markerAngle)).toFloat()

                val markerColor = if (marker.isConnected) {
                    Color(0xFF28A745) // Success Green
                } else {
                    Primary400 // Blue
                }

                // 입체적인 별 효과 - Outer glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            markerColor.copy(alpha = 0.6f * twinkle),
                            markerColor.copy(alpha = 0f)
                        ),
                        radius = 12f
                    ),
                    radius = 12f,
                    center = Offset(markerX, markerY)
                )

                // Main star body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.8f * twinkle),
                            markerColor.copy(alpha = twinkle),
                            markerColor.copy(alpha = 0.6f * twinkle)
                        ),
                        radius = 8f
                    ),
                    radius = 8f,
                    center = Offset(markerX, markerY)
                )

                // Inner highlight (별처럼 반짝이는 효과)
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f * twinkle),
                    radius = 8.5f,
                    center = Offset(markerX - 1f, markerY - 1f)
                )
            }

            // Radar sweep line (only when matching)
            if (isMatching) {
                val angle = Math.toRadians(rotation.toDouble())
                val endX = centerX + (maxRadius * cos(angle)).toFloat()
                val endY = centerY + (maxRadius * sin(angle)).toFloat()

                drawLine(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Primary500.copy(alpha = 0.8f),
                            Primary500.copy(alpha = 0f)
                        ),
                        center = Offset(centerX, centerY),
                        radius = maxRadius
                    ),
                    start = Offset(centerX, centerY),
                    end = Offset(endX, endY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center point with pulse
            drawCircle(
                color = Primary500,
                radius = 8.dp.toPx() * if (isMatching) pulseScale else 1f,
                center = Offset(centerX, centerY)
            )
        }
    }
}

@Composable
fun RadiusSelector(
    selectedRadius: Int,
    onRadiusSelected: (Int) -> Unit
) {
    val radiusOptions = listOf(100, 200, 300, 500)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        radiusOptions.forEach { radius ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = "${radius}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedRadius == radius) Primary400 else TextSecondary,
                    fontWeight = if (selectedRadius == radius) FontWeight.Bold else FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(8.dp))

                IconButton(
                    onClick = { onRadiusSelected(radius) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selectedRadius == radius) 16.dp else 12.dp)
                            .background(
                                color = if (selectedRadius == radius) Primary500 else TextTertiary,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}
