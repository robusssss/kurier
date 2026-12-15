package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CourierRepository
import com.example.data.GitHubUpdateRepository
import com.example.data.ReceiptMediaManager
import com.example.data.UpdateCheckOutcome
import com.example.data.local.CourierDatabase
import com.example.data.local.FuelingEntity
import com.example.data.local.ShiftEntity
import com.example.domain.CourierCalculators
import com.example.domain.CourierDateUtils
import com.example.domain.CourierNumberUtils
import com.example.domain.GitHubReleaseInfo
import com.example.domain.OverviewStats
import com.example.domain.ParsedReceiptData
import com.example.domain.PeriodFilter
import com.example.domain.ReceiptOcrParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class DistanceInputMode {
    DIRECT_KM,
    ODOMETER,
}

enum class FuelCalcMode {
    BY_PRICE_PER_LITER,
    BY_LITERS,
}

data class ShiftFormState(
    val editingId: Long? = null,
    val dateEpochDay: Long = CourierDateUtils.todayEpochDay(),
    val startMinutesOfDay: Int = 8 * 60,
    val endMinutesOfDay: Int = 16 * 60,
    val distanceMode: DistanceInputMode = DistanceInputMode.DIRECT_KM,
    val directKmInput: String = "",
    val odoStartInput: String = "",
    val odoEndInput: String = "",
    val baseEarningsInput: String = "",
    val tipsInput: String = "",
    val noteInput: String = "",
    val errorMessage: String? = null,
) {
    val computedDurationMinutes: Int
        get() = CourierCalculators.calculateShiftDurationMinutes(startMinutesOfDay, endMinutesOfDay)

    val computedDistanceKm: Double?
        get() = when (distanceMode) {
            DistanceInputMode.DIRECT_KM -> CourierNumberUtils.parseDecimalInput(directKmInput)
            DistanceInputMode.ODOMETER -> {
                val start = CourierNumberUtils.parseDecimalInput(odoStartInput)
                val end = CourierNumberUtils.parseDecimalInput(odoEndInput)
                if (start != null && end != null && end >= start) end - start else null
            }
        }
}

data class FuelFormState(
    val editingId: Long? = null,
    val dateEpochDay: Long = CourierDateUtils.todayEpochDay(),
    val timeMinutesOfDay: Int = CourierDateUtils.currentMinutesOfDay(),
    val totalCostInput: String = "",
    val calcMode: FuelCalcMode = FuelCalcMode.BY_PRICE_PER_LITER,
    val pricePerLiterInput: String = "",
    val litersInput: String = "",
    val odometerInput: String = "",
    val receiptPhotoPath: String? = null,
    val isScanningReceipt: Boolean = false,
    val receiptOcrHint: String? = null,
    val errorMessage: String? = null,
) {
    val computedPricePerLiter: Double?
        get() {
            val total = CourierNumberUtils.parseDecimalInput(totalCostInput)
            return when (calcMode) {
                FuelCalcMode.BY_PRICE_PER_LITER -> CourierNumberUtils.parseDecimalInput(pricePerLiterInput)
                FuelCalcMode.BY_LITERS -> {
                    val liters = CourierNumberUtils.parseDecimalInput(litersInput)
                    if (total != null && liters != null && liters > 0.0) total / liters else null
                }
            }
        }

    val computedLiters: Double?
        get() {
            val total = CourierNumberUtils.parseDecimalInput(totalCostInput)
            return when (calcMode) {
                FuelCalcMode.BY_PRICE_PER_LITER -> {
                    val price = CourierNumberUtils.parseDecimalInput(pricePerLiterInput)
                    if (total != null && price != null && price > 0.0) total / price else null
                }
                FuelCalcMode.BY_LITERS -> CourierNumberUtils.parseDecimalInput(litersInput)
            }
        }
}

data class UpdateUiState(
    val availableRelease: GitHubReleaseInfo? = null,
    val isChecking: Boolean = false,
    val manualStatusMessage: String? = null,
)

