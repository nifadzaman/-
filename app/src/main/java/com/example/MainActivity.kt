package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.StudioDestination
import com.example.data.TemplateRepository
import com.example.ui.StudioViewModel
import com.example.ui.components.SaveTemplateSheet
import com.example.ui.components.SvgPreviewCanvas
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.VectorSnapTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VectorSnapTheme {
                VectorSnapAppRoot()
            }
        }
    }
}

@Composable
private fun VectorSnapAppRoot() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            VectorSnapWorkspace(
                currentUserId = user.uid,
                userEmail = user.email,
                onSignOutComplete = { currentUser = auth.currentUser },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VectorSnapWorkspace(
    currentUserId: String,
    userEmail: String?,
    onSignOutComplete: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(TemplateRepository(db), currentUserId)
            }
        },
    )

    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val templatesState by viewModel.templatesState.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(StudioDestination.STUDIO) }
    var showSaveSheet by remember { mutableStateOf(false) }
    var showFullscreenPreview by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(editorState.snackbarMessage) {
        val msg = editorState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    if (currentDestination != StudioDestination.STUDIO) {
        BackHandler { currentDestination = StudioDestination.STUDIO }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_icon_foreground_1798653069457),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                            Column {
                                Text(
                                    text = when (currentDestination) {
                                        StudioDestination.STUDIO -> editorState.activeTemplateTitle
                                        StudioDestination.TEMPLATES -> stringResource(R.string.nav_templates)
                                        StudioDestination.EXPORT -> stringResource(R.string.nav_export)
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (currentDestination == StudioDestination.STUDIO) {
                                    val subtitle = buildString {
                                        append(editorState.activeTemplateCategory.displayName)
                                        if (editorState.activeTemplateId != null) append(" • Synced")
                                        if (editorState.isDirty) append(" • Edited")
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSaveSheet = true },
                            modifier = Modifier.testTag("topbar_save_template_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.action_save_template),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showAccountMenu = true },
                                modifier = Modifier.testTag("account_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountCircle,
                                    contentDescription = stringResource(R.string.cd_account_menu),
                                )
                            }
                            DropdownMenu(
                                expanded = showAccountMenu,
                                onDismissRequest = { showAccountMenu = false },
                            ) {
                                if (!userEmail.isNullOrBlank()) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = userEmail,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        onClick = {},
                                        enabled = false,
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_sign_out)) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onSignOutComplete,
                                        )
                                    },
                                    modifier = Modifier.testTag("sign_out_menu_item"),
                                )
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        StudioDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = destinationLabel(dest),
                                    )
                                },
                                label = { Text(destinationLabel(dest)) },
                                modifier = Modifier.testTag("nav_bar_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        StudioDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = destinationLabel(dest),
                                    )
                                },
                                label = { Text(destinationLabel(dest)) },
                                modifier = Modifier.testTag("nav_rail_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDestination) {
                        StudioDestination.STUDIO -> StudioScreen(
                            state = editorState,
                            onSelectTab = viewModel::selectEditorTab,
                            onSelectBackdrop = viewModel::selectBackdrop,
                            onCodeChange = viewModel::updateSvgCode,
                            onFormatCode = viewModel::formatSvgCode,
                            onSelectTextNode = viewModel::selectTextNode,
                            onUpdateTextNode = viewModel::updateTextNode,
                            onAddTextLayer = viewModel::addTextLayer,
                            onDeleteTextLayer = viewModel::deleteTextLayer,
                            onOpenSaveSheet = { showSaveSheet = true },
                            onGoToExport = { currentDestination = StudioDestination.EXPORT },
                            onExpandPreview = { showFullscreenPreview = true },
                            onNotify = viewModel::showMessage,
                        )
                        StudioDestination.TEMPLATES -> TemplatesScreen(
                            templatesState = templatesState,
                            activeTemplateId = editorState.activeTemplateId,
                            onOpenSavedTemplate = { tpl ->
                                viewModel.loadSavedTemplate(tpl)
                                currentDestination = StudioDestination.STUDIO
                            },
                            onOpenStarterTemplate = { starter ->
                                viewModel.loadStarterTemplate(starter)
                                currentDestination = StudioDestination.STUDIO
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDuplicateTemplate = viewModel::duplicateTemplate,
                            onDeleteTemplate = viewModel::deleteTemplate,
                            onSaveCurrentClick = { showSaveSheet = true },
                        )
                        StudioDestination.EXPORT -> ExportScreen(
                            state = editorState,
                            onFormatChange = viewModel::setExportFormat,
                            onPresetChange = viewModel::setExportPreset,
                            onQualityChange = viewModel::setExportQuality,
                            onFileNameChange = viewModel::setExportFileName,
                            onSelectBackdrop = viewModel::selectBackdrop,
                            onDownloadClick = { viewModel.downloadPhoto(context) },
                            onShareClick = {
                                viewModel.sharePhoto(context) { intent ->
                                    context.startActivity(Intent.createChooser(intent, "Share VectorSnap Photo"))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showSaveSheet) {
        SaveTemplateSheet(
            svgCode = editorState.svgCode,
            initialTitle = editorState.activeTemplateTitle,
            initialCategory = editorState.activeTemplateCategory,
            initialBgHex = editorState.backdropHex,
            hasActiveSavedTemplate = editorState.activeTemplateId != null,
            isSaving = editorState.isSavingTemplate,
            onDismiss = { showSaveSheet = false },
            onSaveNew = { title, cat, bgHex ->
                viewModel.saveAsNewTemplate(title, cat, bgHex) {
                    showSaveSheet = false
                }
            },
            onUpdateExisting = { title, cat, bgHex ->
                viewModel.updateActiveTemplate(title, cat, bgHex) {
                    showSaveSheet = false
                }
            },
        )
    }

    if (showFullscreenPreview) {
        Dialog(
            onDismissRequest = { showFullscreenPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = editorState.activeTemplateTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(onClick = { showFullscreenPreview = false }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close_dialog),
                            )
                        }
                    }
                    SvgPreviewCanvas(
                        svgCode = editorState.svgCode,
                        dimensions = editorState.dimensions,
                        backdropHex = editorState.backdropHex,
                        parseError = editorState.parseError,
                        renderMaxPx = 1600,
                        contentPadding = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun destinationLabel(dest: StudioDestination): String = when (dest) {
    StudioDestination.STUDIO -> stringResource(R.string.nav_studio)
    StudioDestination.TEMPLATES -> stringResource(R.string.nav_templates)
    StudioDestination.EXPORT -> stringResource(R.string.nav_export)
}

private fun destinationIcon(dest: StudioDestination, selected: Boolean) = when (dest) {
    StudioDestination.STUDIO -> if (selected) Icons.Rounded.Draw else Icons.Outlined.Draw
    StudioDestination.TEMPLATES -> if (selected) Icons.Rounded.Bookmarks else Icons.Outlined.Bookmarks
    StudioDestination.EXPORT -> if (selected) Icons.Rounded.Download else Icons.Outlined.Download
}
