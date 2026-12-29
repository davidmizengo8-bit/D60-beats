package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.audio.BeatSynthEngine
import com.example.data.firebase.D60FirestoreRepository
import com.example.data.firebase.isVerifiedAdmin
import com.example.data.firebase.signOut
import com.example.ui.AppTab
import com.example.ui.D60ViewModel
import com.example.ui.PriceFilter
import com.example.ui.components.MiniAudioPlayer
import com.example.ui.components.StudioLogoWordmark
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LicensesScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.sheets.BeatDetailSheet
import com.example.ui.sheets.BeatEditorSheet
import com.example.ui.sheets.CartSheet
import com.example.ui.sheets.CheckoutSheet
import com.example.ui.sheets.DeleteBeatConfirmDialog
import com.example.ui.sheets.LicenseCertificateSheet
import com.example.ui.sheets.StoreConfigEditorSheet
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.D60BeatsTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCoralDim
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldDim
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextOnGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            D60BeatsTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val isAdmin = user.isVerifiedAdmin()
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty().ifBlank { email.substringBefore("@") }
        key(uid) {
            D60AuthenticatedApp(
                uid = uid,
                userEmail = email,
                userDisplayName = displayName,
                isAdmin = isAdmin,
                onSignedOut = { currentUser = null },
            )
        }
    }
}

