package com.example.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BeHisabiApplication
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOutGoogle
import com.example.domain.util.DateUtils
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.delay
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonthlyReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val REPORTS = "reports"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val ADD_EDIT = "add_edit?txId={txId}"

    fun addEdit(txId: Long? = null): String =
        if (txId != null && txId > 0L) "add_edit?txId=$txId" else "add_edit?txId=-1"
}

private data class BottomTab(
    val route: String,
    val labelSelector: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, { it.navHome }, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomTab(Routes.TRANSACTIONS, { it.navTransactions }, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    BottomTab(Routes.REPORTS, { it.navReports }, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    BottomTab(Routes.CATEGORIES, { it.navCategories }, Icons.Filled.Category, Icons.Outlined.Category, "nav_categories"),
    BottomTab(Routes.SETTINGS, { it.navSettings }, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun BeHisabiApp(
    viewModel: BeHisabiViewModel,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val app = context.applicationContext as BeHisabiApplication
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Keep Home & Reports synchronized with live day/date on resume, midnight rollover, and date/time changes
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCurrentDateIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        while (true) {
            delay(DateUtils.millisUntilNextMidnight())
            viewModel.refreshCurrentDateIfNeeded()
        }
    }

    DisposableEffect(context, viewModel) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.refreshCurrentDateIfNeeded()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val user = currentUser
    if (user != null && user.uid.isNotBlank()) {
        // Strictly gate CloudSyncViewModel behind authenticated non-blank UID
        key(user.uid) {
            val cloudSyncViewModel: CloudSyncViewModel = viewModel(
                key = user.uid,
                factory = CloudSyncViewModel.factory(
                    app = app,
                    uid = user.uid,
                    email = user.email,
                    displayName = user.displayName
                )
            )
            val syncState by cloudSyncViewModel.syncState.collectAsStateWithLifecycle()

            BeHisabiMainScaffold(
                viewModel = viewModel,
                syncState = syncState,
                onSyncNow = {
                    cloudSyncViewModel.syncNow(saveManualBackup = true) { result ->
                        result
                            .onSuccess { count -> viewModel.emitMessage(strings.manualSyncSuccessMessage(count)) }
                            .onFailure { err ->
                                viewModel.emitMessage(err.localizedMessage ?: strings.syncProblemError)
                            }
                    }
                },
                onRestoreFromGmail = {
                    cloudSyncViewModel.restoreFromGmail { result ->
                        result
                            .onSuccess { count -> viewModel.onRestoredFromGmail(count) }
                            .onFailure { err ->
                                viewModel.emitMessage(strings.gmailRestoreFailedMessage(err.localizedMessage))
                            }
                    }
                },
                onDeleteAllData = {
                    viewModel.deleteAllExistingData {
                        cloudSyncViewModel.clearCloudActiveAfterLocalWipe()
                    }
                },
                onSignOut = {
                    signOutGoogle(
                        credentialManager = credentialManager,
                        scope = scope,
                        onBeforeSignOut = { cloudSyncViewModel.stopSyncBeforeSignOut() },
                        onSignOutComplete = { viewModel.emitMessage(strings.signedOutMessage) }
                    )
                }
            )
        }
    } else {
        BeHisabiMainScaffold(
            viewModel = viewModel,
            syncState = CloudSyncUiState(isSignedIn = false),
            onSyncNow = {},
            onRestoreFromGmail = {},
            onDeleteAllData = { viewModel.deleteAllExistingData() },
            onSignOut = {}
        )
    }
}

@Composable
private fun BeHisabiMainScaffold(
    viewModel: BeHisabiViewModel,
    syncState: CloudSyncUiState,
    onSyncNow: () -> Unit,
    onRestoreFromGmail: () -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevel = bottomTabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsUiState.collectAsStateWithLifecycle()
    val reportState by viewModel.reportUiState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesUiState.collectAsStateWithLifecycle()
    val dataSummary by viewModel.dataSummary.collectAsStateWithLifecycle()
    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()
    val incomeCategoryNames by viewModel.incomeCategoryNames.collectAsStateWithLifecycle()
    val expenseCategoryNames by viewModel.expenseCategoryNames.collectAsStateWithLifecycle()

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopLevel) {
                NavigationRail(
                    header = {
                        FloatingActionButton(
                            onClick = { navController.navigate(Routes.addEdit()) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_transaction")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = strings.cdAddTransaction)
                        }
                    }
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        val tabLabel = tab.labelSelector(strings)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabLabel
                                )
                            },
                            label = {
                                Text(
                                    text = tabLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (isTopLevel && !useRail) {
                        FloatingActionButton(
                            onClick = { navController.navigate(Routes.addEdit()) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_transaction")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = strings.cdAddTransaction
                            )
                        }
                    }
                },
                bottomBar = {
                    if (isTopLevel && !useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                val tabLabel = tab.labelSelector(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            uiState = homeState,
                            reportState = reportState,
                            syncState = syncState,
                            onPreviousMonth = viewModel::previousHomeMonth,
                            onNextMonth = viewModel::nextHomeMonth,
                            onSelectMonth = viewModel::selectHomeMonth,
                            onSelectReportPeriod = viewModel::selectReportPeriod,
                            onPreviousReportDay = viewModel::previousReportDay,
                            onNextReportDay = viewModel::nextReportDay,
                            onSelectReportDay = viewModel::selectReportDay,
                            onPreviousReportWeek = viewModel::previousReportWeek,
                            onNextReportWeek = viewModel::nextReportWeek,
                            onSelectReportWeekAnchor = viewModel::selectReportWeek,
                            onPreviousReportMonth = viewModel::previousReportMonth,
                            onNextReportMonth = viewModel::nextReportMonth,
                            onSelectReportMonth = viewModel::selectReportMonth,
                            onPreviousReportYear = viewModel::previousReportYear,
                            onNextReportYear = viewModel::nextReportYear,
                            onSelectCustomReportRange = viewModel::selectCustomReportRange,
                            onGeneratePdf = { viewModel.generateReportPdf(strings) },
                            onShowMessage = viewModel::emitMessage,
                            onViewAllTransactions = { navigateToTab(Routes.TRANSACTIONS) },
                            onOpenCharts = { navigateToTab(Routes.REPORTS) },
                            onOpenSyncSettings = { navigateToTab(Routes.SETTINGS) },
                            onEditTransaction = { txId -> navController.navigate(Routes.addEdit(txId)) }
                        )
                    }

                    composable(Routes.TRANSACTIONS) {
                        TransactionsScreen(
                            uiState = transactionsState,
                            incomeCategories = incomeCategoryNames,
                            expenseCategories = expenseCategoryNames,
                            onSearchChange = viewModel::updateSearchQuery,
                            onTypeFilterChange = viewModel::updateTypeFilter,
                            onCategoryFilterChange = viewModel::updateCategoryFilter,
                            onDateFilterChange = viewModel::updateDateFilter,
                            onClearFilters = viewModel::clearFilters,
                            onEditTransaction = { txId -> navController.navigate(Routes.addEdit(txId)) },
                            onDeleteTransaction = viewModel::deleteTransaction
                        )
                    }

                    composable(Routes.REPORTS) {
                        MonthlyReportScreen(
                            uiState = reportState,
                            onSelectPeriod = viewModel::selectReportPeriod,
                            onPreviousDay = viewModel::previousReportDay,
                            onNextDay = viewModel::nextReportDay,
                            onSelectDay = viewModel::selectReportDay,
                            onPreviousWeek = viewModel::previousReportWeek,
                            onNextWeek = viewModel::nextReportWeek,
                            onSelectWeekAnchor = viewModel::selectReportWeek,
                            onPreviousMonth = viewModel::previousReportMonth,
                            onNextMonth = viewModel::nextReportMonth,
                            onSelectMonth = viewModel::selectReportMonth,
                            onPreviousYear = viewModel::previousReportYear,
                            onNextYear = viewModel::nextReportYear,
                            onSelectCustomRange = viewModel::selectCustomReportRange,
                            onGeneratePdf = { viewModel.generateReportPdf(strings) },
                            onShowMessage = viewModel::emitMessage,
                            onEditTransaction = { txId -> navController.navigate(Routes.addEdit(txId)) }
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            uiState = categoriesState,
                            transactionsForCategory = viewModel::transactionsForCategory,
                            onEditTransaction = { txId -> navController.navigate(Routes.addEdit(txId)) },
                            onDeleteTransaction = viewModel::deleteTransaction,
                            onAddCategory = { name, type -> viewModel.addCategory(name, type) },
                            onUpdateCategory = { id, newName, newType -> viewModel.updateCategory(id, newName, newType) },
                            onDeleteCategory = { cat -> viewModel.deleteCategory(cat.id, cat.name) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            summary = dataSummary,
                            syncState = syncState,
                            themeSettings = themeSettings,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSelectColorTheme = viewModel::setColorTheme,
                            onSelectLanguage = viewModel::setLanguage,
                            onGoogleAuthSuccess = {
                                viewModel.emitMessage(strings.gmailConnectedSyncingMessage)
                            },
                            onGoogleAuthError = { err ->
                                viewModel.emitMessage(err)
                            },
                            onSyncNow = onSyncNow,
                            onRestoreFromGmail = onRestoreFromGmail,
                            onSignOut = onSignOut,
                            onImportCsv = { uri, replace ->
                                viewModel.importCsvFromUri(context.contentResolver, uri, replace)
                            },
                            onExportCsv = { uri ->
                                viewModel.exportCsvToUri(context.contentResolver, uri)
                            },
                            onDeleteAllData = onDeleteAllData
                        )
                    }

                    composable(
                        route = Routes.ADD_EDIT,
                        arguments = listOf(
                            navArgument("txId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { backStackEntry ->
                        val txId = backStackEntry.arguments?.getLong("txId")?.takeIf { it > 0L }
                        AddEditTransactionScreen(
                            existingTransactionId = txId,
                            incomeCategories = incomeCategoryNames,
                            expenseCategories = expenseCategoryNames,
                            suggestedDescriptionsForType = viewModel::suggestedDescriptionsFor,
                            loadTransaction = viewModel::getTransactionById,
                            onSave = { id, dateEpochDay, type, category, desc, amount, acct ->
                                viewModel.saveTransaction(
                                    existingId = id,
                                    dateEpochDay = dateEpochDay,
                                    type = type,
                                    category = category,
                                    description = desc,
                                    amountText = amount,
                                    account = acct,
                                    onSuccess = { navController.popBackStack() }
                                )
                            },
                            onDelete = { tx ->
                                viewModel.deleteTransaction(tx)
                                navController.popBackStack()
                            },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
