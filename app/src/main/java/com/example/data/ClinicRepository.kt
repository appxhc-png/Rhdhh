package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ClinicRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : ClinicDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (uid.isBlank()) {
            throw IllegalStateException("Authenticated user ID is blank.")
        }
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    override fun observeDoctors(userId: String): Flow<List<DoctorProfile>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/doctors"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("doctors")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DoctorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<DoctorProfile> { it.sortOrder }.thenBy { it.name })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeClinicServices(userId: String): Flow<List<ClinicService>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/clinic_services"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("clinic_services")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClinicService::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<ClinicService> { it.sortOrder }.thenBy { it.title })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/bookings"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("bookings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Booking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeClinicConfig(userId: String): Flow<ClinicConfig> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/clinic_config/${ClinicConfig.DOC_ID}"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("clinic_config")
                .document(ClinicConfig.DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ClinicConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: ClinicConfig(userId = uid)
                    } else {
                        ClinicConfig(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeBlockedSlots(userId: String): Flow<List<BlockedSlot>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/blocked_slots"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("blocked_slots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlockedSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeDaySchedules(userId: String): Flow<List<DaySchedule>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/day_schedules"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("day_schedules")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DaySchedule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun saveDoctorProfile(
        userId: String,
        doctor: DoctorProfile
    ): Result<DoctorProfile> {
        var docPath = "users/$userId/doctors"
        return try {
            val uid = requireUserId(userId)
            val cleanName = doctor.name.trim()
            val cleanQualification = doctor.qualification.trim()
            val cleanSpecialty = doctor.specialty.trim()
            val cleanDepartment = doctor.departmentTitle.trim().take(120)
            val cleanFormUrl = doctor.googleFormUrl.trim().take(500)
            val morningStart = doctor.defaultMorningStart.coerceIn(0L, 1439L)
            val morningEnd = doctor.defaultMorningEnd.coerceIn(0L, 1439L)
            val eveningStart = doctor.defaultEveningStart.coerceIn(0L, 1439L)
            val eveningEnd = doctor.defaultEveningEnd.coerceIn(0L, 1439L)
            val safeSortOrder = doctor.sortOrder.coerceIn(0L, 1000L)

            require(cleanName.length in 1..100) { "Doctor name must be 1-100 characters." }
            require(cleanQualification.length in 1..120) { "Qualification must be 1-120 characters." }
            require(cleanSpecialty.length in 1..120) { "Specialty must be 1-120 characters." }

            val col = db.collection("users").document(uid).collection("doctors")
            val requestedId = doctor.id.trim()
            val docRef = if (requestedId.isNotEmpty() && VALID_DOC_ID_REGEX.matches(requestedId)) {
                col.document(requestedId)
            } else {
                col.document()
            }
            docPath = docRef.path

            val exists = if (requestedId.isNotEmpty() && VALID_DOC_ID_REGEX.matches(requestedId)) {
                docRef.get().await().exists()
            } else {
                false
            }

            if (exists) {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "qualification" to cleanQualification,
                        "specialty" to cleanSpecialty,
                        "departmentTitle" to cleanDepartment,
                        "defaultMorningStart" to morningStart,
                        "defaultMorningEnd" to morningEnd,
                        "defaultEveningStart" to eveningStart,
                        "defaultEveningEnd" to eveningEnd,
                        "googleFormUrl" to cleanFormUrl,
                        "active" to doctor.active,
                        "sortOrder" to safeSortOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "qualification" to cleanQualification,
                        "specialty" to cleanSpecialty,
                        "departmentTitle" to cleanDepartment,
                        "defaultMorningStart" to morningStart,
                        "defaultMorningEnd" to morningEnd,
                        "defaultEveningStart" to eveningStart,
                        "defaultEveningEnd" to eveningEnd,
                        "googleFormUrl" to cleanFormUrl,
                        "active" to doctor.active,
                        "sortOrder" to safeSortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                doctor.copy(
                    id = docRef.id,
                    userId = uid,
                    name = cleanName,
                    qualification = cleanQualification,
                    specialty = cleanSpecialty,
                    departmentTitle = cleanDepartment,
                    defaultMorningStart = morningStart,
                    defaultMorningEnd = morningEnd,
                    defaultEveningStart = eveningStart,
                    defaultEveningEnd = eveningEnd,
                    googleFormUrl = cleanFormUrl,
                    sortOrder = safeSortOrder
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleDoctorActive(
        userId: String,
        doctorId: String,
        active: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/doctors/$doctorId"
        return try {
            val uid = requireUserId(userId)
            require(doctorId.isNotBlank()) { "Doctor ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("doctors")
                .document(doctorId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDoctorProfile(userId: String, doctorId: String): Result<Unit> {
        val docPath = "users/$userId/doctors/$doctorId"
        return try {
            val uid = requireUserId(userId)
            require(doctorId.isNotBlank()) { "Doctor ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("doctors")
                .document(doctorId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveClinicService(
        userId: String,
        service: ClinicService
    ): Result<ClinicService> {
        var docPath = "users/$userId/clinic_services"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = service.title.trim()
            val cleanCategory = service.category.trim().ifEmpty { "Clinical Service" }
            val cleanTimings = service.timingsLabel.trim()
            val cleanNotes = service.notes.trim().take(300)
            val safeSortOrder = service.sortOrder.coerceIn(0L, 1000L)

            require(cleanTitle.length in 1..120) { "Service title must be 1-120 characters." }
            require(cleanCategory.length in 1..80) { "Category must be 1-80 characters." }
            require(cleanTimings.length in 1..120) { "Service timings must be 1-120 characters." }

            val col = db.collection("users").document(uid).collection("clinic_services")
            val requestedId = service.id.trim()
            val docRef = if (requestedId.isNotEmpty() && VALID_DOC_ID_REGEX.matches(requestedId)) {
                col.document(requestedId)
            } else {
                col.document()
            }
            docPath = docRef.path

            val exists = if (requestedId.isNotEmpty() && VALID_DOC_ID_REGEX.matches(requestedId)) {
                docRef.get().await().exists()
            } else {
                false
            }

            if (exists) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to cleanCategory,
                        "timingsLabel" to cleanTimings,
                        "notes" to cleanNotes,
                        "available" to service.available,
                        "sortOrder" to safeSortOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "category" to cleanCategory,
                        "timingsLabel" to cleanTimings,
                        "notes" to cleanNotes,
                        "available" to service.available,
                        "sortOrder" to safeSortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                service.copy(
                    id = docRef.id,
                    userId = uid,
                    title = cleanTitle,
                    category = cleanCategory,
                    timingsLabel = cleanTimings,
                    notes = cleanNotes,
                    sortOrder = safeSortOrder
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleServiceAvailable(
        userId: String,
        serviceId: String,
        available: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/clinic_services/$serviceId"
        return try {
            val uid = requireUserId(userId)
            require(serviceId.isNotBlank()) { "Service ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("clinic_services")
                .document(serviceId)
                .update(
                    mapOf(
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteClinicService(userId: String, serviceId: String): Result<Unit> {
        val docPath = "users/$userId/clinic_services/$serviceId"
        return try {
            val uid = requireUserId(userId)
            require(serviceId.isNotBlank()) { "Service ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("clinic_services")
                .document(serviceId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveMasterClinicHours(
        userId: String,
        currentConfig: ClinicConfig,
        morningHours: String,
        eveningHours: String,
        clinicStatus: ClinicStatus
    ): Result<Unit> {
        val docPath = "users/$userId/clinic_config/${ClinicConfig.DOC_ID}"
        return try {
            val uid = requireUserId(userId)
            val cleanMorning = morningHours.trim().ifEmpty { ClinicConfig.DEFAULT_MORNING_HOURS }.take(60)
            val cleanEvening = eveningHours.trim().ifEmpty { ClinicConfig.DEFAULT_EVENING_HOURS }.take(60)
            val combined = "$cleanMorning • $cleanEvening".take(100)

            val docRef = db.collection("users")
                .document(uid)
                .collection("clinic_config")
                .document(ClinicConfig.DOC_ID)

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "morningHours" to cleanMorning,
                        "eveningHours" to cleanEvening,
                        "clinicHoursLabel" to combined,
                        "clinicStatus" to clinicStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "clinicName" to currentConfig.clinicName.trim().ifEmpty { ClinicConfig.DEFAULT_CLINIC_NAME },
                        "doctorName" to currentConfig.doctorName.trim().ifEmpty { ClinicConfig.DEFAULT_DOCTOR_NAME },
                        "specialty" to currentConfig.specialty.trim().ifEmpty { ClinicConfig.DEFAULT_SPECIALTY },
                        "clinicPhone" to currentConfig.clinicPhone.trim().ifEmpty { ClinicConfig.DEFAULT_CLINIC_PHONE },
                        "googleFormUrl" to currentConfig.googleFormUrl.trim().ifEmpty { ClinicConfig.DEFAULT_GOOGLE_FORM_URL },
                        "clinicHoursLabel" to combined,
                        "morningHours" to cleanMorning,
                        "eveningHours" to cleanEvening,
                        "slotDurationMinutes" to currentConfig.slotDurationMinutes.coerceIn(10L, 120L),
                        "clinicStatus" to clinicStatus.wireValue,
                        "bookingShareUrl" to currentConfig.bookingShareUrl.trim(),
                        "whatsappChannelUrl" to currentConfig.whatsappChannelUrl.trim(),
                        "appsScriptUrl" to currentConfig.appsScriptUrl.trim(),
                        "autoSyncEnabled" to currentConfig.autoSyncEnabled,
                        "supabaseUrl" to currentConfig.supabaseUrl.trim(),
                        "supabaseAnonKey" to currentConfig.supabaseAnonKey.trim(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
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
        var docPath = "users/$userId/bookings"
        return try {
            val uid = requireUserId(userId)
            val cleanDoctorId = doctorId.trim().take(80).takeIf { it.isNotEmpty() }
            val cleanDoctorName = doctorName.trim().take(100).takeIf { it.isNotEmpty() }
            val cleanToken = tokenNumber.trim().ifEmpty { "T-01" }
            val cleanName = patientName.trim()
            val cleanPhone = patientPhone.trim()
            val cleanAge = patientAge?.trim()?.takeIf { it.isNotEmpty() }
            val cleanLastVisit = if (visitType == VisitType.REVIEW) {
                lastVisitDate?.trim()?.takeIf { it.isNotEmpty() }
            } else null
            val cleanDate = slotDate.trim()
            val cleanSlotLabel = slotTimeLabel.trim()
            val cleanRecordedLabel = recordedTimeLabel.trim().ifEmpty {
                ClinicTimeUtils.currentTimeWithSeconds()
            }
            val cleanFormRef = formReference?.trim()?.takeIf { it.isNotEmpty() }
            val cleanReason = visitReason?.trim()?.takeIf { it.isNotEmpty() }

            require(cleanToken.length in 1..16) { "Invalid token number." }
            require(cleanName.length in 1..100) { "Please enter patient name (1-100 characters)." }
            require(cleanPhone.length in 3..30) { "Please enter a valid phone number." }
            if (cleanAge != null) {
                require(cleanAge.length <= 10) { "Age must be 10 characters or fewer." }
            }
            if (cleanLastVisit != null) {
                require(cleanLastVisit.length <= 60) { "Last visit date must be 60 characters or fewer." }
            }
            require(DATE_KEY_REGEX.matches(cleanDate)) { "Invalid appointment date format." }
            require(cleanSlotLabel.length in 1..20) { "Please select a valid time slot." }
            require(slotMinutes in 0L..1439L) { "Slot time is out of valid bounds." }
            require(cleanRecordedLabel.length in 1..30) { "Invalid recorded time label." }
            require(callDurationSeconds in 0L..86400L) { "Invalid call duration." }
            if (cleanFormRef != null) {
                require(cleanFormRef.length <= 120) { "Reference note cannot exceed 120 characters." }
            }
            if (cleanReason != null) {
                require(cleanReason.length <= 300) { "Visit reason cannot exceed 300 characters." }
            }

            val docRef = db.collection("users")
                .document(uid)
                .collection("bookings")
                .document()
            docPath = docRef.path

            val safeDuration = if (channel == BookingChannel.PHONE_CALL) callDurationSeconds else 0L
            val resolvedPool = if (channel == BookingChannel.RESERVED_SEAT) SeatPool.RESERVED else seatPool
            val rawPayload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "doctorId" to cleanDoctorId,
                "doctorName" to cleanDoctorName,
                "tokenNumber" to cleanToken,
                "patientName" to cleanName,
                "patientPhone" to cleanPhone,
                "patientAge" to cleanAge,
                "visitType" to visitType.wireValue,
                "lastVisitDate" to cleanLastVisit,
                "bookingChannel" to channel.wireValue,
                "seatPool" to resolvedPool.wireValue,
                "slotDate" to cleanDate,
                "slotTimeLabel" to cleanSlotLabel,
                "slotMinutes" to slotMinutes,
                "recordedTimeLabel" to cleanRecordedLabel,
                "callDurationSeconds" to safeDuration,
                "formReference" to cleanFormRef,
                "visitReason" to cleanReason,
                "status" to BookingStatus.CONFIRMED.wireValue,
                "recordedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val sanitizedPayload: Map<String, Any> = buildMap {
                rawPayload.forEach { (key, value) ->
                    if (value != null) put(key, value)
                }
            }

            docRef.set(sanitizedPayload).await()
            val createdBooking = Booking(
                id = docRef.id,
                userId = uid,
                doctorId = cleanDoctorId.orEmpty(),
                doctorName = cleanDoctorName.orEmpty(),
                tokenNumber = cleanToken,
                patientName = cleanName,
                patientPhone = cleanPhone,
                patientAge = cleanAge,
                visitType = visitType.wireValue,
                lastVisitDate = cleanLastVisit,
                bookingChannel = channel.wireValue,
                seatPool = resolvedPool.wireValue,
                slotDate = cleanDate,
                slotTimeLabel = cleanSlotLabel,
                slotMinutes = slotMinutes,
                recordedTimeLabel = cleanRecordedLabel,
                callDurationSeconds = safeDuration,
                formReference = cleanFormRef,
                visitReason = cleanReason,
                status = BookingStatus.CONFIRMED.wireValue
            )
            Result.success(createdBooking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateBookingStatus(
        userId: String,
        bookingId: String,
        newStatus: BookingStatus
    ): Result<Unit> {
        val docPath = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId(userId)
            require(bookingId.isNotBlank()) { "Booking ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("bookings")
                .document(bookingId)
                .update(
                    mapOf(
                        "status" to newStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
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
        val docPath = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId(userId)
            require(bookingId.isNotBlank()) { "Booking ID must not be blank." }
            val cleanDoctorId = doctorId?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val cleanDoctorName = doctorName?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
            val cleanName = patientName.trim()
            val cleanPhone = patientPhone.trim()
            val cleanAge = patientAge.trim()
            val cleanLastVisit = if (visitType == VisitType.REVIEW) lastVisitDate.trim() else ""
            val cleanDate = slotDate.trim()
            val cleanSlotLabel = slotTimeLabel.trim()
            val cleanFormRef = formReference.trim()
            val cleanReason = visitReason.trim()

            require(cleanName.length in 1..100) { "Patient name must be between 1 and 100 characters." }
            require(cleanPhone.length in 3..30) { "Patient phone must be between 3 and 30 characters." }
            require(cleanAge.length <= 10) { "Age cannot exceed 10 characters." }
            require(cleanLastVisit.length <= 60) { "Last visit date cannot exceed 60 characters." }
            require(DATE_KEY_REGEX.matches(cleanDate)) { "Invalid appointment date format." }
            require(cleanSlotLabel.length in 1..20) { "Please select a valid consultation slot." }
            require(slotMinutes in 0L..1439L) { "Slot time is out of valid bounds." }
            require(cleanFormRef.length <= 120) { "Reference note cannot exceed 120 characters." }
            require(cleanReason.length <= 300) { "Visit reason cannot exceed 300 characters." }

            val updates = linkedMapOf<String, Any>(
                "patientName" to cleanName,
                "patientPhone" to cleanPhone,
                "patientAge" to cleanAge,
                "visitType" to visitType.wireValue,
                "lastVisitDate" to cleanLastVisit,
                "slotDate" to cleanDate,
                "slotTimeLabel" to cleanSlotLabel,
                "slotMinutes" to slotMinutes,
                "formReference" to cleanFormRef,
                "visitReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanDoctorId != null) updates["doctorId"] = cleanDoctorId
            if (cleanDoctorName != null) updates["doctorName"] = cleanDoctorName

            db.collection("users")
                .document(uid)
                .collection("bookings")
                .document(bookingId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun rescheduleBooking(
        userId: String,
        bookingId: String,
        newSlotDate: String,
        newSlotTimeLabel: String,
        newSlotMinutes: Long
    ): Result<Unit> {
        val docPath = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId(userId)
            require(bookingId.isNotBlank()) { "Booking ID must not be blank." }
            val cleanDate = newSlotDate.trim()
            val cleanLabel = newSlotTimeLabel.trim()
            require(DATE_KEY_REGEX.matches(cleanDate)) { "Invalid appointment date format." }
            require(cleanLabel.length in 1..20) { "Please select a valid time slot." }
            require(newSlotMinutes in 0L..1439L) { "Slot time is out of valid bounds." }

            db.collection("users")
                .document(uid)
                .collection("bookings")
                .document(bookingId)
                .update(
                    mapOf(
                        "slotDate" to cleanDate,
                        "slotTimeLabel" to cleanLabel,
                        "slotMinutes" to newSlotMinutes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun swapBookingSlots(
        userId: String,
        first: Booking,
        second: Booking
    ): Result<Unit> {
        val docPath = "users/$userId/bookings"
        return try {
            val uid = requireUserId(userId)
            require(first.id.isNotBlank() && second.id.isNotBlank()) { "Booking IDs must not be blank." }
            val col = db.collection("users").document(uid).collection("bookings")
            val batch = db.batch()
            batch.update(
                col.document(first.id),
                mapOf(
                    "slotTimeLabel" to second.slotTimeLabel,
                    "slotMinutes" to second.slotMinutes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                col.document(second.id),
                mapOf(
                    "slotTimeLabel" to first.slotTimeLabel,
                    "slotMinutes" to first.slotMinutes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteBooking(userId: String, bookingId: String): Result<Unit> {
        val docPath = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId(userId)
            require(bookingId.isNotBlank()) { "Booking ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("bookings")
                .document(bookingId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleBlockedSlot(
        userId: String,
        slotDate: String,
        slotMinutes: Long,
        currentlyBlocked: Boolean
    ): Result<Unit> {
        val blockId = BlockedSlot.docIdFor(slotDate, slotMinutes)
        val docPath = "users/$userId/blocked_slots/$blockId"
        return try {
            val uid = requireUserId(userId)
            require(DATE_KEY_REGEX.matches(slotDate)) { "Invalid date format." }
            require(slotMinutes in 0L..1439L) { "Invalid slot time." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("blocked_slots")
                .document(blockId)

            if (currentlyBlocked) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "slotDate" to slotDate,
                        "slotMinutes" to slotMinutes,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyBlocked) OperationType.DELETE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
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
        val docPath = "users/$userId/clinic_config/${ClinicConfig.DOC_ID}"
        return try {
            val uid = requireUserId(userId)
            val cleanClinic = clinicName.trim()
            val cleanDoctor = doctorName.trim()
            val cleanSpecialty = specialty.trim()
            val cleanPhone = clinicPhone.trim()
            val cleanFormUrl = googleFormUrl.trim()
            val cleanHours = clinicHoursLabel.trim().take(100)
            val cleanMorning = morningHours.trim().ifEmpty { ClinicConfig.DEFAULT_MORNING_HOURS }.take(60)
            val cleanEvening = eveningHours.trim().ifEmpty { ClinicConfig.DEFAULT_EVENING_HOURS }.take(60)
            val cleanShareUrl = bookingShareUrl.trim()
            val cleanWhatsappChannel = whatsappChannelUrl.trim()
            val cleanAppsScript = appsScriptUrl.trim()
            val cleanSupabaseUrl = supabaseUrl.trim()
            val cleanSupabaseKey = supabaseAnonKey.trim()

            require(cleanClinic.length in 1..100) { "Clinic name must be 1-100 characters." }
            require(cleanDoctor.length in 1..100) { "Doctor name must be 1-100 characters." }
            require(cleanSpecialty.length in 1..100) { "Specialty must be 1-100 characters." }
            require(cleanPhone.length in 3..30) { "Clinic phone must be 3-30 characters." }
            require(cleanFormUrl.length <= 500) { "Google Form URL cannot exceed 500 characters." }
            require(cleanHours.length in 1..100) { "Clinic hours must be 1-100 characters." }
            require(slotDurationMinutes in 10L..120L) { "Slot duration must be 10-120 minutes." }
            require(cleanShareUrl.length <= 500) { "Booking link cannot exceed 500 characters." }
            require(cleanWhatsappChannel.length <= 500) { "WhatsApp Channel URL cannot exceed 500 characters." }
            require(cleanAppsScript.length <= 500) { "Apps Script URL cannot exceed 500 characters." }
            require(cleanSupabaseUrl.length <= 300) { "Supabase URL cannot exceed 300 characters." }
            require(cleanSupabaseKey.length <= 600) { "Supabase Anon Key cannot exceed 600 characters." }

            val docRef = db.collection("users")
                .document(uid)
                .collection("clinic_config")
                .document(ClinicConfig.DOC_ID)

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "clinicName" to cleanClinic,
                        "doctorName" to cleanDoctor,
                        "specialty" to cleanSpecialty,
                        "clinicPhone" to cleanPhone,
                        "googleFormUrl" to cleanFormUrl,
                        "clinicHoursLabel" to cleanHours,
                        "morningHours" to cleanMorning,
                        "eveningHours" to cleanEvening,
                        "slotDurationMinutes" to slotDurationMinutes,
                        "clinicStatus" to clinicStatus.wireValue,
                        "bookingShareUrl" to cleanShareUrl,
                        "whatsappChannelUrl" to cleanWhatsappChannel,
                        "appsScriptUrl" to cleanAppsScript,
                        "autoSyncEnabled" to autoSyncEnabled,
                        "supabaseUrl" to cleanSupabaseUrl,
                        "supabaseAnonKey" to cleanSupabaseKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "clinicName" to cleanClinic,
                        "doctorName" to cleanDoctor,
                        "specialty" to cleanSpecialty,
                        "clinicPhone" to cleanPhone,
                        "googleFormUrl" to cleanFormUrl,
                        "clinicHoursLabel" to cleanHours,
                        "morningHours" to cleanMorning,
                        "eveningHours" to cleanEvening,
                        "slotDurationMinutes" to slotDurationMinutes,
                        "clinicStatus" to clinicStatus.wireValue,
                        "bookingShareUrl" to cleanShareUrl,
                        "whatsappChannelUrl" to cleanWhatsappChannel,
                        "appsScriptUrl" to cleanAppsScript,
                        "autoSyncEnabled" to autoSyncEnabled,
                        "supabaseUrl" to cleanSupabaseUrl,
                        "supabaseAnonKey" to cleanSupabaseKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveDaySchedule(
        userId: String,
        schedule: DaySchedule
    ): Result<Unit> {
        val cleanDate = schedule.slotDate.trim()
        val cleanDoctorId = schedule.doctorId.trim().take(80)
        val docId = if (cleanDoctorId.isNotEmpty()) {
            DaySchedule.compositeKey(cleanDoctorId, cleanDate)
        } else {
            cleanDate
        }
        val docPath = "users/$userId/day_schedules/$docId"
        return try {
            val uid = requireUserId(userId)
            require(DATE_KEY_REGEX.matches(cleanDate)) { "Invalid schedule date format." }
            val cleanNote = schedule.customNote?.trim().orEmpty()
            require(cleanNote.length <= 160) { "Custom note cannot exceed 160 characters." }
            val morningStart = schedule.morningStartMinutes.coerceIn(0L, 1439L)
            val morningEnd = schedule.morningEndMinutes.coerceIn(0L, 1439L)
            val eveningStart = schedule.eveningStartMinutes.coerceIn(0L, 1439L)
            val eveningEnd = schedule.eveningEndMinutes.coerceIn(0L, 1439L)
            val duration = schedule.slotDurationMinutes.coerceIn(10L, 60L)
            val windowRule = schedule.bookingWindowRuleEnum().wireValue
            val standardLimit = schedule.standardSeatLimit.coerceIn(0L, 96L)
            val reservedQuota = schedule.reservedSeatQuota.coerceIn(0L, 50L)
            val releaseState = schedule.reservedReleaseStateEnum().wireValue
            require(schedule.slots.size <= DaySchedule.MAX_SLOTS_PER_DAY) {
                "Maximum ${DaySchedule.MAX_SLOTS_PER_DAY} slots allowed per date."
            }
            val slotMaps = schedule.slots.map { it.toMap() }
            val openState = schedule.openStateEnum().wireValue

            val docRef = db.collection("users")
                .document(uid)
                .collection("day_schedules")
                .document(docId)

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "openState" to openState,
                        "customNote" to cleanNote,
                        "morningStartMinutes" to morningStart,
                        "morningEndMinutes" to morningEnd,
                        "eveningStartMinutes" to eveningStart,
                        "eveningEndMinutes" to eveningEnd,
                        "slotDurationMinutes" to duration,
                        "bookingWindowRule" to windowRule,
                        "standardSeatLimit" to standardLimit,
                        "reservedSeatQuota" to reservedQuota,
                        "reservedReleaseState" to releaseState,
                        "slots" to slotMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val createPayload = linkedMapOf<String, Any>(
                    "userId" to uid,
                    "slotDate" to cleanDate,
                    "openState" to openState,
                    "customNote" to cleanNote,
                    "morningStartMinutes" to morningStart,
                    "morningEndMinutes" to morningEnd,
                    "eveningStartMinutes" to eveningStart,
                    "eveningEndMinutes" to eveningEnd,
                    "slotDurationMinutes" to duration,
                    "bookingWindowRule" to windowRule,
                    "standardSeatLimit" to standardLimit,
                    "reservedSeatQuota" to reservedQuota,
                    "reservedReleaseState" to releaseState,
                    "slots" to slotMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanDoctorId.isNotEmpty()) {
                    createPayload["doctorId"] = cleanDoctorId
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun seedInitialClinicDataIfEmpty(userId: String) {
        try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)

            // 1. Seed default Apex Health Care clinic_config if absent
            val configSnap = userDoc.collection("clinic_config")
                .document(ClinicConfig.DOC_ID)
                .get()
                .await()
            if (!configSnap.exists()) {
                saveClinicConfig(
                    userId = uid,
                    clinicName = ClinicConfig.DEFAULT_CLINIC_NAME,
                    doctorName = ClinicConfig.DEFAULT_DOCTOR_NAME,
                    specialty = ClinicConfig.DEFAULT_SPECIALTY,
                    clinicPhone = ClinicConfig.DEFAULT_CLINIC_PHONE,
                    googleFormUrl = ClinicConfig.DEFAULT_GOOGLE_FORM_URL,
                    clinicHoursLabel = ClinicConfig.DEFAULT_CLINIC_HOURS,
                    slotDurationMinutes = ClinicConfig.DEFAULT_SLOT_DURATION_MINUTES,
                    clinicStatus = ClinicStatus.OPEN_TODAY,
                    morningHours = ClinicConfig.DEFAULT_MORNING_HOURS,
                    eveningHours = ClinicConfig.DEFAULT_EVENING_HOURS,
                    bookingShareUrl = ClinicConfig.DEFAULT_BOOKING_SHARE_URL
                )
            }

            // 2. Seed 4 Apex Health Care clinical services if empty
            val existingServices = userDoc.collection("clinic_services").limit(1).get().await()
            if (existingServices.isEmpty) {
                ClinicService.defaultServices(uid).forEach { svc ->
                    saveClinicService(uid, svc)
                }
            }

            // 3. Seed 4 Apex Health Care doctors + per-doctor starter schedules & appointments if empty
            val existingDoctors = userDoc.collection("doctors").limit(1).get().await()
            if (existingDoctors.isEmpty) {
                val defaultDocs = DoctorProfile.defaultDoctors(uid)
                defaultDocs.forEach { doc ->
                    saveDoctorProfile(uid, doc)
                }

                val today = ClinicTimeUtils.dateKeyOffsetFromToday(0)
                val tomorrow = ClinicTimeUtils.dateKeyOffsetFromToday(1)
                val dayPlus2 = ClinicTimeUtils.dateKeyOffsetFromToday(2)

                defaultDocs.forEach { doc ->
                    val todaySlots = ClinicTimeUtils.generateSlotsFromTimings(
                        morningStartMinutes = doc.defaultMorningStart,
                        morningEndMinutes = doc.defaultMorningEnd,
                        eveningStartMinutes = doc.defaultEveningStart,
                        eveningEndMinutes = doc.defaultEveningEnd,
                        durationMinutes = 15L
                    )
                    saveDaySchedule(
                        uid,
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
                            slots = todaySlots
                        )
                    )
                    saveDaySchedule(
                        uid,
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
                            slots = todaySlots
                        )
                    )
                    saveDaySchedule(
                        uid,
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
                            slots = todaySlots
                        )
                    )
                }

                // Seed starter appointments across all 4 Apex Health Care doctors
                val existingBookings = userDoc.collection("bookings").limit(1).get().await()
                if (existingBookings.isEmpty) {
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_RASIM,
                        doctorName = "Dr. Muhammed Rasim S",
                        tokenNumber = "T-01",
                        patientName = "Abdul Aziz",
                        patientPhone = "+91 98470 55112",
                        patientAge = "52",
                        visitType = VisitType.PRIMARY,
                        lastVisitDate = null,
                        channel = BookingChannel.WALK_IN,
                        slotDate = today,
                        slotTimeLabel = "09:00 AM",
                        slotMinutes = 540L,
                        recordedTimeLabel = "08:35:10 AM",
                        callDurationSeconds = 0L,
                        formReference = null,
                        visitReason = "Fever & general health checkup",
                        seatPool = SeatPool.STANDARD
                    )
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_RASIM,
                        doctorName = "Dr. Muhammed Rasim S",
                        tokenNumber = "T-02",
                        patientName = "Mariyam Kutty",
                        patientPhone = "+91 94472 66109",
                        patientAge = "66",
                        visitType = VisitType.REVIEW,
                        lastVisitDate = "2 Weeks Ago",
                        channel = BookingChannel.PHONE_CALL,
                        slotDate = today,
                        slotTimeLabel = "09:15 AM",
                        slotMinutes = 555L,
                        recordedTimeLabel = "08:41:22 AM",
                        callDurationSeconds = 42L,
                        formReference = null,
                        visitReason = "Diabetes & BP review",
                        seatPool = SeatPool.STANDARD
                    )
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_RAMEES,
                        doctorName = "Dr. Muhammed Ramees",
                        tokenNumber = "T-01",
                        patientName = "Amina Khalid",
                        patientPhone = "+91 98470 11223",
                        patientAge = "64",
                        visitType = VisitType.REVIEW,
                        lastVisitDate = "2 Weeks Ago",
                        channel = BookingChannel.PHONE_CALL,
                        slotDate = today,
                        slotTimeLabel = "09:30 AM",
                        slotMinutes = 570L,
                        recordedTimeLabel = "08:42:15 AM",
                        callDurationSeconds = 54L,
                        formReference = null,
                        visitReason = "BP & ECG Follow-up",
                        seatPool = SeatPool.STANDARD
                    )
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_RAMEES,
                        doctorName = "Dr. Muhammed Ramees",
                        tokenNumber = "T-02",
                        patientName = "Suresh Nair",
                        patientPhone = "+91 94471 88990",
                        patientAge = "57",
                        visitType = VisitType.PRIMARY,
                        lastVisitDate = null,
                        channel = BookingChannel.GOOGLE_FORM,
                        slotDate = today,
                        slotTimeLabel = "09:45 AM",
                        slotMinutes = 585L,
                        recordedTimeLabel = "08:55:04 AM",
                        callDurationSeconds = 0L,
                        formReference = "GF-104",
                        visitReason = "Chest discomfort evaluation",
                        seatPool = SeatPool.STANDARD
                    )
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_RAMEES,
                        doctorName = "Dr. Muhammed Ramees",
                        tokenNumber = "T-03",
                        patientName = "Rajan Menon",
                        patientPhone = "+91 97450 33120",
                        patientAge = "68",
                        visitType = VisitType.REVIEW,
                        lastVisitDate = "1 Month Ago",
                        channel = BookingChannel.WALK_IN,
                        slotDate = today,
                        slotTimeLabel = "10:00 AM",
                        slotMinutes = 600L,
                        recordedTimeLabel = "09:12:40 AM",
                        callDurationSeconds = 0L,
                        formReference = null,
                        visitReason = "Post-angiogram review",
                        seatPool = SeatPool.RESERVED
                    )
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_AMJITHA,
                        doctorName = "Dr. Amjitha PT",
                        tokenNumber = "T-01",
                        patientName = "Lakshmi Devi",
                        patientPhone = "+91 98951 77420",
                        patientAge = "49",
                        visitType = VisitType.REVIEW,
                        lastVisitDate = "1 Month Ago",
                        channel = BookingChannel.GOOGLE_FORM,
                        slotDate = today,
                        slotTimeLabel = "09:30 AM",
                        slotMinutes = 570L,
                        recordedTimeLabel = "08:50:12 AM",
                        callDurationSeconds = 0L,
                        formReference = "GF-201",
                        visitReason = "Thyroid & lipid profile follow-up",
                        seatPool = SeatPool.STANDARD
                    )
                    createBooking(
                        userId = uid,
                        doctorId = DoctorProfile.ID_NAJUMA,
                        doctorName = "Dr. Najuma A",
                        tokenNumber = "T-01",
                        patientName = "Kunjumon Varghese",
                        patientPhone = "+91 94460 99210",
                        patientAge = "61",
                        visitType = VisitType.PRIMARY,
                        lastVisitDate = null,
                        channel = BookingChannel.GOOGLE_FORM,
                        slotDate = today,
                        slotTimeLabel = "09:45 AM",
                        slotMinutes = 585L,
                        recordedTimeLabel = "09:04:30 AM",
                        callDurationSeconds = 0L,
                        formReference = "GF-305",
                        visitReason = "Blurred vision & cataract screening",
                        seatPool = SeatPool.STANDARD
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal: app functions normally even if offline during first launch
        }
    }

    private companion object {
        val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
        val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    }
}
