package cl.raphology.cortala.ui.screens.permissions

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.raphology.cortala.domain.model.ServiceRequirementsStatus
import cl.raphology.cortala.ui.theme.StatusSuccessContainerDark
import cl.raphology.cortala.ui.theme.StatusSuccessContainerLight
import cl.raphology.cortala.ui.theme.StatusSuccessContentDark
import cl.raphology.cortala.ui.theme.StatusSuccessContentLight
import cl.raphology.cortala.ui.theme.StatusWarningContainerDark
import cl.raphology.cortala.ui.theme.StatusWarningContainerLight
import cl.raphology.cortala.ui.theme.StatusWarningContentDark
import cl.raphology.cortala.ui.theme.StatusWarningContentLight
import cl.raphology.cortala.util.PermissionHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    viewModel: PermissionsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val status = uiState.requirementsStatus

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshStatus(context)
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshStatus(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshStatus(context)
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Permisos y Rol del Sistema",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                PermissionsStatusBanner(status = status)
            }

            item {
                RoleAssignmentCard(
                    isRoleAvailable = status.isRoleAvailable,
                    isRoleHeld = status.isCallScreeningRoleHeld,
                    onRequestRole = {
                        val intent = PermissionHelper.createCallScreeningRoleIntent(context)
                        if (intent != null) {
                            roleLauncher.launch(intent)
                        } else {
                            Toast.makeText(
                                context,
                                "El rol de filtro de llamadas no está disponible en este dispositivo.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
            }

            item {
                RuntimePermissionsCard(
                    status = status,
                    onRequestMissing = {
                        val missing = status.missingPermissionKeys
                        if (missing.isNotEmpty()) {
                            permissionsLauncher.launch(missing.toTypedArray())
                        }
                    },
                    onOpenAppSettings = {
                        runCatching {
                            context.startActivity(PermissionHelper.createAppDetailsIntent(context))
                        }
                    }
                )
            }

            item {
                Android15RestrictedSettingsGuideCard(
                    onOpenAppSettings = {
                        runCatching {
                            context.startActivity(PermissionHelper.createAppDetailsIntent(context))
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
            }
        }
    }
}

@Composable
private fun PermissionsStatusBanner(status: ServiceRequirementsStatus) {
    val isDark = isSystemInDarkTheme()
    val isReady = status.isFullyOperational

    val containerColor = if (isReady) {
        if (isDark) StatusSuccessContainerDark else StatusSuccessContainerLight
    } else {
        if (isDark) StatusWarningContainerDark else StatusWarningContainerLight
    }
    val contentColor = if (isReady) {
        if (isDark) StatusSuccessContentDark else StatusSuccessContentLight
    } else {
        if (isDark) StatusWarningContentDark else StatusWarningContentLight
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isReady) {
                        "Todos los requisitos están completos"
                    } else {
                        "Faltan ${status.pendingCount} requisito(s) por activar"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = if (isReady) {
                        "¡Córtala Po! tiene los permisos necesarios para interceptar llamadas entrantes."
                    } else {
                        "Asigna el rol del sistema y concede los permisos de lectura para operar sin fallos."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun RoleAssignmentCard(
    isRoleAvailable: Boolean,
    isRoleHeld: Boolean,
    onRequestRole: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "1. Rol de filtro de llamadas",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(granted = isRoleHeld)
                }

                Text(
                    text = "Android exige que ¡Córtala Po! posea el rol ROLE_CALL_SCREENING para evaluar y rechazar llamadas entrantes antes de que suene el teléfono.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!isRoleHeld) {
                    Button(
                        onClick = onRequestRole,
                        enabled = isRoleAvailable,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (isRoleAvailable) {
                                "Asignar rol de bloqueo de llamadas"
                            } else {
                                "Rol no disponible en este equipo"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimePermissionsCard(
    status: ServiceRequirementsStatus,
    onRequestMissing: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "2. Permisos de lectura necesarios",
                    style = MaterialTheme.typography.titleMedium
                )

                PermissionRequirementItem(
                    title = "Leer Contactos (READ_CONTACTS)",
                    description = "Permite verificar si quien llama está guardado en tu agenda cuando bloqueas números desconocidos.",
                    granted = status.hasReadContacts
                )
                PermissionRequirementItem(
                    title = "Estado del Teléfono (READ_PHONE_STATE)",
                    description = "Necesario para recibir señales del estado telefónico durante la interceptación.",
                    granted = status.hasReadPhoneState
                )
                PermissionRequirementItem(
                    title = "Registro de Llamadas (READ_CALL_LOG)",
                    description = "Requerido por Android para acceder de forma fiable al número entrante.",
                    granted = status.hasReadCallLog
                )

                if (status.missingPermissionKeys.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onRequestMissing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Conceder permisos faltantes (${status.missingPermissionKeys.size})")
                    }

                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir ajustes de la app")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRequirementItem(
    title: String,
    description: String,
    granted: Boolean
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(granted = granted)
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatusPill(granted: Boolean) {
    val isDark = isSystemInDarkTheme()
    val bg = if (granted) {
        if (isDark) StatusSuccessContainerDark else StatusSuccessContainerLight
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val fg = if (granted) {
        if (isDark) StatusSuccessContentDark else StatusSuccessContentLight
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = if (granted) "Activo" else "Pendiente",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun Android15RestrictedSettingsGuideCard(
    onOpenAppSettings: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = "Guía Android 15: Permitir ajustes restringidos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Si instalaste el APK manualmente fuera de Google Play, Android 15 puede bloquear permisos sensibles como Registro de Llamadas o Contactos hasta que los habilites:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp)
                )
                Text(
                    text = "1. Pulsa \"Abrir ajustes de la app\" abajo.\n2. Toca el menú ⋮ (arriba a la derecha).\n3. Selecciona \"Permitir ajustes restringidos\" y vuelve aquí para conceder los permisos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedButton(
                onClick = onOpenAppSettings,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Abrir ajustes de la app")
            }
        }
    }
}
