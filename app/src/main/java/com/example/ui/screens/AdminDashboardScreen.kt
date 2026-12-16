package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.BlockedSlot
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.BookingWindowRule
import com.example.data.ClinicConfig
import com.example.data.ClinicService
import com.example.data.ClinicStatus
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.SlotPeriod
import com.example.viewmodel.CallTimerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    clinicConfig: ClinicConfig,
    doctors: List<DoctorProfile>,
    services: List<ClinicService>,
    selectedDoctorId: String,
    bookings: List<Booking>,
    blockedSlots: List<BlockedSlot>,
    daySchedules: Map<String, DaySchedule>,
    selectedDateKey: String,
    callTimer: CallTimerState,
    userEmail: String?,
    isFirebaseAvailable: Boolean = false,
    isSaving: Boolean,
    isTestingSupabase: Boolean,
    supabaseStatusMessage: String?,
    isSyncingSheet: Boolean,
    sheetSyncStatus: String?,
    lastSheetSyncTime: String?,
    onBackToPublicView: () -> Unit,
    onLockStaffPortal: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onSelectDoctor: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onSaveMasterHours: (morningHours: String, eveningHours: String, status: ClinicStatus) -> Unit,
    onSaveDoctor: (DoctorProfile) -> Unit,
    onToggleDoctorActive: (DoctorProfile, Boolean) -> Unit,
    onDeleteDoctor: (DoctorProfile) -> Unit,
    onSaveService: (ClinicService) -> Unit,
    onToggleServiceAvailable: (ClinicService, Boolean) -> Unit,
    onDeleteService: (ClinicService) -> Unit,
    onAddCallOrWalkInBooking: (doctorId: String, useReservedSeat: Boolean) -> Unit,
    onCopyScheduleForDate: (doctor: DoctorProfile, dateKey: String, bookings: List<Booking>) -> Unit,
    onCopyText: (label: String, text: String, confirmation: String) -> Unit,
    onCopyAndOpenWhatsAppChannel: (message: String, channelUrl: String) -> Unit,
    onSendWhatsAppInvite: (String) -> Unit,
    onCopySqlSnippet: () -> Unit,
    onTestAndSyncSupabase: (String, String) -> Unit,
    onSyncGoogleSheetNow: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onWhatsAppPatient: (Booking) -> Unit,
    onStartCallTimer: () -> Unit,
    onStopCallTimer: () -> Unit,
    onResetCallTimer: () -> Unit,
    onUpdateStatus: (Booking, BookingStatus) -> Unit,
    onRescheduleBooking: (Booking, String, String, Long) -> Unit,
    onSwapBookingOrder: (Booking, Booking) -> Unit,
    onEditBooking: (Booking) -> Unit,
    onDeleteBooking: (Booking) -> Unit,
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
    onDeleteSlot: (doctorId: String, dateKey: String, slotId: String) -> Unit,
    onSaveClinicConfig: (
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
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showShareLinkDialog by remember { mutableStateOf(false) }

    BackHandler {
        onBackToPublicView()
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Apex Health Care Staff & Admin Top Header Bar with Back to Public View & Logout
        Surface(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.onPrimary,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.LocalHospital,
                                    contentDescription = "Apex Health Care emblem",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${clinicConfig.clinicName} • Admin",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Staff & Doctor Operations Portal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (clinicConfig.hasAppsScriptConfigured()) {
                            IconButton(
                                onClick = { onSyncGoogleSheetNow(clinicConfig.appsScriptUrl) },
                                enabled = !isSyncingSheet,
                                modifier = Modifier.testTag("admin_header_sync_sheet_button")
                            ) {
                                if (isSyncingSheet) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = "Sync Google Sheet now",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = { showShareLinkDialog = true },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("admin_share_booking_link_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                // Navigation Actions Strip: "← Back to Public View" and "Logout"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onBackToPublicView,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("admin_back_to_public_view_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Public View", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    FilledTonalButton(
                        onClick = onLockStaffPortal,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout of Staff Dashboard",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Logout", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Four Clean Staff Dashboard Tabs: Queue | Timings | Services | Links & WA
        PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                icon = { Icon(Icons.Filled.EventNote, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Queue", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("admin_tab_appointments")
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                icon = { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Timings", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("admin_tab_timings_slots")
            )
            Tab(
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                icon = { Icon(Icons.Filled.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Services", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("admin_tab_services")
            )
            Tab(
                selected = selectedTabIndex == 3,
                onClick = { selectedTabIndex = 3 },
                icon = { Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Links & WA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("admin_tab_settings_links")
            )
        }

        when (selectedTabIndex) {
            0 -> AppointmentsQueueTab(
                clinicConfig = clinicConfig,
                doctors = doctors,
                selectedDoctorId = selectedDoctorId,
                bookings = bookings,
                blockedSlots = blockedSlots,
                daySchedules = daySchedules,
                selectedDateKey = selectedDateKey,
                callTimer = callTimer,
                isSaving = isSaving,
                onSelectDoctor = onSelectDoctor,
                onSelectDate = onSelectDate,
                onAddClinicDate = onAddClinicDate,
                onAddCallOrWalkInBooking = onAddCallOrWalkInBooking,
                onCopyScheduleForDate = onCopyScheduleForDate,
                onDialPatient = onDialNumber,
                onWhatsAppPatient = onWhatsAppPatient,
                onStartCallTimer = onStartCallTimer,
                onStopCallTimer = onStopCallTimer,
                onResetCallTimer = onResetCallTimer,
                onUpdateStatus = onUpdateStatus,
                onRescheduleBooking = onRescheduleBooking,
                onSwapBookingOrder = onSwapBookingOrder,
                onEditBooking = onEditBooking,
                onDeleteBooking = onDeleteBooking
            )

            1 -> ManageTimingsTab(
                clinicConfig = clinicConfig,
                doctors = doctors,
                selectedDoctorId = selectedDoctorId,
                daySchedules = daySchedules,
                bookings = bookings,
                selectedDateKey = selectedDateKey,
                isSaving = isSaving,
                onSelectDoctor = onSelectDoctor,
                onSelectDate = onSelectDate,
                onAddClinicDate = onAddClinicDate,
                onToggleDateOpenState = onToggleDateOpenState,
                onSaveDateCustomNote = onSaveDateCustomNote,
                onUpdateBookingWindowRule = onUpdateBookingWindowRule,
                onUpdateSeatLimits = onUpdateSeatLimits,
                onToggleReservedSeatsRelease = onToggleReservedSeatsRelease,
                onGenerateSlotsForDate = onGenerateSlotsForDate,
                onShiftAllTimings = onShiftAllTimings,
                onAddCustomSlot = onAddCustomSlot,
                onMoveSlot = onMoveSlot,
                onEditSlotTime = onEditSlotTime,
                onToggleSlotBlockOrBreak = onToggleSlotBlockOrBreak,
                onDeleteSlot = onDeleteSlot
            )

            2 -> ServicesClinicTimingsTab(
                clinicConfig = clinicConfig,
                doctors = doctors,
                services = services,
                isSaving = isSaving,
                onSaveMasterHours = onSaveMasterHours,
                onSaveDoctor = onSaveDoctor,
                onToggleDoctorActive = onToggleDoctorActive,
                onDeleteDoctor = onDeleteDoctor,
                onOpenDoctorQueue = { doctor ->
                    onSelectDoctor(doctor.id)
                    selectedTabIndex = 0
                },
                onSaveService = onSaveService,
                onToggleServiceAvailable = onToggleServiceAvailable,
                onDeleteService = onDeleteService,
                onCopyAllTimingsWhatsApp = { msg ->
                    onCopyAndOpenWhatsAppChannel(msg, clinicConfig.whatsappChannelUrl)
                }
            )

            3 -> SettingsLinksTab(
                clinicConfig = clinicConfig,
                doctors = doctors,
                services = services,
                selectedDoctorId = selectedDoctorId,
                daySchedules = daySchedules,
                bookings = bookings,
                selectedDateKey = selectedDateKey,
                userEmail = userEmail,
                isFirebaseAvailable = isFirebaseAvailable,
                isSaving = isSaving,
                isTestingSupabase = isTestingSupabase,
                supabaseStatusMessage = supabaseStatusMessage,
                isSyncingSheet = isSyncingSheet,
                sheetSyncStatus = sheetSyncStatus,
                lastSheetSyncTime = lastSheetSyncTime,
                onSelectDoctor = onSelectDoctor,
                onSaveDoctorFormUrl = { doctor, url ->
                    onSaveDoctor(doctor.copy(googleFormUrl = url.trim()))
                },
                onCopyText = onCopyText,
                onCopyAndOpenWhatsAppChannel = onCopyAndOpenWhatsAppChannel,
                onSyncGoogleSheetNow = onSyncGoogleSheetNow,
                onCopySqlSnippet = onCopySqlSnippet,
                onTestAndSyncSupabase = onTestAndSyncSupabase,
                onSave = onSaveClinicConfig,
                onGoogleAuthSuccess = onGoogleAuthSuccess,
                onSignOut = onSignOut
            )
        }
    }

    if (showShareLinkDialog) {
        ShareBookingLinkDialog(
            clinicConfig = clinicConfig,
            onDismiss = { showShareLinkDialog = false },
            onCopyDirectUrl = { url ->
                onCopyText("Google Form URL", url, "Google Form link copied to clipboard")
            },
            onSendWhatsAppInvite = onSendWhatsAppInvite,
            onCopyInviteMessage = { invite ->
                onCopyText("WhatsApp Post", invite, "WhatsApp invite copied — ready to paste")
            }
        )
    }
}
