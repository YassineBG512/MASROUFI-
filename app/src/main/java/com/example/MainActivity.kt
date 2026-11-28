package com.example

import android.Manifest
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.config.FirebaseConfig
import com.example.data.repository.LocalGuestStorage
import com.example.data.repository.MasroufiRepository
import com.example.ui.AppTab
import com.example.ui.MasroufiViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AddChargeFixeSheet
import com.example.ui.components.AddDepenseSheet
import com.example.ui.components.MasroufiBottomBar
import com.example.ui.components.ReceiptScannerDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ChargesFixesScreen
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.MasroufiTheme
import com.example.util.BudgetNotificationHelper
import com.example.util.NetworkMonitor
import com.example.util.ReceiptScanResult
import com.example.util.ThemePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private const val PREFS_NAME = "masroufi_auth_prefs"
private const val KEY_GUEST_MODE = "guest_mode_active"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val initialDarkTheme = ThemePreferences.isDarkThemeEnabled(this)
    applySystemBarStyle(initialDarkTheme)

    setContent {
      val context = LocalContext.current
      var isDarkTheme by remember { mutableStateOf(initialDarkTheme) }

      LaunchedEffect(isDarkTheme) {
        applySystemBarStyle(isDarkTheme)
      }

      val onSetDarkTheme: (Boolean) -> Unit = { enabled ->
        isDarkTheme = enabled
        ThemePreferences.setDarkThemeEnabled(context, enabled)
      }

      MasroufiTheme(darkTheme = isDarkTheme) {
        val appScope = rememberCoroutineScope()
        val credentialManager = remember { CredentialManager.create(context) }
        val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
        val isFirebaseConfigured = remember { FirebaseConfig.isFirebaseConfigured(context) }

        val isOnline by
          remember(context) { NetworkMonitor.observeIsOnline(context) }
            .collectAsStateWithLifecycle(initialValue = NetworkMonitor.isCurrentlyOnline(context))

        var currentUser by remember {
          mutableStateOf(if (isFirebaseConfigured) Firebase.auth.currentUser else null)
        }
        var isGuestMode by remember {
          mutableStateOf(
            if (currentUser != null) false else prefs.getBoolean(KEY_GUEST_MODE, false)
          )
        }

        if (isFirebaseConfigured) {
          DisposableEffect(Unit) {
            val listener =
              FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) {
                  isGuestMode = false
                  prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                }
              }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
          }
        }

        val user = currentUser
        when {
          user != null -> {
            key(user.uid) {
              val masroufiViewModel: MasroufiViewModel =
                viewModel(
                  key = user.uid,
                  factory =
                    viewModelFactory {
                      initializer {
                        val app =
                          checkNotNull(
                            this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                          )
                        MasroufiViewModel(
                          storage = MasroufiRepository(app),
                          currentUserId = user.uid,
                        )
                      }
                    },
                )

              MasroufiApp(
                viewModel = masroufiViewModel,
                currentUserId = user.uid,
                isGuestMode = false,
                isOnline = isOnline,
                isDarkTheme = isDarkTheme,
                onSetDarkTheme = onSetDarkTheme,
                userDisplayName = user.displayName,
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString(),
                onSignOut = {
                  signOutUser(
                    credentialManager = credentialManager,
                    scope = appScope,
                    onSignOutComplete = {
                      currentUser = null
                      isGuestMode = false
                      prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                    },
                  )
                },
              )
            }
          }
          isGuestMode -> {
            key(LocalGuestStorage.GUEST_UID) {
              val guestViewModel: MasroufiViewModel =
                viewModel(
                  key = LocalGuestStorage.GUEST_UID,
                  factory =
                    viewModelFactory {
                      initializer {
                        val app =
                          checkNotNull(
                            this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                          )
                        MasroufiViewModel(
                          storage = LocalGuestStorage(app),
                          currentUserId = LocalGuestStorage.GUEST_UID,
                        )
                      }
                    },
                )

              MasroufiApp(
                viewModel = guestViewModel,
                currentUserId = LocalGuestStorage.GUEST_UID,
                isGuestMode = true,
                isOnline = isOnline,
                isDarkTheme = isDarkTheme,
                onSetDarkTheme = onSetDarkTheme,
                userDisplayName = "Mode Invité",
                userEmail = null,
                userPhotoUrl = null,
                onSignOut = {
                  isGuestMode = false
                  prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                },
              )
            }
          }
          else -> {
            AuthScreen(
              isDarkTheme = isDarkTheme,
              onToggleTheme = { onSetDarkTheme(!isDarkTheme) },
              onAuthSuccess = {
                prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                isGuestMode = false
                currentUser = if (isFirebaseConfigured) Firebase.auth.currentUser else null
              },
              onContinueAsGuest = {
                prefs.edit().putBoolean(KEY_GUEST_MODE, true).apply()
                isGuestMode = true
              },
            )
          }
        }
      }
    }
  }

  private fun applySystemBarStyle(isDarkTheme: Boolean) {
    if (isDarkTheme) {
      val darkNavColor = AndroidColor.rgb(0x13, 0x1C, 0x31)
      enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.dark(darkNavColor),
      )
    } else {
      enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
      )
    }
  }
}

