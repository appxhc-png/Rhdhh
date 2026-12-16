package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BlockedSlot
import com.example.data.Booking
import com.example.data.BookingChannel
import com.example.data.BookingStatus
import com.example.data.ClinicConfig
import com.example.data.ClinicTimeUtils
import com.example.data.DateOpenState
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.SeatPool
import com.example.data.SlotBlockState
import com.example.data.TimeSlotOption
import com.example.data.VisitType
import com.example.ui.theme.MonoTimingSmall
import com.example.ui.theme.OnPrimaryVisitBadgeContainer
import com.example.ui.theme.OnReviewVisitBadgeContainer
import com.example.ui.theme.PrimaryVisitBadgeBorder
import com.example.ui.theme.PrimaryVisitBadgeContainer
import com.example.ui.theme.ReviewVisitBadgeBorder
import com.example.ui.theme.ReviewVisitBadgeContainer

data class BookingDraftRequest(
    val editingBooking: Booking? = null,
    val initialDoctorId: String = DoctorProfile.DEFAULT_PRIMARY_DOCTOR_ID,
    val initialChannel: BookingChannel = BookingChannel.PHONE_CALL,
    val initialDateKey: String = ClinicTimeUtils.todayDateKey(),
    val initialSlot: TimeSlotOption? = null,
    val initialCallDurationSeconds: Long = 0L,
    val initialRecordedTimeLabel: String = ClinicTimeUtils.currentTimeWithSeconds(),
    val initialUseReservedSeat: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingComposerDialog(
    draft: BookingDraftRequest,
    doctors: List<DoctorProfile>,
    allBookings: List<Booking>,
    blockedSlots: List<BlockedSlot>,
    clinicConfig: ClinicConfig,
    daySchedules: Map<String, DaySchedule>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreateBooking: (
        doctorId: String,
        doctorName: String,
        patientName: String,
        patientPhone: String,
        patientAge: String?,
        visitType: VisitType,
        lastVisitDate: String?,
        channel: BookingChannel,
        seatPool: SeatPool,
        slotDate: String,
        slotTimeLabel: String,
        slotMinutes: Long,
        recordedTimeLabel: String,
        callDurationSeconds: Long,
        formReference: String?,
        visitReason: String?
    ) -> Unit,
    onUpdateBooking: (
        bookingId: String,
        doctorId: String,
        doctorName: String,
        patientName: String,
        patientPhone: String,
        patientAge: String,
        visitType: VisitType,
        lastVisitDate: String,
        slotDate: String,
        slotTimeLabel: String,
        slotMinutes: Long,
        formReference: String,
        visitReason: String
    ) -> Unit
) {
    val isEditing = draft.editingBooking != null
    val editing = draft.editingBooking
    val safeDoctors = remember(doctors) { doctors.ifEmpty { DoctorProfile.defaultDoctors() } }

    var selectedDoctorId by remember {
        mutableStateOf(
            editing?.resolvedDoctorId()
                ?: draft.initialDoctorId.ifBlank { safeDoctors.first().id }
        )
    }
    val selectedDoctor = remember(safeDoctors, selectedDoctorId) {
        safeDoctors.firstOrNull { it.id == selectedDoctorId } ?: safeDoctors.first()
    }
    var doctorMenuExpanded by remember { mutableStateOf(false) }

    val managedDays = remember(daySchedules, selectedDoctor.id) {
        ClinicTimeUtils.buildManagedDateChips(daySchedules, defaultUpcomingCount = 7, doctorId = selectedDoctor.id)
    }

    var selectedChannel by remember {
        mutableStateOf(
            when (val ch = editing?.channelEnum() ?: draft.initialChannel) {
                BookingChannel.WALK_IN -> BookingChannel.WALK_IN
                else -> BookingChannel.PHONE_CALL
            }
        )
    }
    var useReservedSeat by remember {
        mutableStateOf(
            if (editing != null) editing.seatPoolEnum() == SeatPool.RESERVED
            else draft.initialUseReservedSeat
        )
    }
    var selectedVisitType by remember {
        mutableStateOf(editing?.visitTypeEnum() ?: VisitType.PRIMARY)
    }
    var lastVisitDate by remember { mutableStateOf(editing?.lastVisitDate ?: "") }
    var showLastVisitPicker by remember { mutableStateOf(false) }

    var selectedDateKey by remember {
        mutableStateOf(editing?.slotDate ?: draft.initialDateKey)
    }

    val doctorBookingsForDate = remember(allBookings, selectedDoctor.id, selectedDateKey) {
        allBookings.filter {
            it.slotDate == selectedDateKey && it.resolvedDoctorId() == selectedDoctor.id
        }
    }

    val takenMinutesForDate = remember(doctorBookingsForDate, blockedSlots, selectedDateKey, editing?.id) {
        val taken = mutableSetOf<Long>()
        doctorBookingsForDate
            .filter {
                it.statusEnum() != BookingStatus.CANCELLED &&
                    it.id != editing?.id
            }
            .forEach { taken.add(it.slotMinutes) }
        blockedSlots
            .filter { it.slotDate == selectedDateKey }
            .forEach { taken.add(it.slotMinutes) }
        taken
    }

    val activeSchedule = remember(selectedDateKey, daySchedules, clinicConfig, selectedDoctor) {
        ClinicTimeUtils.resolveDaySchedule(selectedDateKey, daySchedules, clinicConfig, selectedDoctor)
    }

    val dateAvailability = remember(activeSchedule, doctorBookingsForDate) {
        ClinicTimeUtils.computeDateAvailability(
            schedule = activeSchedule,
            bookingsForDate = doctorBookingsForDate
        )
    }

    val openSlotsForDate = remember(activeSchedule, takenMinutesForDate, editing, selectedDoctor.id) {
        activeSchedule.slots.filter { slot ->
            val isOwnCurrentSlot = editing != null &&
                editing.resolvedDoctorId() == selectedDoctor.id &&
                editing.slotDate == selectedDateKey &&
                editing.slotMinutes == slot.minutes
            isOwnCurrentSlot || (
                slot.blockStateEnum() == SlotBlockState.OPEN &&
                    !takenMinutesForDate.contains(slot.minutes)
                )
        }
    }

    var selectedSlotMinutes by remember {
        mutableLongStateOf(
            editing?.slotMinutes
                ?: draft.initialSlot?.minutesFromMidnight
                ?: openSlotsForDate.firstOrNull()?.minutes
                ?: -1L
        )
    }
    var selectedSlotLabel by remember {
        mutableStateOf(
            editing?.slotTimeLabel
                ?: draft.initialSlot?.label
                ?: openSlotsForDate.firstOrNull()?.label
                ?: ""
        )
    }

    // Auto-select next open slot whenever doctor or date changes
    LaunchedEffect(selectedDoctor.id, selectedDateKey, openSlotsForDate) {
        val currentStillOpen = openSlotsForDate.any { it.minutes == selectedSlotMinutes }
        if (!currentStillOpen) {
            val firstOpen = openSlotsForDate.firstOrNull()
            selectedSlotMinutes = firstOpen?.minutes ?: -1L
            selectedSlotLabel = firstOpen?.label.orEmpty()
        }
    }

    // Auto-suggest reserved seat when standard seats hit 0 and reserved seats remain
    LaunchedEffect(selectedDateKey, dateAvailability.isStandardFull, dateAvailability.reservedAvailable) {
        if (!isEditing && dateAvailability.isStandardFull && dateAvailability.reservedAvailable > 0) {
            useReservedSeat = true
        }
    }

    var patientName by remember { mutableStateOf(editing?.patientName ?: "") }
    var patientPhone by remember { mutableStateOf(editing?.patientPhone ?: "") }
    var patientAge by remember { mutableStateOf(editing?.patientAge ?: "") }
    var callDurationInput by remember {
        mutableStateOf(
            if (editing != null) editing.callDurationSeconds.toString()
            else draft.initialCallDurationSeconds.toString()
        )
    }
    var formReference by remember { mutableStateOf(editing?.formReference ?: "") }
    var visitReason by remember { mutableStateOf(editing?.visitReason ?: "") }
    val recordedTimeLabel = remember {
        editing?.recordedTimeLabel ?: draft.initialRecordedTimeLabel
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditing) "Edit Booking" else "Add Call / Walk-In Appointment",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_dialog))
                    }
                }

                // Exact recorded timing badge + auto-sync hint
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (clinicConfig.hasAppsScriptConfigured() && !isEditing) {
                                "Recorded at $recordedTimeLabel • Auto-syncs to Google Sheet"
                            } else {
                                "Recorded at $recordedTimeLabel"
                            },
                            style = MonoTimingSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                // Doctor / Department Selector Dropdown (pre-tagged with currently selected doctor)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Doctor / Department",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = doctorMenuExpanded,
                        onExpandedChange = { doctorMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = "${selectedDoctor.name} — ${selectedDoctor.specialty}",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = doctorMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("modal_doctor_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = doctorMenuExpanded,
                            onDismissRequest = { doctorMenuExpanded = false }
                        ) {
                            safeDoctors.forEach { doc ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = doc.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${doc.qualification} • ${doc.specialty}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedDoctorId = doc.id
                                        doctorMenuExpanded = false
                                        validationError = null
                                    }
                                )
                            }
                        }
                    }
                }

                // Fast Two-Option Source Selector: Phone Call vs Walk-In
                if (!isEditing) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Booking Source",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isPhone = selectedChannel == BookingChannel.PHONE_CALL
                            Surface(
                                onClick = { selectedChannel = BookingChannel.PHONE_CALL },
                                shape = MaterialTheme.shapes.large,
                                color = if (isPhone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isPhone) 2.dp else 1.dp,
                                    color = if (isPhone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("source_chip_phone")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneInTalk,
                                        contentDescription = null,
                                        tint = if (isPhone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Phone Call",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPhone) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            val isWalkIn = selectedChannel == BookingChannel.WALK_IN
                            Surface(
                                onClick = { selectedChannel = BookingChannel.WALK_IN },
                                shape = MaterialTheme.shapes.large,
                                color = if (isWalkIn) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isWalkIn) 2.dp else 1.dp,
                                    color = if (isWalkIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("source_chip_walkin")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsWalk,
                                        contentDescription = null,
                                        tint = if (isWalkIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Walk-In",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isWalkIn) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Seat Capacity + Reserved Seat Pool Toggle
                Surface(
                    color = if (useReservedSeat || dateAvailability.isStandardFull) {
                        ReviewVisitBadgeContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (useReservedSeat || dateAvailability.isStandardFull) ReviewVisitBadgeBorder else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)}: " +
                                "${dateAvailability.standardAvailable}/${dateAvailability.standardLimit} Standard • " +
                                "${dateAvailability.reservedAvailable}/${dateAvailability.reservedQuota} Reserved",
                            style = MonoTimingSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!isEditing) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (useReservedSeat) OnReviewVisitBadgeContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Assign to Reserved Seat Pool",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (useReservedSeat) OnReviewVisitBadgeContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (dateAvailability.isStandardFull) {
                                                "Standard daily limit reached (${dateAvailability.reservedAvailable} reserved left)"
                                            } else {
                                                "Use urgent / overflow reserved seat quota"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = useReservedSeat,
                                    onCheckedChange = { useReservedSeat = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = OnReviewVisitBadgeContainer
                                    ),
                                    modifier = Modifier.testTag("modal_use_reserved_seat_switch")
                                )
                            }
                        }
                    }
                }

                // Date Picker Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Select Date",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        managedDays.forEach { day ->
                            val schedule = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, selectedDoctor)
                            val closed = schedule.openStateEnum() == DateOpenState.CLOSED
                            FilterChip(
                                selected = day.dateKey == selectedDateKey,
                                onClick = {
                                    selectedDateKey = day.dateKey
                                    validationError = null
                                },
                                label = {
                                    val title = if (day.relativePrefixEn != null) {
                                        "${day.relativePrefixEn} (${day.dayOfMonth})"
                                    } else {
                                        day.formattedShortDate
                                    }
                                    Text(if (closed) "$title • Closed" else title)
                                }
                            )
                        }
                    }
                }

                // Open Slots Picker (auto-selects next open slot)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Time Slot (auto-selected next open • ${openSlotsForDate.size} open)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activeSchedule.openStateEnum() == DateOpenState.CLOSED) {
                        Text(
                            text = "This date is currently marked Closed / Holiday.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (openSlotsForDate.isEmpty()) {
                        Text(
                            text = "No open slots left on this date. Pick another date or add a custom slot in Timings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            openSlotsForDate.forEach { slot ->
                                val selected = slot.minutes == selectedSlotMinutes
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedSlotMinutes = slot.minutes
                                        selectedSlotLabel = slot.label
                                        validationError = null
                                    },
                                    label = {
                                        Text(
                                            text = slot.label,
                                            style = MonoTimingSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                )
                            }
                        }
                    }
                }

                // Visit Type: Primary Consultation (Blue) vs Review Visit (Purple) + Last Appointment Date
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Visit Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isPrimary = selectedVisitType == VisitType.PRIMARY
                        Surface(
                            onClick = { selectedVisitType = VisitType.PRIMARY },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isPrimary) PrimaryVisitBadgeContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isPrimary) 2.dp else 1.dp,
                                color = if (isPrimary) OnPrimaryVisitBadgeContainer else PrimaryVisitBadgeBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("modal_visit_primary")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Primary Consultation",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnPrimaryVisitBadgeContainer
                                )
                                Text(
                                    text = "New Visit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnPrimaryVisitBadgeContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        val isReview = selectedVisitType == VisitType.REVIEW
                        Surface(
                            onClick = { selectedVisitType = VisitType.REVIEW },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isReview) ReviewVisitBadgeContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isReview) 2.dp else 1.dp,
                                color = if (isReview) OnReviewVisitBadgeContainer else ReviewVisitBadgeBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("modal_visit_review")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Review Visit",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnReviewVisitBadgeContainer
                                )
                                Text(
                                    text = "Follow-Up",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnReviewVisitBadgeContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedVisitType == VisitType.REVIEW,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            color = ReviewVisitBadgeContainer.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, ReviewVisitBadgeBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Last Appointment Date",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnReviewVisitBadgeContainer
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ClinicTimeUtils.lastVisitQuickOptions.forEach { opt ->
                                        FilterChip(
                                            selected = lastVisitDate == opt.value,
                                            onClick = { lastVisitDate = opt.value },
                                            label = { Text(opt.labelEn) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showLastVisitPicker = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (lastVisitDate.isNotBlank() && ClinicTimeUtils.lastVisitQuickOptions.none { it.value == lastVisitDate }) {
                                            "Selected: $lastVisitDate"
                                        } else {
                                            "Pick Calendar Date"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it.take(100); validationError = null },
                    label = { Text(stringResource(R.string.label_patient_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modal_patient_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = patientPhone,
                        onValueChange = { input ->
                            patientPhone = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(30)
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.label_patient_phone)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(2f)
                            .testTag("modal_patient_phone_input")
                    )
                    OutlinedTextField(
                        value = patientAge,
                        onValueChange = { patientAge = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Age (Opt)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("modal_patient_age_input")
                    )
                }

                if (selectedChannel == BookingChannel.PHONE_CALL && !isEditing) {
                    OutlinedTextField(
                        value = callDurationInput,
                        onValueChange = { callDurationInput = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text(stringResource(R.string.label_call_duration)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = visitReason,
                    onValueChange = { visitReason = it.take(300) },
                    label = { Text("Staff Note / Reason (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        val trimmedName = patientName.trim()
                        val trimmedPhone = patientPhone.trim()
                        val parsedDuration = callDurationInput.toLongOrNull() ?: 0L
                        when {
                            selectedSlotMinutes < 0L || selectedSlotLabel.isBlank() -> {
                                validationError = "Please choose an available open time slot."
                            }
                            trimmedName.isEmpty() -> validationError = "Enter patient name."
                            trimmedPhone.length < 3 -> validationError = "Enter a valid phone number."
                            isEditing && editing != null -> {
                                onUpdateBooking(
                                    editing.id,
                                    selectedDoctor.id,
                                    selectedDoctor.name,
                                    trimmedName,
                                    trimmedPhone,
                                    patientAge.trim(),
                                    selectedVisitType,
                                    if (selectedVisitType == VisitType.REVIEW) lastVisitDate.trim() else "",
                                    selectedDateKey,
                                    selectedSlotLabel,
                                    selectedSlotMinutes,
                                    formReference.trim(),
                                    visitReason.trim()
                                )
                            }
                            else -> {
                                onCreateBooking(
                                    selectedDoctor.id,
                                    selectedDoctor.name,
                                    trimmedName,
                                    trimmedPhone,
                                    patientAge.trim().ifEmpty { null },
                                    selectedVisitType,
                                    if (selectedVisitType == VisitType.REVIEW) {
                                        lastVisitDate.trim().ifEmpty { "Unknown" }
                                    } else null,
                                    selectedChannel,
                                    if (useReservedSeat) SeatPool.RESERVED else SeatPool.STANDARD,
                                    selectedDateKey,
                                    selectedSlotLabel,
                                    selectedSlotMinutes,
                                    recordedTimeLabel,
                                    if (selectedChannel == BookingChannel.PHONE_CALL) parsedDuration else 0L,
                                    formReference.trim().ifEmpty { null },
                                    visitReason.trim().ifEmpty { null }
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("admin_submit_booking_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onTertiary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isEditing) {
                            stringResource(R.string.action_update_booking)
                        } else if (useReservedSeat) {
                            "Save Reserved Seat Booking"
                        } else {
                            "Save Appointment"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showLastVisitPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showLastVisitPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            lastVisitDate = ClinicTimeUtils.formatEpochMillisToReadableDate(millis)
                        }
                        showLastVisitPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLastVisitPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
