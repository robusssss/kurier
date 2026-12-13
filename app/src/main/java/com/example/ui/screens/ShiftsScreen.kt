package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ShiftEntity
import com.example.domain.CourierDateUtils
import com.example.domain.CourierNumberUtils
import com.example.ui.DistanceInputMode
import com.example.ui.ShiftFormState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CourierDatePickerDialog
import com.example.ui.components.CourierTimePickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LargeFieldSelectorButton
import com.example.ui.components.TwoOptionSegmentedToggle
import com.example.ui.theme.CourierTheme
import kotlinx.coroutines.launch

private val QuickPlatformTags = listOf("Bolt", "Wolt", "DPD", "Foodora", "Packeta", "Porucha")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftsScreen(
    formState: ShiftFormState,
    shifts: List<ShiftEntity>,
    onDateChange: (Long) -> Unit,
    onStartTimeChange: (Int) -> Unit,
    onEndTimeChange: (Int) -> Unit,
    onDistanceModeChange: (DistanceInputMode) -> Unit,
    onDirectKmChange: (String) -> Unit,
    onOdoStartChange: (String) -> Unit,
    onOdoEndChange: (String) -> Unit,
    onBaseEarningsChange: (String) -> Unit,
    onTipsChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onAppendTag: (String) -> Unit,
    onSaveShift: () -> Unit,
    onEditShift: (ShiftEntity) -> Unit,
    onCancelEdit: () -> Unit,
    onDeleteShift: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = CourierTheme.semantic
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var shiftPendingDelete by remember { mutableStateOf<ShiftEntity?>(null) }

    if (showDatePicker) {
        CourierDatePickerDialog(
            initialEpochDay = formState.dateEpochDay,
            onDateSelected = onDateChange,
            onDismiss = { showDatePicker = false },
        )
    }
    if (showStartTimePicker) {
        CourierTimePickerDialog(
            title = stringResource(R.string.field_time_from),
            initialMinutesOfDay = formState.startMinutesOfDay,
            onTimeSelected = onStartTimeChange,
            onDismiss = { showStartTimePicker = false },
        )
    }
    if (showEndTimePicker) {
        CourierTimePickerDialog(
            title = stringResource(R.string.field_time_to),
            initialMinutesOfDay = formState.endMinutesOfDay,
            onTimeSelected = onEndTimeChange,
            onDismiss = { showEndTimePicker = false },
        )
    }
    shiftPendingDelete?.let { pending ->
        ConfirmDeleteDialog(
            message = stringResource(R.string.dialog_delete_shift_msg),
            onConfirm = {
                onDeleteShift(pending.id)
                shiftPendingDelete = null
            },
            onDismiss = { shiftPendingDelete = null },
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
                    text = stringResource(R.string.shifts_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Entry / Edit Form Card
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
                        MaterialTheme.colorScheme.primary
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
                                stringResource(R.string.shifts_form_edit)
                            } else {
                                stringResource(R.string.shifts_form_add)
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

                    // Date selector
                    LargeFieldSelectorButton(
                        label = stringResource(R.string.field_date),
                        value = CourierDateUtils.formatSkShortDateWithDay(formState.dateEpochDay),
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = { showDatePicker = true },
                        testTag = "shift_date_button",
                    )

                    // Time FROM and TO
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LargeFieldSelectorButton(
                            label = stringResource(R.string.field_time_from),
                            value = CourierDateUtils.formatMinutesOfDay(formState.startMinutesOfDay),
                            icon = Icons.Rounded.Schedule,
                            onClick = { showStartTimePicker = true },
                            modifier = Modifier.weight(1f),
                            testTag = "shift_start_time_button",
                        )
                        LargeFieldSelectorButton(
                            label = stringResource(R.string.field_time_to),
                            value = CourierDateUtils.formatMinutesOfDay(formState.endMinutesOfDay),
                            icon = Icons.Rounded.Schedule,
                            onClick = { showEndTimePicker = true },
                            modifier = Modifier.weight(1f),
                            testTag = "shift_end_time_button",
                        )
                    }

                    // Auto-calculated duration pill
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.driveContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Vypočítaná dĺžka zmeny",
                                style = MaterialTheme.typography.labelLarge,
                                color = semantic.onDriveContainer,
                            )
                            Text(
                                text = CourierNumberUtils.formatDuration(formState.computedDurationMinutes),
                                style = MaterialTheme.typography.titleMedium,
                                color = semantic.onDriveContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Distance mode toggle: Direct km vs Odometer
                    TwoOptionSegmentedToggle(
                        leftLabel = stringResource(R.string.distance_mode_direct),
                        rightLabel = stringResource(R.string.distance_mode_odometer),
                        isLeftSelected = formState.distanceMode == DistanceInputMode.DIRECT_KM,
                        onSelectLeft = { onDistanceModeChange(DistanceInputMode.DIRECT_KM) },
                        onSelectRight = { onDistanceModeChange(DistanceInputMode.ODOMETER) },
                        leftTestTag = "shift_mode_direct_km",
                        rightTestTag = "shift_mode_odometer",
                    )

                    if (formState.distanceMode == DistanceInputMode.DIRECT_KM) {
                        OutlinedTextField(
                            value = formState.directKmInput,
                            onValueChange = onDirectKmChange,
                            label = { Text(stringResource(R.string.field_distance_km)) },
                            placeholder = { Text("napr. 135,5") },
                            suffix = { Text("km") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Route, contentDescription = null)
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shift_direct_km_input"),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = formState.odoStartInput,
                                onValueChange = onOdoStartChange,
                                label = { Text(stringResource(R.string.field_odo_start)) },
                                placeholder = { Text("184200") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next,
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shift_odo_start_input"),
                            )
                            OutlinedTextField(
                                value = formState.odoEndInput,
                                onValueChange = onOdoEndChange,
                                label = { Text(stringResource(R.string.field_odo_end)) },
                                placeholder = { Text("184320") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next,
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shift_odo_end_input"),
                            )
                        }
                        val calcDist = formState.computedDistanceKm
                        if (calcDist != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.driveContainer,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Vypočítaná vzdialenosť",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = semantic.onDriveContainer,
                                    )
                                    Text(
                                        text = CourierNumberUtils.formatKm(calcDist),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = semantic.onDriveContainer,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // Earnings and Optional Tips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = formState.baseEarningsInput,
                            onValueChange = onBaseEarningsChange,
                            label = { Text(stringResource(R.string.field_base_earnings)) },
                            placeholder = { Text("85,00") },
                            suffix = { Text("€") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("shift_earnings_input"),
                        )
                        OutlinedTextField(
                            value = formState.tipsInput,
                            onValueChange = onTipsChange,
                            label = { Text(stringResource(R.string.field_tips)) },
                            placeholder = { Text("0,00") },
                            suffix = { Text("€") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("shift_tips_input"),
                        )
                    }

                    // Note + quick platform tags
                    OutlinedTextField(
                        value = formState.noteInput,
                        onValueChange = onNoteChange,
                        label = { Text(stringResource(R.string.field_note)) },
                        placeholder = { Text("Bolt, Wolt, DPD, porucha...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Notes, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shift_note_input"),
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickPlatformTags.forEach { tag ->
                            Surface(
                                onClick = { onAppendTag(tag) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "+ $tag",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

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
                        onClick = onSaveShift,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("save_shift_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.profitAccent,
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
                                stringResource(R.string.action_update_shift)
                            } else {
                                stringResource(R.string.action_save_shift)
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
                    text = stringResource(R.string.shifts_list_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${shifts.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (shifts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.WorkHistory,
                    title = stringResource(R.string.shifts_empty_title),
                    hint = stringResource(R.string.shifts_empty_hint),
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        } else {
            items(
                items = shifts,
                key = { it.id },
            ) { shift ->
                ShiftHistoryCard(
                    shift = shift,
                    onEdit = {
                        onEditShift(shift)
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    },
                    onDelete = { shiftPendingDelete = shift },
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
private fun ShiftHistoryCard(
    shift: ShiftEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = CourierTheme.semantic
    val hourly = if (shift.durationMinutes > 0) {
        shift.totalEarningsEur / (shift.durationMinutes / 60.0)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shift_card_${shift.id}"),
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
                        text = CourierDateUtils.formatSkShortDateWithDay(shift.dateEpochDay),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${CourierDateUtils.formatMinutesOfDay(shift.startMinutesOfDay)} – ${CourierDateUtils.formatMinutesOfDay(shift.endMinutesOfDay)} • ${CourierNumberUtils.formatDuration(shift.durationMinutes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.profitContainer,
                ) {
                    Text(
                        text = CourierNumberUtils.formatEuro(shift.totalEarningsEur, signed = true),
                        style = MaterialTheme.typography.titleMedium,
                        color = semantic.onProfitContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Metrics row (blue km + tips/hourly chips)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.driveContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = semantic.driveAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val kmText = if (shift.odometerStartKm != null && shift.odometerEndKm != null) {
                            "${CourierNumberUtils.formatKm(shift.distanceKm)} (${CourierNumberUtils.formatInputDecimal(shift.odometerStartKm, 0)}–${CourierNumberUtils.formatInputDecimal(shift.odometerEndKm, 0)})"
                        } else {
                            CourierNumberUtils.formatKm(shift.distanceKm)
                        }
                        Text(
                            text = kmText,
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.onDriveContainer,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (hourly != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = CourierNumberUtils.formatHourlyEuro(hourly),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (shift.tipsEur > 0.0) {
                Text(
                    text = "Základ: ${CourierNumberUtils.formatEuro(shift.baseEarningsEur)} + prepitné: ${CourierNumberUtils.formatEuro(shift.tipsEur)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (shift.note.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = shift.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // Large, one-hand friendly Edit / Delete action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("edit_shift_${shift.id}"),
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
                        .testTag("delete_shift_${shift.id}"),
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