@Composable
fun MasroufiApp(
  viewModel: MasroufiViewModel,
  currentUserId: String,
  isGuestMode: Boolean,
  isOnline: Boolean,
  isDarkTheme: Boolean,
  onSetDarkTheme: (Boolean) -> Unit,
  userDisplayName: String?,
  userEmail: String?,
  userPhotoUrl: String?,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val colors = MasroufiTheme.colors
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val actionError by viewModel.actionError.collectAsStateWithLifecycle()
  var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
  var showAddExpenseSheet by remember { mutableStateOf(false) }
  var showAddChargeSheet by remember { mutableStateOf(false) }
  var showReceiptScanner by remember { mutableStateOf(false) }
  var pendingScannedReceipt by remember { mutableStateOf<ReceiptScanResult?>(null) }

  var notificationsEnabled by remember {
    mutableStateOf(BudgetNotificationHelper.isAlertsEnabled(context))
  }
  var hasNotificationPermission by remember {
    mutableStateOf(BudgetNotificationHelper.hasNotificationPermission(context))
  }
  var askedPermissionThisSession by rememberSaveable { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted || BudgetNotificationHelper.hasNotificationPermission(context)
    }

  LaunchedEffect(Unit) {
    BudgetNotificationHelper.createNotificationChannel(context)
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !hasNotificationPermission &&
        !askedPermissionThisSession
    ) {
      askedPermissionThisSession = true
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(
    currentUserId,
    uiState.isLoading,
    uiState.isBlankMode,
    uiState.budget.moisAnnee,
    uiState.totalMonthlyCommitted,
    uiState.budget.montantMensuel,
    notificationsEnabled,
    hasNotificationPermission,
  ) {
    if (!uiState.isLoading && !uiState.isBlankMode && uiState.budget.montantMensuel > 0.0) {
      BudgetNotificationHelper.evaluateAndNotifyMonthlyThreshold(
        context = context,
        userId = currentUserId,
        moisAnnee = uiState.budget.moisAnnee,
        totalSpent = uiState.totalMonthlyCommitted,
        monthlyBudget = uiState.budget.montantMensuel,
        notificationsEnabled = notificationsEnabled,
      )
    }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(actionError) {
    val msg = actionError ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
    viewModel.clearActionError()
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = colors.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      MasroufiBottomBar(
        currentTab = currentTab,
        reminderBadgeCount = uiState.activeReminderCount,
        onSelectTab = { currentTab = it },
        onQuickAddClick = { showAddExpenseSheet = true },
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Crossfade(targetState = currentTab, label = "tab_transition") { tab ->
        when (tab) {
          AppTab.DASHBOARD -> {
            DashboardScreen(
              uiState = uiState,
              isGuestMode = isGuestMode,
              isOnline = isOnline,
              isDarkTheme = isDarkTheme,
              onToggleTheme = { onSetDarkTheme(!isDarkTheme) },
              onToggleBalanceHidden = viewModel::toggleBalanceHidden,
              onOpenAddExpense = {
                pendingScannedReceipt = null
                showAddExpenseSheet = true
              },
              onOpenReceiptScanner = { showReceiptScanner = true },
              onDeleteDepense = { deleted ->
                viewModel.deleteDepense(deleted.id)
                scope.launch {
                  val res =
                    snackbarHostState.showSnackbar(
                      message = "Dépense « ${deleted.titre} » supprimée",
                      actionLabel = "Annuler",
                      duration = SnackbarDuration.Short,
                    )
                  if (res == SnackbarResult.ActionPerformed) {
                    viewModel.restoreDepense(deleted)
                  }
                }
              },
              onNavigateToTab = { currentTab = it },
              onLoadDemo = {
                viewModel.loadRealisticDemo()
                scope.launch {
                  snackbarHostState.showSnackbar("Démo réaliste chargée !")
                }
              },
              onRetrySync = viewModel::retrySync,
            )
          }
          AppTab.CHARGES -> {
            ChargesFixesScreen(
              uiState = uiState,
              onTogglePayee = viewModel::toggleChargePayee,
              onToggleAlerte = viewModel::toggleChargeAlerte,
              onDeleteCharge = { charge ->
                viewModel.deleteChargeFixe(charge.id)
                scope.launch {
                  snackbarHostState.showSnackbar("Charge « ${charge.nom} » supprimée")
                }
              },
              onOpenAddCharge = { showAddChargeSheet = true },
              onBackToDashboard = { currentTab = AppTab.DASHBOARD },
            )
          }
          AppTab.ANALYTICS -> {
            AnalyticsScreen(
              uiState = uiState,
              onSelectPeriod = viewModel::selectAnalyticsPeriod,
              onBackToDashboard = { currentTab = AppTab.DASHBOARD },
            )
          }
          AppTab.CONFIG -> {
            ConfigScreen(
              uiState = uiState,
              isGuestMode = isGuestMode,
              isOnline = isOnline,
              userDisplayName = userDisplayName,
              userEmail = userEmail,
              userPhotoUrl = userPhotoUrl,
              isDarkTheme = isDarkTheme,
              onToggleDarkTheme = onSetDarkTheme,
              notificationsEnabled = notificationsEnabled,
              hasNotificationPermission = hasNotificationPermission,
              onToggleNotifications = { enabled ->
                notificationsEnabled = enabled
                BudgetNotificationHelper.setAlertsEnabled(context, enabled)
                if (
                  enabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !hasNotificationPermission
                ) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              onTestNotification = {
                BudgetNotificationHelper.sendTestBudgetNotification(
                  context = context,
                  moisAnnee = uiState.budget.moisAnnee,
                  totalSpent = uiState.totalMonthlyCommitted,
                  monthlyBudget = uiState.budget.montantMensuel,
                )
                scope.launch {
                  snackbarHostState.showSnackbar("Notification de test envoyée !")
                }
              },
              onSaveConfig = { mois, mensuel, epargne, libelle, plafond ->
                viewModel.saveBudgetConfig(mois, mensuel, epargne, libelle, plafond)
                scope.launch {
                  snackbarHostState.showSnackbar("Configuration enregistrée")
                }
              },
              onLoadDemo = {
                viewModel.loadRealisticDemo()
                scope.launch {
                  snackbarHostState.showSnackbar("Scénario étudiant réaliste chargé !")
                }
              },
              onResetBlank = {
                viewModel.resetToBlankMode()
                scope.launch {
                  snackbarHostState.showSnackbar("Application réinitialisée (Mode Vierge)")
                }
              },
              onSignOut = onSignOut,
              onBackToDashboard = { currentTab = AppTab.DASHBOARD },
            )
          }
        }
      }
    }
  }

  if (showAddExpenseSheet) {
    AddDepenseSheet(
      initialScan = pendingScannedReceipt,
      onOpenScanner = { showReceiptScanner = true },
      onDismiss = {
        showAddExpenseSheet = false
        pendingScannedReceipt = null
      },
      onConfirm = { titre, montant, cat, essentiel, dateIso ->
        viewModel.addDepense(titre, montant, cat, essentiel, dateIso)
        showAddExpenseSheet = false
        pendingScannedReceipt = null
        scope.launch {
          snackbarHostState.showSnackbar("Achat « $titre » ajouté")
        }
      },
    )
  }

  if (showReceiptScanner) {
    ReceiptScannerDialog(
      onDismiss = { showReceiptScanner = false },
      onScanComplete = { scanResult ->
        showReceiptScanner = false
        pendingScannedReceipt = scanResult
        showAddExpenseSheet = true
      },
    )
  }

  if (showAddChargeSheet) {
    AddChargeFixeSheet(
      onDismiss = { showAddChargeSheet = false },
      onConfirm = { nom, montant, jour, alerte, iconType ->
        viewModel.addChargeFixe(nom, montant, jour, alerte, iconType)
        showAddChargeSheet = false
        scope.launch {
          snackbarHostState.showSnackbar("Charge fixe « $nom » ajoutée")
        }
      },
    )
  }
}
