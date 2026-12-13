package com.example.data.model

data class Alumno(
    val id: String,
    val nombre: String,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val nombreCompleto: String,
    val grado: String,
    val seccion: String,
    val correo: String,
    val fotoPerfil: String = ""
) {
    val iniciales: String
        get() {
            val i1 = nombre.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
            val i2 = apellidoPaterno.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
            return (i1 + i2).ifEmpty { "AL" }
        }
}

enum class EvidenciaEstado(val raw: String) {
    PENDIENTE("pendiente"),
    APROBADA("aprobada"),
    RECHAZADA("rechazada");

    companion object {
        fun fromRaw(raw: String?): EvidenciaEstado {
            return entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: PENDIENTE
        }
    }
}

data class Evidencia(
    val id: String,
    val alumnoId: String,
    val fecha: String,
    val descripcion: String,
    val foto: String,
    val estado: EvidenciaEstado,
    val horasAsignadas: Int,
    val observaciones: String,
    val evaluadoPor: String,
    val timestamp: Long
)

data class PendingEvidenceUpload(
    val localId: String,
    val alumnoId: String,
    val fecha: String,
    val descripcion: String,
    val localImagePath: String,
    val createdAt: Long,
    val retryCount: Int = 0,
    val lastError: String? = null
)

enum class NotificationType {
    APPROVED,
    REJECTED,
    MILESTONE,
    OFFLINE_SYNC,
    REMINDER
}

data class AlertNotification(
    val id: String,
    val alumnoId: String,
    val title: String,
    val message: String,
    val type: NotificationType,
    val createdAt: Long,
    val isRead: Boolean,
    val relatedEvidenceId: String? = null
)

data class CloudDb(
    val alumnos: MutableMap<String, Alumno>,
    val evidencias: MutableList<Evidencia>
)

object PortalUrlHelper {
    private val ibbPrefixRegex = Regex("^https://i\\.ibb\\.co/", RegexOption.IGNORE_CASE)

    fun expandirFotoURL(f: String?): String {
        if (f.isNullOrBlank()) return ""
        return if (f.startsWith("http", ignoreCase = true)) f else "https://i.ibb.co/$f"
    }

    fun acortarFotoURL(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return url.replace(ibbPrefixRegex, "")
    }
}
