package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ReceiptMediaManager
import com.example.data.local.FuelingEntity
import com.example.domain.CourierDateUtils
import com.example.domain.CourierNumberUtils
import com.example.ui.FuelCalcMode
import com.example.ui.FuelFormState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CourierDatePickerDialog
import com.example.ui.components.CourierTimePickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LargeFieldSelectorButton
import com.example.ui.components.ReceiptFullscreenZoomDialog
import com.example.ui.components.TwoOptionSegmentedToggle
import com.example.ui.theme.CourierTheme
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun FuelingScreen(
    formState: FuelFormState,
    fuelings: List<FuelingEntity>,
    overallConsumptionLPer100Km: Double?,
    onDateChange: (Long) -> Unit,
    onTimeChange: (Int) -> Unit,
    onTotalCostChange: (String) -> Unit,
    onCalcModeChange: (FuelCalcMode) -> Unit,
    onPricePerLiterChange: (String) -> Unit,
    onLitersChange: (String) -> Unit,
    onOdometerChange: (String) -> Unit,
    onReceiptSelectedFromGallery: (Uri) -> Unit,
    onReceiptCapturedFile: (File) -> Unit,
    onRemoveReceiptPhoto: () -> Unit,
    onCameraPermissionDenied: () -> Unit,
    onSaveFueling: () -> Unit,
    onEditFueling: (FuelingEntity) -> Unit,
    onCancelEdit: () -> Unit,
    onDeleteFueling: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = CourierTheme.semantic
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var fuelingPendingDelete by remember { mutableStateOf<FuelingEntity?>(null) }
    var fullscreenReceiptPath by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null) {
            onReceiptCapturedFile(file)
        } else {
            file?.delete()
        }
    }

    fun launchCameraCapture() {
        val (uri, tempFile) = ReceiptMediaManager.createCameraCaptureUri(context)
        pendingCameraFile = tempFile
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onCameraPermissionDenied()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onReceiptSelectedFromGallery(uri)
        }
    }

    if (showDatePicker) {
        CourierDatePickerDialog(
            initialEpochDay = formState.dateEpochDay,
            onDateSelected = onDateChange,
            onDismiss = { showDatePicker = false },
        )
    }
    if (showTimePicker) {
        CourierTimePickerDialog(
            title = "Čas tankovania",
            initialMinutesOfDay = formState.timeMinutesOfDay,
            onTimeSelected = onTimeChange,
            onDismiss = { showTimePicker = false },
        )
    }
    fuelingPendingDelete?.let { pending ->
        ConfirmDeleteDialog(
            message = stringResource(R.string.dialog_delete_fuel_msg),
            onConfirm = {
                onDeleteFueling(pending.id)
                fuelingPendingDelete = null
            },
            onDismiss = { fuelingPendingDelete = null },
        )
    }
    fullscreenReceiptPath?.let { path ->
        ReceiptFullscreenZoomDialog(
            photoPath = path,
            onDismiss = { fullscreenReceiptPath = null },
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Text(
                    text = stringResource(R.string.fuel_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Average fuel consumption summary card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("fuel_consumption_banner"),
                shape = RoundedCornerShape(18.dp),
                color = semantic.fuelContainer,
                border = BorderStroke(1.dp, semantic.fuelAccent.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.fuelAccent.copy(alpha = 0.16f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = stringResource(R.string.kpi_avg_consumption),
                                tint = semantic.fuelAccent,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.kpi_avg_consumption),
                                style = MaterialTheme.typography.titleSmall,
                                color = semantic.onFuelContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (overallConsumptionLPer100Km != null) {
                                    "Vypočítaná zo záznamov tachometra"
                                } else {
                                    "Zadajte tachometer aspoň pri 2 tankovaniach"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onFuelContainer.copy(alpha = 0.8f),
                            )
                        }
                    }

                    Text(
                        text = overallConsumptionLPer100Km?.let {
                            CourierNumberUtils.formatConsumption(it)
                        } ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        color = semantic.onFuelContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Fueling Form Card
        item {
            val isEditing = formState.editingId != null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isEditing) 2.dp else 1.dp,
                    color = if (isEditing) {
                        semantic.fuelAccent
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isEditing) {
                                stringResource(R.string.fuel_form_edit)
                            } else {
                                stringResource(R.string.fuel_form_add)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isEditing) {
                            OutlinedButton(
                                onClick = onCancelEdit,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_cancel_edit),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(R.string.dialog_cancel))
                            }
                        }
                    }

                    // Date & Time selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LargeFieldSelectorButton(
                            label = stringResource(R.string.field_date),
                            value = CourierDateUtils.formatSkDate(formState.dateEpochDay),
                            icon = Icons.Rounded.CalendarMonth,
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1.1f),
                            testTag = "fuel_date_button",
                        )
                        LargeFieldSelectorButton(
                            label = "Čas",
                            value = CourierDateUtils.formatMinutesOfDay(formState.timeMinutesOfDay),
                            icon = Icons.Rounded.Schedule,
                            onClick = { showTimePicker = true },
                            modifier = Modifier.weight(0.9f),
                            testTag = "fuel_time_button",
                        )
                    }

                    // Receipt OCR buttons directly above "Suma spolu (€)"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    launchCameraCapture()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !formState.isScanningReceipt,
                            modifier = Modifier
                                .weight(1.15f)
                                .heightIn(min = 52.dp)
                                .testTag("fuel_camera_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_take_receipt_photo),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !formState.isScanningReceipt,
                            modifier = Modifier
                                .weight(0.85f)
                                .heightIn(min = 52.dp)
                                .testTag("fuel_gallery_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_pick_receipt_gallery),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Small receipt thumbnail preview + OCR status
                    AnimatedVisibility(
                        visible = formState.isScanningReceipt || formState.receiptPhotoPath != null,
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fuel_form_receipt_preview"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val photoPath = formState.receiptPhotoPath
                                if (photoPath != null) {
                                    Surface(
                                        onClick = { fullscreenReceiptPath = photoPath },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.size(width = 60.dp, height = 76.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            AsyncImage(
                                                model = File(photoPath),
                                                contentDescription = stringResource(R.string.receipt_preview_title),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(10.dp)),
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.size(width = 60.dp, height = 76.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    if (formState.isScanningReceipt) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.receipt_scanning),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = formState.receiptOcrHint ?: stringResource(R.string.receipt_preview_title),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.receipt_tap_to_zoom),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }

                                if (photoPath != null && !formState.isScanningReceipt) {
                                    IconButton(
                                        onClick = onRemoveReceiptPhoto,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.receipt_remove),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Total Cost €
                    OutlinedTextField(
                        value = formState.totalCostInput,
                        onValueChange = onTotalCostChange,
                        label = { Text(stringResource(R.string.field_total_cost)) },
                        placeholder = { Text("napr. 50,00") },
                        suffix = { Text("€") },
                        leadingIcon = {
                            Icon(Icons.Rounded.LocalGasStation, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fuel_total_cost_input"),
                    )

                    if (formState.calcMode != FuelCalcMode.BOTH) {
                        TwoOptionSegmentedToggle(
                            leftLabel = stringResource(R.string.fuel_calc_mode_price),
                            rightLabel = stringResource(R.string.fuel_calc_mode_liters),
                            isLeftSelected = formState.calcMode == FuelCalcMode.BY_PRICE_PER_LITER,
                            onSelectLeft = { onCalcModeChange(FuelCalcMode.BY_PRICE_PER_LITER) },
                            onSelectRight = { onCalcModeChange(FuelCalcMode.BY_LITERS) },
                            leftTestTag = "fuel_mode_price",
                            rightTestTag = "fuel_mode_liters",
                        )
                    }
                    if (formState.calcMode != FuelCalcMode.BY_LITERS) {
                        OutlinedTextField(
                            value = formState.pricePerLiterInput,
                            onValueChange = onPricePerLiterChange,
                            label = { Text(stringResource(R.string.field_price_per_liter)) },
                            placeholder = { Text("napr. 1,589") },
                            suffix = { Text("€/l") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fuel_price_per_liter_input"),
                        )
                    }
                    if (formState.calcMode != FuelCalcMode.BY_PRICE_PER_LITER) {
                        OutlinedTextField(
                            value = formState.litersInput,
                            onValueChange = onLitersChange,
                            label = { Text(stringResource(R.string.field_liters)) },
                            placeholder = { Text("napr. 31,47") },
                            suffix = { Text("l") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fuel_liters_input"),
                        )
                    }
                    if (formState.calculateLiters) {
                        val autoLiters = formState.computedLiters
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.fuelContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Dopočítané litre",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantic.onFuelContainer,
                                )
                                Text(
                                    text = autoLiters?.let { CourierNumberUtils.formatLiters(it) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = semantic.onFuelContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else if (formState.calculatePrice) {
                        val autoPrice = formState.computedPricePerLiter
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.fuelContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Dopočítaná cena za liter",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantic.onFuelContainer,
                                )
                                Text(
                                    text = autoPrice?.let { CourierNumberUtils.formatPricePerLiter(it) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = semantic.onFuelContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Optional odometer for consumption
                    OutlinedTextField(
                        value = formState.odometerInput,
                        onValueChange = onOdometerChange,
                        label = { Text(stringResource(R.string.field_odometer_optional)) },
                        placeholder = { Text("napr. 184520") },
                        suffix = { Text("km") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Speed, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fuel_odometer_input"),
                    )

                    AnimatedVisibility(visible = formState.errorMessage != null) {
                        formState.errorMessage?.let { err ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.lossContainer,
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semantic.onLossContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onSaveFueling,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("save_fuel_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.fuelAccent,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEditing) {
                                stringResource(R.string.action_update_fuel)
                            } else {
                                stringResource(R.string.action_save_fuel)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Chronological List Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.fuel_list_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${fuelings.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (fuelings.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalGasStation,
                    title = stringResource(R.string.fuel_empty_title),
                    hint = stringResource(R.string.fuel_empty_hint),
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        } else {
            items(
                items = fuelings,
                key = { it.id },
            ) { fueling ->
                FuelingHistoryCard(
                    fueling = fueling,
                    onOpenReceipt = { path -> fullscreenReceiptPath = path },
                    onEdit = {
                        onEditFueling(fueling)
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    },
                    onDelete = { fuelingPendingDelete = fueling },
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FuelingHistoryCard(
    fueling: FuelingEntity,
    onOpenReceipt: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = CourierTheme.semantic
    val receiptExists = remember(fueling.receiptPhotoPath) {
        val p = fueling.receiptPhotoPath
        !p.isNullOrBlank() && File(p).exists()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fuel_card_${fueling.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = CourierDateUtils.formatSkDateTime(fueling.dateTimeEpochMillis),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${CourierNumberUtils.formatLiters(fueling.liters)} • ${CourierNumberUtils.formatPricePerLiter(fueling.pricePerLiterEur)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.fuelContainer,
                ) {
                    Text(
                        text = "-${CourierNumberUtils.formatEuro(fueling.totalCostEur)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = semantic.onFuelContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            if (fueling.odometerKm != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.driveContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = semantic.driveAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tachometer: ${CourierNumberUtils.formatKm(fueling.odometerKm)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.onDriveContainer,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (receiptExists && fueling.receiptPhotoPath != null) {
                Surface(
                    onClick = { onOpenReceipt(fueling.receiptPhotoPath) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("fuel_receipt_thumb_${fueling.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = File(fueling.receiptPhotoPath),
                            contentDescription = stringResource(R.string.receipt_preview_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.receipt_attached_badge),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = stringResource(R.string.receipt_tap_to_zoom),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.receipt_tap_to_zoom),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("edit_fuel_${fueling.id}"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_edit))
                }

                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("delete_fuel_${fueling.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = semantic.lossAccent,
                    ),
                    border = BorderStroke(1.dp, semantic.lossAccent.copy(alpha = 0.4f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_delete))
                }
            }
        }
    }
}
