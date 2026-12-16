package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.data.ApexWhatsAppTemplates
import com.example.data.Booking
import com.example.data.ClinicConfig
import com.example.data.ClinicService
import com.example.data.ClinicStatus
import com.example.data.ClinicTimeUtils
import com.example.data.DaySchedule
import com.example.data.DoctorProfile
import com.example.data.GoogleSheetSyncClient
import com.example.data.SupabaseSyncClient
import com.example.ui.theme.MonoTimingSmall

@Composable
fun SettingsLinksTab(
    clinicConfig: ClinicConfig,
    doctors: List<DoctorProfile>,
    services: List<ClinicService>,
    selectedDoctorId: String,
    daySchedules: Map<String, DaySchedule>,
    bookings: List<Booking>,
    selectedDateKey: String,
    userEmail: String?,
    isFirebaseAvailable: Boolean = false,
    isSaving: Boolean,
    isTestingSupabase: Boolean,
    supabaseStatusMessage: String?,
    isSyncingSheet: Boolean,
    sheetSyncStatus: String?,
    lastSheetSyncTime: String?,
    onSelectDoctor: (String) -> Unit,
    onSaveDoctorFormUrl: (DoctorProfile, String) -> Unit,
    onCopyText: (label: String, text: String, confirmation: String) -> Unit,
    onCopyAndOpenWhatsAppChannel: (message: String, channelUrl: String) -> Unit,
    onSyncGoogleSheetNow: (String) -> Unit,
    onCopySqlSnippet: () -> Unit,
    onTestAndSyncSupabase: (supabaseUrl: String, supabaseAnonKey: String) -> Unit,
    onSave: (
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
    onGoogleAuthSuccess: () -> Unit = {},
    onSignOut: () -> Unit
) {
    var clinicName by remember(clinicConfig) { mutableStateOf(clinicConfig.clinicName) }
    var doctorName by remember(clinicConfig) { mutableStateOf(clinicConfig.doctorName) }
    var specialty by remember(clinicConfig) { mutableStateOf(clinicConfig.specialty) }
    var clinicPhone by remember(clinicConfig) { mutableStateOf(clinicConfig.clinicPhone) }
    var googleFormUrl by remember(clinicConfig) { mutableStateOf(clinicConfig.googleFormUrl) }
    var bookingShareUrl by remember(clinicConfig) { mutableStateOf(clinicConfig.resolvedShareUrl()) }
    var whatsappChannelUrl by remember(clinicConfig) { mutableStateOf(clinicConfig.whatsappChannelUrl) }
    var appsScriptUrl by remember(clinicConfig) { mutableStateOf(clinicConfig.appsScriptUrl) }
    var autoSyncEnabled by remember(clinicConfig) { mutableStateOf(clinicConfig.autoSyncEnabled) }
    var clinicHours by remember(clinicConfig) { mutableStateOf(clinicConfig.clinicHoursLabel) }
    var clinicStatus by remember(clinicConfig) { mutableStateOf(clinicConfig.statusEnum()) }
    var supabaseUrl by remember(clinicConfig) { mutableStateOf(clinicConfig.supabaseUrl) }
    var supabaseAnonKey by remember(clinicConfig) { mutableStateOf(clinicConfig.supabaseAnonKey) }
    var showAnonKey by remember { mutableStateOf(false) }
    var showPerDoctorForms by remember { mutableStateOf(false) }
    var showAppsScriptCode by remember { mutableStateOf(false) }
    var showSqlSnippet by remember { mutableStateOf(false) }
    var showAdvancedSection by remember { mutableStateOf(false) }

    val safeDoctors = remember(doctors) { doctors.ifEmpty { DoctorProfile.defaultDoctors() } }
    val activeDoctor = remember(safeDoctors, selectedDoctorId) {
        safeDoctors.firstOrNull { it.id == selectedDoctorId } ?: safeDoctors.first()
    }
    val bookingsForActiveDoctor = remember(bookings, activeDoctor.id) {
        bookings.filter { it.resolvedDoctorId() == activeDoctor.id }
    }

    val managedDays = remember(daySchedules, activeDoctor.id) {
        ClinicTimeUtils.buildManagedDateChips(daySchedules, defaultUpcomingCount = 7, doctorId = activeDoctor.id)
    }
    var generatorDateKey by remember(selectedDateKey) { mutableStateOf(selectedDateKey) }

    val livePreviewConfig = remember(
        clinicConfig,
        clinicName,
        doctorName,
        specialty,
        clinicPhone,
        googleFormUrl,
        clinicHours,
        bookingShareUrl,
        whatsappChannelUrl
    ) {
        clinicConfig.copy(
            clinicName = clinicName.ifBlank { clinicConfig.clinicName },
            doctorName = doctorName.ifBlank { clinicConfig.doctorName },
            specialty = specialty.ifBlank { clinicConfig.specialty },
            clinicPhone = clinicPhone.ifBlank { clinicConfig.clinicPhone },
            googleFormUrl = googleFormUrl.ifBlank { clinicConfig.googleFormUrl },
            clinicHoursLabel = clinicHours.ifBlank { clinicConfig.clinicHoursLabel },
            bookingShareUrl = bookingShareUrl,
            whatsappChannelUrl = whatsappChannelUrl
        )
    }

    val activeGenSchedule = remember(generatorDateKey, daySchedules, livePreviewConfig, activeDoctor) {
        ClinicTimeUtils.resolveDaySchedule(generatorDateKey, daySchedules, livePreviewConfig, activeDoctor)
    }
    val activeGenAvailability = remember(activeGenSchedule, bookingsForActiveDoctor, generatorDateKey) {
        ClinicTimeUtils.computeDateAvailability(
            schedule = activeGenSchedule,
            bookingsForDate = bookingsForActiveDoctor.filter { it.slotDate == generatorDateKey }
        )
    }

    val nextOpenPair = remember(managedDays, generatorDateKey, daySchedules, bookingsForActiveDoctor, livePreviewConfig, activeDoctor) {
        val nextDay = managedDays.firstOrNull { day ->
            day.dateKey > generatorDateKey && run {
                val sched = ClinicTimeUtils.resolveDaySchedule(day.dateKey, daySchedules, livePreviewConfig, activeDoctor)
                val av = ClinicTimeUtils.computeDateAvailability(
                    sched,
                    bookingsForActiveDoctor.filter { it.slotDate == day.dateKey }
                )
                av.isClinicOpen && av.standardAvailable > 0
            }
        }
        if (nextDay != null) {
            val sched = ClinicTimeUtils.resolveDaySchedule(nextDay.dateKey, daySchedules, livePreviewConfig, activeDoctor)
            val av = ClinicTimeUtils.computeDateAvailability(
                sched,
                bookingsForActiveDoctor.filter { it.slotDate == nextDay.dateKey }
            )
            nextDay.dateKey to av
        } else {
            null to null
        }
    }

    val preFilledUrl = remember(activeDoctor, googleFormUrl, generatorDateKey, clinicName) {
        ApexWhatsAppTemplates.buildDoctorPreFilledGoogleFormUrl(
            doctor = activeDoctor,
            masterFormUrl = googleFormUrl,
            dateKey = generatorDateKey,
            clinicName = clinicName
        )
    }
    val preFilledMessage = remember(livePreviewConfig, activeDoctor, generatorDateKey, activeGenSchedule, activeGenAvailability) {
        ApexWhatsAppTemplates.buildDoctorBookingNoticeMessage(
            clinicConfig = livePreviewConfig,
            doctor = activeDoctor,
            dateKey = generatorDateKey,
            schedule = activeGenSchedule,
            availability = activeGenAvailability
        )
    }

    val templateBookingOpen = remember(livePreviewConfig, activeDoctor, generatorDateKey, activeGenSchedule, activeGenAvailability) {
        ApexWhatsAppTemplates.buildBookingOpenTemplate(
            clinicConfig = livePreviewConfig,
            doctor = activeDoctor,
            dateKey = generatorDateKey,
            schedule = activeGenSchedule,
            availability = activeGenAvailability
        )
    }
    val templateTimingChange = remember(livePreviewConfig, activeDoctor, generatorDateKey, activeGenSchedule) {
        ApexWhatsAppTemplates.buildUrgentTimingChangeTemplate(
            clinicConfig = livePreviewConfig,
            doctor = activeDoctor,
            dateKey = generatorDateKey,
            schedule = activeGenSchedule
        )
    }
    val templateSeatsFull = remember(livePreviewConfig, activeDoctor, generatorDateKey, nextOpenPair) {
        ApexWhatsAppTemplates.buildSeatsFullNextDateTemplate(
            clinicConfig = livePreviewConfig,
            doctor = activeDoctor,
            fullDateKey = generatorDateKey,
            nextOpenDateKey = nextOpenPair.first,
            nextOpenAvailability = nextOpenPair.second
        )
    }
    val templateAllDoctorsServices = remember(livePreviewConfig, safeDoctors, services) {
        ApexWhatsAppTemplates.buildAllDoctorsAndServicesMessage(
            clinicConfig = livePreviewConfig,
            doctors = safeDoctors,
            services = services
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ============================================================
        // SECTION 1: GOOGLE FORM LINK, CLINIC PHONE & WHATSAPP CHANNEL
        // ============================================================
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "1. Google Form & WhatsApp Channel",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = googleFormUrl,
                    onValueChange = { googleFormUrl = it.take(500) },
                    label = { Text("Google Form URL") },
                    placeholder = { Text("https://docs.google.com/forms/d/e/.../viewform") },
                    leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_google_form_input")
                )

                OutlinedTextField(
                    value = clinicPhone,
                    onValueChange = { clinicPhone = it.take(30) },
                    label = { Text("Clinic Phone Number") },
                    placeholder = { Text("+91 98470 00000") },
                    leadingIcon = { Icon(Icons.Filled.Call, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clinic_phone_input")
                )

                OutlinedTextField(
                    value = whatsappChannelUrl,
                    onValueChange = { whatsappChannelUrl = it.take(500) },
                    label = { Text("WhatsApp Channel Link") },
                    placeholder = { Text("https://whatsapp.com/channel/...") },
                    supportingText = { Text("Used by \"Copy & Open WhatsApp Channel\" buttons below.") },
                    leadingIcon = { Icon(Icons.Filled.Campaign, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_whatsapp_channel_input")
                )

                Button(
                    onClick = {
                        onSave(
                            clinicName,
                            doctorName,
                            specialty,
                            clinicPhone,
                            googleFormUrl,
                            clinicHours,
                            clinicConfig.slotDurationMinutes,
                            clinicStatus,
                            bookingShareUrl,
                            whatsappChannelUrl,
                            appsScriptUrl,
                            autoSyncEnabled,
                            supabaseUrl,
                            supabaseAnonKey
                        )
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("admin_save_links_quick_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Save Links & Channel Settings", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }

                // Expandable Per-Doctor Google Form URL overrides
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Optional Per-Doctor Google Form URLs (${safeDoctors.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { showPerDoctorForms = !showPerDoctorForms }) {
                        Text(if (showPerDoctorForms) "Hide" else "Configure")
                        Icon(
                            imageVector = if (showPerDoctorForms) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = showPerDoctorForms) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        safeDoctors.forEach { doc ->
                            var docUrlDraft by remember(doc.id, doc.googleFormUrl) {
                                mutableStateOf(doc.googleFormUrl)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = docUrlDraft,
                                    onValueChange = { docUrlDraft = it.take(500) },
                                    label = { Text(doc.name) },
                                    placeholder = { Text("Blank = Master Form URL") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = { onSaveDoctorFormUrl(doc, docUrlDraft) },
                                    enabled = !isSaving,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // SECTION 2: PRE-FILLED GOOGLE FORM LINK GENERATOR
        // ============================================================
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "2. Doctor + Date Google Form Link Generator",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pick a doctor and clinic date to generate a pre-filled Google Form link + formatted seat & timing notice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Doctor Selector Chips for Generator & Templates
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    safeDoctors.forEach { doc ->
                        FilterChip(
                            selected = doc.id == activeDoctor.id,
                            onClick = { onSelectDoctor(doc.id) },
                            label = { Text(doc.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.testTag("gen_doctor_chip_${doc.id}")
                        )
                    }
                }

                // Date Picker Chips for Generator & Templates
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    managedDays.forEach { day ->
                        FilterChip(
                            selected = day.dateKey == generatorDateKey,
                            onClick = { generatorDateKey = day.dateKey },
                            label = { Text(day.relativePrefixEn ?: day.formattedShortDate) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("gen_date_chip_${day.dateKey}")
                        )
                    }
                }

                // Live Preview Box
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = preFilledMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = {
                        onCopyText(
                            "Pre-Filled Booking Post",
                            preFilledMessage,
                            "Copied booking post & pre-filled link for ${ClinicTimeUtils.formatDateKeyReadable(generatorDateKey)}"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("generate_copy_booking_link_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Generate & Copy Booking Link & Notice",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onCopyText(
                                "Google Form URL",
                                preFilledUrl,
                                "Copied pre-filled Google Form URL"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_prefilled_url_only_button")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy URL Only", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = { onCopyAndOpenWhatsAppChannel(preFilledMessage, whatsappChannelUrl) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                            .testTag("open_whatsapp_prefilled_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post to Channel", maxLines = 1)
                    }
                }
            }
        }

        // ============================================================
        // SECTION 3: ONE-TAP WHATSAPP CHANNEL UPDATE TEMPLATES (EN + ML)
        // ============================================================
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Column {
                        Text(
                            text = "3. WhatsApp Channel Update Templates",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${activeDoctor.name} • ${ClinicTimeUtils.formatDateKeyReadable(generatorDateKey)} (English + Malayalam)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                WhatsAppTemplateCard(
                    title = "1. Booking Open (24h / 48h Notice)",
                    preview = templateBookingOpen,
                    tagPrefix = "tpl_booking_open",
                    onCopy = {
                        onCopyText("Booking Open Template", templateBookingOpen, "Copied \"Booking Open\" WhatsApp update")
                    },
                    onCopyAndOpen = {
                        onCopyAndOpenWhatsAppChannel(templateBookingOpen, whatsappChannelUrl)
                    }
                )

                WhatsAppTemplateCard(
                    title = "2. Urgent Doctor Timing Change Alert",
                    preview = templateTimingChange,
                    tagPrefix = "tpl_timing_change",
                    onCopy = {
                        onCopyText("Timing Change Template", templateTimingChange, "Copied \"Urgent Timing Change\" WhatsApp update")
                    },
                    onCopyAndOpen = {
                        onCopyAndOpenWhatsAppChannel(templateTimingChange, whatsappChannelUrl)
                    }
                )

                WhatsAppTemplateCard(
                    title = "3. Today's Seats Full – Next Date Open",
                    preview = templateSeatsFull,
                    tagPrefix = "tpl_seats_full",
                    onCopy = {
                        onCopyText("Seats Full Template", templateSeatsFull, "Copied \"Seats Full\" WhatsApp update")
                    },
                    onCopyAndOpen = {
                        onCopyAndOpenWhatsAppChannel(templateSeatsFull, whatsappChannelUrl)
                    }
                )

                WhatsAppTemplateCard(
                    title = "4. Apex Health Care Doctors & Services Timings",
                    preview = templateAllDoctorsServices,
                    tagPrefix = "tpl_all_doctors_services",
                    onCopy = {
                        onCopyText("Doctors & Services Timings", templateAllDoctorsServices, "Copied Apex Health Care Doctors & Services Timings")
                    },
                    onCopyAndOpen = {
                        onCopyAndOpenWhatsAppChannel(templateAllDoctorsServices, whatsappChannelUrl)
                    }
                )
            }
        }

        // ============================================================
        // SECTION 4: GOOGLE SHEET SYNC (TWO-WAY BRIDGE)
        // ============================================================
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "4. Google Sheet Two-Way Sync",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Pulls Google Form responses & pushes Call/Walk-In bookings automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!lastSheetSyncTime.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = lastSheetSyncTime,
                                style = MonoTimingSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = appsScriptUrl,
                    onValueChange = { appsScriptUrl = it.take(500) },
                    label = { Text("Google Apps Script Web App URL") },
                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_apps_script_url_input")
                )

                // Auto-Sync Every 30 Seconds Toggle
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Sync Every 30 Seconds",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Automatically fetches new Google Form submissions while dashboard is open.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = autoSyncEnabled,
                            onCheckedChange = { autoSyncEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("settings_auto_sync_30s_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSyncGoogleSheetNow(appsScriptUrl) },
                        enabled = !isSyncingSheet && GoogleSheetSyncClient.isValidWebAppUrl(appsScriptUrl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_sync_sheet_now_button")
                    ) {
                        if (isSyncingSheet) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onTertiary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Sync Now")
                    }

                    OutlinedButton(
                        onClick = {
                            onCopyText(
                                "Google Apps Script",
                                GoogleSheetSyncClient.APPS_SCRIPT_TEMPLATE,
                                "Apps Script (doGet + doPost) code copied — paste into Extensions > Apps Script"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_copy_apps_script_button")
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Script")
                    }
                }

                if (!sheetSyncStatus.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = sheetSyncStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Expandable Copyable Apps Script Preview
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Apps Script Bridge Code (doGet + doPost)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(onClick = { showAppsScriptCode = !showAppsScriptCode }) {
                                Text(if (showAppsScriptCode) "Hide" else "View Code")
                                Icon(
                                    imageVector = if (showAppsScriptCode) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = showAppsScriptCode) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = GoogleSheetSyncClient.APPS_SCRIPT_TEMPLATE,
                                    style = MonoTimingSmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // SECTION 5: CLINIC PROFILE & OPTIONAL SUPABASE MIRROR (COLLAPSIBLE)
        // ============================================================
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "5. Clinic Profile & Cloud Backup",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = { showAdvancedSection = !showAdvancedSection }) {
                        Text(if (showAdvancedSection) "Hide" else "Edit")
                        Icon(
                            imageVector = if (showAdvancedSection) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null
                        )
                    }
                }

                AnimatedVisibility(visible = showAdvancedSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = clinicName,
                            onValueChange = { clinicName = it.take(100) },
                            label = { Text(stringResource(R.string.label_clinic_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = doctorName,
                            onValueChange = { doctorName = it.take(100) },
                            label = { Text(stringResource(R.string.label_doctor_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = specialty,
                            onValueChange = { specialty = it.take(100) },
                            label = { Text(stringResource(R.string.label_specialty)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = clinicHours,
                            onValueChange = { clinicHours = it.take(60) },
                            label = { Text(stringResource(R.string.label_clinic_hours)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Optional Supabase Mirror", style = MaterialTheme.typography.titleSmall)
                        }

                        OutlinedTextField(
                            value = supabaseUrl,
                            onValueChange = { supabaseUrl = it.take(300) },
                            label = { Text("Supabase Project URL") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = supabaseAnonKey,
                            onValueChange = { supabaseAnonKey = it.take(600) },
                            label = { Text("Supabase Anon Key") },
                            singleLine = true,
                            visualTransformation = if (showAnonKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showAnonKey = !showAnonKey }) {
                                    Icon(
                                        imageVector = if (showAnonKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showAnonKey) "Hide Anon Key" else "Show Anon Key"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onTestAndSyncSupabase(supabaseUrl, supabaseAnonKey) },
                                enabled = !isTestingSupabase && SupabaseSyncClient.isConfigured(supabaseUrl, supabaseAnonKey),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                            ) {
                                Text("Test & Sync")
                            }
                            OutlinedButton(
                                onClick = onCopySqlSnippet,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                            ) {
                                Text("Copy SQL")
                            }
                        }

                        if (!supabaseStatusMessage.isNullOrBlank()) {
                            Text(
                                text = supabaseStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        TextButton(onClick = { showSqlSnippet = !showSqlSnippet }) {
                            Text(if (showSqlSnippet) "Hide SQL Setup" else "View SQL Setup")
                        }
                        AnimatedVisibility(visible = showSqlSnippet) {
                            Text(
                                text = SupabaseSyncClient.SQL_SETUP_SNIPPET,
                                style = MonoTimingSmall.copy(fontSize = 11.sp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
        }

        // SAVE ALL SETTINGS BUTTON
        Button(
            onClick = {
                onSave(
                    clinicName,
                    doctorName,
                    specialty,
                    clinicPhone,
                    googleFormUrl,
                    clinicHours,
                    clinicConfig.slotDurationMinutes,
                    clinicStatus,
                    bookingShareUrl,
                    whatsappChannelUrl,
                    appsScriptUrl,
                    autoSyncEnabled,
                    supabaseUrl,
                    supabaseAnonKey
                )
            },
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            ),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("admin_save_settings_button")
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
                text = "Save All Settings & Sync Config",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (userEmail != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Firebase Cloud Sync Active",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_sign_out))
                }
            }
        } else if (isFirebaseAvailable) {
            var cloudAuthError by remember { mutableStateOf<String?>(null) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Local Device Storage Active • Sign in with Google for Cloud Sync",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (cloudAuthError != null) {
                    Text(
                        text = cloudAuthError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                GoogleSignInButton(
                    onAuthSuccess = {
                        cloudAuthError = null
                        onGoogleAuthSuccess()
                    },
                    onAuthError = { cloudAuthError = it }
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "On-Device Storage Active",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Bookings, timings, doctors, and services are saved locally on this device. Use Google Sheet Sync or Supabase above for external syncing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WhatsAppTemplateCard(
    title: String,
    preview: String,
    tagPrefix: String,
    onCopy: () -> Unit,
    onCopyAndOpen: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(0.75f)
                        .heightIn(min = 46.dp)
                        .testTag("${tagPrefix}_copy_btn")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onCopyAndOpen,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier
                        .weight(1.45f)
                        .heightIn(min = 46.dp)
                        .testTag("${tagPrefix}_open_wa_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy & Open WhatsApp", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun ShareBookingLinkDialog(
    clinicConfig: ClinicConfig,
    onDismiss: () -> Unit,
    onCopyDirectUrl: (String) -> Unit,
    onSendWhatsAppInvite: (String) -> Unit,
    onCopyInviteMessage: (String) -> Unit
) {
    val formUrl = clinicConfig.googleFormUrl.trim().ifEmpty { ClinicConfig.DEFAULT_GOOGLE_FORM_URL }
    val inviteMessage = remember(clinicConfig) {
        ClinicTimeUtils.buildBookingInviteWhatsAppMessage(clinicConfig)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Share Google Form Booking Link",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Patients book via this Google Form link on WhatsApp without installing any app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Google Form Booking URL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = formUrl,
                            style = MonoTimingSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = inviteMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = {
                        onSendWhatsAppInvite(inviteMessage)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("share_send_whatsapp_invite_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Post Invite on WhatsApp")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onCopyDirectUrl(formUrl)
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_copy_url_button")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Form", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = {
                            onCopyInviteMessage(inviteMessage)
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_copy_invite_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Post", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
