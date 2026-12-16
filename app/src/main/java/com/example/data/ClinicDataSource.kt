package com.example.data

import kotlinx.coroutines.flow.Flow

interface ClinicDataSource {
    fun observeDoctors(userId: String): Flow<List<DoctorProfile>>
    fun observeClinicServices(userId: String): Flow<List<ClinicService>>
    fun observeBookings(userId: String): Flow<List<Booking>>
    fun observeClinicConfig(userId: String): Flow<ClinicConfig>
    fun observeBlockedSlots(userId: String): Flow<List<BlockedSlot>>
    fun observeDaySchedules(userId: String): Flow<List<DaySchedule>>

    suspend fun saveDoctorProfile(userId: String, doctor: DoctorProfile): Result<DoctorProfile>
    suspend fun toggleDoctorActive(userId: String, doctorId: String, active: Boolean): Result<Unit>
    suspend fun deleteDoctorProfile(userId: String, doctorId: String): Result<Unit>

    suspend fun saveClinicService(userId: String, service: ClinicService): Result<ClinicService>
    suspend fun toggleServiceAvailable(userId: String, serviceId: String, available: Boolean): Result<Unit>
    suspend fun deleteClinicService(userId: String, serviceId: String): Result<Unit>

    suspend fun saveMasterClinicHours(
        userId: String,
        currentConfig: ClinicConfig,
        morningHours: String,
        eveningHours: String,
        clinicStatus: ClinicStatus
    ): Result<Unit>

    suspend fun createBooking(
        userId: String,
        doctorId: String = DoctorProfile.DEFAULT_PRIMARY_DOCTOR_ID,
        doctorName: String = "",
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
        seatPool: SeatPool = if (channel == BookingChannel.RESERVED_SEAT) SeatPool.RESERVED else SeatPool.STANDARD
    ): Result<Booking>

    suspend fun updateBookingStatus(
        userId: String,
        bookingId: String,
        newStatus: BookingStatus
    ): Result<Unit>

    suspend fun updateBookingDetails(
        userId: String,
        bookingId: String,
        doctorId: String? = null,
        doctorName: String? = null,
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
    ): Result<Unit>

    suspend fun rescheduleBooking(
        userId: String,
        bookingId: String,
        newSlotDate: String,
        newSlotTimeLabel: String,
        newSlotMinutes: Long
    ): Result<Unit>

    suspend fun swapBookingSlots(
        userId: String,
        first: Booking,
        second: Booking
    ): Result<Unit>

    suspend fun deleteBooking(userId: String, bookingId: String): Result<Unit>

    suspend fun toggleBlockedSlot(
        userId: String,
        slotDate: String,
        slotMinutes: Long,
        currentlyBlocked: Boolean
    ): Result<Unit>

    suspend fun saveClinicConfig(
        userId: String,
        clinicName: String,
        doctorName: String,
        specialty: String,
        clinicPhone: String,
        googleFormUrl: String,
        clinicHoursLabel: String,
        slotDurationMinutes: Long,
        clinicStatus: ClinicStatus,
        morningHours: String = ClinicConfig.DEFAULT_MORNING_HOURS,
        eveningHours: String = ClinicConfig.DEFAULT_EVENING_HOURS,
        bookingShareUrl: String = ClinicConfig.DEFAULT_BOOKING_SHARE_URL,
        whatsappChannelUrl: String = "",
        appsScriptUrl: String = "",
        autoSyncEnabled: Boolean = false,
        supabaseUrl: String = "",
        supabaseAnonKey: String = ""
    ): Result<Unit>

    suspend fun saveDaySchedule(userId: String, schedule: DaySchedule): Result<Unit>

    suspend fun seedInitialClinicDataIfEmpty(userId: String)
}
