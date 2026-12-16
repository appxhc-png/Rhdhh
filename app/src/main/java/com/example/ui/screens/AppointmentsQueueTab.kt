package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockedSlot
import com.example.data.Booking
import com.example.data.BookingChannel
import com.example.data.BookingStatus
import com.example.data.ClinicConfig
import com.example.data.ClinicTimeUtils
import com.example.data.DateOpenState
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.QueueSourceFilter
import com.example.data.QueueStatusFilter
import com.example.data.ScheduledSlot
import com.example.data.SeatPool
import com.example.data.SlotBlockState
import com.example.data.VisitType
import com.example.ui.components.DoctorSelectorBar
import com.example.ui.theme.MonoTimingLarge
import com.example.ui.theme.MonoTimingMedium
import com.example.ui.theme.MonoTimingSmall
import com.example.ui.theme.OnPrimaryVisitBadgeContainer
import com.example.ui.theme.OnReviewVisitBadgeContainer
import com.example.ui.theme.PrimaryVisitBadgeBorder
import com.example.ui.theme.PrimaryVisitBadgeContainer
import com.example.ui.theme.ReviewVisitBadgeBorder
import com.example.ui.theme.ReviewVisitBadgeContainer
import com.example.viewmodel.CallTimerState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsQueueTab(
    clinicConfig: ClinicConfig,
    doctors: List<DoctorProfile>,
    selectedDoctorId: String,
    bookings: List<Booking>,
    blockedSlots: List<BlockedSlot>,
    daySchedules: Map<String, DaySchedule>,
    selectedDateKey: String,
    callTimer: CallTimerState,
    isSaving: Boolean,
    onSelectDoctor: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onAddClinicDate: (doctorId: String, dateKey: String) -> Unit,
    onAddCallOrWalkInBooking: (doctorId: String, useReservedSeat: Boolean) -> Unit,
    onCopyScheduleForDate: (doctor: DoctorProfile, dateKey: String, bookings: List<Booking>) -> Unit,
    onDialPatient: (String) -> Unit,
    onWhatsAppPatient: (Booking) -> Unit,
    onStartCallTimer: () -> Unit,
    onStopCallTimer: () -> Unit,
    onResetCallTimer: () -> Unit,
    onUpdateStatus: (Booking, BookingStatus) -> Unit,
    onRescheduleBooking: (booking: Booking, newDateKey: String, newSlotLabel: String, newSlotMinutes: Long) -> Unit,
    onSwapBookingOrder: (Booking, Booking) -> Unit,
    onEditBooking: (Booking) -> Unit,
    onDeleteBooking: (Booking) -> Unit
) {
    val safeDoctors = remember(doctors) { doctors.ifEmpty { DoctorProfile.defaultDoctors() } }
    val activeDoctor = remember(safeDoctors, selectedDoctorId) {
        safeDoctors.firstOrNull { it.id == selectedDoctorId } ?: safeDoctors.first()
    }
    val bookingsForActiveDoctor = remember(bookings, activeDoctor.id) {
        bookings.filter { it.resolvedDoctorId() == activeDoctor.id }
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

    var selectedSourceFilterName by rememberSaveable { mutableStateOf(QueueSourceFilter.ALL.name) }
    val selectedSourceFilter = QueueSourceFilter.entries.firstOrNull { it.name == selectedSourceFilterName }
        ?: QueueSourceFilter.ALL

    var selectedStatusFilterName by rememberSaveable { mutableStateOf(QueueStatusFilter.ALL.name) }
    val selectedStatusFilter = QueueStatusFilter.entries.firstOrNull { it.name == selectedStatusFilterName }
        ?: QueueStatusFilter.ALL

    val allForSelectedDate = remember(bookingsForActiveDoctor, selectedDateKey) {
        bookingsForActiveDoctor
            .filter { it.slotDate == selectedDateKey }
            .sortedWith(compareBy<Booking> { it.slotMinutes }.thenBy { it.tokenNumber })
    }
    val activeWaitingForDate = remember(allForSelectedDate) {
        allForSelectedDate.filter { !it.statusEnum().terminal }
    }
    val filteredBookings = remember(allForSelectedDate, selectedSourceFilter, selectedStatusFilter) {
        allForSelectedDate.filter {
            selectedSourceFilter.matches(it) && selectedStatusFilter.matches(it)
        }
    }

    val activeSchedule = remember(selectedDateKey, daySchedules, clinicConfig, activeDoctor) {
        ClinicTimeUtils.resolveDaySchedule(selectedDateKey, daySchedules, clinicConfig, activeDoctor)
    }
    val dateAvailability = remember(activeSchedule, allForSelectedDate) {
        ClinicTimeUtils.computeDateAvailability(activeSchedule, allForSelectedDate)
    }

    val nextOpenDateKey = remember(managedDays, selectedDateKey, daySchedules, bookingsForActiveDoctor, clinicConfig, activeDoctor) {
        managedDays.firstOrNull { day ->
            day.dateKey > selectedDateKey && run {
                val sched = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, activeDoctor)
                val av = ClinicTimeUtils.computeDateAvailability(
                    sched,
                    bookingsForActiveDoctor.filter { it.slotDate == day.dateKey }
                )
                av.isClinicOpen && av.standardAvailable > 0
            }
        }?.dateKey
    }

    var bookingToReschedule by remember { mutableStateOf<Booking?>(null) }
    var showExtraDatePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ============================================================
        // 0. MULTI-DOCTOR SELECTOR BAR (APEX HEALTH CARE TEAM)
        // ============================================================
        item(key = "queue_doctor_selector_bar") {
            DoctorSelectorBar(
                doctors = safeDoctors,
                selectedDoctorId = activeDoctor.id,
                activeBookingCountsByDoctor = activeBookingCountsByDoctor,
                onSelectDoctor = onSelectDoctor
            )
        }

        // ============================================================
        // 1. DATE SELECTOR STRIP
        // ============================================================
        item(key = "queue_date_filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(managedDays, key = { it.dateKey }) { day ->
                    val activeCount = bookingsForActiveDoctor.count {
                        it.slotDate == day.dateKey && it.statusEnum() != BookingStatus.CANCELLED
                    }
                    val schedule = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, activeDoctor)
                    val closed = schedule.openStateEnum() == DateOpenState.CLOSED
                    FilterChip(
                        selected = day.dateKey == selectedDateKey,
                        onClick = { onSelectDate(day.dateKey) },
                        label = {
                            val title = day.relativePrefixEn ?: day.formattedShortDate
                            Text(if (closed) "$title • Leave" else "$title ($activeCount)")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("queue_date_chip_${day.dateKey}")
                    )
                }
            }
        }

        // ============================================================
        // 2. TOP LIVE STATUS CARDS: WINDOW STATE + TOTAL BOOKED / AVAILABLE / RESERVED
        // ============================================================
        item(key = "queue_live_capacity_cards") {
            val statusBadgeText = when {
                !dateAvailability.isClinicOpen -> "DOCTOR LEAVE / CLOSED"
                dateAvailability.isLockedByWindow -> "LOCKED (Opens ${dateAvailability.opensAtReadable.orEmpty()})"
                dateAvailability.isStandardFull -> "DAILY LIMIT REACHED"
                else -> "OPEN (${activeSchedule.bookingWindowRuleEnum().labelEn})"
            }
            val statusContainerColor = when {
                !dateAvailability.isClinicOpen -> MaterialTheme.colorScheme.errorContainer
                dateAvailability.isLockedByWindow -> MaterialTheme.colorScheme.secondaryContainer
                dateAvailability.isStandardFull -> ReviewVisitBadgeContainer
                else -> MaterialTheme.colorScheme.tertiaryContainer
            }
            val statusContentColor = when {
                !dateAvailability.isClinicOpen -> MaterialTheme.colorScheme.onErrorContainer
                dateAvailability.isLockedByWindow -> MaterialTheme.colorScheme.onSecondaryContainer
                dateAvailability.isStandardFull -> OnReviewVisitBadgeContainer
                else -> MaterialTheme.colorScheme.onTertiaryContainer
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Booking Window Status Pill + Date Notice
                Surface(
                    color = statusContainerColor,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HourglassTop,
                                contentDescription = null,
                                tint = statusContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = statusBadgeText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = statusContentColor
                                )
                                if (!activeSchedule.customNote.isNullOrBlank()) {
                                    Text(
                                        text = "Note: ${activeSchedule.customNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusContentColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                        Text(
                            text = ClinicTimeUtils.formatDateKeyReadable(selectedDateKey),
                            style = MaterialTheme.typography.labelMedium,
                            color = statusContentColor
                        )
                    }
                }

                // 3 Live Metric Cards: Total Booked | Available Seats | Reserved Remaining
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SeatMetricCard(
                        title = "Total Booked",
                        value = "${dateAvailability.standardBookedCount + dateAvailability.reservedBookedCount}",
                        subtitle = "Active queue",
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        accentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_total_booked")
                    )
                    SeatMetricCard(
                        title = "Available",
                        value = "${dateAvailability.standardAvailable}",
                        subtitle = "of ${dateAvailability.standardLimit} std",
                        containerColor = if (dateAvailability.isStandardFull) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                        },
                        accentColor = if (dateAvailability.isStandardFull) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_available_seats")
                    )
                    SeatMetricCard(
                        title = "Reserved Left",
                        value = "${dateAvailability.reservedAvailable}",
                        subtitle = "of ${dateAvailability.reservedQuota} quota",
                        containerColor = ReviewVisitBadgeContainer.copy(alpha = 0.7f),
                        accentColor = OnReviewVisitBadgeContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_reserved_remaining")
                    )
                }

                // Overflow & Extra/Next Date Action Banner when Standard Limit Reached
                if (dateAvailability.isStandardFull) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = ReviewVisitBadgeContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.25.dp, ReviewVisitBadgeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overflow_action_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Daily Standard Limit Reached (${dateAvailability.standardBookedCount}/${dateAvailability.standardLimit})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = OnReviewVisitBadgeContainer
                            )
                            Text(
                                text = "Assign urgent patients to one of the ${dateAvailability.reservedAvailable} remaining Reserved Seats, or shift to the Next Available / Extra Date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onAddCallOrWalkInBooking(activeDoctor.id, true) },
                                    enabled = !isSaving && dateAvailability.reservedAvailable > 0,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OnReviewVisitBadgeContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("overflow_assign_reserved_btn")
                                ) {
                                    Icon(Icons.Filled.Star, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reserved Seat", maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (nextOpenDateKey != null) {
                                            onSelectDate(nextOpenDateKey)
                                        } else {
                                            showExtraDatePicker = true
                                        }
                                    },
                                    enabled = !isSaving,
                                    border = BorderStroke(1.25.dp, OnReviewVisitBadgeContainer),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("overflow_next_or_extra_date_btn")
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (nextOpenDateKey != null) "Next Open Date" else "+ Extra Date",
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // 3. PROMINENT "+ ADD CALL / WALK-IN APPOINTMENT" + COPY SCHEDULE + CALL TIMER
        // ============================================================
        item(key = "queue_top_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onAddCallOrWalkInBooking(activeDoctor.id, false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("admin_add_phone_form_booking_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "+ Add Call / Walk-In for ${activeDoctor.name}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isToday = selectedDateKey == ClinicTimeUtils.todayDateKey()
                    OutlinedButton(
                        onClick = { onCopyScheduleForDate(activeDoctor, selectedDateKey, allForSelectedDate) },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_copy_schedule_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isToday) "Copy Today's Queue" else "Copy ${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)}",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Compact Call Stopwatch Control
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { if (callTimer.running) onStopCallTimer() else onStartCallTimer() },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (callTimer.running) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (callTimer.running) "Stop call timer" else "Start call timer",
                                    tint = if (callTimer.running) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = ClinicTimeUtils.formatStopwatch(callTimer.elapsedSeconds),
                                style = MonoTimingMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (callTimer.elapsedSeconds > 0L) {
                                IconButton(
                                    onClick = onResetCallTimer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Reset call timer",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // 4. SOURCE FILTER CHIPS (All Sources, Google Form, Phone Call, Walk-In)
        // ============================================================
        item(key = "queue_source_filter") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QueueSourceFilter.entries.forEach { src ->
                    val count = allForSelectedDate.count { src.matches(it) }
                    FilterChip(
                        selected = selectedSourceFilter == src,
                        onClick = { selectedSourceFilterName = src.name },
                        label = { Text("${src.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("queue_source_filter_${src.name}")
                    )
                }
            }
        }

        // ============================================================
        // 5. STATUS FILTER CHIPS (All, Waiting, Completed, Reserved/Overflow, Cancelled)
        // ============================================================
        item(key = "queue_status_filter") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QueueStatusFilter.entries.forEach { filter ->
                    val count = allForSelectedDate.count {
                        selectedSourceFilter.matches(it) && filter.matches(it)
                    }
                    FilterChip(
                        selected = selectedStatusFilter == filter,
                        onClick = { selectedStatusFilterName = filter.name },
                        label = { Text("${filter.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("queue_status_filter_${filter.name}")
                    )
                }
            }
        }

        // ============================================================
        // 6. UNIFIED PATIENT QUEUE CARDS (WITH UP/DOWN REORDERING)
        // ============================================================
        if (filteredBookings.isEmpty()) {
            item(key = "queue_empty") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No matching appointments for ${ClinicTimeUtils.formatDateKeyReadable(selectedDateKey)}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap \"+ Add Call / Walk-In Appointment\" above or sync incoming Google Form submissions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredBookings, key = { it.id }) { booking ->
                val activeIndex = activeWaitingForDate.indexOfFirst { it.id == booking.id }
                val prevActive = if (activeIndex > 0) activeWaitingForDate[activeIndex - 1] else null
                val nextActive = if (activeIndex in 0 until activeWaitingForDate.lastIndex) {
                    activeWaitingForDate[activeIndex + 1]
                } else null

                PatientQueueCard(
                    booking = booking,
                    enabled = !isSaving,
                    canMoveUp = prevActive != null,
                    canMoveDown = nextActive != null,
                    onMoveUp = { if (prevActive != null) onSwapBookingOrder(booking, prevActive) },
                    onMoveDown = { if (nextActive != null) onSwapBookingOrder(booking, nextActive) },
                    onCall = { onDialPatient(booking.patientPhone) },
                    onWhatsApp = { onWhatsAppPatient(booking) },
                    onReschedule = { bookingToReschedule = booking },
                    onMarkCompleted = { onUpdateStatus(booking, BookingStatus.COMPLETED) },
                    onCancelBooking = { onUpdateStatus(booking, BookingStatus.CANCELLED) },
                    onEdit = { onEditBooking(booking) },
                    onDelete = { onDeleteBooking(booking) }
                )
            }
        }
    }

    // Reschedule Dialog with Date Selector + Available Slots Dropdown
    val targetBooking = bookingToReschedule
    if (targetBooking != null) {
        RescheduleBookingDialog(
            booking = targetBooking,
            doctor = activeDoctor,
            allBookings = bookingsForActiveDoctor,
            blockedSlots = blockedSlots,
            daySchedules = daySchedules,
            clinicConfig = clinicConfig,
            isSaving = isSaving,
            onDismiss = { bookingToReschedule = null },
            onConfirmSwap = { newDateKey, newSlot ->
                onRescheduleBooking(targetBooking, newDateKey, newSlot.label, newSlot.minutes)
                bookingToReschedule = null
            }
        )
    }

    // Extra Date Picker for Overflow Handling
    if (showExtraDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showExtraDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = pickerState.selectedDateMillis
                        if (millis != null) {
                            val newDateKey = ClinicTimeUtils.formatEpochMillisToDateKey(millis)
                            onAddClinicDate(activeDoctor.id, newDateKey)
                        }
                        showExtraDatePicker = false
                    }
                ) {
                    Text("Open Extra Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExtraDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun SeatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    containerColor: androidx.compose.ui.graphics.Color,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MonoTimingLarge.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PatientQueueCard(
    booking: Booking,
    enabled: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onReschedule: () -> Unit,
    onMarkCompleted: () -> Unit,
    onCancelBooking: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val status = booking.statusEnum()
    val visit = booking.visitTypeEnum()
    val channel = booking.channelEnum()
    val isReview = visit == VisitType.REVIEW
    val isReservedSeat = booking.seatPoolEnum() == SeatPool.RESERVED

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = if (status == BookingStatus.CANCELLED) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                status == BookingStatus.CANCELLED -> MaterialTheme.colorScheme.outlineVariant
                isReservedSeat -> ReviewVisitBadgeBorder
                isReview -> ReviewVisitBadgeBorder
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queue_card_${booking.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Token # + Slot Time + Status Badge + Up/Down Queue Reorder Arrows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ) {
                        Text(
                            text = booking.tokenNumber,
                            style = MonoTimingSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = booking.slotTimeLabel,
                        style = MonoTimingLarge.copy(fontSize = 18.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!status.terminal) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = enabled && canMoveUp,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("queue_move_up_${booking.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Move patient earlier in queue",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = enabled && canMoveDown,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("queue_move_down_${booking.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Move patient later in queue",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        color = when (status) {
                            BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN -> MaterialTheme.colorScheme.primaryContainer
                            BookingStatus.COMPLETED -> MaterialTheme.colorScheme.tertiaryContainer
                            BookingStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                        },
                        shape = CircleShape
                    ) {
                        Text(
                            text = when (status) {
                                BookingStatus.CONFIRMED -> "Waiting"
                                BookingStatus.CHECKED_IN -> "Checked In"
                                BookingStatus.COMPLETED -> "Completed"
                                BookingStatus.CANCELLED -> "Cancelled"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = when (status) {
                                BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN -> MaterialTheme.colorScheme.onPrimaryContainer
                                BookingStatus.COMPLETED -> MaterialTheme.colorScheme.onTertiaryContainer
                                BookingStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Row 2: Source Badge (Google Form / Phone Call / Walk-In) + Reserved Seat Badge
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (sourceIcon, sourceLabel, sourceBg, sourceFg) = when (channel) {
                    BookingChannel.GOOGLE_FORM -> Quad(
                        Icons.Filled.Description,
                        "Google Form",
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    BookingChannel.WALK_IN -> Quad(
                        Icons.Filled.DirectionsWalk,
                        "Walk-In",
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                        MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    else -> Quad(
                        Icons.Filled.PhoneInTalk,
                        "Phone Call",
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(color = sourceBg, shape = CircleShape) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(sourceIcon, contentDescription = null, tint = sourceFg, modifier = Modifier.size(13.dp))
                        Text(
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = sourceFg
                        )
                    }
                }

                if (isReservedSeat) {
                    Surface(
                        color = ReviewVisitBadgeContainer,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ReviewVisitBadgeBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = OnReviewVisitBadgeContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Reserved Seat",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OnReviewVisitBadgeContainer
                            )
                        }
                    }
                }
            }

            // Row 3: Patient Name, Age, Phone Number + Direct One-Tap Call & WhatsApp Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = buildString {
                            append(booking.patientName)
                            if (!booking.patientAge.isNullOrBlank()) {
                                append(" • ${booking.patientAge} yrs")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = booking.patientPhone,
                        style = MonoTimingMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onCall,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("queue_call_${booking.id}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Call ${booking.patientName}",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onWhatsApp,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("queue_whatsapp_${booking.id}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "WhatsApp ${booking.patientName}",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Row 4: Color-coded Visit Type Badge (Blue = Primary, Purple = Review) + Prominent Last Appointment Date
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = if (isReview) ReviewVisitBadgeContainer else PrimaryVisitBadgeContainer,
                    shape = CircleShape,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isReview) ReviewVisitBadgeBorder else PrimaryVisitBadgeBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isReview) Icons.Filled.EventRepeat else Icons.Filled.PersonAddAlt1,
                            contentDescription = null,
                            tint = if (isReview) OnReviewVisitBadgeContainer else OnPrimaryVisitBadgeContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isReview) "Review Visit" else "Primary Consultation",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isReview) OnReviewVisitBadgeContainer else OnPrimaryVisitBadgeContainer
                        )
                    }
                }

                if (isReview) {
                    Surface(
                        color = ReviewVisitBadgeContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, ReviewVisitBadgeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("queue_last_visit_${booking.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = OnReviewVisitBadgeContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Last Appointment Date: ${booking.lastVisitDate?.takeIf { it.isNotBlank() } ?: "Unknown"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = OnReviewVisitBadgeContainer
                            )
                        }
                    }
                }
            }

            // Recorded Timing Metadata
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = buildString {
                        append("Recorded ${ClinicTimeUtils.formatTimestampForLog(booking.recordedAt, booking.recordedTimeLabel)}")
                        if (channel == BookingChannel.PHONE_CALL && booking.callDurationSeconds > 0L) {
                            append(" • Call ${ClinicTimeUtils.formatDurationSeconds(booking.callDurationSeconds)}")
                        }
                    },
                    style = MonoTimingSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Row 5: Queue Actions — Reschedule, Mark Completed, Cancel Booking (+ Edit/Delete)
            if (!status.terminal) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReschedule,
                            enabled = enabled,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("queue_reschedule_${booking.id}")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reschedule", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = onMarkCompleted,
                            enabled = enabled,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            modifier = Modifier
                                .weight(1.15f)
                                .heightIn(min = 44.dp)
                                .testTag("queue_complete_${booking.id}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mark Completed", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onCancelBooking,
                            enabled = enabled,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("queue_cancel_${booking.id}")
                        ) {
                            Icon(Icons.Filled.Cancel, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel & Free Seat")
                        }

                        Row {
                            IconButton(onClick = onEdit, enabled = enabled) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit booking details")
                            }
                            IconButton(onClick = onDelete, enabled = enabled) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete booking",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (status == BookingStatus.CANCELLED) {
                            "Slot & seat freed automatically"
                        } else {
                            "Consultation completed"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onDelete, enabled = enabled) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete booking",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RescheduleBookingDialog(
    booking: Booking,
    doctor: DoctorProfile,
    allBookings: List<Booking>,
    blockedSlots: List<BlockedSlot>,
    daySchedules: Map<String, DaySchedule>,
    clinicConfig: ClinicConfig,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmSwap: (newDateKey: String, newSlot: ScheduledSlot) -> Unit
) {
    val openDates = remember(daySchedules, clinicConfig, doctor) {
        ClinicTimeUtils.buildManagedDateChips(daySchedules, defaultUpcomingCount = 7, doctorId = doctor.id)
            .filter { day ->
                ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, doctor)
                    .openStateEnum() == DateOpenState.OPEN
            }
    }

    var targetDateKey by remember {
        mutableStateOf(
            if (openDates.any { it.dateKey == booking.slotDate }) booking.slotDate
            else openDates.firstOrNull()?.dateKey ?: booking.slotDate
        )
    }

    val availableSlots = remember(targetDateKey, allBookings, blockedSlots, daySchedules, clinicConfig, booking, doctor) {
        val schedule = ClinicTimeUtils.resolveDaySchedule(targetDateKey, daySchedules, clinicConfig, doctor)
        val takenMinutes = mutableSetOf<Long>()
        allBookings
            .filter {
                it.slotDate == targetDateKey &&
                    it.statusEnum() != BookingStatus.CANCELLED &&
                    it.id != booking.id
            }
            .forEach { takenMinutes.add(it.slotMinutes) }
        blockedSlots
            .filter { it.slotDate == targetDateKey }
            .forEach { takenMinutes.add(it.slotMinutes) }

        schedule.slots.filter { slot ->
            val isSameExactSlot = targetDateKey == booking.slotDate && slot.minutes == booking.slotMinutes
            !isSameExactSlot &&
                slot.blockStateEnum() == SlotBlockState.OPEN &&
                !takenMinutes.contains(slot.minutes)
        }
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var chosenSlot by remember { mutableStateOf(availableSlots.firstOrNull()) }

    LaunchedEffect(targetDateKey, availableSlots) {
        if (chosenSlot == null || availableSlots.none { it.slotId == chosenSlot?.slotId }) {
            chosenSlot = availableSlots.firstOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Reschedule ${booking.patientName}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Current: ${ClinicTimeUtils.formatDateKeyReadable(booking.slotDate)} at ${booking.slotTimeLabel}. Old slot will reopen automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Choose Date",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    openDates.forEach { day ->
                        FilterChip(
                            selected = day.dateKey == targetDateKey,
                            onClick = { targetDateKey = day.dateKey },
                            label = {
                                Text(day.relativePrefixEn ?: day.formattedShortDate)
                            }
                        )
                    }
                }

                Text(
                    text = "Available Time Slots (${availableSlots.size})",
                    style = MaterialTheme.typography.labelLarge
                )

                if (availableSlots.isEmpty()) {
                    Text(
                        text = "No other open slots available on this date. Pick another date above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = chosenSlot?.let { "${it.label} (${it.periodEnum().titleEn})" } ?: "Select a slot",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("reschedule_slot_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            availableSlots.forEach { slot ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(slot.label, style = MonoTimingMedium)
                                            Text(
                                                text = slot.periodEnum().titleEn,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        chosenSlot = slot
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slot = chosenSlot
                    if (slot != null) {
                        onConfirmSwap(targetDateKey, slot)
                    }
                },
                enabled = !isSaving && chosenSlot != null,
                modifier = Modifier.testTag("reschedule_confirm_button")
            ) {
                Text("Swap Slot")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}