private data class NavTabMeta(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun D60AuthenticatedApp(
    uid: String,
    userEmail: String,
    userDisplayName: String,
    isAdmin: Boolean,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: D60ViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val repo = D60FirestoreRepository(
                    context = context.applicationContext,
                    synthEngine = BeatSynthEngine(),
                )
                D60ViewModel(
                    repository = repo,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName,
                    isAdmin = isAdmin,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val navTabs = remember(isAdmin) {
        buildList {
            add(NavTabMeta(AppTab.DISCOVER, Icons.Filled.Explore, Icons.Outlined.Explore))
            add(NavTabMeta(AppTab.CATALOG, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic))
            add(NavTabMeta(AppTab.LICENSES, Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser))
            add(NavTabMeta(AppTab.VAULT, Icons.Filled.Folder, Icons.Outlined.Folder))
            if (isAdmin) {
                add(NavTabMeta(AppTab.ADMIN, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings))
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    BackHandler(enabled = uiState.activeTab != AppTab.DISCOVER) {
        viewModel.selectTab(AppTab.DISCOVER)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (uiState.playingBeat != null) 72.dp else 8.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceElevated,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        topBar = {
            Column(modifier = Modifier.background(ObsidianBg)) {
                TopAppBar(
                    title = {
                        StudioLogoWordmark(
                            tagline = uiState.storeConfig?.brandTagline?.takeIf { it.isNotBlank() }
                                ?: if (isAdmin) "ADMIN STUDIO" else "INSTRUMENTAL MARKET",
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianBg,
                        titleContentColor = TextPrimary,
                    ),
                    actions = {
                        if (uiState.activeTab != AppTab.CATALOG) {
                            IconButton(
                                onClick = { viewModel.navigateToCatalog(PriceFilter.ALL, "All") },
                                modifier = Modifier.testTag("topbar_search_button"),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search beats", tint = TextPrimary)
                            }
                        }

                        IconButton(
                            onClick = { viewModel.openCartSheet() },
                            modifier = Modifier.testTag("topbar_cart_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.cartItems.isNotEmpty()) {
                                        Badge(containerColor = StudioGold, contentColor = TextOnGold) {
                                            Text(
                                                text = uiState.cartItems.size.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingBag,
                                    contentDescription = "Open license cart",
                                    tint = if (uiState.cartItems.isNotEmpty()) StudioGold else TextPrimary,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                            },
                            modifier = Modifier.testTag("topbar_sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out",
                                tint = TextSecondary,
                            )
                        }
                    },
                )
                HorizontalDivider(color = BorderSubtle, thickness = 0.75.dp)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                HorizontalDivider(color = BorderSubtle, thickness = 0.75.dp)
                NavigationBar(
                    containerColor = SurfaceDark,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp,
                ) {
                    navTabs.forEach { meta ->
                        val selected = uiState.activeTab == meta.tab
                        val badgeCount = if (meta.tab == AppTab.VAULT) uiState.licenseRecords.size else 0
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(meta.tab) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (badgeCount > 0 && !selected) {
                                            Badge(containerColor = StudioGoldDim, contentColor = StudioGold) {
                                                Text(badgeCount.toString(), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                        contentDescription = meta.tab.label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = meta.tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = StudioGold,
                                selectedTextColor = StudioGold,
                                indicatorColor = StudioGoldDim,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag("nav_tab_${meta.tab.name.lowercase()}"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (uiState.errorBanner != null) {
                        Surface(
                            color = StudioCoralDim,
                            border = BorderStroke(0.75.dp, StudioCoral.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = uiState.errorBanner!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioCoral,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = viewModel::dismissErrorBanner) {
                                    Text("Dismiss", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    val contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding(),
                    )
                    when (uiState.activeTab) {
                        AppTab.DISCOVER -> DiscoverScreen(
                            uiState = uiState,
                            onTogglePlay = viewModel::togglePlay,
                            onOpenDetail = viewModel::openBeatDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDownloadFree = viewModel::downloadFreeBeat,
                            onNavigateCatalog = viewModel::navigateToCatalog,
                            onOpenLicenses = { viewModel.selectTab(AppTab.LICENSES) },
                            onAdminPublishBeat = viewModel::openNewBeatEditor,
                            onAdminEditStorefront = viewModel::openStoreConfigEditor,
                            contentPadding = contentPadding,
                        )

                        AppTab.CATALOG -> CatalogScreen(
                            uiState = uiState,
                            onQueryChange = viewModel::updateSearchQuery,
                            onGenreSelect = viewModel::selectGenre,
                            onPriceFilterSelect = viewModel::selectPriceFilter,
                            onSortSelect = viewModel::selectSortOption,
                            onTogglePlay = viewModel::togglePlay,
                            onOpenDetail = viewModel::openBeatDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDownloadFree = viewModel::downloadFreeBeat,
                            contentPadding = contentPadding,
                        )

                        AppTab.LICENSES -> LicensesScreen(
                            onBrowseFree = { viewModel.navigateToCatalog(PriceFilter.FREE, "All") },
                            onBrowsePaid = { viewModel.navigateToCatalog(PriceFilter.PAID, "All") },
                            contentPadding = contentPadding,
                        )

                        AppTab.VAULT -> VaultScreen(
                            uiState = uiState,
                            onSelectSection = viewModel::selectVaultSection,
                            onTogglePlay = viewModel::togglePlay,
                            onOpenDetail = viewModel::openBeatDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDownloadFree = viewModel::downloadFreeBeat,
                            onOpenCertificate = viewModel::openCertificate,
                            onShareWav = viewModel::shareWav,
                            onBrowseCatalog = { filter -> viewModel.navigateToCatalog(filter, "All") },
                            contentPadding = contentPadding,
                        )

                        AppTab.ADMIN -> if (isAdmin) {
                            AdminScreen(
                                uiState = uiState,
                                onAddBeat = viewModel::openNewBeatEditor,
                                onEditBeat = viewModel::openEditBeatEditor,
                                onDeleteBeat = viewModel::requestDeleteBeat,
                                onEditStorefront = viewModel::openStoreConfigEditor,
                                contentPadding = contentPadding,
                            )
                        }
                    }
                }

                val playingBeat = uiState.playingBeat
                AnimatedVisibility(
                    visible = playingBeat != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    if (playingBeat != null) {
                        MiniAudioPlayer(
                            beat = playingBeat,
                            playbackState = uiState.playbackState,
                            onTogglePlay = { viewModel.togglePlay(playingBeat) },
                            onNext = viewModel::skipNextBeat,
                            onOpenDetail = { viewModel.openBeatDetail(playingBeat) },
                        )
                    }
                }
            }
        }
    }

    // Artist Sheets
    val selectedBeat = uiState.selectedBeatForSheet
    if (selectedBeat != null) {
        BeatDetailSheet(
            beat = selectedBeat,
            selectedTier = uiState.selectedTierForSheet,
            playbackState = uiState.playbackState,
            isFavorite = selectedBeat.id in uiState.favoriteIds,
            isProcessing = uiState.isProcessingAction,
            onDismiss = viewModel::closeBeatDetail,
            onTogglePlay = { viewModel.togglePlay(selectedBeat) },
            onSeek = { progress ->
                if (uiState.playbackState.beatId != selectedBeat.id) {
                    viewModel.togglePlay(selectedBeat)
                }
                viewModel.seekAudio(progress)
            },
            onToggleFavorite = { viewModel.toggleFavorite(selectedBeat.id) },
            onSelectTier = viewModel::selectLicenseTier,
            onDownloadFree = { viewModel.downloadFreeBeat(selectedBeat) },
            onAddToCart = { viewModel.addSelectedTierToCart(selectedBeat, uiState.selectedTierForSheet) },
            onBuyNow = { viewModel.buyNowWithCheckout(selectedBeat, uiState.selectedTierForSheet) },
        )
    }

    if (uiState.showCartSheet) {
        CartSheet(
            cartItems = uiState.cartItems,
            total = uiState.cartTotal,
            onDismiss = viewModel::closeCartSheet,
            onRemoveItem = viewModel::removeFromCart,
            onProceedToCheckout = viewModel::openCheckoutSheet,
        )
    }

    if (uiState.showCheckoutSheet) {
        CheckoutSheet(
            cartItems = uiState.cartItems,
            total = uiState.cartTotal,
            artistName = uiState.buyerArtistName,
            email = uiState.buyerEmail,
            selectedPaymentMethod = uiState.selectedPaymentMethod,
            acceptedTerms = uiState.acceptedTerms,
            isProcessing = uiState.isProcessingAction,
            onDismiss = viewModel::closeCheckoutSheet,
            onArtistNameChange = viewModel::updateBuyerArtistName,
            onEmailChange = viewModel::updateBuyerEmail,
            onPaymentMethodSelect = viewModel::selectPaymentMethod,
            onAcceptedTermsChange = viewModel::toggleAcceptedTerms,
            onConfirmCheckout = viewModel::completeCheckout,
        )
    }

    val cert = uiState.activeCertificate
    if (cert != null) {
        LicenseCertificateSheet(
            record = cert,
            onDismiss = viewModel::closeCertificate,
            onShareWav = { viewModel.shareWav(cert) },
            onShareCertificate = { viewModel.shareCertificate(cert) },
        )
    }

    // Admin Sheets (strictly gated by verified isAdmin)
    if (isAdmin && uiState.showBeatEditorSheet) {
        BeatEditorSheet(
            existingBeat = uiState.editingBeat,
            isProcessing = uiState.isProcessingAction,
            onDismiss = viewModel::closeBeatEditor,
            onSave = viewModel::saveBeat,
        )
    }

    if (isAdmin && uiState.showStoreConfigSheet) {
        StoreConfigEditorSheet(
            current = uiState.storeConfig,
            isProcessing = uiState.isProcessingAction,
            onDismiss = viewModel::closeStoreConfigEditor,
            onSave = viewModel::saveStoreConfig,
        )
    }

    val pendingDelete = uiState.beatPendingDelete
    if (isAdmin && pendingDelete != null) {
        DeleteBeatConfirmDialog(
            beat = pendingDelete,
            onConfirm = viewModel::confirmDeleteBeat,
            onDismiss = viewModel::cancelDeleteBeat,
        )
    }
}
