package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.NotificationHelper
import com.example.ui.AppDestination
import com.example.ui.PortalViewModel
import com.example.ui.components.CecyteTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.UploadEvidenceScreen
import com.example.ui.theme.CecyteEmerald
import com.example.ui.theme.CecytePortalTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PortalViewModel by viewModels {
        PortalViewModel.Factory((application as CecyteApp).container.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ALERTS, false) == true) {
            viewModel.navigateTo(AppDestination.ALERTS)
        }

        setContent {
            CecytePortalTheme {
                PortalRootScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ALERTS, false)) {
            viewModel.navigateTo(AppDestination.ALERTS)
        }
    }
}

@Composable
private fun PortalRootScreen(viewModel: PortalViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var askedNotificationOnce by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(uiState.activeStudentId) {
        if (!uiState.activeStudentId.isNullOrBlank() &&
            !askedNotificationOnce &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            askedNotificationOnce = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.logout_title)) },
            text = { Text(stringResource(R.string.logout_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    }
                ) {
                    Text("Salir", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val isLoggedIn = !uiState.activeStudentId.isNullOrBlank()
    val showBack = isLoggedIn && uiState.activeDestination != AppDestination.DASHBOARD
    val customTitle = when {
        !isLoggedIn -> null
        uiState.activeDestination == AppDestination.UPLOAD -> stringResource(R.string.upload_title)
        uiState.activeDestination == AppDestination.ALERTS -> stringResource(R.string.notifications_title)
        else -> null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CecyteTopBar(
                    isLoggedIn = isLoggedIn,
                    showBack = showBack,
                    screenTitle = customTitle,
                    isOnline = uiState.isOnline,
                    isSyncing = uiState.isSyncing,
                    unreadAlerts = uiState.unreadNotificationCount,
                    onBackClick = { viewModel.navigateTo(AppDestination.DASHBOARD) },
                    onRefreshClick = { viewModel.syncNow(silent = false) },
                    onAlertsClick = { viewModel.navigateTo(AppDestination.ALERTS) },
                    onLogoutClick = { showLogoutDialog = true }
                )
            },
            floatingActionButton = {
                if (isLoggedIn &&
                    uiState.activeDestination == AppDestination.DASHBOARD &&
                    !isExpandedWidth
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.navigateTo(AppDestination.UPLOAD) },
                        containerColor = CecyteEmerald,
                        contentColor = Color.White,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = null
                            )
                        },
                        text = {
                            Text(
                                text = "Subir Evidencia",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("fab_upload_evidence")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    uiState.isInitializing -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CecyteEmerald)
                        }
                    }

                    !isLoggedIn -> {
                        AuthScreen(
                            uiState = uiState,
                            onSwitchMode = viewModel::switchAuthMode,
                            onLogin = viewModel::login,
                            onRegister = viewModel::register
                        )
                    }

                    uiState.activeDestination == AppDestination.UPLOAD -> {
                        UploadEvidenceScreen(
                            isOnline = uiState.isOnline,
                            isSubmitting = uiState.isSubmittingEvidence,
                            submittedEvent = viewModel.evidenceSubmittedEvent,
                            onSubmit = viewModel::submitEvidence,
                            onBack = { viewModel.navigateTo(AppDestination.DASHBOARD) }
                        )
                    }

                    uiState.activeDestination == AppDestination.ALERTS -> {
                        NotificationsScreen(
                            uiState = uiState,
                            onToggleNotifications = viewModel::setNotificationsEnabled,
                            onToggleBackgroundSync = viewModel::setDailyReminderEnabled,
                            onSendTestAlert = viewModel::sendTestNotification,
                            onMarkAllRead = viewModel::markAllNotificationsRead,
                            onMarkRead = viewModel::markNotificationRead,
                            onClearAll = viewModel::clearNotifications,
                            onBack = { viewModel.navigateTo(AppDestination.DASHBOARD) }
                        )
                    }

                    else -> {
                        DashboardScreen(
                            uiState = uiState,
                            submittedEvent = viewModel.evidenceSubmittedEvent,
                            onSelectFilter = viewModel::selectFilter,
                            onOpenUploadScreen = { viewModel.navigateTo(AppDestination.UPLOAD) },
                            onSubmitEvidence = viewModel::submitEvidence,
                            onSyncNow = { viewModel.syncNow(silent = false) },
                            onDeletePending = viewModel::deletePendingUpload
                        )
                    }
                }
            }
        }
    }
}
