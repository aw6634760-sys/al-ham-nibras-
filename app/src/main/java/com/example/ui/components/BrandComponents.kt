package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.UserAccountEntity
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.GoldNib
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NotoNaskhUrdu
import com.example.ui.theme.OfflineBg
import com.example.ui.theme.OfflineBorder
import com.example.ui.theme.OfflineInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateSecondary

/**
 * Crisp inline vector logo for "Al-Ham Nibras":
 * Emerald green shield, white open book, golden-green fountain pen nib, and green star spark.
 */
@Composable
fun AlHamNibrasLogo(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // 1. Emerald Green Shield
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.05f)
            lineTo(w * 0.89f, h * 0.19f)
            cubicTo(w * 0.89f, h * 0.55f, w * 0.77f, h * 0.81f, w * 0.50f, h * 0.96f)
            cubicTo(w * 0.23f, h * 0.81f, w * 0.11f, h * 0.55f, w * 0.11f, h * 0.19f)
            close()
        }
        drawPath(path = shield, color = EmeraldPrimary)
        drawPath(
            path = shield,
            color = EmeraldAccent,
            style = Stroke(width = w * 0.03f, join = StrokeJoin.Round)
        )

        // 2. White Open Book
        val bookStroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val leftPage = Path().apply {
            moveTo(w * 0.24f, h * 0.37f)
            quadraticTo(w * 0.38f, h * 0.33f, w * 0.50f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.74f)
            quadraticTo(w * 0.37f, h * 0.64f, w * 0.24f, h * 0.68f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(w * 0.76f, h * 0.37f)
            quadraticTo(w * 0.62f, h * 0.33f, w * 0.50f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.74f)
            quadraticTo(w * 0.63f, h * 0.64f, w * 0.76f, h * 0.68f)
            close()
        }
        drawPath(leftPage, color = PureWhite)
        drawPath(rightPage, color = PureWhite)
        drawPath(leftPage, color = EmeraldSoftTint, style = bookStroke)
        drawPath(rightPage, color = EmeraldSoftTint, style = bookStroke)

        // 3. Golden-Green Fountain Pen Nib in Center
        val nib = Path().apply {
            moveTo(w * 0.50f, h * 0.35f)
            lineTo(w * 0.60f, h * 0.58f)
            lineTo(w * 0.54f, h * 0.75f)
            lineTo(w * 0.46f, h * 0.75f)
            lineTo(w * 0.40f, h * 0.58f)
            close()
        }
        drawPath(nib, color = GoldNib)
        drawPath(
            nib,
            color = EmeraldPrimary,
            style = Stroke(width = w * 0.018f, join = StrokeJoin.Round)
        )
        // Nib slit & breather hole
        drawLine(
            color = PureWhite,
            start = Offset(w * 0.50f, h * 0.36f),
            end = Offset(w * 0.50f, h * 0.56f),
            strokeWidth = w * 0.02f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = PureWhite,
            radius = w * 0.026f,
            center = Offset(w * 0.50f, h * 0.57f)
        )

        // 4. Small Bright Green Star Spark above the nib
        val spark = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.525f, h * 0.22f)
            lineTo(w * 0.60f, h * 0.245f)
            lineTo(w * 0.525f, h * 0.27f)
            lineTo(w * 0.50f, h * 0.335f)
            lineTo(w * 0.475f, h * 0.27f)
            lineTo(w * 0.40f, h * 0.245f)
            lineTo(w * 0.475f, h * 0.22f)
            close()
        }
        drawPath(spark, color = Color(0xFF6EE7B7))
    }
}

/**
 * Always-visible subtle centered publisher credit badge at the very top of the app.
 */
@Composable
fun PublisherCreditBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(EmeraldSoftTint)
            .padding(vertical = 4.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.publisher_credit),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            ),
            color = EmeraldPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AlHamTopHeader(
    user: UserAccountEntity,
    isOnline: Boolean,
    showApiSettingsButton: Boolean,
    onApiSettingsClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Surface(
        color = PureWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlHamNibrasLogo(size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${user.displayName} • ${user.schoolName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Online / Offline Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOnline) EmeraldSoftTint else OfflineBg,
                    border = BorderStroke(1.dp, if (isOnline) EmeraldBorder else OfflineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(
                                    if (isOnline) EmeraldAccent else OfflineInk,
                                    shape = CircleShape
                                )
                        )
                        Icon(
                            imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                            contentDescription = if (isOnline) "Online" else "Offline",
                            tint = if (isOnline) EmeraldPrimary else OfflineInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isOnline) "Online" else "Offline",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isOnline) EmeraldPrimary else OfflineInk
                        )
                    }
                }

                if (showApiSettingsButton) {
                    IconButton(
                        onClick = onApiSettingsClick,
                        modifier = Modifier.testTag("header_api_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "API Settings",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onLogoutClick,
                    modifier = Modifier.testTag("header_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Logout",
                        tint = SlateInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(HairlineBorder)
            )
        }
    }
}

@Composable
fun OfflineNoticeBanner(
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = OfflineBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OfflineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = "Offline warning",
                tint = OfflineInk,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Internet / Wi-Fi is offline. Connect to internet to check new papers (You can still view all saved results offline).",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OfflineInk
                )
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "انٹرنیٹ / وائی فائی بند ہے۔ نئے پیپرز چیک کرنے کے لیے انٹرنیٹ کنیکٹ کریں (آپ پرانے تمام رزلٹس آف لائن دیکھ سکتے ہیں)۔",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = NotoNaskhUrdu,
                            lineHeight = 20.sp
                        ),
                        color = OfflineInk,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss offline banner",
                        tint = OfflineInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
