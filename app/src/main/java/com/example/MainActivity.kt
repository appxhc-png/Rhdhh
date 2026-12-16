package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.isFirebaseCloudConfigured
import com.example.auth.signOutUser
import com.example.data.Booking
import com.example.data.BookingChannel
import com.example.data.ClinicConfig
import com.example.data.ClinicDataSource
import com.example.data.ClinicRepository
import com.example.data.ClinicService
import com.example.data.ClinicTimeUtils
import com.example.data.DoctorProfile
import com.example.data.LocalClinicDataSource
import com.example.data.LocalClinicFallbackStore
import com.example.data.SeatPool
import com.example.data.SupabaseSyncClient
import com.example.ui.components.BookingComposerDialog
import com.example.ui.components.BookingDraftRequest
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.PatientBookingScreen
import com.example.ui.screens.StaffPinGateScreen
import com.example.ui.screens.TokenSlipScreen
import com.example.ui.theme.RameezClinicTheme
import com.example.viewmodel.ClinicViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RameezClinicTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val isFirebaseAvailable = remember(context) { isFirebaseCloudConfigured(context) }
    val authFlow = remember(isFirebaseAvailable) {
        if (isFirebaseAvailable) {
            Firebase.auth.authStateFlow()
        } else {
            flowOf(null)
        }
    }
    val initialUser = remember(isFirebaseAvailable) {
        if (isFirebaseAvailable) Firebase.auth.currentUser else null
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = initialUser)
    val user = if (isFirebaseAvailable) currentUser else null
    val sessionKey = user?.uid ?: LocalClinicDataSource.LOCAL_USER_ID

    // Preserve portal mode across optional Google Cloud Sync sign-in / sign-out
    var portalMode by rememberSaveable { mutableStateOf("PUBLIC") }

    key(sessionKey) {
        ClinicAppShell(
            currentUserId = sessionKey,
            isCloudAuthenticated = user != null,
            isFirebaseAvailable = isFirebaseAvailable,
            userEmail = user?.email,
            portalMode = portalMode,
            onPortalModeChange = { portalMode = it }
        )
    }
}

