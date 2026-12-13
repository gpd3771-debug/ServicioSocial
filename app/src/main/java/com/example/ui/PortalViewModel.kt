package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AlertNotification
import com.example.data.model.Alumno
import com.example.data.model.Evidencia
import com.example.data.model.EvidenciaEstado
import com.example.data.model.PendingEvidenceUpload
import com.example.data.repository.LoginResult
import com.example.data.repository.RegisterResult
import com.example.data.repository.ServicioSocialRepository
import com.example.data.repository.SubmitEvidenceOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER
}

enum class AppDestination {
    DASHBOARD,
    UPLOAD,
    ALERTS
}

enum class EvidenceFilter(val label: String) {
    ALL("Todas"),
    APPROVED("Aprobadas"),
    PENDING("Pendientes"),
    REJECTED("Rechazadas")
}

data class PortalUiState(
    val isInitializing: Boolean = true,
    val activeStudentId: String? = null,
    val student: Alumno? = null,
    val evidences: List<Evidencia> = emptyList(),
    val pendingUploads: List<PendingEvidenceUpload> = emptyList(),
    val notifications: List<AlertNotification> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val lastSyncTimestamp: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = true,
    val hasConfiguredApiKeys: Boolean = true,
    val authMode: AuthMode = AuthMode.LOGIN,
    val authLoading: Boolean = false,
    val redirectedFromLogin: Boolean = false,
    val prefillEmail: String = "",
    val prefillName: String = "",
    val isSubmittingEvidence: Boolean = false,
    val selectedFilter: EvidenceFilter = EvidenceFilter.ALL,
    val activeDestination: AppDestination = AppDestination.DASHBOARD
) {
    val approvedHours: Int
        get() = evidences
            .filter { it.estado == EvidenciaEstado.APROBADA }
            .sumOf { it.horasAsignadas }

    val remainingHours: Int
        get() = (META_HORAS - approvedHours).coerceAtLeast(0)

    val progressPercent: Int
        get() = ((approvedHours * 100f) / META_HORAS).toInt().coerceIn(0, 100)

    val rejectedEvidences: List<Evidencia>
        get() = evidences.filter { it.estado == EvidenciaEstado.RECHAZADA }

    val filteredEvidences: List<Evidencia>
        get() = when (selectedFilter) {
            EvidenceFilter.ALL -> evidences
            EvidenceFilter.APPROVED -> evidences.filter { it.estado == EvidenciaEstado.APROBADA }
            EvidenceFilter.PENDING -> evidences.filter { it.estado == EvidenciaEstado.PENDIENTE }
            EvidenceFilter.REJECTED -> evidences.filter { it.estado == EvidenciaEstado.RECHAZADA }
        }

    companion object {
        const val META_HORAS = 480
    }
}

private data class LocalScreenControls(
    val isSyncing: Boolean = false,
    val authMode: AuthMode = AuthMode.LOGIN,
    val authLoading: Boolean = false,
    val redirectedFromLogin: Boolean = false,
    val prefillEmail: String = "",
    val prefillName: String = "",
    val isSubmittingEvidence: Boolean = false,
    val selectedFilter: EvidenceFilter = EvidenceFilter.ALL,
    val activeDestination: AppDestination = AppDestination.DASHBOARD
)

