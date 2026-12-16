package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class BookingChannel(val wireValue: String, val displayLabel: String) {
    APP_DIRECT("APP_DIRECT", "Web App"),
    GOOGLE_FORM("GOOGLE_FORM", "Google Form"),
    PHONE_CALL("PHONE_CALL", "Phone Call"),
    WALK_IN("WALK_IN", "Walk-In"),
    RESERVED_SEAT("RESERVED_SEAT", "Reserved Seat");

    companion object {
        fun fromRaw(raw: String?): BookingChannel =
            entries.firstOrNull { it.wireValue == raw } ?: APP_DIRECT
    }
}

enum class SeatPool(val wireValue: String) {
    STANDARD("STANDARD"),
    RESERVED("RESERVED");

    companion object {
        fun fromRaw(raw: String?): SeatPool =
            entries.firstOrNull { it.wireValue == raw } ?: STANDARD
    }
}

enum class BookingWindowRule(
    val wireValue: String,
    val labelEn: String,
    val hoursBefore: Int
) {
    ALWAYS_OPEN("ALWAYS_OPEN", "Open Now", 0),
    BEFORE_24H("BEFORE_24H", "24 Hours Before", 24),
    BEFORE_48H("BEFORE_48H", "48 Hours Before", 48);

    companion object {
        fun fromRaw(raw: String?): BookingWindowRule =
            entries.firstOrNull { it.wireValue == raw } ?: ALWAYS_OPEN
    }
}

enum class ReservedReleaseState(val wireValue: String) {
    LOCKED("LOCKED"),
    RELEASED("RELEASED");

    companion object {
        fun fromRaw(raw: String?): ReservedReleaseState =
            entries.firstOrNull { it.wireValue == raw } ?: LOCKED
    }
}

enum class QueueSourceFilter(val label: String) {
    ALL("All"),
    WEB_APP("Web App"),
    GOOGLE_FORM("Google Form"),
    PHONE_CALL("Phone Call"),
    WALK_IN("Walk-In");

    fun matches(booking: Booking): Boolean = when (this) {
        ALL -> true
        WEB_APP -> booking.channelEnum() == BookingChannel.APP_DIRECT || booking.channelEnum() == BookingChannel.RESERVED_SEAT
        GOOGLE_FORM -> booking.channelEnum() == BookingChannel.GOOGLE_FORM
        PHONE_CALL -> booking.channelEnum() == BookingChannel.PHONE_CALL
        WALK_IN -> booking.channelEnum() == BookingChannel.WALK_IN
    }
}

enum class QueueStatusFilter(val label: String) {
    ALL("All"),
    WAITING("Waiting"),
    COMPLETED("Completed"),
    RESERVED("Reserved/Overflow"),
    CANCELLED("Cancelled");

    fun matches(booking: Booking): Boolean {
        val status = booking.statusEnum()
        return when (this) {
            ALL -> true
            WAITING -> status == BookingStatus.CONFIRMED || status == BookingStatus.CHECKED_IN
            COMPLETED -> status == BookingStatus.COMPLETED
            RESERVED -> booking.seatPoolEnum() == SeatPool.RESERVED && status != BookingStatus.CANCELLED
            CANCELLED -> status == BookingStatus.CANCELLED
        }
    }
}

enum class VisitType(
    val wireValue: String,
    val titleEn: String,
    val titleMl: String,
    val subtitleEn: String
) {
    PRIMARY(
        wireValue = "PRIMARY",
        titleEn = "Primary Consultation",
        titleMl = "പുതിയ പരിശോധന",
        subtitleEn = "New visit / First time"
    ),
    REVIEW(
        wireValue = "REVIEW",
        titleEn = "Review Visit",
        titleMl = "തുടർ പരിശോധന",
        subtitleEn = "Follow-up visit"
    );

    companion object {
        fun fromRaw(raw: String?): VisitType =
            entries.firstOrNull { it.wireValue == raw } ?: PRIMARY
    }
}

enum class ClinicStatus(
    val wireValue: String,
    val labelEn: String,
    val labelMl: String
) {
    OPEN_TODAY("OPEN_TODAY", "Open Now", "ഇപ്പോൾ തുറന്നിരിക്കുന്നു"),
    BREAK("BREAK", "Break", "ഇടവേള"),
    CLOSED("CLOSED", "Closed", "അടച്ചിരിക്കുന്നു"),
    NEXT_TOMORROW("NEXT_TOMORROW", "Next Available Tomorrow", "അടുത്ത ലഭ്യത നാളെ");

    companion object {
        fun fromRaw(raw: String?): ClinicStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN_TODAY
    }
}

enum class BookingStatus(val wireValue: String, val displayLabel: String) {
    CONFIRMED("CONFIRMED", "Confirmed"),
    CHECKED_IN("CHECKED_IN", "Checked In"),
    COMPLETED("COMPLETED", "Completed"),
    CANCELLED("CANCELLED", "Cancelled");

    val terminal: Boolean
        get() = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.wireValue == raw } ?: CONFIRMED
    }
}

enum class SlotPeriod(val titleEn: String, val titleMl: String) {
    MORNING("Morning", "രാവിലെ"),
    EVENING("Evening", "വൈകുന്നേരം");

