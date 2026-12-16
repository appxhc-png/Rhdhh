package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Persistent on-device local storage implementation of [ClinicDataSource] backed by SharedPreferences JSON.
 * Enables the Public Patient Portal and local Staff Admin workflows with zero login barrier, while
 * preserving strict zero-unauthenticated-Firestore compliance until the user signs in with Google.
 */
class LocalClinicDataSource(context: Context) : ClinicDataSource {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _doctors = MutableStateFlow<List<DoctorProfile>>(emptyList())
    private val _services = MutableStateFlow<List<ClinicService>>(emptyList())
    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    private val _config = MutableStateFlow(ClinicConfig(userId = LOCAL_USER_ID))
    private val _blockedSlots = MutableStateFlow<List<BlockedSlot>>(emptyList())
    private val _daySchedules = MutableStateFlow<List<DaySchedule>>(emptyList())

    init {
        loadFromPrefs()
    }

    override fun observeDoctors(userId: String): Flow<List<DoctorProfile>> = _doctors.asStateFlow()
    override fun observeClinicServices(userId: String): Flow<List<ClinicService>> = _services.asStateFlow()
    override fun observeBookings(userId: String): Flow<List<Booking>> = _bookings.asStateFlow()
    override fun observeClinicConfig(userId: String): Flow<ClinicConfig> = _config.asStateFlow()
    override fun observeBlockedSlots(userId: String): Flow<List<BlockedSlot>> = _blockedSlots.asStateFlow()
    override fun observeDaySchedules(userId: String): Flow<List<DaySchedule>> = _daySchedules.asStateFlow()

