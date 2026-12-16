package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.net.URLEncoder

@Keep
@IgnoreExtraProperties
data class DoctorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val qualification: String = "",
    val specialty: String = "",
    val departmentTitle: String = "",
    val defaultMorningStart: Long = 540L,
    val defaultMorningEnd: Long = 780L,
    val defaultEveningStart: Long = 960L,
    val defaultEveningEnd: Long = 1200L,
    val googleFormUrl: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedFormUrl(masterFormUrl: String): String =
        googleFormUrl.trim().ifEmpty { masterFormUrl.trim().ifEmpty { ClinicConfig.DEFAULT_GOOGLE_FORM_URL } }

    fun formattedDefaultHours(): String {
        val parts = mutableListOf<String>()
        if (defaultMorningStart < defaultMorningEnd) {
            parts.add(
                "${ClinicTimeUtils.formatMinutesLabel(defaultMorningStart.toInt())} – ${ClinicTimeUtils.formatMinutesLabel(defaultMorningEnd.toInt())}"
            )
        }
        if (defaultEveningStart < defaultEveningEnd) {
            parts.add(
                "${ClinicTimeUtils.formatMinutesLabel(defaultEveningStart.toInt())} – ${ClinicTimeUtils.formatMinutesLabel(defaultEveningEnd.toInt())}"
            )
        }
        return if (parts.isEmpty()) "By appointment" else parts.joinToString(" • ")
    }

    companion object {
        const val ID_RASIM = "doc_rasim"
        const val ID_RAMEES = "doc_ramees"
        const val ID_AMJITHA = "doc_amjitha"
        const val ID_NAJUMA = "doc_najuma"
        const val DEFAULT_PRIMARY_DOCTOR_ID = ID_RASIM

        fun defaultDoctors(userId: String = ""): List<DoctorProfile> = listOf(
            DoctorProfile(
                id = ID_RASIM,
                userId = userId,
                name = "Dr. Muhammed Rasim S",
                qualification = "MBBS, Chief Medical Officer",
                specialty = "General & Emergency OP",
                departmentTitle = "Chief Medical Officer Consultation",
                defaultMorningStart = 540L,  // 09:00 AM
                defaultMorningEnd = 780L,    // 01:00 PM
                defaultEveningStart = 960L,  // 04:00 PM
                defaultEveningEnd = 1200L,   // 08:00 PM
                active = true,
                sortOrder = 0L
            ),
            DoctorProfile(
                id = ID_RAMEES,
                userId = userId,
                name = "Dr. Muhammed Ramees",
                qualification = "Cardiologist",
                specialty = "Cardiology Specialist OP",
                departmentTitle = "Cardiology & Heart Care",
                defaultMorningStart = 570L,  // 09:30 AM
                defaultMorningEnd = 780L,    // 01:00 PM
                defaultEveningStart = 960L,  // 04:00 PM
                defaultEveningEnd = 1170L,   // 07:30 PM
                active = true,
                sortOrder = 1L
            ),
            DoctorProfile(
                id = ID_AMJITHA,
                userId = userId,
                name = "Dr. Amjitha PT",
                qualification = "MBBS, MD — General Medicine",
                specialty = "General Medicine & Family Clinic OP",
                departmentTitle = "General Medicine & Family Clinic",
                defaultMorningStart = 540L,  // 09:00 AM
                defaultMorningEnd = 780L,    // 01:00 PM
                defaultEveningStart = 990L,  // 04:30 PM
                defaultEveningEnd = 1200L,   // 08:00 PM
                active = true,
                sortOrder = 2L
            ),
            DoctorProfile(
                id = ID_NAJUMA,
                userId = userId,
                name = "Dr. Najuma A",
                qualification = "MBBS, MD — Ophthalmologist",
                specialty = "Ophthalmology & Eye Care OP",
                departmentTitle = "Ophthalmology & Eye Care",
                defaultMorningStart = 570L,  // 09:30 AM
                defaultMorningEnd = 780L,    // 01:00 PM
                defaultEveningStart = 960L,  // 04:00 PM
                defaultEveningEnd = 1140L,   // 07:00 PM
                active = true,
                sortOrder = 3L
            )
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ClinicService(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val timingsLabel: String = "",
    val notes: String = "",
    val available: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        fun defaultServices(userId: String = ""): List<ClinicService> = listOf(
            ClinicService(
                id = "svc_ecg_echo",
                userId = userId,
                title = "ECG & Echocardiogram (Echo)",
                category = "Cardiology Diagnostics",
                timingsLabel = "08:30 AM – 01:30 PM • 04:00 PM – 08:00 PM",
                notes = "No fasting required. Bring previous ECG or Echo reports if available.",
                available = true,
                sortOrder = 0L
            ),
            ClinicService(
                id = "svc_vision",
                userId = userId,
                title = "Ophthalmology Vision Testing & Refraction",
                category = "Eye Care Diagnostics",
                timingsLabel = "09:00 AM – 01:00 PM • 04:00 PM – 07:00 PM",
                notes = "Bring existing spectacles or lens prescription for accurate refraction.",
                available = true,
                sortOrder = 1L
            ),
            ClinicService(
                id = "svc_lab",
                userId = userId,
                title = "Clinical Laboratory & Blood Sample Collection",
                category = "Diagnostics & Pathology",
                timingsLabel = "07:30 AM – 01:30 PM (Fasting) • 04:00 PM – 07:30 PM",
                notes = "10–12 hrs fasting advised for FBS & Lipid Profile. Same-day digital reports.",
                available = true,
                sortOrder = 2L
            ),
            ClinicService(
                id = "svc_pharmacy",
                userId = userId,
                title = "Apex Pharmacy, Nebulization & Dressing Room",
                category = "Pharmacy & Treatment",
                timingsLabel = "08:30 AM – 08:30 PM (Continuous)",
                notes = "Prescription medicines, nebulization therapy, injections & sterile wound dressing.",
                available = true,
                sortOrder = 3L
            )
        )
    }
}

object ApexWhatsAppTemplates {

    fun buildDoctorPreFilledGoogleFormUrl(
        doctor: DoctorProfile,
        masterFormUrl: String,
        dateKey: String,
        clinicName: String
    ): String {
        val base = doctor.resolvedFormUrl(masterFormUrl)
        val normalized = if (base.startsWith("http://") || base.startsWith("https://")) base else "https://$base"
        val separator = if (normalized.contains("?")) "&" else "?"
        val encodedDoc = URLEncoder.encode(doctor.name.trim(), "UTF-8")
        val encodedClinic = URLEncoder.encode(clinicName.trim(), "UTF-8")
        return "${normalized}${separator}usp=pp_url&doctor=$encodedDoc&clinic_date=$dateKey&clinic=$encodedClinic"
    }

    fun buildDoctorBookingNoticeMessage(
        clinicConfig: ClinicConfig,
        doctor: DoctorProfile,
        dateKey: String,
        schedule: DaySchedule,
        availability: DateAvailabilitySnapshot
    ): String {
        val readableDate = ClinicTimeUtils.formatDateKeyReadable(dateKey)
        val prefilledUrl = buildDoctorPreFilledGoogleFormUrl(
            doctor = doctor,
            masterFormUrl = clinicConfig.googleFormUrl,
            dateKey = dateKey,
            clinicName = clinicConfig.clinicName
        )
        val timings = ClinicTimeUtils.formatScheduleTimingsSummary(schedule)
        val statusText = when {
            !availability.isClinicOpen -> "DOCTOR LEAVE / CLOSED"
            availability.isLockedByWindow -> "Opens at ${availability.opensAtReadable.orEmpty()} (${schedule.bookingWindowRuleEnum().labelEn})"
            availability.isStandardFull -> "Standard Seats Full (${availability.reservedAvailable} Reserved remaining)"
            else -> "OPEN NOW"
        }
        return buildString {
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ *${doctor.name}*")
            appendLine("🎓 ${doctor.qualification} • ${doctor.specialty}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📅 *Date / തീയതി:* $readableDate")
            appendLine("🕒 *OP Timings / സമയം:* $timings")
            appendLine("💺 *Seats:* ${availability.standardAvailable} Available (${availability.standardAvailable} ഒഴിവുണ്ട്) • ${availability.reservedAvailable} Reserved")
            appendLine("📌 *Status:* $statusText")
            if (!schedule.customNote.isNullOrBlank()) {
                appendLine("📝 *Note:* ${schedule.customNote}")
            }
            appendLine("🌐 *Direct App Booking / ഓൺലൈൻ ബുക്കിംഗ്:*")
            appendLine(clinicConfig.resolvedShareUrl())
            appendLine("📝 *Book via Google Form / ഗൂഗിൾ ഫോം:*")
            appendLine(prefilledUrl)
            appendLine()
            append("📞 *Call to Book / വിളിച്ചു ബുക്ക് ചെയ്യാൻ:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildBookingOpenTemplate(
        clinicConfig: ClinicConfig,
        doctor: DoctorProfile,
        dateKey: String,
        schedule: DaySchedule,
        availability: DateAvailabilitySnapshot
    ): String {
        val readableDate = ClinicTimeUtils.formatDateKeyReadable(dateKey)
        val prefilledUrl = buildDoctorPreFilledGoogleFormUrl(doctor, clinicConfig.googleFormUrl, dateKey, clinicConfig.clinicName)
        val timings = ClinicTimeUtils.formatScheduleTimingsSummary(schedule)
        val ruleLabel = schedule.bookingWindowRuleEnum().labelEn
        return buildString {
            appendLine("📢 *BOOKING OPEN / ബുക്കിംഗ് ആരംഭിച്ചു* ($ruleLabel)")
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ *${doctor.name}* (${doctor.qualification})")
            appendLine("🩺 ${doctor.specialty}")
            appendLine("📅 *Date / തീയതി:* $readableDate")
            appendLine("🕒 *OP Timings:* $timings")
            appendLine("💺 *Available / ഒഴിവുകൾ:* ${availability.standardAvailable} Standard + ${availability.reservedAvailable} Reserved")
            if (availability.isLockedByWindow && availability.opensAtReadable != null) {
                appendLine("⏳ *Unlocks At:* ${availability.opensAtReadable}")
            }
            appendLine()
            appendLine("🌐 *Direct Booking Portal:* ${clinicConfig.resolvedShareUrl()}")
            appendLine("🔗 *Google Form:* $prefilledUrl")
            append("📞 *Phone Booking / ഫോൺ:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildUrgentTimingChangeTemplate(
        clinicConfig: ClinicConfig,
        doctor: DoctorProfile,
        dateKey: String,
        schedule: DaySchedule
    ): String {
        val readableDate = ClinicTimeUtils.formatDateKeyReadable(dateKey)
        val timings = ClinicTimeUtils.formatScheduleTimingsSummary(schedule)
        return buildString {
            appendLine("⏰ *URGENT TIMING ALERT / സമയമാറ്റ അറിയിപ്പ്*")
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ *${doctor.name}* — ${doctor.specialty}")
            appendLine("📅 *Date / തീയതി:* $readableDate")
            appendLine("🕒 *Updated OP Timings / പുതിയ സമയം:*")
            appendLine(timings)
            if (!schedule.customNote.isNullOrBlank()) {
                appendLine("📝 *Notice:* ${schedule.customNote}")
            }
            appendLine()
            appendLine("Please arrive according to the revised slot timing. / പുതുക്കിയ സമയമനുസരിച്ച് എത്താൻ അഭ്യർത്ഥിക്കുന്നു.")
            append("📞 *Reception Desk:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildSeatsFullNextDateTemplate(
        clinicConfig: ClinicConfig,
        doctor: DoctorProfile,
        fullDateKey: String,
        nextOpenDateKey: String?,
        nextOpenAvailability: DateAvailabilitySnapshot?
    ): String {
        val fullReadable = ClinicTimeUtils.formatDateKeyReadable(fullDateKey)
        val nextReadable = nextOpenDateKey?.let { ClinicTimeUtils.formatDateKeyReadable(it) } ?: "Next OP Day"
        val nextLink = if (nextOpenDateKey != null) {
            buildDoctorPreFilledGoogleFormUrl(doctor, clinicConfig.googleFormUrl, nextOpenDateKey, clinicConfig.clinicName)
        } else {
            doctor.resolvedFormUrl(clinicConfig.googleFormUrl)
        }
        return buildString {
            appendLine("🚫 *TODAY'S SEATS FULL / സീറ്റുകൾ പൂർത്തിയായി* — $fullReadable")
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("👨‍⚕️ *${doctor.name}* (${doctor.specialty})")
            appendLine("Standard slots for $fullReadable are full. / $fullReadable-ലെ സാധാരണ ബുക്കിംഗ് അവസാനിച്ചു.")
            appendLine()
            appendLine("✅ *Next Available Date / അടുത്ത ലഭ്യമായ തീയതി:* $nextReadable")
            if (nextOpenAvailability != null) {
                appendLine("💺 *Seats:* ${nextOpenAvailability.standardAvailable} Available • ${nextOpenAvailability.reservedAvailable} Reserved")
            }
            appendLine("🔗 *Book for $nextReadable:* $nextLink")
            append("📞 *Urgent Cases / അടിയന്തര ആവശ്യങ്ങൾക്ക്:* ${clinicConfig.clinicPhone}")
        }
    }

    fun buildAllDoctorsAndServicesMessage(
        clinicConfig: ClinicConfig,
        doctors: List<DoctorProfile>,
        services: List<ClinicService>
    ): String {
        val activeDocs = doctors.filter { it.active }
        val activeServices = services.filter { it.available }
        return buildString {
            appendLine("🏥 *${clinicConfig.clinicName}*")
            appendLine("📋 *Doctors & Clinical Services Timings / ഡോക്ടർമാരും സേവന സമയങ്ങളും*")
            appendLine("🕒 *Clinic Hours:* Morning ${clinicConfig.morningHours} • Evening ${clinicConfig.eveningHours}")
            appendLine("📌 *Current Status:* ${clinicConfig.statusEnum().labelEn}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("👨‍⚕️ *MEDICAL TEAM / ഡോക്ടർമാർ:*")
            activeDocs.forEachIndexed { idx, doc ->
                appendLine("${idx + 1}. *${doc.name}*")
                appendLine("   ${doc.qualification} | ${doc.specialty}")
                appendLine("   🕒 ${doc.formattedDefaultHours()}")
            }
            if (activeServices.isNotEmpty()) {
                appendLine()
                appendLine("🔬 *DIAGNOSTICS & CLINICAL SERVICES:*")
                activeServices.forEach { svc ->
                    appendLine("• *${svc.title}*")
                    appendLine("  🕒 ${svc.timingsLabel}")
                    if (svc.notes.isNotBlank()) {
                        appendLine("  ℹ️ ${svc.notes}")
                    }
                }
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📝 *Book via Google Form / ഗൂഗിൾ ഫോം:* ${clinicConfig.googleFormUrl}")
            append("📞 *Call Reception / വിളിച്ചു ബുക്ക് ചെയ്യാൻ:* ${clinicConfig.clinicPhone}")
        }
    }
}
