package cl.raphology.cortala.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneLocked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.raphology.cortala.domain.model.ServiceRequirementsStatus
import cl.raphology.cortala.ui.components.DeviceInfoCard
import cl.raphology.cortala.ui.components.CortalaBrandMark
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
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToPermissions: () -> Unit,
    onOpenTodayHistory: () -> Unit,
    onOpenAllHistory: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenWhitelist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemStatus(context)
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
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CortalaBrandMark(
                            modifier = Modifier.size(30.dp),
                            isProtected = uiState.requirementsStatus.isFullyOperational
                        )
                        Column {
                            Text(
                                text = "¡Córtala Po!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ProtectionHeroCard(
                    status = uiState.requirementsStatus,
                    onConfigurePermissions = onNavigateToPermissions
                )
            }

            item {
                BlockUnknownControlCard(
                    isEnabled = uiState.blockUnknownEnabled,
                    allowRepeatedCalls = uiState.allowRepeatedCallsEnabled,
                    blockInternational = uiState.blockInternationalEnabled,
                    countryCallingCode = uiState.countryCallingCode,
                    hasReadContactsPermission = uiState.requirementsStatus.hasReadContacts,
                    onToggle = viewModel::setBlockUnknownEnabled,
                    onToggleRepeatedCalls = viewModel::setAllowRepeatedCallsEnabled,
                    onNavigateToPermissions = onNavigateToPermissions
                )
            }

            item {
                QuickSummarySection(
                    blockedToday = uiState.blockedTodayCount,
                    totalBlocked = uiState.totalBlockedCount,
                    activeRulesCount = uiState.activeRulesCount,
                    allowedNumbersCount = uiState.allowedNumbersCount,
                    onOpenTodayHistory = onOpenTodayHistory,
                    onOpenAllHistory = onOpenAllHistory,
                    onOpenBlacklist = onOpenBlacklist,
                    onOpenWhitelist = onOpenWhitelist
                )
            }

            item {
                DeviceInfoCard(
                    deviceInfo = uiState.deviceInfo,
                    onOpenAppSettings = {
                        runCatching {
                            context.startActivity(PermissionHelper.createAppDetailsIntent(context))
                        }
                    },
                    onOpenAutostart = {
                        runCatching {
                            context.startActivity(
                                PermissionHelper.createXiaomiAutostartOrFallbackIntent(context)
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(PermissionHelper.createBatterySettingsIntent())
                            }
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun ProtectionHeroCard(
    status: ServiceRequirementsStatus,
    onConfigurePermissions: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val isReady = status.isFullyOperational

    val containerColor = if (isReady) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.72f)
    } else {
        if (isDark) StatusWarningContainerDark.copy(alpha = 0.65f) else StatusWarningContainerLight
    }
    val contentColor = if (isReady) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        if (isDark) StatusWarningContentDark else StatusWarningContentLight
    }
    val badgeBg = if (isReady) {
        if (isDark) StatusSuccessContainerDark else StatusSuccessContainerLight
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val badgeContent = if (isReady) {
        if (isDark) StatusSuccessContentDark else StatusSuccessContentLight
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            } else {
                contentColor.copy(alpha = 0.25f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CortalaBrandMark(
                    modifier = Modifier.size(56.dp),
                    isProtected = isReady
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = badgeBg,
                        contentColor = badgeContent,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isReady) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Warning
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isReady) "Operativo" else "${status.pendingCount} pendiente(s)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = if (isReady) {
                            "Protección activa"
                        } else {
                            "Configuración pendiente (${status.pendingCount})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )

                    Text(
                        text = if (isReady) {
                            "El servicio filtra llamadas entrantes en tiempo real según tus reglas locales."
                        } else {
                            "Completa el rol de identificador y los permisos requeridos para activar el escudo."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.9f)
                    )
                }
            }

            if (!isReady) {
                Button(
                    onClick = onConfigurePermissions,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Configurar permisos",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockUnknownControlCard(
    isEnabled: Boolean,
    allowRepeatedCalls: Boolean,
    blockInternational: Boolean,
    countryCallingCode: String,
    hasReadContactsPermission: Boolean,
    onToggle: (Boolean) -> Unit,
    onToggleRepeatedCalls: (Boolean) -> Unit,
    onNavigateToPermissions: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (isEnabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneLocked,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bloquear todos los números desconocidos (fuera de contactos)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Rechaza llamadas de números no guardados en tu agenda y números ocultos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Switch(
                    checked = isEnabled,
                    onCheckedChange = onToggle
                )
            }

            if (isEnabled) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dejar pasar si insiste (2ª llamada en 3 min)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Evita perder urgencias reales si un desconocido vuelve a llamar de inmediato.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = allowRepeatedCalls,
                        onCheckedChange = onToggleRepeatedCalls
                    )
                }
            }

            if (blockInternational) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Filtro internacional activo (país base: $countryCallingCode)",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (isEnabled && !hasReadContactsPermission) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Falta permiso READ_CONTACTS para verificar tu agenda antes de bloquear.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TextButton(
                            onClick = onNavigateToPermissions,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Ir a permisos")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSummarySection(
    blockedToday: Int,
    totalBlocked: Int,
    activeRulesCount: Int,
    allowedNumbersCount: Int,
    onOpenTodayHistory: () -> Unit,
    onOpenAllHistory: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenWhitelist: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Resumen rápido",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiStatCard(
                title = "Bloqueadas hoy",
                value = blockedToday.toString(),
                icon = Icons.Rounded.Shield,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                pressedContainerColor = lerp(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.primary,
                    0.26f
                ),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenTodayHistory,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                title = "Total histórico",
                value = totalBlocked.toString(),
                icon = Icons.Rounded.History,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                pressedContainerColor = lerp(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.secondary,
                    0.26f
                ),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenAllHistory,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiStatCard(
                title = "Lista Negra",
                value = activeRulesCount.toString(),
                icon = Icons.Rounded.Block,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                pressedContainerColor = lerp(
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.error,
                    0.22f
                ),
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onClick = onOpenBlacklist,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                title = "Lista Blanca",
                value = allowedNumbersCount.toString(),
                icon = Icons.Rounded.VerifiedUser,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                pressedContainerColor = lerp(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.tertiary,
                    0.26f
                ),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onOpenWhitelist,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    pressedContainerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedContainerColor by animateColorAsState(
        targetValue = if (isPressed) pressedContainerColor else containerColor,
        label = "kpi_container_color"
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        label = "kpi_press_scale"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = animatedContainerColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp
        ),
        border = BorderStroke(
            width = 1.dp,
            color = contentColor.copy(alpha = if (isPressed) 0.35f else 0.14f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Ir a $title",
                    tint = contentColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = contentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor.copy(alpha = 0.92f)
            )
        }
    }
}
