package com.bond.mail.ui.screens

import com.bond.mail.ui.theme.BondDialogHost
import com.bond.mail.ui.theme.BondTopChrome
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.bond.mail.ui.theme.BondIcon as Icon
import androidx.compose.material3.MaterialTheme
import com.bond.mail.ui.theme.BondFormAction as TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bond.mail.data.db.AccountEntity
import com.bond.mail.data.db.MessageListRow
import com.bond.mail.data.performance.UiPerformanceGate
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.HomeViewModel
import com.bond.mail.ui.components.ExpandingSearchOverlay
import com.bond.mail.ui.motion.animateChromeOffset
import com.bond.mail.ui.components.MainPageTopBar
import com.bond.mail.ui.components.MailTransientErrorNotice
import com.bond.mail.ui.components.TopActionButton
import com.bond.mail.ui.components.MailContentDefaults
import com.bond.mail.ui.components.groupedItemModifier
import com.bond.mail.ui.components.MailRefreshIndicator
import com.bond.mail.ui.components.MessageCard
import com.bond.mail.ui.components.FloatingCircleAction
import com.bond.mail.ui.theme.bottomDockAuxiliaryBounds
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.motion.BondMotionDuration
import com.bond.mail.ui.motion.BondMotionEasing
import com.bond.mail.ui.motion.BondMotionSpring
import com.bond.mail.ui.motion.ObserveLazyListChromeVisibility
import com.bond.mail.ui.motion.animateToTopWithMomentum
import com.bond.mail.ui.motion.bondFadeThrough
import com.bond.mail.ui.motion.bondMotionEnabled
import com.bond.mail.ui.motion.bondPressTransform
import com.bond.mail.ui.motion.bondStaggeredEntrance
import com.bond.mail.ui.motion.rememberBondPressInteraction
import com.bond.mail.ui.motion.rememberBondPressResetter
import com.bond.mail.ui.motion.rememberBondPressScale
import com.bond.mail.ui.motion.rememberBondStaggeredEntranceState
import com.bond.mail.ui.theme.bondSurfaces
import com.bond.mail.ui.theme.BondAlertDialog
import com.bond.mail.ui.theme.BondIconButton as IconButton
import com.bond.mail.ui.theme.BondMenuEntry
import com.bond.mail.ui.theme.BondPopupMenu
import com.bond.mail.ui.theme.BondTextAction
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.theme.LocalGlassEffects
import com.bond.mail.ui.theme.glassSurface
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.bond.mail.ui.theme.BondPrimaryButton
import com.bond.mail.ui.theme.BondSearchField
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    settings: AppSettings,
    notificationPermissionGranted: Boolean,
    showPermissionGuide: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onDismissPermissionGuide: () -> Unit,
    onAddAccount: () -> Unit,
    onOpenMessage: (MessageListRow) -> Unit,
    onReplyMessage: (MessageListRow) -> Unit,
    onForwardMessage: (MessageListRow) -> Unit,
    onCompose: () -> Unit,
    chromeVisible: Boolean,
    onChromeVisibilityChanged: (Boolean) -> Unit,
    chromeControllerEnabled: Boolean = true,
    staggeredEntranceEnabled: Boolean = false,
    activeMessageId: String? = null,
) {
    val accounts by viewModel.accounts.collectAsState()
    val savedContacts by viewModel.savedContacts.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val currentFolder by viewModel.folder.collectAsState()
    val selectedAccountId by viewModel.selectedAccount.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val foregroundSession by viewModel.foregroundSession.collectAsState()
    val contentReady by viewModel.contentReady.collectAsState()
    val failure by viewModel.error.collectAsState()
    val miuixLayout = LocalUiStyle.current == UiStyle.MIUIX
    val materialLayout = LocalUiStyle.current == UiStyle.MATERIAL3
    val motionEnabled = bondMotionEnabled()
    val entranceState = rememberBondStaggeredEntranceState(
        enabled = motionEnabled && staggeredEntranceEnabled,
    )
    var topNotice by remember { mutableStateOf<String?>(null) }
    val accountById = remember(accounts) { accounts.associateBy { it.id } }
    val contactAvatarByEmail = remember(savedContacts) {
        savedContacts
            .filter { !it.avatarText.isNullOrBlank() }
            .associate { it.email.trim().lowercase() to it.avatarText }
    }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    var pendingSearchMessage by remember { mutableStateOf<MessageListRow?>(null) }
    var topMenu by remember { mutableStateOf(false) }
    var confirmDeleteSelection by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }
    val inSelectionMode = selectedIds.isNotEmpty()
    val selectedMessages = messages.filter { message -> message.id in selectedIds }
    val allVisibleSelected = messages.isNotEmpty() && messages.all { message -> message.id in selectedIds }
    val selectionWillMarkRead = selectedMessages.any { message -> message.unread }
    var selectionDisplayCount by remember { mutableIntStateOf(1) }
    var searchTransformActive by remember { mutableStateOf(false) }
    val searchOverlayActive = showSearch || searchTransformActive
    var previousChromeMode by remember {
        mutableStateOf<Pair<Boolean, Boolean>?>(null)
    }
    LaunchedEffect(inSelectionMode, searchOverlayActive) {
        val previousMode = previousChromeMode
        when {
            inSelectionMode -> onChromeVisibilityChanged(true)
            // Search owns the full result viewport. Keep the floating dock below the screen for
            // the whole container transform so it cannot cover results or be restored by scroll.
            searchOverlayActive -> onChromeVisibilityChanged(false)
            // Restore normal chrome only when a real selection/search session has just ended.
            // HomeScreen is recreated after closing a reader; writing true on that initial
            // composition made a scrolled mailbox flash its top and bottom bars back on.
            previousMode?.first == true || previousMode?.second == true ->
                onChromeVisibilityChanged(true)
        }
        previousChromeMode = inSelectionMode to searchOverlayActive
    }
    LaunchedEffect(selectedIds.size) {
        // AnimatedContent keeps the outgoing selection toolbar alive during fade-through. Preserve
        // its last non-zero count so clearing the final item never renders a one-frame "0 selected".
        if (selectedIds.isNotEmpty()) selectionDisplayCount = selectedIds.size
    }

    LaunchedEffect(foregroundSession) {
        topNotice = null
    }

    val failureText = failure?.let { tr(it.key, *it.args.toTypedArray()) }
    LaunchedEffect(failureText) {
        failureText?.let { message ->
            topNotice = message
            viewModel.clearError()
        }
    }

    val folderItems = listOf(
        FolderUi("INBOX", tr("inbox"), Icons.Filled.Inbox),
        // Junk is a recovery destination, not an obscure secondary filter. Keep it beside Inbox
        // so mail moved by another client can always be found and restored without blind scrolling.
        FolderUi("SPAM", tr("spam"), Icons.Filled.Report),
        FolderUi("UNREAD", tr("unread_mail"), Icons.Filled.MarkEmailUnread),
        FolderUi("STARRED", tr("starred"), Icons.Filled.Star),
        FolderUi("SENT", tr("sent"), Icons.AutoMirrored.Filled.Send),
        FolderUi("DRAFTS", tr("drafts"), Icons.Filled.Drafts),
        FolderUi("TRASH", tr("trash"), Icons.Filled.Delete),
    )

    @Composable
    fun AccountSubtitle() {
        Text(accounts.firstOrNull { it.id == selectedAccountId }?.displayName ?: tr("all_mailboxes"),
            style = MaterialTheme.typography.labelMedium, maxLines = 1,
            overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    fun toggleSelection(message: MessageListRow) {
        if (selectedIds.contains(message.id)) selectedIds.remove(message.id) else selectedIds.add(message.id)
    }

    fun clearSelection() = selectedIds.clear()

    BackHandler(enabled = chromeControllerEnabled && inSelectionMode) { clearSelection() }

    if (accounts.isEmpty()) {
        Scaffold(
            containerColor = if (com.bond.mail.ui.components.LocalTabletLayout.current)
                MaterialTheme.bondSurfaces.page else MaterialTheme.colorScheme.background,
            topBar = {
                Surface(color = MaterialTheme.bondSurfaces.chrome) {
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        MainPageTopBar(title = tr("mail"), subtitle = if (com.bond.mail.ui.components.LocalTabletLayout.current)
                            tr("all_mailboxes") else null)
                        if (com.bond.mail.ui.components.LocalTabletLayout.current) LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 6.dp),
                        ) {
                            items(folderItems, key = { it.id }) { folder ->
                                FolderChip(folder.label, folder.icon, currentFolder == folder.id,
                                    onClick = { viewModel.selectFolder(folder.id) })
                            }
                        }
                    }
                }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "notification-permission") {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .bondStaggeredEntrance(entranceState, index = 0),
                    ) {
                        AnimatedVisibility(
                            visible = !notificationPermissionGranted && showPermissionGuide,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = tween(260),
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                animationSpec = tween(260),
                            ) + fadeOut(animationSpec = tween(150)),
                        ) {
                            Column {
                                NotificationPermissionCard(
                                    onAllow = onRequestNotificationPermission,
                                    onReject = onDismissPermissionGuide,
                                )
                                Spacer(Modifier.height(18.dp))
                            }
                        }
                    }
                }
                item {
                    Surface(
                        modifier = Modifier
                            .then(if (com.bond.mail.ui.components.LocalTabletLayout.current)
                                Modifier.widthIn(max = 420.dp) else Modifier)
                            .animateItem()
                            .bondStaggeredEntrance(entranceState, index = 1),
                        shape = RoundedCornerShape(30.dp),
                        color = if (com.bond.mail.ui.components.LocalTabletLayout.current)
                            MaterialTheme.bondSurfaces.page else MaterialTheme.colorScheme.surface,
                        tonalElevation = if (com.bond.mail.ui.components.LocalTabletLayout.current) 0.dp else 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (com.bond.mail.ui.components.LocalTabletLayout.current) {
                                Box(Modifier.size(72.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .08f),
                                    RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Email, null, modifier = Modifier.size(32.dp),
                                        tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(tr("welcome_title"), style = MaterialTheme.typography.headlineSmall)
                            Text(tr(if (com.bond.mail.ui.components.LocalTabletLayout.current)
                                "tablet_welcome_desc" else "welcome_desc"), style = MaterialTheme.typography.bodyMedium,
                                textAlign = if (com.bond.mail.ui.components.LocalTabletLayout.current)
                                    androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Unspecified)
                            BondPrimaryButton(onClick = onAddAccount) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(tr("add_mailbox"))
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val glassEnabled = LocalGlassEffects.current
    val chromeBackdropEnabled = com.bond.mail.ui.theme.LocalTopChromeEffects.current
    val glassBackdrop = rememberLayerBackdrop()
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topChromeHeight = statusBarInset + 68.dp
    val topChromeOffset = animateChromeOffset(
        visible = chromeVisible || inSelectionMode || searchOverlayActive,
        hiddenOffset = -topChromeHeight,
        label = "home-top-chrome-slide",
    )


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.bondSurfaces.page),
    ) {
        val listState = rememberLazyListState()
        val listItemSpacing = if (materialLayout) MailContentDefaults.ItemSpacing else 0.dp
        val listHorizontalInset = if (miuixLayout) 12.dp else 16.dp
        val scrollScope = rememberCoroutineScope()
        val listBottomContentPadding by animateDpAsState(
            targetValue = if (com.bond.mail.ui.components.LocalTabletLayout.current)
            24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else if (chromeVisible) 112.dp else 18.dp,
            animationSpec = tween(
                durationMillis = BondMotionDuration.ChromeReveal,
                easing = BondMotionEasing.Standard,
            ),
            label = "mail-list-bottom-content-padding",
        )
        val scrollToTopBottomPadding = com.bond.mail.ui.motion.floatingActionBottomPadding(chromeVisible, reserveDock = !com.bond.mail.ui.components.LocalTabletLayout.current)
        val showScrollToTop by remember(listState) {
            derivedStateOf {
                val partiallyScrolled =
                    listState.firstVisibleItemIndex > 0 &&
                        listState.firstVisibleItemScrollOffset > 420
                val scrolledAwayFromTop =
                    // One header precedes the mail rows, including any visible notices.
                    listState.firstVisibleItemIndex >= 2 || partiallyScrolled
                // The saved index is restored before LazyColumn completes its first measure, while
                // canScrollForward temporarily falls back to false. Depending on that layout-only
                // flag made the button disappear for one frame after closing a reader and replay
                // its enter animation. A non-zero restored viewport is sufficient here.
                scrolledAwayFromTop
            }
        }
        val messageIds = remember(messages) { messages.map { message -> message.id } }
        val messageIndexById = remember(messageIds) {
            messageIds.withIndex().associate { indexed -> indexed.value to indexed.index }
        }
        LaunchedEffect(listState, messageIds) {
            snapshotFlow {
                val visibleMessageIndexes = listState.layoutInfo.visibleItemsInfo
                    .mapNotNull { info -> (info.key as? String)?.let(messageIndexById::get) }
                if (visibleMessageIndexes.isEmpty()) {
                    emptyList()
                } else {
                    val first = (visibleMessageIndexes.minOrNull()!! - 1).coerceAtLeast(0)
                    val lastExclusive = (visibleMessageIndexes.maxOrNull()!! + 4)
                        .coerceAtMost(messageIds.size)
                    messageIds.subList(first, lastExclusive)
                }
            }.collectLatest { visibleWindow ->
                if (visibleWindow.isEmpty()) return@collectLatest
                // Let flings and list-reveal animation settle. Only a stable viewport is worth
                // warming, otherwise fast scrolling would turn into unnecessary IMAP traffic.
                delay(240L)
                viewModel.prefetchVisibleBodies(visibleWindow)
            }
        }
        var verticalPointerGesture by remember { mutableStateOf(false) }
        var swipeGesturesReady by remember { mutableStateOf(true) }
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                swipeGesturesReady = false
            } else {
                // A short idle gate prevents the same diagonal gesture or settling fling from
                // being reinterpreted as a horizontal mail action.
                delay(140)
                swipeGesturesReady = true
            }
        }
        ObserveLazyListChromeVisibility(
            listState = listState,
            visible = chromeVisible,
            onVisibilityChanged = onChromeVisibilityChanged,
            enabled = chromeControllerEnabled && !inSelectionMode && !searchOverlayActive,
            onScrollInProgressChanged = UiPerformanceGate::setMailListScrolling,
        )
        ElasticRefreshContainer(
            refreshing = busy,
            atTop = !listState.canScrollBackward,
            onRefresh = viewModel::refresh,
            enabled = !inSelectionMode,
            modifier = Modifier.fillMaxSize(),
            indicatorTop = (topChromeHeight + topChromeOffset).coerceAtLeast(statusBarInset),
            // LazyColumn's 6dp top padding plus the folder strip's 4dp inset.
            indicatorContentInset = 10.dp,
        ) {
            LazyColumn(
                    state = listState,
                    overscrollEffect = null,
                    modifier = Modifier
                        .then(if (chromeBackdropEnabled) Modifier.layerBackdrop(glassBackdrop).background(MaterialTheme.bondSurfaces.page) else Modifier)
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                var totalX = 0f
                                var totalY = 0f
                                var directionResolved = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                            ?: break
                                        if (!change.pressed) break
                                        totalX += change.position.x - change.previousPosition.x
                                        totalY += change.position.y - change.previousPosition.y
                                        if (
                                            !directionResolved &&
                                            maxOf(abs(totalX), abs(totalY)) >= touchSlop
                                        ) {
                                            directionResolved = true
                                            // Treat an ambiguous diagonal gesture as vertical.
                                            // Horizontal mail actions only win when X is clearly
                                            // dominant, which prevents a normal list scroll from
                                            // exposing read/star actions.
                                            verticalPointerGesture =
                                                abs(totalX) <= abs(totalY) * 1.35f
                                        }
                                    }
                                } finally {
                                    verticalPointerGesture = false
                                }
                            }
                        },
                    contentPadding = PaddingValues(
                        top = topChromeHeight + 6.dp,
                        bottom = listBottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(listItemSpacing),
                ) {
                // Keep optional notices inside the header: zero-height lazy items still receive
                // Arrangement spacing and used to leave two extra gaps above the first message.
                item(key = "folder-strip") {
                    // The folder header is a separate section, not another 3 dp grouped mail row.
                    // Together with the chip row's 4 dp inset this leaves a 16 dp visible gap.
                    Column(
                        Modifier.padding(bottom = MailContentDefaults.SectionSpacing - listItemSpacing),
                    ) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bondStaggeredEntrance(entranceState, index = 1),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(folderItems, key = { it.id }) { folder ->
                                FolderChip(
                                    label = folder.label,
                                    icon = folder.icon,
                                    selected = currentFolder == folder.id,
                                    onClick = { viewModel.selectFolder(folder.id) },
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = !notificationPermissionGranted && showPermissionGuide,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = tween(260),
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                animationSpec = tween(260),
                            ) + fadeOut(animationSpec = tween(150)),
                        ) {
                            Box(
                                Modifier
                                    .padding(top = listItemSpacing)
                                    .padding(horizontal = listHorizontalInset)
                                    .bondStaggeredEntrance(entranceState, index = 2),
                            ) {
                                NotificationPermissionCard(
                                    onAllow = onRequestNotificationPermission,
                                    onReject = onDismissPermissionGuide,
                                )
                            }
                        }
                        com.bond.mail.ui.components.SendQueueBanner(
                            modifier = Modifier.padding(top = listItemSpacing)
                                .padding(horizontal = listHorizontalInset),
                        )
                    }
                }

                if (messages.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .bondStaggeredEntrance(entranceState, index = 3),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (!contentReady && busy) tr("refreshing") else tr("no_messages"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = messages,
                        key = { _, message -> message.id },
                        contentType = { _, _ -> "mail-card" },
                    ) { index, message ->
                        var animateReadState by remember(message.id) { mutableStateOf(false) }
                        val messageSelected = selectedIds.contains(message.id)
                        val itemShape = MailContentDefaults.animatedItemShape(index, messages.size, messageSelected)
                        val swipeEnabled = swipeGesturesReady &&
                            !verticalPointerGesture &&
                            !inSelectionMode &&
                            (message.deliveryState == "REMOTE" || currentFolder == "DRAFTS")
                        ProgressiveMailRow(
                            messageId = message.id,
                            // All themes animate incoming snapshots with stable lazy keys. Do not
                            // combine it with zero-height, staggered rows: that repeatedly reflows
                            // existing messages and delays a large batch by its absolute index.
                            animateArrival = false,
                            staggerIndex = index.coerceAtMost(7),
                            modifier = groupedItemModifier()
                                .bondStaggeredEntrance(entranceState, index = index + 3),
                        ) {
                            RepeatableSwipeMailRow(
                                message = message,
                                folderType = currentFolder,
                                enabled = swipeEnabled,
                                shape = itemShape,
                                horizontalInset = listHorizontalInset,
                                onStartToEnd = {
                                    when (currentFolder) {
                                        "DRAFTS" -> onOpenMessage(message)
                                        "TRASH" -> viewModel.moveToInbox(listOf(message))
                                        "SENT" -> onForwardMessage(message)
                                        else -> {
                                            animateReadState = true
                                            viewModel.toggleUnread(message)
                                        }
                                    }
                                },
                                onEndToStart = {
                                    when (currentFolder) {
                                        "DRAFTS", "SENT" -> viewModel.delete(message)
                                        "TRASH" -> viewModel.permanentlyDelete(message)
                                        else -> viewModel.toggleStarred(message)
                                    }
                                },
                            ) {
                                MessageCard(
                                    message = message,
                                    account = accountById[message.accountId],
                                    contactAvatarText = contactAvatarByEmail[
                                        message.contactAddressKey()
                                    ],
                                    density = settings.density,
                                    monetBrandIcons = settings.monetBrandIcons,
                                    selected = messageSelected,
                                    active = message.id == activeMessageId,
                                    selectionMode = inSelectionMode,
                                    animateReadState = animateReadState,
                                    shape = itemShape,
                                    showDivider = !materialLayout && index < messages.lastIndex && !messageSelected && !selectedIds.contains(messages[index + 1].id),
                                    onOpen = {
                                        animateReadState = true
                                        if (inSelectionMode) toggleSelection(message) else onOpenMessage(message)
                                    },
                                    onLongClick = { toggleSelection(message) },
                                    onStar = { viewModel.toggleStarred(message) },
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(Modifier.align(Alignment.BottomCenter).bottomDockAuxiliaryBounds(scrollToTopBottomPadding)) {
            AnimatedVisibility(
                visible = showScrollToTop && !inSelectionMode && !searchOverlayActive,
                modifier = Modifier
                    .align(Alignment.BottomEnd),
                enter = fadeIn(tween(150)) +
                    scaleIn(initialScale = 0.78f, animationSpec = tween(180)) +
                    slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(180)),
                exit = fadeOut(tween(120)) +
                    scaleOut(targetScale = 0.80f, animationSpec = tween(150)) +
                    slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(150)),
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.bond.mail.ui.theme.LocalGlassBackdrop provides glassBackdrop.takeIf { glassEnabled },
                ) {
                    FloatingCircleAction(
                        onClick = {
                            scrollScope.launch {
                                listState.animateToTopWithMomentum(motionEnabled)
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        containerColor = MaterialTheme.bondSurfaces.popup.copy(alpha = 0.96f),
                        contentColor = if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = tr("scroll_to_top"),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            com.bond.mail.ui.theme.LocalGlassBackdrop provides glassBackdrop.takeIf { glassEnabled },
        ) {
            BondTopChrome(
                visible = chromeVisible || inSelectionMode || searchOverlayActive,
                backdrop = glassBackdrop.takeIf { chromeBackdropEnabled },
                modifier = Modifier.align(Alignment.TopCenter)
                    .bondStaggeredEntrance(entranceState, index = 0, verticalOffset = 8.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        AnimatedContent(
                            targetState = inSelectionMode,
                            transitionSpec = {
                                if (glassEnabled) bondFadeThrough(motionEnabled)
                                    .using(androidx.compose.animation.SizeTransform(clip = false))
                                else bondFadeThrough(motionEnabled)
                            },
                            label = "top-bar-fade-through",
                        ) { selecting ->
                            if (selecting) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) 4.dp else 0.dp),
                                ) {
                                    IconButton(onClick = ::clearSelection) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = tr("back"),
                                        )
                                    }
                                    Text(
                                        "${if (selectedIds.isNotEmpty()) selectedIds.size else selectionDisplayCount} ${tr("selected_count")}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f).padding(horizontal =
                                            if (glassEnabled) com.bond.mail.ui.theme.GlassTopBarDefaults.TitleSpacing - 4.dp else 0.dp),
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                    IconButton(
                                        onClick = {
                                            if (allVisibleSelected) {
                                                clearSelection()
                                            } else {
                                                selectedIds.clear()
                                                selectedIds.addAll(messages.map { message -> message.id })
                                            }
                                        },
                                    ) {
                                        Icon(
                                            if (allVisibleSelected) Icons.Default.Close else Icons.Default.SelectAll,
                                            contentDescription = tr(
                                                if (allVisibleSelected) "cancel_select_all" else "select_all",
                                            ),
                                        )
                                    }
                                    when (currentFolder) {
                                        "TRASH" -> {
                                            IconButton(
                                                onClick = {
                                                    viewModel.moveToInbox(selectedMessages.toList())
                                                    clearSelection()
                                                },
                                            ) {
                                                Icon(
                                                    Icons.Default.RestoreFromTrash,
                                                    contentDescription = tr("restore_mail"),
                                                )
                                            }
                                            IconButton(onClick = { confirmDeleteSelection = true }) {
                                                Icon(
                                                    Icons.Default.DeleteForever,
                                                    contentDescription = tr("delete_permanently"),
                                                )
                                            }
                                        }
                                        else -> {
                                            if (currentFolder == "SPAM") {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.restoreSendersFromSpam(selectedMessages.toList())
                                                        clearSelection()
                                                    },
                                                ) {
                                                    Icon(
                                                        Icons.Default.Inbox,
                                                        contentDescription = tr("move_to_inbox"),
                                                    )
                                                }
                                            } else if (currentFolder !in setOf("DRAFTS", "SENT")) {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.moveSendersToSpam(selectedMessages.toList())
                                                        clearSelection()
                                                    },
                                                ) {
                                                    Icon(
                                                        Icons.Default.Report,
                                                        contentDescription = tr("spam"),
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { confirmDeleteSelection = true }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = tr(
                                                        if (currentFolder == "DRAFTS") {
                                                            "discard_draft"
                                                        } else {
                                                            "delete"
                                                        },
                                                    ),
                                                )
                                            }
                                            if (currentFolder != "DRAFTS") {
                                                IconButton(
                                                    onClick = {
                                                        val target = selectedMessages.toList()
                                                        if (selectionWillMarkRead) {
                                                            viewModel.markAllRead(target)
                                                        } else {
                                                            viewModel.markAllUnread(target)
                                                        }
                                                        clearSelection()
                                                    },
                                                ) {
                                                    Icon(
                                                        if (selectionWillMarkRead) {
                                                            Icons.Default.MarkEmailRead
                                                        } else {
                                                            Icons.Default.MarkEmailUnread
                                                        },
                                                        contentDescription = tr(
                                                            if (selectionWillMarkRead) {
                                                                "mark_read"
                                                            } else {
                                                                "mark_unread"
                                                            },
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                MainPageTopBar(
                                    title = tr("mail"),
                                    subtitleContent = if (com.bond.mail.ui.components.LocalTabletLayout.current)
                                        ({ AccountSubtitle() }) else null,
                                    searchLabel = tr("search"),
                                    onSearch = { pendingSearchMessage = null; showSearch = true },
                                    searchOverlayActive = searchOverlayActive,
                                    onSearchBoundsChanged = { searchSourceBounds = it },
                                ) {
                                    TopActionButton(onClick = onAddAccount) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = tr("add_mailbox"),
                                        )
                                    }
                                    BondPopupMenu(
                                        expanded = topMenu,
                                        onDismissRequest = { topMenu = false },
                                        entries = listOf(
                                            BondMenuEntry(
                                                text = tr("select_all"),
                                                onClick = {
                                                    selectedIds.clear()
                                                    selectedIds.addAll(messages.map { it.id })
                                                    topMenu = false
                                                },
                                            ),
                                            BondMenuEntry(
                                                text = tr("mark_all_read"),
                                                onClick = {
                                                    viewModel.markAllRead(messages)
                                                    topMenu = false
                                                },
                                            ),
                                        ),
                                    ) {
                                        TopActionButton(onClick = { topMenu = true }) {
                                            Icon(
                                                Icons.Default.MoreVert,
                                                contentDescription = tr("more"),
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

        SearchContainerOverlay(
            expanded = showSearch,
            sourceBounds = searchSourceBounds,
            query = query,
            onLoadMore = viewModel::loadMoreSearch,
            onQueryChange = { viewModel.searchLimit.value = 100; viewModel.searchQuery.value = it },
            results = messages,
            accountById = accountById,
            contactAvatarByEmail = contactAvatarByEmail,
            settings = settings,
            onOpenMessage = { message ->
                pendingSearchMessage = message
                showSearch = false
            },
            onDismiss = {
                pendingSearchMessage = null
                showSearch = false
            },
            onClosed = {
                viewModel.searchQuery.value = ""
                pendingSearchMessage?.let { pending ->
                    pendingSearchMessage = null
                    onOpenMessage(pending)
                }
            },
            onTransformActivityChanged = { active -> searchTransformActive = active },
        )

        MailTransientErrorNotice(
            message = topNotice,
            onDismiss = { topNotice = null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            backdrop = glassBackdrop.takeIf { glassEnabled },
        )

        BondDialogHost(confirmDeleteSelection) {
            BondAlertDialog(
                onDismissRequest = { confirmDeleteSelection = false },
                title = {
                    Text(
                        tr(
                            if (currentFolder == "TRASH") {
                                "confirm_permanent_delete_title"
                            } else {
                                "confirm_delete_message_title"
                            },
                        ),
                    )
                },
                text = {
                    Text(
                        when {
                            currentFolder == "TRASH" && selectedIds.size <= 1 ->
                                tr("confirm_permanent_delete_body")
                            currentFolder == "TRASH" ->
                                tr(
                                    "confirm_permanent_delete_messages_body",
                                    selectedIds.size.toString(),
                                )
                            selectedIds.size <= 1 -> tr("confirm_delete_message_body")
                            else -> tr(
                                "confirm_delete_messages_body",
                                selectedIds.size.toString(),
                            )
                        },
                    )
                },
                confirmButton = {
                    BondTextAction(
                        text = tr(
                            if (currentFolder == "TRASH") {
                                "delete_permanently"
                            } else {
                                "delete"
                            },
                        ),
                        destructive = true,
                        onClick = {
                            val target = messages.filter { it.id in selectedIds }
                            if (currentFolder == "TRASH") {
                                viewModel.permanentlyDeleteMany(target)
                            } else {
                                viewModel.deleteMany(target)
                            }
                            clearSelection()
                            confirmDeleteSelection = false
                        },
                    )
                },
                dismissButton = {
                    BondTextAction(
                        text = tr("cancel"),
                        onClick = { confirmDeleteSelection = false },
                    )
                },
            )
        }
    }
}

private fun MessageListRow.contactAddressKey(): String {
    val outgoing = folderType == "SENT" || folderType == "DRAFTS"
    val raw = if (outgoing) recipients.substringBefore(',') else senderAddress
    return raw
        .trim()
        .substringAfterLast('<')
        .substringBefore('>')
        .trim()
        .lowercase()
}

@Composable
private fun ProgressiveMailRow(
    messageId: String,
    animateArrival: Boolean,
    staggerIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motionEnabled = bondMotionEnabled()
    var visible by remember(messageId) {
        mutableStateOf(!animateArrival || !motionEnabled)
    }

    LaunchedEffect(messageId, animateArrival, motionEnabled) {
        if (animateArrival && motionEnabled) {
            // 18 ms is less than two frames on a 90 Hz panel and looked like one bulk flash.
            // Keep each new row at zero height until its turn so the list grows one mail at a time.
            delay(staggerIndex.coerceIn(0, 7) * 90L)
        }
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter = expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = tween(
                durationMillis = 260,
                easing = BondMotionEasing.EmphasizedDecelerate,
            ),
        ) + fadeIn(
            animationSpec = tween(
                durationMillis = 210,
                easing = BondMotionEasing.EmphasizedDecelerate,
            ),
        ) + slideInVertically(
            initialOffsetY = { height -> height / 5 },
            animationSpec = tween(
                durationMillis = 260,
                easing = BondMotionEasing.EmphasizedDecelerate,
            ),
        ),
    ) {
        Box(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
internal fun ElasticRefreshContainer(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    indicatorTop: Dp = 0.dp,
    indicatorContentInset: Dp = 0.dp,
    atTop: Boolean = true,
    content: @Composable () -> Unit,
) {
    // Miuix 0.9.5's native refresh container consumes every scroll while refreshing.
    // Own the gesture here for all themes so a slow sync never locks the mailbox;
    // MailRefreshIndicator still renders each theme's own activity indicator.
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val motionEnabled = bondMotionEnabled()
    val triggerPx = with(density) { 80.dp.toPx() }
    val maximumPx = with(density) { 128.dp.toPx() }
    val refreshHoldPx = with(density) { 56.dp.toPx() }
    var pullOffsetPx by remember { mutableFloatStateOf(0f) }
    var returning by remember { mutableStateOf(false) }
    var keepIndicatorDuringReturn by remember { mutableStateOf(false) }
    var returnGeneration by remember { mutableStateOf(0) }
    var thresholdHapticSent by remember { mutableStateOf(false) }
    var previousRefreshing by remember { mutableStateOf(false) }
    var userDragging by remember { mutableStateOf(false) }
    val latestRefreshing by rememberUpdatedState(refreshing)
    val latestAtTop by rememberUpdatedState(atTop)
    val latestOnRefresh by rememberUpdatedState(onRefresh)
    val latestEnabled by rememberUpdatedState(enabled)

    fun interruptReturn() {
        if (returning) {
            returnGeneration++
            returning = false
            keepIndicatorDuringReturn = false
        }
    }

    suspend fun settle(target: Float, keepIndicator: Boolean = false) {
        val generation = ++returnGeneration
        if (abs(pullOffsetPx - target) < .5f) {
            pullOffsetPx = target
            returning = false
            keepIndicatorDuringReturn = false
            return
        }
        returning = true
        keepIndicatorDuringReturn = keepIndicator
        try {
            // The pull displacement and indicator spacing return on the same timeline. A spring
            // with the finger's outward velocity can bounce through zero and reopen the spacing.
            animate(
                initialValue = pullOffsetPx,
                targetValue = target,
                animationSpec = tween(
                    if (motionEnabled) BondMotionDuration.RefreshReturn else 0,
                    easing = BondMotionEasing.Standard,
                ),
            ) { value, _ ->
                if (generation == returnGeneration) pullOffsetPx = value
            }
        } finally {
            if (generation == returnGeneration) {
                returning = false
                keepIndicatorDuringReturn = false
            }
        }
    }

    val nestedScrollConnection = remember(triggerPx, maximumPx, refreshHoldPx, motionEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!latestEnabled) return Offset.Zero
                if (source == NestedScrollSource.UserInput) {
                    userDragging = true
                    interruptReturn()
                }
                if (available.y < 0f && pullOffsetPx > 0f) {
                    if (source == NestedScrollSource.UserInput) interruptReturn()
                    val consumedY = available.y.coerceAtLeast(-pullOffsetPx)
                    pullOffsetPx = (pullOffsetPx + consumedY).coerceAtLeast(0f)
                    if (pullOffsetPx < triggerPx) thresholdHapticSent = false
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!latestEnabled) return Offset.Zero
                if (
                    source == NestedScrollSource.UserInput &&
                    available.y > 0f
                ) {
                    interruptReturn()
                    val fraction = (pullOffsetPx / maximumPx).coerceIn(0f, 1f)
                    val resistance = (0.56f - fraction * 0.38f).coerceAtLeast(0.18f)
                    pullOffsetPx = (pullOffsetPx + available.y * resistance).coerceAtMost(maximumPx)
                    val armed = pullOffsetPx >= triggerPx
                    // Pulling an active refresh only reveals its status; it never arms a
                    // second request or produces another threshold haptic.
                    if (armed && !latestRefreshing && !thresholdHapticSent) {
                        thresholdHapticSent = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else if (!armed) {
                        thresholdHapticSent = false
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                userDragging = false
                if (!latestEnabled) return Velocity.Zero
                // With no pulled header, both fling directions belong to the list immediately.
                // Even a zero-distance settle suspends until its animation ends.
                if (pullOffsetPx <= 0f) return Velocity.Zero
                if (latestRefreshing) {
                    // A pulled header joins the running refresh without starting another request.
                    settle(if (latestAtTop) refreshHoldPx else 0f, keepIndicator = true)
                    return Velocity(0f, available.y)
                }
                if (pullOffsetPx <= 0f) return Velocity.Zero
                val shouldRefresh = pullOffsetPx >= triggerPx
                if (shouldRefresh) latestOnRefresh()
                settle(
                    target = if (shouldRefresh) refreshHoldPx else 0f,
                    keepIndicator = shouldRefresh,
                )
                // A very fast refresh may finish before the release animation does.
                if (!latestRefreshing && pullOffsetPx > 0f) settle(0f, keepIndicator = shouldRefresh)
                thresholdHapticSent = false
                return Velocity(0f, available.y)
            }
        }
    }

    LaunchedEffect(refreshing, atTop, userDragging) {
        val completedRefresh = previousRefreshing && !refreshing
        previousRefreshing = refreshing
        // Visibility follows the viewport, not a latch lasting for the whole network request.
        // Returning to the first row must reveal an ongoing refresh again.
        if (refreshing && atTop) {
            // Do not animate the viewport underneath a finger returning to the first row.
            // An actual pull settles in onPreFling; a normal return reveals the header here.
            if (!userDragging && !returning) settle(refreshHoldPx, keepIndicator = true)
        } else if (pullOffsetPx > 0f && (refreshing || completedRefresh)) {
            settle(0f, keepIndicator = true)
        }
        if (!refreshing) {
            thresholdHapticSent = false
        }
    }

    LaunchedEffect(enabled) {
        if (!enabled && pullOffsetPx > 0f) settle(0f)
        if (!enabled) thresholdHapticSent = false
    }

    // Only the list viewport moves; the fixed app bar and bottom dock stay in place.
    val indicatorVisible = pullOffsetPx > 0f
    Box(modifier.nestedScroll(nestedScrollConnection)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, pullOffsetPx.roundToInt()) },
        ) {
            content()
        }
        if (indicatorVisible) {
            val progress = (pullOffsetPx / triggerPx).coerceAtLeast(0f)
            val spinning = refreshing || keepIndicatorDuringReturn
            val indicatorHeight = com.bond.mail.ui.components.mailRefreshIndicatorHeight(
                LocalUiStyle.current, spinning, progress,
            )
            val refreshDescription = tr("refreshing")
            val indicatorModifier = Modifier.align(Alignment.TopCenter)
                    .padding(top = indicatorTop)
                    .offset {
                        IntOffset(0, ((pullOffsetPx + with(density) { (indicatorContentInset - indicatorHeight).toPx() }) / 2f)
                            .coerceAtLeast(0f).roundToInt())
                    }
                    .graphicsLayer {
                        alpha = (pullOffsetPx / with(density) { 28.dp.toPx() }).coerceIn(0f, 1f)
                    }
                    .semantics { if (refreshing) contentDescription = refreshDescription }
            MailRefreshIndicator(spinning, progress, indicatorModifier)
        }
    }
}

@Composable
private fun RepeatableSwipeMailRow(
    message: MessageListRow,
    folderType: String,
    enabled: Boolean,
    shape: Shape,
    horizontalInset: Dp,
    onStartToEnd: () -> Unit,
    onEndToStart: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val releaseThresholdPx = with(density) { 52.dp.toPx() }
    val maximumOffsetPx = with(density) { 132.dp.toPx() }
    var offsetPx by remember(message.id) { mutableFloatStateOf(0f) }
    val latestStartAction by rememberUpdatedState(onStartToEnd)
    val latestEndAction by rememberUpdatedState(onEndToStart)
    val draggableState = rememberDraggableState { delta ->
        offsetPx = (offsetPx + delta).coerceIn(-maximumOffsetPx, maximumOffsetPx)
    }

    LaunchedEffect(enabled) {
        if (!enabled) offsetPx = 0f
    }

    val direction = when {
        offsetPx > 0f -> SwipeToDismissBoxValue.StartToEnd
        offsetPx < 0f -> SwipeToDismissBoxValue.EndToStart
        else -> SwipeToDismissBoxValue.Settled
    }
    val progress = (abs(offsetPx) / releaseThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .padding(horizontal = horizontalInset)
            .fillMaxWidth()
            .clip(shape)
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStopped = {
                    val releasedOffset = offsetPx
                    val commit = abs(releasedOffset) >= releaseThresholdPx
                    animate(
                        initialValue = releasedOffset,
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = BondMotionDuration.EffectShort,
                            easing = BondMotionEasing.Standard,
                        ),
                    ) { value, _ ->
                        offsetPx = value
                    }
                    offsetPx = 0f
                    if (commit) {
                        if (releasedOffset > 0f) latestStartAction() else latestEndAction()
                    }
                },
            ),
    ) {
        SwipeActionBackground(
            message = message,
            folderType = folderType,
            direction = direction,
            progress = progress,
            shape = shape,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetPx.roundToInt(), 0) },
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeActionBackground(
    message: MessageListRow,
    folderType: String,
    direction: SwipeToDismissBoxValue,
    progress: Float,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val startAction = direction == SwipeToDismissBoxValue.StartToEnd
    val endAction = direction == SwipeToDismissBoxValue.EndToStart
    val destructiveAction = endAction && folderType in setOf("DRAFTS", "SENT", "TRASH")
    val background = when {
        startAction -> MaterialTheme.colorScheme.secondaryContainer
        destructiveAction -> MaterialTheme.colorScheme.errorContainer
        endAction -> MaterialTheme.colorScheme.tertiaryContainer
        else -> Color.Transparent
    }
    val contentColor = when {
        startAction -> MaterialTheme.colorScheme.onSecondaryContainer
        destructiveAction -> MaterialTheme.colorScheme.onErrorContainer
        endAction -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> Color.Transparent
    }
    val iconScale = 0.72f + progress.coerceIn(0f, 1f) * 0.28f

    Box(
        // The parent Box passes matchParentSize() after the mail card establishes the row height.
        // fillMaxSize() inside an unconstrained LazyColumn item previously collapsed toward the
        // icon's intrinsic height, leaving a thin action strip while swiping.
        modifier = modifier
            .clip(shape)
            .background(background)
            .padding(horizontal = 24.dp),
        contentAlignment = if (startAction) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        if (startAction || endAction) {
            Icon(
                imageVector = when {
                    folderType == "DRAFTS" && startAction -> Icons.Default.Edit
                    folderType == "DRAFTS" -> Icons.Default.Delete
                    folderType == "SENT" && startAction -> Icons.AutoMirrored.Filled.Reply
                    folderType == "SENT" -> Icons.Default.Delete
                    folderType == "TRASH" && startAction -> Icons.Default.RestoreFromTrash
                    folderType == "TRASH" -> Icons.Default.DeleteForever
                    startAction && message.unread -> Icons.Default.MarkEmailRead
                    startAction -> Icons.Default.MarkEmailUnread
                    message.starred -> Icons.Outlined.StarBorder
                    else -> Icons.Default.Star
                },
                contentDescription = when {
                    folderType == "DRAFTS" && startAction -> tr("continue_draft")
                    folderType == "DRAFTS" -> tr("discard_draft")
                    folderType == "SENT" && startAction -> tr("forward")
                    folderType == "SENT" -> tr("delete")
                    folderType == "TRASH" && startAction -> tr("restore_mail")
                    folderType == "TRASH" -> tr("delete_permanently")
                    startAction && message.unread -> tr("mark_read")
                    startAction -> tr("mark_unread")
                    message.starred -> tr("unstar")
                    else -> tr("star")
                },
                tint = contentColor,
                modifier = Modifier.graphicsLayer {
                    alpha = progress.coerceIn(0f, 1f)
                    scaleX = iconScale
                    scaleY = iconScale
                },
            )
        }
    }
}

private data class FolderUi(
    val id: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun FolderChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val labelStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.SemiBold)
    val labelWidth = rememberTextMeasurer().measure(label, labelStyle, maxLines = 1).size.width
    val expandedWidth = with(LocalDensity.current) { labelWidth.toDp() } + 44.dp
    val width by animateDpAsState(
        targetValue = if (selected) maxOf(108.dp, expandedWidth) else 48.dp,
        animationSpec = tween(220),
        label = "folder-chip-width",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(if (selected) 190 else 90),
        label = "folder-chip-label",
    )

    if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) {
        // This row is part of the recorded list: use the canvas material source,
        // never sample the list's own layer (which would create a render cycle).
        com.bond.mail.ui.theme.GlassButton(
            onClick = onClick,
            modifier = Modifier.width(width).height(52.dp).semantics {
                contentDescription = label
                this.selected = selected
            },
            primary = selected,
            iconOnly = true,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp))
            if (selected) Text(label, style = labelStyle, maxLines = 1,
                modifier = Modifier.clearAndSetSemantics { }.graphicsLayer { alpha = labelAlpha })
        }
        return
    }

    val interactionSource = rememberBondPressInteraction()
    Surface(
        modifier = Modifier.width(width).height(52.dp),
        shape = RoundedCornerShape(26.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.bondSurfaces.section,
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = label }
                .selectable(
                    selected = selected,
                    role = Role.Tab,
                    interactionSource = interactionSource,
                    indication = if (LocalUiStyle.current == UiStyle.MIUIX) null else LocalIndication.current,
                    onClick = onClick,
                )
                .padding(horizontal = if (selected) 6.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp))
            if (selected) {
                Text(
                    label,
                    modifier = Modifier
                        .clearAndSetSemantics { }
                        .padding(start = 7.dp)
                        .graphicsLayer { alpha = labelAlpha },
                    style = labelStyle,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SearchContainerOverlay(
    expanded: Boolean,
    sourceBounds: Rect?,
    query: String,
    onQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    results: List<MessageListRow>,
    accountById: Map<String, AccountEntity>,
    contactAvatarByEmail: Map<String, String?>,
    settings: AppSettings,
    onOpenMessage: (MessageListRow) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    onTransformActivityChanged: (Boolean) -> Unit,
) {
    val miuixLayout = LocalUiStyle.current == UiStyle.MIUIX
    val materialLayout = LocalUiStyle.current == UiStyle.MATERIAL3
    ExpandingSearchOverlay(
        expanded = expanded,
        sourceBounds = sourceBounds,
        query = query,
        onQueryChange = onQueryChange,
        placeholder = tr("search"),
        onDismiss = onDismiss,
        onClosed = onClosed,
        onTransformActivityChanged = onTransformActivityChanged,
    ) {
        when {
            query.isBlank() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tr("search_filter_help"), Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            results.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tr("no_search_results"))
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 10.dp),
                    contentPadding = PaddingValues(
                        start = if (miuixLayout) 12.dp else 16.dp,
                        end = if (miuixLayout) 12.dp else 16.dp,
                        bottom = 18.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (materialLayout) MailContentDefaults.ItemSpacing else 0.dp,
                    ),
                ) {
                    item { Text(tr("search_filter_help"), style = MaterialTheme.typography.bodySmall) }
                    item { TextButton(onClick = onLoadMore) { Text(tr("load_more")) } }
                    itemsIndexed(
                        items = results,
                        key = { _, message -> message.id },
                    ) { index, message ->
                        MessageCard(
                            modifier = groupedItemModifier(),
                            message = message,
                            account = accountById[message.accountId],
                            contactAvatarText = contactAvatarByEmail[
                                message.contactAddressKey()
                            ],
                            density = settings.density,
                            monetBrandIcons = settings.monetBrandIcons,
                            shape = MailContentDefaults.animatedItemShape(index, results.size, selected = false),
                            showDivider = !materialLayout && index < results.lastIndex,
                            onOpen = { onOpenMessage(message) },
                            onLongClick = {},
                            onStar = {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard(
    onAllow: () -> Unit,
    onReject: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("notification_permission_title"), style = MaterialTheme.typography.titleMedium)
            Text(
                tr("notification_permission_desc"),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            com.bond.mail.ui.theme.BondAdaptiveActionRow(
                horizontalSpacing = 8.dp,
                modifier = Modifier.align(Alignment.End),
            ) {
                BondTextAction(
                    text = tr("notification_permission_reject"),
                    onClick = onReject,
                )
                BondPrimaryButton(onClick = onAllow) {
                    Text(tr("notification_permission_allow"))
                }
            }
        }
    }
}
