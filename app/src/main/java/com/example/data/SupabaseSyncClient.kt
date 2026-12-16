package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SupabaseSyncClient {

    const val SQL_SETUP_SNIPPET: String = """-- Run this SQL in your Supabase SQL Editor
-- Creates clinic_dates and appointments tables with real-time sync

create table if not exists public.clinic_dates (
  slot_date text primary key,
  open_state text not null default 'OPEN',
  custom_note text default '',
  morning_start_minutes integer not null default 570,
  morning_end_minutes integer not null default 780,
  evening_start_minutes integer not null default 960,
  evening_end_minutes integer not null default 1170,
  slot_duration_minutes integer not null default 15,
  slots jsonb not null default '[]'::jsonb,
  updated_at timestamptz not null default now()
);

create table if not exists public.appointments (
  id text primary key,
  token_number text not null,
  patient_name text not null,
  patient_phone text not null,
  patient_age text default '',
  visit_type text not null default 'PRIMARY',
  last_visit_date text default '',
  booking_channel text not null default 'APP_DIRECT',
  slot_date text not null references public.clinic_dates(slot_date) on delete cascade,
  slot_time_label text not null,
  slot_minutes integer not null,
  recorded_time_label text not null,
  call_duration_seconds integer not null default 0,
  status text not null default 'CONFIRMED',
  updated_at timestamptz not null default now()
);

-- Enable Row Level Security (customize policies for production)
alter table public.clinic_dates enable row level security;
alter table public.appointments enable row level security;

create policy "Allow clinic sync clinic_dates"
  on public.clinic_dates for all using (true) with check (true);

create policy "Allow clinic sync appointments"
  on public.appointments for all using (true) with check (true);

-- Enable Realtime across patient phones & clinic computer
alter publication supabase_realtime add table public.clinic_dates;
alter publication supabase_realtime add table public.appointments;"""

    fun isConfigured(supabaseUrl: String?, anonKey: String?): Boolean {
        val url = supabaseUrl?.trim().orEmpty()
        val key = anonKey?.trim().orEmpty()
        return url.startsWith("https://") && url.length > 12 && key.length >= 16
    }

    private fun normalizedBaseUrl(rawUrl: String): String = rawUrl.trim().trimEnd('/')

    suspend fun testConnection(supabaseUrl: String, anonKey: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured(supabaseUrl, anonKey)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid https:// Supabase URL and Anon Key.")
                )
            }
            val endpoint = "${normalizedBaseUrl(supabaseUrl)}/rest/v1/clinic_dates?select=slot_date&limit=1"
            runCatching {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                    setRequestProperty("apikey", anonKey.trim())
                    setRequestProperty("Authorization", "Bearer ${anonKey.trim()}")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    if (code in 200..299) {
                        "Connected to Supabase! clinic_dates & appointments ready for sync."
                    } else {
                        val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }?.take(120).orEmpty()
                        throw IllegalStateException("Supabase returned HTTP $code. Run the SQL snippet first. $errBody")
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun syncAllToSupabase(
        supabaseUrl: String,
        anonKey: String,
        schedules: List<DaySchedule>,
        bookings: List<Booking>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured(supabaseUrl, anonKey)) {
            return@withContext Result.failure(
                IllegalArgumentException("Supabase URL and Anon Key are not configured.")
            )
        }
        val base = normalizedBaseUrl(supabaseUrl)
        val key = anonKey.trim()

        runCatching {
            // Ensure every booking's date exists in clinic_dates before upserting appointments
            val schedulesByDate = schedules.associateBy { it.slotDate }.toMutableMap()
            bookings.forEach { booking ->
                if (booking.slotDate.isNotBlank() && !schedulesByDate.containsKey(booking.slotDate)) {
                    schedulesByDate[booking.slotDate] = ClinicTimeUtils.defaultScheduleForDate(
                        userId = booking.userId,
                        dateKey = booking.slotDate
                    )
                }
            }

            if (schedulesByDate.isNotEmpty()) {
                val datesPayload = JSONArray()
                schedulesByDate.values.forEach { s -> datesPayload.put(scheduleToJson(s)) }
                postUpsert("$base/rest/v1/clinic_dates?on_conflict=slot_date", key, datesPayload.toString())
            }

            if (bookings.isNotEmpty()) {
                val bookingsPayload = JSONArray()
                bookings.forEach { b -> bookingsPayload.put(bookingToJson(b)) }
                postUpsert("$base/rest/v1/appointments?on_conflict=id", key, bookingsPayload.toString())
            }

            "Synced ${schedulesByDate.size} clinic dates & ${bookings.size} appointments to Supabase."
        }
    }

    suspend fun pushDayScheduleBestEffort(config: ClinicConfig, schedule: DaySchedule) {
        if (!isConfigured(config.supabaseUrl, config.supabaseAnonKey)) return
        withContext(Dispatchers.IO) {
            runCatching {
                val base = normalizedBaseUrl(config.supabaseUrl)
                val arr = JSONArray().put(scheduleToJson(schedule))
                postUpsert("$base/rest/v1/clinic_dates?on_conflict=slot_date", config.supabaseAnonKey.trim(), arr.toString())
            }
        }
    }

    suspend fun pushBookingBestEffort(config: ClinicConfig, booking: Booking) {
        if (!isConfigured(config.supabaseUrl, config.supabaseAnonKey)) return
        withContext(Dispatchers.IO) {
            runCatching {
                val base = normalizedBaseUrl(config.supabaseUrl)
                val arr = JSONArray().put(bookingToJson(booking))
                postUpsert("$base/rest/v1/appointments?on_conflict=id", config.supabaseAnonKey.trim(), arr.toString())
            }
        }
    }

    private fun postUpsert(endpoint: String, anonKey: String, jsonBody: String) {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $anonKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
        }
        try {
            conn.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }?.take(140).orEmpty()
                throw IllegalStateException("Supabase sync failed (HTTP $code): $err")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun scheduleToJson(schedule: DaySchedule): JSONObject {
        val slotsArray = JSONArray()
        schedule.slots.forEach { slot ->
            slotsArray.put(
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
        return JSONObject().apply {
            put("slot_date", schedule.slotDate)
            put("open_state", schedule.openState)
            put("custom_note", schedule.customNote.orEmpty())
            put("morning_start_minutes", schedule.morningStartMinutes)
            put("morning_end_minutes", schedule.morningEndMinutes)
            put("evening_start_minutes", schedule.eveningStartMinutes)
            put("evening_end_minutes", schedule.eveningEndMinutes)
            put("slot_duration_minutes", schedule.slotDurationMinutes)
            put("slots", slotsArray)
        }
    }

    private fun bookingToJson(booking: Booking): JSONObject = JSONObject().apply {
        put("id", booking.id.ifBlank { "${booking.slotDate}_${booking.slotMinutes}_${booking.tokenNumber}" })
        put("token_number", booking.tokenNumber)
        put("patient_name", booking.patientName)
        put("patient_phone", booking.patientPhone)
        put("patient_age", booking.patientAge.orEmpty())
        put("visit_type", booking.visitType)
        put("last_visit_date", booking.lastVisitDate.orEmpty())
        put("booking_channel", booking.bookingChannel)
        put("slot_date", booking.slotDate)
        put("slot_time_label", booking.slotTimeLabel)
        put("slot_minutes", booking.slotMinutes)
        put("recorded_time_label", booking.recordedTimeLabel)
        put("call_duration_seconds", booking.callDurationSeconds)
        put("status", booking.status)
    }
}

class LocalClinicFallbackStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDevicePinRemembered(): Boolean = prefs.getBoolean(KEY_REMEMBER_DEVICE_PIN, false)

    fun setDevicePinRemembered(remember: Boolean) {
        prefs.edit().putBoolean(KEY_REMEMBER_DEVICE_PIN, remember).apply()
    }

    fun saveLinksSnapshot(config: ClinicConfig) {
        prefs.edit()
            .putString(KEY_CLINIC_PHONE, config.clinicPhone)
            .putString(KEY_GOOGLE_FORM_URL, config.googleFormUrl)
            .putString(KEY_BOOKING_SHARE_URL, config.bookingShareUrl)
            .putString(KEY_WHATSAPP_CHANNEL_URL, config.whatsappChannelUrl)
            .putString(KEY_APPS_SCRIPT_URL, config.appsScriptUrl)
            .putBoolean(KEY_AUTO_SYNC_ENABLED, config.autoSyncEnabled)
            .putString(KEY_SUPABASE_URL, config.supabaseUrl)
            .putString(KEY_SUPABASE_ANON_KEY, config.supabaseAnonKey)
            .apply()
    }

    fun applyFallback(base: ClinicConfig): ClinicConfig {
        val phone = prefs.getString(KEY_CLINIC_PHONE, null)
        val form = prefs.getString(KEY_GOOGLE_FORM_URL, null)
        val share = prefs.getString(KEY_BOOKING_SHARE_URL, null)
        val waChannel = prefs.getString(KEY_WHATSAPP_CHANNEL_URL, null)
        val appsScript = prefs.getString(KEY_APPS_SCRIPT_URL, null)
        val autoSync = prefs.getBoolean(KEY_AUTO_SYNC_ENABLED, false)
        val supaUrl = prefs.getString(KEY_SUPABASE_URL, null)
        val supaKey = prefs.getString(KEY_SUPABASE_ANON_KEY, null)
        return base.copy(
            clinicPhone = if (base.clinicPhone == ClinicConfig.DEFAULT_CLINIC_PHONE && !phone.isNullOrBlank()) phone else base.clinicPhone,
            googleFormUrl = if (base.googleFormUrl == ClinicConfig.DEFAULT_GOOGLE_FORM_URL && !form.isNullOrBlank()) form else base.googleFormUrl,
            bookingShareUrl = if (base.bookingShareUrl.isBlank() && !share.isNullOrBlank()) share else base.bookingShareUrl,
            whatsappChannelUrl = if (base.whatsappChannelUrl.isBlank() && !waChannel.isNullOrBlank()) waChannel else base.whatsappChannelUrl,
            appsScriptUrl = if (base.appsScriptUrl.isBlank() && !appsScript.isNullOrBlank()) appsScript else base.appsScriptUrl,
            autoSyncEnabled = base.autoSyncEnabled || autoSync,
            supabaseUrl = if (base.supabaseUrl.isBlank() && !supaUrl.isNullOrBlank()) supaUrl else base.supabaseUrl,
            supabaseAnonKey = if (base.supabaseAnonKey.isBlank() && !supaKey.isNullOrBlank()) supaKey else base.supabaseAnonKey
        )
    }

    private companion object {
        const val PREFS_NAME = "rameez_clinic_offline_fallback"
        const val KEY_REMEMBER_DEVICE_PIN = "remember_device_pin"
        const val KEY_CLINIC_PHONE = "clinic_phone"
        const val KEY_GOOGLE_FORM_URL = "google_form_url"
        const val KEY_BOOKING_SHARE_URL = "booking_share_url"
        const val KEY_WHATSAPP_CHANNEL_URL = "whatsapp_channel_url"
        const val KEY_APPS_SCRIPT_URL = "apps_script_url"
        const val KEY_AUTO_SYNC_ENABLED = "auto_sync_enabled"
        const val KEY_SUPABASE_URL = "supabase_url"
        const val KEY_SUPABASE_ANON_KEY = "supabase_anon_key"
    }
}
