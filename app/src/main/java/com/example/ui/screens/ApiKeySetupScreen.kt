package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AlHamNibrasLogo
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
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.SurfaceSubtle

private const val GOOGLE_AI_STUDIO_KEY_URL = "https://aistudio.google.com/app/apikey"

@Composable
fun ApiKeySetupScreen(
    existingKey: String,
    canCancel: Boolean,
    isTesting: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onTestKey: (String) -> Unit,
    onSaveAndContinue: (String) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var apiKeyInput by rememberSaveable(existingKey) { mutableStateOf(existingKey) }
    var revealKey by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceSubtle)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp),
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AlHamNibrasLogo(size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Gemini API Key",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = "Bring Your Own Key (BYOK) • Saved only for your account",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    if (canCancel) {
                        TextButton(onClick = onCancel) {
                            Text("Back", color = EmeraldPrimary)
                        }
                    }
                }

                // Clear Step-by-Step Urdu Guide inside the card
                Surface(
                    color = EmeraldSoftTint,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "مفت Gemini API Key بنانے کا آسان طریقہ (1 منٹ):",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = NotoNaskhUrdu,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    lineHeight = 24.sp
                                ),
                                color = EmeraldPrimaryDark,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "۱۔ نیچے دیے گئے بٹن \"Get Free Gemini API Key\" پر کلک کریں۔\n" +
                                    "۲۔ اپنے Google / Gmail اکاؤنٹ سے سائن ان کریں۔\n" +
                                    "۳۔ \"Create API key\" دبائیں اور نئی key کو Copy کریں۔\n" +
                                    "۴۔ واپس آ کر نیچے باکس میں Paste کریں، \"Test Key\" دبائیں اور \"Save & Continue\" کریں۔",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = NotoNaskhUrdu,
                                    fontSize = 13.sp,
                                    lineHeight = 24.sp
                                ),
                                color = SlateInk,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Direct link button to Google AI Studio API Key page
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_AI_STUDIO_KEY_URL))
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_aistudio_key_url_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, EmeraldPrimary)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Get Free Gemini API Key (Google AI Studio)",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Paste your Gemini API Key (AIza...)") },
                    leadingIcon = {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = EmeraldPrimary)
                    },
                    trailingIcon = {
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                imageVector = if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (revealKey) "Hide key" else "Show key"
                            )
                        }
                    },
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("byok_api_key_input")
                )

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        color = if (statusIsError) ErrorContainerLight else EmeraldSoftTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (statusIsError) ErrorRed.copy(alpha = 0.25f) else EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!statusIsError) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = statusMessage,
                                color = if (statusIsError) ErrorRed else EmeraldPrimaryDark,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestKey(apiKeyInput) },
                        enabled = !isTesting && apiKeyInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("byok_test_key_button")
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                color = EmeraldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Test Key", color = EmeraldPrimary)
                    }

                    Button(
                        onClick = { onSaveAndContinue(apiKeyInput) },
                        enabled = apiKeyInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("byok_save_continue_button")
                    ) {
                        Text("Save & Continue")
                    }
                }

                Text(
                    text = "Each teacher uses their own personal Gemini key. Requests go directly from your device to Google Gemini API (gemini-2.5-flash).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
