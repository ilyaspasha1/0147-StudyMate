package com.ilyas.studymate.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilyas.studymate.domain.model.SyncStatus
import com.ilyas.studymate.ui.components.StudyMateTopBar
import com.ilyas.studymate.ui.components.SyncStatusBadge
import com.ilyas.studymate.ui.viewmodel.FoundationUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArchitectureStatusScreen(
    uiState: FoundationUiState,
    onNavigateBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onCheckApiHealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            StudyMateTopBar(
                title = "Architecture Status",
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Network Configuration",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "API Base URL: ${uiState.apiBaseUrl}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Connectivity: ${if (uiState.isOnline) "Online" else "Offline"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (uiState.isCheckingHealth) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Checking API health…",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else if (uiState.healthCheckMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.healthCheckMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Local SQLite Schema",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Engine: Native SQLiteOpenHelper (no Room)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Schema version: ${uiState.databaseVersion}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Registered SRS tables: ${uiState.registeredTableCount}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sync Status Indicators",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SyncStatus.entries.forEach { status ->
                            SyncStatusBadge(status = status)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onRefreshStatus,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "Refresh Status")
                }
                Button(
                    onClick = onCheckApiHealth,
                    enabled = !uiState.isCheckingHealth,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "Check API Health")
                }
            }
        }
    }
}
