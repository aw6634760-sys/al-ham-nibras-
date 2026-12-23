package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GradedQuestionJson
import com.example.data.db.StudentResultEntity
import com.example.data.formatMarks
import com.example.data.isUrduText
import com.example.export.ResultExporter
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberText
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NotoNaskhUrdu
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.SurfaceSubtle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudentResultCard(
    result: StudentResultEntity,
    onCopiedFeedback: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val questions = remember(result.questionsJson) { GradedQuestionJson.decode(result.questionsJson) }
    val dateStr = remember(result.createdAtMillis) {
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(result.createdAtMillis))
    }
    val pctText = String.format(Locale.US, "%.1f%%", result.percentage)

    val (scoreBg, scoreBorder, scoreInk) = when {
        result.percentage >= 75.0 -> Triple(EmeraldSoftTint, EmeraldBorder, EmeraldPrimaryDark)
        result.percentage >= 45.0 -> Triple(AmberContainer, AmberText.copy(alpha = 0.25f), AmberText)
        else -> Triple(ErrorContainerLight, ErrorRed.copy(alpha = 0.25f), ErrorRed)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_result_card"),
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header: Published by Hammad Saleem + Al-Ham Nibras Logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldSoftTint)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlHamNibrasLogo(size = 24.dp)
                    Column {
                        Text(
                            text = "Published by Hammad Saleem",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "${result.schoolName} • ${result.teacherName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete result",
                            tint = SlateMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Student Name / Roll + Score Summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = result.studentName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        val meta = buildString {
                            if (result.rollNumber.isNotBlank()) {
                                append("Roll: ${result.rollNumber} • ")
                            }
                            append(result.sheetRangeLabel)
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scoreBg,
                        border = BorderStroke(1.dp, scoreBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${formatMarks(result.totalMarksAwarded)} / ${formatMarks(result.totalMaxMarks)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = scoreInk
                            )
                            Text(
                                text = pctText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scoreInk
                            )
                        }
                    }
                }

                // Metadata Pills: Subject, Detected Medium, Checking Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaPill(text = result.subject)
                    MetaPill(text = "${result.detectedMedium} Medium")
                    MetaPill(text = result.checkingMode)
                }

                // Question-wise concise table
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateInk)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Q#",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.width(56.dp)
                            )
                            Text(
                                text = "Marks",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.width(62.dp)
                            )
                            Text(
                                text = "Mistake / Deduction Note",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        questions.forEachIndexed { idx, q ->
                            val isUrdu = isUrduText(q.remarks) || result.detectedMedium.equals("Urdu", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (idx % 2 == 1) PureWhite else SurfaceSubtle)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = q.questionNumber,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SlateInk,
                                    modifier = Modifier.width(56.dp)
                                )
                                Text(
                                    text = "${formatMarks(q.marksAwarded)} / ${formatMarks(q.maxMarks)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldPrimaryDark,
                                    modifier = Modifier.width(62.dp)
                                )
                                if (isUrdu && isUrduText(q.remarks)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = q.remarks.ifBlank { "کوئی غلطی نہیں ملی۔" },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = NotoNaskhUrdu,
                                                lineHeight = 20.sp
                                            ),
                                            color = SlateSecondary,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = q.remarks.ifBlank { "No mistake noted." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (idx < questions.lastIndex) {
                                HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                            }
                        }
                    }
                }

                // Instant 1-Click Actions: Print/Save PDF + Copy + Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { ResultExporter.printOrSavePdf(context, result) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("result_print_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Print / PDF", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            ResultExporter.copyToClipboard(context, result)
                            onCopiedFeedback("Copied ${result.studentName}'s result card.")
                        },
                        border = BorderStroke(1.dp, EmeraldBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("result_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Copy", color = EmeraldPrimary, style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = { ResultExporter.shareResult(context, result) },
                        border = BorderStroke(1.dp, EmeraldBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("result_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Share", color = EmeraldPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = EmeraldSoftTint,
        border = BorderStroke(1.dp, EmeraldBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = EmeraldPrimaryDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
