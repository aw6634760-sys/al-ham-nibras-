package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UserRole
import com.example.data.db.UserAccountEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberText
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DAY_MS = 24L * 60L * 60L * 1000L

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminManagementTab(
    accounts: List<UserAccountEntity>,
    syncModeLabel: String,
    statusMessage: String?,
    statusIsError: Boolean,
    onCreateAccount: (name: String, school: String, email: String, password: String, expiryMillis: Long?) -> Unit,
    onToggleBlock: (UserAccountEntity) -> Unit,
    onExtendExpiry: (accountId: String, expiryMillis: Long?) -> Unit,
    onDeleteAccount: (accountId: String) -> Unit,
    onDismissStatus: () -> Unit
) {
    val teachers = remember(accounts) { accounts.filter { it.role == UserRole.TEACHER.name } }
    val totalChecked = remember(teachers) { teachers.sumOf { it.checkedPapersCount } }
    val activeCount = remember(teachers) { teachers.count { !it.isBlocked } }

    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<UserAccountEntity?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceSubtle)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Management",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = "Visible only to Super Admin • $syncModeLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_add_teacher_button")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add School", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // KPI Summary Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminKpiCard(
                        title = "Schools / Teachers",
                        value = teachers.size.toString(),
                        subtitle = "$activeCount Active",
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        title = "Total Papers Checked",
                        value = totalChecked.toString(),
                        subtitle = "Live across all accounts",
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        color = if (statusIsError) ErrorContainerLight else EmeraldSoftTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (statusIsError) ErrorRed.copy(alpha = 0.25f) else EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusMessage,
                                color = if (statusIsError) ErrorRed else EmeraldPrimaryDark,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissStatus) {
                                Text("OK", color = EmeraldPrimary)
                            }
                        }
                    }
                }

                // Live Table Header
                Surface(
                    color = SlateInk,
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Teacher / School",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Papers Checked",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                    }
                }
            }
        }

        if (teachers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(36.dp))
                        Text("No teacher accounts yet", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        Text("Tap \"Add School\" to register a new teacher or school account.", style = MaterialTheme.typography.bodySmall, color = SlateSecondary)
                    }
                }
            }
        } else {
            items(teachers, key = { it.id }) { account ->
                val isExpired = account.expiryDateMillis != null && System.currentTimeMillis() > account.expiryDateMillis
                val expiryText = account.expiryDateMillis?.let { dateFormat.format(Date(it)) } ?: "Unlimited"

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, if (account.isBlocked || isExpired) ErrorRed.copy(alpha = 0.25f) else HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                        .testTag("admin_account_row_${account.email}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = account.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SlateInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val (pillBg, pillInk, pillText) = when {
                                        account.isBlocked -> Triple(ErrorContainerLight, ErrorRed, "BLOCKED")
                                        isExpired -> Triple(AmberContainer, AmberText, "EXPIRED")
                                        else -> Triple(EmeraldSoftTint, EmeraldPrimaryDark, "ACTIVE")
                                    }
                                    Surface(color = pillBg, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = pillText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = pillInk,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = account.schoolName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = SlateSecondary
                                )
                                Text(
                                    text = "${account.email}  •  Valid till: $expiryText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }

                            // Exact numeric count of checked papers
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSoftTint,
                                border = BorderStroke(1.dp, EmeraldBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = account.checkedPapersCount.toString(),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldPrimaryDark
                                    )
                                    Text(
                                        text = "Checked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = HairlineBorder)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleBlock(account) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (account.isBlocked) EmeraldPrimary else ErrorRed),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (account.isBlocked) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = if (account.isBlocked) EmeraldPrimary else ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (account.isBlocked) "Unblock" else "Block",
                                    color = if (account.isBlocked) EmeraldPrimary else ErrorRed,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val base = maxOf(System.currentTimeMillis(), account.expiryDateMillis ?: System.currentTimeMillis())
                                    onExtendExpiry(account.id, base + 30L * DAY_MS)
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, EmeraldBorder),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Event,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("+30 Days", color = EmeraldPrimary, style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = { pendingDelete = account },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showCreateDialog) {
        CreateTeacherAccountDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, school, email, password, expiry ->
                onCreateAccount(name, school, email, password, expiry)
                showCreateDialog = false
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = PureWhite,
            title = { Text("Delete Account?", color = SlateInk) },
            text = { Text("Remove ${target.displayName} (${target.schoolName}) from Admin Management?", color = SlateSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = SlateSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    subtitle: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) EmeraldPrimary else PureWhite,
        border = BorderStroke(1.dp, if (highlight) EmeraldPrimary else HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlight) PureWhite.copy(alpha = 0.85f) else SlateSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) PureWhite else SlateInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) PureWhite.copy(alpha = 0.8f) else EmeraldPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateTeacherAccountDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, school: String, email: String, password: String, expiryMillis: Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var school by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var validityDaysIndex by remember { mutableIntStateOf(2) } // 0=30d, 1=90d, 2=365d, 3=Unlimited
    val labels = listOf("30 Days", "90 Days", "1 Year", "Unlimited")

    val expiryMillis: Long? = when (validityDaysIndex) {
        0 -> System.currentTimeMillis() + 30L * DAY_MS
        1 -> System.currentTimeMillis() + 90L * DAY_MS
        2 -> System.currentTimeMillis() + 365L * DAY_MS
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = EmeraldPrimary)
                Text("Create Teacher / School", style = MaterialTheme.typography.titleLarge, color = SlateInk)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Teacher Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = school,
                    onValueChange = { school = it },
                    label = { Text("School / Academy Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email / Username") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Validity / Expiry:", style = MaterialTheme.typography.labelMedium, color = SlateSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    labels.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = validityDaysIndex == idx,
                            onClick = { validityDaysIndex = idx },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldSoftTint,
                                selectedLabelColor = EmeraldPrimaryDark
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, school, email, password, expiryMillis) },
                enabled = name.isNotBlank() && school.isNotBlank() && email.isNotBlank() && password.length >= 6,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Create Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateSecondary)
            }
        }
    )
}
