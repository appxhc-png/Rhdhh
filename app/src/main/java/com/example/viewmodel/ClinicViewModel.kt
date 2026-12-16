package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlockedSlot
import com.example.data.Booking
import com.example.data.BookingChannel
import com.example.data.BookingStatus
import com.example.data.BookingWindowRule
import com.example.data.ClinicConfig
import com.example.data.ClinicDataSource
import com.example.data.ClinicService
import com.example.data.ClinicStatus
import com.example.data.ClinicTimeUtils
import com.example.data.DateOpenState
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.GoogleSheetSyncClient
import com.example.data.LocalClinicFallbackStore
import com.example.data.ReservedReleaseState
import com.example.data.ScheduledSlot
import com.example.data.SeatPool
import com.example.data.SlotBlockState
import com.example.data.SlotPeriod
import com.example.data.SupabaseSyncClient
import com.example.data.VisitType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CallTimerState(
    val running: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val startedTimeLabel: String? = null
)

class ClinicViewModel(
    private val repository: ClinicDataSource,
    private val currentUserId: String,
    private val fallbackStore: LocalClinicFallbackStore? = null
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.seedInitialClinicDataIfEmpty(currentUserId)
        }
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                val cfg = (clinicConfigState.value as? UiState.Success)?.data
                if (cfg != null && cfg.autoSyncEnabled && cfg.hasAppsScriptConfigured() && !_isSyncingSheet.value) {
                    syncGoogleSheetInternal(cfg.appsScriptUrl, quiet = true)
                }
            }
        }
    }

    val doctorsState: StateFlow<UiState<List<DoctorProfile>>> = repository.observeDoctors(currentUserId)
        .map<List<DoctorProfile>, UiState<List<DoctorProfile>>> { list ->
            UiState.Success(list.ifEmpty { DoctorProfile.defaultDoctors(currentUserId) })
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing doctors", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load doctors list."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val servicesState: StateFlow<UiState<List<ClinicService>>> = repository.observeClinicServices(currentUserId)
        .map<List<ClinicService>, UiState<List<ClinicService>>> { list ->
            UiState.Success(list.ifEmpty { ClinicService.defaultServices(currentUserId) })
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing clinic services", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load clinic services."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val bookingsState: StateFlow<UiState<List<Booking>>> = repository.observeBookings(currentUserId)
        .map<List<Booking>, UiState<List<Booking>>> { list ->
            val sorted = list.sortedWith(
                compareBy<Booking> { it.slotDate }
                    .thenBy { it.slotMinutes }
                    .thenBy { it.recordedAt?.seconds ?: Long.MAX_VALUE }
            )
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing bookings", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load clinic bookings."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val clinicConfigState: StateFlow<UiState<ClinicConfig>> = repository.observeClinicConfig(currentUserId)
        .map<ClinicConfig, UiState<ClinicConfig>> { loaded ->
            val resolved = fallbackStore?.applyFallback(loaded) ?: loaded
            fallbackStore?.saveLinksSnapshot(resolved)
            UiState.Success(resolved)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing clinic config", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load clinic settings."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val blockedSlotsState: StateFlow<UiState<List<BlockedSlot>>> = repository.observeBlockedSlots(currentUserId)
        .map<List<BlockedSlot>, UiState<List<BlockedSlot>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing blocked slots", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load blocked slots."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val daySchedulesState: StateFlow<UiState<Map<String, DaySchedule>>> = repository.observeDaySchedules(currentUserId)
        .map<List<DaySchedule>, UiState<Map<String, DaySchedule>>> { list ->
            UiState.Success(list.associateBy { it.id.ifEmpty { it.resolvedDocId() } })
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing day schedules", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load clinic schedules."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedDoctorId = MutableStateFlow(DoctorProfile.DEFAULT_PRIMARY_DOCTOR_ID)
    val selectedDoctorId: StateFlow<String> = _selectedDoctorId.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(ClinicTimeUtils.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _channelFilter = MutableStateFlow<BookingChannel?>(null)
    val channelFilter: StateFlow<BookingChannel?> = _channelFilter.asStateFlow()

    private val _callTimer = MutableStateFlow(CallTimerState())
    val callTimer: StateFlow<CallTimerState> = _callTimer.asStateFlow()

    private val _confirmedTokenBooking = MutableStateFlow<Booking?>(null)
    val confirmedTokenBooking: StateFlow<Booking?> = _confirmedTokenBooking.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isTestingSupabase = MutableStateFlow(false)
    val isTestingSupabase: StateFlow<Boolean> = _isTestingSupabase.asStateFlow()

    private val _supabaseStatusMessage = MutableStateFlow<String?>(null)
    val supabaseStatusMessage: StateFlow<String?> = _supabaseStatusMessage.asStateFlow()

    private val _isSyncingSheet = MutableStateFlow(false)
    val isSyncingSheet: StateFlow<Boolean> = _isSyncingSheet.asStateFlow()

    private val _sheetSyncStatus = MutableStateFlow<String?>(null)
    val sheetSyncStatus: StateFlow<String?> = _sheetSyncStatus.asStateFlow()

    private val _lastSheetSyncTime = MutableStateFlow<String?>(null)
    val lastSheetSyncTime: StateFlow<String?> = _lastSheetSyncTime.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var timerJob: Job? = null

    fun isDevicePinRemembered(): Boolean = fallbackStore?.isDevicePinRemembered() ?: false

    fun setDevicePinRemembered(remember: Boolean) {
        fallbackStore?.setDevicePinRemembered(remember)
    }

    fun selectDoctor(doctorId: String) {
        if (doctorId.isNotBlank()) {
            _selectedDoctorId.value = doctorId
        }
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun selectChannelFilter(channel: BookingChannel?) {
        _channelFilter.value = channel
    }

    fun clearConfirmedToken() {
        _confirmedTokenBooking.value = null
    }

    fun consumeFeedbackMessage() {
        _feedbackMessage.value = null
    }

    private fun loadedDoctors(): List<DoctorProfile> =
        (doctorsState.value as? UiState.Success)?.data
            ?.takeIf { it.isNotEmpty() }
            ?: DoctorProfile.defaultDoctors(currentUserId)

    private fun resolveDoctorById(doctorId: String?): DoctorProfile {
        val docs = loadedDoctors()
        val id = doctorId?.takeIf { it.isNotBlank() } ?: _selectedDoctorId.value
        return docs.firstOrNull { it.id == id } ?: docs.first()
    }

    fun startCallTimer() {
        if (_callTimer.value.running) return
        val startLabel = _callTimer.value.startedTimeLabel ?: ClinicTimeUtils.currentTimeWithSeconds()
        _callTimer.update {
            it.copy(
                running = true,
                startedTimeLabel = startLabel
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _callTimer.update { state ->
                    if (state.running) state.copy(elapsedSeconds = state.elapsedSeconds + 1L) else state
                }
            }
        }
    }

    fun stopCallTimer() {
        timerJob?.cancel()
        timerJob = null
        _callTimer.update { it.copy(running = false) }
    }

    fun resetCallTimer() {
        timerJob?.cancel()
        timerJob = null
        _callTimer.value = CallTimerState()
    }

    // ---- Doctors & Services Management (Tab 1) ----

    fun saveDoctorProfile(doctor: DoctorProfile, onSuccess: () -> Unit = {}) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val isNew = doctor.id.isBlank()
            val nextOrder = if (isNew) loadedDoctors().size.toLong() else doctor.sortOrder
            val res = repository.saveDoctorProfile(currentUserId, doctor.copy(sortOrder = nextOrder))
            _isSaving.value = false
            res.fold(
                onSuccess = { saved ->
                    _feedbackMessage.value = if (isNew) {
                        "Added ${saved.name} to Apex Health Care"
                    } else {
                        "Updated ${saved.name}"
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to save doctor profile."
                }
            )
        }
    }

    fun toggleDoctorActive(doctor: DoctorProfile, active: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleDoctorActive(currentUserId, doctor.id, active)
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = if (active) {
                        "${doctor.name} marked Active"
                    } else {
                        "${doctor.name} marked Unavailable"
                    }
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to update doctor status."
                }
            )
        }
    }

    fun deleteDoctorProfile(doctor: DoctorProfile) {
        val docs = loadedDoctors()
        if (docs.size <= 1) {
            _feedbackMessage.value = "At least one doctor must remain in Apex Health Care."
            return
        }
        viewModelScope.launch {
            val res = repository.deleteDoctorProfile(currentUserId, doctor.id)
            res.fold(
                onSuccess = {
                    if (_selectedDoctorId.value == doctor.id) {
                        val fallback = docs.firstOrNull { it.id != doctor.id }
                        if (fallback != null) _selectedDoctorId.value = fallback.id
                    }
                    _feedbackMessage.value = "Removed ${doctor.name}"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to remove doctor."
                }
            )
        }
    }

    fun saveClinicService(service: ClinicService, onSuccess: () -> Unit = {}) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val currentList = (servicesState.value as? UiState.Success)?.data.orEmpty()
            val isNew = service.id.isBlank()
            val nextOrder = if (isNew) currentList.size.toLong() else service.sortOrder
            val res = repository.saveClinicService(currentUserId, service.copy(sortOrder = nextOrder))
            _isSaving.value = false
            res.fold(
                onSuccess = { saved ->
                    _feedbackMessage.value = if (isNew) {
                        "Added service: ${saved.title}"
                    } else {
                        "Updated ${saved.title}"
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to save clinical service."
                }
            )
        }
    }

    fun toggleServiceAvailable(service: ClinicService, available: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleServiceAvailable(currentUserId, service.id, available)
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = if (available) {
                        "${service.title} is now Active"
                    } else {
                        "${service.title} marked Temporarily Unavailable"
                    }
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to update service status."
                }
            )
        }
    }

    fun deleteClinicService(service: ClinicService) {
        viewModelScope.launch {
            val res = repository.deleteClinicService(currentUserId, service.id)
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Removed service ${service.title}"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to remove service."
                }
            )
        }
    }

    fun saveMasterClinicHours(
        morningHours: String,
        eveningHours: String,
        clinicStatus: ClinicStatus
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val currentCfg = (clinicConfigState.value as? UiState.Success)?.data
                ?: ClinicConfig(userId = currentUserId)
            val res = repository.saveMasterClinicHours(
                userId = currentUserId,
                currentConfig = currentCfg,
                morningHours = morningHours,
                eveningHours = eveningHours,
                clinicStatus = clinicStatus
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Apex Health Care hours updated (${clinicStatus.labelEn})"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to update clinic hours."
                }
            )
        }
    }

    // ---- Bookings Management (Tab 2) ----

    fun createBooking(
        doctorId: String = _selectedDoctorId.value,
        doctorName: String? = null,
        patientName: String,
        patientPhone: String,
        patientAge: String?,
        visitType: VisitType,
        lastVisitDate: String?,
        channel: BookingChannel,
        slotDate: String,
        slotTimeLabel: String,
        slotMinutes: Long,
        recordedTimeLabel: String,
        callDurationSeconds: Long,
        formReference: String?,
        visitReason: String?,
        seatPool: SeatPool = if (channel == BookingChannel.RESERVED_SEAT) SeatPool.RESERVED else SeatPool.STANDARD,
        showTokenSlipOnSuccess: Boolean = false,
        onSuccess: (Booking) -> Unit = {}
    ) {
        if (_isSaving.value) return
        val resolvedDoc = resolveDoctorById(doctorId)
        val finalDoctorId = resolvedDoc.id
        val finalDoctorName = doctorName?.trim()?.takeIf { it.isNotEmpty() } ?: resolvedDoc.name
        viewModelScope.launch {
            _isSaving.value = true
            val existingForDoctorAndDate = (bookingsState.value as? UiState.Success)?.data
                .orEmpty()
                .filter { it.slotDate == slotDate && it.resolvedDoctorId() == finalDoctorId }
            val tokenNumber = ClinicTimeUtils.nextTokenNumberForDate(existingForDoctorAndDate)

            val result = repository.createBooking(
                userId = currentUserId,
                doctorId = finalDoctorId,
                doctorName = finalDoctorName,
                tokenNumber = tokenNumber,
                patientName = patientName,
                patientPhone = patientPhone,
                patientAge = patientAge,
                visitType = visitType,
                lastVisitDate = lastVisitDate,
                channel = channel,
                slotDate = slotDate,
                slotTimeLabel = slotTimeLabel,
                slotMinutes = slotMinutes,
                recordedTimeLabel = recordedTimeLabel,
                callDurationSeconds = callDurationSeconds,
                formReference = formReference,
                visitReason = visitReason,
                seatPool = seatPool
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { booking ->
                    if (channel == BookingChannel.PHONE_CALL) {
                        resetCallTimer()
                    }
                    _selectedDoctorId.value = finalDoctorId
                    _selectedDateKey.value = slotDate
                    val cfg = (clinicConfigState.value as? UiState.Success)?.data
                    if (cfg != null && cfg.hasSupabaseConfigured()) {
                        viewModelScope.launch { SupabaseSyncClient.pushBookingBestEffort(cfg, booking) }
                    }
                    if (cfg != null && cfg.hasAppsScriptConfigured() && channel != BookingChannel.GOOGLE_FORM) {
                        viewModelScope.launch {
                            GoogleSheetSyncClient.pushBookingToSheet(cfg.appsScriptUrl, booking)
                        }
                    }
                    if (showTokenSlipOnSuccess) {
                        _confirmedTokenBooking.value = booking
                    } else {
                        _feedbackMessage.value = "Token ${booking.tokenNumber} recorded for $finalDoctorName ($slotTimeLabel)"
                    }
                    onSuccess(booking)
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Failed to confirm booking."
                }
            )
        }
    }

    fun updateBookingStatus(booking: Booking, newStatus: BookingStatus) {
        if (booking.statusEnum().terminal) {
            _feedbackMessage.value = "Completed or cancelled bookings are locked."
            return
        }
        viewModelScope.launch {
            val result = repository.updateBookingStatus(
                userId = currentUserId,
                bookingId = booking.id,
                newStatus = newStatus
            )
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "${booking.tokenNumber} (${booking.patientName}) → ${newStatus.displayLabel}"
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to update status."
                }
            )
        }
    }

    fun updateBookingDetails(
        bookingId: String,
        doctorId: String? = null,
        doctorName: String? = null,
        patientName: String,
        patientPhone: String,
        patientAge: String,
        visitType: VisitType,
        lastVisitDate: String,
        slotDate: String,
        slotTimeLabel: String,
        slotMinutes: Long,
        formReference: String,
        visitReason: String,
        onSuccess: () -> Unit
    ) {
        if (_isSaving.value) return
        val resolvedDoc = doctorId?.let { resolveDoctorById(it) }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateBookingDetails(
                userId = currentUserId,
                bookingId = bookingId,
                doctorId = resolvedDoc?.id ?: doctorId,
                doctorName = doctorName?.takeIf { it.isNotBlank() } ?: resolvedDoc?.name,
                patientName = patientName,
                patientPhone = patientPhone,
                patientAge = patientAge,
                visitType = visitType,
                lastVisitDate = lastVisitDate,
                slotDate = slotDate,
                slotTimeLabel = slotTimeLabel,
                slotMinutes = slotMinutes,
                formReference = formReference,
                visitReason = visitReason
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Appointment updated to $slotTimeLabel"
                    onSuccess()
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to update booking."
                }
            )
        }
    }

    fun deleteBooking(booking: Booking) {
        viewModelScope.launch {
            val result = repository.deleteBooking(currentUserId, booking.id)
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Removed ${booking.tokenNumber} (${booking.patientName})"
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to delete booking."
                }
            )
        }
    }

    fun rescheduleBooking(
        booking: Booking,
        newSlotDate: String,
        newSlotTimeLabel: String,
        newSlotMinutes: Long,
        onSuccess: () -> Unit = {}
    ) {
        if (booking.statusEnum().terminal) {
            _feedbackMessage.value = "Completed or cancelled bookings cannot be rescheduled."
            return
        }
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.rescheduleBooking(
                userId = currentUserId,
                bookingId = booking.id,
                newSlotDate = newSlotDate,
                newSlotTimeLabel = newSlotTimeLabel,
                newSlotMinutes = newSlotMinutes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _selectedDateKey.value = newSlotDate
                    val readableDate = ClinicTimeUtils.formatDateKeyReadable(newSlotDate)
                    _feedbackMessage.value = "Rescheduled ${booking.patientName} to $newSlotTimeLabel ($readableDate)"
                    onSuccess()
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to reschedule booking."
                }
            )
        }
    }

    fun swapBookingOrder(first: Booking, second: Booking) {
        if (first.statusEnum().terminal || second.statusEnum().terminal) {
            _feedbackMessage.value = "Only active waiting patients can be reordered."
            return
        }
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.swapBookingSlots(currentUserId, first, second)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Swapped ${first.patientName} ↔ ${second.patientName}"
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to reorder queue."
                }
            )
        }
    }

    fun showFeedbackMessage(message: String) {
        _feedbackMessage.value = message
    }

    fun toggleBlockedSlot(slotDate: String, slotMinutes: Long, currentlyBlocked: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleBlockedSlot(
                userId = currentUserId,
                slotDate = slotDate,
                slotMinutes = slotMinutes,
                currentlyBlocked = currentlyBlocked
            )
            result.fold(
                onSuccess = {
                    val label = ClinicTimeUtils.formatMinutesLabel(slotMinutes.toInt())
                    _feedbackMessage.value = if (currentlyBlocked) {
                        "$label reopened for patients"
                    } else {
                        "$label blocked by Clinic Admin"
                    }
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to update slot availability."
                }
            )
        }
    }

    fun saveClinicConfig(
        clinicName: String,
        doctorName: String,
        specialty: String,
        clinicPhone: String,
        googleFormUrl: String,
        clinicHoursLabel: String,
        slotDurationMinutes: Long,
        clinicStatus: ClinicStatus,
        bookingShareUrl: String,
        whatsappChannelUrl: String,
        appsScriptUrl: String,
        autoSyncEnabled: Boolean,
        supabaseUrl: String,
        supabaseAnonKey: String
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val currentCfg = (clinicConfigState.value as? UiState.Success)?.data
                ?: ClinicConfig(userId = currentUserId)
            val result = repository.saveClinicConfig(
                userId = currentUserId,
                clinicName = clinicName,
                doctorName = doctorName,
                specialty = specialty,
                clinicPhone = clinicPhone,
                googleFormUrl = googleFormUrl,
                clinicHoursLabel = clinicHoursLabel,
                slotDurationMinutes = slotDurationMinutes,
                clinicStatus = clinicStatus,
                morningHours = currentCfg.morningHours,
                eveningHours = currentCfg.eveningHours,
                bookingShareUrl = bookingShareUrl,
                whatsappChannelUrl = whatsappChannelUrl,
                appsScriptUrl = appsScriptUrl,
                autoSyncEnabled = autoSyncEnabled,
                supabaseUrl = supabaseUrl,
                supabaseAnonKey = supabaseAnonKey
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    fallbackStore?.saveLinksSnapshot(
                        ClinicConfig(
                            userId = currentUserId,
                            clinicName = clinicName.trim(),
                            doctorName = doctorName.trim(),
                            specialty = specialty.trim(),
                            clinicPhone = clinicPhone.trim(),
                            googleFormUrl = googleFormUrl.trim(),
                            clinicHoursLabel = clinicHoursLabel.trim(),
                            morningHours = currentCfg.morningHours,
                            eveningHours = currentCfg.eveningHours,
                            slotDurationMinutes = slotDurationMinutes,
                            clinicStatus = clinicStatus.wireValue,
                            bookingShareUrl = bookingShareUrl.trim(),
                            whatsappChannelUrl = whatsappChannelUrl.trim(),
                            appsScriptUrl = appsScriptUrl.trim(),
                            autoSyncEnabled = autoSyncEnabled,
                            supabaseUrl = supabaseUrl.trim(),
                            supabaseAnonKey = supabaseAnonKey.trim()
                        )
                    )
                    _feedbackMessage.value = "Apex Health Care links & Google Sheet sync settings saved"
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to save settings."
                }
            )
        }
    }

    fun syncGoogleSheetNow(appsScriptUrlOverride: String? = null) {
        if (_isSyncingSheet.value) return
        val cfg = (clinicConfigState.value as? UiState.Success)?.data
        val targetUrl = appsScriptUrlOverride?.trim()?.takeIf { it.isNotEmpty() }
            ?: cfg?.appsScriptUrl?.trim().orEmpty()
        if (!GoogleSheetSyncClient.isValidWebAppUrl(targetUrl)) {
            val msg = "Enter a valid https:// Google Apps Script Web App URL first."
            _sheetSyncStatus.value = msg
            _feedbackMessage.value = msg
            return
        }
        viewModelScope.launch {
            syncGoogleSheetInternal(targetUrl, quiet = false)
        }
    }

    private suspend fun syncGoogleSheetInternal(targetUrl: String, quiet: Boolean) {
        _isSyncingSheet.value = true
        if (!quiet) _sheetSyncStatus.value = "Syncing with Google Sheet…"
        val fetchResult = GoogleSheetSyncClient.fetchBookingsFromSheet(targetUrl)
        if (fetchResult.isFailure) {
            _isSyncingSheet.value = false
            val msg = fetchResult.exceptionOrNull()?.localizedMessage
                ?: "Unable to reach Google Sheet Web App — local data remains safe."
            _sheetSyncStatus.value = msg
            if (!quiet) _feedbackMessage.value = msg
            return
        }

        val incoming = fetchResult.getOrDefault(emptyList())
        val docs = loadedDoctors()
        val fallbackDoc = resolveDoctorById(_selectedDoctorId.value)
        val currentBookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
        val existingRefs = currentBookings.mapNotNull { it.formReference?.trim()?.lowercase() }.toMutableSet()
        val existingSignatures = currentBookings.map {
            "${it.slotDate}|${it.resolvedDoctorId()}|${it.patientPhone.filter { c -> c.isDigit() }.takeLast(10)}|${it.patientName.trim().lowercase()}"
        }.toMutableSet()

        var importedCount = 0
        incoming.forEach { item ->
            val incomingDocId = item.doctorId?.trim().orEmpty()
            val incomingDocName = item.doctorName?.trim().orEmpty()
            val matchedDoc = when {
                incomingDocId.isNotBlank() -> docs.firstOrNull { it.id.equals(incomingDocId, ignoreCase = true) }
                incomingDocName.isNotBlank() -> docs.firstOrNull {
                    it.name.contains(incomingDocName, ignoreCase = true) ||
                        incomingDocName.contains(it.name.removePrefix("Dr. ").trim(), ignoreCase = true)
                }
                else -> null
            } ?: fallbackDoc

            val refKey = item.externalRef.trim().lowercase()
            val sigKey = "${item.slotDate}|${matchedDoc.id}|${item.patientPhone.filter { c -> c.isDigit() }.takeLast(10)}|${item.patientName.trim().lowercase()}"
            if (!existingRefs.contains(refKey) && !existingSignatures.contains(sigKey)) {
                val existingForDocAndDate = currentBookings.filter {
                    it.slotDate == item.slotDate && it.resolvedDoctorId() == matchedDoc.id
                }
                val nextToken = String.format(java.util.Locale.US, "T-%02d", existingForDocAndDate.size + importedCount + 1)
                val res = repository.createBooking(
                    userId = currentUserId,
                    doctorId = matchedDoc.id,
                    doctorName = matchedDoc.name,
                    tokenNumber = nextToken,
                    patientName = item.patientName,
                    patientPhone = item.patientPhone,
                    patientAge = item.patientAge,
                    visitType = item.visitType,
                    lastVisitDate = item.lastVisitDate,
                    channel = item.channel,
                    slotDate = item.slotDate,
                    slotTimeLabel = item.slotTimeLabel,
                    slotMinutes = item.slotMinutes,
                    recordedTimeLabel = ClinicTimeUtils.currentTimeWithSeconds(),
                    callDurationSeconds = 0L,
                    formReference = item.externalRef,
                    visitReason = item.visitReason,
                    seatPool = item.seatPool
                )
                if (res.isSuccess) {
                    importedCount++
                    existingRefs.add(refKey)
                    existingSignatures.add(sigKey)
                }
            }
        }

        val syncedAt = ClinicTimeUtils.currentTimeWithSeconds()
        _lastSheetSyncTime.value = syncedAt
        _isSyncingSheet.value = false
        val summary = if (importedCount > 0) {
            "Synced at $syncedAt — imported $importedCount new Google Form booking(s)."
        } else {
            "Up to date ($syncedAt) — ${incoming.size} row(s) checked in Google Sheet."
        }
        _sheetSyncStatus.value = summary
        if (!quiet || importedCount > 0) {
            _feedbackMessage.value = summary
        }
    }

    fun testAndSyncSupabase(supabaseUrl: String, supabaseAnonKey: String) {
        if (_isTestingSupabase.value) return
        viewModelScope.launch {
            _isTestingSupabase.value = true
            _supabaseStatusMessage.value = "Testing connection to Supabase…"
            val testResult = SupabaseSyncClient.testConnection(supabaseUrl, supabaseAnonKey)
            if (testResult.isFailure) {
                _isTestingSupabase.value = false
                val msg = testResult.exceptionOrNull()?.localizedMessage
                    ?: "Offline or unreachable — using local & cloud fallback cache."
                _supabaseStatusMessage.value = msg
                _feedbackMessage.value = msg
                return@launch
            }
            val schedules = (daySchedulesState.value as? UiState.Success)?.data?.values?.toList().orEmpty()
            val bookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
            val syncResult = SupabaseSyncClient.syncAllToSupabase(
                supabaseUrl = supabaseUrl,
                anonKey = supabaseAnonKey,
                schedules = schedules,
                bookings = bookings
            )
            _isTestingSupabase.value = false
            syncResult.fold(
                onSuccess = { msg ->
                    _supabaseStatusMessage.value = msg
                    _feedbackMessage.value = msg
                },
                onFailure = { error ->
                    val msg = error.localizedMessage ?: "Supabase sync failed; offline fallback active."
                    _supabaseStatusMessage.value = msg
                    _feedbackMessage.value = msg
                }
            )
        }
    }

    // ---- Per-Doctor Schedule Management (Tab 3) ----

    private fun currentScheduleFor(doctorId: String, dateKey: String): DaySchedule {
        val map = (daySchedulesState.value as? UiState.Success)?.data.orEmpty()
        val config = (clinicConfigState.value as? UiState.Success)?.data
            ?: ClinicConfig(userId = currentUserId)
        val doctor = resolveDoctorById(doctorId)
        return ClinicTimeUtils.resolveDaySchedule(dateKey, map, config, doctor)
            .let { sched ->
                if (sched.doctorId.isBlank()) {
                    sched.copy(
                        id = DaySchedule.compositeKey(doctor.id, dateKey),
                        doctorId = doctor.id
                    )
                } else {
                    sched
                }
            }
    }

    private fun persistDaySchedule(schedule: DaySchedule, successMessage: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDaySchedule(currentUserId, schedule)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    val cfg = (clinicConfigState.value as? UiState.Success)?.data
                    if (cfg != null && cfg.hasSupabaseConfigured()) {
                        viewModelScope.launch { SupabaseSyncClient.pushDayScheduleBestEffort(cfg, schedule) }
                    }
                    _feedbackMessage.value = successMessage
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to save schedule."
                }
            )
        }
    }

    fun addClinicDate(doctorId: String, dateKey: String) {
        val doctor = resolveDoctorById(doctorId)
        val compositeKey = DaySchedule.compositeKey(doctor.id, dateKey)
        val existing = (daySchedulesState.value as? UiState.Success)?.data?.get(compositeKey)
        _selectedDoctorId.value = doctor.id
        _selectedDateKey.value = dateKey
        if (existing != null) {
            if (existing.openStateEnum() == DateOpenState.CLOSED) {
                persistDaySchedule(
                    schedule = existing.copy(openState = DateOpenState.OPEN.wireValue),
                    successMessage = "${doctor.name} • ${ClinicTimeUtils.formatDateKeyReadable(dateKey)} reopened"
                )
            } else {
                _feedbackMessage.value = "${ClinicTimeUtils.formatDateKeyReadable(dateKey)} selected for ${doctor.name}"
            }
            return
        }
        val config = (clinicConfigState.value as? UiState.Success)?.data
            ?: ClinicConfig(userId = currentUserId)
        val fresh = ClinicTimeUtils.resolveDaySchedule(dateKey, emptyMap(), config, doctor)
        persistDaySchedule(
            schedule = fresh,
            successMessage = "Added ${ClinicTimeUtils.formatDateKeyReadable(dateKey)} for ${doctor.name} (${fresh.slots.size} slots)"
        )
    }

    fun toggleDateOpenState(doctorId: String, dateKey: String, openForBooking: Boolean) {
        val current = currentScheduleFor(doctorId, dateKey)
        val newState = if (openForBooking) DateOpenState.OPEN else DateOpenState.CLOSED
        val label = if (openForBooking) "Open for Booking" else "Doctor Leave / Cancelled"
        persistDaySchedule(
            schedule = current.copy(openState = newState.wireValue),
            successMessage = "${ClinicTimeUtils.formatDateKeyReadable(dateKey)} marked $label"
        )
    }

    fun saveDateCustomNote(doctorId: String, dateKey: String, note: String) {
        val current = currentScheduleFor(doctorId, dateKey)
        val clean = note.trim().take(160)
        persistDaySchedule(
            schedule = current.copy(customNote = clean),
            successMessage = if (clean.isEmpty()) "Date note cleared" else "Note saved: $clean"
        )
    }

    fun updateBookingWindowRule(doctorId: String, dateKey: String, rule: BookingWindowRule) {
        val current = currentScheduleFor(doctorId, dateKey)
        persistDaySchedule(
            schedule = current.copy(bookingWindowRule = rule.wireValue),
            successMessage = "${ClinicTimeUtils.formatDateKeyReadable(dateKey)} window set to ${rule.labelEn}"
        )
    }

    fun updateSeatLimits(doctorId: String, dateKey: String, standardLimit: Long, reservedQuota: Long) {
        val current = currentScheduleFor(doctorId, dateKey)
        val cleanStd = standardLimit.coerceIn(0L, 96L)
        val cleanRes = reservedQuota.coerceIn(0L, 50L)
        persistDaySchedule(
            schedule = current.copy(
                standardSeatLimit = cleanStd,
                reservedSeatQuota = cleanRes
            ),
            successMessage = "Saved seat limits: $cleanStd Standard + $cleanRes Reserved"
        )
    }

    fun toggleReservedSeatsRelease(doctorId: String, dateKey: String, releaseToPatients: Boolean) {
        val current = currentScheduleFor(doctorId, dateKey)
        val nextState = if (releaseToPatients) ReservedReleaseState.RELEASED else ReservedReleaseState.LOCKED
        persistDaySchedule(
            schedule = current.copy(reservedReleaseState = nextState.wireValue),
            successMessage = if (releaseToPatients) {
                "Reserved seats unlocked for ${ClinicTimeUtils.formatDateKeyReadable(dateKey)}"
            } else {
                "Reserved seats locked for Staff/Admin use only"
            }
        )
    }

    fun generateSlotsForDate(
        doctorId: String,
        dateKey: String,
        morningStartMinutes: Long,
        morningEndMinutes: Long,
        eveningStartMinutes: Long,
        eveningEndMinutes: Long,
        slotDurationMinutes: Long
    ) {
        val current = currentScheduleFor(doctorId, dateKey)
        val generated = ClinicTimeUtils.generateSlotsFromTimings(
            morningStartMinutes = morningStartMinutes,
            morningEndMinutes = morningEndMinutes,
            eveningStartMinutes = eveningStartMinutes,
            eveningEndMinutes = eveningEndMinutes,
            durationMinutes = slotDurationMinutes
        )
        if (generated.isEmpty()) {
            _feedbackMessage.value = "Set at least one valid Morning or Evening time range."
            return
        }
        persistDaySchedule(
            schedule = current.copy(
                morningStartMinutes = morningStartMinutes,
                morningEndMinutes = morningEndMinutes,
                eveningStartMinutes = eveningStartMinutes,
                eveningEndMinutes = eveningEndMinutes,
                slotDurationMinutes = slotDurationMinutes,
                slots = generated
            ),
            successMessage = "Generated ${generated.size} slots (${slotDurationMinutes}m) for ${ClinicTimeUtils.formatDateKeyReadable(dateKey)}"
        )
    }

    fun shiftAllTimingsForDate(doctorId: String, dateKey: String, deltaMinutes: Long) {
        if (deltaMinutes == 0L || _isSaving.value) return
        val doctor = resolveDoctorById(doctorId)
        val current = currentScheduleFor(doctor.id, dateKey)
        val shiftedMorningStart = if (current.morningStartMinutes < current.morningEndMinutes) {
            (current.morningStartMinutes + deltaMinutes).coerceIn(0L, 1420L)
        } else current.morningStartMinutes
        val shiftedMorningEnd = if (current.morningStartMinutes < current.morningEndMinutes) {
            (current.morningEndMinutes + deltaMinutes).coerceIn(shiftedMorningStart + 10L, 1439L)
        } else current.morningEndMinutes
        val shiftedEveningStart = if (current.eveningStartMinutes < current.eveningEndMinutes) {
            (current.eveningStartMinutes + deltaMinutes).coerceIn(0L, 1420L)
        } else current.eveningStartMinutes
        val shiftedEveningEnd = if (current.eveningStartMinutes < current.eveningEndMinutes) {
            (current.eveningEndMinutes + deltaMinutes).coerceIn(shiftedEveningStart + 10L, 1439L)
        } else current.eveningEndMinutes

        val shiftedSlots = current.slots.map { slot ->
            val nextMins = (slot.minutes + deltaMinutes).coerceIn(0L, 1439L)
            slot.copy(
                minutes = nextMins,
                label = ClinicTimeUtils.formatMinutesLabel(nextMins.toInt())
            )
        }
        val updatedSchedule = current.copy(
            morningStartMinutes = shiftedMorningStart,
            morningEndMinutes = shiftedMorningEnd,
            eveningStartMinutes = shiftedEveningStart,
            eveningEndMinutes = shiftedEveningEnd,
            slots = shiftedSlots
        )

        val activeBookingsForDocDate = (bookingsState.value as? UiState.Success)?.data
            .orEmpty()
            .filter {
                it.slotDate == dateKey &&
                    it.resolvedDoctorId() == doctor.id &&
                    !it.statusEnum().terminal
            }

        viewModelScope.launch {
            _isSaving.value = true
            val scheduleResult = repository.saveDaySchedule(currentUserId, updatedSchedule)
            var shiftedBookingCount = 0
            if (scheduleResult.isSuccess) {
                activeBookingsForDocDate.forEach { booking ->
                    val nextMins = (booking.slotMinutes + deltaMinutes).coerceIn(0L, 1439L)
                    val nextLabel = ClinicTimeUtils.formatMinutesLabel(nextMins.toInt())
                    val r = repository.rescheduleBooking(
                        userId = currentUserId,
                        bookingId = booking.id,
                        newSlotDate = booking.slotDate,
                        newSlotTimeLabel = nextLabel,
                        newSlotMinutes = nextMins
                    )
                    if (r.isSuccess) shiftedBookingCount++
                }
            }
            _isSaving.value = false
            val sign = if (deltaMinutes > 0) "+" else ""
            scheduleResult.fold(
                onSuccess = {
                    val bookingNote = if (shiftedBookingCount > 0) " & $shiftedBookingCount appointment(s)" else ""
                    _feedbackMessage.value = "Shifted ${doctor.name} timings by $sign${deltaMinutes}m (${shiftedSlots.size} slots$bookingNote)"
                },
                onFailure = { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Unable to shift timings."
                }
            )
        }
    }

    fun addCustomSlot(doctorId: String, dateKey: String, minutes: Long, period: SlotPeriod, note: String = "") {
        val current = currentScheduleFor(doctorId, dateKey)
        if (current.slots.size >= DaySchedule.MAX_SLOTS_PER_DAY) {
            _feedbackMessage.value = "Maximum ${DaySchedule.MAX_SLOTS_PER_DAY} slots reached for this date."
            return
        }
        val label = ClinicTimeUtils.formatMinutesLabel(minutes.toInt())
        val newSlot = ScheduledSlot(
            slotId = "c_${minutes}_${System.currentTimeMillis() % 100000}",
            label = label,
            minutes = minutes.coerceIn(0L, 1439L),
            period = period.name,
            slotState = SlotBlockState.OPEN.wireValue,
            breakNote = note.trim().take(60)
        )
        val updatedSlots = current.slots + newSlot
        persistDaySchedule(
            schedule = current.copy(slots = updatedSlots),
            successMessage = "Added custom slot $label (${period.titleEn})"
        )
    }

    fun moveSlot(doctorId: String, dateKey: String, index: Int, direction: Int) {
        val current = currentScheduleFor(doctorId, dateKey)
        val targetIndex = index + direction
        if (index !in current.slots.indices || targetIndex !in current.slots.indices) return
        val mutable = current.slots.toMutableList()
        val moved = mutable[index]
        mutable[index] = mutable[targetIndex]
        mutable[targetIndex] = moved
        persistDaySchedule(
            schedule = current.copy(slots = mutable),
            successMessage = "Moved ${moved.label} ${if (direction < 0) "up" else "down"}"
        )
    }

    fun editSlotTime(doctorId: String, dateKey: String, slotId: String, newMinutes: Long, newPeriod: SlotPeriod) {
        val current = currentScheduleFor(doctorId, dateKey)
        val newLabel = ClinicTimeUtils.formatMinutesLabel(newMinutes.toInt())
        val updated = current.slots.map { slot ->
            if (slot.slotId == slotId) {
                slot.copy(
                    minutes = newMinutes.coerceIn(0L, 1439L),
                    label = newLabel,
                    period = newPeriod.name
                )
            } else {
                slot
            }
        }
        persistDaySchedule(
            schedule = current.copy(slots = updated),
            successMessage = "Slot updated to $newLabel"
        )
    }

    fun toggleSlotBlockOrBreak(doctorId: String, dateKey: String, slotId: String, breakLabel: String = "Break / Walk-in") {
        val current = currentScheduleFor(doctorId, dateKey)
        var feedback = "Slot updated"
        val updated = current.slots.map { slot ->
            if (slot.slotId == slotId) {
                val nowBlocked = slot.blockStateEnum() != SlotBlockState.BLOCKED
                feedback = if (nowBlocked) {
                    "${slot.label} reserved ($breakLabel)"
                } else {
                    "${slot.label} reopened for patients"
                }
                slot.copy(
                    slotState = if (nowBlocked) SlotBlockState.BLOCKED.wireValue else SlotBlockState.OPEN.wireValue,
                    breakNote = if (nowBlocked) breakLabel.trim().take(60) else ""
                )
            } else {
                slot
            }
        }
        persistDaySchedule(
            schedule = current.copy(slots = updated),
            successMessage = feedback
        )
    }

    fun deleteSlot(doctorId: String, dateKey: String, slotId: String) {
        val current = currentScheduleFor(doctorId, dateKey)
        val target = current.slots.firstOrNull { it.slotId == slotId } ?: return
        val updated = current.slots.filterNot { it.slotId == slotId }
        persistDaySchedule(
            schedule = current.copy(slots = updated),
            successMessage = "Deleted slot ${target.label}"
        )
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private companion object {
        const val TAG = "ClinicViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