data class CourierUiState(
    val selectedPeriod: PeriodFilter = PeriodFilter.TODAY,
    val overviewStats: OverviewStats = CourierCalculators.calculateOverviewStats(
        period = PeriodFilter.TODAY,
        shifts = emptyList(),
        fuelings = emptyList(),
    ),
    val shifts: List<ShiftEntity> = emptyList(),
    val fuelings: List<FuelingEntity> = emptyList(),
    val shiftForm: ShiftFormState = ShiftFormState(),
    val fuelForm: FuelFormState = FuelFormState(),
    val overallConsumptionLPer100Km: Double? = null,
    val statusMessage: String? = null,
    val updateState: UpdateUiState = UpdateUiState(),
)

class CourierViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: CourierRepository by lazy {
        val db = CourierDatabase.getInstance(application)
        CourierRepository(db.shiftDao(), db.fuelingDao())
    }
    private val updateRepository: GitHubUpdateRepository by lazy {
        GitHubUpdateRepository(application)
    }

    private val selectedPeriod = MutableStateFlow(PeriodFilter.TODAY)
    private val shiftFormState = MutableStateFlow(ShiftFormState())
    private val fuelFormState = MutableStateFlow(FuelFormState())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val updateUiState = MutableStateFlow(UpdateUiState())

    init {
        checkUpdatesOnStartup()
    }

    private val formsFlow = combine(
        shiftFormState,
        fuelFormState,
        statusMessage,
        updateUiState,
    ) { shiftForm, fuelForm, msg, update ->
        Quadruple(shiftForm, fuelForm, msg, update)
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    val uiState: StateFlow<CourierUiState> = combine(
        selectedPeriod,
        repository.allShifts,
        repository.allFuelings,
        formsFlow,
    ) { period, shifts, fuelings, forms ->
        val (shiftForm, fuelForm, msg, update) = forms
        val overviewStats = CourierCalculators.calculateOverviewStats(
            period = period,
            shifts = shifts,
            fuelings = fuelings,
        )
        CourierUiState(
            selectedPeriod = period,
            overviewStats = overviewStats,
            shifts = shifts,
            fuelings = fuelings,
            shiftForm = shiftForm,
            fuelForm = fuelForm,
            overallConsumptionLPer100Km = CourierCalculators.calculateAverageConsumption(fuelings),
            statusMessage = msg,
            updateState = update,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CourierUiState(),
    )

    private fun checkUpdatesOnStartup() {
        viewModelScope.launch {
            when (val outcome = updateRepository.checkForUpdates()) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    updateUiState.update { it.copy(availableRelease = outcome.release) }
                }
                UpdateCheckOutcome.UpToDate, UpdateCheckOutcome.Skipped -> Unit
            }
        }
    }

    fun checkUpdatesManually() {
        if (updateUiState.value.isChecking) return
        viewModelScope.launch {
            updateUiState.update { it.copy(isChecking = true, manualStatusMessage = null) }
            when (val outcome = updateRepository.checkForUpdates()) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    updateUiState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = outcome.release,
                            manualStatusMessage = null,
                        )
                    }
                }
                UpdateCheckOutcome.UpToDate -> {
                    updateUiState.update {
                        it.copy(
                            isChecking = false,
                            manualStatusMessage = "Máte najnovšiu verziu aplikácie.",
                        )
                    }
                }
                UpdateCheckOutcome.Skipped -> {
                    // Silent skip when offline or unavailable
                    updateUiState.update {
                        it.copy(isChecking = false, manualStatusMessage = null)
                    }
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        updateUiState.update { it.copy(availableRelease = null) }
    }

    fun acknowledgeReleaseAndClearDialog() {
        updateUiState.value.availableRelease?.let { release ->
            updateRepository.markReleaseSeen(release)
        }
        updateUiState.update { it.copy(availableRelease = null) }
    }

    fun clearManualUpdateStatus() {
        updateUiState.update { it.copy(manualStatusMessage = null) }
    }

    fun selectPeriod(period: PeriodFilter) {
        selectedPeriod.value = period
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun notifyMessage(message: String) {
        statusMessage.value = message
    }

    // --- Shift Form Actions ---
    fun updateShiftDate(epochDay: Long) {
        shiftFormState.update { it.copy(dateEpochDay = epochDay, errorMessage = null) }
    }

    fun updateShiftStartTime(minutesOfDay: Int) {
        shiftFormState.update { it.copy(startMinutesOfDay = minutesOfDay, errorMessage = null) }
    }

    fun updateShiftEndTime(minutesOfDay: Int) {
        shiftFormState.update { it.copy(endMinutesOfDay = minutesOfDay, errorMessage = null) }
    }

    fun updateShiftDistanceMode(mode: DistanceInputMode) {
        shiftFormState.update { it.copy(distanceMode = mode, errorMessage = null) }
    }

    fun updateShiftDirectKm(value: String) {
        shiftFormState.update { it.copy(directKmInput = value, errorMessage = null) }
    }

    fun updateShiftOdoStart(value: String) {
        shiftFormState.update { it.copy(odoStartInput = value, errorMessage = null) }
    }

    fun updateShiftOdoEnd(value: String) {
        shiftFormState.update { it.copy(odoEndInput = value, errorMessage = null) }
    }

    fun updateShiftBaseEarnings(value: String) {
        shiftFormState.update { it.copy(baseEarningsInput = value, errorMessage = null) }
    }

    fun updateShiftTips(value: String) {
        shiftFormState.update { it.copy(tipsInput = value, errorMessage = null) }
    }

    fun updateShiftNote(value: String) {
        shiftFormState.update { it.copy(noteInput = value, errorMessage = null) }
    }

    fun appendPlatformTag(tag: String) {
        shiftFormState.update { current ->
            val trimmed = current.noteInput.trim()
            val updated = when {
                trimmed.isEmpty() -> tag
                trimmed.contains(tag, ignoreCase = true) -> trimmed
                else -> "$tag • $trimmed"
            }
            current.copy(noteInput = updated, errorMessage = null)
        }
    }

    fun startEditShift(shift: ShiftEntity) {
        val useOdo = shift.odometerStartKm != null && shift.odometerEndKm != null
        shiftFormState.value = ShiftFormState(
            editingId = shift.id,
            dateEpochDay = shift.dateEpochDay,
            startMinutesOfDay = shift.startMinutesOfDay,
            endMinutesOfDay = shift.endMinutesOfDay,
            distanceMode = if (useOdo) DistanceInputMode.ODOMETER else DistanceInputMode.DIRECT_KM,
            directKmInput = CourierNumberUtils.formatInputDecimal(shift.distanceKm, 1),
            odoStartInput = shift.odometerStartKm?.let { CourierNumberUtils.formatInputDecimal(it, 1) } ?: "",
            odoEndInput = shift.odometerEndKm?.let { CourierNumberUtils.formatInputDecimal(it, 1) } ?: "",
            baseEarningsInput = CourierNumberUtils.formatInputDecimal(shift.baseEarningsEur, 2),
            tipsInput = if (shift.tipsEur > 0.0) CourierNumberUtils.formatInputDecimal(shift.tipsEur, 2) else "",
            noteInput = shift.note,
        )
    }

    fun resetShiftForm() {
        shiftFormState.value = ShiftFormState(
            dateEpochDay = CourierDateUtils.todayEpochDay(),
        )
    }

    fun saveShift() {
        val form = shiftFormState.value
        val duration = form.computedDurationMinutes
        if (duration <= 0) {
            shiftFormState.update {
                it.copy(errorMessage = "Čas DO nemôže byť rovnaký ako čas OD.")
            }
            return
        }

        val distance: Double
        val odoStart: Double?
        val odoEnd: Double?
        when (form.distanceMode) {
            DistanceInputMode.DIRECT_KM -> {
                val parsed = CourierNumberUtils.parseDecimalInput(form.directKmInput)
                if (parsed == null || parsed < 0.0) {
                    shiftFormState.update {
                        it.copy(errorMessage = "Zadajte platný počet prejdených kilometrov.")
                    }
                    return
                }
                distance = parsed
                odoStart = null
                odoEnd = null
            }
            DistanceInputMode.ODOMETER -> {
                val start = CourierNumberUtils.parseDecimalInput(form.odoStartInput)
                val end = CourierNumberUtils.parseDecimalInput(form.odoEndInput)
                if (start == null || end == null || start < 0.0) {
                    shiftFormState.update {
                        it.copy(errorMessage = "Zadajte počiatočný aj konečný stav tachometra.")
                    }
                    return
                }
                if (end < start) {
                    shiftFormState.update {
                        it.copy(errorMessage = "Konečný stav tachometra musí byť vyšší než počiatočný.")
                    }
                    return
                }
                distance = end - start
                odoStart = start
                odoEnd = end
            }
        }

        val earnings = CourierNumberUtils.parseDecimalInput(form.baseEarningsInput)
        if (earnings == null || earnings < 0.0) {
            shiftFormState.update {
                it.copy(errorMessage = "Zadajte platný denný zárobok v €.")
            }
            return
        }

        val tips = if (form.tipsInput.isBlank()) {
            0.0
        } else {
            val parsedTips = CourierNumberUtils.parseDecimalInput(form.tipsInput)
            if (parsedTips == null || parsedTips < 0.0) {
                shiftFormState.update {
                    it.copy(errorMessage = "Zadajte platnú sumu prepitného alebo pole vymažte.")
                }
                return
            }
            parsedTips
        }

        val isEditing = form.editingId != null
        val entity = ShiftEntity(
            id = form.editingId ?: 0L,
            dateEpochDay = form.dateEpochDay,
            startMinutesOfDay = form.startMinutesOfDay,
            endMinutesOfDay = form.endMinutesOfDay,
            durationMinutes = duration,
            distanceKm = distance,
            odometerStartKm = odoStart,
            odometerEndKm = odoEnd,
            baseEarningsEur = earnings,
            tipsEur = tips,
            note = form.noteInput.trim(),
        )

        viewModelScope.launch {
            repository.saveShift(entity)
            resetShiftForm()
            statusMessage.value = if (isEditing) "Zmena bola upravená" else "Zmena bola uložená"
        }
    }

    fun deleteShift(id: Long) {
        viewModelScope.launch {
            repository.deleteShift(id)
            if (shiftFormState.value.editingId == id) {
                resetShiftForm()
            }
            statusMessage.value = "Zmena bola vymazaná"
        }
    }

    // --- Fueling Form Actions ---
    fun updateFuelDate(epochDay: Long) {
        fuelFormState.update { it.copy(dateEpochDay = epochDay, errorMessage = null) }
    }

    fun updateFuelTime(minutesOfDay: Int) {
        fuelFormState.update { it.copy(timeMinutesOfDay = minutesOfDay, errorMessage = null) }
    }

    fun updateFuelTotalCost(value: String) {
        fuelFormState.update { it.copy(totalCostInput = value, errorMessage = null) }
    }

    fun updateFuelCalcMode(mode: FuelCalcMode) {
        fuelFormState.update { current ->
            when (mode) {
                FuelCalcMode.BY_PRICE_PER_LITER -> {
                    val price = current.computedPricePerLiter
                    current.copy(
                        calcMode = mode,
                        pricePerLiterInput = if (current.pricePerLiterInput.isBlank() && price != null) {
                            CourierNumberUtils.formatInputDecimal(price, 3)
                        } else {
                            current.pricePerLiterInput
                        },
                        errorMessage = null,
                    )
                }
                FuelCalcMode.BY_LITERS -> {
                    val liters = current.computedLiters
                    current.copy(
                        calcMode = mode,
                        litersInput = if (current.litersInput.isBlank() && liters != null) {
                            CourierNumberUtils.formatInputDecimal(liters, 2)
                        } else {
                            current.litersInput
                        },
                        errorMessage = null,
                    )
                }
            }
        }
    }

    fun updateFuelPricePerLiter(value: String) {
        fuelFormState.update { it.copy(pricePerLiterInput = value, errorMessage = null) }
    }

    fun updateFuelLiters(value: String) {
        fuelFormState.update { it.copy(litersInput = value, errorMessage = null) }
    }

    fun updateFuelOdometer(value: String) {
        fuelFormState.update { it.copy(odometerInput = value, errorMessage = null) }
    }

    fun processReceiptFromGallery(uri: Uri) {
        viewModelScope.launch {
            fuelFormState.update { it.copy(isScanningReceipt = true, errorMessage = null) }
            val savedPath = ReceiptMediaManager.persistImageFromUri(getApplication(), uri)
            if (savedPath == null) {
                fuelFormState.update { it.copy(isScanningReceipt = false) }
                statusMessage.value = "Nepodarilo sa načítať vybraný obrázok."
                return@launch
            }
            applyScannedReceiptFile(savedPath)
        }
    }

    fun processReceiptFromCameraFile(tempFile: File) {
        viewModelScope.launch {
            fuelFormState.update { it.copy(isScanningReceipt = true, errorMessage = null) }
            val savedPath = ReceiptMediaManager.persistImageFromFile(getApplication(), tempFile)
            if (savedPath == null) {
                fuelFormState.update { it.copy(isScanningReceipt = false) }
                statusMessage.value = "Nepodarilo sa uložiť fotku z kamery."
                return@launch
            }
            applyScannedReceiptFile(savedPath)
        }
    }

    private suspend fun applyScannedReceiptFile(savedPath: String) {
        fuelFormState.update {
            it.copy(
                receiptPhotoPath = savedPath,
                isScanningReceipt = true,
                receiptOcrHint = null,
            )
        }

        val parsed: ParsedReceiptData = runCatching {
            val rawText = ReceiptMediaManager.recognizeTextFromFile(getApplication(), savedPath)
            ReceiptOcrParser.parse(rawText)
        }.getOrElse {
            ParsedReceiptData()
        }

        val detectedParts = mutableListOf<String>()
        fuelFormState.update { current ->
            var nextDate = current.dateEpochDay
            if (parsed.dateEpochDay != null) {
                nextDate = parsed.dateEpochDay
                detectedParts.add("dátum")
            }

            var nextTotal = current.totalCostInput
            if (parsed.totalCostEur != null) {
                nextTotal = CourierNumberUtils.formatInputDecimal(parsed.totalCostEur, 2)
                detectedParts.add("suma")
            }

            var nextMode = current.calcMode
            var nextPrice = current.pricePerLiterInput
            var nextLiters = current.litersInput

            if (parsed.pricePerLiterEur != null) {
                nextMode = FuelCalcMode.BY_PRICE_PER_LITER
                nextPrice = CourierNumberUtils.formatInputDecimal(parsed.pricePerLiterEur, 3)
                detectedParts.add("cena €/l")
                if (parsed.liters != null) {
                    nextLiters = CourierNumberUtils.formatInputDecimal(parsed.liters, 2)
                }
            } else if (parsed.liters != null) {
                nextMode = FuelCalcMode.BY_LITERS
                nextLiters = CourierNumberUtils.formatInputDecimal(parsed.liters, 2)
                detectedParts.add("litre")
            }

            val hint = if (detectedParts.isNotEmpty()) {
                "Načítané z bločku: ${detectedParts.joinToString(", ")}"
            } else {
                "Bloček uložený – údaje zadajte ručne"
            }

            current.copy(
                dateEpochDay = nextDate,
                totalCostInput = nextTotal,
                calcMode = nextMode,
                pricePerLiterInput = nextPrice,
                litersInput = nextLiters,
                receiptPhotoPath = savedPath,
                isScanningReceipt = false,
                receiptOcrHint = hint,
                errorMessage = null,
            )
        }
    }

    fun removeReceiptPhoto() {
        fuelFormState.update {
            it.copy(
                receiptPhotoPath = null,
                receiptOcrHint = null,
                isScanningReceipt = false,
            )
        }
    }

    fun startEditFueling(fueling: FuelingEntity) {
        fuelFormState.value = FuelFormState(
            editingId = fueling.id,
            dateEpochDay = CourierDateUtils.localMillisToEpochDay(fueling.dateTimeEpochMillis),
            timeMinutesOfDay = CourierDateUtils.localMillisToMinutesOfDay(fueling.dateTimeEpochMillis),
            totalCostInput = CourierNumberUtils.formatInputDecimal(fueling.totalCostEur, 2),
            calcMode = FuelCalcMode.BY_PRICE_PER_LITER,
            pricePerLiterInput = CourierNumberUtils.formatInputDecimal(fueling.pricePerLiterEur, 3),
            litersInput = CourierNumberUtils.formatInputDecimal(fueling.liters, 2),
            odometerInput = fueling.odometerKm?.let { CourierNumberUtils.formatInputDecimal(it, 1) } ?: "",
            receiptPhotoPath = fueling.receiptPhotoPath,
            receiptOcrHint = if (fueling.receiptPhotoPath != null) "Priložený bloček" else null,
        )
    }

    fun resetFuelForm() {
        fuelFormState.value = FuelFormState(
            dateEpochDay = CourierDateUtils.todayEpochDay(),
            timeMinutesOfDay = CourierDateUtils.currentMinutesOfDay(),
        )
    }

    fun saveFueling() {
        val form = fuelFormState.value
        val totalCost = CourierNumberUtils.parseDecimalInput(form.totalCostInput)
        if (totalCost == null || totalCost <= 0.0) {
            fuelFormState.update {
                it.copy(errorMessage = "Zadajte platnú sumu tankovania v €.")
            }
            return
        }

        val pricePerLiter: Double
        val liters: Double
        when (form.calcMode) {
            FuelCalcMode.BY_PRICE_PER_LITER -> {
                val price = CourierNumberUtils.parseDecimalInput(form.pricePerLiterInput)
                if (price == null || price <= 0.0) {
                    fuelFormState.update {
                        it.copy(errorMessage = "Zadajte platnú cenu za liter (€/l).")
                    }
                    return
                }
                pricePerLiter = price
                liters = totalCost / price
            }
            FuelCalcMode.BY_LITERS -> {
                val parsedLiters = CourierNumberUtils.parseDecimalInput(form.litersInput)
                if (parsedLiters == null || parsedLiters <= 0.0) {
                    fuelFormState.update {
                        it.copy(errorMessage = "Zadajte platné množstvo litrov.")
                    }
                    return
                }
                liters = parsedLiters
                pricePerLiter = totalCost / parsedLiters
            }
        }

        val odometer = if (form.odometerInput.isBlank()) {
            null
        } else {
            val parsedOdo = CourierNumberUtils.parseDecimalInput(form.odometerInput)
            if (parsedOdo == null || parsedOdo < 0.0) {
                fuelFormState.update {
                    it.copy(errorMessage = "Zadajte platný stav tachometra alebo pole nechajte prázdne.")
                }
                return
            }
            parsedOdo
        }

        val isEditing = form.editingId != null
        val timestampMillis = CourierDateUtils.combineLocalDateAndTime(
            epochDay = form.dateEpochDay,
            minutesOfDay = form.timeMinutesOfDay,
        )

        val entity = FuelingEntity(
            id = form.editingId ?: 0L,
            dateTimeEpochMillis = timestampMillis,
            totalCostEur = totalCost,
            pricePerLiterEur = pricePerLiter,
            liters = liters,
            odometerKm = odometer,
            receiptPhotoPath = form.receiptPhotoPath,
        )

        viewModelScope.launch {
            repository.saveFueling(entity)
            resetFuelForm()
            statusMessage.value = if (isEditing) "Tankovanie bolo upravené" else "Tankovanie bolo uložené"
        }
    }

    fun deleteFueling(id: Long) {
        val existingPath = uiState.value.fuelings.firstOrNull { it.id == id }?.receiptPhotoPath
        viewModelScope.launch {
            repository.deleteFueling(id)
            ReceiptMediaManager.deleteReceiptFile(existingPath)
            if (fuelFormState.value.editingId == id) {
                resetFuelForm()
            }
            statusMessage.value = "Tankovanie bolo vymazané"
        }
    }
}