@Composable
private fun ClinicAppShell(
    currentUserId: String,
    isCloudAuthenticated: Boolean,
    isFirebaseAvailable: Boolean,
    userEmail: String?,
    portalMode: String,
    onPortalModeChange: (String) -> Unit
) {
    val viewModel: ClinicViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource: ClinicDataSource = if (isFirebaseAvailable && isCloudAuthenticated) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    ClinicRepository(db)
                } else {
                    LocalClinicDataSource(app)
                }
                ClinicViewModel(
                    repository = dataSource,
                    currentUserId = currentUserId,
                    fallbackStore = LocalClinicFallbackStore(app)
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val doctorsState by viewModel.doctorsState.collectAsStateWithLifecycle()
    val servicesState by viewModel.servicesState.collectAsStateWithLifecycle()
    val selectedDoctorId by viewModel.selectedDoctorId.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val clinicConfigState by viewModel.clinicConfigState.collectAsStateWithLifecycle()
    val blockedSlotsState by viewModel.blockedSlotsState.collectAsStateWithLifecycle()
    val daySchedulesState by viewModel.daySchedulesState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val callTimer by viewModel.callTimer.collectAsStateWithLifecycle()
    val confirmedTokenBooking by viewModel.confirmedTokenBooking.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isTestingSupabase by viewModel.isTestingSupabase.collectAsStateWithLifecycle()
    val supabaseStatusMessage by viewModel.supabaseStatusMessage.collectAsStateWithLifecycle()
    val isSyncingSheet by viewModel.isSyncingSheet.collectAsStateWithLifecycle()
    val sheetSyncStatus by viewModel.sheetSyncStatus.collectAsStateWithLifecycle()
    val lastSheetSyncTime by viewModel.lastSheetSyncTime.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val clinicConfig = (clinicConfigState as? UiState.Success)?.data ?: ClinicConfig(userId = currentUserId)
    val doctors = (doctorsState as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }
        ?: DoctorProfile.defaultDoctors(currentUserId)
    val services = (servicesState as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }
        ?: ClinicService.defaultServices(currentUserId)
    val allBookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val blockedSlots = (blockedSlotsState as? UiState.Success)?.data.orEmpty()
    val daySchedules = (daySchedulesState as? UiState.Success)?.data.orEmpty()

    var isStaffUnlocked by rememberSaveable { mutableStateOf(viewModel.isDevicePinRemembered()) }
    var activeAdminDraft by remember { mutableStateOf<BookingDraftRequest?>(null) }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeFeedbackMessage()
        }
    }

    fun launchDialer(phoneNumber: String) {
        val sanitized = phoneNumber.trim()
        if (sanitized.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("No phone number configured.") }
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(sanitized)}"))
        runCatching { context.startActivity(intent) }.onFailure {
            scope.launch { snackbarHostState.showSnackbar("No phone dialer available on this device.") }
        }
    }

    fun openExternalUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("No Google Form URL configured yet.") }
            return
        }
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        runCatching { context.startActivity(intent) }.onFailure {
            scope.launch { snackbarHostState.showSnackbar("Unable to open link on this device.") }
        }
    }

    fun shareSlipText(booking: Booking) {
        val doc = doctors.firstOrNull { it.id == booking.resolvedDoctorId() }
        val effectiveConfig = if (doc != null) {
            clinicConfig.copy(doctorName = doc.name, specialty = "${doc.qualification} • ${doc.specialty}")
        } else {
            clinicConfig.copy(doctorName = booking.resolvedDoctorName())
        }
        val slipText = ClinicTimeUtils.buildWhatsAppShareText(booking, effectiveConfig)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${clinicConfig.clinicName} Token ${booking.tokenNumber}")
            putExtra(Intent.EXTRA_TEXT, slipText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share Appointment Slip"))
        }.onFailure {
            scope.launch { snackbarHostState.showSnackbar("Unable to share token slip.") }
        }
    }

    fun sendOnWhatsApp(booking: Booking) {
        val doc = doctors.firstOrNull { it.id == booking.resolvedDoctorId() }
        val effectiveConfig = if (doc != null) {
            clinicConfig.copy(doctorName = doc.name, specialty = "${doc.qualification} • ${doc.specialty}")
        } else {
            clinicConfig.copy(doctorName = booking.resolvedDoctorName())
        }
        val message = ClinicTimeUtils.buildWhatsAppShareText(booking, effectiveConfig)
        val phoneDigits = ClinicTimeUtils.formatWhatsAppPhone(booking.patientPhone)
        val waUri = if (phoneDigits.isNotEmpty()) {
            Uri.parse("https://wa.me/$phoneDigits?text=${Uri.encode(message)}")
        } else {
            Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
        }
        val waIntent = Intent(Intent.ACTION_VIEW, waUri)
        val opened = runCatching { context.startActivity(waIntent) }.isSuccess
        if (!opened) {
            shareSlipText(booking)
        }
    }

    fun copyDailyScheduleToClipboard(doctor: DoctorProfile, dateKey: String, bookingsForDate: List<Booking>) {
        val doctorScopedConfig = clinicConfig.copy(
            doctorName = doctor.name,
            specialty = "${doctor.qualification} • ${doctor.specialty}"
        )
        val summary = ClinicTimeUtils.buildDailyScheduleWhatsAppSummary(
            dateKey = dateKey,
            bookingsForDate = bookingsForDate,
            clinicConfig = doctorScopedConfig
        )
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Clinic Schedule", summary))
        viewModel.showFeedbackMessage(
            "Copied ${doctor.name} queue for ${ClinicTimeUtils.formatDateKeyReadable(dateKey)} (${bookingsForDate.size} entries)"
        )
    }

    fun copyPlainText(label: String, text: String, confirmation: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        viewModel.showFeedbackMessage(confirmation)
    }

    fun sendWhatsAppInviteText(message: String) {
        val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
        val waIntent = Intent(Intent.ACTION_VIEW, waUri)
        val opened = runCatching { context.startActivity(waIntent) }.isSuccess
        if (!opened) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Booking Update")) }
        }
    }

    fun copyAndOpenWhatsAppChannel(message: String, channelUrl: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("WhatsApp Channel Update", message))
        val trimmedUrl = channelUrl.trim()
        if (trimmedUrl.isNotEmpty()) {
            val normalized = if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
                trimmedUrl
            } else {
                "https://$trimmedUrl"
            }
            val opened = runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
            }.isSuccess
            if (opened) {
                viewModel.showFeedbackMessage("Message copied — paste into Apex Health Care WhatsApp Channel")
                return
            }
        }
        sendWhatsAppInviteText(message)
        viewModel.showFeedbackMessage("Message copied & opened in WhatsApp")
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)

            val slipBooking = confirmedTokenBooking
            when {
                slipBooking != null -> {
                    val bookedDoc = doctors.firstOrNull { it.id == slipBooking.resolvedDoctorId() }
                    TokenSlipScreen(
                        booking = slipBooking,
                        clinicConfig = clinicConfig,
                        doctor = bookedDoc,
                        onSendWhatsApp = { sendOnWhatsApp(slipBooking) },
                        onShareSlip = { shareSlipText(slipBooking) },
                        onBookAnother = { viewModel.clearConfirmedToken() },
                        modifier = contentModifier
                    )
                }

                portalMode == "PUBLIC" -> {
                    PatientBookingScreen(
                        clinicConfig = clinicConfig,
                        doctors = doctors,
                        services = services,
                        bookings = allBookings,
                        blockedSlots = blockedSlots,
                        daySchedules = daySchedules,
                        isSaving = isSaving,
                        onCallClinic = ::launchDialer,
                        onOpenGoogleForm = ::openExternalUrl,
                        onOpenStaffAdminLogin = { onPortalModeChange("ADMIN") },
                        onConfirmBooking = { doctorId, doctorName, name, phone, age, visitType, lastVisit, slotDate, slotLabel, slotMinutes, useReservedSeat ->
                            viewModel.createBooking(
                                doctorId = doctorId,
                                doctorName = doctorName,
                                patientName = name,
                                patientPhone = phone,
                                patientAge = age,
                                visitType = visitType,
                                lastVisitDate = lastVisit,
                                channel = if (useReservedSeat) BookingChannel.RESERVED_SEAT else BookingChannel.APP_DIRECT,
                                slotDate = slotDate,
                                slotTimeLabel = slotLabel,
                                slotMinutes = slotMinutes,
                                recordedTimeLabel = ClinicTimeUtils.currentTimeWithSeconds(),
                                callDurationSeconds = 0L,
                                formReference = null,
                                visitReason = null,
                                seatPool = if (useReservedSeat) SeatPool.RESERVED else SeatPool.STANDARD,
                                showTokenSlipOnSuccess = true
                            )
                        },
                        modifier = contentModifier
                    )
                }

                !isStaffUnlocked -> {
                    StaffPinGateScreen(
                        clinicConfig = clinicConfig,
                        userEmail = userEmail,
                        isFirebaseAvailable = isFirebaseAvailable,
                        initialRememberDevice = viewModel.isDevicePinRemembered(),
                        onPinVerified = { rememberDevice ->
                            viewModel.setDevicePinRemembered(rememberDevice)
                            isStaffUnlocked = true
                        },
                        onBackToPublicView = { onPortalModeChange("PUBLIC") },
                        onGoogleAuthSuccess = {
                            viewModel.showFeedbackMessage("Google Cloud Sync connected!")
                        },
                        onSignOut = {
                            viewModel.setDevicePinRemembered(false)
                            isStaffUnlocked = false
                            signOutUser(credentialManager = credentialManager, scope = scope)
                        },
                        modifier = contentModifier
                    )
                }

                else -> {
                    AdminDashboardScreen(
                        clinicConfig = clinicConfig,
                        doctors = doctors,
                        services = services,
                        selectedDoctorId = selectedDoctorId,
                        bookings = allBookings,
                        blockedSlots = blockedSlots,
                        daySchedules = daySchedules,
                        selectedDateKey = selectedDateKey,
                        callTimer = callTimer,
                        userEmail = userEmail,
                        isFirebaseAvailable = isFirebaseAvailable,
                        isSaving = isSaving,
                        isTestingSupabase = isTestingSupabase,
                        supabaseStatusMessage = supabaseStatusMessage,
                        isSyncingSheet = isSyncingSheet,
                        sheetSyncStatus = sheetSyncStatus,
                        lastSheetSyncTime = lastSheetSyncTime,
                        onBackToPublicView = { onPortalModeChange("PUBLIC") },
                        onLockStaffPortal = {
                            viewModel.setDevicePinRemembered(false)
                            isStaffUnlocked = false
                            onPortalModeChange("PUBLIC")
                        },
                        onGoogleAuthSuccess = {
                            viewModel.showFeedbackMessage("Google Cloud Sync connected!")
                        },
                        onSelectDoctor = viewModel::selectDoctor,
                        onSelectDate = viewModel::selectDate,
                        onSaveMasterHours = viewModel::saveMasterClinicHours,
                        onSaveDoctor = { doctor -> viewModel.saveDoctorProfile(doctor) },
                        onToggleDoctorActive = viewModel::toggleDoctorActive,
                        onDeleteDoctor = viewModel::deleteDoctorProfile,
                        onSaveService = { service -> viewModel.saveClinicService(service) },
                        onToggleServiceAvailable = viewModel::toggleServiceAvailable,
                        onDeleteService = viewModel::deleteClinicService,
                        onAddCallOrWalkInBooking = { doctorId, useReservedSeat ->
                            if (callTimer.running) viewModel.stopCallTimer()
                            activeAdminDraft = BookingDraftRequest(
                                initialDoctorId = doctorId,
                                initialChannel = BookingChannel.PHONE_CALL,
                                initialDateKey = selectedDateKey,
                                initialCallDurationSeconds = callTimer.elapsedSeconds,
                                initialRecordedTimeLabel = callTimer.startedTimeLabel
                                    ?: ClinicTimeUtils.currentTimeWithSeconds(),
                                initialUseReservedSeat = useReservedSeat
                            )
                        },
                        onCopyScheduleForDate = ::copyDailyScheduleToClipboard,
                        onCopyText = ::copyPlainText,
                        onCopyAndOpenWhatsAppChannel = ::copyAndOpenWhatsAppChannel,
                        onSendWhatsAppInvite = ::sendWhatsAppInviteText,
                        onCopySqlSnippet = {
                            copyPlainText(
                                "Supabase SQL",
                                SupabaseSyncClient.SQL_SETUP_SNIPPET,
                                "Supabase SQL setup snippet copied"
                            )
                        },
                        onTestAndSyncSupabase = viewModel::testAndSyncSupabase,
                        onSyncGoogleSheetNow = viewModel::syncGoogleSheetNow,
                        onDialNumber = ::launchDialer,
                        onWhatsAppPatient = ::sendOnWhatsApp,
                        onStartCallTimer = viewModel::startCallTimer,
                        onStopCallTimer = viewModel::stopCallTimer,
                        onResetCallTimer = viewModel::resetCallTimer,
                        onUpdateStatus = viewModel::updateBookingStatus,
                        onRescheduleBooking = { booking, newDate, newLabel, newMins ->
                            viewModel.rescheduleBooking(booking, newDate, newLabel, newMins)
                        },
                        onSwapBookingOrder = viewModel::swapBookingOrder,
                        onEditBooking = { booking ->
                            activeAdminDraft = BookingDraftRequest(
                                editingBooking = booking,
                                initialDoctorId = booking.resolvedDoctorId()
                            )
                        },
                        onDeleteBooking = viewModel::deleteBooking,
                        onAddClinicDate = viewModel::addClinicDate,
                        onToggleDateOpenState = viewModel::toggleDateOpenState,
                        onSaveDateCustomNote = viewModel::saveDateCustomNote,
                        onUpdateBookingWindowRule = viewModel::updateBookingWindowRule,
                        onUpdateSeatLimits = viewModel::updateSeatLimits,
                        onToggleReservedSeatsRelease = viewModel::toggleReservedSeatsRelease,
                        onGenerateSlotsForDate = viewModel::generateSlotsForDate,
                        onShiftAllTimings = viewModel::shiftAllTimingsForDate,
                        onAddCustomSlot = viewModel::addCustomSlot,
                        onMoveSlot = viewModel::moveSlot,
                        onEditSlotTime = viewModel::editSlotTime,
                        onToggleSlotBlockOrBreak = viewModel::toggleSlotBlockOrBreak,
                        onDeleteSlot = viewModel::deleteSlot,
                        onSaveClinicConfig = viewModel::saveClinicConfig,
                        onSignOut = {
                            viewModel.setDevicePinRemembered(false)
                            isStaffUnlocked = false
                            onPortalModeChange("PUBLIC")
                            signOutUser(credentialManager = credentialManager, scope = scope)
                        },
                        modifier = contentModifier
                    )
                }
            }
        }
    }

    val draft = activeAdminDraft
    if (draft != null) {
        BookingComposerDialog(
            draft = draft,
            doctors = doctors,
            allBookings = allBookings,
            blockedSlots = blockedSlots,
            clinicConfig = clinicConfig,
            daySchedules = daySchedules,
            isSaving = isSaving,
            onDismiss = { activeAdminDraft = null },
            onCreateBooking = { doctorId, doctorName, name, phone, age, visitType, lastVisit, channel, seatPool, dateKey, slotLabel, slotMinutes, recordedLabel, durationSec, formRef, reason ->
                viewModel.createBooking(
                    doctorId = doctorId,
                    doctorName = doctorName,
                    patientName = name,
                    patientPhone = phone,
                    patientAge = age,
                    visitType = visitType,
                    lastVisitDate = lastVisit,
                    channel = channel,
                    slotDate = dateKey,
                    slotTimeLabel = slotLabel,
                    slotMinutes = slotMinutes,
                    recordedTimeLabel = recordedLabel,
                    callDurationSeconds = durationSec,
                    formReference = formRef,
                    visitReason = reason,
                    seatPool = seatPool,
                    showTokenSlipOnSuccess = false,
                    onSuccess = { activeAdminDraft = null }
                )
            },
            onUpdateBooking = { id, doctorId, doctorName, name, phone, age, visitType, lastVisit, dateKey, slotLabel, slotMinutes, formRef, reason ->
                viewModel.updateBookingDetails(
                    bookingId = id,
                    doctorId = doctorId,
                    doctorName = doctorName,
                    patientName = name,
                    patientPhone = phone,
                    patientAge = age,
                    visitType = visitType,
                    lastVisitDate = lastVisit,
                    slotDate = dateKey,
                    slotTimeLabel = slotLabel,
                    slotMinutes = slotMinutes,
                    formReference = formRef,
                    visitReason = reason,
                    onSuccess = { activeAdminDraft = null }
                )
            }
        )
    }
}
