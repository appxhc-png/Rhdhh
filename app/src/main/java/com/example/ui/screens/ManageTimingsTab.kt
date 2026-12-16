package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.BookingWindowRule
import com.example.data.ClinicConfig
import com.example.data.ClinicTimeUtils
import com.example.data.DateOpenState
import com.example.data.DayChipItem
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.ReservedReleaseState
import com.example.data.ScheduledSlot
import com.example.data.SlotBlockState
import com.example.data.SlotPeriod
import com.example.ui.components.DoctorSelectorBar
import com.example.ui.theme.MonoTimingMedium
import com.example.ui.theme.MonoTimingSmall
import com.example.ui.theme.OnReviewVisitBadgeContainer
import com.example.ui.theme.ReviewVisitBadgeBorder
import com.example.ui.theme.ReviewVisitBadgeContainer

private enum class TimeTarget {
    MORNING_START,
    MORNING_END,
    EVENING_START,
    EVENING_END
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageTimingsTab(
    clinicConfig: ClinicConfig,
    doctors: List<DoctorProfile>,
    selectedDoctorId: String,
    daySchedules: Map<String, DaySchedule>,
    bookings: List<Booking>,
    selectedDateKey: String,
    isSaving: Boolean,
    onSelectDoctor: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onAddClinicDate: (doctorId: String, dateKey: String) -> Unit,
    onToggleDateOpenState: (doctorId: String, dateKey: String, openForBooking: Boolean) -> Unit,
    onSaveDateCustomNote: (doctorId: String, dateKey: String, note: String) -> Unit,
    onUpdateBookingWindowRule: (doctorId: String, dateKey: String, rule: BookingWindowRule) -> Unit,
    onUpdateSeatLimits: (doctorId: String, dateKey: String, standardLimit: Long, reservedQuota: Long) -> Unit,
    onToggleReservedSeatsRelease: (doctorId: String, dateKey: String, releaseToPatients: Boolean) -> Unit,
    onGenerateSlotsForDate: (
        doctorId: String,
        dateKey: String,
        morningStart: Long,
        morningEnd: Long,
        eveningStart: Long,
        eveningEnd: Long,
        durationMinutes: Long
    ) -> Unit,
    onShiftAllTimings: (doctorId: String, dateKey: String, deltaMinutes: Long) -> Unit,
    onAddCustomSlot: (doctorId: String, dateKey: String, minutes: Long, period: SlotPeriod, note: String) -> Unit,
    onMoveSlot: (doctorId: String, dateKey: String, index: Int, direction: Int) -> Unit,
    onEditSlotTime: (doctorId: String, dateKey: String, slotId: String, newMinutes: Long, newPeriod: SlotPeriod) -> Unit,
    onToggleSlotBlockOrBreak: (doctorId: String, dateKey: String, slotId: String, breakLabel: String) -> Unit,
    onDeleteSlot: (doctorId: String, dateKey: String, slotId: String) -> Unit
) {
    val safeDoctors = remember(doctors) { doctors.ifEmpty { DoctorProfile.defaultDoctors() } }
    val activeDoctor = remember(safeDoctors, selectedDoctorId) {
        safeDoctors.firstOrNull { it.id == selectedDoctorId } ?: safeDoctors.first()
    }
    val activeBookingCountsByDoctor = remember(bookings, selectedDateKey) {
        bookings
            .filter { it.slotDate == selectedDateKey && it.statusEnum() != BookingStatus.CANCELLED }
            .groupingBy { it.resolvedDoctorId() }
            .eachCount()
    }

    val managedDays = remember(daySchedules, activeDoctor.id) {
        ClinicTimeUtils.buildManagedDateChips(daySchedules, defaultUpcomingCount = 7, doctorId = activeDoctor.id)
    }
    val activeSchedule = remember(selectedDateKey, daySchedules, clinicConfig, activeDoctor) {
        ClinicTimeUtils.resolveDaySchedule(selectedDateKey, daySchedules, clinicConfig, activeDoctor)
    }
    val bookingsForSelectedDate = remember(bookings, selectedDateKey, activeDoctor.id) {
        bookings.filter { it.slotDate == selectedDateKey && it.resolvedDoctorId() == activeDoctor.id }
    }
    val bookedByMinutesForSelectedDate = remember(bookingsForSelectedDate) {
        bookingsForSelectedDate
            .filter { it.statusEnum() != BookingStatus.CANCELLED }
            .associateBy { it.slotMinutes }
    }
    val dateAvailability = remember(activeSchedule, bookingsForSelectedDate) {
        ClinicTimeUtils.computeDateAvailability(activeSchedule, bookingsForSelectedDate)
    }

    // Local draft state synced whenever admin switches doctors/dates or Firestore updates
    var noteDraft by remember(activeDoctor.id, selectedDateKey, activeSchedule.customNote) {
        mutableStateOf(activeSchedule.customNote.orEmpty())
    }
    var standardLimitDraft by remember(activeDoctor.id, selectedDateKey, activeSchedule.standardSeatLimit) {
        mutableStateOf(activeSchedule.standardSeatLimit.toString())
    }
    var reservedQuotaDraft by remember(activeDoctor.id, selectedDateKey, activeSchedule.reservedSeatQuota) {
        mutableStateOf(activeSchedule.reservedSeatQuota.toString())
    }
    var morningEnabled by remember(activeDoctor.id, selectedDateKey, activeSchedule.morningStartMinutes, activeSchedule.morningEndMinutes) {
        mutableStateOf(activeSchedule.morningStartMinutes < activeSchedule.morningEndMinutes)
    }
    var morningStart by remember(activeDoctor.id, selectedDateKey, activeSchedule.morningStartMinutes) {
        mutableLongStateOf(
            if (activeSchedule.morningStartMinutes < activeSchedule.morningEndMinutes) activeSchedule.morningStartMinutes
            else activeDoctor.defaultMorningStart
        )
    }
    var morningEnd by remember(activeDoctor.id, selectedDateKey, activeSchedule.morningEndMinutes) {
        mutableLongStateOf(
            if (activeSchedule.morningStartMinutes < activeSchedule.morningEndMinutes) activeSchedule.morningEndMinutes
            else activeDoctor.defaultMorningEnd
        )
    }
    var eveningEnabled by remember(activeDoctor.id, selectedDateKey, activeSchedule.eveningStartMinutes, activeSchedule.eveningEndMinutes) {
        mutableStateOf(activeSchedule.eveningStartMinutes < activeSchedule.eveningEndMinutes)
    }
    var eveningStart by remember(activeDoctor.id, selectedDateKey, activeSchedule.eveningStartMinutes) {
        mutableLongStateOf(
            if (activeSchedule.eveningStartMinutes < activeSchedule.eveningEndMinutes) activeSchedule.eveningStartMinutes
            else activeDoctor.defaultEveningStart
        )
    }
    var eveningEnd by remember(activeDoctor.id, selectedDateKey, activeSchedule.eveningEndMinutes) {
        mutableLongStateOf(
            if (activeSchedule.eveningStartMinutes < activeSchedule.eveningEndMinutes) activeSchedule.eveningEndMinutes
            else activeDoctor.defaultEveningEnd
        )
    }
    var selectedDuration by remember(activeDoctor.id, selectedDateKey, activeSchedule.slotDurationMinutes) {
        mutableLongStateOf(activeSchedule.slotDurationMinutes)
    }

    // Dialog states
    var showAddDatePicker by remember { mutableStateOf(false) }
    var activeTimeTarget by remember { mutableStateOf<TimeTarget?>(null) }
    var showAddCustomSlotDialog by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<ScheduledSlot?>(null) }
    var blockingSlot by remember { mutableStateOf<ScheduledSlot?>(null) }

