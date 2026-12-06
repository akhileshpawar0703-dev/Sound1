package com.example.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpeakerPhone
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpeakerPhone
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.QrPayScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundboxHomeScreen
import kotlinx.coroutines.launch

object PayChimeRoutes {
  const val SOUNDBOX = "soundbox"
  const val DASHBOARD = "dashboard"
  const val QR_PAY = "qr_pay"
  const val HISTORY = "history"
  const val SETTINGS = "settings"
  const val GUIDE = "guide"
}

private data class NavTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val navTabs =
  listOf(
    NavTab(
      route = PayChimeRoutes.SOUNDBOX,
      labelRes = R.string.nav_soundbox,
      selectedIcon = Icons.Rounded.SpeakerPhone,
      unselectedIcon = Icons.Outlined.SpeakerPhone,
      testTag = "nav_tab_soundbox",
    ),
    NavTab(
      route = PayChimeRoutes.DASHBOARD,
      labelRes = R.string.nav_dashboard,
      selectedIcon = Icons.Rounded.AutoGraph,
      unselectedIcon = Icons.Outlined.AutoGraph,
      testTag = "nav_tab_dashboard",
    ),
    NavTab(
      route = PayChimeRoutes.QR_PAY,
      labelRes = R.string.nav_qr_pay,
      selectedIcon = Icons.Rounded.QrCode2,
      unselectedIcon = Icons.Outlined.QrCode2,
      testTag = "nav_tab_qr_pay",
    ),
    NavTab(
      route = PayChimeRoutes.HISTORY,
      labelRes = R.string.nav_history,
      selectedIcon = Icons.Rounded.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_tab_history",
    ),
    NavTab(
      route = PayChimeRoutes.SETTINGS,
      labelRes = R.string.nav_settings,
      selectedIcon = Icons.Rounded.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      testTag = "nav_tab_settings",
    ),
  )

@Composable
fun PayChimeApp(viewModel: PayChimeViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val activity = context as? Activity
  val keepAwake = uiState.settings.keepScreenAwake
  DisposableEffect(activity, keepAwake) {
    if (keepAwake) {
      activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
      activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    onDispose {
      activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.toastEvents.collect { message ->
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val showMainNavBar = currentDestination?.route != PayChimeRoutes.GUIDE

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavRail && showMainNavBar) {
          NavigationBar {
            navTabs.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              val label = stringResource(tab.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = {
                  Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail && showMainNavBar) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            navTabs.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              val label = stringResource(tab.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = PayChimeRoutes.SOUNDBOX,
          ) {
            composable(PayChimeRoutes.SOUNDBOX) {
              SoundboxHomeScreen(
                uiState = uiState,
                onToggleMute = viewModel::toggleMute,
                onUpdateStoreName = viewModel::updateStoreName,
                onCompleteSetup = viewModel::completeShopSetup,
                onReplayLast = viewModel::replayLast,
                onReplayPayment = viewModel::replayPayment,
                onDeletePayment = viewModel::deletePayment,
                onAmountChanged = viewModel::onAmountInputChanged,
                onQuickAmountClick = viewModel::setQuickAmount,
                onSelectSimApp = viewModel::selectSimApp,
                onSimulatePayment = viewModel::simulatePayment,
                onTestVoice = viewModel::testVoice,
                onToggleAutoDemo = viewModel::toggleAutoDemo,
                onToggleRushHour = viewModel::setDemoRushHour,
                onOpenDashboard = { navigateToTab(PayChimeRoutes.DASHBOARD) },
                onOpenQrPay = { navigateToTab(PayChimeRoutes.QR_PAY) },
                onOpenGuide = { navController.navigate(PayChimeRoutes.GUIDE) },
                onSeeAllHistory = { navigateToTab(PayChimeRoutes.HISTORY) },
                onRefreshReadiness = viewModel::refreshSystemStatus,
              )
            }

            composable(PayChimeRoutes.DASHBOARD) {
              DashboardScreen(
                uiState = uiState,
                onLoadSampleDay = viewModel::loadSampleShopDay,
                onRunRushBurst = viewModel::runRushHourBurst,
                onResetDemoData = viewModel::clearHistory,
                onGoToSoundbox = { navigateToTab(PayChimeRoutes.SOUNDBOX) },
              )
            }

            composable(PayChimeRoutes.QR_PAY) {
              QrPayScreen(
                uiState = uiState,
                onCollectAmountChanged = viewModel::onCollectAmountChanged,
                onQuickAmountClick = viewModel::setCollectQuickAmount,
                onUpdateMerchantUpiId = viewModel::updateMerchantUpiId,
                onConfirmQrReceived = { raw, appId -> viewModel.recordQrCounterPayment(raw, appId) },
                onRealUpiIntentResult = viewModel::handleRealUpiIntentResult,
                onNotifyMessage = { msg ->
                  scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg)
                  }
                },
              )
            }

            composable(PayChimeRoutes.HISTORY) {
              HistoryScreen(
                uiState = uiState,
                onSearchChanged = viewModel::setHistorySearch,
                onFilterChanged = viewModel::setHistoryAppFilter,
                onReplayPayment = viewModel::replayPayment,
                onDeletePayment = viewModel::deletePayment,
                onClearHistory = viewModel::clearHistory,
                onBuildShareText = viewModel::buildDailySummaryShareText,
              )
            }

            composable(PayChimeRoutes.SETTINGS) {
              SettingsScreen(
                uiState = uiState,
                onUpdateStoreName = viewModel::updateStoreName,
                onUpdateMerchantUpiId = viewModel::updateMerchantUpiId,
                onSetupCompleteToggle = viewModel::setSetupComplete,
                onAutoListenToggle = viewModel::setAutoListenEnabled,
                onAutoBankSmsToggle = viewModel::setAutoBankSmsEnabled,
                onAutoBackgroundToggle = viewModel::setAutoBackgroundEnabled,
                onPermissionsChanged = viewModel::refreshSystemStatus,
                onLanguageSelected = viewModel::setLanguage,
                onVolumeSelected = viewModel::setVolumeLevel,
                onSpeechSpeedSelected = viewModel::setSpeechSpeed,
                onChimeToggle = viewModel::setChimeEnabled,
                onVibrateToggle = viewModel::setVibrateEnabled,
                onKeepAwakeToggle = viewModel::setKeepScreenAwake,
                onTestVoice = viewModel::testVoice,
                onOpenGuide = { navController.navigate(PayChimeRoutes.GUIDE) },
              )
            }

            composable(PayChimeRoutes.GUIDE) {
              GuideScreen(
                uiState = uiState,
                onTestVoice = viewModel::testVoice,
                onBackClick = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
