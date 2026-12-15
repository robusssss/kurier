package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.AppUpdateEvaluator
import com.example.ui.CourierViewModel
import com.example.ui.components.AppInfoDialog
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.FuelingScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ShiftsScreen
import com.example.ui.theme.KurierTheme

private const val ROUTE_OVERVIEW = "overview"
private const val ROUTE_SHIFTS = "shifts"
private const val ROUTE_FUEL = "fuel"

private data class CourierTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val courierTabs = listOf(
    CourierTab(
        route = ROUTE_OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_overview",
    ),
    CourierTab(
        route = ROUTE_SHIFTS,
        labelRes = R.string.nav_shifts,
        selectedIcon = Icons.Rounded.WorkHistory,
        unselectedIcon = Icons.Outlined.WorkHistory,
        testTag = "nav_tab_shifts",
    ),
    CourierTab(
        route = ROUTE_FUEL,
        labelRes = R.string.nav_fuel,
        selectedIcon = Icons.Rounded.LocalGasStation,
        unselectedIcon = Icons.Outlined.LocalGasStation,
        testTag = "nav_tab_fuel",
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KurierTheme {
                KurierApp()
            }
        }
    }
}

@Composable
fun KurierApp(
    viewModel: CourierViewModel = viewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.checkUpdates() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val snackbarHostState = remember { SnackbarHostState() }
    var showAppInfoDialog by remember { mutableStateOf(false) }

    uiState.updateState.availableRelease?.let { release ->
        UpdateAvailableDialog(
            release = release,
            onDownloadClick = {
                viewModel.dismissUpdateDialog()
                runCatching {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(AppUpdateEvaluator.LATEST_APK_DOWNLOAD_URL),
                    )
                    context.startActivity(intent)
                }
            },
            onDismiss = viewModel::dismissUpdateDialog,
        )
    }

    if (showAppInfoDialog) {
        AppInfoDialog(
            updateState = uiState.updateState,
            onCheckUpdates = viewModel::checkUpdatesManually,
            onDismiss = {
                showAppInfoDialog = false
                viewModel.clearManualUpdateStatus()
            },
        )
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                courierTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(tab.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_OVERVIEW,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ROUTE_OVERVIEW) {
                OverviewScreen(
                    stats = uiState.overviewStats,
                    selectedPeriod = uiState.selectedPeriod,
                    onSelectPeriod = viewModel::selectPeriod,
                    onQuickAddShift = {
                        viewModel.resetShiftForm()
                        navigateToTab(ROUTE_SHIFTS)
                    },
                    onQuickAddFuel = {
                        viewModel.resetFuelForm()
                        navigateToTab(ROUTE_FUEL)
                    },
                    onOpenAppInfo = { showAppInfoDialog = true },
                )
            }
            composable(ROUTE_SHIFTS) {
                ShiftsScreen(
                    formState = uiState.shiftForm,
                    shifts = uiState.shifts,
                    onDateChange = viewModel::updateShiftDate,
                    onStartTimeChange = viewModel::updateShiftStartTime,
                    onEndTimeChange = viewModel::updateShiftEndTime,
                    onDistanceModeChange = viewModel::updateShiftDistanceMode,
                    onDirectKmChange = viewModel::updateShiftDirectKm,
                    onOdoStartChange = viewModel::updateShiftOdoStart,
                    onOdoEndChange = viewModel::updateShiftOdoEnd,
                    onBaseEarningsChange = viewModel::updateShiftBaseEarnings,
                    onTipsChange = viewModel::updateShiftTips,
                    onNoteChange = viewModel::updateShiftNote,
                    onAppendTag = viewModel::appendPlatformTag,
                    onSaveShift = viewModel::saveShift,
                    onEditShift = viewModel::startEditShift,
                    onCancelEdit = viewModel::resetShiftForm,
                    onDeleteShift = viewModel::deleteShift,
                )
            }
            composable(ROUTE_FUEL) {
                val cameraDeniedMsg = stringResource(R.string.camera_permission_denied)
                FuelingScreen(
                    formState = uiState.fuelForm,
                    fuelings = uiState.fuelings,
                    overallConsumptionLPer100Km = uiState.overallConsumptionLPer100Km,
                    onDateChange = viewModel::updateFuelDate,
                    onTimeChange = viewModel::updateFuelTime,
                    onTotalCostChange = viewModel::updateFuelTotalCost,
                    onCalcModeChange = viewModel::updateFuelCalcMode,
                    onPricePerLiterChange = viewModel::updateFuelPricePerLiter,
                    onLitersChange = viewModel::updateFuelLiters,
                    onOdometerChange = viewModel::updateFuelOdometer,
                    onReceiptSelectedFromGallery = viewModel::processReceiptFromGallery,
                    onReceiptCapturedFile = viewModel::processReceiptFromCameraFile,
                    onRemoveReceiptPhoto = viewModel::removeReceiptPhoto,
                    onCameraPermissionDenied = { viewModel.notifyMessage(cameraDeniedMsg) },
                    onSaveFueling = viewModel::saveFueling,
                    onEditFueling = viewModel::startEditFueling,
                    onCancelEdit = viewModel::resetFuelForm,
                    onDeleteFueling = viewModel::deleteFueling,
                )
            }
        }
    }
}
