package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class IncomingSheetBooking(
    val externalRef: String,
    val doctorId: String? = null,
    val doctorName: String?,
    val patientName: String,
    val patientPhone: String,
    val patientAge: String?,
    val visitType: VisitType,
    val lastVisitDate: String?,
    val channel: BookingChannel,
    val seatPool: SeatPool,
    val slotDate: String,
    val slotTimeLabel: String,
    val slotMinutes: Long,
    val visitReason: String?
)

object GoogleSheetSyncClient {

    const val APPS_SCRIPT_TEMPLATE: String = """// Paste into Extensions -> Apps Script in Apex Health Care Google Form Responses Sheet
// Deploy as Web App (Execute as: Me, Who has access: Anyone)
function doGet() {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
  var rows = sheet.getDataRange().getValues();
  var out = [];
  for (var i = 1; i < rows.length; i++) {
    var r = rows[i];
    if (!r[1]) continue;
    out.push({
      ref: "GS-" + (i + 1),
      patientName: String(r[1] || ""),
      patientPhone: String(r[2] || ""),
      patientAge: String(r[3] || ""),
      visitType: String(r[4] || "PRIMARY").toUpperCase().indexOf("REVIEW") >= 0 ? "REVIEW" : "PRIMARY",
      lastVisitDate: String(r[5] || ""),
      slotDate: String(r[6] || ""),
      slotTimeLabel: String(r[7] || ""),
      source: String(r[8] || "GOOGLE_FORM"),
      doctorName: String(r[9] || "")
    });
  }
  return ContentService.createTextOutput(JSON.stringify({ bookings: out }))
    .setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
  var data = JSON.parse(e.postData.contents);
  sheet.appendRow([
    new Date(),
    data.patientName || "",
    data.patientPhone || "",
    data.patientAge || "",
    data.visitType || "PRIMARY",
    data.lastVisitDate || "",
    data.slotDate || "",
    data.slotTimeLabel || "",
    data.source || "PHONE_CALL",
    data.doctorName || "",
    data.tokenNumber || "",
    data.seatPool || "STANDARD"
  ]);
  return ContentService.createTextOutput(JSON.stringify({ ok: true }))
    .setMimeType(ContentService.MimeType.JSON);
}"""

