package com.example.ui.navigation

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.KlsRepository
import com.example.model.AppUser
import com.example.model.InventoryItem
import com.example.model.LeadItem
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.rememberKlsLogoPainter
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AllocationsScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LeadsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsCardWhite
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.KlsNavyTint
import com.example.ui.theme.KlsSlateBg
import com.example.ui.theme.KlsSurfaceVariant
import com.example.ui.viewmodel.AuthSessionState
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.OperationsViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_LEADS = "leads"
const val ROUTE_INVENTORY = "inventory"
const val ROUTE_ALLOCATIONS = "allocations"
const val ROUTE_ADMIN = "admin"

private data class DrawerNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun KlsMgmRoot(repository: KlsRepository) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(repository))
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val isBusy by authViewModel.isBusy.collectAsStateWithLifecycle()
    val authMessage by authViewModel.authMessage.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        AuthSessionState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KlsSlateBg),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = KlsNavy)
            }
        }
        AuthSessionState.Unauthenticated -> {
            LoginScreen(
                isBusy = isBusy,
                authMessage = authMessage,
                onSetBusy = authViewModel::setBusy,
                onAuthError = authViewModel::showError,
                onGoogleIdToken = authViewModel::signInWithGoogleIdToken,
                onDismissMessage = authViewModel::clearMessage
            )
        }
        is AuthSessionState.Authenticated -> {
            key(state.user.uid) {
                AuthenticatedAppShell(
                    user = state.user,
                    repository = repository,
                    onSignOut = {
                        scope.launch {
                            withContext(NonCancellable) {
                                try {
                                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                } catch (e: Exception) {
                                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                                } finally {
                                    authViewModel.signOut()
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    user: AppUser,
    repository: KlsRepository,
    onSignOut: () -> Unit
) {
    val opsViewModel: OperationsViewModel = viewModel(
        key = user.uid,
        factory = OperationsViewModel.Factory(repository, user)
    )
    val opsState by opsViewModel.uiState.collectAsStateWithLifecycle()
    val leadSearch by opsViewModel.leadSearchQuery.collectAsStateWithLifecycle()
    val leadStage by opsViewModel.selectedLeadStage.collectAsStateWithLifecycle()
    val leadProperty by opsViewModel.selectedPropertyType.collectAsStateWithLifecycle()
    val invSearch by opsViewModel.inventorySearchQuery.collectAsStateWithLifecycle()
    val invCategory by opsViewModel.selectedCategory.collectAsStateWithLifecycle()
    val invLowOrOut by opsViewModel.onlyLowOrOutStock.collectAsStateWithLifecycle()
    val allocStatus by opsViewModel.selectedAllocationStatus.collectAsStateWithLifecycle()

    var pendingLeadSelection by remember { mutableStateOf<LeadItem?>(null) }
    var pendingInventorySelection by remember { mutableStateOf<InventoryItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(opsViewModel) {
        opsViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val navItems = remember(user.isAdmin) {
        buildList {
            add(DrawerNavItem(ROUTE_OVERVIEW, "Overview", Icons.Default.Dashboard, "nav_overview"))
            add(DrawerNavItem(ROUTE_LEADS, "Lead Pipeline", Icons.Default.Leaderboard, "nav_leads"))
            add(DrawerNavItem(ROUTE_INVENTORY, "Inventory", Icons.Default.Inventory2, "nav_inventory"))
            add(DrawerNavItem(ROUTE_ALLOCATIONS, "Allocations", Icons.Default.AssignmentTurnedIn, "nav_allocations"))
            if (user.isAdmin) {
                add(DrawerNavItem(ROUTE_ADMIN, "Custom Fields & Admin", Icons.Default.AdminPanelSettings, "nav_admin"))
            }
        }
    }

    fun navigateTo(route: String) {
        scope.launch { drawerState.close() }
        navController.navigate(route) {
            popUpTo(ROUTE_OVERVIEW) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val screenTitle = when (currentRoute) {
        ROUTE_LEADS -> "Lead Pipeline"
        ROUTE_INVENTORY -> "Inventory"
        ROUTE_ALLOCATIONS -> "Allocations"
        ROUTE_ADMIN -> "Admin"
        else -> "Overview"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = KlsCardWhite,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KlsSlateBg,
                            border = BorderStroke(1.dp, KlsBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Image(
                                    painter = rememberKlsLogoPainter(),
                                    contentDescription = stringResource(id = R.string.cd_kls_logo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(id = R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KlsNavy
                                )
                                Text(
                                    text = stringResource(id = R.string.company_short_name),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KlsMuted
                                )
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = KlsBorder)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KlsInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KlsMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                                RoleBadge(role = user.role)
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = item.title,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null
                                    )
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = KlsNavyTint,
                                    selectedIconColor = KlsNavy,
                                    selectedTextColor = KlsNavy,
                                    unselectedIconColor = KlsMuted,
                                    unselectedTextColor = KlsInk
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .testTag(item.testTag)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        border = BorderStroke(1.dp, KlsBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = KlsCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = KlsCrimson, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = KlsSlateBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Surface(
                    color = KlsCardWhite,
                    shadowElevation = 0.dp
                ) {
                    Column {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = screenTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = KlsInk
                                    )
                                    Text(
                                        text = "KLS MGM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KlsMuted
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = stringResource(id = R.string.cd_open_drawer),
                                        tint = KlsNavy
                                    )
                                }
                            },
                            actions = {
                                if (!user.isAdmin) {
                                    StatusPill(
                                        text = "View Only",
                                        containerColor = KlsSurfaceVariant,
                                        contentColor = KlsMuted,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                } else {
                                    StatusPill(
                                        text = "Admin",
                                        containerColor = KlsNavyTint,
                                        contentColor = KlsNavy,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = KlsCardWhite
                            )
                        )
                        HorizontalDivider(color = KlsBorder)
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_OVERVIEW
                ) {
                    composable(ROUTE_OVERVIEW) {
                        OverviewScreen(
                            state = opsState,
                            isAdmin = user.isAdmin,
                            onSeedCatalog = opsViewModel::seedStarterCatalog,
                            onNavigateToLeads = { navigateTo(ROUTE_LEADS) },
                            onNavigateToInventory = { navigateTo(ROUTE_INVENTORY) },
                            onNavigateToAllocations = { navigateTo(ROUTE_ALLOCATIONS) },
                            onSelectLead = { lead ->
                                pendingLeadSelection = lead
                                navigateTo(ROUTE_LEADS)
                            },
                            onSelectInventory = { item ->
                                pendingInventorySelection = item
                                navigateTo(ROUTE_INVENTORY)
                            }
                        )
                    }
                    composable(ROUTE_LEADS) {
                        LeadsScreen(
                            state = opsState,
                            isAdmin = user.isAdmin,
                            searchQuery = leadSearch,
                            selectedStage = leadStage,
                            selectedPropertyType = leadProperty,
                            onSearchChange = { opsViewModel.leadSearchQuery.value = it },
                            onStageChange = { opsViewModel.selectedLeadStage.value = it },
                            onPropertyTypeChange = { opsViewModel.selectedPropertyType.value = it },
                            onSaveLead = opsViewModel::saveLead,
                            onUpdateStage = opsViewModel::updateLeadStage,
                            onDeleteLead = opsViewModel::deleteLead,
                            onCreateAllocation = opsViewModel::createAllocation,
                            onCreateCustomField = { opsViewModel.saveCustomField(it) },
                            initialSelectedLead = pendingLeadSelection,
                            onConsumeInitialSelection = { pendingLeadSelection = null }
                        )
                    }
                    composable(ROUTE_INVENTORY) {
                        InventoryScreen(
                            state = opsState,
                            isAdmin = user.isAdmin,
                            searchQuery = invSearch,
                            selectedCategory = invCategory,
                            onlyLowOrOut = invLowOrOut,
                            onSearchChange = { opsViewModel.inventorySearchQuery.value = it },
                            onCategoryChange = { opsViewModel.selectedCategory.value = it },
                            onToggleLowOrOut = { opsViewModel.onlyLowOrOutStock.value = it },
                            onSaveItem = opsViewModel::saveInventoryItem,
                            onAdjustStock = opsViewModel::adjustInventoryStock,
                            onDeleteItem = opsViewModel::deleteInventoryItem,
                            onCreateCustomField = { opsViewModel.saveCustomField(it) },
                            initialSelectedItem = pendingInventorySelection,
                            onConsumeInitialSelection = { pendingInventorySelection = null }
                        )
                    }
                    composable(ROUTE_ALLOCATIONS) {
                        AllocationsScreen(
                            state = opsState,
                            isAdmin = user.isAdmin,
                            selectedStatus = allocStatus,
                            onStatusChange = { opsViewModel.selectedAllocationStatus.value = it },
                            onCreateAllocation = opsViewModel::createAllocation,
                            onFulfillAllocation = opsViewModel::fulfillAllocation,
                            onReleaseAllocation = opsViewModel::releaseAllocation
                        )
                    }
                    if (user.isAdmin) {
                        composable(ROUTE_ADMIN) {
                            AdminScreen(
                                state = opsState,
                                currentUser = user,
                                onCreateCustomField = { opsViewModel.saveCustomField(it) },
                                onDeleteCustomField = opsViewModel::deleteCustomField,
                                onToggleUserRole = opsViewModel::toggleUserRole,
                                onSeedCatalog = opsViewModel::seedStarterCatalog
                            )
                        }
                    }
                }
            }
        }
    }
}
