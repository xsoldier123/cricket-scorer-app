package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.FirestoreMatchDataSource
import com.example.data.GuestMatchDataSource
import com.example.data.LocalGuestStore
import com.example.data.MatchRepository
import com.example.data.MatchesSnapshot
import com.example.data.NetworkMonitor
import com.example.data.SettingsRepository
import com.example.domain.ScoringEngine
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.CricketBallBadge
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NewMatchScreen
import com.example.ui.screens.ScoreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CricketScorerTheme
import com.example.ui.theme.LocalCricketColors
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavTabItem(AppTab.NEW, R.string.nav_new, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_new"),
    NavTabItem(AppTab.SCORE, R.string.nav_score, Icons.Rounded.SportsCricket, Icons.Outlined.SportsCricket, "nav_score"),
    NavTabItem(AppTab.HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    NavTabItem(AppTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun MainScreen(
    currentUserId: String?,
    guestStore: LocalGuestStore,
    initialOpenMatchId: String? = null,
    onOpenMatchIdChange: (String?) -> Unit = {},
    onExitGuestMode: () -> Unit = {}
) {
    val vmKey = currentUserId ?: "guest_local"
    val viewModel: CricketViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (currentUserId != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FirestoreMatchDataSource(MatchRepository(db), currentUserId)
                } else {
                    GuestMatchDataSource(guestStore)
                }
                CricketViewModel(
                    matchDataSource = dataSource,
                    settingsRepository = SettingsRepository(app),
                    networkMonitor = NetworkMonitor(app),
                    guestStore = guestStore,
                    currentUserId = currentUserId,
                    initialOpenMatchId = initialOpenMatchId
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val openMatchId by viewModel.openMatchId.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSavingToCloud by remember { mutableStateOf(false) }

    LaunchedEffect(openMatchId) {
        onOpenMatchIdChange(openMatchId)
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (selectedTab != AppTab.NEW) {
        BackHandler {
            viewModel.selectTab(AppTab.NEW)
        }
    }

    CricketScorerTheme(darkTheme = settings.theme != "light") {
        val colors = LocalCricketColors.current
        val snapshot = (matchesState as? UiState.Success<MatchesSnapshot>)?.data
        val matches = snapshot?.matches.orEmpty()
        val hasPendingWrites = snapshot?.hasPendingWrites == true
        val openMatch = matches.find { it.id == openMatchId }

        val statusText = when {
            viewModel.isGuest -> stringResource(R.string.status_guest)
            !isOnline -> stringResource(R.string.status_offline)
            hasPendingWrites -> stringResource(R.string.status_syncing)
            else -> stringResource(R.string.status_online)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                containerColor = colors.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isExpanded) {
                        Column {
                            HorizontalDivider(color = colors.line, thickness = 1.dp)
                            NavigationBar(
                                containerColor = colors.card,
                                tonalElevation = 0.dp
                            ) {
                                NAV_ITEMS.forEach { item ->
                                    val selected = selectedTab == item.tab
                                    val label = stringResource(item.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = colors.text,
                                            indicatorColor = colors.ball,
                                            unselectedIconColor = colors.muted,
                                            unselectedTextColor = colors.muted
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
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
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = colors.card
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = selectedTab == item.tab
                                val label = stringResource(item.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(text = label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = colors.text,
                                        indicatorColor = colors.ball,
                                        unselectedIconColor = colors.muted,
                                        unselectedTextColor = colors.muted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 600.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top App Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CricketBallBadge(size = 20.dp)
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = colors.text
                                    )
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted,
                                    modifier = Modifier.testTag("sync_status_text")
                                )
                            }

                            // Guest Cloud Sync Banner
                            if (viewModel.isGuest) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.card,
                                    border = BorderStroke(1.dp, colors.brass.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Save guest data to Firebase",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.text,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                isSavingToCloud = true
                                                onGoogleSignInClicked(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = { isSavingToCloud = false },
                                                    onAuthError = { msg ->
                                                        isSavingToCloud = false
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    },
                                                    scope = scope,
                                                    onAuthCancelled = { isSavingToCloud = false }
                                                )
                                            },
                                            enabled = !isSavingToCloud,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.brass),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colors.background,
                                                contentColor = colors.brassPadAccent
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("guest_save_to_cloud_button")
                                        ) {
                                            if (isSavingToCloud) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    color = colors.brassPadAccent,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.CloudUpload,
                                                    contentDescription = stringResource(R.string.save_to_cloud_google),
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .padding(end = 4.dp)
                                                )
                                                Text(
                                                    text = "Google Sign-In",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Tab Content
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (val state = matchesState) {
                                    UiState.Loading -> {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = colors.ball)
                                        }
                                    }

                                    is UiState.Error -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = state.message,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = colors.danger,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    is UiState.Success -> {
                                        when (selectedTab) {
                                            AppTab.NEW -> NewMatchScreen(
                                                settings = settings,
                                                onCreateMatch = viewModel::createMatch
                                            )

                                            AppTab.SCORE -> ScoreScreen(
                                                match = openMatch,
                                                rules = ScoringEngine.rulesFor(settings),
                                                onSaveMatch = viewModel::saveMatch
                                            )

                                            AppTab.HISTORY -> HistoryScreen(
                                                matches = matches,
                                                onOpenMatch = viewModel::openMatch,
                                                onDeleteMatch = viewModel::deleteMatch
                                            )

                                            AppTab.SETTINGS -> SettingsScreen(
                                                isGuest = viewModel.isGuest,
                                                settings = settings,
                                                matches = matches,
                                                hasPendingWrites = hasPendingWrites,
                                                onUpdateSettings = viewModel::updateSettings,
                                                onBuildBackupJson = viewModel::buildBackupJson,
                                                onRestoreBackup = viewModel::restoreBackupJson,
                                                onShowMessage = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                },
                                                onExitGuestMode = onExitGuestMode
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