    fun isValidWebAppUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        return trimmed.startsWith("https://") && trimmed.length > 16
    }

    suspend fun pushBookingToSheet(
        appsScriptUrl: String,
        booking: Booking
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val endpoint = appsScriptUrl.trim()
        if (!isValidWebAppUrl(endpoint)) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid https:// Google Apps Script Web App URL.")
            )
        }
        val payload = JSONObject().apply {
            put("id", booking.id)
            put("doctorId", booking.resolvedDoctorId())
            put("doctorName", booking.resolvedDoctorName())
            put("tokenNumber", booking.tokenNumber)
            put("patientName", booking.patientName)
            put("patientPhone", booking.patientPhone)
            put("patientAge", booking.patientAge.orEmpty())
            put("visitType", booking.visitType)
            put("lastVisitDate", booking.lastVisitDate.orEmpty())
            put("source", booking.bookingChannel)
            put("seatPool", booking.seatPoolEnum().wireValue)
            put("slotDate", booking.slotDate)
            put("slotTimeLabel", booking.slotTimeLabel)
            put("slotMinutes", booking.slotMinutes)
            put("recordedTimeLabel", booking.recordedTimeLabel)
            put("status", booking.status)
        }.toString()

        runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = true
                doOutput = true
                connectTimeout = 9000
                readTimeout = 9000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                conn.outputStream.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                val code = conn.responseCode
                // Google Apps Script often replies with 302 to a script.googleusercontent.com JSON response
                if (code !in 200..399) {
                    val err = conn.errorStream?.bufferedReader()?.use { it.readText() }?.take(120).orEmpty()
                    throw IllegalStateException("Google Sheet POST failed (HTTP $code): $err")
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun fetchBookingsFromSheet(
        appsScriptUrl: String
    ): Result<List<IncomingSheetBooking>> = withContext(Dispatchers.IO) {
        val endpoint = appsScriptUrl.trim()
        if (!isValidWebAppUrl(endpoint)) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid https:// Google Apps Script Web App URL.")
            )
        }
        runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 9000
                readTimeout = 9000
                setRequestProperty("Accept", "application/json")
            }
            val body = try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    val err = conn.errorStream?.bufferedReader()?.use { it.readText() }?.take(120).orEmpty()
                    throw IllegalStateException("Google Sheet GET failed (HTTP $code): $err")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            parseBookingsJson(body)
        }
    }

    private fun parseBookingsJson(rawBody: String): List<IncomingSheetBooking> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return emptyList()

        val jsonArray: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("bookings")
                    ?: root.optJSONArray("data")
                    ?: root.optJSONArray("rows")
                    ?: JSONArray()
            }
            else -> return emptyList()
        }

        val todayKey = ClinicTimeUtils.todayDateKey()
        val parsed = mutableListOf<IncomingSheetBooking>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: continue
            val name = obj.optString("patientName", obj.optString("name", "")).trim()
            val phone = obj.optString("patientPhone", obj.optString("phone", "")).trim()
            if (name.isEmpty() || phone.length < 3) continue

            val age = obj.optString("patientAge", obj.optString("age", "")).trim().ifEmpty { null }
            val rawVisit = obj.optString("visitType", "PRIMARY").trim().uppercase()
            val visitType = if (rawVisit.contains("REVIEW") || rawVisit.contains("FOLLOW")) {
                VisitType.REVIEW
            } else {
                VisitType.PRIMARY
            }
            val lastVisit = obj.optString("lastVisitDate", "").trim().ifEmpty { null }
            val rawSource = obj.optString("source", obj.optString("bookingChannel", "GOOGLE_FORM")).trim().uppercase()
            val channel = when {
                rawSource.contains("PHONE") || rawSource.contains("CALL") -> BookingChannel.PHONE_CALL
                rawSource.contains("WALK") -> BookingChannel.WALK_IN
                rawSource.contains("RESERV") -> BookingChannel.RESERVED_SEAT
                else -> BookingChannel.GOOGLE_FORM
            }
            val rawPool = obj.optString("seatPool", "STANDARD").trim().uppercase()
            val seatPool = if (rawPool.contains("RESERV") || channel == BookingChannel.RESERVED_SEAT) {
                SeatPool.RESERVED
            } else {
                SeatPool.STANDARD
            }

            val rawDate = obj.optString("slotDate", obj.optString("date", "")).trim()
            val slotDate = if (DATE_KEY_REGEX.matches(rawDate)) rawDate else todayKey
            val rawTimeLabel = obj.optString("slotTimeLabel", obj.optString("time", "")).trim()
            val parsedMins = parseTimeLabelToMinutes(rawTimeLabel) ?: 600L
            val slotTimeLabel = rawTimeLabel.ifEmpty { ClinicTimeUtils.formatMinutesLabel(parsedMins.toInt()) }
            val ref = obj.optString("ref", obj.optString("id", "GS-${slotDate}-${phone.takeLast(4)}-$i")).trim()
            val reason = obj.optString("visitReason", obj.optString("notes", "")).trim().ifEmpty { null }
            val docId = obj.optString("doctorId", "").trim().ifEmpty { null }
            val docName = obj.optString("doctorName", obj.optString("doctor", "")).trim().ifEmpty { null }

            parsed.add(
                IncomingSheetBooking(
                    externalRef = ref.take(120),
                    doctorId = docId?.take(80),
                    doctorName = docName?.take(100),
                    patientName = name.take(100),
                    patientPhone = phone.take(30),
                    patientAge = age?.take(10),
                    visitType = visitType,
                    lastVisitDate = if (visitType == VisitType.REVIEW) lastVisit?.take(60) else null,
                    channel = channel,
                    seatPool = seatPool,
                    slotDate = slotDate,
                    slotTimeLabel = slotTimeLabel.take(20),
                    slotMinutes = parsedMins.coerceIn(0L, 1439L),
                    visitReason = reason?.take(300)
                )
            )
        }
        return parsed
    }

    private fun parseTimeLabelToMinutes(label: String): Long? {
        val match = TIME_REGEX.find(label.trim().uppercase()) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val amPm = match.groupValues[3]
        if (minute !in 0..59) return null
        val hour24 = when {
            amPm == "AM" && rawHour == 12 -> 0
            amPm == "PM" && rawHour in 1..11 -> rawHour + 12
            rawHour in 0..23 -> rawHour
            else -> return null
        }
        return (hour24 * 60 + minute).toLong()
    }

    private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val TIME_REGEX = Regex("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)?$")
}
