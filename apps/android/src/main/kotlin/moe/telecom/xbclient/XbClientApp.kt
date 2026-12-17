package moe.telecom.xbclient

import android.net.Uri
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import moe.telecom.neto.sdk.NetoArrowPreference
import moe.telecom.neto.sdk.NetoConnectionsPane
import moe.telecom.neto.sdk.NetoDialog
import moe.telecom.neto.sdk.NetoRulesPane
import moe.telecom.neto.sdk.NetoTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop
import java.util.Locale

@Composable
fun XbClientApp(viewModel: XbClientViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val netoSnapshot by viewModel.netoClient.snapshot.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val languageTag = effectiveLanguageTag(state.appLanguage)
    val appLocale = remember(languageTag) { Locale.forLanguageTag(languageTag) }
    val localizedContext = remember(baseContext, appLocale) { localizedContext(baseContext, appLocale) }
    val localizedConfiguration = remember(localizedContext) { localizedContext.resources.configuration }
    val layoutDirection = remember(appLocale) { appLayoutDirection(appLocale) }
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = state.loaded && state.isLoggedIn && state.canHandleBack) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            viewModel.navigateBack()
            backProgress = 0f
        } catch (error: CancellationException) {
            backProgress = 0f
            throw error
        }
    }
    val localProviders = listOfNotNull(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        LocalLayoutDirection provides layoutDirection,
        activityResultRegistryOwner?.let { LocalActivityResultRegistryOwner provides it },
        onBackPressedDispatcherOwner?.let { LocalOnBackPressedDispatcherOwner provides it },
    )
    CompositionLocalProvider(*localProviders.toTypedArray()) {
        NetoTheme(netoSnapshot.settings.themeMode) {
            val routeBackProgress = if (
                state.isLoggedIn &&
                state.screen !in MainTabScreens &&
                !state.rewardAdLoading &&
                !state.updateAvailable &&
                state.oauthWebViewUrl.isEmpty()
            ) backProgress else 0f
            val modalBackProgress = if (routeBackProgress > 0f) 0f else backProgress
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - modalBackProgress * 0.08f
                    scaleX = 1f - modalBackProgress * 0.025f
                    scaleY = 1f - modalBackProgress * 0.025f
                }
            ) {
                if (state.loaded && state.isLoggedIn && state.vpnDisclosureDone) {
                    MainShell(state, viewModel, routeBackProgress)
                } else {
                    LoadingScreen()
                }
            }
        }
    }
}

@Composable
fun XbClientAuthApp(viewModel: XbClientViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val netoSnapshot by viewModel.netoClient.snapshot.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val languageTag = effectiveLanguageTag(state.appLanguage)
    val appLocale = remember(languageTag) { Locale.forLanguageTag(languageTag) }
    val localizedContext = remember(baseContext, appLocale) { localizedContext(baseContext, appLocale) }
    val localizedConfiguration = remember(localizedContext) { localizedContext.resources.configuration }
    val layoutDirection = remember(appLocale) { appLayoutDirection(appLocale) }
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = state.loaded && state.canHandleBack) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            viewModel.navigateBack()
            backProgress = 0f
        } catch (error: CancellationException) {
            backProgress = 0f
            throw error
        }
    }
    val localProviders = listOfNotNull(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        LocalLayoutDirection provides layoutDirection,
        activityResultRegistryOwner?.let { LocalActivityResultRegistryOwner provides it },
        onBackPressedDispatcherOwner?.let { LocalOnBackPressedDispatcherOwner provides it },
    )
    CompositionLocalProvider(*localProviders.toTypedArray()) {
        NetoTheme(netoSnapshot.settings.themeMode) {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .consumeWindowInsets(padding)
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - backProgress * 0.08f
                            scaleX = 1f - backProgress * 0.025f
                            scaleY = 1f - backProgress * 0.025f
                        }
                ) {
                    if (!state.loaded) {
                        LoadingScreen()
                    } else if (!state.vpnDisclosureDone) {
                        VpnDisclosureScreen(state, netoSnapshot.settings.themeMode, viewModel)
                    } else if (!state.isLoggedIn) {
                        AuthScreen(state, netoSnapshot.settings.themeMode, viewModel)
                    } else {
                        LoadingScreen()
                    }
                }
                XbClientDialogs(state, viewModel)
                if (state.oauthWebViewUrl.isNotEmpty()) {
                    OAuthWebView(state.oauthWebViewUrl, viewModel)
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OAuthWebView(url: String, viewModel: XbClientViewModel) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.oauth_web_title)) },
                actions = {
                    TextButton(
                        onClick = viewModel::closeOAuthWebView
                    ) { Text(stringResource(R.string.common_close)) }
                }
            )
        }
    ) { padding ->
        AndroidView(
            factory = { context ->
                val webUserAgent = WebSettings.getDefaultUserAgent(context).let { defaultUserAgent ->
                    if (defaultUserAgent.contains(BuildConfig.USER_AGENT)) defaultUserAgent else "$defaultUserAgent ${BuildConfig.USER_AGENT}"
                }
                WebView(context).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(true)
                    settings.userAgentString = webUserAgent
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            handleOAuthWebUrl(request.url, viewModel)
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                            val parent = view
                            val popup = WebView(view.context).apply {
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.javaScriptCanOpenWindowsAutomatically = true
                                settings.userAgentString = webUserAgent
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                        if (handleOAuthWebUrl(request.url, viewModel)) {
                                            return true
                                        }
                                        parent.loadUrl(request.url.toString())
                                        return true
                                    }
                                }
                            }
                            val transport = resultMsg.obj as WebView.WebViewTransport
                            transport.webView = popup
                            resultMsg.sendToTarget()
                            return true
                        }
                    }
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url) {
                    webView.loadUrl(url)
                }
            },
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize()
        )
    }
}