    companion object {
        fun fromRaw(raw: String?): SlotPeriod =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class DateOpenState(val wireValue: String, val label: String) {
    OPEN("OPEN", "Open for Booking"),
    CLOSED("CLOSED", "Closed / Holiday");

    companion object {
        fun fromRaw(raw: String?): DateOpenState =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

enum class SlotBlockState(val wireValue: String) {
    OPEN("OPEN"),
    BLOCKED("BLOCKED");

    companion object {
        fun fromRaw(raw: String?): SlotBlockState =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val tokenNumber: String = "T-01",
    val patientName: String = "",
    val patientPhone: String = "",
    val patientAge: String? = null,
    val visitType: String = VisitType.PRIMARY.wireValue,
    val lastVisitDate: String? = null,
    val bookingChannel: String = BookingChannel.APP_DIRECT.wireValue,
    val seatPool: String = SeatPool.STANDARD.wireValue,
    val slotDate: String = "",
    val slotTimeLabel: String = "",
    val slotMinutes: Long = 600L,
    val recordedTimeLabel: String = "",
    val callDurationSeconds: Long = 0L,
    val formReference: String? = null,
    val visitReason: String? = null,
    val status: String = BookingStatus.CONFIRMED.wireValue,
    @ServerTimestamp val recordedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedDoctorId(): String = doctorId.trim().ifEmpty { DoctorProfile.ID_RAMEES }
    fun resolvedDoctorName(): String = doctorName.trim().ifEmpty { "Dr. Muhammed Ramees" }
    fun channelEnum(): BookingChannel = BookingChannel.fromRaw(bookingChannel)
    fun seatPoolEnum(): SeatPool =
        if (bookingChannel == BookingChannel.RESERVED_SEAT.wireValue) SeatPool.RESERVED
        else SeatPool.fromRaw(seatPool)
    fun visitTypeEnum(): VisitType = VisitType.fromRaw(visitType)
    fun statusEnum(): BookingStatus = BookingStatus.fromRaw(status)
    fun periodEnum(): SlotPeriod = if (slotMinutes < 780L) SlotPeriod.MORNING else SlotPeriod.EVENING
}

@Keep
@IgnoreExtraProperties
data class ClinicConfig(
    @DocumentId val id: String = DOC_ID,
    val userId: String = "",
    val clinicName: String = DEFAULT_CLINIC_NAME,
    val doctorName: String = DEFAULT_DOCTOR_NAME,
    val specialty: String = DEFAULT_SPECIALTY,
    val clinicPhone: String = DEFAULT_CLINIC_PHONE,
    val googleFormUrl: String = DEFAULT_GOOGLE_FORM_URL,
    val clinicHoursLabel: String = DEFAULT_CLINIC_HOURS,
    val morningHours: String = DEFAULT_MORNING_HOURS,
    val eveningHours: String = DEFAULT_EVENING_HOURS,
    val slotDurationMinutes: Long = DEFAULT_SLOT_DURATION_MINUTES,
    val clinicStatus: String = ClinicStatus.OPEN_TODAY.wireValue,
    val bookingShareUrl: String = DEFAULT_BOOKING_SHARE_URL,
    val whatsappChannelUrl: String = "",
    val appsScriptUrl: String = "",
    val autoSyncEnabled: Boolean = false,
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): ClinicStatus = ClinicStatus.fromRaw(clinicStatus)
    fun resolvedShareUrl(): String = bookingShareUrl.trim().ifEmpty { DEFAULT_BOOKING_SHARE_URL }
    fun hasSupabaseConfigured(): Boolean = SupabaseSyncClient.isConfigured(supabaseUrl, supabaseAnonKey)
    fun hasAppsScriptConfigured(): Boolean = GoogleSheetSyncClient.isValidWebAppUrl(appsScriptUrl)

    companion object {
        const val DOC_ID = "default"
        const val ADMIN_PIN = "1234"
        const val DEFAULT_CLINIC_NAME = "Apex Health Care"
        const val DEFAULT_DOCTOR_NAME = "Dr. Muhammed Rasim S"
        const val DEFAULT_SPECIALTY = "Multi-Specialty Clinic & Diagnostics"
        const val DEFAULT_CLINIC_PHONE = "+910000000000"
        const val DEFAULT_GOOGLE_FORM_URL = "https://docs.google.com/forms/"
        const val DEFAULT_BOOKING_SHARE_URL = "https://apex-healthcare.app/book"
        const val DEFAULT_MORNING_HOURS = "08:30 AM – 01:30 PM"
        const val DEFAULT_EVENING_HOURS = "04:00 PM – 08:30 PM"
        const val DEFAULT_CLINIC_HOURS = "08:30 AM – 01:30 PM • 04:00 PM – 08:30 PM"
        const val DEFAULT_SLOT_DURATION_MINUTES = 15L
    }
}

@Keep
@IgnoreExtraProperties
data class ScheduledSlot(
    val slotId: String = "",
    val label: String = "",
    val minutes: Long = 570L,
    val period: String = SlotPeriod.MORNING.name,
    val slotState: String = SlotBlockState.OPEN.wireValue,
    val breakNote: String = ""
) {
    fun periodEnum(): SlotPeriod = SlotPeriod.fromRaw(period)
    fun blockStateEnum(): SlotBlockState = SlotBlockState.fromRaw(slotState)

    fun toMap(): Map<String, Any> = linkedMapOf(
        "slotId" to slotId.trim().take(64).ifEmpty { "slot_${minutes}" },
        "label" to label.trim().take(24).ifEmpty { ClinicTimeUtils.formatMinutesLabel(minutes.toInt()) },
        "minutes" to minutes.coerceIn(0L, 1439L),
        "period" to periodEnum().name,
        "slotState" to blockStateEnum().wireValue,
        "breakNote" to breakNote.trim().take(60)
    )
}

@Keep
@IgnoreExtraProperties
data class DaySchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val doctorId: String = "",
    val slotDate: String = "",
    val openState: String = DateOpenState.OPEN.wireValue,
    val customNote: String? = null,
    val morningStartMinutes: Long = DEFAULT_MORNING_START,
    val morningEndMinutes: Long = DEFAULT_MORNING_END,
    val eveningStartMinutes: Long = DEFAULT_EVENING_START,
    val eveningEndMinutes: Long = DEFAULT_EVENING_END,
    val slotDurationMinutes: Long = ClinicConfig.DEFAULT_SLOT_DURATION_MINUTES,
    val bookingWindowRule: String = BookingWindowRule.ALWAYS_OPEN.wireValue,
    val standardSeatLimit: Long = DEFAULT_STANDARD_SEAT_LIMIT,
    val reservedSeatQuota: Long = DEFAULT_RESERVED_SEAT_QUOTA,
    val reservedReleaseState: String = ReservedReleaseState.LOCKED.wireValue,
    val slots: List<ScheduledSlot> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun openStateEnum(): DateOpenState = DateOpenState.fromRaw(openState)
    fun bookingWindowRuleEnum(): BookingWindowRule = BookingWindowRule.fromRaw(bookingWindowRule)
    fun reservedReleaseStateEnum(): ReservedReleaseState = ReservedReleaseState.fromRaw(reservedReleaseState)
    fun resolvedDocId(): String =
        if (doctorId.isNotBlank()) compositeKey(doctorId, slotDate) else slotDate

    companion object {
        const val DEFAULT_MORNING_START = 570L // 09:30 AM
        const val DEFAULT_MORNING_END = 780L   // 01:00 PM
        const val DEFAULT_EVENING_START = 960L // 04:00 PM
        const val DEFAULT_EVENING_END = 1170L  // 07:30 PM
        const val DEFAULT_STANDARD_SEAT_LIMIT = 15L
        const val DEFAULT_RESERVED_SEAT_QUOTA = 3L
        const val MAX_SLOTS_PER_DAY = 96

        fun compositeKey(doctorId: String, dateKey: String): String =
            if (doctorId.isBlank()) dateKey else "${doctorId.trim()}__${dateKey.trim()}"
    }
}

data class DateAvailabilitySnapshot(
    val dateKey: String,
    val isClinicOpen: Boolean,
    val isLockedByWindow: Boolean,
    val opensAtReadable: String?,
    val hoursUntilOpen: Long,
    val standardLimit: Int,
    val reservedQuota: Int,
    val standardBookedCount: Int,
    val reservedBookedCount: Int,
    val standardAvailable: Int,
    val reservedAvailable: Int,
    val isReservedReleasedToPatients: Boolean
) {
    val isStandardFull: Boolean get() = standardAvailable <= 0
    val canPatientBookStandard: Boolean get() = isClinicOpen && !isLockedByWindow && standardAvailable > 0
    val canPatientBookReserved: Boolean get() = isClinicOpen && !isLockedByWindow && isStandardFull && isReservedReleasedToPatients && reservedAvailable > 0
}

@Keep
@IgnoreExtraProperties
data class BlockedSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotDate: String = "",
    val slotMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        fun docIdFor(slotDate: String, slotMinutes: Long): String = "${slotDate}_${slotMinutes}"
    }
}

data class TimeSlotOption(
    val minutesFromMidnight: Long,
    val label: String,
    val period: SlotPeriod
)

data class DayChipItem(
    val dateKey: String,
    val relativePrefixEn: String?,
    val relativePrefixMl: String?,
    val formattedShortDate: String,
    val dayOfWeekShort: String,
    val dayOfMonth: String,
    val monthShort: String,
    val todayFlag: Boolean
)

data class LastVisitQuickOption(
    val value: String,
    val labelEn: String,
    val labelMl: String
)

object ClinicTimeUtils {
    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val utcDateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    private val timeWithSecondsFormat = SimpleDateFormat("hh:mm:ss a", Locale.US)
    private val dateTimeLogFormat = SimpleDateFormat("MMM dd, hh:mm:ss a", Locale.US)
    private val displayDateFormat = SimpleDateFormat("EEE, dd MMM", Locale.US)
    private val utcFullReadableDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    private val dayOfWeekFormat = SimpleDateFormat("EEE", Locale.US)
    private val dayNumFormat = SimpleDateFormat("dd", Locale.US)
    private val monthShortFormat = SimpleDateFormat("MMM", Locale.US)

