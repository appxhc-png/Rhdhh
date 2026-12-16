package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BlockedSlot
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.ClinicConfig
import com.example.data.ClinicService
import com.example.data.ClinicStatus
import com.example.data.ClinicTimeUtils
import com.example.data.DateAvailabilitySnapshot
import com.example.data.DateOpenState
import com.example.data.DayChipItem
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.ScheduledSlot
import com.example.data.SlotBlockState
import com.example.data.SlotPeriod
import com.example.data.VisitType
import com.example.ui.theme.MalayalamLabelStyle
import com.example.ui.theme.MalayalamTitleStyle
import com.example.ui.theme.MonoTimingMedium
import com.example.ui.theme.MonoTimingSmall
import com.example.ui.theme.OnReviewVisitBadgeContainer
import com.example.ui.theme.ReviewVisitBadgeBorder
import com.example.ui.theme.ReviewVisitBadgeContainer

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PatientBookingScreen(
    clinicConfig: ClinicConfig,
    doctors: List<DoctorProfile>,
    services: List<ClinicService>,
    bookings: List<Booking>,
    blockedSlots: List<BlockedSlot>,
    daySchedules: Map<String, DaySchedule>,
    isSaving: Boolean,
    onCallClinic: (String) -> Unit,
    onOpenGoogleForm: (String) -> Unit,
    onOpenStaffAdminLogin: () -> Unit,
    onConfirmBooking: (
        doctorId: String,
        doctorName: String,
        patientName: String,
        patientPhone: String,
        patientAge: String?,
        visitType: VisitType,
        lastVisitDate: String?,
        slotDate: String,
        slotTimeLabel: String,
        slotMinutes: Long,
        useReservedSeat: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDoctors = remember(doctors) {
        doctors.filter { it.active }.ifEmpty { doctors.ifEmpty { DoctorProfile.defaultDoctors() } }
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedDoctorId by rememberSaveable {
        mutableStateOf(activeDoctors.firstOrNull()?.id ?: DoctorProfile.DEFAULT_PRIMARY_DOCTOR_ID)
    }
    val activeDoctor = remember(activeDoctors, selectedDoctorId) {
        activeDoctors.firstOrNull { it.id == selectedDoctorId } ?: activeDoctors.first()
    }

    val doctorBookings = remember(bookings, activeDoctor.id) {
        bookings.filter { it.resolvedDoctorId() == activeDoctor.id }
    }

    val managedDays = remember(daySchedules, activeDoctor.id) {
        ClinicTimeUtils.buildManagedDateChips(
            schedules = daySchedules,
            defaultUpcomingCount = 7,
            doctorId = activeDoctor.id
        )
    }
    val openDays = remember(managedDays, daySchedules, clinicConfig, activeDoctor) {
        managedDays.filter { day ->
            ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, activeDoctor)
                .openStateEnum() == DateOpenState.OPEN
        }
    }

    val bookingsByDate = remember(doctorBookings) {
        doctorBookings.groupBy { it.slotDate }
    }

    val availabilityByDate: Map<String, DateAvailabilitySnapshot> = remember(
        openDays,
        daySchedules,
        clinicConfig,
        activeDoctor,
        bookingsByDate
    ) {
        openDays.associate { day ->
            val schedule = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, activeDoctor)
            day.dateKey to ClinicTimeUtils.computeDateAvailability(
                schedule = schedule,
                bookingsForDate = bookingsByDate[day.dateKey].orEmpty()
            )
        }
    }

    var selectedDateKey by rememberSaveable {
        mutableStateOf(
            if (clinicConfig.statusEnum() == ClinicStatus.NEXT_TOMORROW && openDays.size > 1) {
                openDays[1].dateKey
            } else {
                openDays.firstOrNull()?.dateKey ?: ClinicTimeUtils.todayDateKey()
            }
        )
    }
    val effectiveDateKey = if (openDays.any { it.dateKey == selectedDateKey }) {
        selectedDateKey
    } else {
        openDays.firstOrNull()?.dateKey ?: selectedDateKey
    }

    val activeSchedule = remember(effectiveDateKey, daySchedules, clinicConfig, activeDoctor) {
        ClinicTimeUtils.resolveDaySchedule(effectiveDateKey, daySchedules, clinicConfig, activeDoctor)
    }
    val selectedAvail = availabilityByDate[effectiveDateKey]
        ?: remember(activeSchedule, bookingsByDate, effectiveDateKey) {
            ClinicTimeUtils.computeDateAvailability(
                schedule = activeSchedule,
                bookingsForDate = bookingsByDate[effectiveDateKey].orEmpty()
            )
        }

    var claimReservedForDate by rememberSaveable { mutableStateOf<String?>(null) }
    val usingReservedSeat = selectedAvail.canPatientBookReserved &&
        claimReservedForDate == "${activeDoctor.id}__$effectiveDateKey"
    val canBookSelectedDate = selectedAvail.canPatientBookStandard || usingReservedSeat

    val nextAvailableDateChip = remember(openDays, availabilityByDate, effectiveDateKey) {
        openDays.firstOrNull { day ->
            day.dateKey > effectiveDateKey && availabilityByDate[day.dateKey]?.canPatientBookStandard == true
        } ?: openDays.firstOrNull { day ->
            day.dateKey != effectiveDateKey && availabilityByDate[day.dateKey]?.canPatientBookStandard == true
        }
    }

    val morningSlots = remember(activeSchedule.slots) {
        activeSchedule.slots.filter { it.periodEnum() == SlotPeriod.MORNING }
    }
    val eveningSlots = remember(activeSchedule.slots) {
        activeSchedule.slots.filter { it.periodEnum() == SlotPeriod.EVENING }
    }

    var selectedVisitTypeWire by rememberSaveable { mutableStateOf(VisitType.PRIMARY.wireValue) }
    val selectedVisitType = VisitType.fromRaw(selectedVisitTypeWire)

    var lastVisitSelection by rememberSaveable { mutableStateOf("") }
    var showLastVisitDatePicker by remember { mutableStateOf(false) }

    var selectedSlotId by rememberSaveable { mutableStateOf<String?>(null) }
    var patientName by rememberSaveable { mutableStateOf("") }
    var patientPhone by rememberSaveable { mutableStateOf("") }
    var patientAge by rememberSaveable { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    val occupiedMinutesForSelectedDate: Set<Long> = remember(doctorBookings, blockedSlots, effectiveDateKey) {
        buildSet {
            doctorBookings
                .filter { it.slotDate == effectiveDateKey && it.statusEnum() != BookingStatus.CANCELLED }
                .forEach { add(it.slotMinutes) }
            blockedSlots
                .filter { it.slotDate == effectiveDateKey }
                .forEach { add(it.slotMinutes) }
        }
    }

    val selectedSlotObj = remember(activeSchedule.slots, selectedSlotId, occupiedMinutesForSelectedDate, canBookSelectedDate) {
        if (!canBookSelectedDate) return@remember null
        val id = selectedSlotId ?: return@remember null
        activeSchedule.slots.firstOrNull { slot ->
            slot.slotId == id &&
                slot.blockStateEnum() == SlotBlockState.OPEN &&
                !occupiedMinutesForSelectedDate.contains(slot.minutes)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // HEADER & INSTANT ACTION BAR
        item(key = "public_apex_header") {
            PublicApexHeaderCard(
                clinicConfig = clinicConfig,
                activeDoctorFormUrl = activeDoctor.resolvedFormUrl(clinicConfig.googleFormUrl),
                onCallClinic = { onCallClinic(clinicConfig.clinicPhone) },
                onOpenGoogleForm = { onOpenGoogleForm(activeDoctor.resolvedFormUrl(clinicConfig.googleFormUrl)) },
                onOpenStaffAdminLogin = onOpenStaffAdminLogin
            )
        }

        // BILINGUAL TWO-TAB PATIENT NAVIGATION
        item(key = "public_patient_tabs") {
            PatientPortalTabSwitcher(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }

        if (selectedTab == 1) {
            // PATIENT TAB B: SERVICES & DOCTOR TIMINGS DIRECTORY
            item(key = "public_services_directory") {
                PublicServicesDirectorySection(
                    clinicConfig = clinicConfig,
                    doctors = activeDoctors,
                    services = services,
                    onBookDoctorClick = { doc ->
                        selectedDoctorId = doc.id
                        selectedSlotId = null
                        claimReservedForDate = null
                        validationMessage = null
                        selectedTab = 0
                    }
                )
            }
        } else {
            // =========================================================================
            // PATIENT TAB A: ULTRA-SIMPLE 4-STEP APPOINTMENT BOOKING FLOW
            // =========================================================================

            // STEP 1: SELECT DOCTOR (ഡോക്ടറെ തിരഞ്ഞെടുക്കുക)
            item(key = "step_1_select_doctor") {
                StepSectionCard(
                    stepNumber = "1",
                    titleEn = "Select Doctor",
                    titleMl = "ഡോക്ടറെ തിരഞ്ഞെടുക്കുക"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        activeDoctors.forEach { doc ->
                            val isSelected = doc.id == activeDoctor.id
                            val todaySched = remember(doc, daySchedules, clinicConfig) {
                                ClinicTimeUtils.resolveDaySchedule(
                                    ClinicTimeUtils.todayDateKey(),
                                    daySchedules,
                                    clinicConfig,
                                    doc
                                )
                            }
                            PublicDoctorSelectionCard(
                                doctor = doc,
                                todayTimings = ClinicTimeUtils.formatScheduleTimingsSummary(todaySched),
                                selected = isSelected,
                                onClick = {
                                    selectedDoctorId = doc.id
                                    selectedSlotId = null
                                    claimReservedForDate = null
                                    validationMessage = null
                                }
                            )
                        }
                    }
                }
            }

            // STEP 2: SELECT DATE & CHECK SEAT AVAILABILITY (തീയതി തിരഞ്ഞെടുക്കുക)
            item(key = "step_2_select_date") {
                StepSectionCard(
                    stepNumber = "2",
                    titleEn = "Select Date",
                    titleMl = stringResource(R.string.step1_title_ml)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (openDays.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${activeDoctor.name} has no open dates right now. Please select another doctor or call reception.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(openDays, key = { "${activeDoctor.id}_${it.dateKey}" }) { day ->
                                    val avail = availabilityByDate[day.dateKey]
                                        ?: ClinicTimeUtils.computeDateAvailability(
                                            schedule = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, clinicConfig, activeDoctor),
                                            bookingsForDate = bookingsByDate[day.dateKey].orEmpty()
                                        )
                                    DateSelectionCard(
                                        day = day,
                                        availability = avail,
                                        selected = day.dateKey == effectiveDateKey,
                                        onClick = {
                                            selectedDateKey = day.dateKey
                                            selectedSlotId = null
                                            validationMessage = null
                                            if (claimReservedForDate != "${activeDoctor.id}__${day.dateKey}") {
                                                claimReservedForDate = null
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // 24h / 48h Window Lock Banner
                        if (selectedAvail.isLockedByWindow) {
                            BookingWindowLockedBanner(
                                availability = selectedAvail,
                                nextAvailableDay = nextAvailableDateChip,
                                onJumpToNextAvailable = { next ->
                                    selectedDateKey = next.dateKey
                                    selectedSlotId = null
                                    claimReservedForDate = null
                                    validationMessage = null
                                }
                            )
                        } else if (selectedAvail.isStandardFull) {
                            // Standard Seats Reached 0 -> Overflow / Next Date / Reserved Seat Prompt
                            DailyLimitReachedBanner(
                                availability = selectedAvail,
                                usingReservedSeat = usingReservedSeat,
                                nextAvailableDay = nextAvailableDateChip,
                                onJumpToNextAvailable = { next ->
                                    selectedDateKey = next.dateKey
                                    selectedSlotId = null
                                    claimReservedForDate = null
                                    validationMessage = null
                                },
                                onClaimReservedSeat = {
                                    claimReservedForDate = "${activeDoctor.id}__$effectiveDateKey"
                                    validationMessage = null
                                },
                                onCallClinic = { onCallClinic(clinicConfig.clinicPhone) }
                            )
                        }
                    }
                }
            }

            // STEP 3: VISIT TYPE & TIME SLOT (സന്ദർശന രീതിയും സമയവും)
            item(key = "step_3_visit_and_slot") {
                StepSectionCard(
                    stepNumber = "3",
                    titleEn = "Visit Type & Time Slot",
                    titleMl = "സന്ദർശന രീതിയും സമയവും"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Primary Consultation vs Review Visit Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VisitTypeBigCard(
                                visitType = VisitType.PRIMARY,
                                icon = Icons.Filled.PersonAddAlt1,
                                selected = selectedVisitType == VisitType.PRIMARY,
                                onClick = {
                                    selectedVisitTypeWire = VisitType.PRIMARY.wireValue
                                    validationMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("visit_type_primary_card")
                            )
                            VisitTypeBigCard(
                                visitType = VisitType.REVIEW,
                                icon = Icons.Filled.EventRepeat,
                                selected = selectedVisitType == VisitType.REVIEW,
                                onClick = {
                                    selectedVisitTypeWire = VisitType.REVIEW.wireValue
                                    validationMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("visit_type_review_card")
                            )
                        }

                        // Smoothly Expand "Last Appointment Date / അവസാനമായി വന്ന തീയതി" for Review Visit
                        AnimatedVisibility(
                            visible = selectedVisitType == VisitType.REVIEW,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                color = ReviewVisitBadgeContainer.copy(alpha = 0.65f),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.5.dp, ReviewVisitBadgeBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_last_visit_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.label_last_visit_en),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = OnReviewVisitBadgeContainer
                                        )
                                        Text(
                                            text = stringResource(R.string.label_last_visit_ml),
                                            style = MalayalamLabelStyle,
                                            color = OnReviewVisitBadgeContainer.copy(alpha = 0.85f)
                                        )
                                    }

                                    // 2x2 One-Tap Quick Buttons
                                    val options = ClinicTimeUtils.lastVisitQuickOptions
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        options.chunked(2).forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowItems.forEach { option ->
                                                    val isChosen = lastVisitSelection == option.value
                                                    Surface(
                                                        onClick = {
                                                            lastVisitSelection = option.value
                                                            validationMessage = null
                                                        },
                                                        shape = MaterialTheme.shapes.medium,
                                                        color = if (isChosen) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceContainerLowest
                                                        },
                                                        border = BorderStroke(
                                                            width = if (isChosen) 2.dp else 1.dp,
                                                            color = if (isChosen) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.outline
                                                            }
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 56.dp)
                                                            .testTag("last_visit_option_${option.value}")
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Text(
                                                                text = option.labelEn,
                                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                                color = if (isChosen) {
                                                                    MaterialTheme.colorScheme.onPrimary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                },
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = option.labelMl,
                                                                style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                                                                color = if (isChosen) {
                                                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Optional Simple Calendar Date Picker
                                    val isCustomDateSelected = lastVisitSelection.isNotEmpty() &&
                                        ClinicTimeUtils.lastVisitQuickOptions.none { it.value == lastVisitSelection }
                                    OutlinedButton(
                                        onClick = { showLastVisitDatePicker = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("pick_last_visit_date_button"),
                                        shape = MaterialTheme.shapes.medium,
                                        border = BorderStroke(
                                            width = if (isCustomDateSelected) 2.dp else 1.dp,
                                            color = if (isCustomDateSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            }
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isCustomDateSelected) {
                                                "Selected: $lastVisitSelection"
                                            } else {
                                                stringResource(R.string.label_pick_custom_date)
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Pick Time Slot Header
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Choose Time Slot",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.step3_title_ml),
                                style = MalayalamLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!activeSchedule.customNote.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Clinic Notice: ${activeSchedule.customNote}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (!canBookSelectedDate) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (selectedAvail.isLockedByWindow) {
                                        "Slots unlock at ${selectedAvail.opensAtReadable.orEmpty()} / ബുക്കിംഗ് ഉടൻ ആരംഭിക്കും."
                                    } else {
                                        "Standard daily seats are full. Select Next Available Date or Claim a Reserved Seat in Step 2 / അടുത്ത തീയതി തിരഞ്ഞെടുക്കുക."
                                    },
                                    style = MalayalamLabelStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else if (morningSlots.isEmpty() && eveningSlots.isEmpty()) {
                            Text(
                                text = "No time slots available for this date. Please choose another date or call the clinic.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            if (morningSlots.isNotEmpty()) {
                                SlotGroupSection(
                                    period = SlotPeriod.MORNING,
                                    icon = Icons.Filled.WbSunny,
                                    slots = morningSlots,
                                    occupiedMinutes = occupiedMinutesForSelectedDate,
                                    selectedSlotId = selectedSlotObj?.slotId,
                                    onSelectSlot = { slot ->
                                        selectedSlotId = slot.slotId
                                        validationMessage = null
                                    }
                                )
                            }

                            if (morningSlots.isNotEmpty() && eveningSlots.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }

                            if (eveningSlots.isNotEmpty()) {
                                SlotGroupSection(
                                    period = SlotPeriod.EVENING,
                                    icon = Icons.Filled.NightsStay,
                                    slots = eveningSlots,
                                    occupiedMinutes = occupiedMinutesForSelectedDate,
                                    selectedSlotId = selectedSlotObj?.slotId,
                                    onSelectSlot = { slot ->
                                        selectedSlotId = slot.slotId
                                        validationMessage = null
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // STEP 4: PATIENT DETAILS & INSTANT DIGITAL TOKEN
            item(key = "step_4_details") {
                StepSectionCard(
                    stepNumber = "4",
                    titleEn = "Patient Details",
                    titleMl = stringResource(R.string.step4_title_ml)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Selection Summary Strip for Elderly/Low-Literacy Verification
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = activeDoctor.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = ClinicTimeUtils.formatDateKeyReadable(effectiveDateKey),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${selectedVisitType.titleEn} • ${selectedVisitType.titleMl}",
                                        style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (usingReservedSeat) {
                                        Text(
                                            text = "★ Reserved Seat / റിസർവ്ഡ് സീറ്റ്",
                                            style = MalayalamLabelStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                            color = OnReviewVisitBadgeContainer
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = if (selectedSlotObj != null) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    },
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = selectedSlotObj?.label ?: "Pick Time",
                                        style = MonoTimingMedium,
                                        color = if (selectedSlotObj != null) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = patientName,
                            onValueChange = {
                                patientName = it.take(100)
                                validationMessage = null
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.label_patient_name_bilingual),
                                    style = MalayalamLabelStyle
                                )
                            },
                            textStyle = MaterialTheme.typography.titleMedium,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patient_name_field")
                        )

                        OutlinedTextField(
                            value = patientPhone,
                            onValueChange = { input ->
                                patientPhone = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(30)
                                validationMessage = null
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.label_patient_phone_bilingual),
                                    style = MalayalamLabelStyle
                                )
                            },
                            textStyle = MonoTimingMedium.copy(fontSize = 17.sp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patient_phone_field")
                        )

                        OutlinedTextField(
                            value = patientAge,
                            onValueChange = { input ->
                                patientAge = input.filter { it.isDigit() }.take(3)
                                validationMessage = null
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.label_patient_age_bilingual),
                                    style = MalayalamLabelStyle
                                )
                            },
                            textStyle = MonoTimingMedium.copy(fontSize = 17.sp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patient_age_field")
                        )

                        if (validationMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = validationMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        // BIG GREEN CONFIRM APPOINTMENT BUTTON
                        Button(
                            onClick = {
                                val cleanName = patientName.trim()
                                val cleanPhone = patientPhone.trim()
                                val slot = selectedSlotObj
                                when {
                                    !canBookSelectedDate -> {
                                        validationMessage = if (selectedAvail.isLockedByWindow) {
                                            "Booking opens at ${selectedAvail.opensAtReadable.orEmpty()} / ബുക്കിംഗ് ഇതുവരെ ആരംഭിച്ചിട്ടില്ല."
                                        } else {
                                            "Daily limit reached. Pick Next Available Date or Claim a Reserved Seat in Step 2."
                                        }
                                    }
                                    slot == null -> {
                                        validationMessage = "Please choose an available time slot in Step 3 / ദയവായി സമയം തിരഞ്ഞെടുക്കുക."
                                    }
                                    cleanName.isEmpty() -> {
                                        validationMessage = "Please enter patient name / ദയവായി പേര് നൽകുക."
                                    }
                                    cleanPhone.length < 7 -> {
                                        validationMessage = "Please enter a valid phone number / ശരിയായ ഫോൺ നമ്പർ നൽകുക."
                                    }
                                    else -> {
                                        onConfirmBooking(
                                            activeDoctor.id,
                                            activeDoctor.name,
                                            cleanName,
                                            cleanPhone,
                                            patientAge.trim().ifEmpty { null },
                                            selectedVisitType,
                                            if (selectedVisitType == VisitType.REVIEW) {
                                                lastVisitSelection.ifBlank { "Don't Remember" }
                                            } else null,
                                            effectiveDateKey,
                                            slot.label,
                                            slot.minutes,
                                            usingReservedSeat
                                        )
                                        // Clear patient inputs after submission
                                        patientName = ""
                                        patientPhone = ""
                                        patientAge = ""
                                        selectedSlotId = null
                                    }
                                }
                            },
                            enabled = !isSaving && canBookSelectedDate,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .testTag("confirm_appointment_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(12.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Confirm Appointment",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "ബുക്കിംഗ് ഉറപ്പാക്കുക",
                                    style = MalayalamLabelStyle.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.95f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLastVisitDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showLastVisitDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            lastVisitSelection = ClinicTimeUtils.formatEpochMillisToReadableDate(millis)
                        }
                        showLastVisitDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLastVisitDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PublicApexHeaderCard(
    clinicConfig: ClinicConfig,
    activeDoctorFormUrl: String,
    onCallClinic: () -> Unit,
    onOpenGoogleForm: () -> Unit,
    onOpenStaffAdminLogin: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Deep Medical Teal Branding Band + Discrete Staff / Admin Login Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.onPrimary,
                                shape = CircleShape,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalHospital,
                                        contentDescription = "Apex Health Care emblem",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = clinicConfig.clinicName,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Clinic Services & Appointment Portal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Discrete Staff / Admin Login Button in Top-Right Corner
                        Surface(
                            onClick = onOpenStaffAdminLogin,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("public_staff_admin_login_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Staff or Admin Login",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Staff Login",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveClinicStatusPill(status = clinicConfig.statusEnum())
                        Text(
                            text = clinicConfig.morningHours,
                            style = MonoTimingSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Instant Action Bar: Large Green Call Clinic + Secondary Book via Google Form
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCallClinic,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("call_clinic_to_book_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Call Clinic to Book",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "വിളിച്ചു ബുക്ക് ചെയ്യാൻ • ${clinicConfig.clinicPhone}",
                            style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.94f)
                        )
                    }
                }

                if (activeDoctorFormUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = onOpenGoogleForm,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("open_google_form_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Book via Google Form / ഗൂഗിൾ ഫോം",
                            style = MalayalamLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientPortalTabSwitcher(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PatientTabPill(
                titleEn = "Book Appointment",
                titleMl = "ബുക്കിംഗ്",
                icon = Icons.Filled.CalendarMonth,
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("public_tab_book_appointment")
            )
            PatientTabPill(
                titleEn = "Services & Timings",
                titleMl = "സേവനങ്ങളും സമയവും",
                icon = Icons.Filled.MedicalServices,
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("public_tab_services_timings")
            )
        }
    }
}

@Composable
private fun PatientTabPill(
    titleEn: String,
    titleMl: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = titleEn,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = titleMl,
                    style = MalayalamLabelStyle.copy(fontSize = 11.sp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PublicDoctorSelectionCard(
    doctor: DoctorProfile,
    todayTimings: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.25.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .testTag("public_doctor_card_${doctor.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (selected) Icons.Filled.Check else Icons.Filled.LocalHospital,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = doctor.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${doctor.qualification} • ${doctor.specialty}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = todayTimings,
                        style = MonoTimingSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSectionCard(
    stepNumber: String,
    titleEn: String,
    titleMl: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stepNumber,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Column {
                    Text(
                        text = titleEn,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = titleMl,
                        style = MalayalamTitleStyle.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun DateSelectionCard(
    day: DayChipItem,
    availability: DateAvailabilitySnapshot,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isLocked = availability.isLockedByWindow
    val isFull = availability.isStandardFull && !availability.canPatientBookReserved
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primary
        isLocked -> MaterialTheme.colorScheme.surfaceContainerLow
        isFull -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = when {
                selected -> MaterialTheme.colorScheme.primary
                isFull -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .width(178.dp)
            .heightIn(min = 104.dp)
            .testTag("patient_date_card_${day.dateKey}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!day.relativePrefixEn.isNullOrBlank()) {
                Text(
                    text = "${day.relativePrefixEn} • ${day.relativePrefixMl.orEmpty()}",
                    style = MalayalamLabelStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) contentColor.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = day.formattedShortDate,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )

            when {
                isLocked -> {
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Booking Opens Soon",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) contentColor else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "ബുക്കിംഗ് ഉടൻ ആരംഭിക്കും",
                        style = MalayalamLabelStyle.copy(fontSize = 11.sp),
                        color = if (selected) contentColor.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                availability.isStandardFull -> {
                    Text(
                        text = "Daily Limit Reached",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) contentColor else MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                    Text(
                        text = "${availability.reservedAvailable} Reserved / ${availability.reservedAvailable} റിസർവ്ഡ്",
                        style = MalayalamLabelStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = if (selected) contentColor.copy(alpha = 0.92f) else OnReviewVisitBadgeContainer,
                        maxLines = 1
                    )
                }

                else -> {
                    Text(
                        text = "${availability.standardAvailable} Available / ${availability.standardAvailable} ഒഴിവുണ്ട്",
                        style = MalayalamLabelStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = if (selected) contentColor else MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${availability.reservedAvailable} Reserved / ${availability.reservedAvailable} റിസർവ്ഡ്",
                        style = MalayalamLabelStyle.copy(fontSize = 11.sp),
                        color = if (selected) contentColor.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BookingWindowLockedBanner(
    availability: DateAvailabilitySnapshot,
    nextAvailableDay: DayChipItem?,
    onJumpToNextAvailable: (DayChipItem) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_window_locked_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Booking Opens Soon / ബുക്കിംഗ് ഉടൻ ആരംഭിക്കും",
                        style = MalayalamLabelStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (!availability.opensAtReadable.isNullOrBlank()) {
                        Text(
                            text = "Opens at ${availability.opensAtReadable}",
                            style = MonoTimingSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            if (nextAvailableDay != null) {
                OutlinedButton(
                    onClick = { onJumpToNextAvailable(nextAvailableDay) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Switch to Open Date (${nextAvailableDay.formattedShortDate})")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DailyLimitReachedBanner(
    availability: DateAvailabilitySnapshot,
    usingReservedSeat: Boolean,
    nextAvailableDay: DayChipItem?,
    onJumpToNextAvailable: (DayChipItem) -> Unit,
    onClaimReservedSeat: () -> Unit,
    onCallClinic: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_limit_reached_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EventBusy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Daily Limit Reached / ഇന്നത്തെ ബുക്കിംഗ് അവസാനിച്ചു",
                        style = MalayalamLabelStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = if (availability.canPatientBookReserved) {
                            "${availability.reservedAvailable} Reserved seats unlocked by clinic / റിസർവ്ഡ് സീറ്റുകൾ ലഭ്യമാണ്."
                        } else {
                            "Choose the Next Available Date or call reception for urgent slots."
                        },
                        style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                    )
                }
            }

            if (availability.canPatientBookReserved) {
                Button(
                    onClick = onClaimReservedSeat,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (usingReservedSeat) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("claim_reserved_seat_button")
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (usingReservedSeat) {
                            "Reserved Seat Selected ✓ — Pick Slot Below"
                        } else {
                            "Claim Reserved Seat (${availability.reservedAvailable} Left)"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (nextAvailableDay != null) {
                OutlinedButton(
                    onClick = { onJumpToNextAvailable(nextAvailableDay) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("jump_next_available_date_button")
                ) {
                    Text("Book Next Available Date (${nextAvailableDay.formattedShortDate})")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            } else if (!availability.canPatientBookReserved) {
                OutlinedButton(
                    onClick = onCallClinic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call Reception / റിസപ്ഷനിൽ വിളിക്കുക")
                }
            }
        }
    }
}

@Composable
private fun VisitTypeBigCard(
    visitType: VisitType,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.25.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 112.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = visitType.titleEn,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = visitType.titleMl,
                style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotGroupSection(
    period: SlotPeriod,
    icon: ImageVector,
    slots: List<ScheduledSlot>,
    occupiedMinutes: Set<Long>,
    selectedSlotId: String?,
    onSelectSlot: (ScheduledSlot) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                text = "${period.titleEn} / ${period.titleMl}",
                style = MalayalamTitleStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.forEach { slot ->
                val isBlocked = slot.blockStateEnum() == SlotBlockState.BLOCKED
                val isBooked = occupiedMinutes.contains(slot.minutes) || isBlocked
                val isSelected = !isBooked && selectedSlotId == slot.slotId

                Surface(
                    onClick = { if (!isBooked) onSelectSlot(slot) },
                    enabled = !isBooked,
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isBooked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isBooked -> MaterialTheme.colorScheme.outlineVariant
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("patient_slot_${slot.slotId}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = slot.label,
                            style = MonoTimingSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isBooked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (isBooked) {
                            Text(
                                text = "Booked",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
    }
}