private fun handleOAuthWebUrl(uri: Uri, viewModel: XbClientViewModel): Boolean {
    if (uri.scheme == BuildConfig.OAUTH_CALLBACK_SCHEME && uri.host == "oauth") {
        viewModel.handleOAuthCallback(uri)
        return true
    }
    return false
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MainShell(state: XbClientUiState, viewModel: XbClientViewModel, backProgress: Float) {
    val visibleScreen = state.screen
    val backTargetScreen = when (visibleScreen) {
        PassScreen.TICKET_DETAIL -> PassScreen.TICKETS
        PassScreen.GIFT_CARDS, PassScreen.ACCOUNT_SECURITY, PassScreen.INVITE_DETAILS, PassScreen.TRAFFIC_LOGS, PassScreen.TICKETS, PassScreen.SUB_LINKS, PassScreen.SETTINGS -> PassScreen.PROFILE
        PassScreen.OPEN_SOURCE_LICENSES -> PassScreen.SETTINGS
        else -> null
    }
    val showNavigation = visibleScreen in MainTabScreens ||
        (backTargetScreen != null && backTargetScreen in MainTabScreens && backProgress > 0f)
    val destinations = listOf(
        PassScreen.HOME,
        PassScreen.NODES,
        PassScreen.CONNECTIONS,
        PassScreen.RULES,
        PassScreen.PLANS,
        PassScreen.PROFILE,
    ).filter {
        !PxBoardApi.enabled || it != PassScreen.PLANS || "commerce" in state.nativeExtensions || state.planRewardAdEnabled
    }
    val selected = if (visibleScreen in MainTabScreens) visibleScreen else PassScreen.PROFILE
    val keyboardVisible = WindowInsets.isImeVisible
    val backdrop = rememberBlurBackdrop(state.enableBlur)
    val colors = MaterialTheme.colorScheme
    val barColor = if (backdrop == null) colors.surface else Color.Transparent
    var showMore by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val useRail = maxWidth >= 600.dp
        val compact = maxWidth < 360.dp || density.fontScale >= 1.5f
        val primary = when {
            compact -> destinations.filter { it in compactDestinations }
            destinations.size <= 5 -> destinations
            else -> destinations.filter { it != PassScreen.CONNECTIONS && it != PassScreen.RULES }
        }
        val overflow = destinations.filter { it !in primary }
        val showBar = showNavigation && !useRail && !keyboardVisible
        val useFloatingBar = showBar && state.floatingBottomBar
        var floatingHeight by remember(density) { mutableStateOf(0.dp) }
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        LaunchedEffect(useRail, overflow.size, keyboardVisible) {
            if (useRail || overflow.isEmpty() || keyboardVisible) showMore = false
        }

        Scaffold(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (visibleScreen != PassScreen.HOME) {
                    BlurredBar(backdrop) {
                        TopAppBar(
                            title = { Text(screenTitle(visibleScreen), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = barColor,
                                scrolledContainerColor = if (backdrop == null) colors.surfaceContainer else Color.Transparent,
                            ),
                            navigationIcon = {
                                if (visibleScreen !in MainTabScreens) {
                                    IconButton(onClick = viewModel::navigateBack) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.common_close),
                                        )
                                    }
                                }
                            },
                            actions = {
                                if (visibleScreen == PassScreen.PROFILE) {
                                    IconButton(onClick = viewModel::showNotices) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_notice),
                                            contentDescription = stringResource(R.string.section_announcement),
                                        )
                                    }
                                }
                            },
                            scrollBehavior = scrollBehavior,
                        )
                    }
                }
            },
            bottomBar = {
                if (showBar && !useFloatingBar) {
                    BlurredBar(backdrop) {
                        MainNavigationBar(
                            screens = primary,
                            selected = selected,
                            hasOverflow = overflow.isNotEmpty(),
                            color = if (backdrop == null) colors.surfaceContainer else Color.Transparent,
                            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                            onSelect = viewModel::openScreen,
                            onMore = { showMore = true },
                        )
                    }
                }
            },
        ) { padding ->
            XbClientDialogs(state, viewModel)
            val navInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
            val extraBottom = if (useFloatingBar) (floatingHeight - navInset).coerceAtLeast(0.dp) else 0.dp
            Row(
                Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                if (showNavigation && useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = colors.surfaceContainer,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            destinations.forEach { screen ->
                                NavigationRailItem(
                                    selected = screen == selected,
                                    onClick = { viewModel.openScreen(screen) },
                                    icon = { Icon(navIcon(screen), contentDescription = null) },
                                    label = { Text(navLabel(screen), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = if (visibleScreen == PassScreen.HOME) 680.dp else 920.dp).fillMaxSize()) {
                        if (backTargetScreen != null && backProgress > 0f) {
                            MainScreenContent(
                                screen = backTargetScreen,
                                state = state,
                                viewModel = viewModel,
                                extraBottom = extraBottom,
                                pullToRefreshEnabled = false,
                                modifier = Modifier.graphicsLayer {
                                    alpha = 0.35f + backProgress * 0.65f
                                    scaleX = 0.96f + backProgress * 0.04f
                                    scaleY = 0.96f + backProgress * 0.04f
                                    translationX = -size.width * 0.06f * (1f - backProgress)
                                },
                            )
                        }
                        AnimatedContent(
                            targetState = visibleScreen,
                            transitionSpec = { screenTransition() },
                            modifier = Modifier.graphicsLayer {
                                if (backTargetScreen != null && backProgress > 0f) {
                                    translationX = size.width * (0.08f + backProgress * 0.82f)
                                    alpha = 1f - backProgress * 0.16f
                                    scaleX = 1f - backProgress * 0.035f
                                    scaleY = 1f - backProgress * 0.035f
                                }
                            },
                            label = "main-screen",
                        ) { screen ->
                            MainScreenContent(
                                screen = screen,
                                state = state,
                                viewModel = viewModel,
                                extraBottom = extraBottom,
                                pullToRefreshEnabled = screen.supportsPullToRefreshBox() && screen == visibleScreen,
                            )
                        }
                    }
                }
            }
            if (useFloatingBar) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    val shape = MaterialTheme.shapes.extraLarge
                    Box(
                        modifier = Modifier
                            .onSizeChanged { floatingHeight = with(density) { it.height.toDp() } }
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .clip(shape),
                    ) {
                        BlurredBar(backdrop, shape) {
                            MainNavigationBar(
                                screens = primary,
                                selected = selected,
                                hasOverflow = overflow.isNotEmpty(),
                                color = if (backdrop == null) colors.surfaceContainer else Color.Transparent,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                onSelect = viewModel::openScreen,
                                onMore = { showMore = true },
                            )
                        }
                    }
                }
            }

            NetoDialog(
                show = showMore && showBar && overflow.isNotEmpty(),
                title = stringResource(R.string.nav_more),
                onDismissRequest = { showMore = false },
            ) {
                overflow.forEach { screen ->
                    NetoArrowPreference(
                        title = navLabel(screen),
                        onClick = {
                            showMore = false
                            viewModel.openScreen(screen)
                        },
                    )
                }
            }
        }
    }
}

