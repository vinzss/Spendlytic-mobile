package com.spendlytic.mobile.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.spendlytic.mobile.core.di.AppContainer
import com.spendlytic.mobile.core.i18n.AppStrings
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.core.preferences.UserPreferences
import com.spendlytic.mobile.ui.screens.analysis.AnalyzeScreen
import com.spendlytic.mobile.ui.screens.auth.*
import com.spendlytic.mobile.ui.screens.budget.BudgetScreen
import com.spendlytic.mobile.ui.screens.dashboard.DashboardScreen
import com.spendlytic.mobile.ui.screens.savings.SavingsScreen
import com.spendlytic.mobile.ui.screens.settings.*
import com.spendlytic.mobile.ui.screens.transactions.ExpenseScreen
import com.spendlytic.mobile.ui.screens.transactions.IncomeScreen
import com.spendlytic.mobile.ui.theme.SpendlyticTheme
import com.spendlytic.mobile.ui.viewmodel.*
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val DASHBOARD = "dashboard"
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val SAVINGS = "savings"
    const val BUDGET = "budget"
    const val ANALYZE = "analyze"
    const val CHANGE_PASSWORD = "change_password"
}

private data class BottomTab(val route: String, val icon: ImageVector, val label: (AppStrings) -> String)

private val bottomTabs = listOf(
    BottomTab(Routes.DASHBOARD, Icons.Default.Dashboard) { it.dashboard },
    BottomTab(Routes.INCOME, Icons.AutoMirrored.Filled.TrendingUp) { it.incomeTitle },
    BottomTab(Routes.EXPENSE, Icons.Default.ShoppingCart) { it.expenseTitle },
    BottomTab(Routes.SAVINGS, Icons.Default.Savings) { it.savingsTitle },
    BottomTab(Routes.BUDGET, Icons.Default.PieChart) { it.budgetTitle }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendlyticAppRoot(
    container: AppContainer,
    authViewModel: AuthViewModel
) {
    val prefs by container.preferencesStore.preferencesFlow.collectAsStateWithLifecycle(UserPreferences())
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(prefs.locale) { AppStrings.forLocale(prefs.locale) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showSettings by remember { mutableStateOf(false) }
    var showContact by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showSignOut by remember { mutableStateOf(false) }

    val factory = remember(container) { SpendlyticViewModelFactory(container) }
    val dashboardVm: DashboardViewModel = viewModel(factory = factory)
    val analysisVm: AnalysisViewModel = viewModel(factory = factory)
    val transactionVm: TransactionViewModel = viewModel(factory = factory)
    val budgetSavingsVm: BudgetSavingsViewModel = viewModel(factory = factory)

    LaunchedEffect(prefs.locale) {
        dashboardVm.setLocale(prefs.locale)
    }

    LaunchedEffect(authState.user?.id) {
        if (authState.user != null) {
            dashboardVm.refreshDashboard()
        }
    }

    SpendlyticTheme(darkTheme = prefs.isDarkTheme) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                when {
                    authState.initializing -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    authState.user == null -> {
                        val guestNav = rememberNavController()
                        NavHost(navController = guestNav, startDestination = Routes.LOGIN) {
                            composable(Routes.LOGIN) {
                                LoginScreen(
                                    uiState = authState,
                                    onLogin = authViewModel::login,
                                    onBeginOAuth = { container.tokenStorage.beginOAuthFlow() },
                                    onNavigateRegister = {
                                        authViewModel.resetOtpFlow()
                                        guestNav.navigate(Routes.REGISTER)
                                    },
                                    onNavigateForgotPassword = {
                                        authViewModel.resetOtpFlow()
                                        guestNav.navigate(Routes.FORGOT_PASSWORD)
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onClearMessages = authViewModel::clearMessages
                                )
                            }
                            composable(Routes.REGISTER) {
                                RegisterScreen(
                                    uiState = authState,
                                    onSendOtp = authViewModel::sendRegisterOtp,
                                    onVerifyOtp = authViewModel::verifyOtp,
                                    onRegister = authViewModel::register,
                                    onBackToLogin = { guestNav.popBackStack() },
                                    onClearMessages = authViewModel::clearMessages
                                )
                            }
                            composable(Routes.FORGOT_PASSWORD) {
                                ForgotPasswordScreen(
                                    uiState = authState,
                                    onSendOtp = authViewModel::sendForgotPasswordOtp,
                                    onVerifyOtp = authViewModel::verifyOtp,
                                    onResetPassword = authViewModel::resetPassword,
                                    onBackToLogin = { guestNav.popBackStack() },
                                    onClearMessages = authViewModel::clearMessages
                                )
                            }
                        }
                    }

                    else -> {
                        val mainNav = rememberNavController()
                        val backStack by mainNav.currentBackStackEntryAsState()
                        val currentRoute = backStack?.destination?.route
                        val showBottomBar = bottomTabs.any { it.route == currentRoute }

                        val dashboardState by dashboardVm.uiState.collectAsStateWithLifecycle()
                        val analysisState by analysisVm.uiState.collectAsStateWithLifecycle()
                        val incomeState by transactionVm.incomeState.collectAsStateWithLifecycle()
                        val expenseState by transactionVm.expenseState.collectAsStateWithLifecycle()
                        val budgetState by budgetSavingsVm.budgetState.collectAsStateWithLifecycle()
                        val savingsState by budgetSavingsVm.savingsState.collectAsStateWithLifecycle()

                        Scaffold(
                            topBar = {
                                if (showBottomBar) {
                                    TopAppBar(
                                        title = {
                                            Text(
                                                strings.appTitle,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        actions = {
                                            IconButton(onClick = { showSettings = true }) {
                                                Icon(Icons.Default.Settings, contentDescription = strings.settingsPreferences)
                                            }
                                        }
                                    )
                                }
                            },
                            bottomBar = {
                                if (showBottomBar) {
                                    NavigationBar {
                                        bottomTabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    mainNav.navigate(tab.route) {
                                                        popUpTo(mainNav.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                icon = { Icon(tab.icon, contentDescription = tab.label(strings)) },
                                                label = { Text(tab.label(strings), maxLines = 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = mainNav,
                                startDestination = Routes.DASHBOARD,
                                modifier = Modifier.padding(innerPadding)
                            ) {
                                composable(Routes.DASHBOARD) {
                                    DashboardScreen(
                                        user = authState.user,
                                        uiState = dashboardState,
                                        onRefresh = dashboardVm::refreshDashboard,
                                        onUpdatePeriod = dashboardVm::updatePeriod,
                                        onUpdateSort = dashboardVm::updateSortOption,
                                        onNavigateIncome = { mainNav.navigate(Routes.INCOME) },
                                        onNavigateExpense = { mainNav.navigate(Routes.EXPENSE) },
                                        onOpenAnalyze = {
                                            analysisVm.loadHistory()
                                            mainNav.navigate(Routes.ANALYZE)
                                        },
                                        onExportReportCsv = { dashboardVm.exportReportCsv(context) },
                                        onExportReportPdf = { dashboardVm.exportReportPdf(context) },
                                        onClearFeedback = dashboardVm::clearFeedback
                                    )
                                }
                                composable(Routes.INCOME) {
                                    IncomeScreen(
                                        uiState = incomeState,
                                        onFilterChange = transactionVm::setIncomeFilter,
                                        onTimeFilterChange = transactionVm::setIncomeTimeFilter,
                                        onAddRow = transactionVm::addIncomeRow,
                                        onRemoveRow = transactionVm::removeIncomeRow,
                                        onUpdateRow = transactionVm::updateIncomeRow,
                                        onSubmitBatch = transactionVm::submitIncomeBatch,
                                        onUpdateSingle = transactionVm::updateIncome,
                                        onDelete = transactionVm::deleteIncome,
                                        onExportCsv = { transactionVm.exportIncomesCsv(context) }
                                    )
                                }
                                composable(Routes.EXPENSE) {
                                    ExpenseScreen(
                                        uiState = expenseState,
                                        onFilterChange = transactionVm::setExpenseFilter,
                                        onTimeFilterChange = transactionVm::setExpenseTimeFilter,
                                        onAddRow = transactionVm::addExpenseRow,
                                        onRemoveRow = transactionVm::removeExpenseRow,
                                        onUpdateRow = transactionVm::updateExpenseRow,
                                        onSubmitBatch = transactionVm::submitExpenseBatch,
                                        onUpdateSingle = transactionVm::updateExpense,
                                        onDelete = transactionVm::deleteExpense,
                                        onScanReceipts = { uris -> transactionVm.scanReceipts(context, uris) },
                                        onExportCsv = { transactionVm.exportExpensesCsv(context) }
                                    )
                                }
                                composable(Routes.SAVINGS) {
                                    SavingsScreen(
                                        uiState = savingsState,
                                        onFilterChange = budgetSavingsVm::setSavingFilter,
                                        onAddGoal = budgetSavingsVm::addSavingGoal,
                                        onUpdateGoal = budgetSavingsVm::updateSavingGoal,
                                        onDeleteGoal = budgetSavingsVm::deleteSavingGoal
                                    )
                                }
                                composable(Routes.BUDGET) {
                                    BudgetScreen(
                                        uiState = budgetState,
                                        onFilterChange = budgetSavingsVm::setBudgetFilter,
                                        onSaveBudget = budgetSavingsVm::saveBudget,
                                        onDeleteBudget = budgetSavingsVm::deleteBudget
                                    )
                                }
                                composable(Routes.ANALYZE) {
                                    AnalyzeScreen(
                                        uiState = analysisState,
                                        availableYears = dashboardState.summary?.availableYears ?: listOf(2026),
                                        onSelectPeriod = analysisVm::selectPeriod,
                                        onRunAnalysis = analysisVm::runAnalysis,
                                        onSaveSnapshot = analysisVm::saveCurrentSnapshot,
                                        onSelectHistory = analysisVm::openHistory,
                                        onDeleteHistory = analysisVm::deleteHistory,
                                        onExportCsv = { res, label -> analysisVm.exportCsv(context, res, label) },
                                        onExportPdf = { res, label -> analysisVm.exportPdf(context, res, label) },
                                        onNavigateBack = { mainNav.popBackStack() }
                                    )
                                }
                                composable(Routes.CHANGE_PASSWORD) {
                                    ChangePasswordScreen(
                                        uiState = authState,
                                        onSubmit = authViewModel::changePassword,
                                        onNavigateBack = { mainNav.popBackStack() },
                                        onClearMessages = authViewModel::clearMessages
                                    )
                                }
                            }
                        }

                        if (showSettings) {
                            SettingsBottomSheet(
                                user = authState.user,
                                isDarkTheme = prefs.isDarkTheme,
                                locale = prefs.locale,
                                onToggleTheme = { scope.launch { container.preferencesStore.toggleTheme(prefs.isDarkTheme) } },
                                onToggleLocale = { scope.launch { container.preferencesStore.toggleLocale(prefs.locale) } },
                                onNavigateChangePassword = { mainNav.navigate(Routes.CHANGE_PASSWORD) },
                                onOpenContact = { showContact = true },
                                onOpenPrivacy = { showPrivacy = true },
                                onRequestLogout = { showSignOut = true },
                                onDismiss = { showSettings = false }
                            )
                        }
                    }
                }

                // Guest settings sheet
                if (showSettings && authState.user == null) {
                    SettingsBottomSheet(
                        user = null,
                        isDarkTheme = prefs.isDarkTheme,
                        locale = prefs.locale,
                        onToggleTheme = { scope.launch { container.preferencesStore.toggleTheme(prefs.isDarkTheme) } },
                        onToggleLocale = { scope.launch { container.preferencesStore.toggleLocale(prefs.locale) } },
                        onNavigateChangePassword = {},
                        onOpenContact = { showContact = true },
                        onOpenPrivacy = { showPrivacy = true },
                        onRequestLogout = {},
                        onDismiss = { showSettings = false }
                    )
                }

                if (showContact) {
                    ContactDialog(
                        defaultName = authState.user?.name.orEmpty(),
                        defaultEmail = authState.user?.email.orEmpty(),
                        onDismiss = { showContact = false },
                        onSubmit = { name, email, desc ->
                            dashboardVm.sendContact(name, email, desc) { showContact = false }
                        }
                    )
                }

                if (showPrivacy) {
                    PrivacyTermsDialog(onDismiss = { showPrivacy = false })
                }

                if (showSignOut) {
                    SignOutConfirmDialog(
                        onDismiss = { showSignOut = false },
                        onConfirm = {
                            showSignOut = false
                            authViewModel.logout()
                        }
                    )
                }
            }
        }
    }
}
