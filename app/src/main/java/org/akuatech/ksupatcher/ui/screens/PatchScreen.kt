package org.akuatech.ksupatcher.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.*
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowDown01
import me.rerere.hugeicons.stroke.ArrowUp01
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.ChevronRight
import me.rerere.hugeicons.stroke.CloudDownload
import me.rerere.hugeicons.stroke.Edit01
import me.rerere.hugeicons.stroke.RefreshCw
import me.rerere.hugeicons.stroke.Save
import me.rerere.hugeicons.stroke.SlidersHorizontal
import me.rerere.hugeicons.stroke.Tick01
import androidx.compose.ui.text.style.TextOverflow
import org.akuatech.ksupatcher.data.UpdateConfig
import org.akuatech.ksupatcher.ui.components.*
import org.akuatech.ksupatcher.util.DeviceSupport
import org.akuatech.ksupatcher.util.defaultLogFileName
import org.akuatech.ksupatcher.util.writeLogToUri
import org.akuatech.ksupatcher.viewmodel.InstallMethod
import org.akuatech.ksupatcher.viewmodel.KsuVariant
import org.akuatech.ksupatcher.viewmodel.OtaPhase
import org.akuatech.ksupatcher.viewmodel.RootStatus
import org.akuatech.ksupatcher.viewmodel.UiState

