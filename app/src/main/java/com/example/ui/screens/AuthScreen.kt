package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AuthMode
import com.example.ui.PortalUiState
import com.example.ui.theme.CecyteAmber
import com.example.ui.theme.CecyteAmberContainer
import com.example.ui.theme.CecyteEmerald
import com.example.ui.theme.CecyteEmeraldDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    uiState: PortalUiState,
    onSwitchMode: (AuthMode) -> Unit,
    onLogin: (correo: String, nombreOpcional: String) -> Unit,
    onRegister: (
        nombre: String,
        apellidoPaterno: String,
        apellidoMaterno: String,
        grado: String,
        seccion: String,
        correo: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var loginCorreo by remember { mutableStateOf("") }
    var loginNombre by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<String?>(null) }

    var regNombre by remember { mutableStateOf("") }
    var regApPat by remember { mutableStateOf("") }
    var regApMat by remember { mutableStateOf("") }
    var regGrado by remember { mutableStateOf("") }
    var regSeccion by remember { mutableStateOf("") }
    var regCorreo by remember { mutableStateOf("") }
    var regError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.prefillEmail, uiState.prefillName, uiState.authMode) {
        if (uiState.authMode == AuthMode.REGISTER && uiState.redirectedFromLogin) {
            if (uiState.prefillEmail.isNotBlank()) regCorreo = uiState.prefillEmail
            if (uiState.prefillName.isNotBlank()) regNombre = uiState.prefillName
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!uiState.hasConfiguredApiKeys) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CecyteAmberContainer,
                    border = BorderStroke(1.dp, CecyteAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = Color(0xFF92400E)
                        )
                        Column {
                            Text(
                                text = "Claves de servicio pendientes",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF78350F)
                            )
                            Text(
                                text = "Configura JSONBIN_MASTER_KEY e IMGBB_API_KEY en el panel Secrets de AI Studio para conectar con el portal escolar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Emerald Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(CecyteEmerald, CecyteEmeraldDark)
                            )
                        )
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.auth_header_title).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.auth_header_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // 2-Tab Selector
                val selectedTab = if (uiState.authMode == AuthMode.LOGIN) 0 else 1
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = CecyteEmerald,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            height = 3.dp,
                            color = CecyteEmerald
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            loginError = null
                            onSwitchMode(AuthMode.LOGIN)
                        },
                        modifier = Modifier.testTag("tab_login"),
                        text = {
                            Text(
                                text = stringResource(R.string.tab_login).uppercase(),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            regError = null
                            onSwitchMode(AuthMode.REGISTER)
                        },
                        modifier = Modifier.testTag("tab_register"),
                        text = {
                            Text(
                                text = stringResource(R.string.tab_register).uppercase(),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }

                AnimatedContent(
                    targetState = uiState.authMode,
                    label = "auth_mode_transition"
                ) { mode ->
                    if (mode == AuthMode.LOGIN) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = loginCorreo,
                                onValueChange = {
                                    loginCorreo = it
                                    loginError = null
                                },
                                label = { Text(stringResource(R.string.label_email_registered)) },
                                placeholder = { Text("alumno@ejemplo.com") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Email, contentDescription = null)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )

                            OutlinedTextField(
                                value = loginNombre,
                                onValueChange = { loginNombre = it },
                                label = { Text(stringResource(R.string.label_name_optional)) },
                                placeholder = { Text("Ej. David") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_name_input")
                            )

                            if (loginError != null) {
                                Text(
                                    text = loginError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Button(
                                onClick = {
                                    val clean = loginCorreo.trim()
                                    if (clean.isEmpty() || !clean.contains("@")) {
                                        loginError = "Ingresa un correo electrónico válido."
                                    } else {
                                        onLogin(clean, loginNombre.trim())
                                    }
                                },
                                enabled = !uiState.authLoading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CecyteEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("login_submit_button")
                            ) {
                                if (uiState.authLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.size(10.dp))
                                    Text(stringResource(R.string.btn_logging_in))
                                } else {
                                    Text(
                                        text = stringResource(R.string.btn_login).uppercase(),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "¿Aún no tienes cuenta?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { onSwitchMode(AuthMode.REGISTER) }) {
                                    Text(
                                        text = "Crear cuenta aquí",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CecyteEmerald
                                    )
                                }
                            }
                        }
                    } else {
                        var gradoExpanded by remember { mutableStateOf(false) }
                        var seccionExpanded by remember { mutableStateOf(false) }
                        val grados = listOf("4" to "4° Semestre", "5" to "5° Semestre", "6" to "6° Semestre")
                        val secciones = listOf("A" to "Sección A", "B" to "Sección B", "C" to "Sección C")

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (uiState.redirectedFromLogin) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CecyteAmberContainer,
                                    border = BorderStroke(1.dp, CecyteAmber.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = Color(0xFF92400E)
                                        )
                                        Text(
                                            text = stringResource(R.string.notice_redirect_register),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF78350F)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = regNombre,
                                onValueChange = {
                                    regNombre = it
                                    regError = null
                                },
                                label = { Text(stringResource(R.string.label_first_name)) },
                                placeholder = { Text("Ej. David") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = regApPat,
                                    onValueChange = {
                                        regApPat = it
                                        regError = null
                                    },
                                    label = { Text(stringResource(R.string.label_last_name_paternal)) },
                                    placeholder = { Text("Palacios") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_paternal_input")
                                )

                                OutlinedTextField(
                                    value = regApMat,
                                    onValueChange = {
                                        regApMat = it
                                        regError = null
                                    },
                                    label = { Text(stringResource(R.string.label_last_name_maternal)) },
                                    placeholder = { Text("Gonzalez") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_maternal_input")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = gradoExpanded,
                                    onExpandedChange = { gradoExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = grados.firstOrNull { it.first == regGrado }?.second ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Semestre") },
                                        placeholder = { Text("Selecciona") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradoExpanded)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("register_grade_dropdown")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = gradoExpanded,
                                        onDismissRequest = { gradoExpanded = false }
                                    ) {
                                        grados.forEach { (value, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    regGrado = value
                                                    gradoExpanded = false
                                                    regError = null
                                                }
                                            )
                                        }
                                    }
                                }

                                ExposedDropdownMenuBox(
                                    expanded = seccionExpanded,
                                    onExpandedChange = { seccionExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = secciones.firstOrNull { it.first == regSeccion }?.second ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Sección") },
                                        placeholder = { Text("Selecciona") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = seccionExpanded)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("register_section_dropdown")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = seccionExpanded,
                                        onDismissRequest = { seccionExpanded = false }
                                    ) {
                                        secciones.forEach { (value, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    regSeccion = value
                                                    seccionExpanded = false
                                                    regError = null
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = regCorreo,
                                onValueChange = {
                                    regCorreo = it
                                    regError = null
                                },
                                label = { Text(stringResource(R.string.label_email)) },
                                placeholder = { Text("alumno@ejemplo.com") },
                                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_email_input")
                            )

                            if (regError != null) {
                                Text(
                                    text = regError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Button(
                                onClick = {
                                    when {
                                        regNombre.isBlank() || regApPat.isBlank() || regApMat.isBlank() -> {
                                            regError = "Completa tu nombre y ambos apellidos."
                                        }
                                        regGrado.isBlank() || regSeccion.isBlank() -> {
                                            regError = "Selecciona tu semestre y sección."
                                        }
                                        regCorreo.isBlank() || !regCorreo.contains("@") -> {
                                            regError = "Ingresa un correo electrónico válido."
                                        }
                                        else -> {
                                            onRegister(
                                                regNombre.trim(),
                                                regApPat.trim(),
                                                regApMat.trim(),
                                                regGrado,
                                                regSeccion,
                                                regCorreo.trim()
                                            )
                                        }
                                    }
                                },
                                enabled = !uiState.authLoading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CecyteEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("register_submit_button")
                            ) {
                                if (uiState.authLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.size(10.dp))
                                    Text(stringResource(R.string.btn_registering))
                                } else {
                                    Text(
                                        text = stringResource(R.string.btn_register).uppercase(),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "¿Ya tienes una cuenta registrada?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { onSwitchMode(AuthMode.LOGIN) }) {
                                    Text(
                                        text = "Inicia sesión aquí",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CecyteEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Compatible en tiempo real con el portal web CECyTEC Barroterán • Modo offline y alertas push integradas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}
