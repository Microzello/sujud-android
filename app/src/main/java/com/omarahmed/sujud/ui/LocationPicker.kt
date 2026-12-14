package com.omarahmed.sujud.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.LocationDisabled
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.ComposeMapColorScheme
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.Coordinates
import com.omarahmed.sujud.core.DeviceLocation
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LocationPicker(
    initial: Coordinates?,
    viewModel: SujudViewModel,
    onDismiss: (() -> Unit)?,
    onChosen: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var hasPermission by remember { mutableStateOf(viewModel.hasLocationPermission) }
    var denied by remember { mutableStateOf(false) }
    val start = initial ?: viewModel.lastKnownDeviceLocation()
    val camera = rememberCameraPositionState {
        position = if (start != null) {
            CameraPosition.fromLatLngZoom(LatLng(start.latitude, start.longitude), 13f)
        } else {
            CameraPosition.fromLatLngZoom(LatLng(25.0, 20.0), 1.5f)
        }
    }

    fun locate() = scope.launch {
        if (viewModel.locate() != null) onChosen()
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        viewModel.askedForLocation = true
        hasPermission = results.values.any { it }
        denied = !hasPermission
        if (hasPermission) locate()
    }

    fun useDeviceLocation() {
        if (viewModel.hasLocationPermission) locate() else permission.launch(DeviceLocation.PERMISSIONS)
    }

    LaunchedEffect(Unit) {
        if (initial == null && !viewModel.askedForLocation) useDeviceLocation()
    }
    BackHandler(enabled = onDismiss != null) { onDismiss?.invoke() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.location)) },
                navigationIcon = {
                    if (onDismiss != null) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                        }
                    }
                },
                actions = {
                    if (viewModel.isLocating) {
                        LoadingIndicator(Modifier.padding(horizontal = 12.dp).size(24.dp))
                    } else {
                        IconButton(onClick = ::useDeviceLocation) {
                            Icon(
                                if (denied) Icons.Outlined.LocationDisabled else Icons.Outlined.MyLocation,
                                contentDescription = stringResource(R.string.current_location),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val target = camera.position.target
                    viewModel.choose(Coordinates(target.latitude, target.longitude))
                    onChosen()
                },
                icon = { Icon(Icons.Default.Check, contentDescription = null) },
                text = { Text(stringResource(R.string.set_location)) },
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camera,
                properties = MapProperties(isMyLocationEnabled = hasPermission),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    mapToolbarEnabled = false,
                ),
                contentPadding = PaddingValues(bottom = padding.calculateBottomPadding()),
                mapColorScheme = ComposeMapColorScheme.FOLLOW_SYSTEM,
            )
            CenterPin(isLifted = camera.isMoving, modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun CenterPin(isLifted: Boolean, modifier: Modifier = Modifier) {
    val lift by animateDpAsState(
        targetValue = if (isLifted) 12.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pin",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.size(8.dp, 4.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape))
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .offset(y = -(22.dp + lift))
                .size(44.dp),
        )
    }
}
