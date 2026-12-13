package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AlertNotificationEntity
import com.example.data.local.EvidenceEntity
import com.example.data.local.PendingUploadEntity
import com.example.data.local.PortalDao
import com.example.data.local.SessionPreferences
import com.example.data.local.StudentEntity
import com.example.data.media.ImageCompressor
import com.example.data.model.AlertNotification
import com.example.data.model.Alumno
import com.example.data.model.CloudDb
import com.example.data.model.Evidencia
import com.example.data.model.EvidenciaEstado
import com.example.data.model.NotificationType
import com.example.data.model.PendingEvidenceUpload
import com.example.data.remote.CloudPortalClient
import com.example.data.remote.MissingApiKeysException
import com.example.notifications.NotificationHelper
import com.example.util.NetworkMonitor
import com.example.worker.SyncWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID
import kotlin.math.abs

sealed interface LoginResult {
    data class Success(val alumno: Alumno) : LoginResult
    data class NotRegistered(val correo: String, val nombreOpcional: String) : LoginResult
    data class Error(val message: String, val isMissingKeys: Boolean = false) : LoginResult
}

sealed interface RegisterResult {
    data class Created(val alumno: Alumno) : RegisterResult
    data class ExistingAccountLoggedIn(val alumno: Alumno) : RegisterResult
    data class Error(val message: String, val isMissingKeys: Boolean = false) : RegisterResult
}

sealed interface SubmitEvidenceOutcome {
    data object UploadedOnline : SubmitEvidenceOutcome
    data object QueuedOffline : SubmitEvidenceOutcome
    data class Error(val message: String, val isMissingKeys: Boolean = false) : SubmitEvidenceOutcome
}

data class SyncOutcome(
    val syncedFromCloud: Boolean,
    val uploadedQueueCount: Int,
    val newAlertsCount: Int,
    val errorMessage: String? = null,
    val isMissingKeys: Boolean = false
)

