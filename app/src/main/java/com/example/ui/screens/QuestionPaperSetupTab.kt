package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.PaperSubjects
import com.example.data.QuestionPaperBlueprint
import com.example.data.formatMarks
import com.example.ui.components.SmartCameraScannerDialog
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionPaperSetupTab(
    selectedSubject: String,
    manualText: String,
    imagePaths: List<String>,
    blueprint: QuestionPaperBlueprint?,
    isExtracting: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onSelectSubject: (String) -> Unit,
    onManualTextChange: (String) -> Unit,
    onAddImagesFromUris: (List<Uri>) -> Unit,
    onAddCapturedImage: (String) -> Unit,
    onRemoveImage: (String) -> Unit,
    onClearAll: () -> Unit,
    onFastExtractPaper: () -> Unit,
    onProceedToChecking: () -> Unit
) {
    var showCamera by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) onAddImagesFromUris(uris)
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
                        text = "Question Paper Setup",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                    Text(
                        text = "Fast 3–4s AI blueprint reader • No solving or rewriting",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
                if (blueprint != null || imagePaths.isNotEmpty() || manualText.isNotBlank()) {
                    TextButton(onClick = onClearAll) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", color = SlateMuted)
                    }
                }
            }

            // Subject Selector Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Select Subject",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateInk
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSoftTint,
                            border = BorderStroke(1.dp, EmeraldBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Translate, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "Auto Medium (Urdu / English)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimaryDark
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaperSubjects.all.forEach { subject ->
                            val selected = selectedSubject == subject
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSubject(subject) },
                                label = {
                                    Text(
                                        text = subject,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = PureWhite,
                                    containerColor = SurfaceSubtle,
                                    labelColor = SlateSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = HairlineBorder,
                                    selectedBorderColor = EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("subject_chip_${subject.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            // Input Options Card: Live Camera + Manual Upload + Text Input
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
                    Text(
                        text = "Add Question Paper",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateInk
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCamera = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, EmeraldPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("qpaper_camera_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live Camera", color = EmeraldPrimary, style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, EmeraldBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("qpaper_upload_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Image", color = EmeraldPrimaryDark, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Compressed thumbnails row
                    if (imagePaths.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(imagePaths, key = { it }) { path ->
                                val kb = remember(path) { File(path).length() / 1024 }
                                Box(modifier = Modifier.size(width = 96.dp, height = 118.dp)) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "Question paper page",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceSubtle)
                                    )
                                    Surface(
                                        color = SlateInk.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "${kb} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveImage(path) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                    ) {
                                        Surface(shape = CircleShape, color = ErrorRed) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Remove page",
                                                tint = PureWhite,
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = manualText,
                        onValueChange = onManualTextChange,
                        label = { Text("Or paste / type question paper text (optional)") },
                        placeholder = { Text("Example:\nQ1 (5 marks): Define Photosynthesis\nQ2 (10 marks): Explain Newton's 2nd Law...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qpaper_manual_text_input")
                    )

                    Text(
                        text = "Auto Compressor active: max 1200px • JPEG 72% (~150–250 KB) for sub-second upload.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )

                    if (!statusMessage.isNullOrBlank()) {
                        Surface(
                            color = if (statusIsError) ErrorContainerLight else EmeraldSoftTint,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (statusIsError) ErrorRed.copy(alpha = 0.25f) else EmeraldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMessage,
                                color = if (statusIsError) ErrorRed else EmeraldPrimaryDark,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onFastExtractPaper,
                        enabled = !isExtracting && (imagePaths.isNotEmpty() || manualText.isNotBlank()),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("qpaper_extract_button")
                    ) {
                        if (isExtracting) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Reading Paper Quickly...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fast Read Question Paper (3–4s)", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Extracted Compact Blueprint Preview
            if (blueprint != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.5.dp, EmeraldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qpaper_blueprint_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Extracted Blueprint Ready",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SlateInk
                                )
                            }
                            Surface(color = EmeraldSoftTint, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = "${blueprint.detectedMedium} • ${formatMarks(blueprint.totalMaxMarks)} Marks",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldPrimaryDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (blueprint.summary.isNotBlank()) {
                            Text(blueprint.summary, style = MaterialTheme.typography.bodySmall, color = SlateSecondary)
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                blueprint.questions.forEachIndexed { idx, q ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = q.questionNumber,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SlateInk,
                                            modifier = Modifier.width(64.dp)
                                        )
                                        Text(
                                            text = "${formatMarks(q.maxMarks)}m",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldPrimaryDark,
                                            modifier = Modifier.width(48.dp)
                                        )
                                        Text(
                                            text = q.topic,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < blueprint.questions.lastIndex) {
                                        HorizontalDivider(color = HairlineBorder, thickness = 0.7.dp)
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onProceedToChecking,
                            border = BorderStroke(1.5.dp, EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Go to Paper Sheets & Checking →", color = EmeraldPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCamera) {
        SmartCameraScannerDialog(
            title = "Scan Question Paper",
            autoCaptureEnabledByDefault = false,
            folder = "qpapers",
            onCaptured = { path, _ -> onAddCapturedImage(path) },
            onDismiss = { showCamera = false }
        )
    }
}