    LaunchedEffect(activeDoctor.id, activeSchedule.customNote, selectedDateKey) {
        noteDraft = activeSchedule.customNote.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ============================================================
        // SECTION 0: MULTI-DOCTOR SELECTOR BAR
        // ============================================================
        item(key = "timings_doctor_selector") {
            DoctorSelectorBar(
                doctors = safeDoctors,
                selectedDoctorId = activeDoctor.id,
                activeBookingCountsByDoctor = activeBookingCountsByDoctor,
                onSelectDoctor = onSelectDoctor
            )
        }

        // ============================================================
        // SECTION 1: ADD & MANAGE DATES
        // ============================================================
        item(key = "section_1_dates_header") {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "1. Add & Manage Dates",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Open future clinic days, toggle holidays, or add a date note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { showAddDatePicker = true },
                            enabled = !isSaving,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_add_new_date_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Date")
                        }
                    }

                    // Managed dates list with Open/Doctor Leave switch per date
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        managedDays.forEach { day ->
                            val schedule = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, activeDoctor)
                            val isSelected = day.dateKey == selectedDateKey
                            val isOpen = schedule.openStateEnum() == DateOpenState.OPEN
                            DateManageRowCard(
                                day = day,
                                schedule = schedule,
                                selected = isSelected,
                                isOpen = isOpen,
                                enabled = !isSaving,
                                onSelect = { onSelectDate(day.dateKey) },
                                onToggleOpen = { checked -> onToggleDateOpenState(activeDoctor.id, day.dateKey, checked) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Custom note per selected date (e.g., "Evening OP only")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NoteAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Custom Note for ${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it.take(160) },
                                placeholder = { Text("e.g., Evening OP only / Cardiology Camp") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_date_note_field")
                            )
                            Button(
                                onClick = { onSaveDateCustomNote(activeDoctor.id, selectedDateKey, noteDraft) },
                                enabled = !isSaving,
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("admin_save_date_note_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // SECTION 2: BOOKING OPENING RULE (24h / 48h) & DAILY SEAT LIMITS
        // ============================================================
        item(key = "section_2_window_and_seat_limits") {
            val activeRule = activeSchedule.bookingWindowRuleEnum()
            val isReservedReleased = activeSchedule.reservedReleaseStateEnum() == ReservedReleaseState.RELEASED

            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text(
                            text = "2. Booking Window & Seat Limits",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Configuring ${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Booking Opening Rule (24 Hours Before, 48 Hours Before, Open Immediately)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Booking Opening Window",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                BookingWindowRule.BEFORE_24H,
                                BookingWindowRule.BEFORE_48H,
                                BookingWindowRule.ALWAYS_OPEN
                            ).forEach { rule ->
                                FilterChip(
                                    selected = activeRule == rule,
                                    onClick = { onUpdateBookingWindowRule(activeDoctor.id, selectedDateKey, rule) },
                                    enabled = !isSaving,
                                    label = { Text(rule.labelEn) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("window_rule_chip_${rule.wireValue}")
                                )
                            }
                        }

                        Surface(
                            color = when {
                                !dateAvailability.isClinicOpen -> MaterialTheme.colorScheme.errorContainer
                                dateAvailability.isLockedByWindow -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    !dateAvailability.isClinicOpen -> "CLOSED / HOLIDAY — Booking disabled for this date"
                                    dateAvailability.isLockedByWindow -> "LOCKED (Opens at ${dateAvailability.opensAtReadable.orEmpty()} • in ${dateAvailability.hoursUntilOpen} hrs)"
                                    else -> "OPEN — Booking window is active (${activeRule.labelEn})"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    !dateAvailability.isClinicOpen -> MaterialTheme.colorScheme.onErrorContainer
                                    dateAvailability.isLockedByWindow -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Seat Limits per Date: Standard Seat Limit + Reserved Seats
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Seat Quotas",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Booked: ${dateAvailability.standardBookedCount}/${dateAvailability.standardLimit} Std • ${dateAvailability.reservedBookedCount}/${dateAvailability.reservedQuota} Res",
                                style = MonoTimingSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = standardLimitDraft,
                                onValueChange = { standardLimitDraft = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Standard Limit") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_standard_seat_limit_input")
                            )
                            OutlinedTextField(
                                value = reservedQuotaDraft,
                                onValueChange = { reservedQuotaDraft = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Reserved Seats") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_reserved_seat_quota_input")
                            )
                        }

                        Button(
                            onClick = {
                                val stdVal = (standardLimitDraft.toLongOrNull() ?: DaySchedule.DEFAULT_STANDARD_SEAT_LIMIT)
                                    .coerceIn(0L, 96L)
                                val resVal = (reservedQuotaDraft.toLongOrNull() ?: DaySchedule.DEFAULT_RESERVED_SEAT_QUOTA)
                                    .coerceIn(0L, 50L)
                                onUpdateSeatLimits(activeDoctor.id, selectedDateKey, stdVal, resVal)
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_save_seat_limits_button")
                        ) {
                            Text("Save Seat Limits")
                        }

                        // One-Tap "Release Reserved Seats to Patients" Toggle
                        Surface(
                            color = if (isReservedReleased) {
                                ReviewVisitBadgeContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isReservedReleased) ReviewVisitBadgeBorder else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (isReservedReleased) OnReviewVisitBadgeContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Unlock Reserved Seats",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isReservedReleased) OnReviewVisitBadgeContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isReservedReleased) {
                                                "Unlocked — ${dateAvailability.reservedAvailable} reserved seat(s) open for overflow bookings."
                                            } else {
                                                "Locked — reserved strictly for urgent doctor/staff overrides."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = isReservedReleased,
                                    onCheckedChange = { checked ->
                                        onToggleReservedSeatsRelease(activeDoctor.id, selectedDateKey, checked)
                                    },
                                    enabled = !isSaving,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = OnReviewVisitBadgeContainer
                                    ),
                                    modifier = Modifier.testTag("admin_release_reserved_switch")
                                )
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // SECTION 3: SET CLINIC TIMINGS & AUTO-GENERATE SLOTS
        // ============================================================
        item(key = "section_2_timings_generator") {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text(
                            text = "3. Set Clinic Timings & Generate Slots",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Configuring ${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Morning Session Start / End
                    SessionTimingRow(
                        title = "Morning Session",
                        icon = Icons.Filled.WbSunny,
                        enabled = morningEnabled,
                        onToggleEnabled = { morningEnabled = it },
                        startMinutes = morningStart,
                        endMinutes = morningEnd,
                        onPickStart = { activeTimeTarget = TimeTarget.MORNING_START },
                        onPickEnd = { activeTimeTarget = TimeTarget.MORNING_END },
                        startTag = "morning_start_time_btn",
                        endTag = "morning_end_time_btn"
                    )

                    // Evening Session Start / End
                    SessionTimingRow(
                        title = "Evening Session",
                        icon = Icons.Filled.NightsStay,
                        enabled = eveningEnabled,
                        onToggleEnabled = { eveningEnabled = it },
                        startMinutes = eveningStart,
                        endMinutes = eveningEnd,
                        onPickStart = { activeTimeTarget = TimeTarget.EVENING_START },
                        onPickEnd = { activeTimeTarget = TimeTarget.EVENING_END },
                        startTag = "evening_start_time_btn",
                        endTag = "evening_end_time_btn"
                    )

                    // Slot Duration Selector (10, 15, 20, 30 mins)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Slot Duration",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClinicTimeUtils.supportedSlotDurations.forEach { mins ->
                                FilterChip(
                                    selected = selectedDuration == mins,
                                    onClick = { selectedDuration = mins },
                                    label = { Text("$mins mins", style = MonoTimingSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("duration_chip_$mins")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onGenerateSlotsForDate(
                                    activeDoctor.id,
                                    selectedDateKey,
                                    if (morningEnabled) morningStart else 0L,
                                    if (morningEnabled) morningEnd else 0L,
                                    if (eveningEnabled) eveningStart else 0L,
                                    if (eveningEnabled) eveningEnd else 0L,
                                    selectedDuration
                                )
                            },
                            enabled = !isSaving && (morningEnabled || eveningEnabled),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("admin_generate_slots_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Slots")
                        }

                        OutlinedButton(
                            onClick = { showAddCustomSlotDialog = true },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("admin_add_custom_slot_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Custom Slot")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // "Shift All Timings" Quick Tool (-15m, +15m, +30m)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Shift All Timings (Doctor Running Late / Early)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "One tap shifts Morning/Evening ranges, all ${activeSchedule.slots.size} slots, and active appointments on this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onShiftAllTimings(activeDoctor.id, selectedDateKey, -15L) },
                                    enabled = !isSaving && activeSchedule.slots.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("shift_timings_minus_15")
                                ) {
                                    Text("-15 mins", style = MonoTimingSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                FilledTonalButton(
                                    onClick = { onShiftAllTimings(activeDoctor.id, selectedDateKey, 15L) },
                                    enabled = !isSaving && activeSchedule.slots.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("shift_timings_plus_15")
                                ) {
                                    Text("+15 mins", style = MonoTimingSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                FilledTonalButton(
                                    onClick = { onShiftAllTimings(activeDoctor.id, selectedDateKey, 30L) },
                                    enabled = !isSaving && activeSchedule.slots.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("shift_timings_plus_30")
                                ) {
                                    Text("+30 mins", style = MonoTimingSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // SECTION 3: REARRANGE & EDIT INDIVIDUAL SLOTS
        // ============================================================
        item(key = "section_3_slots_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "4. Rearrange & Edit Individual Slots",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)} • ${activeSchedule.slots.size} slots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = if (activeSchedule.openStateEnum() == DateOpenState.OPEN) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shape = CircleShape
                ) {
                    Text(
                        text = activeSchedule.openStateEnum().label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeSchedule.openStateEnum() == DateOpenState.OPEN) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (activeSchedule.slots.isEmpty()) {
            item(key = "empty_slots_state") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No slots configured for this date",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap \"Generate Slots\" or \"Custom Slot\" above to create slots.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = activeSchedule.slots,
                key = { idx, slot -> "${slot.slotId}_$idx" }
            ) { index, slot ->
                val bookedBooking = bookedByMinutesForSelectedDate[slot.minutes]
                EditableSlotRowCard(
                    index = index,
                    totalCount = activeSchedule.slots.size,
                    slot = slot,
                    bookedBooking = bookedBooking,
                    enabled = !isSaving,
                    onMoveUp = { onMoveSlot(activeDoctor.id, selectedDateKey, index, -1) },
                    onMoveDown = { onMoveSlot(activeDoctor.id, selectedDateKey, index, +1) },
                    onEditTime = { editingSlot = slot },
                    onToggleBlock = {
                        if (slot.blockStateEnum() == SlotBlockState.BLOCKED) {
                            onToggleSlotBlockOrBreak(activeDoctor.id, selectedDateKey, slot.slotId, "")
                        } else {
                            blockingSlot = slot
                        }
                    },
                    onDelete = { onDeleteSlot(activeDoctor.id, selectedDateKey, slot.slotId) }
                )
            }
        }
    }

    // Add New Date DatePickerDialog
    if (showAddDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showAddDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val dateKey = ClinicTimeUtils.formatEpochMillisToDateKey(millis)
                            onAddClinicDate(activeDoctor.id, dateKey)
                        }
                        showAddDatePicker = false
                    }
                ) {
                    Text("Open Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Morning/Evening Start/End Time Picker Dialog
    val target = activeTimeTarget
    if (target != null) {
        val initialMinutes = when (target) {
            TimeTarget.MORNING_START -> morningStart
            TimeTarget.MORNING_END -> morningEnd
            TimeTarget.EVENING_START -> eveningStart
            TimeTarget.EVENING_END -> eveningEnd
        }
        val title = when (target) {
            TimeTarget.MORNING_START -> "Morning Start Time"
            TimeTarget.MORNING_END -> "Morning End Time"
            TimeTarget.EVENING_START -> "Evening Start Time"
            TimeTarget.EVENING_END -> "Evening End Time"
        }
        ClinicTimePickerDialog(
            title = title,
            initialMinutes = initialMinutes,
            onDismiss = { activeTimeTarget = null },
            onConfirm = { pickedMinutes ->
                when (target) {
                    TimeTarget.MORNING_START -> morningStart = pickedMinutes
                    TimeTarget.MORNING_END -> morningEnd = pickedMinutes
                    TimeTarget.EVENING_START -> eveningStart = pickedMinutes
                    TimeTarget.EVENING_END -> eveningEnd = pickedMinutes
                }
                activeTimeTarget = null
            }
        )
    }

    // Add Single Custom / Emergency Slot Dialog
    if (showAddCustomSlotDialog) {
        SlotTimeAndPeriodDialog(
            title = "Add Custom / Emergency Slot",
            confirmLabel = "Add Slot",
            initialMinutes = 13 * 60 + 15L,
            initialPeriod = SlotPeriod.MORNING,
            showNoteField = true,
            onDismiss = { showAddCustomSlotDialog = false },
            onConfirm = { mins, period, note ->
                onAddCustomSlot(activeDoctor.id, selectedDateKey, mins, period, note)
                showAddCustomSlotDialog = false
            }
        )
    }

    // Edit Individual Slot Time Dialog
    val slotToEdit = editingSlot
    if (slotToEdit != null) {
        SlotTimeAndPeriodDialog(
            title = "Edit Slot Time",
            confirmLabel = "Update Time",
            initialMinutes = slotToEdit.minutes,
            initialPeriod = slotToEdit.periodEnum(),
            showNoteField = false,
            onDismiss = { editingSlot = null },
            onConfirm = { mins, period, _ ->
                onEditSlotTime(activeDoctor.id, selectedDateKey, slotToEdit.slotId, mins, period)
                editingSlot = null
            }
        )
    }

    // Block / Break Reason Dialog
    val slotToBlock = blockingSlot
    if (slotToBlock != null) {
        BlockBreakReasonDialog(
            slotLabel = slotToBlock.label,
            onDismiss = { blockingSlot = null },
            onConfirm = { reason ->
                onToggleSlotBlockOrBreak(activeDoctor.id, selectedDateKey, slotToBlock.slotId, reason)
                blockingSlot = null
            }
        )
    }
}

@Composable
private fun DateManageRowCard(
    day: DayChipItem,
    schedule: DaySchedule,
    selected: Boolean,
    isOpen: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onToggleOpen: (Boolean) -> Unit
) {
    val label = if (day.relativePrefixEn != null) {
        "${day.relativePrefixEn} • ${day.formattedShortDate}"
    } else {
        day.formattedShortDate
    }
    val openSlotsCount = schedule.slots.count { it.blockStateEnum() == SlotBlockState.OPEN }

    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.medium,
        color = when {
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            !isOpen -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_manage_date_${day.dateKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isOpen) Icons.Filled.EventAvailable else Icons.Filled.EventBusy,
                    contentDescription = null,
                    tint = if (isOpen) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOpen) {
                            "${schedule.standardSeatLimit} Std + ${schedule.reservedSeatQuota} Res • ${schedule.bookingWindowRuleEnum().labelEn}"
                        } else {
                            "Doctor Leave / Cancelled"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOpen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                    if (!schedule.customNote.isNullOrBlank()) {
                        Text(
                            text = "Note: ${schedule.customNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = isOpen,
                    onCheckedChange = onToggleOpen,
                    enabled = enabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onTertiary,
                        checkedTrackColor = MaterialTheme.colorScheme.tertiary
                    ),
                    modifier = Modifier.testTag("admin_date_switch_${day.dateKey}")
                )
                Text(
                    text = if (isOpen) "Open" else "Leave",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOpen) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SessionTimingRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    startMinutes: Long,
    endMinutes: Long,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    startTag: String,
    endTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (enabled) "Active" else "Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Checkbox(
                        checked = enabled,
                        onCheckedChange = onToggleEnabled
                    )
                }
            }

            if (enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPickStart,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(startTag)
                    ) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Start: ${ClinicTimeUtils.formatMinutesLabel(startMinutes.toInt())}",
                            style = MonoTimingSmall,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onPickEnd,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(endTag)
                    ) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "End: ${ClinicTimeUtils.formatMinutesLabel(endMinutes.toInt())}",
                            style = MonoTimingSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditableSlotRowCard(
    index: Int,
    totalCount: Int,
    slot: ScheduledSlot,
    bookedBooking: Booking?,
    enabled: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditTime: () -> Unit,
    onToggleBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val isBlocked = slot.blockStateEnum() == SlotBlockState.BLOCKED
    val period = slot.periodEnum()

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = when {
                isBlocked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                bookedBooking != null -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_slot_item_${slot.slotId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MonoTimingSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = slot.label,
                                style = MonoTimingMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = period.titleEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        when {
                            isBlocked -> {
                                Text(
                                    text = "Blocked / Break: ${slot.breakNote.ifBlank { "Reserved" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            bookedBooking != null -> {
                                Text(
                                    text = "Booked: ${bookedBooking.tokenNumber} • ${bookedBooking.patientName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            else -> {
                                Text(
                                    text = if (slot.breakNote.isNotBlank()) "Open • ${slot.breakNote}" else "Open for patients",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                // Up / Down arrows to rearrange slot order easily
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = enabled && index > 0,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("slot_move_up_${slot.slotId}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Move slot up"
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = enabled && index < totalCount - 1,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("slot_move_down_${slot.slotId}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Move slot down"
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Quick Actions: Edit Time, Block/Break, Delete Slot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onEditTime,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("slot_edit_time_${slot.slotId}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Time", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onToggleBlock,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isBlocked) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isBlocked) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 42.dp)
                        .testTag("slot_block_break_${slot.slotId}")
                ) {
                    Icon(
                        imageVector = if (isBlocked) Icons.Filled.CheckCircle else Icons.Filled.Coffee,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isBlocked) "Unblock" else "Block/Break",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onDelete,
                    enabled = enabled,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("slot_delete_${slot.slotId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete slot",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClinicTimePickerDialog(
    title: String,
    initialMinutes: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val safeMinutes = initialMinutes.coerceIn(0L, 1439L).toInt()
    val state = rememberTimePickerState(
        initialHour = safeMinutes / 60,
        initialMinute = safeMinutes % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour * 60L + state.minute) }
            ) {
                Text("Set Time")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlotTimeAndPeriodDialog(
    title: String,
    confirmLabel: String,
    initialMinutes: Long,
    initialPeriod: SlotPeriod,
    showNoteField: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (minutes: Long, period: SlotPeriod, note: String) -> Unit
) {
    val safeMinutes = initialMinutes.coerceIn(0L, 1439L).toInt()
    val state = rememberTimePickerState(
        initialHour = safeMinutes / 60,
        initialMinute = safeMinutes % 60,
        is24Hour = false
    )
    var period by remember { mutableStateOf(initialPeriod) }
    var note by remember { mutableStateOf(if (showNoteField) "Emergency / Custom" else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimePicker(state = state)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlotPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text("${p.titleEn} / ${p.titleMl}") }
                        )
                    }
                }

                if (showNoteField) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(60) },
                        label = { Text("Label (Optional)") },
                        placeholder = { Text("e.g., Emergency Slot") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour * 60L + state.minute, period, note) }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockBreakReasonDialog(
    slotLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val presets = listOf("Tea Break", "Walk-in Reserved", "Doctor Break", "Emergency Hold")
    var customReason by remember { mutableStateOf("Tea Break") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Block / Reserve $slotLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Patients will see this slot as unavailable (Booked).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = customReason == preset,
                            onClick = { customReason = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = { customReason = it.take(60) },
                    label = { Text("Break / Reservation Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(customReason.ifBlank { "Break / Walk-in" }) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Block Slot")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