    override suspend fun seedInitialClinicDataIfEmpty(userId: String) {
        val uid = userId.ifBlank { LOCAL_USER_ID }
        if (prefs.getBoolean(KEY_SEEDED, false) && _doctors.value.isNotEmpty()) {
            return
        }

        val defaultConfig = ClinicConfig(
            id = ClinicConfig.DOC_ID,
            userId = uid,
            clinicName = ClinicConfig.DEFAULT_CLINIC_NAME,
            doctorName = ClinicConfig.DEFAULT_DOCTOR_NAME,
            specialty = ClinicConfig.DEFAULT_SPECIALTY,
            clinicPhone = ClinicConfig.DEFAULT_CLINIC_PHONE,
            googleFormUrl = ClinicConfig.DEFAULT_GOOGLE_FORM_URL,
            clinicHoursLabel = ClinicConfig.DEFAULT_CLINIC_HOURS,
            morningHours = ClinicConfig.DEFAULT_MORNING_HOURS,
            eveningHours = ClinicConfig.DEFAULT_EVENING_HOURS,
            slotDurationMinutes = ClinicConfig.DEFAULT_SLOT_DURATION_MINUTES,
            clinicStatus = ClinicStatus.OPEN_TODAY.wireValue,
            bookingShareUrl = ClinicConfig.DEFAULT_BOOKING_SHARE_URL
        )
        val defaultDoctors = DoctorProfile.defaultDoctors(uid)
        val defaultServices = ClinicService.defaultServices(uid)

        val today = ClinicTimeUtils.dateKeyOffsetFromToday(0)
        val tomorrow = ClinicTimeUtils.dateKeyOffsetFromToday(1)
        val dayPlus2 = ClinicTimeUtils.dateKeyOffsetFromToday(2)

        val schedules = mutableListOf<DaySchedule>()
        defaultDoctors.forEach { doc ->
            val slots = ClinicTimeUtils.generateSlotsFromTimings(
                morningStartMinutes = doc.defaultMorningStart,
                morningEndMinutes = doc.defaultMorningEnd,
                eveningStartMinutes = doc.defaultEveningStart,
                eveningEndMinutes = doc.defaultEveningEnd,
                durationMinutes = 15L
            )
            schedules.add(
                DaySchedule(
                    id = DaySchedule.compositeKey(doc.id, today),
                    userId = uid,
                    doctorId = doc.id,
                    slotDate = today,
                    openState = DateOpenState.OPEN.wireValue,
                    morningStartMinutes = doc.defaultMorningStart,
                    morningEndMinutes = doc.defaultMorningEnd,
                    eveningStartMinutes = doc.defaultEveningStart,
                    eveningEndMinutes = doc.defaultEveningEnd,
                    slotDurationMinutes = 15L,
                    bookingWindowRule = BookingWindowRule.ALWAYS_OPEN.wireValue,
                    standardSeatLimit = 15L,
                    reservedSeatQuota = 3L,
                    slots = slots
                )
            )
            schedules.add(
                DaySchedule(
                    id = DaySchedule.compositeKey(doc.id, tomorrow),
                    userId = uid,
                    doctorId = doc.id,
                    slotDate = tomorrow,
                    openState = DateOpenState.OPEN.wireValue,
                    morningStartMinutes = doc.defaultMorningStart,
                    morningEndMinutes = doc.defaultMorningEnd,
                    eveningStartMinutes = doc.defaultEveningStart,
                    eveningEndMinutes = doc.defaultEveningEnd,
                    slotDurationMinutes = 15L,
                    bookingWindowRule = BookingWindowRule.BEFORE_48H.wireValue,
                    standardSeatLimit = 15L,
                    reservedSeatQuota = 3L,
                    slots = slots
                )
            )
            schedules.add(
                DaySchedule(
                    id = DaySchedule.compositeKey(doc.id, dayPlus2),
                    userId = uid,
                    doctorId = doc.id,
                    slotDate = dayPlus2,
                    openState = DateOpenState.OPEN.wireValue,
                    morningStartMinutes = doc.defaultMorningStart,
                    morningEndMinutes = doc.defaultMorningEnd,
                    eveningStartMinutes = doc.defaultEveningStart,
                    eveningEndMinutes = doc.defaultEveningEnd,
                    slotDurationMinutes = 15L,
                    bookingWindowRule = BookingWindowRule.BEFORE_24H.wireValue,
                    standardSeatLimit = 15L,
                    reservedSeatQuota = 3L,
                    slots = slots
                )
            )
        }

        val now = Timestamp.now()
        val starterBookings = listOf(
            Booking(
                id = "seed_b1",
                userId = uid,
                doctorId = DoctorProfile.ID_RASIM,
                doctorName = "Dr. Muhammed Rasim S",
                tokenNumber = "T-01",
                patientName = "Abdul Aziz",
                patientPhone = "+91 98470 55112",
                patientAge = "52",
                visitType = VisitType.PRIMARY.wireValue,
                bookingChannel = BookingChannel.WALK_IN.wireValue,
                seatPool = SeatPool.STANDARD.wireValue,
                slotDate = today,
                slotTimeLabel = "09:00 AM",
                slotMinutes = 540L,
                recordedTimeLabel = "08:35:10 AM",
                visitReason = "Fever & general health checkup",
                status = BookingStatus.CONFIRMED.wireValue,
                recordedAt = now,
                updatedAt = now
            ),
            Booking(
                id = "seed_b2",
                userId = uid,
                doctorId = DoctorProfile.ID_RASIM,
                doctorName = "Dr. Muhammed Rasim S",
                tokenNumber = "T-02",
                patientName = "Mariyam Kutty",
                patientPhone = "+91 94472 66109",
                patientAge = "66",
                visitType = VisitType.REVIEW.wireValue,
                lastVisitDate = "2 Weeks Ago",
                bookingChannel = BookingChannel.PHONE_CALL.wireValue,
                seatPool = SeatPool.STANDARD.wireValue,
                slotDate = today,
                slotTimeLabel = "09:15 AM",
                slotMinutes = 555L,
                recordedTimeLabel = "08:41:22 AM",
                callDurationSeconds = 42L,
                visitReason = "Diabetes & BP review",
                status = BookingStatus.CONFIRMED.wireValue,
                recordedAt = now,
                updatedAt = now
            ),
            Booking(
                id = "seed_b3",
                userId = uid,
                doctorId = DoctorProfile.ID_RAMEES,
                doctorName = "Dr. Muhammed Ramees",
                tokenNumber = "T-01",
                patientName = "Amina Khalid",
                patientPhone = "+91 98470 11223",
                patientAge = "64",
                visitType = VisitType.REVIEW.wireValue,
                lastVisitDate = "2 Weeks Ago",
                bookingChannel = BookingChannel.APP_DIRECT.wireValue,
                seatPool = SeatPool.STANDARD.wireValue,
                slotDate = today,
                slotTimeLabel = "09:30 AM",
                slotMinutes = 570L,
                recordedTimeLabel = "08:42:15 AM",
                visitReason = "BP & ECG Follow-up",
                status = BookingStatus.CONFIRMED.wireValue,
                recordedAt = now,
                updatedAt = now
            ),
            Booking(
                id = "seed_b4",
                userId = uid,
                doctorId = DoctorProfile.ID_RAMEES,
                doctorName = "Dr. Muhammed Ramees",
                tokenNumber = "T-02",
                patientName = "Suresh Nair",
                patientPhone = "+91 94471 88990",
                patientAge = "57",
                visitType = VisitType.PRIMARY.wireValue,
                bookingChannel = BookingChannel.GOOGLE_FORM.wireValue,
                seatPool = SeatPool.STANDARD.wireValue,
                slotDate = today,
                slotTimeLabel = "09:45 AM",
                slotMinutes = 585L,
                recordedTimeLabel = "08:55:04 AM",
                formReference = "GF-104",
                visitReason = "Chest discomfort evaluation",
                status = BookingStatus.CONFIRMED.wireValue,
                recordedAt = now,
                updatedAt = now
            ),
            Booking(
                id = "seed_b5",
                userId = uid,
                doctorId = DoctorProfile.ID_AMJITHA,
                doctorName = "Dr. Amjitha PT",
                tokenNumber = "T-01",
                patientName = "Lakshmi Devi",
                patientPhone = "+91 98951 77420",
                patientAge = "49",
                visitType = VisitType.REVIEW.wireValue,
                lastVisitDate = "1 Month Ago",
                bookingChannel = BookingChannel.GOOGLE_FORM.wireValue,
                seatPool = SeatPool.STANDARD.wireValue,
                slotDate = today,
                slotTimeLabel = "09:30 AM",
                slotMinutes = 570L,
                recordedTimeLabel = "08:50:12 AM",
                formReference = "GF-201",
                visitReason = "Thyroid & lipid profile follow-up",
                status = BookingStatus.CONFIRMED.wireValue,
                recordedAt = now,
                updatedAt = now
            ),
            Booking(
                id = "seed_b6",
                userId = uid,
                doctorId = DoctorProfile.ID_NAJUMA,
                doctorName = "Dr. Najuma A",
                tokenNumber = "T-01",
                patientName = "Kunjumon Varghese",
                patientPhone = "+91 94460 99210",
                patientAge = "61",
                visitType = VisitType.PRIMARY.wireValue,
                bookingChannel = BookingChannel.APP_DIRECT.wireValue,
                seatPool = SeatPool.STANDARD.wireValue,
                slotDate = today,
                slotTimeLabel = "09:45 AM",
                slotMinutes = 585L,
                recordedTimeLabel = "09:04:30 AM",
                visitReason = "Blurred vision & cataract screening",
                status = BookingStatus.CONFIRMED.wireValue,
                recordedAt = now,
                updatedAt = now
            )
        )

        _config.value = defaultConfig
        _doctors.value = defaultDoctors
        _services.value = defaultServices
        _daySchedules.value = schedules
        _bookings.value = starterBookings
        persistAll()
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    override suspend fun saveDoctorProfile(userId: String, doctor: DoctorProfile): Result<DoctorProfile> {
        val cleanName = doctor.name.trim()
        val cleanQual = doctor.qualification.trim()
        val cleanSpec = doctor.specialty.trim()
        if (cleanName.isEmpty() || cleanQual.isEmpty() || cleanSpec.isEmpty()) {
            return Result.failure(IllegalArgumentException("Doctor name, qualification, and specialty are required."))
        }
        val id = doctor.id.trim().ifEmpty { "doc_${UUID.randomUUID().toString().take(8)}" }
        val saved = doctor.copy(
            id = id,
            userId = userId.ifBlank { LOCAL_USER_ID },
            name = cleanName.take(100),
            qualification = cleanQual.take(120),
            specialty = cleanSpec.take(120),
            departmentTitle = doctor.departmentTitle.trim().take(120),
            googleFormUrl = doctor.googleFormUrl.trim().take(500),
            defaultMorningStart = doctor.defaultMorningStart.coerceIn(0L, 1439L),
            defaultMorningEnd = doctor.defaultMorningEnd.coerceIn(0L, 1439L),
            defaultEveningStart = doctor.defaultEveningStart.coerceIn(0L, 1439L),
            defaultEveningEnd = doctor.defaultEveningEnd.coerceIn(0L, 1439L),
            sortOrder = doctor.sortOrder.coerceIn(0L, 1000L)
        )
        val updated = _doctors.value.filterNot { it.id == id } + saved
        _doctors.value = updated.sortedWith(compareBy<DoctorProfile> { it.sortOrder }.thenBy { it.name })
        persistDoctors()
        return Result.success(saved)
    }

    override suspend fun toggleDoctorActive(userId: String, doctorId: String, active: Boolean): Result<Unit> {
        _doctors.value = _doctors.value.map { if (it.id == doctorId) it.copy(active = active) else it }
        persistDoctors()
        return Result.success(Unit)
    }

    override suspend fun deleteDoctorProfile(userId: String, doctorId: String): Result<Unit> {
        _doctors.value = _doctors.value.filterNot { it.id == doctorId }
        persistDoctors()
        return Result.success(Unit)
    }

    override suspend fun saveClinicService(userId: String, service: ClinicService): Result<ClinicService> {
        val cleanTitle = service.title.trim()
        val cleanTimings = service.timingsLabel.trim()
        if (cleanTitle.isEmpty() || cleanTimings.isEmpty()) {
            return Result.failure(IllegalArgumentException("Service title and timings are required."))
        }
        val id = service.id.trim().ifEmpty { "svc_${UUID.randomUUID().toString().take(8)}" }
        val saved = service.copy(
            id = id,
            userId = userId.ifBlank { LOCAL_USER_ID },
            title = cleanTitle.take(120),
            category = service.category.trim().ifEmpty { "Clinical Service" }.take(80),
            timingsLabel = cleanTimings.take(120),
            notes = service.notes.trim().take(300),
            sortOrder = service.sortOrder.coerceIn(0L, 1000L)
        )
        val updated = _services.value.filterNot { it.id == id } + saved
        _services.value = updated.sortedWith(compareBy<ClinicService> { it.sortOrder }.thenBy { it.title })
        persistServices()
        return Result.success(saved)
    }

    override suspend fun toggleServiceAvailable(userId: String, serviceId: String, available: Boolean): Result<Unit> {
        _services.value = _services.value.map { if (it.id == serviceId) it.copy(available = available) else it }
        persistServices()
        return Result.success(Unit)
    }

    override suspend fun deleteClinicService(userId: String, serviceId: String): Result<Unit> {
        _services.value = _services.value.filterNot { it.id == serviceId }
        persistServices()
        return Result.success(Unit)
    }

    override suspend fun saveMasterClinicHours(
        userId: String,
        currentConfig: ClinicConfig,
        morningHours: String,
        eveningHours: String,
        clinicStatus: ClinicStatus
    ): Result<Unit> {
        val cleanMorning = morningHours.trim().ifEmpty { ClinicConfig.DEFAULT_MORNING_HOURS }.take(60)
        val cleanEvening = eveningHours.trim().ifEmpty { ClinicConfig.DEFAULT_EVENING_HOURS }.take(60)
        _config.value = _config.value.copy(
            morningHours = cleanMorning,
            eveningHours = cleanEvening,
            clinicHoursLabel = "$cleanMorning • $cleanEvening".take(100),
            clinicStatus = clinicStatus.wireValue
        )
        persistConfig()
        return Result.success(Unit)
    }

    override suspend fun createBooking(
        userId: String,
        doctorId: String,
        doctorName: String,
        tokenNumber: String,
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
        seatPool: SeatPool
    ): Result<Booking> {
        val cleanName = patientName.trim()
        val cleanPhone = patientPhone.trim()
        if (cleanName.isEmpty() || cleanPhone.length < 3) {
            return Result.failure(IllegalArgumentException("Patient name and valid phone number are required."))
        }
        val now = Timestamp.now()
        val resolvedPool = if (channel == BookingChannel.RESERVED_SEAT) SeatPool.RESERVED else seatPool
        val created = Booking(
            id = "loc_${UUID.randomUUID().toString().take(10)}",
            userId = userId.ifBlank { LOCAL_USER_ID },
            doctorId = doctorId.trim().ifEmpty { DoctorProfile.DEFAULT_PRIMARY_DOCTOR_ID },
            doctorName = doctorName.trim(),
            tokenNumber = tokenNumber.trim().ifEmpty { "T-01" },
            patientName = cleanName.take(100),
            patientPhone = cleanPhone.take(30),
            patientAge = patientAge?.trim()?.takeIf { it.isNotEmpty() }?.take(10),
            visitType = visitType.wireValue,
            lastVisitDate = if (visitType == VisitType.REVIEW) lastVisitDate?.trim()?.takeIf { it.isNotEmpty() }?.take(60) else null,
            bookingChannel = channel.wireValue,
            seatPool = resolvedPool.wireValue,
            slotDate = slotDate.trim(),
            slotTimeLabel = slotTimeLabel.trim().take(20),
            slotMinutes = slotMinutes.coerceIn(0L, 1439L),
            recordedTimeLabel = recordedTimeLabel.trim().ifEmpty { ClinicTimeUtils.currentTimeWithSeconds() },
            callDurationSeconds = if (channel == BookingChannel.PHONE_CALL) callDurationSeconds else 0L,
            formReference = formReference?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            visitReason = visitReason?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            status = BookingStatus.CONFIRMED.wireValue,
            recordedAt = now,
            updatedAt = now
        )
        _bookings.value = _bookings.value + created
        persistBookings()
        return Result.success(created)
    }

    override suspend fun updateBookingStatus(userId: String, bookingId: String, newStatus: BookingStatus): Result<Unit> {
        val now = Timestamp.now()
        _bookings.value = _bookings.value.map {
            if (it.id == bookingId) it.copy(status = newStatus.wireValue, updatedAt = now) else it
        }
        persistBookings()
        return Result.success(Unit)
    }

    override suspend fun updateBookingDetails(
        userId: String,
        bookingId: String,
        doctorId: String?,
        doctorName: String?,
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
    ): Result<Unit> {
        val now = Timestamp.now()
        _bookings.value = _bookings.value.map { existing ->
            if (existing.id == bookingId) {
                existing.copy(
                    doctorId = doctorId?.trim()?.takeIf { it.isNotEmpty() } ?: existing.doctorId,
                    doctorName = doctorName?.trim()?.takeIf { it.isNotEmpty() } ?: existing.doctorName,
                    patientName = patientName.trim().take(100),
                    patientPhone = patientPhone.trim().take(30),
                    patientAge = patientAge.trim().takeIf { it.isNotEmpty() }?.take(10),
                    visitType = visitType.wireValue,
                    lastVisitDate = if (visitType == VisitType.REVIEW) lastVisitDate.trim().takeIf { it.isNotEmpty() }?.take(60) else null,
                    slotDate = slotDate.trim(),
                    slotTimeLabel = slotTimeLabel.trim().take(20),
                    slotMinutes = slotMinutes.coerceIn(0L, 1439L),
                    formReference = formReference.trim().takeIf { it.isNotEmpty() }?.take(120),
                    visitReason = visitReason.trim().takeIf { it.isNotEmpty() }?.take(300),
                    updatedAt = now
                )
            } else existing
        }
        persistBookings()
        return Result.success(Unit)
    }

    override suspend fun rescheduleBooking(
        userId: String,
        bookingId: String,
        newSlotDate: String,
        newSlotTimeLabel: String,
        newSlotMinutes: Long
    ): Result<Unit> {
        val now = Timestamp.now()
        _bookings.value = _bookings.value.map {
            if (it.id == bookingId) {
                it.copy(
                    slotDate = newSlotDate.trim(),
                    slotTimeLabel = newSlotTimeLabel.trim().take(20),
                    slotMinutes = newSlotMinutes.coerceIn(0L, 1439L),
                    updatedAt = now
                )
            } else it
        }
        persistBookings()
        return Result.success(Unit)
    }

    override suspend fun swapBookingSlots(userId: String, first: Booking, second: Booking): Result<Unit> {
        val now = Timestamp.now()
        _bookings.value = _bookings.value.map { item ->
            when (item.id) {
                first.id -> item.copy(
                    slotTimeLabel = second.slotTimeLabel,
                    slotMinutes = second.slotMinutes,
                    updatedAt = now
                )
                second.id -> item.copy(
                    slotTimeLabel = first.slotTimeLabel,
                    slotMinutes = first.slotMinutes,
                    updatedAt = now
                )
                else -> item
            }
        }
        persistBookings()
        return Result.success(Unit)
    }

    override suspend fun deleteBooking(userId: String, bookingId: String): Result<Unit> {
        _bookings.value = _bookings.value.filterNot { it.id == bookingId }
        persistBookings()
        return Result.success(Unit)
    }

    override suspend fun toggleBlockedSlot(
        userId: String,
        slotDate: String,
        slotMinutes: Long,
        currentlyBlocked: Boolean
    ): Result<Unit> {
        val id = BlockedSlot.docIdFor(slotDate, slotMinutes)
        _blockedSlots.value = if (currentlyBlocked) {
            _blockedSlots.value.filterNot { it.id == id }
        } else {
            _blockedSlots.value + BlockedSlot(
                id = id,
                userId = userId.ifBlank { LOCAL_USER_ID },
                slotDate = slotDate,
                slotMinutes = slotMinutes,
                createdAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun saveClinicConfig(
        userId: String,
        clinicName: String,
        doctorName: String,
        specialty: String,
        clinicPhone: String,
        googleFormUrl: String,
        clinicHoursLabel: String,
        slotDurationMinutes: Long,
        clinicStatus: ClinicStatus,
        morningHours: String,
        eveningHours: String,
        bookingShareUrl: String,
        whatsappChannelUrl: String,
        appsScriptUrl: String,
        autoSyncEnabled: Boolean,
        supabaseUrl: String,
        supabaseAnonKey: String
    ): Result<Unit> {
        _config.value = _config.value.copy(
            userId = userId.ifBlank { LOCAL_USER_ID },
            clinicName = clinicName.trim().ifEmpty { ClinicConfig.DEFAULT_CLINIC_NAME }.take(100),
            doctorName = doctorName.trim().ifEmpty { ClinicConfig.DEFAULT_DOCTOR_NAME }.take(100),
            specialty = specialty.trim().ifEmpty { ClinicConfig.DEFAULT_SPECIALTY }.take(100),
            clinicPhone = clinicPhone.trim().ifEmpty { ClinicConfig.DEFAULT_CLINIC_PHONE }.take(30),
            googleFormUrl = googleFormUrl.trim().take(500),
            clinicHoursLabel = clinicHoursLabel.trim().ifEmpty { ClinicConfig.DEFAULT_CLINIC_HOURS }.take(100),
            morningHours = morningHours.trim().ifEmpty { ClinicConfig.DEFAULT_MORNING_HOURS }.take(60),
            eveningHours = eveningHours.trim().ifEmpty { ClinicConfig.DEFAULT_EVENING_HOURS }.take(60),
            slotDurationMinutes = slotDurationMinutes.coerceIn(10L, 120L),
            clinicStatus = clinicStatus.wireValue,
            bookingShareUrl = bookingShareUrl.trim().take(500),
            whatsappChannelUrl = whatsappChannelUrl.trim().take(500),
            appsScriptUrl = appsScriptUrl.trim().take(500),
            autoSyncEnabled = autoSyncEnabled,
            supabaseUrl = supabaseUrl.trim().take(300),
            supabaseAnonKey = supabaseAnonKey.trim().take(600)
        )
        persistConfig()
        return Result.success(Unit)
    }

    override suspend fun saveDaySchedule(userId: String, schedule: DaySchedule): Result<Unit> {
        val docId = schedule.resolvedDocId()
        val normalized = schedule.copy(
            id = docId,
            userId = userId.ifBlank { LOCAL_USER_ID },
            slotDate = schedule.slotDate.trim()
        )
        _daySchedules.value = _daySchedules.value.filterNot { it.resolvedDocId() == docId } + normalized
        persistSchedules()
        return Result.success(Unit)
    }

    private fun loadFromPrefs() {
        runCatching {
            prefs.getString(KEY_CONFIG, null)?.let { raw ->
                val o = JSONObject(raw)
                _config.value = ClinicConfig(
                    id = ClinicConfig.DOC_ID,
                    userId = o.optString("userId", LOCAL_USER_ID),
                    clinicName = o.optString("clinicName", ClinicConfig.DEFAULT_CLINIC_NAME),
                    doctorName = o.optString("doctorName", ClinicConfig.DEFAULT_DOCTOR_NAME),
                    specialty = o.optString("specialty", ClinicConfig.DEFAULT_SPECIALTY),
                    clinicPhone = o.optString("clinicPhone", ClinicConfig.DEFAULT_CLINIC_PHONE),
                    googleFormUrl = o.optString("googleFormUrl", ClinicConfig.DEFAULT_GOOGLE_FORM_URL),
                    clinicHoursLabel = o.optString("clinicHoursLabel", ClinicConfig.DEFAULT_CLINIC_HOURS),
                    morningHours = o.optString("morningHours", ClinicConfig.DEFAULT_MORNING_HOURS),
                    eveningHours = o.optString("eveningHours", ClinicConfig.DEFAULT_EVENING_HOURS),
                    slotDurationMinutes = o.optLong("slotDurationMinutes", ClinicConfig.DEFAULT_SLOT_DURATION_MINUTES),
                    clinicStatus = o.optString("clinicStatus", ClinicStatus.OPEN_TODAY.wireValue),
                    bookingShareUrl = o.optString("bookingShareUrl", ClinicConfig.DEFAULT_BOOKING_SHARE_URL),
                    whatsappChannelUrl = o.optString("whatsappChannelUrl", ""),
                    appsScriptUrl = o.optString("appsScriptUrl", ""),
                    autoSyncEnabled = o.optBoolean("autoSyncEnabled", false),
                    supabaseUrl = o.optString("supabaseUrl", ""),
                    supabaseAnonKey = o.optString("supabaseAnonKey", "")
                )
            }
            prefs.getString(KEY_DOCTORS, null)?.let { raw ->
                val arr = JSONArray(raw)
                val list = mutableListOf<DoctorProfile>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        DoctorProfile(
                            id = o.optString("id"),
                            userId = o.optString("userId", LOCAL_USER_ID),
                            name = o.optString("name"),
                            qualification = o.optString("qualification"),
                            specialty = o.optString("specialty"),
                            departmentTitle = o.optString("departmentTitle"),
                            defaultMorningStart = o.optLong("defaultMorningStart", 540L),
                            defaultMorningEnd = o.optLong("defaultMorningEnd", 780L),
                            defaultEveningStart = o.optLong("defaultEveningStart", 960L),
                            defaultEveningEnd = o.optLong("defaultEveningEnd", 1200L),
                            googleFormUrl = o.optString("googleFormUrl"),
                            active = o.optBoolean("active", true),
                            sortOrder = o.optLong("sortOrder", i.toLong())
                        )
                    )
                }
                _doctors.value = list
            }
            prefs.getString(KEY_SERVICES, null)?.let { raw ->
                val arr = JSONArray(raw)
                val list = mutableListOf<ClinicService>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        ClinicService(
                            id = o.optString("id"),
                            userId = o.optString("userId", LOCAL_USER_ID),
                            title = o.optString("title"),
                            category = o.optString("category"),
                            timingsLabel = o.optString("timingsLabel"),
                            notes = o.optString("notes"),
                            available = o.optBoolean("available", true),
                            sortOrder = o.optLong("sortOrder", i.toLong())
                        )
                    )
                }
                _services.value = list
            }
            prefs.getString(KEY_SCHEDULES, null)?.let { raw ->
                val arr = JSONArray(raw)
                val list = mutableListOf<DaySchedule>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val slotsArr = o.optJSONArray("slots") ?: JSONArray()
                    val slots = mutableListOf<ScheduledSlot>()
                    for (j in 0 until slotsArr.length()) {
                        val s = slotsArr.getJSONObject(j)
                        slots.add(
                            ScheduledSlot(
                                slotId = s.optString("slotId"),
                                label = s.optString("label"),
                                minutes = s.optLong("minutes"),
                                period = s.optString("period", SlotPeriod.MORNING.name),
                                slotState = s.optString("slotState", SlotBlockState.OPEN.wireValue),
                                breakNote = s.optString("breakNote")
                            )
                        )
                    }
                    list.add(
                        DaySchedule(
                            id = o.optString("id"),
                            userId = o.optString("userId", LOCAL_USER_ID),
                            doctorId = o.optString("doctorId"),
                            slotDate = o.optString("slotDate"),
                            openState = o.optString("openState", DateOpenState.OPEN.wireValue),
                            customNote = o.optString("customNote").ifEmpty { null },
                            morningStartMinutes = o.optLong("morningStartMinutes", 540L),
                            morningEndMinutes = o.optLong("morningEndMinutes", 780L),
                            eveningStartMinutes = o.optLong("eveningStartMinutes", 960L),
                            eveningEndMinutes = o.optLong("eveningEndMinutes", 1200L),
                            slotDurationMinutes = o.optLong("slotDurationMinutes", 15L),
                            bookingWindowRule = o.optString("bookingWindowRule", BookingWindowRule.ALWAYS_OPEN.wireValue),
                            standardSeatLimit = o.optLong("standardSeatLimit", 15L),
                            reservedSeatQuota = o.optLong("reservedSeatQuota", 3L),
                            reservedReleaseState = o.optString("reservedReleaseState", ReservedReleaseState.LOCKED.wireValue),
                            slots = slots
                        )
                    )
                }
                _daySchedules.value = list
            }
            prefs.getString(KEY_BOOKINGS, null)?.let { raw ->
                val arr = JSONArray(raw)
                val list = mutableListOf<Booking>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val recSec = o.optLong("recordedSec", 0L)
                    val ts = if (recSec > 0L) Timestamp(recSec, 0) else null
                    list.add(
                        Booking(
                            id = o.optString("id"),
                            userId = o.optString("userId", LOCAL_USER_ID),
                            doctorId = o.optString("doctorId"),
                            doctorName = o.optString("doctorName"),
                            tokenNumber = o.optString("tokenNumber"),
                            patientName = o.optString("patientName"),
                            patientPhone = o.optString("patientPhone"),
                            patientAge = o.optString("patientAge").ifEmpty { null },
                            visitType = o.optString("visitType", VisitType.PRIMARY.wireValue),
                            lastVisitDate = o.optString("lastVisitDate").ifEmpty { null },
                            bookingChannel = o.optString("bookingChannel", BookingChannel.APP_DIRECT.wireValue),
                            seatPool = o.optString("seatPool", SeatPool.STANDARD.wireValue),
                            slotDate = o.optString("slotDate"),
                            slotTimeLabel = o.optString("slotTimeLabel"),
                            slotMinutes = o.optLong("slotMinutes"),
                            recordedTimeLabel = o.optString("recordedTimeLabel"),
                            callDurationSeconds = o.optLong("callDurationSeconds", 0L),
                            formReference = o.optString("formReference").ifEmpty { null },
                            visitReason = o.optString("visitReason").ifEmpty { null },
                            status = o.optString("status", BookingStatus.CONFIRMED.wireValue),
                            recordedAt = ts,
                            updatedAt = ts
                        )
                    )
                }
                _bookings.value = list
            }
        }
    }

    private fun persistAll() {
        persistConfig()
        persistDoctors()
        persistServices()
        persistSchedules()
        persistBookings()
    }

    private fun persistConfig() {
        val c = _config.value
        val o = JSONObject().apply {
            put("userId", c.userId)
            put("clinicName", c.clinicName)
            put("doctorName", c.doctorName)
            put("specialty", c.specialty)
            put("clinicPhone", c.clinicPhone)
            put("googleFormUrl", c.googleFormUrl)
            put("clinicHoursLabel", c.clinicHoursLabel)
            put("morningHours", c.morningHours)
            put("eveningHours", c.eveningHours)
            put("slotDurationMinutes", c.slotDurationMinutes)
            put("clinicStatus", c.clinicStatus)
            put("bookingShareUrl", c.bookingShareUrl)
            put("whatsappChannelUrl", c.whatsappChannelUrl)
            put("appsScriptUrl", c.appsScriptUrl)
            put("autoSyncEnabled", c.autoSyncEnabled)
            put("supabaseUrl", c.supabaseUrl)
            put("supabaseAnonKey", c.supabaseAnonKey)
        }
        prefs.edit().putString(KEY_CONFIG, o.toString()).apply()
    }

    private fun persistDoctors() {
        val arr = JSONArray()
        _doctors.value.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("userId", d.userId)
                    put("name", d.name)
                    put("qualification", d.qualification)
                    put("specialty", d.specialty)
                    put("departmentTitle", d.departmentTitle)
                    put("defaultMorningStart", d.defaultMorningStart)
                    put("defaultMorningEnd", d.defaultMorningEnd)
                    put("defaultEveningStart", d.defaultEveningStart)
                    put("defaultEveningEnd", d.defaultEveningEnd)
                    put("googleFormUrl", d.googleFormUrl)
                    put("active", d.active)
                    put("sortOrder", d.sortOrder)
                }
            )
        }
        prefs.edit().putString(KEY_DOCTORS, arr.toString()).apply()
    }

    private fun persistServices() {
        val arr = JSONArray()
        _services.value.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("userId", s.userId)
                    put("title", s.title)
                    put("category", s.category)
                    put("timingsLabel", s.timingsLabel)
                    put("notes", s.notes)
                    put("available", s.available)
                    put("sortOrder", s.sortOrder)
                }
            )
        }
        prefs.edit().putString(KEY_SERVICES, arr.toString()).apply()
    }

    private fun persistSchedules() {
        val arr = JSONArray()
        _daySchedules.value.forEach { sched ->
            val slotsArr = JSONArray()
            sched.slots.forEach { slot ->
                slotsArr.put(
                    JSONObject().apply {
                        put("slotId", slot.slotId)
                        put("label", slot.label)
                        put("minutes", slot.minutes)
                        put("period", slot.period)
                        put("slotState", slot.slotState)
                        put("breakNote", slot.breakNote)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", sched.resolvedDocId())
                    put("userId", sched.userId)
                    put("doctorId", sched.doctorId)
                    put("slotDate", sched.slotDate)
                    put("openState", sched.openState)
                    put("customNote", sched.customNote.orEmpty())
                    put("morningStartMinutes", sched.morningStartMinutes)
                    put("morningEndMinutes", sched.morningEndMinutes)
                    put("eveningStartMinutes", sched.eveningStartMinutes)
                    put("eveningEndMinutes", sched.eveningEndMinutes)
                    put("slotDurationMinutes", sched.slotDurationMinutes)
                    put("bookingWindowRule", sched.bookingWindowRule)
                    put("standardSeatLimit", sched.standardSeatLimit)
                    put("reservedSeatQuota", sched.reservedSeatQuota)
                    put("reservedReleaseState", sched.reservedReleaseState)
                    put("slots", slotsArr)
                }
            )
        }
        prefs.edit().putString(KEY_SCHEDULES, arr.toString()).apply()
    }

    private fun persistBookings() {
        val arr = JSONArray()
        _bookings.value.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("userId", b.userId)
                    put("doctorId", b.doctorId)
                    put("doctorName", b.doctorName)
                    put("tokenNumber", b.tokenNumber)
                    put("patientName", b.patientName)
                    put("patientPhone", b.patientPhone)
                    put("patientAge", b.patientAge.orEmpty())
                    put("visitType", b.visitType)
                    put("lastVisitDate", b.lastVisitDate.orEmpty())
                    put("bookingChannel", b.bookingChannel)
                    put("seatPool", b.seatPool)
                    put("slotDate", b.slotDate)
                    put("slotTimeLabel", b.slotTimeLabel)
                    put("slotMinutes", b.slotMinutes)
                    put("recordedTimeLabel", b.recordedTimeLabel)
                    put("callDurationSeconds", b.callDurationSeconds)
                    put("formReference", b.formReference.orEmpty())
                    put("visitReason", b.visitReason.orEmpty())
                    put("status", b.status)
                    put("recordedSec", b.recordedAt?.seconds ?: (System.currentTimeMillis() / 1000L))
                }
            )
        }
        prefs.edit().putString(KEY_BOOKINGS, arr.toString()).apply()
    }

    companion object {
        const val LOCAL_USER_ID = "local_apex_portal"
        private const val PREFS_NAME = "apex_local_portal_storage_v1"
        private const val KEY_SEEDED = "seeded_v1"
        private const val KEY_CONFIG = "clinic_config_json"
        private const val KEY_DOCTORS = "doctors_json"
        private const val KEY_SERVICES = "services_json"
        private const val KEY_SCHEDULES = "schedules_json"
        private const val KEY_BOOKINGS = "bookings_json"
    }
}
