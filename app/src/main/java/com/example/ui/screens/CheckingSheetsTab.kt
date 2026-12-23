package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CheckingMode
import com.example.data.QuestionPaperBlueprint
import com.example.data.db.AnswerSheetEntity
import com.example.data.db.StudentResultEntity
import com.example.data.formatMarks
import com.example.ui.components.SmartCameraScannerDialog
import com.example.ui.components.StudentResultCard
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.SurfaceSubtle
import java.io.File

@Composable
fun CheckingSheetsTab(
    selectedSubject: String,
    checkingMode: CheckingMode,
    blueprint: QuestionPaperBlueprint?,
    sheets: List<AnswerSheetEntity>,
    isCompressing: Boolean,
    isChecking: Boolean,
    checkingProgressText: String,
    checkingError: String?,
    recentResults: List<StudentResultEntity>,
    onSelectMode: (CheckingMode) -> Unit,
    onAddSheetsFromUris: (List<Uri>) -> Unit,
    onAddScannedSheet: (filePath: String, sizeBytes: Long) -> Unit,
    onDeleteSheet: (AnswerSheetEntity) -> Unit,
    onClearAllSheets: () -> Unit,
    onAutoGroupAndCheck: () -> Unit,
    onCopiedFeedback: (String) -> Unit,
    onDeleteResult: (String) -> Unit
) {
    val context = LocalContext.current
    var showAutoScanner by remember { mutableStateOf(false) }

    // WakeLock equivalent: Keep screen awake while checking sheets runs!
    DisposableEffect(isChecking) {
        val window = (context as? Activity)?.window
        if (isChecking) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Zero-permission unlimited multi-image Photo Picker
    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) onAddSheetsFromUris(uris)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceSubtle),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Paper Sheets & Checking",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                    Text(
                        text = "Subject: $selectedSubject • " + if (blueprint != null) {
                            "${blueprint.detectedMedium} • ${blueprint.questions.size} Qs (${formatMarks(blueprint.totalMaxMarks)}m)"
                        } else {
                            "Auto-detects questions & medium"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (sheets.isNotEmpty()) {
                    TextButton(onClick = onClearAllSheets) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", color = SlateMuted)
                    }
                }
            }

            // Checking Mode Toggle (Strict vs Normal/Fair Notes)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Checking Mode", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CheckingModeOption(
                            title = "Strict Checking",
                            subtitle = "Exact keywords, spelling & steps",
                            icon = Icons.Filled.Gavel,
                            selected = checkingMode == CheckingMode.STRICT,
                            onClick = { onSelectMode(CheckingMode.STRICT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_strict_button")
                        )
                        CheckingModeOption(
                            title = "Normal / Fair Notes",
                            subtitle = "Lenient concept-based marking",
                            icon = Icons.Filled.FactCheck,
                            selected = checkingMode == CheckingMode.NORMAL,
                            onClick = { onSelectMode(CheckingMode.NORMAL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_normal_button")
                        )
                    }
                }
            }

            // Add Paper Sheets: Smart Auto-Capture Grid Camera + Unlimited Upload
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Student Answer Sheets",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateInk
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (sheets.isNotEmpty()) EmeraldSoftTint else SurfaceSubtle,
                            border = BorderStroke(1.dp, if (sheets.isNotEmpty()) EmeraldBorder else HairlineBorder)
                        ) {
                            Text(
                                text = "${sheets.size} Sheet(s) Ready",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (sheets.isNotEmpty()) EmeraldPrimaryDark else SlateMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAutoScanner = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.15f)
                                .height(54.dp)
                                .testTag("open_smart_scanner_button")
                        ) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Auto-Scan Cam",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            border = BorderStroke(1.5.dp, EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("upload_multiple_sheets_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Upload Sheets",
                                color = EmeraldPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }

                    if (isCompressing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = EmeraldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Compressing sheets automatically (~150–250 KB each)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPrimaryDark
                            )
                        }
                    }

                    if (sheets.isEmpty()) {
                        Surface(
                            color = EmeraldSoftTint,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Upload 10, 20, or 50+ sheets at once — or use Auto-Scan Cam to snap steady pages automatically without tapping. AI scans the header of each sheet to auto-group pages by Student Name / Roll No.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(sheets, key = { _, item -> item.id }) { idx, sheet ->
                                Box(modifier = Modifier.size(width = 98.dp, height = 126.dp)) {
                                    AsyncImage(
                                        model = File(sheet.imagePath),
                                        contentDescription = "Answer sheet ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceSubtle)
                                    )
                                    Surface(
                                        color = EmeraldPrimary,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = SlateInk.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "${sheet.sizeBytes / 1024} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSheet(sheet) },
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Surface(shape = CircleShape, color = ErrorRed) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Remove sheet ${idx + 1}",
                                                tint = PureWhite,
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!checkingError.isNullOrBlank()) {
                        Surface(
                            color = ErrorContainerLight,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = checkingError,
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onAutoGroupAndCheck,
                        enabled = !isChecking && !isCompressing && sheets.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auto_group_check_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = checkingProgressText.ifBlank { "Checking sheets..." },
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Auto Group & Check All Sheets",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    if (isChecking) {
                        Text(
                            text = "Screen stays awake during checking. Output keeps ONLY Q#, Marks, and 2–3 line mistake notes.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                }
            }

            // Immediately display generated Individual Student Result Files below!
            if (recentResults.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(22.dp))
                    Text(
                        text = "Generated Student Result Files (${recentResults.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                }

                recentResults.forEach { result ->
                    StudentResultCard(
                        result = result,
                        onCopiedFeedback = onCopiedFeedback,
                        onDelete = { onDeleteResult(result.id) }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showAutoScanner) {
        SmartCameraScannerDialog(
            title = "Auto-Capture Sheet Scanner",
            autoCaptureEnabledByDefault = true,
            folder = "sheets",
            onCaptured = onAddScannedSheet,
            onDismiss = { showAutoScanner = false }
        )
    }
}

@Composable
private fun CheckingModeOption(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldSoftTint else SurfaceSubtle,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) EmeraldPrimary else HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) EmeraldPrimary else SlateMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) EmeraldPrimaryDark else SlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateSecondary,
                maxLines = 2
            )
        }
    }
}
