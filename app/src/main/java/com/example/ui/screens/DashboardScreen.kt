package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EvidenciaEstado
import com.example.data.model.PendingEvidenceUpload
import com.example.ui.EvidenceFilter
import com.example.ui.PortalUiState
import com.example.ui.components.EvidenciaCard
import com.example.ui.components.FullscreenPhotoDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.PendingUploadCard
import com.example.ui.components.RejectionAlertCard
import com.example.ui.components.StudentProgressCard
import com.example.ui.theme.CecyteEmerald
import com.example.ui.theme.CecyteEmeraldContainer
import com.example.ui.theme.CecyteEmeraldDark
import kotlinx.coroutines.flow.SharedFlow
import java.io.File

@Composable
fun DashboardScreen(
    uiState: PortalUiState,
    submittedEvent: SharedFlow<Unit>,
    onSelectFilter: (EvidenceFilter) -> Unit,
    onOpenUploadScreen: () -> Unit,
    onSubmitEvidence: (fecha: String, descripcion: String, imageUri: Uri) -> Unit,
    onSyncNow: () -> Unit,
    onDeletePending: (PendingEvidenceUpload) -> Unit,
    modifier: Modifier = Modifier
) {
    var fullscreenPhoto by remember { mutableStateOf<Any?>(null) }

    if (fullscreenPhoto != null) {
        FullscreenPhotoDialog(
            photoModel = fullscreenPhoto!!,
            onDismiss = { fullscreenPhoto = null }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp

        if (isExpandedWidth) {
            // Adaptive two-pane layout for tablets / foldables
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    UploadEvidenceFormCard(
                        isOnline = uiState.isOnline,
                        isSubmitting = uiState.isSubmittingEvidence,
                        submittedEvent = submittedEvent,
                        onSubmit = onSubmitEvidence
                    )
                }

                DashboardFeedColumn(
                    uiState = uiState,
                    onSelectFilter = onSelectFilter,
                    onOpenUploadScreen = onOpenUploadScreen,
                    onSyncNow = onSyncNow,
                    onDeletePending = onDeletePending,
                    onOpenPhoto = { fullscreenPhoto = it },
                    modifier = Modifier
                        .weight(1.75f)
                        .fillMaxHeight()
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                DashboardFeedColumn(
                    uiState = uiState,
                    onSelectFilter = onSelectFilter,
                    onOpenUploadScreen = onOpenUploadScreen,
                    onSyncNow = onSyncNow,
                    onDeletePending = onDeletePending,
                    onOpenPhoto = { fullscreenPhoto = it },
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun DashboardFeedColumn(
    uiState: PortalUiState,
    onSelectFilter: (EvidenceFilter) -> Unit,
    onOpenUploadScreen: () -> Unit,
    onSyncNow: () -> Unit,
    onDeletePending: (PendingEvidenceUpload) -> Unit,
    onOpenPhoto: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    val student = uiState.student
    val filtered = uiState.filteredEvidences

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "offline_banner") {
            OfflineStatusBanner(
                isOnline = uiState.isOnline,
                pendingCount = uiState.pendingUploads.size,
                onSyncNowClick = onSyncNow
            )
        }

        if (student != null) {
            item(key = "progress_card") {
                StudentProgressCard(
                    student = student,
                    approvedHours = uiState.approvedHours,
                    remainingHours = uiState.remainingHours,
                    progressPercent = uiState.progressPercent,
                    lastSyncTimestamp = uiState.lastSyncTimestamp
                )
            }
        }

        if (uiState.rejectedEvidences.isNotEmpty()) {
            items(
                items = uiState.rejectedEvidences,
                key = { "rej_${it.id}" }
            ) { rejected ->
                RejectionAlertCard(
                    evidencia = rejected,
                    onUploadReplacementClick = onOpenUploadScreen
                )
            }
        }

        if (uiState.pendingUploads.isNotEmpty()) {
            item(key = "pending_header") {
                Text(
                    text = "COLA OFFLINE (${uiState.pendingUploads.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(
                items = uiState.pendingUploads,
                key = { "pending_${it.localId}" }
            ) { pending ->
                PendingUploadCard(
                    item = pending,
                    onDeleteClick = { onDeletePending(pending) },
                    onPhotoClick = { path -> onOpenPhoto(File(path)) }
                )
            }
        }

        item(key = "evidences_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.my_evidences_title).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${uiState.evidences.size} registros",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Filter chips row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EvidenceFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            EvidenceFilter.ALL -> uiState.evidences.size
                            EvidenceFilter.APPROVED -> uiState.evidences.count { it.estado == EvidenciaEstado.APROBADA }
                            EvidenceFilter.PENDING -> uiState.evidences.count { it.estado == EvidenciaEstado.PENDIENTE }
                            EvidenceFilter.REJECTED -> uiState.evidences.count { it.estado == EvidenciaEstado.RECHAZADA }
                        }
                        val selected = uiState.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = { Text("${filter.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CecyteEmeraldContainer,
                                selectedLabelColor = CecyteEmeraldDark
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_state") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = CecyteEmerald.copy(alpha = 0.7f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (uiState.evidences.isEmpty()) {
                                "Aún no has subido ninguna evidencia de servicio social."
                            } else {
                                "No hay evidencias en esta categoría."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Toca \"Subir Evidencia\" para registrar tu primera fotografía con fecha (incluso sin conexión).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (uiState.evidences.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onOpenUploadScreen,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CecyteEmerald),
                                modifier = Modifier.testTag("empty_upload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Subir primera evidencia", color = Color.White)
                            }
                        }
                    }
                }
            }
        } else {
            items(
                items = filtered,
                key = { it.id }
            ) { ev ->
                EvidenciaCard(
                    evidencia = ev,
                    onPhotoClick = { url -> onOpenPhoto(url) }
                )
            }
        }
    }
}
