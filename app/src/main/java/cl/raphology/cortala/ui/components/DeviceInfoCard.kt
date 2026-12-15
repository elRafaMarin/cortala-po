package cl.raphology.cortala.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.raphology.cortala.R
import cl.raphology.cortala.domain.model.DeviceInfo

/**
 * Ficha técnica visual del dispositivo con imagen de fondo, scrim oscuro de alto contraste WCAG,
 * métricas clave del sistema y recomendaciones colapsables para HyperOS / Android 15.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceInfoCard(
    deviceInfo: DeviceInfo?,
    onOpenAppSettings: () -> Unit,
    onOpenAutostart: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedRecommendations by rememberSaveable { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(24.dp)
    val scrimBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xEB071426),
            Color(0xCC0A1E36),
            Color(0x880B223D)
        )
    )
    val textPrimary = Color.White
    val textSecondary = Color(0xFFD6E4F5)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF071426)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.bg_device_card_smartphone),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(scrimBrush)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cabecera
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Color(0x2E38BDF8),
                        contentColor = Color(0xFF7DD3FC),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deviceInfo?.displayName ?: "Analizando dispositivo...",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = "Diagnóstico del equipo",
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
                }

                // Badges del sistema
                if (deviceInfo != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val osBadgeText = if (deviceInfo.osVersion.isNotBlank()) {
                            "${deviceInfo.osName} ${deviceInfo.osVersion}"
                        } else {
                            deviceInfo.osName
                        }
                        DeviceBadgeChip(text = osBadgeText)
                        DeviceBadgeChip(
                            text = "Android ${deviceInfo.androidVersion} (API ${deviceInfo.apiLevel})"
                        )
                    }

                    // Métricas en 2 columnas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricBlock(
                            label = "Parche seguridad",
                            value = deviceInfo.securityPatch,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Batería",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                            BatteryStatusChip(isUnrestricted = deviceInfo.isBatteryUnrestricted)
                        }
                    }

                    MetricBlock(
                        label = "CPU / Equipo",
                        value = "${deviceInfo.cpuAbi} · ${deviceInfo.deviceCodename}",
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = Color(0x33D6E4F5))

                // Sección colapsable de recomendaciones del sistema
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expandedRecommendations = !expandedRecommendations }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Recomendaciones del sistema",
                                style = MaterialTheme.typography.titleSmall,
                                color = textPrimary
                            )
                        }
                        Icon(
                            imageVector = if (expandedRecommendations) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = if (expandedRecommendations) {
                                "Contraer recomendaciones"
                            } else {
                                "Expandir recomendaciones"
                            },
                            tint = textSecondary
                        )
                    }

                    AnimatedVisibility(
                        visible = expandedRecommendations,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val isXiaomi = deviceInfo?.isXiaomiFamily == true
                            val isAndroid15Plus = (deviceInfo?.apiLevel ?: 35) >= 35

                            if (isXiaomi) {
                                Text(
                                    text = "• Xiaomi HyperOS: abre Información de la app → Ahorro de batería → selecciona \"Sin restricciones\" y activa \"Inicio automático\" para que el servicio no sea cerrado en segundo plano.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary
                                )
                            } else {
                                Text(
                                    text = "• Optimización de batería: configura la app como \"Sin restricciones\" para asegurar interceptación instantánea en cada llamada entrante.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary
                                )
                            }

                            if (isAndroid15Plus) {
                                Text(
                                    text = "• Android 15 (APK externo): si el sistema bloquea permisos sensibles, ve a Información de la app → menú ⋮ (arriba a la derecha) → \"Permitir ajustes restringidos\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenAppSettings,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0x66D6E4F5)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = textPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Info de la app",
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenAutostart,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0x667DD3FC)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = textPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatteryChargingFull,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Inicio auto",
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceBadgeChip(text: String) {
    Surface(
        color = Color(0x28FFFFFF),
        contentColor = Color.White,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0x33FFFFFF))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun MetricBlock(
    label: String,
    value: String,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary
        )
    }
}

@Composable
private fun BatteryStatusChip(isUnrestricted: Boolean) {
    val bgColor = if (isUnrestricted) Color(0x3810B981) else Color(0x38F59E0B)
    val contentColor = if (isUnrestricted) Color(0xFF6EE7B7) else Color(0xFFFCD34D)
    val borderColor = if (isUnrestricted) Color(0x6610B981) else Color(0x66F59E0B)
    val icon = if (isUnrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning
    val label = if (isUnrestricted) "Sin restricciones" else "Optimización activa"

    Surface(
        color = bgColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