@Composable
fun PatchScreen(
    state: UiState,
    onVariantSelected: (KsuVariant) -> Unit,
    onMethodSelected: (InstallMethod) -> Unit,
    onKmiSelected: (String) -> Unit,
    onPickBoot: (Uri) -> Unit,
    onPickModule: (Uri) -> Unit,
    onRunPatch: () -> Unit,
    onRunLkm: () -> Unit,
    onResetInstall: () -> Unit,
    onReboot: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onToggleAllowShell: (Boolean) -> Unit,
    onToggleEnableAdbd: (Boolean) -> Unit
) {
    val bootPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onPickBoot) }
    )
    val modulePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onPickModule) }
    )
    val context = LocalContext.current
    var pendingLogExport by remember { mutableStateOf("") }
    val logExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
        onResult = { uri ->
            if (uri != null) {
                writeLogToUri(context, uri, pendingLogExport)
                    .onSuccess {
                        Toast.makeText(context, "Logs saved", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { error ->
                        Toast.makeText(context, "Failed to save logs: ${error.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    )

    val patch = state.patchState
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(scrollState)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "Install",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        state.appUpdateInfo?.let { info ->
            if (info.isUpdateAvailable) {
                Spacer(modifier = Modifier.height(16.dp))
                UpdateNotificationCard(
                    onClick = onNavigateToSettings
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Step 1: Variant
        AppStepHeader(number = "01", title = "Variant")
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppActionTile(
                title = "KernelSU",
                drawableRes = org.akuatech.ksupatcher.R.drawable.ic_ksu_logo,
                selected = patch.variant == KsuVariant.KSU,
                onClick = { onVariantSelected(KsuVariant.KSU) },
                modifier = Modifier.weight(1f)
            )
            AppActionTile(
                title = "KernelSU-Next",
                drawableRes = org.akuatech.ksupatcher.R.drawable.ic_ksun_logo,
                selected = patch.variant == KsuVariant.KSUN,
                onClick = { onVariantSelected(KsuVariant.KSUN) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        StepConnector()
        Spacer(modifier = Modifier.height(8.dp))
        // Step 2: Method
        AppStepHeader(number = "02", title = "Method")
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppActionTile(
                title = "Patch",
                subtitle = "init_boot / boot",
                icon = HugeIcons.Edit01,
                selected = patch.method == InstallMethod.PATCH,
                onClick = { onMethodSelected(InstallMethod.PATCH) },
                modifier = Modifier.weight(1f)
            )
            AppActionTile(
                title = "Install",
                subtitle = "LKM (Current)",
                icon = HugeIcons.CloudDownload,
                selected = patch.method == InstallMethod.LKM,
                onClick = { onMethodSelected(InstallMethod.LKM) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        StepConnector()
        Spacer(modifier = Modifier.height(8.dp))
        // Step 3: Action
        AppStepHeader(number = "03", title = "Action")
        Spacer(modifier = Modifier.height(12.dp))

        KmiSelector(kmi = patch.kmi, onSelect = onKmiSelected)

        Spacer(modifier = Modifier.height(12.dp))

        if (patch.method == InstallMethod.PATCH) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FileSelector(
                    label = "Boot / init_boot Image",
                    fileName = patch.bootImageName,
                    placeholder = "Select init_boot.img, boot.img or rom.zip (full OTA)",
                    onSelect = {
                        bootPicker.launch(
                            arrayOf(
                                "application/octet-stream",
                                "image/*",
                                "application/zip",
                                "application/x-zip-compressed"
                            )
                        )
                    }
                )

                FileSelector(
                    label = "Kernel Module",
                    fileName = patch.moduleName,
                    placeholder = "Optional: custom kernelsu.ko",
                    onSelect = { modulePicker.launch(arrayOf("application/octet-stream")) }
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "This will update the KernelSU module on your current boot slot using root access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                FileSelector(
                    label = "Kernel Module",
                    fileName = patch.moduleName,
                    placeholder = "Optional: custom kernelsu.ko",
                    onSelect = { modulePicker.launch(arrayOf("application/octet-stream")) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        StepConnector()
        Spacer(modifier = Modifier.height(8.dp))

        AdvancedOptionsSection(
            allowShell = patch.allowShell,
            enableAdbd = patch.enableAdbd,
            onToggleAllowShell = onToggleAllowShell,
            onToggleEnableAdbd = onToggleEnableAdbd
        )

        Spacer(modifier = Modifier.height(24.dp))

        val isOtaActive = state.otaState.phase !in listOf(OtaPhase.IDLE, OtaPhase.DONE, OtaPhase.ERROR, OtaPhase.NO_ROOT, OtaPhase.NO_OTA_PENDING)
        val showStartButton = !patch.isPatching && !isOtaActive
        val showResetButton = !patch.isPatching && (patch.status != null || patch.lastOutput != null)

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AnimatedVisibility(
                visible = patch.isPatching,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = patch.status ?: "Processing...",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (showStartButton) {
                if (patch.method == InstallMethod.LKM && !state.isCheckingRoot && state.rootStatus != RootStatus.GRANTED) {
                    RootRequiredBanner()
                }
                val (runPress, runScale) = rememberPressScale()
                Button(
                    onClick = { if (patch.method == InstallMethod.PATCH) onRunPatch() else onRunLkm() },
                    enabled = patch.method == InstallMethod.PATCH || state.rootStatus == RootStatus.GRANTED,
                    interactionSource = runPress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .then(runScale),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (patch.method == InstallMethod.PATCH) "Start Patching" else "Update LKM",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            AnimatedVisibility(
                visible = patch.rebootRequired,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Button(
                    onClick = onReboot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(
                        "Reboot Now",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (showResetButton) {
                OutlinedButton(
                    onClick = onResetInstall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Icon(HugeIcons.RefreshCw, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear / Reset")
                }
            }

            if (!patch.isPatching && !patch.status.isNullOrBlank()) {
                val isFailed = patch.status.contains("failed", ignoreCase = true) || patch.status.contains("error", ignoreCase = true)
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFailed)
                            MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        else
                            if (isDark) SuccessGreen.copy(alpha = 0.15f) else Color(0xFFE8F5E9)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = patch.status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFailed) MaterialTheme.colorScheme.onError else (if (isDark) Color(0xFFA5D6A7) else Color(0xFF002208)),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        AnimatedVisibility(
            visible = !patch.lastOutput.isNullOrBlank(),
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)),
            exit = shrinkVertically()
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .animateContentSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1A1D23),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "$",
                                        color = Color(0xFF62A0EA),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Terminal Output",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                pendingLogExport = patch.lastOutput.orEmpty()
                                val scope = if (patch.method == InstallMethod.LKM) "lkm" else "install"
                                logExportLauncher.launch(defaultLogFileName(scope))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = HugeIcons.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save logs", fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TerminalView(
                        log = patch.lastOutput ?: "",
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(120.dp))
    }
}

@Composable
fun VariantButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = spring(stiffness = Spring.StiffnessMedium)
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMedium)
    )

    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        contentColor = contentColor,
        shadowElevation = if (selected) 4.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun FileSelector(
    label: String,
    fileName: String?,
    placeholder: String,
    onSelect: () -> Unit
) {
    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = null
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = fileName ?: placeholder,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (fileName != null) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = if (fileName != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = HugeIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun KmiSelector(
    kmi: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val profile = remember { DeviceSupport.currentProfile() }
    val detectedKmi = remember { DeviceSupport.defaultKmi() }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Kernel Module Interface (KMI)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = kmi,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                )
                Text(
                    text = when {
                        profile != null && kmi == profile.kmi -> "${profile.displayName} · auto-detected"
                        profile != null -> "${profile.displayName} · manual override"
                        kmi == detectedKmi -> "Auto-detected from kernel"
                        else -> "Manual selection"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = HugeIcons.ArrowDown01,
                contentDescription = "Select KMI"
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            UpdateConfig.supportedKmis.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    leadingIcon = if (option == kmi) {
                        { Icon(HugeIcons.Tick01, contentDescription = null) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

@Composable
fun AdvancedOptionsSection(
    allowShell: Boolean,
    enableAdbd: Boolean,
    onToggleAllowShell: (Boolean) -> Unit,
    onToggleEnableAdbd: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        val headerShape = if (expanded) {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        } else {
            RoundedCornerShape(20.dp)
        }

        Surface(
            onClick = { expanded = !expanded },
            shape = headerShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = HugeIcons.SlidersHorizontal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Advanced Options",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) HugeIcons.ArrowUp01 else HugeIcons.ArrowDown01,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)),
            exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessLow))
        ) {
            Card(
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Always grant root to Shell",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Always allow adb shell to call su. Do not enable this unless absolutely necessary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = allowShell,
                            onCheckedChange = onToggleAllowShell,
                            thumbContent = {
                                Icon(
                                    imageVector = if (allowShell) HugeIcons.Tick01 else HugeIcons.Cancel01,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Force enable adb on boot",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Force enable USB debugging and disable adb authentication. Do not enable this unless absolutely necessary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = enableAdbd,
                            onCheckedChange = onToggleEnableAdbd,
                            thumbContent = {
                                Icon(
                                    imageVector = if (enableAdbd) HugeIcons.Tick01 else HugeIcons.Cancel01,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateNotificationCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "NEW VERSION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = "A new version is available",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = HugeIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
