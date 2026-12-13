package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AlertNotification
import com.example.data.model.Alumno
import com.example.data.model.Evidencia
import com.example.data.model.EvidenciaEstado
import com.example.data.model.NotificationType
import com.example.data.model.PendingEvidenceUpload

@Entity(tableName = "cached_students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val nombreCompleto: String,
    val grado: String,
    val seccion: String,
    val correo: String,
    val fotoPerfil: String,
    val lastSyncedAt: Long
) {
    fun toDomain() = Alumno(
        id = id,
        nombre = nombre,
        apellidoPaterno = apellidoPaterno,
        apellidoMaterno = apellidoMaterno,
        nombreCompleto = nombreCompleto,
        grado = grado,
        seccion = seccion,
        correo = correo,
        fotoPerfil = fotoPerfil
    )

    companion object {
        fun fromDomain(al: Alumno, syncedAt: Long) = StudentEntity(
            id = al.id,
            nombre = al.nombre,
            apellidoPaterno = al.apellidoPaterno,
            apellidoMaterno = al.apellidoMaterno,
            nombreCompleto = al.nombreCompleto,
            grado = al.grado,
            seccion = al.seccion,
            correo = al.correo,
            fotoPerfil = al.fotoPerfil,
            lastSyncedAt = syncedAt
        )
    }
}

@Entity(tableName = "cached_evidences")
data class EvidenceEntity(
    @PrimaryKey val id: String,
    val alumnoId: String,
    val fecha: String,
    val descripcion: String,
    val foto: String,
    val estado: String,
    val horasAsignadas: Int,
    val observaciones: String,
    val evaluadoPor: String,
    val timestamp: Long
) {
    fun toDomain() = Evidencia(
        id = id,
        alumnoId = alumnoId,
        fecha = fecha,
        descripcion = descripcion,
        foto = foto,
        estado = EvidenciaEstado.fromRaw(estado),
        horasAsignadas = horasAsignadas,
        observaciones = observaciones,
        evaluadoPor = evaluadoPor,
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(ev: Evidencia) = EvidenceEntity(
            id = ev.id,
            alumnoId = ev.alumnoId,
            fecha = ev.fecha,
            descripcion = ev.descripcion,
            foto = ev.foto,
            estado = ev.estado.raw,
            horasAsignadas = ev.horasAsignadas,
            observaciones = ev.observaciones,
            evaluadoPor = ev.evaluadoPor,
            timestamp = ev.timestamp
        )
    }
}

@Entity(tableName = "pending_uploads")
data class PendingUploadEntity(
    @PrimaryKey val localId: String,
    val alumnoId: String,
    val fecha: String,
    val descripcion: String,
    val localImagePath: String,
    val createdAt: Long,
    val retryCount: Int = 0,
    val lastError: String? = null
) {
    fun toDomain() = PendingEvidenceUpload(
        localId = localId,
        alumnoId = alumnoId,
        fecha = fecha,
        descripcion = descripcion,
        localImagePath = localImagePath,
        createdAt = createdAt,
        retryCount = retryCount,
        lastError = lastError
    )
}

@Entity(tableName = "alert_notifications")
data class AlertNotificationEntity(
    @PrimaryKey val id: String,
    val alumnoId: String,
    val title: String,
    val message: String,
    val type: String,
    val createdAt: Long,
    val isRead: Boolean,
    val relatedEvidenceId: String? = null
) {
    fun toDomain() = AlertNotification(
        id = id,
        alumnoId = alumnoId,
        title = title,
        message = message,
        type = runCatching { NotificationType.valueOf(type) }.getOrDefault(NotificationType.REMINDER),
        createdAt = createdAt,
        isRead = isRead,
        relatedEvidenceId = relatedEvidenceId
    )

    companion object {
        fun fromDomain(n: AlertNotification) = AlertNotificationEntity(
            id = n.id,
            alumnoId = n.alumnoId,
            title = n.title,
            message = n.message,
            type = n.type.name,
            createdAt = n.createdAt,
            isRead = n.isRead,
            relatedEvidenceId = n.relatedEvidenceId
        )
    }
}
