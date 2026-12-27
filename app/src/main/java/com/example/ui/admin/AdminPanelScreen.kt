package com.example.ui.admin

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.admin.AppAdminConfigState
import com.example.data.admin.AppModuleKey
import com.example.data.study.AdminSyncResult
import com.example.data.study.CustomMcqRecord
import com.example.data.study.CustomNewsRecord
import com.example.data.study.EducationBoard
import com.example.data.study.McqDifficulty
import com.example.data.study.NewsCategory
import com.example.data.study.SscAdminConfig
import com.example.data.study.SscBoardAnalysisData
import com.example.data.study.SscCurriculumRepository
import com.example.ui.components.BiometricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.JetBrainsMonoFontFamily

private enum class AdminTab {
    OVERVIEW,
    MODULES,
    BROADCAST,
    MCQS,
    NEWS
}

@Composable
fun AdminPanelScreen(
    isGuest: Boolean,
    userEmail: String,
    isAdminAuthorized: Boolean,
    isSigningIn: Boolean,
    isOnline: Boolean,
    syncResult: AdminSyncResult,
    lastSyncMillis: Long,
    appConfig: AppAdminConfigState,
    currentVersionCode: Int,
    currentVersionName: String,
    customMcqs: List<CustomMcqRecord>,
    customNews: List<CustomNewsRecord>,
    isBangla: Boolean,
    onSignInClick: () -> Unit,
    onSyncCloud: () -> Unit,
    onSaveAppConfig: (AppAdminConfigState) -> Unit,
    onSaveMcq: (CustomMcqRecord) -> Unit,
    onDeleteMcq: (String) -> Unit,
    onSaveNews: (CustomNewsRecord) -> Unit,
    onDeleteNews: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAdminAuthorized) {
        AdminAccessGate(
            isGuest = isGuest,
            userEmail = userEmail,
            isSigningIn = isSigningIn,
            onSignInClick = onSignInClick,
            modifier = modifier
        )
        return
    }

    var activeTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var editingMcq by remember { mutableStateOf<CustomMcqRecord?>(null) }
    var showMcqDialog by remember { mutableStateOf(false) }
    var editingNews by remember { mutableStateOf<CustomNewsRecord?>(null) }
    var showNewsDialog by remember { mutableStateOf(false) }
    var pendingDeleteMcqId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteNewsId by remember { mutableStateOf<String?>(null) }

    val totalBuiltInMcqs = remember {
        SscCurriculumRepository.allSubjects.sumOf { s -> s.chapters.sumOf { it.mcqs.size } }
    }
    val totalCqs = remember {
        SscCurriculumRepository.allSubjects.sumOf { s -> s.chapters.sumOf { it.creativeQuestions.size } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_panel_screen")
    ) {
        // Tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val label = when (tab) {
                    AdminTab.OVERVIEW -> stringResource(R.string.admin_tab_overview)
                    AdminTab.MODULES -> "${stringResource(R.string.admin_tab_modules)} (${appConfig.activeBuiltInModuleCount()}/${AppModuleKey.entries.size})"
                    AdminTab.BROADCAST -> stringResource(R.string.admin_tab_broadcast)
                    AdminTab.MCQS -> "${stringResource(R.string.admin_tab_mcqs)} (${customMcqs.size})"
                    AdminTab.NEWS -> "${stringResource(R.string.admin_tab_news)} (${customNews.size})"
                }
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { activeTab = tab }
                        .testTag("admin_tab_${tab.name.lowercase()}"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        AnimatedContent(
            targetState = activeTab,
            label = "admin_tab_transition",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                AdminTab.OVERVIEW -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Verified Admin Hero
                    item {
                        BiometricCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.admin_verified_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        label = if (isOnline) stringResource(R.string.admin_status_online) else stringResource(R.string.sync_status_offline),
                                        accentColor = if (isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }

                                if (lastSyncMillis > 0L) {
                                    Text(
                                        text = stringResource(R.string.admin_last_sync, formatTimestampShort(lastSyncMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                when (syncResult) {
                                    is AdminSyncResult.Success -> Text(
                                        text = syncResult.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    is AdminSyncResult.Error -> Text(
                                        text = syncResult.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    else -> Unit
                                }
                            }
                        }
                    }

                    // Whole-App KPIs
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_active_modules),
                                value = "${appConfig.activeBuiltInModuleCount()}/${AppModuleKey.entries.size}",
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_custom_flags),
                                value = "${appConfig.customFeatureFlags.size}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_app_version),
                                value = "v${appConfig.release.latestVersionName}",
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_maintenance),
                                value = if (appConfig.maintenanceMode) {
                                    stringResource(R.string.admin_mode_maintenance)
                                } else {
                                    stringResource(R.string.admin_mode_live)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_total_mcqs),
                                value = "$totalBuiltInMcqs",
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_custom_mcqs),
                                value = "${customMcqs.size}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_cqs),
                                value = "$totalCqs",
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatBox(
                                label = stringResource(R.string.admin_stat_news),
                                value = "${SscBoardAnalysisData.newsItems.size + customNews.size}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Quick actions
                    item {
                        BiometricCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_quick_actions),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Button(
                                    onClick = { activeTab = AdminTab.MODULES },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_open_modules_button")
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.admin_manage_modules))
                                }
                                OutlinedButton(
                                    onClick = { activeTab = AdminTab.BROADCAST },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_open_broadcast_button")
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.admin_manage_broadcast))
                                }
                                OutlinedButton(
                                    onClick = {
                                        editingMcq = null
                                        showMcqDialog = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_add_mcq_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.admin_add_mcq))
                                }
                                OutlinedButton(
                                    onClick = {
                                        editingNews = null
                                        showNewsDialog = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_add_news_button")
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.admin_add_news))
                                }
                                OutlinedButton(
                                    onClick = onSyncCloud,
                                    enabled = syncResult !is AdminSyncResult.Working && isOnline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_sync_cloud_button")
                                ) {
                                    if (syncResult is AdminSyncResult.Working) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.admin_sync_cloud))
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.admin_security_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        )
                    }
                }

                AdminTab.MODULES -> AdminModulesTab(
                    config = appConfig,
                    isBangla = isBangla,
                    onSaveConfig = onSaveAppConfig
                )

                AdminTab.BROADCAST -> AdminBroadcastTab(
                    config = appConfig,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName,
                    isBangla = isBangla,
                    onSaveConfig = onSaveAppConfig
                )

                AdminTab.MCQS -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                editingMcq = null
                                showMcqDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_mcqs_tab_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.admin_add_mcq))
                        }
                    }
                    if (customMcqs.isEmpty()) {
                        item {
                            AdminEmptyCard(
                                icon = Icons.Rounded.Quiz,
                                title = stringResource(R.string.admin_empty_mcqs_title),
                                body = stringResource(R.string.admin_empty_mcqs_body)
                            )
                        }
                    } else {
                        items(customMcqs, key = { it.id }) { mcq ->
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                label = mcq.toStudyMcq().boardBadge(isBangla),
                                                accentColor = MaterialTheme.colorScheme.secondary
                                            )
                                            StatusPill(
                                                label = mcq.subjectId.uppercase(),
                                                accentColor = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingMcq = mcq
                                                showMcqDialog = true
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.admin_edit), tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { pendingDeleteMcqId = mcq.id }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.admin_delete), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isBangla) mcq.questionBn else mcq.questionEn,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${stringResource(R.string.study_mistakes_correct_ans)}: ${mcq.optionsEn.getOrNull(mcq.correctIndex).orEmpty()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                AdminTab.NEWS -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                editingNews = null
                                showNewsDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_news_tab_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.admin_add_news))
                        }
                    }
                    if (customNews.isEmpty()) {
                        item {
                            AdminEmptyCard(
                                icon = Icons.Rounded.Campaign,
                                title = stringResource(R.string.admin_empty_news_title),
                                body = stringResource(R.string.admin_empty_news_body)
                            )
                        }
                    } else {
                        items(customNews, key = { it.id }) { news ->
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            label = if (isBangla) news.badgeBn else news.badgeEn,
                                            accentColor = MaterialTheme.colorScheme.primary
                                        )
                                        Row {
                                            IconButton(onClick = {
                                                editingNews = news
                                                showNewsDialog = true
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.admin_edit), tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { pendingDeleteNewsId = news.id }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.admin_delete), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isBangla) news.titleBn else news.titleEn,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isBangla) news.summaryBn else news.summaryEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMcqDialog) {
        AdminMcqEditorDialog(
            initial = editingMcq,
            isBangla = isBangla,
            onDismiss = { showMcqDialog = false },
            onSave = { rec ->
                onSaveMcq(rec)
                showMcqDialog = false
            }
        )
    }

    if (showNewsDialog) {
        AdminNewsEditorDialog(
            initial = editingNews,
            onDismiss = { showNewsDialog = false },
            onSave = { rec ->
                onSaveNews(rec)
                showNewsDialog = false
            }
        )
    }

    pendingDeleteMcqId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMcqId = null },
            title = { Text(stringResource(R.string.admin_delete_confirm_title)) },
            text = { Text(stringResource(R.string.admin_delete_mcq_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMcq(id)
                        pendingDeleteMcqId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.admin_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMcqId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    pendingDeleteNewsId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNewsId = null },
            title = { Text(stringResource(R.string.admin_delete_confirm_title)) },
            text = { Text(stringResource(R.string.admin_delete_news_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNews(id)
                        pendingDeleteNewsId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.admin_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNewsId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun AdminAccessGate(
    isGuest: Boolean,
    userEmail: String,
    isSigningIn: Boolean,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("admin_access_gate"),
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
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.admin_gate_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isGuest) {
                        stringResource(R.string.admin_gate_guest_body, SscAdminConfig.ADMIN_EMAIL)
                    } else {
                        stringResource(R.string.admin_gate_wrong_email, userEmail, SscAdminConfig.ADMIN_EMAIL)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (isGuest) {
                    Button(
                        onClick = onSignInClick,
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_gate_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.auth_sign_in_google))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    BiometricCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminEmptyCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AdminMcqEditorDialog(
    initial: CustomMcqRecord?,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (CustomMcqRecord) -> Unit
) {
    val allSubjects = remember { SscCurriculumRepository.allSubjects }
    var subjectId by remember { mutableStateOf(initial?.subjectId ?: allSubjects.first().id) }
    val selectedSubject = remember(subjectId) { allSubjects.firstOrNull { it.id == subjectId } ?: allSubjects.first() }
    var chapterId by remember(selectedSubject.id) {
        mutableStateOf(
            if (selectedSubject.chapters.any { it.id == initial?.chapterId }) initial!!.chapterId
            else selectedSubject.chapters.first().id
        )
    }
    var board by remember { mutableStateOf(initial?.board ?: EducationBoard.DHAKA) }
    var yearInput by remember { mutableStateOf((initial?.boardYear ?: 2026).toString()) }
    var difficulty by remember { mutableStateOf(initial?.difficulty ?: McqDifficulty.MEDIUM) }
    var isHighYield by remember { mutableStateOf(initial?.isHighYield ?: true) }
    var questionEn by remember { mutableStateOf(initial?.questionEn.orEmpty()) }
    var questionBn by remember { mutableStateOf(initial?.questionBn.orEmpty()) }
    var opt0 by remember { mutableStateOf(initial?.optionsEn?.getOrNull(0).orEmpty()) }
    var opt1 by remember { mutableStateOf(initial?.optionsEn?.getOrNull(1).orEmpty()) }
    var opt2 by remember { mutableStateOf(initial?.optionsEn?.getOrNull(2).orEmpty()) }
    var opt3 by remember { mutableStateOf(initial?.optionsEn?.getOrNull(3).orEmpty()) }
    var correctIdx by remember { mutableIntStateOf(initial?.correctIndex ?: 0) }
    var explanationEn by remember { mutableStateOf(initial?.explanationEn.orEmpty()) }
    var tipEn by remember { mutableStateOf(initial?.detailedNoteEn.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) stringResource(R.string.admin_add_mcq) else stringResource(R.string.admin_edit_mcq)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.admin_field_subject), style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allSubjects.forEach { subj ->
                        FilterChip(
                            selected = subjectId == subj.id,
                            onClick = { subjectId = subj.id },
                            label = { Text(subj.title(isBangla)) }
                        )
                    }
                }
                Text(stringResource(R.string.admin_field_chapter), style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedSubject.chapters.forEach { ch ->
                        FilterChip(
                            selected = chapterId == ch.id,
                            onClick = { chapterId = ch.id },
                            label = { Text("Ch ${ch.number}") }
                        )
                    }
                }
                Text(stringResource(R.string.study_custom_board_label), style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EducationBoard.entries.forEach { b ->
                        FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b.label(isBangla)) })
                    }
                }
                OutlinedTextField(value = yearInput, onValueChange = { yearInput = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.admin_field_year)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    McqDifficulty.entries.forEach { d ->
                        FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d.name) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.study_high_yield_badge), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isHighYield, onCheckedChange = { isHighYield = it })
                }
                OutlinedTextField(value = questionEn, onValueChange = { questionEn = it; errorMsg = null }, label = { Text(stringResource(R.string.admin_field_question_en)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = questionBn, onValueChange = { questionBn = it }, label = { Text(stringResource(R.string.admin_field_question_bn)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                        FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text(letter) })
                    }
                }
                OutlinedTextField(value = explanationEn, onValueChange = { explanationEn = it }, label = { Text(stringResource(R.string.admin_field_explanation)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tipEn, onValueChange = { tipEn = it }, label = { Text(stringResource(R.string.admin_field_board_tip)) }, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = listOf(opt0.trim(), opt1.trim(), opt2.trim(), opt3.trim())
                    if (questionEn.trim().length < 3 || opts.any { it.isBlank() }) {
                        errorMsg = "Enter the question and all 4 options."
                        return@Button
                    }
                    onSave(
                        CustomMcqRecord(
                            id = initial?.id ?: "adm_mcq_${System.currentTimeMillis()}",
                            subjectId = subjectId,
                            chapterId = chapterId,
                            questionEn = questionEn.trim(),
                            questionBn = questionBn.trim().ifBlank { questionEn.trim() },
                            optionsEn = opts,
                            optionsBn = opts,
                            correctIndex = correctIdx,
                            explanationEn = explanationEn.trim(),
                            explanationBn = explanationEn.trim(),
                            difficulty = difficulty,
                            board = board,
                            boardYear = yearInput.toIntOrNull()?.coerceIn(2015, 2030),
                            isHighYield = isHighYield,
                            detailedNoteEn = tipEn.trim(),
                            detailedNoteBn = tipEn.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("admin_save_mcq_button")
            ) {
                Text(stringResource(R.string.admin_publish_live))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
private fun AdminNewsEditorDialog(
    initial: CustomNewsRecord?,
    onDismiss: () -> Unit,
    onSave: (CustomNewsRecord) -> Unit
) {
    var category by remember { mutableStateOf(initial?.category ?: NewsCategory.SYLLABUS) }
    var badgeEn by remember { mutableStateOf(initial?.badgeEn ?: "Notice") }
    var titleEn by remember { mutableStateOf(initial?.titleEn.orEmpty()) }
    var titleBn by remember { mutableStateOf(initial?.titleBn.orEmpty()) }
    var summaryEn by remember { mutableStateOf(initial?.summaryEn.orEmpty()) }
    var summaryBn by remember { mutableStateOf(initial?.summaryBn.orEmpty()) }
    var tipEn by remember { mutableStateOf(initial?.actionTipEn.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) stringResource(R.string.admin_add_news) else stringResource(R.string.admin_edit_news)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NewsCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                    }
                }
                OutlinedTextField(value = badgeEn, onValueChange = { badgeEn = it.take(30) }, label = { Text(stringResource(R.string.admin_field_badge)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it; errorMsg = null }, label = { Text(stringResource(R.string.admin_field_title_en)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text(stringResource(R.string.admin_field_title_bn)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summaryEn, onValueChange = { summaryEn = it; errorMsg = null }, label = { Text(stringResource(R.string.admin_field_summary_en)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summaryBn, onValueChange = { summaryBn = it }, label = { Text(stringResource(R.string.admin_field_summary_bn)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tipEn, onValueChange = { tipEn = it }, label = { Text(stringResource(R.string.admin_field_action_tip)) }, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (titleEn.trim().length < 3 || summaryEn.trim().length < 3) {
                        errorMsg = "Enter a title and summary."
                        return@Button
                    }
                    onSave(
                        CustomNewsRecord(
                            id = initial?.id ?: "adm_news_${System.currentTimeMillis()}",
                            category = category,
                            badgeEn = badgeEn.trim().ifBlank { "Notice" },
                            badgeBn = badgeEn.trim().ifBlank { "নোটিশ" },
                            titleEn = titleEn.trim(),
                            titleBn = titleBn.trim().ifBlank { titleEn.trim() },
                            summaryEn = summaryEn.trim(),
                            summaryBn = summaryBn.trim().ifBlank { summaryEn.trim() },
                            actionTipEn = tipEn.trim(),
                            actionTipBn = tipEn.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("admin_save_news_button")
            ) {
                Text(stringResource(R.string.admin_publish_live))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