@OptIn(ExperimentalCoroutinesApi::class)
class PortalViewModel(
    private val repository: ServicioSocialRepository
) : ViewModel() {

    private val controls = MutableStateFlow(LocalScreenControls())
    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _evidenceSubmittedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val evidenceSubmittedEvent: SharedFlow<Unit> = _evidenceSubmittedEvent.asSharedFlow()

    private var autoRefreshJob: Job? = null
    private var previouslyOnline: Boolean? = null

    private val studentDataFlow = repository.activeStudentIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) {
            flowOf(StudentScopedData(activeId = null))
        } else {
            combine(
                repository.observeStudent(id),
                repository.observeEvidences(id),
                repository.observePendingUploads(id),
                repository.observeNotifications(id),
                repository.observeUnreadNotificationCount(id)
            ) { student, evidences, pending, alerts, unread ->
                StudentScopedData(
                    activeId = id,
                    student = student,
                    evidences = evidences,
                    pendingUploads = pending,
                    notifications = alerts,
                    unreadCount = unread
                )
            }
        }
    }

    private val prefsFlow = combine(
        repository.isOnlineFlow,
        repository.lastSyncTimestampFlow,
        repository.notificationsEnabledFlow,
        repository.dailyReminderEnabledFlow
    ) { isOnline, lastSync, notifEnabled, reminderEnabled ->
        SystemPrefsState(isOnline, lastSync, notifEnabled, reminderEnabled)
    }

    val uiState: StateFlow<PortalUiState> = combine(
        studentDataFlow,
        prefsFlow,
        controls
    ) { scoped, prefs, ctrl ->
        PortalUiState(
            isInitializing = false,
            activeStudentId = scoped.activeId,
            student = scoped.student,
            evidences = scoped.evidences,
            pendingUploads = scoped.pendingUploads,
            notifications = scoped.notifications,
            unreadNotificationCount = scoped.unreadCount,
            isOnline = prefs.isOnline,
            isSyncing = ctrl.isSyncing,
            lastSyncTimestamp = prefs.lastSync,
            notificationsEnabled = prefs.notificationsEnabled,
            dailyReminderEnabled = prefs.dailyReminderEnabled,
            hasConfiguredApiKeys = repository.hasConfiguredKeys(),
            authMode = ctrl.authMode,
            authLoading = ctrl.authLoading,
            redirectedFromLogin = ctrl.redirectedFromLogin,
            prefillEmail = ctrl.prefillEmail,
            prefillName = ctrl.prefillName,
            isSubmittingEvidence = ctrl.isSubmittingEvidence,
            selectedFilter = ctrl.selectedFilter,
            activeDestination = ctrl.activeDestination
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PortalUiState(
            isInitializing = true,
            hasConfiguredApiKeys = repository.hasConfiguredKeys()
        )
    )

    init {
        observeConnectivityForAutoSync()
        startAutoRefreshLoop()
    }

    private fun observeConnectivityForAutoSync() {
        viewModelScope.launch {
            repository.isOnlineFlow.collect { isOnline ->
                val wasOnline = previouslyOnline
                previouslyOnline = isOnline
                if (wasOnline == false && isOnline) {
                    val activeId = repository.getActiveStudentId()
                    if (!activeId.isNullOrBlank()) {
                        syncNow(silent = false)
                    }
                }
            }
        }
    }

    private fun startAutoRefreshLoop() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            // Initial sync on startup if already logged in
            delay(400)
            val initialId = repository.getActiveStudentId()
            if (!initialId.isNullOrBlank()) {
                syncNow(silent = true)
            }
            while (isActive) {
                delay(20_000)
                val activeId = repository.getActiveStudentId()
                if (!activeId.isNullOrBlank() && uiState.value.isOnline) {
                    syncNow(silent = true)
                }
            }
        }
    }

    fun switchAuthMode(mode: AuthMode) {
        controls.update {
            it.copy(
                authMode = mode,
                redirectedFromLogin = false
            )
        }
    }

    fun navigateTo(destination: AppDestination) {
        controls.update { it.copy(activeDestination = destination) }
    }

    fun selectFilter(filter: EvidenceFilter) {
        controls.update { it.copy(selectedFilter = filter) }
    }

    fun login(correo: String, nombreOpcional: String) {
        if (controls.value.authLoading) return
        viewModelScope.launch {
            controls.update { it.copy(authLoading = true) }
            when (val result = repository.login(correo, nombreOpcional)) {
                is LoginResult.Success -> {
                    controls.update {
                        it.copy(
                            authLoading = false,
                            redirectedFromLogin = false,
                            activeDestination = AppDestination.DASHBOARD
                        )
                    }
                    _toastMessages.tryEmit("Bienvenido(a) de nuevo, ${result.alumno.nombreCompleto}")
                }

                is LoginResult.NotRegistered -> {
                    controls.update {
                        it.copy(
                            authLoading = false,
                            authMode = AuthMode.REGISTER,
                            redirectedFromLogin = true,
                            prefillEmail = result.correo,
                            prefillName = result.nombreOpcional
                        )
                    }
                    _toastMessages.tryEmit("Usuario no registrado. Por favor crea tu cuenta.")
                }

                is LoginResult.Error -> {
                    controls.update { it.copy(authLoading = false) }
                    _toastMessages.tryEmit(result.message)
                }
            }
        }
    }

    fun register(
        nombre: String,
        apellidoPaterno: String,
        apellidoMaterno: String,
        grado: String,
        seccion: String,
        correo: String
    ) {
        if (controls.value.authLoading) return
        viewModelScope.launch {
            controls.update { it.copy(authLoading = true) }
            when (
                val result = repository.register(
                    nombre = nombre,
                    apellidoPaterno = apellidoPaterno,
                    apellidoMaterno = apellidoMaterno,
                    grado = grado,
                    seccion = seccion,
                    correo = correo
                )
            ) {
                is RegisterResult.Created -> {
                    controls.update {
                        it.copy(
                            authLoading = false,
                            redirectedFromLogin = false,
                            activeDestination = AppDestination.DASHBOARD
                        )
                    }
                    _toastMessages.tryEmit("Cuenta creada con éxito. Bienvenido(a), ${result.alumno.nombreCompleto}")
                }

                is RegisterResult.ExistingAccountLoggedIn -> {
                    controls.update {
                        it.copy(
                            authLoading = false,
                            redirectedFromLogin = false,
                            activeDestination = AppDestination.DASHBOARD
                        )
                    }
                    _toastMessages.tryEmit("Este correo ya tiene cuenta. Sesión iniciada.")
                }

                is RegisterResult.Error -> {
                    controls.update { it.copy(authLoading = false) }
                    _toastMessages.tryEmit(result.message)
                }
            }
        }
    }

    fun syncNow(silent: Boolean = false) {
        val studentId = uiState.value.activeStudentId ?: return
        if (controls.value.isSyncing) return
        viewModelScope.launch {
            controls.update { it.copy(isSyncing = true) }
            val outcome = repository.syncStudentData(studentId, notifyChanges = true)
            controls.update { it.copy(isSyncing = false) }

            if (!silent) {
                when {
                    outcome.syncedFromCloud && outcome.uploadedQueueCount > 0 -> {
                        _toastMessages.tryEmit(
                            "Sincronizado (${outcome.uploadedQueueCount} evidencia(s) pendiente(s) enviada(s))."
                        )
                    }
                    outcome.syncedFromCloud -> {
                        _toastMessages.tryEmit("Datos actualizados desde el portal.")
                    }
                    else -> {
                        _toastMessages.tryEmit(
                            outcome.errorMessage ?: "Modo offline: mostrando caché local."
                        )
                    }
                }
            } else if (outcome.uploadedQueueCount > 0) {
                _toastMessages.tryEmit(
                    "Se subieron ${outcome.uploadedQueueCount} evidencia(s) de la cola offline."
                )
            }
        }
    }

    fun submitEvidence(fecha: String, descripcion: String, imageUri: Uri) {
        val studentId = uiState.value.activeStudentId ?: return
        if (controls.value.isSubmittingEvidence) return
        viewModelScope.launch {
            controls.update { it.copy(isSubmittingEvidence = true) }
            when (val outcome = repository.submitEvidence(studentId, fecha, descripcion, imageUri)) {
                SubmitEvidenceOutcome.UploadedOnline -> {
                    controls.update {
                        it.copy(
                            isSubmittingEvidence = false,
                            activeDestination = AppDestination.DASHBOARD
                        )
                    }
                    _evidenceSubmittedEvent.tryEmit(Unit)
                    _toastMessages.tryEmit("Evidencia comprimida y guardada correctamente.")
                }

                SubmitEvidenceOutcome.QueuedOffline -> {
                    controls.update {
                        it.copy(
                            isSubmittingEvidence = false,
                            activeDestination = AppDestination.DASHBOARD
                        )
                    }
                    _evidenceSubmittedEvent.tryEmit(Unit)
                    _toastMessages.tryEmit("Sin conexión: evidencia guardada offline y en cola de envío.")
                }

                is SubmitEvidenceOutcome.Error -> {
                    controls.update { it.copy(isSubmittingEvidence = false) }
                    _toastMessages.tryEmit(outcome.message)
                }
            }
        }
    }

    fun deletePendingUpload(item: PendingEvidenceUpload) {
        viewModelScope.launch {
            repository.deletePendingUpload(item.localId, item.localImagePath)
            _toastMessages.tryEmit("Evidencia pendiente eliminada de la cola.")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setDailyReminderEnabled(enabled) }
    }

    fun sendTestNotification() {
        val studentId = uiState.value.activeStudentId ?: return
        viewModelScope.launch {
            repository.sendTestAlertNotification(studentId)
            _toastMessages.tryEmit("Aviso de prueba enviado.")
        }
    }

    fun markAllNotificationsRead() {
        val studentId = uiState.value.activeStudentId ?: return
        viewModelScope.launch { repository.markAllNotificationsRead(studentId) }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun clearNotifications() {
        val studentId = uiState.value.activeStudentId ?: return
        viewModelScope.launch { repository.clearNotifications(studentId) }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            controls.update {
                LocalScreenControls(authMode = AuthMode.LOGIN)
            }
            _toastMessages.tryEmit("Sesión cerrada.")
        }
    }

    private data class StudentScopedData(
        val activeId: String?,
        val student: Alumno? = null,
        val evidences: List<Evidencia> = emptyList(),
        val pendingUploads: List<PendingEvidenceUpload> = emptyList(),
        val notifications: List<AlertNotification> = emptyList(),
        val unreadCount: Int = 0
    )

    private data class SystemPrefsState(
        val isOnline: Boolean,
        val lastSync: Long,
        val notificationsEnabled: Boolean,
        val dailyReminderEnabled: Boolean
    )

    class Factory(private val repository: ServicioSocialRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PortalViewModel(repository) as T
        }
    }
}
