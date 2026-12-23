package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserRole
import com.example.ui.components.AlHamNibrasLogo
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.SurfaceSubtle

@Composable
fun LoginScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onLogin: (email: String, password: String, role: UserRole) -> Unit,
    onClearError: () -> Unit
) {
    var selectedTabIndex by rememberSaveable { mutableStateOf(0) } // 0 = Teacher, 1 = Super Admin
    var teacherEmail by rememberSaveable { mutableStateOf("") }
    var teacherPassword by rememberSaveable { mutableStateOf("") }
    var adminEmail by rememberSaveable { mutableStateOf("") }
    var adminPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val activeRole = if (selectedTabIndex == 0) UserRole.TEACHER else UserRole.SUPER_ADMIN
    val emailValue = if (selectedTabIndex == 0) teacherEmail else adminEmail
    val passwordValue = if (selectedTabIndex == 0) teacherPassword else adminPassword

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceSubtle)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AlHamNibrasLogo(size = 76.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = SlateInk
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = SlateSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            // Dual Centered Login Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = EmeraldSoftTint,
                        contentColor = EmeraldPrimary,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                                height = 3.dp,
                                color = EmeraldPrimary
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = {
                                selectedTabIndex = 0
                                onClearError()
                            },
                            modifier = Modifier.testTag("tab_teacher_login"),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Teacher",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = {
                                selectedTabIndex = 1
                                onClearError()
                            },
                            modifier = Modifier.testTag("tab_admin_login"),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Super Admin",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (selectedTabIndex == 0) {
                                "School / Teacher Sign In"
                            } else {
                                "Super Admin Portal"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = SlateInk
                        )
                        Text(
                            text = if (selectedTabIndex == 0) {
                                "Private isolated workspace for your question papers and student results."
                            } else {
                                "Manage schools, teacher accounts, expiry dates, and checked paper totals."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )

                        OutlinedTextField(
                            value = emailValue,
                            onValueChange = {
                                if (selectedTabIndex == 0) teacherEmail = it else adminEmail = it
                                onClearError()
                            },
                            label = { Text("Email / Username") },
                            leadingIcon = {
                                Icon(Icons.Filled.Email, contentDescription = null, tint = EmeraldPrimary)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = passwordValue,
                            onValueChange = {
                                if (selectedTabIndex == 0) teacherPassword = it else adminPassword = it
                                onClearError()
                            },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldPrimary)
                            },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = ErrorContainerLight,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onLogin(emailValue, passwordValue, activeRole) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("login_submit_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (selectedTabIndex == 0) "Login as Teacher" else "Login as Super Admin",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (selectedTabIndex == 0) {
                            Surface(
                                color = EmeraldSoftTint,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Local starter Teacher: teacher@alhamnibras.edu / Teacher@1234",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateSecondary
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            teacherEmail = "teacher@alhamnibras.edu"
                                            teacherPassword = "Teacher@1234"
                                            onClearError()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, EmeraldPrimary),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("login_quick_fill_button")
                                    ) {
                                        Text(
                                            text = "Quick Fill Teacher Credentials",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldPrimary
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = EmeraldSoftTint,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Restricted access: only authorized Super Admin credentials can unlock the Admin Management tab.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "100% private device-isolated storage • Offline result viewing ready",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
