package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.components.LumivoTopBar
import com.example.ui.screens.CreateImageScreen
import com.example.ui.screens.CreateVideoPlaceholderScreen
import com.example.ui.screens.EditImageScreen
import com.example.ui.screens.GalleryPlaceholderScreen
import com.example.ui.theme.LumivoTheme
import com.example.viewmodel.LumivoStudioViewModel

const val ROUTE_CREATE_IMAGE = "create_image"
const val ROUTE_EDIT_IMAGE = "edit_image"
const val ROUTE_CREATE_VIDEO = "create_video"
const val ROUTE_GALLERY = "gallery"

private data class LumivoNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val lumivoDestinations = listOf(
    LumivoNavDestination(
        route = ROUTE_CREATE_IMAGE,
        labelRes = R.string.nav_create_image,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_create_image"
    ),
    LumivoNavDestination(
        route = ROUTE_EDIT_IMAGE,
        labelRes = R.string.nav_edit_image,
        selectedIcon = Icons.Rounded.Edit,
        unselectedIcon = Icons.Outlined.Edit,
        testTag = "nav_edit_image"
    ),
    LumivoNavDestination(
        route = ROUTE_CREATE_VIDEO,
        labelRes = R.string.nav_create_video,
        selectedIcon = Icons.Rounded.MovieCreation,
        unselectedIcon = Icons.Outlined.MovieCreation,
        testTag = "nav_create_video"
    ),
    LumivoNavDestination(
        route = ROUTE_GALLERY,
        labelRes = R.string.nav_gallery,
        selectedIcon = Icons.Rounded.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_gallery"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar Firebase App Check antes de inicializar Compose o ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            LumivoTheme {
                LumivoApp()
            }
        }
    }
}

@Composable
fun LumivoApp(
    studioViewModel: LumivoStudioViewModel = viewModel(factory = LumivoStudioViewModel.provideFactory())
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_CREATE_IMAGE

    val sessionCount by studioViewModel.sessionGenerations.collectAsStateWithLifecycle()
    val createState by studioViewModel.createState.collectAsStateWithLifecycle()
    val editState by studioViewModel.editState.collectAsStateWithLifecycle()
    val savedItems by studioViewModel.sessionSavedCreations.collectAsStateWithLifecycle()
    val pendingVideoSeed by studioViewModel.pendingVideoSeedBitmap.collectAsStateWithLifecycle()

    var showBillingNotice by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        studioViewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                LumivoTopBar(
                    sessionCount = sessionCount,
                    showBillingNotice = showBillingNotice,
                    onDismissBillingNotice = { showBillingNotice = false }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        lumivoDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        lumivoDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_CREATE_IMAGE,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_CREATE_IMAGE) {
                            CreateImageScreen(
                                state = createState,
                                capabilities = studioViewModel.capabilities,
                                onPromptChange = studioViewModel::updatePrompt,
                                onAspectRatioChange = studioViewModel::updateAspectRatio,
                                onContentTypeChange = studioViewModel::updateContentType,
                                onCameraLightChange = studioViewModel::updateCameraLight,
                                onVariantCountChange = studioViewModel::updateVariantCount,
                                onToggleProModel = studioViewModel::toggleProModel,
                                onAddReferences = { uris ->
                                    studioViewModel.addReferenceImages(context, uris)
                                },
                                onRemoveReference = studioViewModel::removeReferenceImage,
                                onEnhancePrompt = studioViewModel::enhancePrompt,
                                onSurpriseMe = studioViewModel::generateSurprisePrompt,
                                onGenerate = studioViewModel::generateImages,
                                onDismissError = studioViewModel::dismissCreateError,
                                onEditVariant = { variant ->
                                    studioViewModel.loadImageIntoEditor(
                                        bitmap = variant.bitmap,
                                        sourceDescription = "Variante #${variant.index}"
                                    )
                                    navigateToTab(ROUTE_EDIT_IMAGE)
                                },
                                onDownloadBitmap = { bmp ->
                                    studioViewModel.downloadBitmap(context, bmp)
                                },
                                onSaveVariant = { variant ->
                                    studioViewModel.saveToSessionGallery(
                                        bitmap = variant.bitmap,
                                        prompt = variant.finalPrompt,
                                        sourceLabel = "Imagen creada"
                                    )
                                }
                            )
                        }

                        composable(ROUTE_EDIT_IMAGE) {
                            EditImageScreen(
                                state = editState,
                                capabilities = studioViewModel.capabilities,
                                onPickImage = { uri ->
                                    studioViewModel.pickImageForEditor(context, uri)
                                },
                                onInstructionChange = studioViewModel::updateEditInstruction,
                                onApplyQuickTemplate = studioViewModel::applyQuickEditTemplate,
                                onToggleBrushMode = studioViewModel::toggleBrushMode,
                                onStrokeCompleted = studioViewModel::addBrushStroke,
                                onClearBrush = studioViewModel::clearBrushStrokes,
                                onToggleCompare = studioViewModel::toggleCompareMode,
                                onCompareSliderChange = studioViewModel::updateCompareSlider,
                                onUndo = studioViewModel::undoEdit,
                                onRedo = studioViewModel::redoEdit,
                                onApplyEdit = studioViewModel::applyEdit,
                                onDismissError = studioViewModel::dismissEditError,
                                onDownloadBitmap = { bmp ->
                                    studioViewModel.downloadBitmap(context, bmp)
                                },
                                onSendToVideo = { bmp ->
                                    studioViewModel.sendBitmapToVideo(bmp)
                                    navigateToTab(ROUTE_CREATE_VIDEO)
                                },
                                onSaveToGallery = { bmp, prompt ->
                                    studioViewModel.saveToSessionGallery(
                                        bitmap = bmp,
                                        prompt = prompt,
                                        sourceLabel = "Imagen editada"
                                    )
                                }
                            )
                        }

                        composable(ROUTE_CREATE_VIDEO) {
                            CreateVideoPlaceholderScreen(
                                pendingSeedBitmap = pendingVideoSeed
                            )
                        }

                        composable(ROUTE_GALLERY) {
                            GalleryPlaceholderScreen(
                                sessionSavedItems = savedItems,
                                onOpenInEditor = { item ->
                                    studioViewModel.loadImageIntoEditor(
                                        bitmap = item.bitmap,
                                        sourceDescription = item.sourceLabel
                                    )
                                    navigateToTab(ROUTE_EDIT_IMAGE)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
