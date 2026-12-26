package de.fisch981.scadroid.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.fisch981.scadroid.engine.TriangleMesh
import de.fisch981.scadroid.model.CustomizerParam
import de.fisch981.scadroid.model.RenderState
import de.fisch981.scadroid.ui.customizer.CustomizerView
import de.fisch981.scadroid.ui.editor.CodeEditorView
import de.fisch981.scadroid.ui.i18n.AppLanguage
import de.fisch981.scadroid.ui.i18n.LanguageManager
import de.fisch981.scadroid.ui.i18n.LocalStrings
import de.fisch981.scadroid.ui.motion.ForceMotionDurationScale
import de.fisch981.scadroid.ui.motion.GlidingBottomNavigationBar
import de.fisch981.scadroid.ui.motion.GlidingNavItem
import de.fisch981.scadroid.ui.motion.LocalStaticSnapshotMode
import de.fisch981.scadroid.ui.motion.OriginAwareMenuContent
import de.fisch981.scadroid.ui.theme.ConsoleText
import de.fisch981.scadroid.ui.theme.DarkBackground
import de.fisch981.scadroid.ui.theme.DarkBorder
import de.fisch981.scadroid.ui.theme.DarkSurface
import de.fisch981.scadroid.ui.theme.ScadGold
import de.fisch981.scadroid.ui.viewport.ViewportScreen
import de.fisch981.scadroid.viewmodel.ProjectViewModel
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SCADroidApp(
    viewModel: ProjectViewModel = viewModel()
) {
    val context = LocalContext.current
    val code by viewModel.code.collectAsState()
    val currentFileName by viewModel.currentFileName.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val renderState by viewModel.renderState.collectAsState()
    val currentMesh by viewModel.currentMesh.collectAsState()
    val engineVersion by viewModel.engineVersion.collectAsState()
    val customizerParams by viewModel.customizerParams.collectAsState()
    val logOutput by viewModel.logOutput.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var menuExpanded by remember { mutableStateOf(false) }
    var showNewProjectConfirmDialog by remember { mutableStateOf(false) }
    var showResetSampleConfirmDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var currentLanguage by remember { mutableStateOf(LanguageManager.getSavedLanguage(context)) }

    val strings = LanguageManager.resolveStrings(currentLanguage)

    val (versionName, versionCode) = remember(context) {
        try {
            val pm = context.packageManager
            val pkgInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val name = pkgInfo.versionName ?: de.fisch981.scadroid.BuildConfig.VERSION_NAME
            val code = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            Pair(name, code)
        } catch (_: Exception) {
            Pair(de.fisch981.scadroid.BuildConfig.VERSION_NAME, de.fisch981.scadroid.BuildConfig.VERSION_CODE.toLong())
        }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    // SAF File Pickers: Open & Save
    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.loadFromUri(it, context.contentResolver) }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-openscad")
    ) { uri ->
        uri?.let { viewModel.saveToUri(it, context.contentResolver) }
    }

    val exportStlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("model/stl")
    ) { uri ->
        uri?.let { viewModel.exportStlToUri(it, context.contentResolver) }
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Editor, 1: 3D-View, 2: Customizer, 3: Konsole

    Box(modifier = Modifier.fillMaxSize()) {
        SCADroidContent(
            code = code,
            currentFileName = currentFileName,
            renderState = renderState,
            currentMesh = currentMesh,
            customizerParams = customizerParams,
            logOutput = logOutput,
            versionName = versionName,
            versionCode = versionCode,
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            menuExpanded = menuExpanded,
            onMenuExpandedChange = { menuExpanded = it },
            snackbarHostState = snackbarHostState,
            onRender = { viewModel.render() },
            onSave = {
                viewModel.saveFile(context.contentResolver) {
                    saveFileLauncher.launch(currentFileName)
                }
            },
            onSaveAs = { saveFileLauncher.launch(currentFileName) },
            onOpenFile = { openFileLauncher.launch(arrayOf("*/*", "application/x-openscad", "text/plain")) },
            onExportStl = {
                val baseName = if (currentFileName.endsWith(".scad", ignoreCase = true)) {
                    currentFileName.substring(0, currentFileName.length - 5)
                } else currentFileName
                exportStlLauncher.launch("$baseName.stl")
            },
            onNewModelClick = { showNewProjectConfirmDialog = true },
            onResetSampleClick = { showResetSampleConfirmDialog = true },
            onClearLogs = { viewModel.clearLogs() },
            onLanguageClick = { showLanguageDialog = true },
            onCodeChange = { viewModel.updateCode(it) },
            onParameterChanged = { viewModel.updateParameter(it) }
        )

        // Bestätigungs-Dialog: Neues Modell (löscht aktuellen Editor-Inhalt)
        if (showNewProjectConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showNewProjectConfirmDialog = false },
                title = {
                    Text(
                        strings.newModelDialogTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        strings.newModelDialogMessage,
                        color = Color(0xFFDDDDDD)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showNewProjectConfirmDialog = false
                            viewModel.newProject()
                            selectedTab = 0
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD32F2F),
                            contentColor = Color.White
                        )
                    ) {
                        Text(strings.newModelDialogConfirm, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showNewProjectConfirmDialog = false }
                    ) {
                        Text(strings.cancel, color = Color(0xFFB0B0B0))
                    }
                },
                containerColor = DarkSurface,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Bestätigungs-Dialog: Beispiel wiederherstellen
        if (showResetSampleConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showResetSampleConfirmDialog = false },
                title = {
                    Text(
                        strings.resetSampleDialogTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        strings.resetSampleDialogMessage,
                        color = Color(0xFFDDDDDD)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showResetSampleConfirmDialog = false
                            viewModel.resetToSample()
                            selectedTab = 0
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScadGold,
                            contentColor = Color(0xFF121212)
                        )
                    ) {
                        Text(strings.resetSampleDialogConfirm, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showResetSampleConfirmDialog = false }
                    ) {
                        Text(strings.cancel, color = Color(0xFFB0B0B0))
                    }
                },
                containerColor = DarkSurface,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Dialog: Sprache auswählen (System / DE / EN)
        if (showLanguageDialog) {
            AlertDialog(
                onDismissRequest = { showLanguageDialog = false },
                title = {
                    Text(
                        strings.languageSelectTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val isSelected = currentLanguage == lang
                            val label = when (lang) {
                                AppLanguage.SYSTEM -> "${lang.titleDe} / ${lang.titleEn}"
                                AppLanguage.GERMAN -> "${lang.titleDe} (${lang.titleEn})"
                                AppLanguage.ENGLISH -> "${lang.titleEn} (${lang.titleDe})"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelected) ScadGold.copy(alpha = 0.15f) else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        currentLanguage = lang
                                        LanguageManager.setSavedLanguage(context, lang)
                                        viewModel.onLanguageChanged()
                                        showLanguageDialog = false
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        currentLanguage = lang
                                        LanguageManager.setSavedLanguage(context, lang)
                                        viewModel.onLanguageChanged()
                                        showLanguageDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = ScadGold,
                                        unselectedColor = Color(0xFF888888)
                                    )
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    color = if (isSelected) ScadGold else Color.White,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showLanguageDialog = false }) {
                        Text(strings.cancel, color = Color(0xFFB0B0B0))
                    }
                },
                containerColor = DarkSurface,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
    } // CompositionLocalProvider
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SCADroidContent(
    code: String,
    currentFileName: String,
    renderState: RenderState,
    currentMesh: TriangleMesh,
    customizerParams: List<CustomizerParam>,
    logOutput: String,
    versionName: String,
    versionCode: Long,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    snackbarHostState: SnackbarHostState,
    onRender: () -> Unit,
    onSave: () -> Unit,
    onSaveAs: () -> Unit,
    onOpenFile: () -> Unit,
    onExportStl: () -> Unit,
    onNewModelClick: () -> Unit,
    onResetSampleClick: () -> Unit,
    onClearLogs: () -> Unit,
    onLanguageClick: () -> Unit,
    onCodeChange: (String) -> Unit,
    onParameterChanged: (CustomizerParam) -> Unit,
    codeEditorContent: (@Composable (Modifier) -> Unit)? = null,
    viewportGlContent: (@Composable () -> Unit)? = null
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val staticSnapshot = LocalStaticSnapshotMode.current

    val menuItemsContent: @Composable ColumnScope.() -> Unit = {
        DropdownMenuItem(
            text = { Text(strings.newModel, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onNewModelClick()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.openFile, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onOpenFile()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.saveCode, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.Save, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onSave()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.saveCodeAs, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.SaveAs, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onSaveAs()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.exportStl, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onExportStl()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.restoreSample, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onResetSampleClick()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.clearConsole, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color(0xFFAAAAAA)) },
            onClick = {
                onMenuExpandedChange(false)
                onClearLogs()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.language, color = Color.White) },
            leadingIcon = { Icon(Icons.Default.Language, contentDescription = null, tint = ScadGold) },
            onClick = {
                onMenuExpandedChange(false)
                onLanguageClick()
            }
        )
        HorizontalDivider(color = Color(0xFF333333), modifier = Modifier.padding(vertical = 4.dp))
        DropdownMenuItem(
            text = {
                Text(
                    text = "${strings.version} $versionName (${strings.build} $versionCode)",
                    color = Color(0xFF888888),
                    style = MaterialTheme.typography.labelSmall
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF888888),
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = { }
        )
    }

    val navItems = listOf(
        GlidingNavItem(strings.tabCode, Icons.Default.Code),
        GlidingNavItem(strings.tab3dView, Icons.Default.ViewInAr),
        GlidingNavItem(strings.tabParameters, Icons.Default.Tune),
        GlidingNavItem(strings.tabConsole, Icons.Default.Terminal)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DarkBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "SCADroid",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    actions = {
                        // Render-Button: Button-to-progress Mikro-Interaktion + Haptik
                        val isEvaluating = renderState is RenderState.Evaluating
                        val progressAnim = remember { Animatable(if (isEvaluating) 1f else 0f) }
                        LaunchedEffect(isEvaluating) {
                            val target = if (isEvaluating) 1f else 0f
                            if (staticSnapshot) {
                                progressAnim.snapTo(target)
                            } else {
                                withContext(ForceMotionDurationScale) {
                                    progressAnim.animateTo(target, animationSpec = tween(180))
                                }
                            }
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRender()
                                onSelectTab(1)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScadGold,
                                contentColor = Color(0xFF121212)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = 0.8f,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            ) {
                                val t = progressAnim.value
                                if (t >= 0.5f) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.graphicsLayer {
                                            alpha = ((t - 0.5f) * 2f).coerceIn(0f, 1f)
                                            val s = 0.92f + 0.08f * ((t - 0.5f) * 2f).coerceIn(0f, 1f)
                                            scaleX = s
                                            scaleY = s
                                        }
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF121212)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            strings.rendering,
                                            color = Color(0xFF121212),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.graphicsLayer {
                                            alpha = ((0.5f - t) * 2f).coerceIn(0f, 1f)
                                            val s = 0.92f + 0.08f * ((0.5f - t) * 2f).coerceIn(0f, 1f)
                                            scaleX = s
                                            scaleY = s
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = strings.render,
                                            tint = Color(0xFF121212),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            strings.render,
                                            color = Color(0xFF121212),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }

                        // Schnell-Speichern Button (Direktes Speichern bzw. Einmalige Ortsabfrage)
                        IconButton(
                            onClick = onSave,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = strings.saveCode,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // More Menu (Speichern, STL-Export, Öffnen, Sprache etc.) mit Origin-aware Animation
                        Box {
                            IconButton(
                                onClick = { onMenuExpandedChange(true) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = strings.menu,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            if (!staticSnapshot) {
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { onMenuExpandedChange(false) },
                                    modifier = Modifier.background(DarkSurface)
                                ) {
                                    OriginAwareMenuContent(
                                        expanded = menuExpanded,
                                        transformOrigin = TransformOrigin(1f, 0f),
                                        content = menuItemsContent
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF16181D)
                    )
                )
            },
            bottomBar = {
                GlidingBottomNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelect = onSelectTab,
                    containerColor = Color(0xFF16181D),
                    indicatorColor = ScadGold,
                    selectedIconColor = Color(0xFF121212),
                    selectedTextColor = ScadGold,
                    unselectedColor = Color(0xFFAAAAAA)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkBackground)
                    .padding(innerPadding)
            ) {
                if (codeEditorContent != null) {
                    if (selectedTab == 0) {
                        codeEditorContent(Modifier.fillMaxSize())
                    }
                } else {
                    CodeEditorView(
                        code = code,
                        onCodeChange = onCodeChange,
                        isVisible = (selectedTab == 0),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                when (selectedTab) {
                    1 -> ViewportScreen(
                        renderState = renderState,
                        mesh = currentMesh,
                        glSurfaceContent = viewportGlContent
                    )
                    2 -> CustomizerView(
                        parameters = customizerParams,
                        onParameterChanged = onParameterChanged
                    )
                    3 -> {
                        // Professionelles Dark Terminal für Logs und Ausgaben
                        val scrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0D0F12))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkSurface, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, tint = ScadGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.terminalHeader,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = onClearLogs,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = strings.clearConsole, tint = Color(0xFFAAAAAA))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(Color(0xFF08090C), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                    .border(1.dp, DarkBorder, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                    .padding(12.dp)
                                    .verticalScroll(scrollState)
                            ) {
                                Text(
                                    text = logOutput,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = ConsoleText,
                                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.3
                                )
                            }
                        }
                    }
                }
            }
        }

        // Static snapshot overlay so Paparazzi captures the open DropdownMenu crisply
        if (staticSnapshot && menuExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x55000000))
            )
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(6.dp),
                shadowElevation = 8.dp,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, end = 8.dp)
                    .widthIn(min = 210.dp, max = 260.dp)
                    .border(1.dp, DarkBorder, RoundedCornerShape(6.dp))
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    content = menuItemsContent
                )
            }
        }
    }
}