class ServicioSocialRepository(
    private val context: Context,
    private val cloudClient: CloudPortalClient,
    private val dao: PortalDao,
    private val prefs: SessionPreferences,
    private val imageCompressor: ImageCompressor,
    private val notificationHelper: NotificationHelper,
    private val networkMonitor: NetworkMonitor
) {
    val activeStudentIdFlow: Flow<String?> = prefs.activeStudentIdFlow
    val notificationsEnabledFlow: Flow<Boolean> = prefs.notificationsEnabledFlow
    val dailyReminderEnabledFlow: Flow<Boolean> = prefs.dailyReminderEnabledFlow
    val lastSyncTimestampFlow: Flow<Long> = prefs.lastSyncTimestampFlow
    val isOnlineFlow: Flow<Boolean> = networkMonitor.isOnline

    fun hasConfiguredKeys(): Boolean = cloudClient.hasConfiguredKeys()

    fun observeStudent(studentId: String): Flow<Alumno?> =
        dao.observeStudent(studentId).map { it?.toDomain() }

    fun observeEvidences(studentId: String): Flow<List<Evidencia>> =
        dao.observeEvidences(studentId).map { list -> list.map { it.toDomain() } }

    fun observePendingUploads(studentId: String): Flow<List<PendingEvidenceUpload>> =
        dao.observePendingUploads(studentId).map { list -> list.map { it.toDomain() } }

    fun observeNotifications(studentId: String): Flow<List<AlertNotification>> =
        dao.observeNotifications(studentId).map { list -> list.map { it.toDomain() } }

    fun observeUnreadNotificationCount(studentId: String): Flow<Int> =
        dao.observeUnreadNotificationCount(studentId)

    suspend fun getActiveStudentId(): String? = prefs.getActiveStudentId()

    suspend fun login(correo: String, nombreOpcional: String): LoginResult {
        val cleanEmail = correo.trim().lowercase()
        val cleanName = nombreOpcional.trim()
        return try {
            val db = cloudClient.fetchCloudDb()
            val found = db.alumnos.values.firstOrNull {
                it.correo.trim().equals(cleanEmail, ignoreCase = true)
            }
            if (found == null) {
                LoginResult.NotRegistered(cleanEmail, cleanName)
            } else {
                persistLoggedInStudent(found, db)
                LoginResult.Success(found)
            }
        } catch (e: MissingApiKeysException) {
            LoginResult.Error(e.message ?: "Faltan claves de API.", isMissingKeys = true)
        } catch (e: Exception) {
            LoginResult.Error("No se pudo verificar la cuenta. Revisa tu conexión a internet.")
        }
    }

    suspend fun register(
        nombre: String,
        apellidoPaterno: String,
        apellidoMaterno: String,
        grado: String,
        seccion: String,
        correo: String
    ): RegisterResult {
        val cleanNombre = nombre.trim()
        val cleanApPat = apellidoPaterno.trim()
        val cleanApMat = apellidoMaterno.trim()
        val cleanCorreo = correo.trim().lowercase()

        return try {
            val db = cloudClient.fetchCloudDb()
            val existing = db.alumnos.values.firstOrNull {
                it.correo.trim().equals(cleanCorreo, ignoreCase = true)
            }
            if (existing != null) {
                persistLoggedInStudent(existing, db)
                return RegisterResult.ExistingAccountLoggedIn(existing)
            }

            val nombreCompleto = "$cleanNombre $cleanApPat $cleanApMat".trim()
            val randomSuffix = (1..3).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")
            val alumnoId = "al_" + System.currentTimeMillis().toString(36) + randomSuffix

            val newAlumno = Alumno(
                id = alumnoId,
                nombre = cleanNombre,
                apellidoPaterno = cleanApPat,
                apellidoMaterno = cleanApMat,
                nombreCompleto = nombreCompleto,
                grado = grado,
                seccion = seccion,
                correo = cleanCorreo,
                fotoPerfil = ""
            )

            db.alumnos[alumnoId] = newAlumno
            cloudClient.saveCloudDb(db)
            persistLoggedInStudent(newAlumno, db)
            RegisterResult.Created(newAlumno)
        } catch (e: MissingApiKeysException) {
            RegisterResult.Error(e.message ?: "Faltan claves de API.", isMissingKeys = true)
        } catch (e: Exception) {
            RegisterResult.Error("Error al crear la cuenta. Intenta de nuevo.")
        }
    }

    private suspend fun persistLoggedInStudent(alumno: Alumno, db: CloudDb) {
        val now = System.currentTimeMillis()
        prefs.setActiveStudentId(alumno.id)
        prefs.updateLastSyncTimestamp(now)

        val studentEvidences = db.evidencias
            .filter { it.alumnoId == alumno.id }
            .sortedByDescending { it.timestamp }
        dao.replaceStudentSnapshot(
            StudentEntity.fromDomain(alumno, now),
            studentEvidences.map { EvidenceEntity.fromDomain(it) }
        )

        val approvedHours = studentEvidences
            .filter { it.estado == EvidenciaEstado.APROBADA }
            .sumOf { it.horasAsignadas }
        prefs.setLastMilestoneHours(highestMilestoneFor(approvedHours))

        dao.insertNotificationIfNew(
            AlertNotificationEntity(
                id = "welcome_${alumno.id}",
                alumnoId = alumno.id,
                title = "Bienvenido(a) al Portal CECyTEC",
                message = "Tus datos están guardados localmente para consulta offline. Meta: 480 horas de Servicio Social.",
                type = NotificationType.REMINDER.name,
                createdAt = now,
                isRead = false
            )
        )

        SyncWorker.schedulePeriodicSync(context)
    }

    suspend fun syncStudentData(
        studentId: String,
        notifyChanges: Boolean = true
    ): SyncOutcome {
        if (!cloudClient.hasConfiguredKeys()) {
            return SyncOutcome(
                syncedFromCloud = false,
                uploadedQueueCount = 0,
                newAlertsCount = 0,
                errorMessage = "Configura JSONBIN_MASTER_KEY e IMGBB_API_KEY en AI Studio Secrets.",
                isMissingKeys = true
            )
        }

        val notificationsEnabled = prefs.isNotificationsEnabled()
        var uploadedCount = 0
        var newAlertsCount = 0

        return try {
            // 1. Flush offline upload queue first
            uploadedCount = flushPendingUploadsInternal(
                filterStudentId = studentId,
                notify = notifyChanges && notificationsEnabled
            )

            // 2. Fetch fresh cloud snapshot
            val db = cloudClient.fetchCloudDb()
            val cloudStudent = db.alumnos[studentId]
            if (cloudStudent == null) {
                return SyncOutcome(
                    syncedFromCloud = false,
                    uploadedQueueCount = uploadedCount,
                    newAlertsCount = 0,
                    errorMessage = "Tu cuenta ya no aparece en el portal."
                )
            }

            val previousEvidences = dao.getEvidencesOnce(studentId).associateBy { it.id }
            val freshEvidences = db.evidencias
                .filter { it.alumnoId == studentId }
                .sortedByDescending { it.timestamp }

            // 3. Detect status changes & trigger notifications
            if (previousEvidences.isNotEmpty()) {
                for (ev in freshEvidences) {
                    val prev = previousEvidences[ev.id]
                    if (prev != null && prev.estado != ev.estado.raw) {
                        when (ev.estado) {
                            EvidenciaEstado.APROBADA -> {
                                val title = "¡Evidencia aprobada! (+${ev.horasAsignadas} hrs)"
                                val msg = "Tu actividad del ${ev.fecha} fue validada" +
                                    if (ev.evaluadoPor.isNotBlank()) " por ${ev.evaluadoPor}." else "."
                                recordAndNotify(
                                    id = "eval_ok_${ev.id}_${ev.timestamp}",
                                    alumnoId = studentId,
                                    title = title,
                                    message = msg,
                                    type = NotificationType.APPROVED,
                                    channelId = NotificationHelper.CHANNEL_EVALUATIONS,
                                    relatedEvidenceId = ev.id,
                                    sendPush = notifyChanges && notificationsEnabled
                                )
                                newAlertsCount++
                            }

                            EvidenciaEstado.RECHAZADA -> {
                                val title = "Evidencia marcada como NO VÁLIDA"
                                val reason = ev.observaciones.ifBlank {
                                    "La fotografía no cumple con los requisitos."
                                }
                                val msg = "Actividad del ${ev.fecha}: $reason Sube una nueva foto."
                                recordAndNotify(
                                    id = "eval_rej_${ev.id}_${ev.timestamp}",
                                    alumnoId = studentId,
                                    title = title,
                                    message = msg,
                                    type = NotificationType.REJECTED,
                                    channelId = NotificationHelper.CHANNEL_EVALUATIONS,
                                    relatedEvidenceId = ev.id,
                                    sendPush = notifyChanges && notificationsEnabled
                                )
                                newAlertsCount++
                            }

                            EvidenciaEstado.PENDIENTE -> Unit
                        }
                    }
                }
            }

            // 4. Check hours milestone progress (120, 240, 360, 480)
            val approvedHours = freshEvidences
                .filter { it.estado == EvidenciaEstado.APROBADA }
                .sumOf { it.horasAsignadas }
            val currentMilestone = highestMilestoneFor(approvedHours)
            val previousMilestone = prefs.getLastMilestoneHours()
            if (currentMilestone > previousMilestone) {
                prefs.setLastMilestoneHours(currentMilestone)
                val title = if (currentMilestone >= 480) {
                    "¡Meta de 480 horas completada!"
                } else {
                    "¡Alcanzaste $currentMilestone horas!"
                }
                val msg = if (currentMilestone >= 480) {
                    "Has cumplido el 100% de tu Servicio Social. Acércate con tu asesor para concluir el trámite."
                } else {
                    "Llevas $approvedHours de 480 horas aprobadas. ¡Sigue así!"
                }
                recordAndNotify(
                    id = "milestone_${studentId}_$currentMilestone",
                    alumnoId = studentId,
                    title = title,
                    message = msg,
                    type = NotificationType.MILESTONE,
                    channelId = NotificationHelper.CHANNEL_ALERTS,
                    relatedEvidenceId = null,
                    sendPush = notifyChanges && notificationsEnabled
                )
                newAlertsCount++
            }

            // 5. Save snapshot to Room
            val now = System.currentTimeMillis()
            dao.replaceStudentSnapshot(
                StudentEntity.fromDomain(cloudStudent, now),
                freshEvidences.map { EvidenceEntity.fromDomain(it) }
            )
            prefs.updateLastSyncTimestamp(now)

            SyncOutcome(
                syncedFromCloud = true,
                uploadedQueueCount = uploadedCount,
                newAlertsCount = newAlertsCount
            )
        } catch (e: MissingApiKeysException) {
            SyncOutcome(
                syncedFromCloud = false,
                uploadedQueueCount = uploadedCount,
                newAlertsCount = newAlertsCount,
                errorMessage = e.message,
                isMissingKeys = true
            )
        } catch (e: Exception) {
            SyncOutcome(
                syncedFromCloud = false,
                uploadedQueueCount = uploadedCount,
                newAlertsCount = newAlertsCount,
                errorMessage = "Sin conexión. Mostrando información guardada localmente."
            )
        }
    }

    suspend fun submitEvidence(
        studentId: String,
        fecha: String,
        descripcion: String,
        imageUri: Uri
    ): SubmitEvidenceOutcome {
        val compressedFile = try {
            imageCompressor.compressToLocalFile(imageUri)
        } catch (e: Exception) {
            return SubmitEvidenceOutcome.Error(
                e.message ?: "No se pudo procesar la fotografía."
            )
        }

        val cleanDesc = descripcion.trim()
        val isOnline = networkMonitor.checkCurrentConnectivity()

        if (!isOnline) {
            queueOfflineUpload(studentId, fecha, cleanDesc, compressedFile)
            return SubmitEvidenceOutcome.QueuedOffline
        }

        return try {
            val imageUrl = cloudClient.uploadImageToImgBb(compressedFile)
            val db = cloudClient.fetchCloudDb()
            val newEvidence = Evidencia(
                id = "ev_" + System.currentTimeMillis().toString(36),
                alumnoId = studentId,
                fecha = fecha,
                descripcion = cleanDesc,
                foto = imageUrl,
                estado = EvidenciaEstado.PENDIENTE,
                horasAsignadas = 0,
                observaciones = "",
                evaluadoPor = "",
                timestamp = System.currentTimeMillis()
            )
            db.evidencias.add(newEvidence)
            cloudClient.saveCloudDb(db)

            runCatching { compressedFile.delete() }

            val now = System.currentTimeMillis()
            val student = db.alumnos[studentId]
            if (student != null) {
                val studentEvidences = db.evidencias
                    .filter { it.alumnoId == studentId }
                    .sortedByDescending { it.timestamp }
                dao.replaceStudentSnapshot(
                    StudentEntity.fromDomain(student, now),
                    studentEvidences.map { EvidenceEntity.fromDomain(it) }
                )
            }
            prefs.updateLastSyncTimestamp(now)
            SubmitEvidenceOutcome.UploadedOnline
        } catch (e: MissingApiKeysException) {
            runCatching { compressedFile.delete() }
            SubmitEvidenceOutcome.Error(e.message ?: "Faltan claves de API.", isMissingKeys = true)
        } catch (e: Exception) {
            // Automatic offline fallback if upload fails due to transient connectivity drop
            queueOfflineUpload(studentId, fecha, cleanDesc, compressedFile)
            SubmitEvidenceOutcome.QueuedOffline
        }
    }

    private suspend fun queueOfflineUpload(
        studentId: String,
        fecha: String,
        descripcion: String,
        compressedFile: File
    ) {
        val entity = PendingUploadEntity(
            localId = "offline_${UUID.randomUUID()}",
            alumnoId = studentId,
            fecha = fecha,
            descripcion = descripcion,
            localImagePath = compressedFile.absolutePath,
            createdAt = System.currentTimeMillis()
        )
        dao.insertPendingUpload(entity)
        SyncWorker.enqueueImmediateSync(context)
    }

    suspend fun flushAllPendingUploadsForWorker(): Int {
        val notificationsEnabled = prefs.isNotificationsEnabled()
        return flushPendingUploadsInternal(filterStudentId = null, notify = notificationsEnabled)
    }

    private suspend fun flushPendingUploadsInternal(
        filterStudentId: String?,
        notify: Boolean
    ): Int {
        if (!cloudClient.hasConfiguredKeys()) return 0
        val allPending = dao.getAllPendingUploadsOnce()
        val items = if (filterStudentId != null) {
            allPending.filter { it.alumnoId == filterStudentId }
        } else {
            allPending
        }
        if (items.isEmpty()) return 0

        var uploaded = 0
        for (item in items) {
            val file = File(item.localImagePath)
            if (!file.exists()) {
                dao.deletePendingUpload(item.localId)
                continue
            }
            try {
                val imageUrl = cloudClient.uploadImageToImgBb(file)
                val db = cloudClient.fetchCloudDb()
                val newEvidence = Evidencia(
                    id = "ev_" + System.currentTimeMillis().toString(36),
                    alumnoId = item.alumnoId,
                    fecha = item.fecha,
                    descripcion = item.descripcion,
                    foto = imageUrl,
                    estado = EvidenciaEstado.PENDIENTE,
                    horasAsignadas = 0,
                    observaciones = "",
                    evaluadoPor = "",
                    timestamp = System.currentTimeMillis()
                )
                db.evidencias.add(newEvidence)
                cloudClient.saveCloudDb(db)

                dao.deletePendingUpload(item.localId)
                runCatching { file.delete() }
                uploaded++

                recordAndNotify(
                    id = "offline_sync_${item.localId}",
                    alumnoId = item.alumnoId,
                    title = "Evidencia offline sincronizada",
                    message = "Tu evidencia del ${item.fecha} se subió al portal al recuperar conexión.",
                    type = NotificationType.OFFLINE_SYNC,
                    channelId = NotificationHelper.CHANNEL_ALERTS,
                    relatedEvidenceId = newEvidence.id,
                    sendPush = notify
                )
            } catch (e: Exception) {
                dao.markPendingUploadFailed(item.localId, e.message ?: "Error de red")
            }
        }
        return uploaded
    }

    suspend fun deletePendingUpload(localId: String, localImagePath: String) {
        dao.deletePendingUpload(localId)
        runCatching { File(localImagePath).delete() }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        prefs.setNotificationsEnabled(enabled)
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        prefs.setDailyReminderEnabled(enabled)
        if (enabled) {
            SyncWorker.schedulePeriodicSync(context)
        }
    }

    suspend fun sendTestAlertNotification(studentId: String) {
        val now = System.currentTimeMillis()
        val evidences = dao.getEvidencesOnce(studentId)
        val approvedHours = evidences
            .filter { it.estado == EvidenciaEstado.APROBADA.raw }
            .sumOf { it.horasAsignadas }
        val remaining = (480 - approvedHours).coerceAtLeast(0)

        recordAndNotify(
            id = "test_alert_$now",
            alumnoId = studentId,
            title = "Recordatorio de Servicio Social",
            message = "Llevas $approvedHours horas cumplidas y te faltan $remaining horas para completar tu meta de 480 hrs.",
            type = NotificationType.REMINDER,
            channelId = NotificationHelper.CHANNEL_ALERTS,
            relatedEvidenceId = null,
            sendPush = true
        )
    }

    suspend fun markAllNotificationsRead(studentId: String) = dao.markAllNotificationsRead(studentId)

    suspend fun markNotificationRead(id: String) = dao.markNotificationRead(id)

    suspend fun clearNotifications(studentId: String) = dao.clearNotifications(studentId)

    suspend fun logout() {
        prefs.setActiveStudentId(null)
    }

    private suspend fun recordAndNotify(
        id: String,
        alumnoId: String,
        title: String,
        message: String,
        type: NotificationType,
        channelId: String,
        relatedEvidenceId: String?,
        sendPush: Boolean
    ) {
        val now = System.currentTimeMillis()
        dao.insertNotificationIfNew(
            AlertNotificationEntity(
                id = id,
                alumnoId = alumnoId,
                title = title,
                message = message,
                type = type.name,
                createdAt = now,
                isRead = false,
                relatedEvidenceId = relatedEvidenceId
            )
        )
        if (sendPush) {
            notificationHelper.showNotification(
                notificationId = abs(id.hashCode()),
                channelId = channelId,
                title = title,
                message = message,
                highPriority = channelId == NotificationHelper.CHANNEL_EVALUATIONS
            )
        }
    }

    private fun highestMilestoneFor(hours: Int): Int {
        return when {
            hours >= 480 -> 480
            hours >= 360 -> 360
            hours >= 240 -> 240
            hours >= 120 -> 120
            else -> 0
        }
    }
}
