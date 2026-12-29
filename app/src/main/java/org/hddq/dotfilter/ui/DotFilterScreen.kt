package org.hddq.dotfilter.ui

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.hddq.dotfilter.R
import org.hddq.dotfilter.data.BlacklistSnapshot
import org.hddq.dotfilter.data.PrivacySensor
import org.hddq.dotfilter.debug.DemoDataProvider
import java.util.concurrent.ConcurrentHashMap

private val appIconCache = ConcurrentHashMap<String, ImageBitmap>()

private val DONATE_LINKS = listOf(
    R.string.donate_github_sponsors to "https://github.com/sponsors/hddq",
    R.string.donate_liberapay to "https://liberapay.com/hddq/",
)

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun DotFilterScreen(
    viewModel: DotFilterViewModel,
    initialDemoSheetPackage: String? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    var selectedApp by remember { mutableStateOf<InstalledAppItem?>(null) }
    var showDonateDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialDemoSheetPackage, uiState.isDemoMode, uiState.sensorApps, uiState.otherApps) {
        if (DemoDataProvider.isSupported &&
            uiState.isDemoMode &&
            initialDemoSheetPackage != null &&
            selectedApp == null
        ) {
            selectedApp = uiState.sensorApps.firstOrNull {
                it.packageName == initialDemoSheetPackage
            } ?: uiState.otherApps.firstOrNull {
                it.packageName == initialDemoSheetPackage
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshFrameworkStatus()
        onPauseOrDispose {}
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    val titleModifier = if (DemoDataProvider.isSupported) {
                        Modifier.combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                            onLongClick = {
                                selectedApp = null
                                viewModel.toggleDemoMode()
                            },
                        )
                    } else {
                        Modifier
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = titleModifier,
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showDonateDialog = true },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.donate),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "global_toggle") {
                GlobalToggleCard(
                    enabled = uiState.blacklist.enabled,
                    frameworkStatus = uiState.frameworkStatus,
                    onCheckedChange = viewModel::toggleMasterEnabled,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            val warningStatus = uiState.frameworkStatus
            val needsWarning = warningStatus is FrameworkStatus.Disconnected ||
                (warningStatus is FrameworkStatus.Connected &&
                    (!warningStatus.isSystemUiInScope || !warningStatus.isSystemUiHooked))

            if (needsWarning) {
                item(key = "framework_warning") {
                    FrameworkWarningCard(
                        frameworkStatus = warningStatus,
                        onRequestScope = viewModel::requestSystemUiScope,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            item(key = "app_search") {
                AppSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::updateSearchQuery,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            item(key = "filter_controls") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExpressiveFilterChip(
                        label = "System apps",
                        selected = uiState.showSystemApps,
                        onClick = viewModel::toggleShowSystemApps,
                    )
                }
            }

            if (uiState.isLoadingApps) {
                item(key = "apps_section_header") {
                    SectionHeader(
                        title = "Hide indicators for",
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    )
                }
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator()
                    }
                }
            } else if (uiState.sensorApps.isEmpty() && uiState.otherApps.isEmpty()) {
                item(key = "empty_apps") {
                    EmptyAppsState(
                        hasSearchQuery = uiState.searchQuery.isNotBlank(),
                        showSystemApps = uiState.showSystemApps,
                    )
                }
            } else {
                if (uiState.sensorApps.isNotEmpty()) {
                    item(key = "apps_section_header") {
                        SectionHeader(
                            title = "Hide indicators for",
                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                        )
                    }
                    val sensorAppCount = uiState.sensorApps.size
                    itemsIndexed(
                        items = uiState.sensorApps,
                        key = { _, app -> app.packageName },
                    ) { index, app ->
                        AppListRow(
                            app = app,
                            blacklist = uiState.blacklist,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = sensorAppCount,
                            ),
                            onClick = { selectedApp = app },
                            onToggleAll = { checked ->
                                viewModel.setAllSensors(app.packageName, checked)
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                if (uiState.otherApps.isNotEmpty()) {
                    item(key = "other_apps_section_header") {
                        SectionHeader(
                            title = "No sensor permissions",
                            modifier = Modifier.padding(
                                start = 4.dp,
                                top = if (uiState.sensorApps.isNotEmpty()) 16.dp else 0.dp,
                                bottom = 6.dp,
                            ),
                        )
                    }
                    val otherAppCount = uiState.otherApps.size
                    itemsIndexed(
                        items = uiState.otherApps,
                        key = { _, app -> app.packageName },
                    ) { index, app ->
                        AppListRow(
                            app = app,
                            blacklist = uiState.blacklist,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = otherAppCount,
                            ),
                            onClick = { selectedApp = app },
                            onToggleAll = { checked ->
                                viewModel.setAllSensors(app.packageName, checked)
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    val activeSheetApp = selectedApp
    if (activeSheetApp != null) {
        AppSensorsBottomSheet(
            app = activeSheetApp,
            blacklist = uiState.blacklist,
            onToggleSensor = { sensor ->
                viewModel.toggleSensor(activeSheetApp.packageName, sensor)
            },
            onDismiss = { selectedApp = null },
        )
    }

    if (showDonateDialog) {
        DonateDialog(
            onDismiss = { showDonateDialog = false },
            onOpenUrl = { url ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (_: Exception) {
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DonateDialog(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.donate)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                DONATE_LINKS.forEachIndexed { index, (labelRes, url) ->
                    SegmentedListItem(
                        onClick = {
                            onDismiss()
                            onOpenUrl(url)
                        },
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = DONATE_LINKS.size,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            trailingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                            )
                        },
                        content = { Text(stringResource(labelRes)) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GlobalToggleCard(
    enabled: Boolean,
    frameworkStatus: FrameworkStatus,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isModuleReady = frameworkStatus is FrameworkStatus.Connected &&
        frameworkStatus.isSystemUiInScope &&
        frameworkStatus.isSystemUiHooked

    val targetContainerColor = if (enabled && isModuleReady) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val targetContentColor = if (enabled && isModuleReady) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val targetSupportingColor = if (enabled && isModuleReady) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "globalToggleContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "globalToggleContentColor",
    )
    val supportingColor by animateColorAsState(
        targetValue = targetSupportingColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "globalToggleSupportingColor",
    )

    val supportingText = if (frameworkStatus is FrameworkStatus.Connected && isModuleReady) {
        "${frameworkStatus.frameworkName} · API ${frameworkStatus.apiVersion}"
    } else {
        null
    }

    SegmentedListItem(
        onClick = { onCheckedChange(!enabled) },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = containerColor,
            contentColor = contentColor,
            supportingContentColor = supportingColor,
            trailingContentColor = contentColor,
        ),
        content = {
            Text(
                text = "Enable DotFilter",
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = if (supportingText != null) {
            {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            null
        },
        trailingContent = {
            ExpressiveSwitch(
                checked = enabled,
                onCheckedChange = onCheckedChange,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FrameworkWarningCard(
    frameworkStatus: FrameworkStatus,
    onRequestScope: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDisconnected = frameworkStatus is FrameworkStatus.Disconnected
    val isScopeMissing = frameworkStatus is FrameworkStatus.Connected &&
        !frameworkStatus.isSystemUiInScope

    val containerColor = if (isDisconnected) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = if (isDisconnected) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    val icon = when {
        isDisconnected || isScopeMissing -> Icons.Outlined.WarningAmber
        else -> Icons.Outlined.RestartAlt
    }
    val title = when {
        isDisconnected -> "Vector not connected"
        isScopeMissing -> "System UI not in scope"
        else -> "Not active in System UI"
    }
    val message = when {
        isDisconnected -> "Enable DotFilter in Vector Manager and restart System UI or reboot."
        isScopeMissing -> "Tap here to request System UI scope in Vector Manager."
        else -> "Make sure DotFilter is enabled for System UI in Vector Manager, then restart System UI or reboot."
    }

    SegmentedListItem(
        onClick = { if (isScopeMissing) onRequestScope() },
        enabled = isScopeMissing,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = containerColor,
            contentColor = contentColor,
            leadingContentColor = contentColor,
            supportingContentColor = contentColor,
            disabledContainerColor = containerColor,
        ),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
            )
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = contentColor,
            )
        },
        supportingContent = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppListRow(
    app: InstalledAppItem,
    blacklist: BlacklistSnapshot,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onToggleAll: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasAnyRule = blacklist.hasAnyRule(app.packageName)
    val activeSummary = remember(app.packageName, blacklist) {
        buildList {
            if (blacklist.isBlocked(app.packageName, PrivacySensor.LOCATION)) add("Location")
            if (blacklist.isBlocked(app.packageName, PrivacySensor.CAMERA)) add("Camera")
            if (blacklist.isBlocked(app.packageName, PrivacySensor.MICROPHONE)) add("Microphone")
        }.joinToString(" · ")
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = if (hasAnyRule) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
        leadingContent = {
            AppIcon(packageName = app.packageName, size = 40.dp)
        },
        content = {
            Text(
                text = app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = if (activeSummary.isNotEmpty()) {
                    "Hidden: $activeSummary"
                } else {
                    app.packageName
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                VerticalDivider(
                    modifier = Modifier.height(28.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                ExpressiveSwitch(
                    checked = hasAnyRule,
                    onCheckedChange = onToggleAll,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppSensorsBottomSheet(
    app: InstalledAppItem,
    blacklist: BlacklistSnapshot,
    onToggleSensor: (PrivacySensor) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIcon(packageName = app.packageName, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SectionHeader(
                title = "Hide indicators",
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                SensorSheetRow(
                    title = "Location",
                    checked = blacklist.isBlocked(app.packageName, PrivacySensor.LOCATION),
                    checkedIcon = Icons.Outlined.LocationOff,
                    uncheckedIcon = Icons.Outlined.LocationOn,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                    onCheckedChange = { onToggleSensor(PrivacySensor.LOCATION) },
                )
                SensorSheetRow(
                    title = "Camera",
                    checked = blacklist.isBlocked(app.packageName, PrivacySensor.CAMERA),
                    checkedIcon = Icons.Outlined.VideocamOff,
                    uncheckedIcon = Icons.Outlined.Videocam,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 3),
                    onCheckedChange = { onToggleSensor(PrivacySensor.CAMERA) },
                )
                SensorSheetRow(
                    title = "Microphone",
                    checked = blacklist.isBlocked(app.packageName, PrivacySensor.MICROPHONE),
                    checkedIcon = Icons.Outlined.MicOff,
                    uncheckedIcon = Icons.Outlined.Mic,
                    shapes = ListItemDefaults.segmentedShapes(index = 2, count = 3),
                    onCheckedChange = { onToggleSensor(PrivacySensor.MICROPHONE) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SensorSheetRow(
    title: String,
    checked: Boolean,
    checkedIcon: ImageVector,
    uncheckedIcon: ImageVector,
    shapes: ListItemShapes,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        onClick = { onCheckedChange(!checked) },
        shapes = shapes,
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = if (checked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
        leadingContent = {
            Icon(
                imageVector = if (checked) checkedIcon else uncheckedIcon,
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        supportingContent = {
            Text(
                text = if (checked) "Hidden" else "Shown",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        trailingContent = {
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        },
    )
}

@Composable
private fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = CircleShape,
        placeholder = {
            Text(
                text = "Search apps",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { focusManager.clearFocus() },
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = colorScheme.surfaceContainerHigh,
            disabledContainerColor = colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedLeadingIconColor = colorScheme.onSurfaceVariant,
            unfocusedLeadingIconColor = colorScheme.onSurfaceVariant,
            focusedTrailingIconColor = colorScheme.onSurfaceVariant,
            unfocusedTrailingIconColor = colorScheme.onSurfaceVariant,
            focusedPlaceholderColor = colorScheme.onSurfaceVariant,
            unfocusedPlaceholderColor = colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun EmptyAppsState(
    hasSearchQuery: Boolean,
    showSystemApps: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = if (hasSearchQuery) "No matching apps" else "No apps found",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (hasSearchQuery && !showSystemApps) {
            Text(
                text = "Try enabling \"System apps\" or a different search query.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        shapes = FilterChipDefaults.shapes(
            shape = RoundedCornerShape(16.dp),
            selectedShape = RoundedCornerShape(10.dp),
            pressedShape = RoundedCornerShape(8.dp),
        ),
        modifier = modifier,
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colorScheme.surfaceContainerHigh,
            labelColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = colorScheme.secondaryContainer,
            selectedLabelColor = colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = colorScheme.onSecondaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colorScheme.outlineVariant,
            selectedBorderColor = colorScheme.secondaryContainer,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

@Composable
private fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun AppIcon(
    packageName: String,
    size: Dp,
) {
    val context = LocalContext.current
    val cached = appIconCache[packageName]
    val bitmap by produceState(initialValue = cached, key1 = packageName) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager
                        .getApplicationIcon(packageName)
                        .toBitmap(width = 96, height = 96)
                        .asImageBitmap()
                }.getOrNull()?.also { bmp ->
                    appIconCache[packageName] = bmp
                }
            }
        }
    }

    val shape = RoundedCornerShape(12.dp)
    val iconBitmap = bitmap
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Android,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
