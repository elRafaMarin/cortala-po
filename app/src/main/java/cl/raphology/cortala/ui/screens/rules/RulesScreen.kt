package cl.raphology.cortala.ui.screens.rules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.raphology.cortala.domain.PhoneNumberNormalizer
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedRule

private val CHILE_QUICK_PREFIX_PRESETS: List<Pair<String, String>> = listOf(
    "+5644" to "Spam frecuente +5644",
    "44" to "Numeración VoIP / Call Center (44)",
    "809" to "Spam comercial 809",
    "600" to "Servicios / Cobranza 600",
    "2" to "Fijos Santiago (2)",
    "32" to "Fijos Valparaíso (32)"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    viewModel: RulesViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab = uiState.selectedTab
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showAddAllowedDialog by rememberSaveable { mutableStateOf(false) }
    var showBulkImportDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RulesEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is RulesEvent.RuleDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Regla ${event.rule.prefixOrNumber} eliminada",
                        actionLabel = "Deshacer",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreRule(event.rule)
                    }
                }
                is RulesEvent.AllowedDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "${event.allowedNumber.phoneNumber} quitado de Lista Blanca",
                        actionLabel = "Deshacer",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreAllowedNumber(event.allowedNumber)
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "Reglas y Listas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (selectedTab == RulesTab.BLACKLIST) {
                        OutlinedButton(
                            onClick = { showBulkImportDialog = true },
                            modifier = Modifier.padding(end = 10.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == RulesTab.BLACKLIST) showAddDialog = true else showAddAllowedDialog = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (selectedTab == RulesTab.BLACKLIST) {
                        "Agregar a Lista Negra"
                    } else {
                        "Agregar a Lista Blanca"
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == RulesTab.BLACKLIST,
                    onClick = { viewModel.selectTab(RulesTab.BLACKLIST) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Lista Negra (${uiState.rules.size})")
                }
                SegmentedButton(
                    selected = selectedTab == RulesTab.WHITELIST,
                    onClick = { viewModel.selectTab(RulesTab.WHITELIST) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Lista Blanca (${uiState.allowedNumbers.size})")
                }
            }

            if (selectedTab == RulesTab.WHITELIST) {
                if (uiState.allowedNumbers.isEmpty()) {
                    EmptyAllowedNumbersState(
                        onAddAllowed = { showAddAllowedDialog = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 10.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = "Los números en Lista Blanca siempre pasan, incluso si activas el bloqueo de desconocidos o prefijos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                        items(
                            items = uiState.allowedNumbers,
                            key = { "allowed_${it.id}" }
                        ) { allowed ->
                            AllowedNumberCard(
                                allowed = allowed,
                                onDelete = { viewModel.deleteAllowedNumber(allowed) }
                            )
                        }
                    }
                }
            } else if (uiState.rules.isEmpty()) {
                EmptyRulesState(
                    onAddQuickRule = { prefix, label ->
                        viewModel.addRule(prefix, label)
                    },
                    onOpenBulkImport = { showBulkImportDialog = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "Las reglas se comparan contra el número entrante y su formato normalizado sin +56 o 56.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    items(
                        items = uiState.rules,
                        key = { it.id }
                    ) { rule ->
                        RuleItemCard(
                            rule = rule,
                            onToggle = { enabled ->
                                viewModel.toggleRule(rule.id, enabled)
                            },
                            onDelete = {
                                viewModel.deleteRule(rule)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRuleDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { prefixOrNumber, label ->
                viewModel.addRule(prefixOrNumber, label) {
                    showAddDialog = false
                }
            }
        )
    }

    if (showBulkImportDialog) {
        BulkImportDialog(
            onDismiss = { showBulkImportDialog = false },
            onImport = { rawText, label ->
                viewModel.importBulkRules(rawText, label) {
                    showBulkImportDialog = false
                }
            }
        )
    }

    if (showAddAllowedDialog) {
        AddAllowedNumberDialog(
            onDismiss = { showAddAllowedDialog = false },
            onConfirm = { phone, label ->
                viewModel.addAllowedNumber(phone, label) {
                    showAddAllowedDialog = false
                }
            }
        )
    }
}

@Composable
private fun RuleItemCard(
    rule: BlockedRule,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val digitCount = rule.prefixOrNumber.count { it.isDigit() }
    val isFullNumber = digitCount >= 8

    val typeBadgeContainer = if (isFullNumber) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val typeBadgeContent = if (isFullNumber) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val cardBorderColor = if (rule.isEnabled) {
        if (isFullNumber) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
        }
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, cardBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = typeBadgeContainer,
                    contentColor = typeBadgeContent,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isFullNumber) {
                            Icons.Rounded.PhoneDisabled
                        } else {
                            Icons.Rounded.Dialpad
                        },
                        contentDescription = null,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = rule.prefixOrNumber,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (rule.isEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                            }
                        )
                        Surface(
                            color = typeBadgeContainer,
                            contentColor = typeBadgeContent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isFullNumber) "Número" else "Prefijo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = rule.label.ifBlank {
                            if (isFullNumber) "Número bloqueado" else "Prefijo personalizado"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Eliminar regla",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyRulesState(
    onAddQuickRule: (prefix: String, label: String) -> Unit,
    onOpenBulkImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(22.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(40.dp)
                )
            }
            Text(
                text = "Sin reglas en tu lista negra",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Usa el botón + para bloquear prefijos comerciales (+5644, 44, 809, 600), códigos de área (2, 32) o números específicos, o importa una lista completa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Agregar rápido prefijos comunes de Chile:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CHILE_QUICK_PREFIX_PRESETS.forEach { (prefix, label) ->
                    AssistChip(
                        onClick = { onAddQuickRule(prefix, label) },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text("+ $prefix") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            FilledTonalButton(
                onClick = onOpenBulkImport,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Upload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Importar números masivamente")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (prefixOrNumber: String, label: String) -> Unit
) {
    var prefixOrNumber by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva regla de bloqueo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = prefixOrNumber,
                    onValueChange = {
                        prefixOrNumber = it
                        errorText = null
                    },
                    label = { Text("Prefijo o número") },
                    placeholder = { Text("Ej: +5644, 44, 809, 600, +56 9 1234 5678") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Descripción (opcional)") },
                    placeholder = { Text("Ej: Spam +5644, VoIP 44, Cobranza") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Sugerencias rápidas Chile:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CHILE_QUICK_PREFIX_PRESETS.forEach { (presetPrefix, presetLabel) ->
                        AssistChip(
                            onClick = {
                                prefixOrNumber = presetPrefix
                                label = presetLabel
                                errorText = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            label = { Text(presetPrefix) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (PhoneNumberNormalizer.sanitizeRuleInput(prefixOrNumber) == null) {
                        errorText = "Ingresa dígitos válidos (puede incluir + al inicio)"
                    } else {
                        onConfirm(prefixOrNumber, label)
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun BulkImportDialog(
    onDismiss: () -> Unit,
    onImport: (rawText: String, label: String) -> Unit
) {
    var rawText by rememberSaveable { mutableStateOf("") }
    var commonLabel by rememberSaveable { mutableStateOf("") }

    val previewParse = remember(rawText) {
        PhoneNumberNormalizer.parseBulkInput(rawText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importación masiva") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pega prefijos o números separados por comas o saltos de línea.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Lista de números / prefijos") },
                    placeholder = { Text("+5644, 809, 600\n+56 9 8765 4321\n+56223456789") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commonLabel,
                    onValueChange = { commonLabel = it },
                    label = { Text("Etiqueta común (opcional)") },
                    placeholder = { Text("Ej: Lista spam Chile") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Detectados: ${previewParse.validEntries.size} válidos" +
                        if (previewParse.invalidCount > 0) " · ${previewParse.invalidCount} omitidos" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(rawText, commonLabel) },
                enabled = previewParse.validEntries.isNotEmpty()
            ) {
                Text("Importar (${previewParse.validEntries.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun AllowedNumberCard(
    allowed: AllowedNumber,
    onDelete: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = allowed.phoneNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = allowed.label.ifBlank { "Número permitido" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Quitar de Lista Blanca",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyAllowedNumbersState(
    onAddAllowed: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(22.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(40.dp)
                )
            }
            Text(
                text = "Lista Blanca vacía",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Agrega aquí números de confianza (repartidores, clínicas, banco) para que nunca sean bloqueados, o tócalos desde el Historial.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            FilledTonalButton(
                onClick = onAddAllowed,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar número permitido")
            }
        }
    }
}

@Composable
private fun AddAllowedNumberDialog(
    onDismiss: () -> Unit,
    onConfirm: (phoneNumber: String, label: String) -> Unit
) {
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar a Lista Blanca") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = {
                        phoneNumber = it
                        errorText = null
                    },
                    label = { Text("Número telefónico") },
                    placeholder = { Text("Ej: +56 9 8765 4321") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Descripción (opcional)") },
                    placeholder = { Text("Ej: Clínica, Repartidor, Trabajo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (PhoneNumberNormalizer.sanitizeRuleInput(phoneNumber) == null) {
                        errorText = "Ingresa un número válido (solo dígitos y + opcional)"
                    } else {
                        onConfirm(phoneNumber, label)
                    }
                }
            ) {
                Text("Permitir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
