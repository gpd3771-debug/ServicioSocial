package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Alumno
import com.example.data.model.Evidencia
import com.example.data.model.EvidenciaEstado
import com.example.data.model.PendingEvidenceUpload
import com.example.ui.theme.CecyteAmber
import com.example.ui.theme.CecyteAmberContainer
import com.example.ui.theme.CecyteApproved
import com.example.ui.theme.CecyteApprovedBg
import com.example.ui.theme.CecyteApprovedText
import com.example.ui.theme.CecyteEmerald
import com.example.ui.theme.CecyteEmeraldContainer
import com.example.ui.theme.CecyteEmeraldDark
import com.example.ui.theme.CecyteEmeraldSurfaceTint
import com.example.ui.theme.CecytePending
import com.example.ui.theme.CecytePendingBg
import com.example.ui.theme.CecytePendingText
import com.example.ui.theme.CecyteRejected
import com.example.ui.theme.CecyteRejectedBg
import com.example.ui.theme.CecyteRejectedText
import com.example.ui.theme.OswaldFontFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CecyteTopBar(
    isLoggedIn: Boolean,
    showBack: Boolean,
    screenTitle: String? = null,
    isOnline: Boolean,
    isSyncing: Boolean,
    unreadAlerts: Int,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onAlertsClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            navigationIcon = {
                if (showBack) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("topbar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(CecyteEmerald, CecyteEmeraldDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.portal_badge),
                            fontFamily = OswaldFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = Color.White
                        )
                    }
                }
            },
            title = {
                Column(modifier = Modifier.padding(start = if (showBack) 0.dp else 8.dp)) {
                    Text(
                        text = screenTitle ?: stringResource(R.string.portal_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOnline) {
                            stringResource(R.string.portal_subtitle)
                        } else {
                            "Modo offline • Datos locales"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOnline) MaterialTheme.colorScheme.primary else CecyteAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                if (isLoggedIn) {
                    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "spin"
                    )

                    IconButton(
                        onClick = onRefreshClick,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("topbar_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = if (isSyncing) Modifier.rotate(rotation) else Modifier
                        )
                    }

                    IconButton(
                        onClick = onAlertsClick,
                        modifier = Modifier.testTag("topbar_alerts_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadAlerts > 0) {
                                    Badge(
                                        containerColor = CecyteRejected,
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (unreadAlerts > 9) "9+" else unreadAlerts.toString(),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (unreadAlerts > 0) {
                                    Icons.Rounded.Notifications
                                } else {
                                    Icons.Rounded.NotificationsNone
                                },
                                contentDescription = stringResource(R.string.cd_notifications)
                            )
                        }
                    }

                    IconButton(
                        onClick = onLogoutClick,
                        modifier = Modifier.testTag("topbar_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.cd_logout),
                            tint = CecyteRejected
                        )
                    }
                }
            }
        )
        HorizontalDivider(thickness = 3.dp, color = CecyteEmerald)
    }
}

