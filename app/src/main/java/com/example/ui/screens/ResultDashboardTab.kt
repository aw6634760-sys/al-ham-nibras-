package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.StudentResultEntity
import com.example.ui.components.StudentResultCard
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.SurfaceSubtle
import java.util.Locale

@Composable
fun ResultDashboardTab(
    results: List<StudentResultEntity>,
    isOnline: Boolean,
    onCopiedFeedback: (String) -> Unit,
    onDeleteResult: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubjectFilter by remember { mutableStateOf("All") }
    var pendingDelete by remember { mutableStateOf<StudentResultEntity?>(null) }

    val availableSubjects = remember(results) {
        listOf("All") + results.map { it.subject }.distinct().sorted()
    }

    val filteredResults = remember(results, searchQuery, selectedSubjectFilter) {
        results.filter { r ->
            val matchesSubject = selectedSubjectFilter == "All" || r.subject.equals(selectedSubjectFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                r.studentName.contains(q, ignoreCase = true) ||
                r.rollNumber.contains(q, ignoreCase = true) ||
                r.subject.contains(q, ignoreCase = true)
            matchesSubject && matchesQuery
        }
    }

    val avgPct = remember(filteredResults) {
        if (filteredResults.isEmpty()) 0.0 else filteredResults.map { it.percentage }.average()
    }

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
                    .widthIn(max = 860.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Result Dashboard",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = if (isOnline) "Private saved history • Ready to print offline" else "Offline Mode — Showing all cached saved results",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOnline) SlateSecondary else EmeraldPrimaryDark
                        )
                    }
                }

                // Summary KPIs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatPill(
                        label = "Saved Results",
                        value = results.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatPill(
                        label = "Showing",
                        value = filteredResults.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatPill(
                        label = "Class Average",
                        value = if (filteredResults.isEmpty()) "—" else String.format(Locale.US, "%.1f%%", avgPct),
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search student name, roll no, or subject...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPrimary) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PureWhite, RoundedCornerShape(12.dp))
                        .testTag("results_search_input")
                )

                // Subject filter chips
                if (availableSubjects.size > 2) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableSubjects) { subj ->
                            val selected = selectedSubjectFilter == subj
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSubjectFilter = subj },
                                label = { Text(subj) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = PureWhite,
                                    containerColor = PureWhite,
                                    labelColor = SlateSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        if (filteredResults.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AssignmentTurnedIn,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (results.isEmpty()) "No Saved Results Yet" else "No matching results",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = if (results.isEmpty()) {
                                "Check student answer sheets in the \"Check Sheets\" tab. Every graded student result file is saved privately here for instant offline viewing, printing, and sharing."
                            } else {
                                "Try clearing your search query or switching the subject filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredResults, key = { it.id }) { result ->
                StudentResultCard(
                    result = result,
                    onCopiedFeedback = onCopiedFeedback,
                    onDelete = { pendingDelete = result },
                    modifier = Modifier.widthIn(max = 860.dp)
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = PureWhite,
            title = { Text("Delete Result?", color = SlateInk) },
            text = { Text("Permanently remove ${target.studentName}'s ${target.subject} result card from this device?", color = SlateSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteResult(target.id)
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
private fun DashboardStatPill(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) EmeraldSoftTint else PureWhite,
        border = BorderStroke(1.dp, if (highlight) EmeraldBorder else HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) EmeraldPrimaryDark else SlateInk
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}
