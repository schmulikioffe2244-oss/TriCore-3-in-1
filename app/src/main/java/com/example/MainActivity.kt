package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.ScheduleSend
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.TrioBoxDatabase
import com.example.data.TrioBoxRepository
import com.example.game.GameHubScreen
import com.example.game.GameViewModel
import com.example.messages.MessagesScreen
import com.example.messages.MessagesViewModel
import com.example.notifications.FutureMessageScheduler
import com.example.shopping.ShoppingScreen
import com.example.shopping.ShoppingViewModel
import com.example.ui.theme.MyApplicationTheme

private const val ROUTE_GAME = "game"
private const val ROUTE_SHOPPING = "shopping"
private const val ROUTE_MESSAGES = "messages"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val appTabs = listOf(
    NavTab(ROUTE_GAME, R.string.nav_game, Icons.Filled.SportsSoccer, Icons.Outlined.SportsSoccer, "tab_game"),
    NavTab(ROUTE_SHOPPING, R.string.nav_shopping, Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart, "tab_shopping"),
    NavTab(ROUTE_MESSAGES, R.string.nav_messages, Icons.Filled.ScheduleSend, Icons.Outlined.ScheduleSend, "tab_messages")
)

class MainActivity : ComponentActivity() {

    private val pendingOpenMessageId = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FutureMessageScheduler.ensureNotificationChannel(this)
        handleDeepLink(intent)

        val repository = TrioBoxRepository(TrioBoxDatabase.getInstance(applicationContext))

        setContent {
            MyApplicationTheme {
                TrioBoxApp(
                    repository = repository,
                    deepLinkMessageId = pendingOpenMessageId.longValue,
                    onConsumeDeepLink = { pendingOpenMessageId.longValue = -1L }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val msgId = intent?.getLongExtra(FutureMessageScheduler.EXTRA_OPEN_MESSAGE_ID, -1L) ?: -1L
        if (msgId > 0L) {
            pendingOpenMessageId.longValue = msgId
        }
    }
}

@Composable
private fun TrioBoxApp(
    repository: TrioBoxRepository,
    deepLinkMessageId: Long,
    onConsumeDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val gameViewModel: GameViewModel = viewModel(factory = GameViewModel.Factory(repository))
    val shoppingViewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory(repository))
    val messagesViewModel: MessagesViewModel = viewModel(factory = MessagesViewModel.Factory(repository))

    val activeMatch by gameViewModel.activeMatch.collectAsStateWithLifecycle()
    val editorState by gameViewModel.editorState.collectAsStateWithLifecycle()
    val isFullScreenGame = activeMatch != null || editorState != null

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_GAME

    LaunchedEffect(deepLinkMessageId) {
        if (deepLinkMessageId > 0L) {
            gameViewModel.closeMatch()
            gameViewModel.closeEditor()
            navController.navigate(ROUTE_MESSAGES) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            messagesViewModel.openMessageById(deepLinkMessageId)
            onConsumeDeepLink()
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isFullScreenGame

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (!useRail && !isFullScreenGame) {
                    NavigationBar {
                        appTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail {
                        appTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_GAME,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .let { if (isFullScreenGame) it else it.padding(innerPadding) }
                ) {
                    composable(ROUTE_GAME) {
                        GameHubScreen(viewModel = gameViewModel)
                    }
                    composable(ROUTE_SHOPPING) {
                        ShoppingScreen(viewModel = shoppingViewModel)
                    }
                    composable(ROUTE_MESSAGES) {
                        MessagesScreen(viewModel = messagesViewModel)
                    }
                }
            }
        }
    }
}