private val compactDestinations = setOf(PassScreen.HOME, PassScreen.NODES, PassScreen.PROFILE)

@Composable
private fun MainNavigationBar(
    screens: List<PassScreen>,
    selected: PassScreen,
    hasOverflow: Boolean,
    color: Color,
    windowInsets: WindowInsets,
    onSelect: (PassScreen) -> Unit,
    onMore: () -> Unit,
) {
    NavigationBar(containerColor = color, windowInsets = windowInsets) {
        screens.forEach { screen ->
            NavigationBarItem(
                selected = selected == screen,
                onClick = { onSelect(screen) },
                icon = { Icon(navIcon(screen), contentDescription = null) },
                label = { Text(navLabel(screen), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
        if (hasOverflow) {
            NavigationBarItem(
                selected = selected !in screens,
                onClick = onMore,
                icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = null) },
                label = { Text(stringResource(R.string.nav_more), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun navIcon(screen: PassScreen): ImageVector =
    ImageVector.vectorResource(
        when (screen) {
            PassScreen.NODES -> R.drawable.ic_nav_nodes
            PassScreen.CONNECTIONS -> R.drawable.ic_nav_connections
            PassScreen.RULES -> R.drawable.ic_nav_rules
            PassScreen.PLANS -> R.drawable.ic_nav_plans
            PassScreen.PROFILE -> R.drawable.ic_nav_profile
            else -> R.drawable.ic_nav_home
        }
    )

@Composable
private fun navLabel(screen: PassScreen): String =
    stringResource(
        id = when (screen) {
            PassScreen.NODES -> R.string.nav_nodes
            PassScreen.CONNECTIONS -> R.string.nav_connections
            PassScreen.RULES -> R.string.nav_rules
            PassScreen.PLANS -> R.string.nav_plans
            PassScreen.PROFILE -> R.string.nav_profile
            else -> R.string.nav_home
        }
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreenContent(
    screen: PassScreen,
    state: XbClientUiState,
    viewModel: XbClientViewModel,
    extraBottom: androidx.compose.ui.unit.Dp = 0.dp,
    pullToRefreshEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val netoSnapshot by viewModel.netoClient.snapshot.collectAsStateWithLifecycle()
    val netoActionError by viewModel.netoClient.actionError.collectAsStateWithLifecycle()
    val listModifier = Modifier.fillMaxSize()
    @Composable
    fun wrapRefreshable(content: @Composable () -> Unit) {
        if (pullToRefreshEnabled) {
            PullToRefreshBox(
                isRefreshing = state.manualRefreshing && state.screen == screen,
                onRefresh = viewModel::refreshCurrentPage,
                modifier = modifier.fillMaxSize(),
            ) {
                content()
            }
        } else {
            Box(modifier = modifier.fillMaxSize()) {
                content()
            }
        }
    }
    when (screen) {
        PassScreen.HOME -> wrapRefreshable {
            HomeScreen(
                state = state,
                snapshot = netoSnapshot,
                actionError = netoActionError,
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize().padding(bottom = extraBottom),
            )
        }
        PassScreen.NODES -> NodesScreen(
            state = state,
            snapshot = netoSnapshot,
            viewModel = viewModel,
            modifier = modifier.then(listModifier).padding(bottom = extraBottom),
        )
        PassScreen.CONNECTIONS -> NetoConnectionsPane(
            snapshot = netoSnapshot,
            client = viewModel.netoClient,
            modifier = modifier.fillMaxSize().padding(bottom = extraBottom),
        )
        PassScreen.RULES -> NetoRulesPane(
            snapshot = netoSnapshot,
            client = viewModel.netoClient,
            modifier = modifier.fillMaxSize().padding(bottom = extraBottom),
        )
        PassScreen.SETTINGS -> SettingsScreen(
            state = state,
            snapshot = netoSnapshot,
            viewModel = viewModel,
            modifier = modifier.then(listModifier).padding(bottom = extraBottom),
        )
        PassScreen.OPEN_SOURCE_LICENSES -> OpenSourceLicensesScreen(modifier.then(listModifier))
        else -> wrapRefreshable {
            LazyColumn(
                modifier = listModifier,
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp + extraBottom),
                overscrollEffect = null
            ) {
                item {
                    when (screen) {
                        PassScreen.PROFILE -> if (PxBoardApi.enabled) PxBoardAccount(state, viewModel) else ProfileScreen(state, viewModel)
                        PassScreen.GIFT_CARDS -> if (PxBoardApi.enabled) PxBoardRedeemAndBillingScreen(state, viewModel) else GiftCardsScreen(state, viewModel)
                        PassScreen.ACCOUNT_SECURITY -> if (PxBoardApi.enabled) PxBoardSecurityScreen(state, viewModel) else AccountSecurityScreen(state, viewModel)
                        PassScreen.INVITE_DETAILS -> if (PxBoardApi.enabled) PxBoardAffiliateScreen(state, viewModel) else InviteDetailsScreen(state, viewModel)
                        PassScreen.SUB_LINKS -> PxBoardSubLinksScreen(state, viewModel)
                        PassScreen.TRAFFIC_LOGS -> TrafficLogsScreen(state)
                        PassScreen.TICKETS -> if (PxBoardApi.enabled) PxBoardTicketsScreen(state, viewModel) else TicketsScreen(state, viewModel)
                        PassScreen.TICKET_DETAIL -> if (PxBoardApi.enabled) PxBoardTicketDetailScreen(state, viewModel) else TicketDetailScreen(state, viewModel)
                        PassScreen.PLANS -> if (PxBoardApi.enabled) PxBoardPlansScreen(state, viewModel) else PlansScreen(state, viewModel)
                        else -> Unit
                    }
                }
            }
        }
    }
}
