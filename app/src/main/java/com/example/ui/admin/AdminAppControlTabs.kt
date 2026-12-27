package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.admin.AnnouncementPriority
import com.example.data.admin.AppAdminConfigState
import com.example.data.admin.AppAnnouncement
import com.example.data.admin.AppModuleKey
import com.example.data.admin.AppReleaseConfig
import com.example.data.admin.CustomFeatureFlag
import com.example.ui.components.BiometricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AdminModulesTab(
    config: AppAdminConfigState,
    isBangla: Boolean,
    onSaveConfig: (AppAdminConfigState) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFlagDialog by remember { mutableStateOf(false) }
    var editingFlag by remember { mutableStateOf<CustomFeatureFlag?>(null) }
    var pendingDeleteKey by remember { mutableStateOf<String?>(null) }
    var showMaintenanceEditor by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Maintenance Mode Card
        item {
            val active = config.maintenanceMode
            BiometricCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (active) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceContainerLowest,
                borderColor = if (active) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Handyman,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_maintenance_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.admin_maintenance_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { enabled ->
                                onSaveConfig(config.copy(maintenanceMode = enabled))
                            },
                            modifier = Modifier.testTag("admin_maintenance_switch")
                        )
                    }
                    OutlinedButton(
                        onClick = { showMaintenanceEditor = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.admin_maintenance_edit_msg))
                    }
                }
            }
        }

        // Built-in Modules header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.admin_modules_section),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = "${config.activeBuiltInModuleCount()}/${AppModuleKey.entries.size}",
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        items(AppModuleKey.entries, key = { it.key }) { module ->
            val enabled = config.isModuleEnabled(module)
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = module.label(isBangla),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(
                                label = if (enabled) stringResource(R.string.admin_flag_on) else stringResource(R.string.admin_flag_paused),
                                accentColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            text = module.description(isBangla),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { turnOn ->
                            val nextDisabled = if (turnOn) {
                                config.disabledModules - module.key
                            } else {
                                config.disabledModules + module.key
                            }
                            onSaveConfig(config.copy(disabledModules = nextDisabled))
                        },
                        modifier = Modifier.testTag("admin_module_switch_${module.key}")
                    )
                }
            }
        }

        // Future / Extensible Feature Flags
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_custom_flags_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.admin_custom_flags_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    editingFlag = null
                    showFlagDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_add_flag_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.admin_add_flag))
            }
        }

        if (config.customFeatureFlags.isEmpty()) {
            item {
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(R.string.admin_empty_flags_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.admin_empty_flags_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(config.customFeatureFlags, key = { it.key }) { flag ->
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = flag.displayLabel(isBangla),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusPill(
                                        label = flag.badge,
                                        accentColor = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(
                                    text = "key: ${flag.key}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = flag.enabled,
                                onCheckedChange = { enabled ->
                                    val updated = config.customFeatureFlags.map {
                                        if (it.key == flag.key) it.copy(enabled = enabled) else it
                                    }
                                    onSaveConfig(config.copy(customFeatureFlags = updated))
                                }
                            )
                        }
                        if (flag.description.isNotBlank()) {
                            Text(
                                text = flag.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = {
                                editingFlag = flag
                                showFlagDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.admin_edit), tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { pendingDeleteKey = flag.key }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.admin_delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFlagDialog) {
        CustomFlagEditorDialog(
            initial = editingFlag,
            onDismiss = { showFlagDialog = false },
            onSave = { nextFlag ->
                val list = config.customFeatureFlags.filterNot { it.key == nextFlag.key } + nextFlag
                onSaveConfig(config.copy(customFeatureFlags = list))
                showFlagDialog = false
            }
        )
    }

    if (showMaintenanceEditor) {
        MaintenanceMessageDialog(
            config = config,
            onDismiss = { showMaintenanceEditor = false },
            onSave = { updated ->
                onSaveConfig(updated)
                showMaintenanceEditor = false
            }
        )
    }

    pendingDeleteKey?.let { key ->
        AlertDialog(
            onDismissRequest = { pendingDeleteKey = null },
            title = { Text(stringResource(R.string.admin_delete_confirm_title)) },
            text = { Text(stringResource(R.string.admin_delete_flag_body, key)) },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveConfig(
                            config.copy(
                                customFeatureFlags = config.customFeatureFlags.filterNot { it.key == key }
                            )
                        )
                        pendingDeleteKey = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.admin_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteKey = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
fun AdminBroadcastTab(
    config: AppAdminConfigState,
    currentVersionCode: Int,
    currentVersionName: String,
    isBangla: Boolean,
    onSaveConfig: (AppAdminConfigState) -> Unit,
    modifier: Modifier = Modifier
) {
    var annEnabled by remember(config.announcement) { mutableStateOf(config.announcement.enabled) }
    var annPriority by remember(config.announcement) { mutableStateOf(config.announcement.priority) }
    var annTitleEn by remember(config.announcement) { mutableStateOf(config.announcement.titleEn) }
    var annTitleBn by remember(config.announcement) { mutableStateOf(config.announcement.titleBn) }
    var annMsgEn by remember(config.announcement) { mutableStateOf(config.announcement.messageEn) }
    var annMsgBn by remember(config.announcement) { mutableStateOf(config.announcement.messageBn) }

    var latestCodeInput by remember(config.release) { mutableStateOf(config.release.latestVersionCode.toString()) }
    var latestNameInput by remember(config.release) { mutableStateOf(config.release.latestVersionName) }
    var releaseNoteEn by remember(config.release) { mutableStateOf(config.release.releaseNoteEn) }
    var releaseNoteBn by remember(config.release) { mutableStateOf(config.release.releaseNoteBn) }
    var promptUpdate by remember(config.release) { mutableStateOf(config.release.promptUpdate) }

    val draftAnnouncement = AppAnnouncement(
        enabled = annEnabled,
        priority = annPriority,
        titleEn = annTitleEn,
        titleBn = annTitleBn,
        messageEn = annMsgEn,
        messageBn = annMsgBn
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Announcement Editor
        item {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_announcement_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.admin_announcement_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = annEnabled,
                            onCheckedChange = { annEnabled = it },
                            modifier = Modifier.testTag("admin_announcement_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnnouncementPriority.entries.forEach { p ->
                            FilterChip(
                                selected = annPriority == p,
                                onClick = { annPriority = p },
                                label = { Text(p.name) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = annTitleEn,
                        onValueChange = { annTitleEn = it.take(100) },
                        label = { Text(stringResource(R.string.admin_field_title_en)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = annTitleBn,
                        onValueChange = { annTitleBn = it.take(120) },
                        label = { Text(stringResource(R.string.admin_field_title_bn)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = annMsgEn,
                        onValueChange = { annMsgEn = it.take(400) },
                        label = { Text(stringResource(R.string.admin_field_summary_en)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = annMsgBn,
                        onValueChange = { annMsgBn = it.take(500) },
                        label = { Text(stringResource(R.string.admin_field_summary_bn)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (draftAnnouncement.isVisible()) {
                        Text(
                            text = stringResource(R.string.admin_live_preview),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HomeAnnouncementBanner(
                            announcement = draftAnnouncement,
                            isBangla = isBangla,
                            onDismiss = {}
                        )
                    }

                    Button(
                        onClick = {
                            onSaveConfig(config.copy(announcement = draftAnnouncement))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_announcement_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.admin_save_publish))
                    }
                }
            }
        }

        // APK & Version Release Control
        item {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_release_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.admin_release_current, currentVersionName, currentVersionCode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = promptUpdate,
                            onCheckedChange = { promptUpdate = it },
                            modifier = Modifier.testTag("admin_update_prompt_switch")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = latestCodeInput,
                            onValueChange = { latestCodeInput = it.filter(Char::isDigit).take(4) },
                            label = { Text(stringResource(R.string.admin_release_code)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = latestNameInput,
                            onValueChange = { latestNameInput = it.take(24) },
                            label = { Text(stringResource(R.string.admin_release_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = releaseNoteEn,
                        onValueChange = { releaseNoteEn = it.take(400) },
                        label = { Text(stringResource(R.string.admin_release_note_en)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = releaseNoteBn,
                        onValueChange = { releaseNoteBn = it.take(500) },
                        label = { Text(stringResource(R.string.admin_release_note_bn)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = stringResource(R.string.admin_apk_export_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    release = AppReleaseConfig(
                                        latestVersionCode = latestCodeInput.toIntOrNull()?.coerceIn(1, 9999) ?: currentVersionCode,
                                        latestVersionName = latestNameInput.trim().ifBlank { currentVersionName },
                                        releaseNoteEn = releaseNoteEn.trim(),
                                        releaseNoteBn = releaseNoteBn.trim(),
                                        promptUpdate = promptUpdate
                                    )
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_release_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.admin_save_publish))
                    }
                }
            }
        }
    }
}

@Composable
fun HomeAnnouncementBanner(
    announcement: AppAnnouncement,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (announcement.priority) {
        AnnouncementPriority.ALERT -> MaterialTheme.colorScheme.error
        AnnouncementPriority.UPDATE -> MaterialTheme.colorScheme.secondary
        AnnouncementPriority.INFO -> MaterialTheme.colorScheme.primary
    }
    val icon = when (announcement.priority) {
        AnnouncementPriority.ALERT -> Icons.Rounded.Warning
        AnnouncementPriority.UPDATE -> Icons.Rounded.SystemUpdate
        AnnouncementPriority.INFO -> Icons.Rounded.Info
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_admin_announcement_banner"),
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp).padding(top = 2.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val title = announcement.displayTitle(isBangla)
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                val msg = announcement.displayMessage(isBangla)
                if (msg.isNotBlank()) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_dismiss),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun HomeUpdateBanner(
    release: AppReleaseConfig,
    isBangla: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_admin_update_banner"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.admin_update_available_title, release.latestVersionName),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val note = release.displayNote(isBangla)
                if (note.isNotBlank()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun AdminMaintenanceScreen(
    config: AppAdminConfigState,
    isBangla: Boolean,
    isGuest: Boolean,
    isSigningIn: Boolean,
    onSignInClick: () -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("admin_maintenance_screen"),
        contentAlignment = Alignment.Center
    ) {
        BiometricCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Handyman,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = config.displayMaintenanceTitle(isBangla),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = config.displayMaintenanceMessage(isBangla),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetrySync,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.admin_maintenance_check_again))
                }
                if (isGuest) {
                    TextButton(
                        onClick = onSignInClick,
                        enabled = !isSigningIn,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.admin_maintenance_admin_signin))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminModulePausedCard(
    module: AppModuleKey,
    isBangla: Boolean,
    isAdminAuthorized: Boolean,
    onOpenAdminPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("admin_module_paused_${module.key}"),
        contentAlignment = Alignment.Center
    ) {
        BiometricCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PauseCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = module.label(isBangla),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.admin_module_paused_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (isAdminAuthorized) {
                    Button(
                        onClick = onOpenAdminPanel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.admin_open_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomFlagEditorDialog(
    initial: CustomFeatureFlag?,
    onDismiss: () -> Unit,
    onSave: (CustomFeatureFlag) -> Unit
) {
    var keyInput by remember { mutableStateOf(initial?.key.orEmpty()) }
    var labelEn by remember { mutableStateOf(initial?.labelEn.orEmpty()) }
    var labelBn by remember { mutableStateOf(initial?.labelBn.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var badge by remember { mutableStateOf(initial?.badge ?: "NEW") }
    var enabled by remember { mutableStateOf(initial?.enabled ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) stringResource(R.string.admin_add_flag) else stringResource(R.string.admin_edit_flag)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it; errorMsg = null },
                    enabled = initial == null,
                    label = { Text(stringResource(R.string.admin_flag_key_label)) },
                    placeholder = { Text("e.g. pdf_export") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = labelEn,
                    onValueChange = { labelEn = it.take(48); errorMsg = null },
                    label = { Text(stringResource(R.string.admin_field_title_en)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = labelBn,
                    onValueChange = { labelBn = it.take(60) },
                    label = { Text(stringResource(R.string.admin_field_title_bn)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it.take(160) },
                    label = { Text(stringResource(R.string.admin_flag_desc_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomFeatureFlag.ALLOWED_BADGES.forEach { b ->
                        FilterChip(
                            selected = badge == b,
                            onClick = { badge = b },
                            label = { Text(b) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.admin_flag_enabled_label), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sanitized = CustomFeatureFlag.sanitizeKey(keyInput)
                    if (sanitized.isBlank() || labelEn.trim().isBlank()) {
                        errorMsg = "Enter a valid feature key and English label."
                        return@Button
                    }
                    onSave(
                        CustomFeatureFlag(
                            key = sanitized,
                            labelEn = labelEn.trim(),
                            labelBn = labelBn.trim(),
                            description = desc.trim(),
                            enabled = enabled,
                            badge = badge
                        )
                    )
                },
                modifier = Modifier.testTag("admin_save_flag_button")
            ) {
                Text(stringResource(R.string.admin_save_publish))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
private fun MaintenanceMessageDialog(
    config: AppAdminConfigState,
    onDismiss: () -> Unit,
    onSave: (AppAdminConfigState) -> Unit
) {
    var titleEn by remember { mutableStateOf(config.maintenanceTitleEn) }
    var titleBn by remember { mutableStateOf(config.maintenanceTitleBn) }
    var msgEn by remember { mutableStateOf(config.maintenanceMessageEn) }
    var msgBn by remember { mutableStateOf(config.maintenanceMessageBn) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_maintenance_edit_msg)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it.take(80) },
                    label = { Text(stringResource(R.string.admin_field_title_en)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titleBn,
                    onValueChange = { titleBn = it.take(100) },
                    label = { Text(stringResource(R.string.admin_field_title_bn)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = msgEn,
                    onValueChange = { msgEn = it.take(320) },
                    label = { Text(stringResource(R.string.admin_field_summary_en)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = msgBn,
                    onValueChange = { msgBn = it.take(420) },
                    label = { Text(stringResource(R.string.admin_field_summary_bn)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        config.copy(
                            maintenanceTitleEn = titleEn.trim().ifBlank { "Scheduled Maintenance" },
                            maintenanceTitleBn = titleBn.trim().ifBlank { "রক্ষণাবেক্ষণ চলছে" },
                            maintenanceMessageEn = msgEn.trim(),
                            maintenanceMessageBn = msgBn.trim()
                        )
                    )
                }
            ) {
                Text(stringResource(R.string.admin_save_publish))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