    val supportedSlotDurations: List<Long> = listOf(10L, 15L, 20L, 30L)

    val lastVisitQuickOptions: List<LastVisitQuickOption> = listOf(
        LastVisitQuickOption("1 Week Ago", "1 Week Ago", "1 ആഴ്ച മുൻപ്"),
        LastVisitQuickOption("2 Weeks Ago", "2 Weeks Ago", "2 ആഴ്ച മുൻപ്"),
        LastVisitQuickOption("1 Month Ago", "1 Month Ago", "1 മാസം മുൻപ്"),
        LastVisitQuickOption("Unknown", "Unknown", "അറിയില്ല")
    )

    fun todayDateKey(): String = synchronized(dateKeyFormat) {
        dateKeyFormat.format(Date())
    }

    fun tomorrowDateKey(): String = synchronized(dateKeyFormat) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1)
        dateKeyFormat.format(cal.time)
    }

    fun currentTimeWithSeconds(): String = synchronized(timeWithSecondsFormat) {
        timeWithSecondsFormat.format(Date())
    }

    fun formatTimestampForLog(timestamp: Timestamp?, fallbackLabel: String): String {
        val date = timestamp?.toDate() ?: return fallbackLabel
        return synchronized(dateTimeLogFormat) {
            dateTimeLogFormat.format(date)
        }
    }

    fun formatDateKeyReadable(dateKey: String): String {
        val parsed = synchronized(dateKeyFormat) {
            runCatching { dateKeyFormat.parse(dateKey) }.getOrNull()
        } ?: return dateKey
        return synchronized(displayDateFormat) {
            displayDateFormat.format(parsed)
        }
    }

    fun formatEpochMillisToReadableDate(millis: Long): String = synchronized(utcFullReadableDateFormat) {
        utcFullReadableDateFormat.format(Date(millis))
    }

    fun formatEpochMillisToDateKey(millis: Long): String = synchronized(utcDateKeyFormat) {
        utcDateKeyFormat.format(Date(millis))
    }

    fun buildDayChipItem(dateKey: String): DayChipItem {
        val today = todayDateKey()
        val tomorrow = tomorrowDateKey()
        val parsed = synchronized(dateKeyFormat) {
            runCatching { dateKeyFormat.parse(dateKey) }.getOrNull()
        } ?: Date()
        val formattedShort = synchronized(displayDateFormat) { displayDateFormat.format(parsed) }
        val dow = synchronized(dayOfWeekFormat) { dayOfWeekFormat.format(parsed) }
        val dom = synchronized(dayNumFormat) { dayNumFormat.format(parsed) }
        val mon = synchronized(monthShortFormat) { monthShortFormat.format(parsed) }
        return DayChipItem(
            dateKey = dateKey,
            relativePrefixEn = when (dateKey) {
                today -> "Today"
                tomorrow -> "Tomorrow"
                else -> null
            },
            relativePrefixMl = when (dateKey) {
                today -> "ഇന്ന്"
                tomorrow -> "നാളെ"
                else -> null
            },
            formattedShortDate = formattedShort,
            dayOfWeekShort = dow,
            dayOfMonth = dom,
            monthShort = mon,
            todayFlag = dateKey == today
        )
    }

    fun generateUpcomingDays(count: Int = 7): List<DayChipItem> {
        val calendar = Calendar.getInstance()
        val items = mutableListOf<DayChipItem>()
        for (i in 0 until count) {
            val key = synchronized(dateKeyFormat) { dateKeyFormat.format(calendar.time) }
            items.add(buildDayChipItem(key))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return items
    }

    fun buildManagedDateChips(
        schedules: Map<String, DaySchedule>,
        defaultUpcomingCount: Int = 7,
        doctorId: String? = null
    ): List<DayChipItem> {
        val today = todayDateKey()
        val keys = linkedSetOf<String>()
        generateUpcomingDays(defaultUpcomingCount).forEach { keys.add(it.dateKey) }
        schedules.values
            .filter { sched ->
                val matchesDoctor = doctorId == null || sched.doctorId == doctorId ||
                    (sched.doctorId.isBlank() && doctorId == DoctorProfile.ID_RAMEES)
                matchesDoctor && sched.slotDate >= today
            }
            .map { it.slotDate }
            .sorted()
            .forEach { keys.add(it) }
        return keys.sorted().map { buildDayChipItem(it) }
    }

    fun generateSlotsFromTimings(
        morningStartMinutes: Long,
        morningEndMinutes: Long,
        eveningStartMinutes: Long,
        eveningEndMinutes: Long,
        durationMinutes: Long
    ): List<ScheduledSlot> {
        val step = durationMinutes.coerceIn(10L, 60L)
        val result = mutableListOf<ScheduledSlot>()

        if (morningStartMinutes < morningEndMinutes) {
            var current = morningStartMinutes.coerceIn(0L, 1439L)
            val end = morningEndMinutes.coerceIn(0L, 1439L)
            while (current < end && result.size < DaySchedule.MAX_SLOTS_PER_DAY) {
                result.add(
                    ScheduledSlot(
                        slotId = "m_${current}_${result.size}",
                        label = formatMinutesLabel(current.toInt()),
                        minutes = current,
                        period = SlotPeriod.MORNING.name,
                        slotState = SlotBlockState.OPEN.wireValue,
                        breakNote = ""
                    )
                )
                current += step
            }
        }

        if (eveningStartMinutes < eveningEndMinutes) {
            var current = eveningStartMinutes.coerceIn(0L, 1439L)
            val end = eveningEndMinutes.coerceIn(0L, 1439L)
            while (current < end && result.size < DaySchedule.MAX_SLOTS_PER_DAY) {
                result.add(
                    ScheduledSlot(
                        slotId = "e_${current}_${result.size}",
                        label = formatMinutesLabel(current.toInt()),
                        minutes = current,
                        period = SlotPeriod.EVENING.name,
                        slotState = SlotBlockState.OPEN.wireValue,
                        breakNote = ""
                    )
                )
                current += step
            }
        }

        return result
    }

    fun defaultScheduleForDate(
        userId: String,
        dateKey: String,
        slotDurationMinutes: Long = ClinicConfig.DEFAULT_SLOT_DURATION_MINUTES,
        bookingWindowRule: BookingWindowRule = BookingWindowRule.ALWAYS_OPEN,
        standardSeatLimit: Long = DaySchedule.DEFAULT_STANDARD_SEAT_LIMIT,
        reservedSeatQuota: Long = DaySchedule.DEFAULT_RESERVED_SEAT_QUOTA
    ): DaySchedule {
        val safeDuration = slotDurationMinutes.coerceIn(10L, 60L)
        return DaySchedule(
            id = dateKey,
            userId = userId,
            slotDate = dateKey,
            openState = DateOpenState.OPEN.wireValue,
            customNote = null,
            morningStartMinutes = DaySchedule.DEFAULT_MORNING_START,
            morningEndMinutes = DaySchedule.DEFAULT_MORNING_END,
            eveningStartMinutes = DaySchedule.DEFAULT_EVENING_START,
            eveningEndMinutes = DaySchedule.DEFAULT_EVENING_END,
            slotDurationMinutes = safeDuration,
            bookingWindowRule = bookingWindowRule.wireValue,
            standardSeatLimit = standardSeatLimit.coerceIn(0L, 96L),
            reservedSeatQuota = reservedSeatQuota.coerceIn(0L, 50L),
            reservedReleaseState = ReservedReleaseState.LOCKED.wireValue,
            slots = generateSlotsFromTimings(
                morningStartMinutes = DaySchedule.DEFAULT_MORNING_START,
                morningEndMinutes = DaySchedule.DEFAULT_MORNING_END,
                eveningStartMinutes = DaySchedule.DEFAULT_EVENING_START,
                eveningEndMinutes = DaySchedule.DEFAULT_EVENING_END,
                durationMinutes = safeDuration
            )
        )
    }

    fun dateKeyOffsetFromToday(daysOffset: Int): String = synchronized(dateKeyFormat) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        dateKeyFormat.format(cal.time)
    }

    fun computeDateAvailability(
        schedule: DaySchedule,
        bookingsForDate: List<Booking>,
        nowMillis: Long = System.currentTimeMillis()
    ): DateAvailabilitySnapshot {
        val isOpen = schedule.openStateEnum() == DateOpenState.OPEN
        val rule = schedule.bookingWindowRuleEnum()

        var isLocked = false
        var opensAtReadable: String? = null
        var hoursUntilOpen = 0L

        if (rule != BookingWindowRule.ALWAYS_OPEN) {
            val parsedDate = synchronized(dateKeyFormat) {
                runCatching { dateKeyFormat.parse(schedule.slotDate) }.getOrNull()
            }
            if (parsedDate != null) {
                val startMins = when {
                    schedule.morningStartMinutes < schedule.morningEndMinutes -> schedule.morningStartMinutes
                    schedule.eveningStartMinutes < schedule.eveningEndMinutes -> schedule.eveningStartMinutes
                    else -> DaySchedule.DEFAULT_MORNING_START
                }.toInt()
                val cal = Calendar.getInstance().apply {
                    time = parsedDate
                    set(Calendar.HOUR_OF_DAY, startMins / 60)
                    set(Calendar.MINUTE, startMins % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val clinicStartMillis = cal.timeInMillis
                val opensAtMillis = clinicStartMillis - rule.hoursBefore * 3_600_000L
                if (nowMillis < opensAtMillis) {
                    isLocked = true
                    val remainingMs = opensAtMillis - nowMillis
                    hoursUntilOpen = kotlin.math.ceil(remainingMs / 3_600_000.0).toLong().coerceAtLeast(1L)
                    val openDateObj = Date(opensAtMillis)
                    val datePart = synchronized(displayDateFormat) { displayDateFormat.format(openDateObj) }
                    val openCal = Calendar.getInstance().apply { time = openDateObj }
                    val timePart = formatMinutesLabel(openCal.get(Calendar.HOUR_OF_DAY) * 60 + openCal.get(Calendar.MINUTE))
                    opensAtReadable = "$datePart • $timePart"
                }
            }
        }

        val activeBookings = bookingsForDate.filter { it.statusEnum() != BookingStatus.CANCELLED }
        val standardBooked = activeBookings.count { it.seatPoolEnum() == SeatPool.STANDARD }
        val reservedBooked = activeBookings.count { it.seatPoolEnum() == SeatPool.RESERVED }

        val stdLimit = schedule.standardSeatLimit.coerceIn(0L, 96L).toInt()
        val resQuota = schedule.reservedSeatQuota.coerceIn(0L, 50L).toInt()

        val stdAvailable = (stdLimit - standardBooked).coerceAtLeast(0)
        val resAvailable = (resQuota - reservedBooked).coerceAtLeast(0)

        return DateAvailabilitySnapshot(
            dateKey = schedule.slotDate,
            isClinicOpen = isOpen,
            isLockedByWindow = isLocked,
            opensAtReadable = opensAtReadable,
            hoursUntilOpen = hoursUntilOpen,
            standardLimit = stdLimit,
            reservedQuota = resQuota,
            standardBookedCount = standardBooked,
            reservedBookedCount = reservedBooked,
            standardAvailable = stdAvailable,
            reservedAvailable = resAvailable,
            isReservedReleasedToPatients = schedule.reservedReleaseStateEnum() == ReservedReleaseState.RELEASED
        )
    }

    fun resolveDaySchedule(
        dateKey: String,
        schedules: Map<String, DaySchedule>,
        clinicConfig: ClinicConfig,
        doctor: DoctorProfile? = null
    ): DaySchedule {
        if (doctor != null) {
            val compositeKey = DaySchedule.compositeKey(doctor.id, dateKey)
            val existing = schedules[compositeKey]
                ?: if (doctor.id == DoctorProfile.ID_RAMEES) schedules[dateKey] else null
            if (existing != null) return existing
            val safeDuration = clinicConfig.slotDurationMinutes.coerceIn(10L, 60L)
            return DaySchedule(
                id = compositeKey,
                userId = clinicConfig.userId,
                doctorId = doctor.id,
                slotDate = dateKey,
                openState = DateOpenState.OPEN.wireValue,
                morningStartMinutes = doctor.defaultMorningStart,
                morningEndMinutes = doctor.defaultMorningEnd,
                eveningStartMinutes = doctor.defaultEveningStart,
                eveningEndMinutes = doctor.defaultEveningEnd,
                slotDurationMinutes = safeDuration,
                bookingWindowRule = BookingWindowRule.ALWAYS_OPEN.wireValue,
                standardSeatLimit = DaySchedule.DEFAULT_STANDARD_SEAT_LIMIT,
                reservedSeatQuota = DaySchedule.DEFAULT_RESERVED_SEAT_QUOTA,
                reservedReleaseState = ReservedReleaseState.LOCKED.wireValue,
                slots = generateSlotsFromTimings(
                    morningStartMinutes = doctor.defaultMorningStart,
                    morningEndMinutes = doctor.defaultMorningEnd,
                    eveningStartMinutes = doctor.defaultEveningStart,
                    eveningEndMinutes = doctor.defaultEveningEnd,
                    durationMinutes = safeDuration
                )
            )
        }
        return schedules[dateKey] ?: defaultScheduleForDate(
            userId = clinicConfig.userId,
            dateKey = dateKey,
            slotDurationMinutes = clinicConfig.slotDurationMinutes
        )
    }

    fun generateMorningAndEveningSlots(
        slotDurationMinutes: Long = ClinicConfig.DEFAULT_SLOT_DURATION_MINUTES
    ): List<TimeSlotOption> {
        return generateSlotsFromTimings(
            morningStartMinutes = DaySchedule.DEFAULT_MORNING_START,
            morningEndMinutes = DaySchedule.DEFAULT_MORNING_END,
            eveningStartMinutes = DaySchedule.DEFAULT_EVENING_START,
            eveningEndMinutes = DaySchedule.DEFAULT_EVENING_END,
            durationMinutes = slotDurationMinutes
        ).map { TimeSlotOption(it.minutes, it.label, it.periodEnum()) }
    }

    fun nextTokenNumberForDate(existingBookingsForDate: List<Booking>): String {
        val nextNum = existingBookingsForDate.size + 1
        return String.format(Locale.US, "T-%02d", nextNum)
    }

    fun formatMinutesLabel(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    fun formatDurationSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val mins = safe / 60
        val secs = safe % 60
        return if (mins > 0) {
            String.format(Locale.US, "%02dm %02ds", mins, secs)
        } else {
            String.format(Locale.US, "%02ds", secs)
        }
    }

    fun formatStopwatch(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun buildWhatsAppShareText(booking: Booking, clinicConfig: ClinicConfig): String {
        val visit = booking.visitTypeEnum()
        return buildString {
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ ${clinicConfig.doctorName}")
            appendLine("🫀 ${clinicConfig.specialty}")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🎫 *Token:* ${booking.tokenNumber}")
            appendLine("👤 *Patient / പേര്:* ${booking.patientName}")
            if (!booking.patientAge.isNullOrBlank()) {
                appendLine("🎂 *Age / വയസ്സ്:* ${booking.patientAge}")
            }
            appendLine("📞 *Phone:* ${booking.patientPhone}")
            appendLine("📅 *Date / തീയതി:* ${formatDateKeyReadable(booking.slotDate)}")
            appendLine("⏰ *Time / സമയം:* ${booking.slotTimeLabel} (${booking.periodEnum().titleEn} / ${booking.periodEnum().titleMl})")
            appendLine("🩺 *Visit / സന്ദർശനം:* ${visit.titleEn} (${visit.titleMl})")
            if (visit == VisitType.REVIEW && !booking.lastVisitDate.isNullOrBlank()) {
                appendLine("🗓️ *Last Visit:* ${booking.lastVisitDate}")
            }
            appendLine("🕒 *Recorded at:* ${booking.recordedTimeLabel}")
            appendLine("━━━━━━━━━━━━━━━")
            append("Please show this token slip at the clinic desk.")
        }
    }

    fun formatWhatsAppPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            else -> digits
        }
    }

    fun buildDailyScheduleWhatsAppSummary(
        dateKey: String,
        bookingsForDate: List<Booking>,
        clinicConfig: ClinicConfig
    ): String {
        val sorted = bookingsForDate.sortedWith(
            compareBy<Booking> { it.slotMinutes }.thenBy { it.tokenNumber }
        )
        val activeCount = sorted.count { it.statusEnum() != BookingStatus.CANCELLED }
        val completedCount = sorted.count { it.statusEnum() == BookingStatus.COMPLETED }
        val cancelledCount = sorted.count { it.statusEnum() == BookingStatus.CANCELLED }

        return buildString {
            appendLine("🏥 *${clinicConfig.clinicName}* — Daily Schedule")
            appendLine("👨‍⚕️ ${clinicConfig.doctorName} (${clinicConfig.specialty})")
            appendLine("📅 *Date:* ${formatDateKeyReadable(dateKey)}")
            appendLine("📊 *Total Active:* $activeCount  |  *Done:* $completedCount  |  *Cancelled:* $cancelledCount")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            if (sorted.isEmpty()) {
                append("No appointments scheduled for this date.")
            } else {
                sorted.forEachIndexed { idx, b ->
                    val visit = b.visitTypeEnum()
                    val statusTag = when (b.statusEnum()) {
                        BookingStatus.CONFIRMED -> "Upcoming"
                        BookingStatus.CHECKED_IN -> "Checked In"
                        BookingStatus.COMPLETED -> "Completed ✓"
                        BookingStatus.CANCELLED -> "Cancelled ✕"
                    }
                    val agePart = if (!b.patientAge.isNullOrBlank()) " (${b.patientAge}y)" else ""
                    appendLine("${idx + 1}. *${b.slotTimeLabel}* [${b.tokenNumber}] — *${b.patientName}*$agePart")
                    appendLine("   📞 ${b.patientPhone} • ${b.channelEnum().displayLabel} • $statusTag")
                    if (visit == VisitType.REVIEW) {
                        val lastPart = if (!b.lastVisitDate.isNullOrBlank()) " | Last Visit: ${b.lastVisitDate}" else ""
                        appendLine("   🟣 Review Visit$lastPart")
                    } else {
                        appendLine("   🔵 Primary Consultation")
                    }
                }
            }
        }.trimEnd()
    }

    fun buildBookingInviteWhatsAppMessage(clinicConfig: ClinicConfig): String {
        val bookingLink = clinicConfig.googleFormUrl.trim().ifEmpty { clinicConfig.resolvedShareUrl() }
        return buildString {
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ *${clinicConfig.doctorName}*")
            appendLine("🫀 ${clinicConfig.specialty}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Book your appointment via Google Form / ഗൂഗിൾ ഫോം വഴി ബുക്ക് ചെയ്യാം:")
            appendLine("🔗 $bookingLink")
            appendLine()
            appendLine("🕒 *Clinic Hours:* ${clinicConfig.clinicHoursLabel}")
            appendLine("📞 *Call to Book / വിളിച്ചു ബുക്ക് ചെയ്യാൻ:* ${clinicConfig.clinicPhone}")
        }.trimEnd()
    }

    fun formatScheduleTimingsSummary(schedule: DaySchedule): String {
        val parts = mutableListOf<String>()
        if (schedule.morningStartMinutes < schedule.morningEndMinutes) {
            parts.add(
                "Morning ${formatMinutesLabel(schedule.morningStartMinutes.toInt())} – ${formatMinutesLabel(schedule.morningEndMinutes.toInt())}"
            )
        }
        if (schedule.eveningStartMinutes < schedule.eveningEndMinutes) {
            parts.add(
                "Evening ${formatMinutesLabel(schedule.eveningStartMinutes.toInt())} – ${formatMinutesLabel(schedule.eveningEndMinutes.toInt())}"
            )
        }
        return if (parts.isEmpty()) "Timings to be announced" else parts.joinToString(" • ")
    }

    fun buildPreFilledGoogleFormUrl(
        baseFormUrl: String,
        dateKey: String,
        clinicName: String
    ): String {
        val base = baseFormUrl.trim().ifEmpty { ClinicConfig.DEFAULT_GOOGLE_FORM_URL }
        val normalized = if (base.startsWith("http://") || base.startsWith("https://")) base else "https://$base"
        val separator = if (normalized.contains("?")) "&" else "?"
        val encodedClinic = java.net.URLEncoder.encode(clinicName.trim(), "UTF-8")
        return "${normalized}${separator}usp=pp_url&clinic_date=$dateKey&clinic=$encodedClinic"
    }

    fun buildPreFilledBookingLinkMessage(
        clinicConfig: ClinicConfig,
        dateKey: String,
        schedule: DaySchedule,
        availability: DateAvailabilitySnapshot
    ): String {
        val readableDate = formatDateKeyReadable(dateKey)
        val prefilledUrl = buildPreFilledGoogleFormUrl(clinicConfig.googleFormUrl, dateKey, clinicConfig.clinicName)
        val timings = formatScheduleTimingsSummary(schedule)
        val windowStatus = when {
            !availability.isClinicOpen -> "CLOSED / Holiday"
            availability.isLockedByWindow -> "Opens at ${availability.opensAtReadable.orEmpty()} (${schedule.bookingWindowRuleEnum().labelEn})"
            availability.isStandardFull -> "Standard Seats Full (${availability.reservedAvailable} Reserved remaining)"
            else -> "OPEN NOW"
        }
        return buildString {
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ *${clinicConfig.doctorName}* — ${clinicConfig.specialty}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📅 *Date / തീയതി:* $readableDate")
            appendLine("🕒 *Doctor Timings / സമയം:* $timings")
            appendLine("💺 *Seats:* ${availability.standardAvailable} Available (${availability.standardAvailable} ഒഴിവുണ്ട്) • ${availability.reservedAvailable} Reserved")
            appendLine("📌 *Status:* $windowStatus")
            if (!schedule.customNote.isNullOrBlank()) {
                appendLine("📝 *Note:* ${schedule.customNote}")
            }
            appendLine()
            appendLine("📝 *Book via Google Form / ഗൂഗിൾ ഫോം:*")
            appendLine(prefilledUrl)
            appendLine()
            append("📞 *Call Clinic to Book / വിളിച്ചു ബുക്ക് ചെയ്യാൻ:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildWhatsAppChannelTemplateBookingOpen(
        clinicConfig: ClinicConfig,
        dateKey: String,
        schedule: DaySchedule,
        availability: DateAvailabilitySnapshot
    ): String {
        val readableDate = formatDateKeyReadable(dateKey)
        val prefilledUrl = buildPreFilledGoogleFormUrl(clinicConfig.googleFormUrl, dateKey, clinicConfig.clinicName)
        val ruleText = schedule.bookingWindowRuleEnum().labelEn
        val timings = formatScheduleTimingsSummary(schedule)
        return buildString {
            appendLine("📢 *BOOKING OPEN / ബുക്കിംഗ് ആരംഭിച്ചു* ($ruleText)")
            appendLine("🏥 *${clinicConfig.clinicName}* — *${clinicConfig.doctorName}*")
            appendLine("📅 *Date / തീയതി:* $readableDate")
            appendLine("🕒 *Timings:* $timings")
            appendLine("💺 *Available / ഒഴിവുള്ള സീറ്റുകൾ:* ${availability.standardAvailable} Standard + ${availability.reservedAvailable} Reserved")
            if (availability.isLockedByWindow && availability.opensAtReadable != null) {
                appendLine("⏳ *Booking Unlocks At:* ${availability.opensAtReadable}")
            }
            appendLine()
            appendLine("🔗 *Book Now (Google Form):* $prefilledUrl")
            append("📞 *Phone Booking / ഫോൺ:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildWhatsAppChannelTemplateTimingChange(
        clinicConfig: ClinicConfig,
        dateKey: String,
        schedule: DaySchedule
    ): String {
        val readableDate = formatDateKeyReadable(dateKey)
        val timings = formatScheduleTimingsSummary(schedule)
        return buildString {
            appendLine("⏰ *TIMING UPDATE / സമയമാറ്റ അറിയിപ്പ്*")
            appendLine("🏥 *${clinicConfig.clinicName}* — *${clinicConfig.doctorName}*")
            appendLine("📅 *Date / തീയതി:* $readableDate")
            appendLine("🕒 *Updated OP Timings / പുതിയ സമയം:*")
            appendLine(timings)
            if (!schedule.customNote.isNullOrBlank()) {
                appendLine("📝 *Notice:* ${schedule.customNote}")
            }
            appendLine()
            appendLine("Please plan your arrival according to the updated slot time. / പുതുക്കിയ സമയമനുസരിച്ച് എത്താൻ അഭ്യർത്ഥിക്കുന്നു.")
            append("📞 *Clinic Desk:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildWhatsAppChannelTemplateSeatsFull(
        clinicConfig: ClinicConfig,
        fullDateKey: String,
        nextOpenDateKey: String?,
        nextOpenAvailability: DateAvailabilitySnapshot?
    ): String {
        val fullReadable = formatDateKeyReadable(fullDateKey)
        val nextReadable = nextOpenDateKey?.let { formatDateKeyReadable(it) } ?: "Next Clinic Day"
        val nextLink = if (nextOpenDateKey != null) {
            buildPreFilledGoogleFormUrl(clinicConfig.googleFormUrl, nextOpenDateKey, clinicConfig.clinicName)
        } else {
            clinicConfig.googleFormUrl
        }
        return buildString {
            appendLine("🚫 *SEATS FULL / സീറ്റുകൾ പൂർത്തിയായി* — $fullReadable")
            appendLine("🏥 *${clinicConfig.clinicName}* — *${clinicConfig.doctorName}*")
            appendLine("All standard appointments for $fullReadable are full. / $fullReadable-ലെ സാധാരണ ബുക്കിംഗ് അവസാനിച്ചു.")
            appendLine()
            appendLine("✅ *Next Available Date / അടുത്ത ലഭ്യമായ തീയതി:* $nextReadable")
            if (nextOpenAvailability != null) {
                appendLine("💺 *Open Seats:* ${nextOpenAvailability.standardAvailable} Available • ${nextOpenAvailability.reservedAvailable} Reserved")
            }
            appendLine("🔗 *Book for $nextReadable:* $nextLink")
            append("📞 *Urgent Cases / അടിയന്തര ആവശ്യങ്ങൾക്ക്:* ${clinicConfig.clinicPhone}")
        }
    }
}
