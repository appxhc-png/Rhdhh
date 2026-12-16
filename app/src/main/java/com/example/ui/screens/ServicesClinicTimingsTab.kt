package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ApexWhatsAppTemplates
import com.example.data.ClinicConfig
import com.example.data.ClinicService
import com.example.data.ClinicStatus
import com.example.data.ClinicTimeUtils
import com.example.data.DoctorProfile

@Composable
fun ServicesClinicTimingsTab(
    clinicConfig: ClinicConfig,
    doctors: List<DoctorProfile>,
    services: List<ClinicService>,
    isSaving: Boolean,
    onSaveMasterHours: (morningHours: String, eveningHours: String, status: ClinicStatus) -> Unit,
    onSaveDoctor: (DoctorProfile) -> Unit,
    onToggleDoctorActive: (DoctorProfile, Boolean) -> Unit,
    onDeleteDoctor: (DoctorProfile) -> Unit,
    onOpenDoctorQueue: (DoctorProfile) -> Unit,
    onSaveService: (ClinicService) -> Unit,
    onToggleServiceAvailable: (ClinicService, Boolean) -> Unit,
    onDeleteService: (ClinicService) -> Unit,
    onCopyAllTimingsWhatsApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var morningHours by remember(clinicConfig.morningHours) {
        mutableStateOf(clinicConfig.morningHours.ifBlank { ClinicConfig.DEFAULT_MORNING_HOURS })
    }
    var eveningHours by remember(clinicConfig.eveningHours) {
        mutableStateOf(clinicConfig.eveningHours.ifBlank { ClinicConfig.DEFAULT_EVENING_HOURS })
    }
    var clinicStatus by remember(clinicConfig.clinicStatus) {
        mutableStateOf(clinicConfig.statusEnum())
    }

    LaunchedEffect(clinicConfig.morningHours, clinicConfig.eveningHours, clinicConfig.clinicStatus) {
        morningHours = clinicConfig.morningHours.ifBlank { ClinicConfig.DEFAULT_MORNING_HOURS }
        eveningHours = clinicConfig.eveningHours.ifBlank { ClinicConfig.DEFAULT_EVENING_HOURS }
        clinicStatus = clinicConfig.statusEnum()
    }

    var editingDoctor by remember { mutableStateOf<DoctorProfile?>(null) }
    var showAddDoctorDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<ClinicService?>(null) }
    var showAddServiceDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Copy All Doctors & Services Timings for WhatsApp
        item(key = "copy_all_timings_cta") {
            Button(
                onClick = {
                    val msg = ApexWhatsAppTemplates.buildAllDoctorsAndServicesMessage(
                        clinicConfig = clinicConfig,
                        doctors = doctors,
                        services = services
                    )
                    onCopyAllTimingsWhatsApp(msg)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("services_copy_all_timings_whatsapp_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Copy All Doctors & Services Timings for WhatsApp",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2. Clinic Master Hours & Live Status Card
        item(key = "master_hours_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                imageVector = Icons.Filled.LocalHospital,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "${clinicConfig.clinicName} Master Hours",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Live status & daily operating schedule",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = when (clinicStatus) {
                                ClinicStatus.OPEN_TODAY -> MaterialTheme.colorScheme.primaryContainer
                                ClinicStatus.BREAK -> MaterialTheme.colorScheme.tertiaryContainer
                                ClinicStatus.CLOSED -> MaterialTheme.colorScheme.errorContainer
                                ClinicStatus.NEXT_TOMORROW -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = clinicStatus.labelEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when (clinicStatus) {
                                    ClinicStatus.OPEN_TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
                                    ClinicStatus.BREAK -> MaterialTheme.colorScheme.onTertiaryContainer
                                    ClinicStatus.CLOSED -> MaterialTheme.colorScheme.onErrorContainer
                                    ClinicStatus.NEXT_TOMORROW -> MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ClinicStatus.OPEN_TODAY to "Open Now",
                            ClinicStatus.BREAK to "Break",
                            ClinicStatus.CLOSED to "Closed"
                        ).forEach { (statusOption, label) ->
                            val selected = clinicStatus == statusOption
                            FilterChip(
                                selected = selected,
                                onClick = { clinicStatus = statusOption },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("clinic_status_chip_${statusOption.wireValue}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = morningHours,
                        onValueChange = { if (it.length <= 60) morningHours = it },
                        label = { Text("Morning Master Hours") },
                        placeholder = { Text("08:30 AM – 01:30 PM") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("master_morning_hours_input")
                    )

                    OutlinedTextField(
                        value = eveningHours,
                        onValueChange = { if (it.length <= 60) eveningHours = it },
                        label = { Text("Evening Master Hours") },
                        placeholder = { Text("04:00 PM – 08:30 PM") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("master_evening_hours_input")
                    )

                    FilledTonalButton(
                        onClick = { onSaveMasterHours(morningHours, eveningHours, clinicStatus) },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_master_hours_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Clinic Hours & Live Status", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Medical Team Header
        item(key = "doctors_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Medical Team & OP Departments",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${doctors.count { it.active }} active of ${doctors.size} specialists",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showAddDoctorDialog = true },
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("add_doctor_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Doctor")
                }
            }
        }

        // 4. Doctors List
        items(doctors, key = { it.id }) { doctor ->
            DoctorTeamCard(
                doctor = doctor,
                canDelete = doctors.size > 1,
                onToggleActive = { active -> onToggleDoctorActive(doctor, active) },
                onEdit = { editingDoctor = doctor },
                onDelete = { onDeleteDoctor(doctor) },
                onOpenQueue = { onOpenDoctorQueue(doctor) }
            )
        }

        // 5. Diagnostic & Support Services Header
        item(key = "services_header") {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diagnostic & Support Services",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ECG & Echo, Vision Testing, Lab & Apex Pharmacy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showAddServiceDialog = true },
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("add_service_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Service")
                }
            }
        }

        // 6. Services List
        items(services, key = { it.id }) { service ->
            ClinicServiceCard(
                service = service,
                onToggleAvailable = { avail -> onToggleServiceAvailable(service, avail) },
                onEdit = { editingService = service },
                onDelete = { onDeleteService(service) }
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddDoctorDialog || editingDoctor != null) {
        DoctorEditorDialog(
            existing = editingDoctor,
            onDismiss = {
                showAddDoctorDialog = false
                editingDoctor = null
            },
            onSave = { saved ->
                onSaveDoctor(saved)
                showAddDoctorDialog = false
                editingDoctor = null
            }
        )
    }

    if (showAddServiceDialog || editingService != null) {
        ServiceEditorDialog(
            existing = editingService,
            onDismiss = {
                showAddServiceDialog = false
                editingService = null
            },
            onSave = { saved ->
                onSaveService(saved)
                showAddServiceDialog = false
                editingService = null
            }
        )
    }
}

@Composable
private fun DoctorTeamCard(
    doctor: DoctorProfile,
    canDelete: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenQueue: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (doctor.active) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            1.dp,
            if (doctor.active) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doctor_team_card_${doctor.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MedicalServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = doctor.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = doctor.qualification,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = doctor.specialty,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = doctor.active,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("doctor_active_switch_${doctor.id}")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "OP Timings: ${doctor.formattedDefaultHours()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_doctor_button_${doctor.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit ${doctor.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_doctor_button_${doctor.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove ${doctor.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenQueue,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("open_doctor_queue_button_${doctor.id}")
                ) {
                    Text("View Queue")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClinicServiceCard(
    service: ClinicService,
    onToggleAvailable: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (service.available) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clinic_service_card_${service.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Biotech,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = service.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${service.category} • ${if (service.available) "Active" else "Temporarily Unavailable"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (service.available) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }

                Switch(
                    checked = service.available,
                    onCheckedChange = onToggleAvailable,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("service_available_switch_${service.id}")
                )
            }

            Text(
                text = "Timings: ${service.timingsLabel}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (service.notes.isNotBlank()) {
                Text(
                    text = service.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_service_button_${service.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit ${service.title}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_service_button_${service.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete ${service.title}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DoctorEditorDialog(
    existing: DoctorProfile?,
    onDismiss: () -> Unit,
    onSave: (DoctorProfile) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var qualification by remember { mutableStateOf(existing?.qualification.orEmpty()) }
    var specialty by remember { mutableStateOf(existing?.specialty.orEmpty()) }
    var departmentTitle by remember { mutableStateOf(existing?.departmentTitle.orEmpty()) }
    var formUrl by remember { mutableStateOf(existing?.googleFormUrl.orEmpty()) }
    var morningStart by remember { mutableLongStateOf(existing?.defaultMorningStart ?: 540L) }
    var morningEnd by remember { mutableLongStateOf(existing?.defaultMorningEnd ?: 780L) }
    var eveningStart by remember { mutableLongStateOf(existing?.defaultEveningStart ?: 960L) }
    var eveningEnd by remember { mutableLongStateOf(existing?.defaultEveningEnd ?: 1200L) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Doctor / Department" else "Edit Doctor Profile",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it; errorText = null },
                    label = { Text("Doctor Name *") },
                    placeholder = { Text("Dr. Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("doctor_editor_name_input")
                )
                OutlinedTextField(
                    value = qualification,
                    onValueChange = { if (it.length <= 120) qualification = it; errorText = null },
                    label = { Text("Qualification *") },
                    placeholder = { Text("MBBS, MD — General Medicine") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("doctor_editor_qualification_input")
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { if (it.length <= 120) specialty = it; errorText = null },
                    label = { Text("Specialty / OP Title *") },
                    placeholder = { Text("Cardiology Specialist OP") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("doctor_editor_specialty_input")
                )
                OutlinedTextField(
                    value = departmentTitle,
                    onValueChange = { if (it.length <= 120) departmentTitle = it },
                    label = { Text("Department Subtitle (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Default OP Timings",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MinuteStepperBox(
                        label = "Morning Start",
                        minutes = morningStart,
                        onAdjust = { delta -> morningStart = (morningStart + delta).coerceIn(360L, 780L) },
                        modifier = Modifier.weight(1f)
                    )
                    MinuteStepperBox(
                        label = "Morning End",
                        minutes = morningEnd,
                        onAdjust = { delta -> morningEnd = (morningEnd + delta).coerceIn(420L, 840L) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MinuteStepperBox(
                        label = "Evening Start",
                        minutes = eveningStart,
                        onAdjust = { delta -> eveningStart = (eveningStart + delta).coerceIn(840L, 1260L) },
                        modifier = Modifier.weight(1f)
                    )
                    MinuteStepperBox(
                        label = "Evening End",
                        minutes = eveningEnd,
                        onAdjust = { delta -> eveningEnd = (eveningEnd + delta).coerceIn(900L, 1380L) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = formUrl,
                    onValueChange = { if (it.length <= 500) formUrl = it },
                    label = { Text("Doctor-Specific Google Form URL (optional)") },
                    placeholder = { Text("Leave blank to use Master Form URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty() || qualification.trim().isEmpty() || specialty.trim().isEmpty()) {
                        errorText = "Name, qualification, and specialty are required."
                        return@Button
                    }
                    onSave(
                        (existing ?: DoctorProfile()).copy(
                            name = name.trim(),
                            qualification = qualification.trim(),
                            specialty = specialty.trim(),
                            departmentTitle = departmentTitle.trim().ifEmpty { specialty.trim() },
                            defaultMorningStart = morningStart,
                            defaultMorningEnd = morningEnd,
                            defaultEveningStart = eveningStart,
                            defaultEveningEnd = eveningEnd,
                            googleFormUrl = formUrl.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("doctor_editor_save_button")
            ) {
                Text("Save Doctor")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MinuteStepperBox(
    label: String,
    minutes: Long,
    onAdjust: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = ClinicTimeUtils.formatMinutesLabel(minutes.toInt()),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onAdjust(-15L) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) { Text("-15m", style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(
                    onClick = { onAdjust(15L) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) { Text("+15m", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
private fun ServiceEditorDialog(
    existing: ClinicService?,
    onDismiss: () -> Unit,
    onSave: (ClinicService) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category.orEmpty().ifBlank { "Clinical Diagnostics" }) }
    var timings by remember { mutableStateOf(existing?.timingsLabel.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Clinical Service" else "Edit Clinical Service",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it; errorText = null },
                    label = { Text("Service Name *") },
                    placeholder = { Text("ECG & Echocardiogram (Echo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("service_editor_title_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { if (it.length <= 80) category = it; errorText = null },
                    label = { Text("Category *") },
                    placeholder = { Text("Diagnostics & Pathology") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timings,
                    onValueChange = { if (it.length <= 120) timings = it; errorText = null },
                    label = { Text("Timings *") },
                    placeholder = { Text("08:30 AM – 01:30 PM • 04:00 PM – 08:00 PM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("service_editor_timings_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Patient Preparation / Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty() || timings.trim().isEmpty()) {
                        errorText = "Service name and timings are required."
                        return@Button
                    }
                    onSave(
                        (existing ?: ClinicService()).copy(
                            title = title.trim(),
                            category = category.trim().ifEmpty { "Clinical Service" },
                            timingsLabel = timings.trim(),
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("service_editor_save_button")
            ) {
                Text("Save Service")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