@Composable
fun StudentAvatar(
    student: Alumno,
    size: Dp = 56.dp,
    fontSize: Int = 20
) {
    if (student.fotoPerfil.startsWith("http", ignoreCase = true)) {
        AsyncImage(
            model = student.fotoPerfil,
            contentDescription = stringResource(R.string.cd_student_avatar),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(2.dp, CecyteEmerald, CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(CecyteEmeraldContainer)
                .border(2.dp, CecyteEmerald, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = student.iniciales,
                fontFamily = OswaldFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize.sp,
                color = CecyteEmeraldDark
            )
        }
    }
}

@Composable
fun StudentProgressCard(
    student: Alumno,
    approvedHours: Int,
    remainingHours: Int,
    progressPercent: Int,
    lastSyncTimestamp: Long
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "hours_progress"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudentAvatar(student = student, size = 56.dp, fontSize = 20)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.nombreCompleto.uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${student.grado}° Semestre — Sección \"${student.seccion}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = student.correo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CecyteEmeraldSurfaceTint,
                    border = BorderStroke(1.dp, CecyteEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.hours_completed_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CecyteEmeraldDark
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = approvedHours.toString(),
                                style = MaterialTheme.typography.displaySmall,
                                color = CecyteEmerald
                            )
                            Text(
                                text = " / 480",
                                style = MaterialTheme.typography.bodySmall,
                                color = CecyteEmeraldDark,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CecyteAmberContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, CecyteAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.hours_remaining_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF92400E)
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = remainingHours.toString(),
                                style = MaterialTheme.typography.displaySmall,
                                color = CecyteAmber
                            )
                            Text(
                                text = " hrs",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.progress_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$progressPercent% completado",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CecyteEmerald
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(CecyteEmerald, Color(0xFF10B981))
                            )
                        )
                )
            }

            if (lastSyncTimestamp > 0L) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Última sincronización: ${formatTimestamp(lastSyncTimestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(
    isOnline: Boolean,
    pendingCount: Int,
    onSyncNowClick: () -> Unit
) {
    if (isOnline && pendingCount == 0) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (!isOnline) CecytePendingBg else CecyteEmeraldSurfaceTint,
        border = BorderStroke(
            1.dp,
            if (!isOnline) CecyteAmber.copy(alpha = 0.5f) else CecyteEmerald.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (!isOnline) Icons.Rounded.CloudOff else Icons.Rounded.CloudQueue,
                contentDescription = null,
                tint = if (!isOnline) CecyteAmber else CecyteEmerald,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!isOnline) {
                        stringResource(R.string.offline_banner_title)
                    } else {
                        "$pendingCount evidencia(s) lista(s) para sincronizar"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (!isOnline) CecytePendingText else CecyteEmeraldDark
                )
                Text(
                    text = if (!isOnline) {
                        stringResource(R.string.offline_banner_desc)
                    } else {
                        "Conexión recuperada. Toca sincronizar para subir tu cola pendiente."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!isOnline) Color(0xFF78350F) else CecyteEmeraldDark
                )
            }
            if (isOnline && pendingCount > 0) {
                TextButton(
                    onClick = onSyncNowClick,
                    modifier = Modifier.testTag("sync_queue_button")
                ) {
                    Text("Subir", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RejectionAlertCard(
    evidencia: Evidencia,
    onUploadReplacementClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CecyteRejectedBg,
        border = BorderStroke(1.dp, CecyteRejected.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(CecyteRejected)
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = CecyteRejected,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Evidencia del ${evidencia.fecha} marcada como NO VÁLIDA",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CecyteRejectedText
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Motivo del asesor: ${evidencia.observaciones.ifBlank { "La fotografía no cumple con los requisitos." }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CecyteRejectedText
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onUploadReplacementClick,
                    modifier = Modifier.testTag("replace_rejected_${evidencia.id}")
                ) {
                    Text(
                        text = "Subir nueva fotografía",
                        color = CecyteRejected,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PendingUploadCard(
    item: PendingEvidenceUpload,
    onDeleteClick: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CecyteAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = File(item.localImagePath),
                contentDescription = stringResource(R.string.cd_evidence_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPhotoClick(item.localImagePath) }
            )
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CecytePendingBg,
                    border = BorderStroke(1.dp, CecyteAmber.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "En cola offline • Se subirá al conectar",
                        style = MaterialTheme.typography.labelSmall,
                        color = CecytePendingText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Fecha: ${item.fecha}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                if (item.descripcion.isNotBlank()) {
                    Text(
                        text = item.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_pending_${item.localId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar pendiente",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EvidenciaCard(
    evidencia: Evidencia,
    onPhotoClick: (String) -> Unit
) {
    val accentColor: Color
    val badgeBg: Color
    val badgeText: Color
    val statusLabel: String
    val statusIcon = when (evidencia.estado) {
        EvidenciaEstado.APROBADA -> {
            accentColor = CecyteApproved
            badgeBg = CecyteApprovedBg
            badgeText = CecyteApprovedText
            statusLabel = "Recibida (+${evidencia.horasAsignadas} hrs)"
            Icons.Rounded.CheckCircle
        }
        EvidenciaEstado.RECHAZADA -> {
            accentColor = CecyteRejected
            badgeBg = CecyteRejectedBg
            badgeText = CecyteRejectedText
            statusLabel = "Foto No Válida - Subir otra"
            Icons.Rounded.ErrorOutline
        }
        EvidenciaEstado.PENDIENTE -> {
            accentColor = CecytePending
            badgeBg = CecytePendingBg
            badgeText = CecytePendingText
            statusLabel = "Pendiente de revisión"
            Icons.Rounded.Schedule
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("evidence_card_${evidencia.id}")
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Fecha: ${evidencia.fecha}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = badgeText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeText
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (evidencia.foto.isNotBlank()) {
                        AsyncImage(
                            model = evidencia.foto,
                            contentDescription = stringResource(R.string.cd_evidence_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onPhotoClick(evidencia.foto) }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = evidencia.descripcion.ifBlank { "Sin descripción adicional." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (evidencia.observaciones.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Observaciones del Asesor (${evidencia.evaluadoPor.ifBlank { "Administración" }}):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = evidencia.observaciones,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FullscreenPhotoDialog(
    photoModel: Any,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = photoModel,
                contentDescription = stringResource(R.string.cd_evidence_photo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 36.dp, end = 16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = Color.White
                )
            }
        }
    }
}

fun formatTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "MX"))
    return fmt.format(Date(timestamp))
}
