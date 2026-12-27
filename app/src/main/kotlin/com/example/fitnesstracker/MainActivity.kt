package com.example.fitnesstracker

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitnesstracker.ui.AppBackgroundLayer
import com.example.fitnesstracker.ui.BackgroundCropScreen
import com.example.fitnesstracker.ui.CalendarScreen
import com.example.fitnesstracker.ui.FitnessViewModel
import com.example.fitnesstracker.ui.SettingsScreen
import com.example.fitnesstracker.ui.TodayScreen
import com.example.fitnesstracker.ui.theme.CardBorderGold
import com.example.fitnesstracker.ui.theme.FitnessTrackerTheme
import com.example.fitnesstracker.ui.theme.GoldBright
import com.example.fitnesstracker.ui.theme.GoldMuted
import com.example.fitnesstracker.ui.theme.PureBlack
import java.time.LocalDate

private enum class AppScreen {
    SETTINGS,
    HOME,
    CALENDAR
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as FitnessTrackerApp

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        setContent {
            FitnessTrackerTheme {
                FitnessTrackerRoot(
                    viewModel = viewModel(
                        factory = FitnessViewModel.factory(
                            repository = app.repository,
                            goalsPreferences = app.goalsPreferences,
                            appearancePreferences = app.appearancePreferences
                        )
                    )
                )
            }
        }
    }
}

@Composable
private fun FitnessTrackerRoot(viewModel: FitnessViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var cropCandidatePath by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onPermissionsResult(granted)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.copyPickedBackground(uri) { internalPath ->
                cropCandidatePath = internalPath
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportHistoryCsv(context.contentResolver, uri)
        }
    }

    BackHandler(enabled = cropCandidatePath != null || currentScreen != AppScreen.HOME) {
        val candidate = cropCandidatePath
        if (candidate != null) {
            viewModel.discardTempBackground(candidate)
            cropCandidatePath = null
        } else {
            currentScreen = AppScreen.HOME
        }
    }

    val currentCropPath = cropCandidatePath
    if (currentCropPath != null) {
        val isExistingImage = currentCropPath == uiState.background.imagePath
        BackgroundCropScreen(
            imagePath = currentCropPath,
            initialScale = if (isExistingImage) uiState.background.scale else 1f,
            initialOffsetXFraction = if (isExistingImage) uiState.background.offsetXFraction else 0f,
            initialOffsetYFraction = if (isExistingImage) uiState.background.offsetYFraction else 0f,
            onSave = { scale, offsetX, offsetY ->
                viewModel.saveBackground(currentCropPath, scale, offsetX, offsetY)
                cropCandidatePath = null
            },
            onCancel = {
                viewModel.discardTempBackground(currentCropPath)
                cropCandidatePath = null
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer(config = uiState.background)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ComposeColor.Transparent,
            bottomBar = {
                IconOnlyBottomBar(
                    currentScreen = currentScreen,
                    onSelect = { currentScreen = it }
                )
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (currentScreen) {
                AppScreen.SETTINGS -> SettingsScreen(
                    goals = uiState.goals,
                    hasCustomBackground = uiState.background.imagePath != null,
                    onSaveGoals = viewModel::updateGoals,
                    onChooseBackground = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAdjustBackground = {
                        cropCandidatePath = uiState.background.imagePath
                    },
                    onClearBackground = viewModel::clearBackground,
                    onExportHistory = {
                        csvExportLauncher.launch("fitness-history-${LocalDate.now()}.csv")
                    },
                    onSaved = { currentScreen = AppScreen.HOME },
                    modifier = contentModifier
                )
                AppScreen.HOME -> TodayScreen(
                    uiState = uiState,
                    onRefresh = {
                        if (uiState.hasPermissions) {
                            viewModel.syncNow(showToast = true)
                        } else {
                            permissionLauncher.launch(viewModel.requiredPermissions)
                        }
                    },
                    modifier = contentModifier
                )
                AppScreen.CALENDAR -> CalendarScreen(
                    history = uiState.history,
                    goals = uiState.goals,
                    modifier = contentModifier
                )
            }
        }
    }
}

@Composable
private fun IconOnlyBottomBar(
    currentScreen: AppScreen,
    onSelect: (AppScreen) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PureBlack.copy(alpha = 0.88f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = CardBorderGold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavIcon(
                iconRes = R.drawable.ic_settings,
                contentDescription = "Settings",
                selected = currentScreen == AppScreen.SETTINGS,
                onClick = { onSelect(AppScreen.SETTINGS) }
            )
            BottomNavIcon(
                iconRes = R.drawable.ic_home,
                contentDescription = "Home",
                selected = currentScreen == AppScreen.HOME,
                onClick = { onSelect(AppScreen.HOME) }
            )
            BottomNavIcon(
                iconRes = R.drawable.ic_calendar,
                contentDescription = "Calendar",
                selected = currentScreen == AppScreen.CALENDAR,
                onClick = { onSelect(AppScreen.CALENDAR) }
            )
        }
    }
}

@Composable
private fun BottomNavIcon(
    iconRes: Int,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = if (selected) GoldBright else GoldMuted.copy(alpha = 0.55f),
            modifier = Modifier.size(26.dp)
        )
    }
}
