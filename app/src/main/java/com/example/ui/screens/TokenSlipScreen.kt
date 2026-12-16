package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Booking
import com.example.data.ClinicConfig
import com.example.data.ClinicTimeUtils
import com.example.data.DoctorProfile
import com.example.data.SeatPool
import com.example.data.VisitType
import com.example.ui.theme.MalayalamLabelStyle
import com.example.ui.theme.MalayalamTitleStyle
import com.example.ui.theme.MonoTimingLarge
import com.example.ui.theme.MonoTimingMedium
import com.example.ui.theme.MonoTimingSmall

@Composable
fun TokenSlipScreen(
    booking: Booking,
    clinicConfig: ClinicConfig,
    doctor: DoctorProfile? = null,
    onSendWhatsApp: () -> Unit,
    onShareSlip: () -> Unit,
    onBookAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBookAnother()
    }

    val visitType = booking.visitTypeEnum()
    val period = booking.periodEnum()
    val displayDoctorName = doctor?.name ?: booking.resolvedDoctorName()
    val displayDoctorSubtitle = if (doctor != null) {
        "${doctor.qualification} • ${doctor.specialty}"
    } else {
        clinicConfig.specialty
    }
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Success Confirmation Banner
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(
                    text = "Booking Confirmed!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "ബുക്കിംഗ് വിജയകരമായി ഉറപ്പാക്കി",
                    style = MalayalamTitleStyle.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Digital Token / Slip Card (Screenshot-friendly ticket layout)
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("digital_token_slip_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Ticket Header Band
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = clinicConfig.clinicName.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Text(
                        text = displayDoctorName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = displayDoctorSubtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "TOKEN NUMBER / ടോക്കൺ",
                                style = MalayalamLabelStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = booking.tokenNumber,
                                style = MonoTimingLarge.copy(fontSize = 36.sp, lineHeight = 42.sp),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.testTag("token_number_value")
                            )
                        }
                    }
                }

                // Perforated Ticket Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(2.dp).padding(horizontal = 16.dp)) {
                        drawLine(
                            color = dividerColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    }
                }

                // Slip Details Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SlipDetailRow(
                        labelEn = "Doctor",
                        labelMl = "ഡോക്ടർ",
                        value = displayDoctorName,
                        isMono = false
                    )
                    SlipDetailRow(
                        labelEn = "Date",
                        labelMl = "തീയതി",
                        value = ClinicTimeUtils.formatDateKeyReadable(booking.slotDate),
                        isMono = false
                    )
                    SlipDetailRow(
                        labelEn = "Time",
                        labelMl = "സമയം",
                        value = if (booking.seatPoolEnum() == SeatPool.RESERVED) {
                            "${booking.slotTimeLabel} (${period.titleEn}) • Reserved"
                        } else {
                            "${booking.slotTimeLabel} (${period.titleEn} / ${period.titleMl})"
                        },
                        isMono = true
                    )
                    SlipDetailRow(
                        labelEn = "Visit Type",
                        labelMl = "സന്ദർശന രീതി",
                        value = "${visitType.titleEn}\n${visitType.titleMl}",
                        isMono = false
                    )
                    if (visitType == VisitType.REVIEW && !booking.lastVisitDate.isNullOrBlank()) {
                        SlipDetailRow(
                            labelEn = "Last Visit Date",
                            labelMl = "അവസാന സന്ദർശനം",
                            value = booking.lastVisitDate,
                            isMono = false
                        )
                    }
                    SlipDetailRow(
                        labelEn = "Patient",
                        labelMl = "പേര്",
                        value = if (!booking.patientAge.isNullOrBlank()) {
                            "${booking.patientName} (${booking.patientAge} yrs)"
                        } else {
                            booking.patientName
                        },
                        isMono = false
                    )
                    SlipDetailRow(
                        labelEn = "Phone",
                        labelMl = "ഫോൺ",
                        value = booking.patientPhone,
                        isMono = true
                    )
                    SlipDetailRow(
                        labelEn = "Recorded Timing",
                        labelMl = "രേഖപ്പെടുത്തിയ സമയം",
                        value = booking.recordedTimeLabel,
                        isMono = true
                    )
                }

                // Screenshot / Download Slip Footer Strip
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Screenshot,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Take a screenshot or share this slip • സ്ക്രീൻഷോട്ട് എടുത്ത് സൂക്ഷിക്കുക",
                            style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // One-tap WhatsApp Button
        Button(
            onClick = onSendWhatsApp,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            ),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .testTag("send_whatsapp_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Share Confirmation on WhatsApp",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = stringResource(R.string.action_send_whatsapp_ml),
                    style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.94f)
                )
            }
        }

        // Download / Share Slip & Book Another buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onShareSlip,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("download_share_slip_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_download_screenshot_slip))
            }

            OutlinedButton(
                onClick = onBookAnother,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("book_another_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("New Booking")
            }
        }
    }
}

@Composable
private fun SlipDetailRow(
    labelEn: String,
    labelMl: String,
    value: String,
    isMono: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(0.45f)) {
            Text(
                text = labelEn,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = labelMl,
                style = MalayalamLabelStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = if (isMono) MonoTimingMedium else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f)
        )
    }
}
