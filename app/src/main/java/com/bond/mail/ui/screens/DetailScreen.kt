package com.bond.mail.ui.screens

import com.bond.mail.ui.theme.BondDialogHost
import com.bond.mail.ui.theme.BondTopChrome
import com.bond.mail.data.settings.MailPresentationStore
import com.bond.mail.data.settings.SenderPresentationRules
import com.bond.mail.data.settings.MailDisplayMode
import com.bond.mail.ui.components.SenderIconDialog
import com.bond.mail.ui.components.MailDisplayModeDialog
import com.bond.mail.ui.components.MailDocumentProgressIndicator
import com.bond.mail.ui.components.MailTransientErrorNotice
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Category

import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Close
import com.bond.mail.ui.components.LocalTabletLayout
import com.bond.mail.ui.components.TabletReaderActionBar
import com.bond.mail.ui.components.TabletReaderTools
import com.bond.mail.ui.components.TabletMailToolButton
import com.bond.mail.ui.components.InlineMailTranslationState
import com.bond.mail.ui.components.InlineTranslationSelectors
import com.bond.mail.ui.components.rememberInlineMailTranslation

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.text.TextUtils
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.MotionEvent
import android.view.View
import com.bond.mail.ui.components.showBondTransientMessage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import com.bond.mail.ui.theme.BondIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.bond.mail.AppContainer
import com.bond.mail.data.db.ACCOUNT_DISPLAY_NAME_MAX_LENGTH
import com.bond.mail.data.db.MessageEntity
import com.bond.mail.data.model.visibleEmail
import com.bond.mail.data.mail.MailAttachmentCodec
import com.bond.mail.data.mail.AttachmentDownloadStore
import com.bond.mail.data.mail.MailAttachmentInfo
import com.bond.mail.data.mail.MailLog
import com.bond.mail.data.mail.MimeParser
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.data.settings.RemoteImagePolicy
import com.bond.mail.ui.components.FloatingCircleAction
import com.bond.mail.ui.components.ContactAvatar
import com.bond.mail.ui.components.brandAvatarPalette
import com.bond.mail.ui.components.contactAvatarText
import com.bond.mail.ui.components.MailWebHeader
import com.bond.mail.ui.components.MailHeaderSpacing
import com.bond.mail.ui.components.contactLogoSvgMarkup
import com.bond.mail.ui.components.MailWebViewCache
import com.bond.mail.ui.components.MailWebViewPool
import com.bond.mail.ui.components.applyMailPresentation
import com.bond.mail.ui.components.configureMailZoom
import com.bond.mail.ui.components.mailBodyZoomController
import com.bond.mail.ui.components.zoomMailBodyBy
import com.bond.mail.ui.components.resetMailZoom
import com.bond.mail.ui.components.PreparedMailDocument
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.motion.BondMotionDuration
import com.bond.mail.ui.motion.BondMotionEasing
import com.bond.mail.ui.motion.animateChromeOffset
import com.bond.mail.ui.motion.bondMotionEnabled
import com.bond.mail.ui.theme.bondSurfaces
import com.bond.mail.ui.theme.BondPrimaryButton
import com.bond.mail.ui.theme.BondAlertDialog
import com.bond.mail.ui.theme.BondIconButton
import com.bond.mail.ui.theme.BondMenuEntry
import com.bond.mail.ui.theme.BondPopupMenu
import com.bond.mail.ui.theme.BondTextAction
import com.bond.mail.ui.bestForwardText
import com.bond.mail.ui.theme.LocalGlassBackdrop
import com.bond.mail.ui.theme.LocalGlassEffects
import com.bond.mail.ui.theme.glassSurface
import com.bond.mail.ui.theme.glassDockSurface
import com.bond.mail.ui.theme.AppBottomDock
import com.bond.mail.ui.theme.LocalAppDock
import com.bond.mail.ui.theme.ReaderDockActions
import com.bond.mail.ui.theme.bottomDockOffset
import com.bond.mail.ui.theme.BottomDockDefaults
import androidx.compose.foundation.layout.widthIn
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.theme.BondTopAppBar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val MAIL_OPEN_READY_TIMEOUT_MS = 120L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    container: AppContainer,
    messageId: String,
    initialMessage: MessageEntity?,
    markSeenOnOpen: Boolean,
    settings: AppSettings,
    onFirstContentReady: () -> Unit = {},
    onMessageSnapshot: (MessageEntity) -> Unit,
    onBack: () -> Unit,
    onDelete: (MessageEntity) -> Unit,
    onMoveSenderToSpam: (MessageEntity) -> Unit,
    onRestoreSenderFromSpam: (MessageEntity) -> Unit,
    onReply: (String, String, String) -> Unit,
    onForward: (String, String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val storedMessage by container.repository.message(messageId).collectAsState(initial = initialMessage)
    // Room invalidation is asynchronous relative to the interactive BODY call. Keep the returned
    // entity in Compose state so the same frame that ends loading can already render the final HTML,
    // instead of briefly loading an empty plain-text document before Room emits the upsert.
    var immediateOpenResult by remember(messageId) { mutableStateOf<MessageEntity?>(null) }
    val accounts by container.repository.accounts.collectAsState(
        initial = container.repository.startupAccountsSnapshot(),
    )
    val savedContacts by container.repository.savedContacts.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnMessageSnapshot by rememberUpdatedState(onMessageSnapshot)
    var moreOpen by remember { mutableStateOf(false) }
    var toolsOpen by remember(messageId) { mutableStateOf(false) }
    var aiOpen by remember(messageId) { mutableStateOf(false) }
    var externalUrl by remember { mutableStateOf<String?>(null) }
    var bodyLoading by remember(messageId) {
        mutableStateOf(initialMessage == null || initialMessage.needsBodyRefresh())
    }
    var bodyLoadFailed by remember(messageId) { mutableStateOf(false) }
    var bodyLoadNoticeVisible by remember(messageId) { mutableStateOf(false) }
    var bodyLoadFailure by remember(messageId) { mutableStateOf<com.bond.mail.data.model.UiFailure?>(null) }
    var bodyRetryToken by remember(messageId) { mutableStateOf(0) }
    var renderRetryToken by remember(messageId) { mutableStateOf(0) }
    var renderFailed by remember(messageId) { mutableStateOf(false) }
    var rendererRecoveryCount by remember(messageId) { mutableStateOf(0) }
    var firstContentReadyReported by remember(messageId) { mutableStateOf(false) }
    var activeMailWebView by remember(messageId) { mutableStateOf<WebView?>(null) }
    val mailContentScrollY = remember(messageId) { mutableIntStateOf(0) }
    val reportFirstContentReady = {
        if (!firstContentReadyReported) {
            firstContentReadyReported = true
            onFirstContentReady()
        }
    }
    LaunchedEffect(messageId) {
        // Readiness means a drawable sheet, not a completed network request. Let the native
        // subject/loading placeholder draw before opening a new mail; cached documents get only
        // a short grace period to avoid an unnecessary placeholder on a fast revisit.
        withFrameNanos { }
        withFrameNanos { }
        if (initialMessage != null && !initialMessage.needsBodyRefresh()) {
            delay(MAIL_OPEN_READY_TIMEOUT_MS)
        }
        reportFirstContentReady()
    }
    // Short mail can dismiss the floating actions without leaving an empty top app bar slot.
    val tablet = LocalTabletLayout.current
    var tabletFooterHeight by remember(messageId) { mutableIntStateOf(0) }
    val tabletFooterInset = with(LocalDensity.current) { tabletFooterHeight.toDp() }
    var translationOptionsOpen by remember(messageId) { mutableStateOf(false) }
    var chromeVisible by remember(messageId) { mutableStateOf(true) }
    var topChromeVisible by remember(messageId) { mutableStateOf(true) }
    var confirmDelete by remember(messageId) { mutableStateOf(false) }
    val attachmentDownloadStore = remember(context) { AttachmentDownloadStore(context.applicationContext) }
    var attachmentListOpen by remember(messageId) { mutableStateOf(false) }
    var attachmentDownloadPromptIndex by remember(messageId) { mutableStateOf<Int?>(null) }
    var downloadingAttachmentIndex by remember(messageId) { mutableStateOf<Int?>(null) }
    var pendingFolderAttachmentIndex by remember(messageId) { mutableStateOf<Int?>(null) }
    // Use Chromium's native scrolling only. Returning zero keeps the existing WebView listener
    // compatible while disabling BondMail's custom rubber-band displacement.
    val updateTopPull: (Float) -> Float = { 0f }
    val releaseTopPull: () -> Unit = {}
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var measuredTopBarHeight by remember { mutableIntStateOf(0) }
    val settledTopBarHeight = rememberSettledMailTopBarHeight(measuredTopBarHeight)
    val detailTopBarHeight = if (settledTopBarHeight > 0) {
        with(LocalDensity.current) { settledTopBarHeight.toDp() }
    } else statusBarInset + if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) 60.dp else 64.dp

    val item = remember(storedMessage, immediateOpenResult) {
        mergeImmediateOpenResult(
            stored = storedMessage,
            opened = immediateOpenResult,
        )
    }
    val latestItem by rememberUpdatedState(item)
    val verificationCode = rememberVerificationCode(item)
    val messageContentTopInset = detailTopBarHeight + MailHeaderSpacing.TOP_GAP.dp
    val attachmentFallbackLabel = tr("attachment")
    val attachmentDownloadedMessage = tr("downloaded")
    val attachmentDownloadFailedMessage = tr("attachment_download_failed")
    val attachmentOpenFailedMessage = tr("attachment_open_failed")

    suspend fun downloadAttachmentTo(index: Int, treeUri: Uri) {
        val message = latestItem ?: return
        val attachments = MailAttachmentCodec.decode(message.attachmentsJson).ifEmpty {
            if (message.hasAttachments) listOf(MailAttachmentInfo(name = attachmentFallbackLabel)) else emptyList()
        }
        val info = attachments.getOrNull(index) ?: return
        downloadingAttachmentIndex = index
        runCatching {
            val downloaded = container.repository.downloadAttachment(message.id, index)
            attachmentDownloadStore.save(
                treeUri = treeUri,
                messageId = message.id,
                index = index,
                info = downloaded.info,
                identityInfo = info,
                bytes = downloaded.bytes,
            )
        }.onSuccess {
            showBondTransientMessage(context, attachmentDownloadedMessage)
        }.onFailure { failure ->
            if (failure is CancellationException) throw failure
            showBondTransientMessage(context, attachmentDownloadFailedMessage)
        }
        downloadingAttachmentIndex = null
    }

    val attachmentFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        val index = pendingFolderAttachmentIndex
        pendingFolderAttachmentIndex = null
        if (treeUri == null || index == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        scope.launch {
            container.settings.setAttachmentDownloadTreeUri(treeUri.toString())
            downloadAttachmentTo(index, treeUri)
        }
    }
    if (item == null) {
        Scaffold(
            containerColor = MaterialTheme.bondSurfaces.page,
            topBar = {
                BondTopAppBar(
                    title = tr("loading"),
                    navigationIcon = {
                        BondIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("back"))
                        }
                    },
                )
            },
        ) { padding -> Box(Modifier.fillMaxSize().padding(padding)) }
        return
    }

    val owningAccount = remember(accounts, item.accountId) {
        accounts.firstOrNull { account -> account.id == item.accountId }
    }
    val translation = rememberInlineMailTranslation(messageId, item.subject, item.bodyHtml, item.bodyText, item.senderAddress)
    val senderName = item.senderName.ifBlank { item.senderAddress }
    val presentationStore = remember(context) { MailPresentationStore.get(context) }
    val presentationValues by presentationStore.values.collectAsState()
    val savedMode = SenderPresentationRules.resolve(presentationValues, "display", item.senderAddress)
    var displayMode by remember(messageId, savedMode) {
        mutableStateOf(MailDisplayMode.entries.firstOrNull { it.name == savedMode } ?: MailDisplayMode.AUTO)
    }
    var displayModeOpen by remember(messageId) { mutableStateOf(false) }
    var senderIconOpen by remember(messageId) { mutableStateOf(false) }
    val manualSenderIcon = SenderPresentationRules.resolve(presentationValues, "icon", item.senderAddress)
    BondDialogHost(displayModeOpen) { MailDisplayModeDialog(item.senderAddress, displayMode, { displayMode = it }) { displayModeOpen = false } }
    BondDialogHost(senderIconOpen) { SenderIconDialog(item.senderAddress) { senderIconOpen = false } }

    val noSubjectLabel = tr("no_subject")
    val attachmentLabel = tr("attachment")
    val detailAttachments = remember(item.attachmentsJson, item.hasAttachments, attachmentLabel) {
        MailAttachmentCodec.decode(item.attachmentsJson).ifEmpty {
            if (item.hasAttachments) listOf(MailAttachmentInfo(name = attachmentLabel)) else emptyList()
        }
    }
    val detailDateLabel = remember(item.receivedAt) { formatDetailMailTime(item.receivedAt) }
    val savedContact = remember(savedContacts, item.senderAddress) {
        savedContacts.firstOrNull { contact ->
            contact.email.equals(item.senderAddress.trim(), ignoreCase = true)
        }
    }
    val selectedAvatar = manualSenderIcon ?: savedContact?.avatarText
    val customContactAvatar = com.bond.mail.data.settings.AvatarChoice.glyph(selectedAvatar)
    val avatarSvg = remember(senderName, item.senderAddress, customContactAvatar, selectedAvatar) {
        if (customContactAvatar == null) {
            contactLogoSvgMarkup(context, senderName, item.senderAddress, selectedAvatar)
        } else {
            null
        }
    }
    val currentMailHeader = remember(
        item.subject,
        noSubjectLabel,
        senderName,
        item.senderAddress,
        owningAccount?.visibleEmail,
        item.recipients,
        detailDateLabel,
        customContactAvatar,
        avatarSvg,
        detailAttachments,
        settings.dynamicColor,
        settings.monetBrandIcons,
    ) {
        MailWebHeader(
            subject = item.subject.ifBlank { noSubjectLabel },
            senderName = senderName,
            senderAddress = item.senderAddress,
            recipient = owningAccount?.visibleEmail ?: item.recipients,
            dateLabel = detailDateLabel,
            avatarText = customContactAvatar ?: contactAvatarText(senderName, item.senderAddress),
            customAvatarText = customContactAvatar,
            avatarSvg = avatarSvg,
            monetBrandIcons = settings.monetBrandIcons,
            attachments = detailAttachments,
        )
    }
    // Freeze all visible title/sender text from the first destination frame. Room later replaces
    // the lightweight list projection with the full MIME entity; letting those equivalent strings
    // swap renderers during the HTML reveal is enough to produce a one-frame width/weight change.
    // Attachments may still arrive with the body and are kept separately below.
    val stableHeaderBase = remember(
        messageId,
        avatarSvg,
        customContactAvatar,
        settings.dynamicColor,
        settings.monetBrandIcons,
    ) {
        currentMailHeader.copy(attachments = emptyList())
    }
    val tableScrollHint = tr("mail_table_scroll_hint")
    val mailHeader = remember(stableHeaderBase, detailAttachments, translation.displayed, displayMode, tableScrollHint) {
        stableHeaderBase.copy(displayMode = displayMode, attachments = detailAttachments,
            tableScrollHint = tableScrollHint,
            subject = translation.displayed?.subject?.takeIf { it.isNotBlank() } ?: stableHeaderBase.subject)
    }
    val headerLayout = rememberMailHeaderLayout(mailHeader.subject)
    var hasPendingAttachments by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id, detailAttachments, downloadingAttachmentIndex) {
        hasPendingAttachments = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            detailAttachments.withIndex().any { (index, info) ->
                attachmentDownloadStore.downloadedUri(item.id, index, info) == null
            }
        }
    }

    val previewCandidate = remember(item.preview, item.bodyText) {
        item.preview
            .ifBlank { item.bodyText }
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(420)
    }
    var previewText by remember(messageId) { mutableStateOf(previewCandidate) }
    LaunchedEffect(previewCandidate) {
        // Header-only Room rows can briefly contain an empty preview. Never replace the useful
        // list preview with that empty value while Chromium is still preparing the styled body.
        if (previewText.isBlank() && previewCandidate.isNotBlank()) {
            previewText = previewCandidate
        }
    }

    val stableItem: MessageEntity = item
    LaunchedEffect(
        stableItem.id,
        stableItem.bodyLoaded,
        stableItem.bodyParserVersion,
        stableItem.htmlContentHash,
        stableItem.bodyHtml?.hashCode(),
        stableItem.bodyText.hashCode(),
        stableItem.attachmentsJson,
        stableItem.unread,
        stableItem.starred,
        stableItem.remoteImageAllowed,
    ) {
        if (stableItem.hasDisplayBody()) {
            latestOnMessageSnapshot(stableItem)
        }
    }

    // A notification/deep-link can enter detail without the list-tap snapshot. Capture the first
    // Room unread state once, while still honoring the explicit list-tap request. Keeping this value
    // stable also prevents a later manual "mark unread" action from being undone by recomposition.
    val shouldMarkSeenOnOpen = remember(messageId) {
        markSeenOnOpen || stableItem.unread
    }
    var openSeenIntentSubmitted by remember(messageId) { mutableStateOf(false) }
    LaunchedEffect(
        stableItem.id,
        shouldMarkSeenOnOpen,
        bodyRetryToken,
    ) {
        renderFailed = false
        val needsBody = stableItem.needsBodyRefresh()
        bodyLoading = needsBody
        bodyLoadFailed = false
        bodyLoadNoticeVisible = false
        bodyLoadFailure = null
        val submitOpenSeenIntent = shouldMarkSeenOnOpen && !openSeenIntentSubmitted
        if (submitOpenSeenIntent) openSeenIntentSubmitted = true
        runCatching {
            container.repository.prepareMessageForOpen(
                messageId = stableItem.id,
                markSeen = submitOpenSeenIntent,
            )
        }.onSuccess { opened ->
            if (opened != null) {
                immediateOpenResult = opened
                // Save the complete MIME snapshot before this open coroutine can leave composition.
                // Reopening from the list can then use the full body immediately, even if Room's
                // invalidation or the follow-up LaunchedEffect has not run yet.
                if (opened.hasDisplayBody()) latestOnMessageSnapshot(opened)
            } else if (needsBody) {
                bodyLoadFailed = true
                bodyLoadNoticeVisible = true
            }
        }.onFailure { failure ->
            if (failure is CancellationException) throw failure
            bodyLoadFailure = container.repository.failure(failure)
            bodyLoadNoticeVisible = true
            if (needsBody) bodyLoadFailed = true
        }
        bodyLoading = false
    }

    val imagePolicyAllowsLoading = item.remoteImageAllowed || when (settings.remoteImagePolicy) {
        RemoteImagePolicy.ALWAYS -> true
        RemoteImagePolicy.WIFI_ONLY -> isWifiConnected(context)
        RemoteImagePolicy.NEVER -> false
    }
    var loadImages by remember(item.id) { mutableStateOf(imagePolicyAllowsLoading) }
    var hasRemoteImages by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, imagePolicyAllowsLoading) {
        if (imagePolicyAllowsLoading) loadImages = true
    }

    val shareLabel = tr("share")
    if (toolsOpen) com.bond.mail.ui.components.MailToolsDialog(messageId = messageId, initialTab = "tools_reminders") { toolsOpen = false }
    if (aiOpen) com.bond.mail.ui.components.MailAiDialog(
        subject = item.subject, html = item.bodyHtml, plain = item.bodyText,
        bodyReady = !bodyLoading && !bodyLoadFailed,
        onUseReply = { draft ->
            aiOpen = false
            onReply(item.senderAddress, if (item.subject.startsWith("Re:", true)) item.subject else "Re: ${item.subject}", draft)
        }, onDismiss = { aiOpen = false },
    )

    fun share() {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.subject)
            putExtra(
                Intent.EXTRA_TEXT,
                "${item.subject}\n\n${item.senderName} <${item.senderAddress}>\n\n${item.bestForwardText()}",
            )
        }
        context.startActivity(Intent.createChooser(share, shareLabel))
    }

    fun reply() {
        onReply(
            item.senderAddress,
            if (item.subject.startsWith("Re:", true)) item.subject else "Re: ${item.subject}",
            "\n\n---\n${item.bestForwardText()}",
        )
    }

    fun forward() {
        onForward(
            if (item.subject.startsWith("Fwd:", true)) item.subject else "Fwd: ${item.subject}",
            "\n\n--- Forwarded message ---\nFrom: ${item.senderAddress}\nSubject: ${item.subject}\n\n${item.bestForwardText()}",
            com.bond.mail.data.mail.ForwardBody.original(item.bodyHtml, item.senderAddress, item.subject),
        )
    }

    fun openDownloadedAttachment(uri: Uri, info: MailAttachmentInfo) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, info.contentType.substringBefore(';').ifBlank { "application/octet-stream" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, info.name)) }
            .onFailure {
                showBondTransientMessage(context, attachmentOpenFailedMessage)
            }
    }

    fun requestAttachment(index: Int) {
        val info = detailAttachments.getOrNull(index) ?: return
        val downloaded = attachmentDownloadStore.downloadedUri(item.id, index, info)
        if (downloaded != null) {
            openDownloadedAttachment(downloaded, info)
        } else {
            attachmentDownloadPromptIndex = index
        }
    }

    fun openAttachments() {
        when (detailAttachments.size) {
            0 -> Unit
            1 -> requestAttachment(0)
            else -> attachmentListOpen = true
        }
    }

    val bottomChromeOffset = animateChromeOffset(
        visible = chromeVisible,
        hiddenOffset = 124.dp,
        label = "detail-bottom-chrome-slide",
    )
    val translationBottom = com.bond.mail.ui.motion.floatingActionBottomPadding(chromeVisible)

    val sharedDock = LocalAppDock.current
    val latestReply by rememberUpdatedState(::reply)
    val latestForward by rememberUpdatedState(::forward)
    val latestShare by rememberUpdatedState(::share)
    val dockActions = remember(messageId) {
        ReaderDockActions(messageId, { latestReply() }, { latestForward() }, { latestShare() },
            { confirmDelete = true })
    }
    DisposableEffect(sharedDock, dockActions) {
        sharedDock?.reader = dockActions
        onDispose { if (sharedDock?.reader === dockActions) sharedDock.reader = null }
    }
    androidx.compose.runtime.SideEffect { sharedDock?.readerVisible = chromeVisible }

    val glassEnabled = LocalGlassEffects.current
    val readerWidthPx = com.bond.mail.ui.components.LocalMailViewportWidthPx.current
        ?: LocalWindowInfo.current.containerSize.width
    val readerWidthDp = with(LocalDensity.current) { readerWidthPx.toDp() }
    val showTabletPageReset = displayMode != MailDisplayMode.AUTO ||
        abs((activeMailWebView?.mailBodyZoomController()?.factor ?: 1f) - 1f) > .01f
    val tabletConditionalOrder = com.bond.mail.ui.components.rememberTabletConditionalToolOrder(messageId,
        verificationCode != null, translation.displayed != null && !translation.busy, showTabletPageReset)
    // Placement depends on pane capacity, not on which asynchronous action arrives first.
    val inlineTabletTools = tablet && readerWidthDp >= 392.dp
    val inlineTabletConditionalTools = readerWidthDp >= 536.dp
    val chromeBackdropEnabled = com.bond.mail.ui.theme.LocalTopChromeEffects.current
    val glassBackdrop = rememberLayerBackdrop()
    Box(modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.bondSurfaces.page,
        ) {}

        // Keep Chromium and the native title/sender raster in one translated container. Applying
        // the pull offset independently to AndroidView and Compose can land on different platform
        // frames, briefly leaving the sender metadata over the first rows of the message body.
        // One parent transform makes the complete mail sheet move atomically.
        Box(
            modifier = Modifier.fillMaxSize()
                .then(if (chromeBackdropEnabled) Modifier.layerBackdrop(glassBackdrop).background(MaterialTheme.bondSurfaces.page) else Modifier),
        ) {
        val hasDisplayBody = item.hasDisplayBody()
        when {
            bodyLoading && !hasDisplayBody -> {
                // Keep the subject/sender shell visible from the very first destination frame.
                // This is intentionally not delayed: an empty page is perceived as a flash even
                // when it only lasts a few frames.
                MailDocumentPlaceholder(
                    showProgress = true,
                    header = mailHeader,
                    headerLayout = headerLayout,
                    previewText = "",
                    topContentInset = messageContentTopInset,
                    headerContentVisible = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            bodyLoadFailed && !hasDisplayBody -> {
                // Keep the cached header and preview after a failed load. Feedback lives at the
                // top of the reader, away from the translation stack and bottom action dock.
                MailDocumentPlaceholder(
                    showProgress = false,
                    header = mailHeader,
                    headerLayout = headerLayout,
                    previewText = previewText,
                    topContentInset = messageContentTopInset,
                    headerContentVisible = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                val html = translation.displayed?.html ?: item.bodyHtml
                    ?.takeIf(String::isNotBlank)
                    ?: plainTextHtml(item.bodyText)
                MailHtmlView(
                    cacheKey = "${item.id}:${item.htmlContentHash ?: MimeParser.hash(item.bodyText)}:${item.bodyParserVersion}:mode=$displayMode:icon=${mailHeader.avatarSvg.hashCode()}:retry=$renderRetryToken:translation=${translation.displayed?.html?.hashCode()}",
                    html = html,
                    // Scroll clearance belongs to the HTML tail, never to the viewport: the
                    // floating dock samples the document beneath it and the final line stays reachable.
                    header = mailHeader.copy(bottomScrollInsetCssPx = if (tablet)
                        (tabletFooterInset.value + 12f).roundToInt().coerceAtLeast(96) else 24),
                    headerLayout = headerLayout,
                    loadImages = loadImages,
                    // This inset scrolls with the document, leaving the full viewport available
                    // after the bar hides and content beneath the returning Glass controls.
                    topContentInset = messageContentTopInset,
                    onTopPullDelta = updateTopPull,
                    onTopPullRelease = releaseTopPull,
                    onWebViewChanged = { webView ->
                        activeMailWebView = webView
                        if (webView == null) mailContentScrollY.intValue = 0
                    },
                    onRemoteImagesChanged = { hasRemoteImages = it },
                    onExternalLink = { externalUrl = it },
                    onAttachmentClick = ::requestAttachment,
                    onChromeVisibilityChanged = { visible -> if (!tablet) chromeVisible = visible },
                    onTopChromeVisibilityChanged = { visible -> if (!tablet) topChromeVisible = visible },
                    onContentScrollChanged = { scrollY ->
                        mailContentScrollY.intValue = scrollY.coerceAtLeast(0)
                    },
                    onRenderStarted = { renderFailed = false },
                    onDocumentReady = reportFirstContentReady,
                    onRenderFailure = {
                        renderFailed = true
                        reportFirstContentReady()
                    },
                    onRendererGone = {
                        if (rendererRecoveryCount < 1) {
                            rendererRecoveryCount += 1
                            renderFailed = false
                            renderRetryToken += 1
                        } else {
                            renderFailed = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                        ),
                )
                // Keep one native header renderer alive before, during, and after Chromium's
                // first commit. ColorOS maps Compose SemiBold and CSS weight 600 to visibly
                // different font faces; covering the HTML header with this stable layer prevents
                // sender text from changing weight at the placeholder/WebView handoff.
                MailStableHeaderOverlay(
                    header = mailHeader,
                    headerLayout = headerLayout,
                    topContentInset = messageContentTopInset,
                    contentScrollYpx = mailContentScrollY,
                    topPullOffsetPx = 0f,
                    onTopPullDelta = updateTopPull,
                    onTopPullRelease = releaseTopPull,
                    webView = activeMailWebView,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                        ),
                )
                if (renderFailed) {
                    MailContentFailure(
                        topContentInset = messageContentTopInset,
                        onRetry = {
                            renderFailed = false
                            renderRetryToken += 1
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        }

        BondDialogHost(attachmentListOpen) {
            BondAlertDialog(
                onDismissRequest = { attachmentListOpen = false },
                title = { Text(tr("attachments")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        detailAttachments.forEachIndexed { index, attachment ->
                            val downloaded = attachmentDownloadStore.downloadedUri(item.id, index, attachment) != null
                            Surface(
                                onClick = {
                                    attachmentListOpen = false
                                    requestAttachment(index)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.64f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null)
                                    Column(Modifier.weight(1f)) {
                                        Text(attachment.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        val size = MailAttachmentCodec.formatSize(attachment.sizeBytes)
                                        if (size.isNotBlank()) {
                                            Text(
                                                size,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (downloaded) {
                                        Text(
                                            tr("downloaded"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    BondTextAction(text = tr("cancel"), onClick = { attachmentListOpen = false })
                },
            )
        }

        BondDialogHost(attachmentDownloadPromptIndex) { index ->
            val attachment = detailAttachments.getOrNull(index)
            if (attachment != null) {
                val downloading = downloadingAttachmentIndex == index
                BondAlertDialog(
                    onDismissRequest = {
                        if (!downloading) attachmentDownloadPromptIndex = null
                    },
                    title = { Text(tr("download_attachment_title")) },
                    text = { Text(tr("download_attachment_body", attachment.name)) },
                    confirmButton = {
                        BondTextAction(
                            text = if (downloading) tr("downloading") else tr("download"),
                            enabled = !downloading,
                            primary = true,
                            onClick = {
                                val treeUri = settings.attachmentDownloadTreeUri
                                    .takeIf(String::isNotBlank)
                                    ?.let(Uri::parse)
                                if (treeUri == null) {
                                    attachmentDownloadPromptIndex = null
                                    pendingFolderAttachmentIndex = index
                                    attachmentFolderPicker.launch(null)
                                } else {
                                    scope.launch {
                                        downloadAttachmentTo(index, treeUri)
                                        attachmentDownloadPromptIndex = null
                                    }
                                }
                            },
                        )
                    },
                    dismissButton = {
                        BondTextAction(
                            text = tr("cancel"),
                            enabled = !downloading,
                            onClick = { attachmentDownloadPromptIndex = null },
                        )
                    },
                )
            }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            LocalGlassBackdrop provides glassBackdrop.takeIf { glassEnabled },
        ) {
            BondTopChrome(
                visible = topChromeVisible,
                immersiveOnTablet = true,
                backdrop = glassBackdrop.takeIf { chromeBackdropEnabled },
                modifier = Modifier.align(Alignment.TopCenter)
                    .onSizeChanged { measuredTopBarHeight = it.height },
            ) {
                Column {
                val tabletReaderTools: @Composable (Boolean, Boolean, Boolean) -> Unit = { inline, common, conditional ->
                TabletReaderTools(
                    inline = inline, showCommon = common, showConditional = conditional,
                    conditionalOrder = tabletConditionalOrder,
                    translation = translation, enabled = !bodyLoading && !bodyLoadFailed,
                    onTranslationOptions = { translationOptionsOpen = true },
                    verificationAction = if (verificationCode != null) ({ VerificationCodeAction(item, container, inlineTool = true) }) else null,
                    resetAction = if (showTabletPageReset)
                        ({ TabletMailToolButton(Icons.Default.RestartAlt, tr("tablet_reset_page"), iconOnly = true, onClick = {
                            displayMode = MailDisplayMode.AUTO; activeMailWebView?.resetMailZoom()
                        }) }) else null,
                    readingEntries = listOfNotNull(
                        if (hasRemoteImages && !loadImages) BondMenuEntry(tr("load_images_once"), {
                            loadImages = true
                            scope.launch { container.repository.allowRemoteImages(item.id) }
                        }, icon = Icons.Default.Image) else null,
                        if (hasPendingAttachments && !bodyLoading && downloadingAttachmentIndex == null) BondMenuEntry(tr("download_attachments"), ::openAttachments, icon = Icons.Default.AttachFile) else null,
                        BondMenuEntry(tr("mail_display_title"), { displayModeOpen = true }, icon = Icons.Outlined.Tune),
                        BondMenuEntry(tr("mail_zoom_in"), { activeMailWebView?.zoomMailBodyBy(1.25f) }, icon = Icons.Default.ZoomIn),
                        BondMenuEntry(tr("mail_zoom_out"), { activeMailWebView?.zoomMailBodyBy(.8f) }, icon = Icons.Default.ZoomOut),
                        BondMenuEntry(tr("tablet_reset_page"), { displayMode = MailDisplayMode.AUTO; activeMailWebView?.resetMailZoom() }, icon = Icons.Default.RestartAlt),
                    ),
                )
                }
                BondTopAppBar(
                    title = owningAccount?.displayName
                        ?.trim()
                        ?.take(ACCOUNT_DISPLAY_NAME_MAX_LENGTH)
                        .orEmpty(),
                    containerColor = Color.Transparent,
                    navigationIcon = {
                        BondIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("back"))
                        }
                    },
                    actions = {
                        if (!tablet) InlineTranslationSelectors(translation)
                        if (inlineTabletTools) tabletReaderTools(true, true, inlineTabletConditionalTools)
                        BondIconButton(onClick = { scope.launch { container.repository.toggleStarred(item) } }) {
                            Icon(
                                if (item.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                            )
                        }
                        BondPopupMenu(
                            expanded = moreOpen,
                            onDismissRequest = { moreOpen = false },
                            entries = listOfNotNull(
                                if (bodyLoadFailed) BondMenuEntry(
                                    text = tr("retry"), icon = Icons.Default.RestartAlt,
                                    onClick = { moreOpen = false; bodyRetryToken += 1 },
                                ) else null,
                                if (!tablet) BondMenuEntry(text = tr("mail_display_title"), icon = Icons.Outlined.Tune, onClick = { moreOpen = false; displayModeOpen = true }) else null,
                                if (!tablet) BondMenuEntry(text = tr("mail_zoom_in"), icon = Icons.Default.ZoomIn, onClick = { moreOpen = false; activeMailWebView?.zoomMailBodyBy(1.25f) }) else null,
                                if (!tablet) BondMenuEntry(text = tr("mail_zoom_out"), icon = Icons.Default.ZoomOut, onClick = { moreOpen = false; activeMailWebView?.zoomMailBodyBy(0.8f) }) else null,
                                if (!tablet) BondMenuEntry(text = tr("mail_zoom_reset"), icon = Icons.Default.RestartAlt, onClick = { moreOpen = false; activeMailWebView?.resetMailZoom() }) else null,
                                BondMenuEntry(text = tr("sender_icon_title"), icon = Icons.Outlined.Category, onClick = { moreOpen = false; senderIconOpen = true }),
                                BondMenuEntry(text = tr("mail_tools_short"), icon = Icons.Default.Inbox, onClick = { moreOpen = false; toolsOpen = true }),
                                BondMenuEntry(text = tr("ai_title"), icon = Icons.Default.Inbox, onClick = { moreOpen = false; aiOpen = true }),
                                BondMenuEntry(
                                    text = if (item.unread) tr("mark_read") else tr("mark_unread"),
                                    icon = if (item.unread) Icons.Default.MarkEmailRead else Icons.Default.MarkEmailUnread,
                                    onClick = {
                                        moreOpen = false
                                        scope.launch { container.repository.toggleUnread(item) }
                                    },
                                ),
                                BondMenuEntry(
                                    text = tr("forward"),
                                    icon = Icons.AutoMirrored.Filled.Forward,
                                    onClick = { moreOpen = false; forward() },
                                ),
                                BondMenuEntry(
                                    text = tr("share"),
                                    icon = Icons.Default.Share,
                                    onClick = { moreOpen = false; share() },
                                ),
                                BondMenuEntry(
                                    text = tr(if (item.folderType == "SPAM") "move_to_inbox" else "spam"),
                                    icon = if (item.folderType == "SPAM") Icons.Default.Inbox else Icons.Default.Report,
                                    onClick = {
                                        moreOpen = false
                                        if (item.folderType == "SPAM") {
                                            onRestoreSenderFromSpam(item)
                                        } else {
                                            onMoveSenderToSpam(item)
                                        }
                                        onBack()
                                    },
                                ),
                                BondMenuEntry(
                                    text = tr("delete"),
                                    icon = Icons.Default.Delete,
                                    destructive = true,
                                    onClick = { moreOpen = false; confirmDelete = true },
                                ),
                            ),
                        ) {
                            BondIconButton(onClick = { moreOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = null)
                            }
                        }
                    },
                )
                if (tablet && !inlineTabletTools) tabletReaderTools(false, true, true)
                if (inlineTabletTools && !inlineTabletConditionalTools) tabletReaderTools(false, false, true)
                if (inlineTabletTools && translation.busy) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
                }
            }
            if (tablet && translationOptionsOpen) BondAlertDialog(
                onDismissRequest = { translationOptionsOpen = false },
                title = { Text(tr("tablet_translation_options")) },
                text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { InlineTranslationSelectors(translation, labeled = true) } },
                confirmButton = { BondTextAction(tr("close"), { translationOptionsOpen = false }) },
            )

            // One stack follows the bottom dock together. Content-dependent actions cannot
            // collide with translation status, the copy action, or the remote-image control.
            if (!tablet) Column(
                Modifier.align(Alignment.BottomCenter).widthIn(max = BottomDockDefaults.MaxWidth).navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = translationBottom),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MessageTranslationActions(translation, enabled = !bodyLoading && !bodyLoadFailed,
                    attachmentAction = if (hasPendingAttachments) {
                        { MessageFloatingIconAction(Icons.Default.AttachFile, tr("download_attachments"),
                            enabled = !bodyLoading && downloadingAttachmentIndex == null,
                            onClick = ::openAttachments) }
                    } else null,
                    verificationAction = if (verificationCode != null) {
                        { VerificationCodeAction(item, container) }
                    } else null,
                    zoomResetAction = if (abs((activeMailWebView?.mailBodyZoomController()?.factor ?: 1f) - 1f) > .01f) {
                        { MessageFloatingIconAction(Icons.Default.RestartAlt, tr("mail_zoom_reset"),
                            onClick = { activeMailWebView?.resetMailZoom() }) }
                    } else null,
                    extraAction = if (hasRemoteImages && !loadImages) {
                        { RemoteImageFloatingButton(onClick = {
                            loadImages = true
                            scope.launch { container.repository.allowRemoteImages(item.id) }
                        }) }
                    } else null)
            }
            // Standalone previews/tests can render the same component. The application instead
            // keeps its one dock above NavHost and only updates the registered actions above.
            if (tablet) TabletReaderActionBar(
                ::reply, ::forward, ::share, { confirmDelete = true },
                Modifier.align(Alignment.BottomCenter).onSizeChanged { tabletFooterHeight = it.height },
            )
            if (!tablet && sharedDock == null) MessageActionDock(
                onReply = ::reply,
                onForward = ::forward,
                onShare = ::share,
                onDelete = { confirmDelete = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .bottomDockOffset(bottomChromeOffset),
            )
        }
        MailTransientErrorNotice(
            message = if (bodyLoadNoticeVisible) bodyLoadFailure?.let { tr(it.key, *it.args.toTypedArray()) }
                ?: tr("error_connection_failed") else null,
            onDismiss = { bodyLoadNoticeVisible = false },
            onRetry = { bodyRetryToken += 1 },
            modifier = Modifier.align(Alignment.TopCenter)
                .padding(top = statusBarInset + 10.dp, start = 16.dp, end = 16.dp),
            backdrop = glassBackdrop.takeIf { glassEnabled },
        )
    }

    BondDialogHost(confirmDelete) {
        BondAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tr("confirm_delete_message_title")) },
            text = { Text(tr("confirm_delete_message_body")) },
            confirmButton = {
                BondTextAction(
                    text = tr("delete"),
                    destructive = true,
                    onClick = {
                        confirmDelete = false
                        onDelete(item)
                    },
                )
            },
            dismissButton = {
                BondTextAction(text = tr("cancel"), onClick = { confirmDelete = false })
            },
        )
    }

    BondDialogHost(externalUrl) { url ->
        BondAlertDialog(
            onDismissRequest = { externalUrl = null },
            title = { Text(tr("open_external_link")) },
            text = { Text("${tr("external_link_desc")}\n\n$url") },
            confirmButton = {
                BondTextAction(
                    text = tr("open"),
                    primary = true,
                    onClick = {
                        externalUrl = null
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                )
            },
            dismissButton = {
                BondTextAction(text = tr("cancel"), onClick = { externalUrl = null })
            },
        )
    }
}

@Composable
private fun RemoteImageFloatingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingCircleAction(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        containerColor = MaterialTheme.bondSurfaces.popup.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Icon(Icons.Default.Image, contentDescription = tr("load_images_once"), modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun MessageTranslationActions(translation: InlineMailTranslationState, enabled: Boolean, modifier: Modifier = Modifier,
    extraAction: (@Composable () -> Unit)? = null,
    verificationAction: (@Composable () -> Unit)? = null,
    zoomResetAction: (@Composable () -> Unit)? = null,
    attachmentAction: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (translation.busy) Box(modifier =
            if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) Modifier.glassSurface(shape = RoundedCornerShape(20.dp), prominent = true)
            else Modifier.background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp))) {
            Text(tr("translation_working") + " ${translation.progress.first}/${translation.progress.second}", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface)
        }
        // Keep optional image loading and zoom reset together above the main actions.
        if (zoomResetAction != null || extraAction != null) Row(
            Modifier.fillMaxWidth().padding(end = (com.bond.mail.ui.theme.bottomDockHeight() - 48.dp) / 2),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            extraAction?.invoke()
            zoomResetAction?.invoke()
        }
        // Only visible actions occupy space; translate stays anchored above the delete button.
        Row(
            Modifier.fillMaxWidth().padding(end = (com.bond.mail.ui.theme.bottomDockHeight() - 48.dp) / 2),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            attachmentAction?.invoke()
            if (translation.displayed != null) MessageFloatingIconAction(
                icon = Icons.Outlined.Restore, label = tr("translation_original"),
                onClick = { translation.showOriginal = true },
            )
            verificationAction?.invoke()
            MessageFloatingIconAction(
                icon = if (translation.busy) Icons.Outlined.Close else Icons.Outlined.Translate,
                label = tr(if (translation.busy) "cancel" else "translate_body"),
                enabled = enabled, onClick = translation::translateOrCancel,
            )
        }
    }
}

@Composable
internal fun MessageFloatingIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FloatingCircleAction(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp),
        containerColor = MaterialTheme.bondSurfaces.popup.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(26.dp))
    }
}

@Composable
internal fun MessageActionDock(
    onReply: () -> Unit,
    onForward: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppBottomDock(
        selectedTab = 0,
        onSelectTab = {},
        onCompose = {},
        readerMode = true,
        readerActions = ReaderDockActions("standalone", onReply, onForward, onShare, onDelete),
        modifier = modifier,
    )
}

@Composable
internal fun MailHtmlView(
    cacheKey: String,
    html: String,
    header: MailWebHeader,
    headerLayout: MailHeaderLayout,
    loadImages: Boolean,
    topContentInset: Dp,
    onTopPullDelta: (Float) -> Float,
    onTopPullRelease: () -> Unit,
    onWebViewChanged: (WebView?) -> Unit,
    onRemoteImagesChanged: (Boolean) -> Unit,
    onExternalLink: (String) -> Unit,
    onAttachmentClick: (Int) -> Unit,
    onChromeVisibilityChanged: (Boolean) -> Unit,
    onContentScrollChanged: (Int) -> Unit,
    onRenderStarted: () -> Unit,
    onDocumentReady: () -> Unit,
    onRenderFailure: () -> Unit,
    onRendererGone: () -> Unit,
    onTopChromeVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Cache Chromium into its own hardware texture before Backdrop or the reader-only back
    // snapshot replays it. Both paths must sample a texture, never a raw WebView functor.
    // Replaying a raw WebView functor into several Vulkan effect targets crashes
    // on the reported Xiaomi/Android 16 stack in WebViewFunctor::drawVk.
    val webViewLayerType = View.LAYER_TYPE_HARDWARE
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fontScale = density.fontScale.coerceIn(0.75f, 2.50f)
    val windowWidthPx = com.bond.mail.ui.components.LocalMailViewportWidthPx.current
        ?: LocalWindowInfo.current.containerSize.width
    val viewportWidthCssPx = (windowWidthPx / density.density).roundToInt().coerceAtLeast(240)
    // WebView scroll callbacks report physical pixels, while the HTML spacer is expressed in
    // density-independent CSS pixels. Convert the chrome thresholds to device pixels so the app
    // bar does not leave an unconsumed blank strip on high-density phones.
    val chromeHideThresholdPx = with(density) { 72.dp.roundToPx() }
    val chromeRevealThresholdPx = with(density) { 56.dp.roundToPx() }
    val chromeScrollPolicy = remember(cacheKey, chromeHideThresholdPx, chromeRevealThresholdPx) {
        com.bond.mail.ui.motion.ChromeScrollPolicy(chromeHideThresholdPx.toFloat(), chromeRevealThresholdPx.toFloat(),
            keepVisibleForShortPages = false)
    }
    val topContentInsetCssPx = topContentInset.value.roundToInt()
    val subjectBlockHeightCssPx = headerLayout.subjectBlockHeight.value.roundToInt().coerceAtLeast(1)
    val subjectFontSizeSp = headerLayout.subjectFontSize.value
    val subjectLineHeightSp = headerLayout.subjectLineHeight.value
    val senderBlockHeightCssPx = headerLayout.senderBlockHeight.value.roundToInt().coerceAtLeast(1)
    val senderDomain = remember(header.senderAddress) {
        header.senderAddress.substringAfterLast('@', "").lowercase()
    }
    val foreground = MaterialTheme.colorScheme.onSurface.toArgb()
    val backgroundColor = MaterialTheme.bondSurfaces.page
    val background = backgroundColor.toArgb()
    val link = MaterialTheme.colorScheme.primary.toArgb()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val headerSurface = MaterialTheme.bondSurfaces.content.toArgb()
    val avatarPalette = brandAvatarPalette(
        senderName = header.senderName,
        senderAddress = header.senderAddress,
        monet = header.monetBrandIcons,
    )
    val avatarBackground = avatarPalette.background.toArgb()
    val avatarForeground = avatarPalette.foreground.toArgb()
    val darkMode = backgroundColor.luminance() < 0.5f
    val foregroundCss = remember(foreground) { foreground.toCssColor() }
    val backgroundCss = remember(background) { background.toCssColor() }
    val linkCss = remember(link) { link.toCssColor() }
    val mutedCss = remember(muted) { muted.toCssColor() }
    val headerSurfaceCss = remember(headerSurface) { headerSurface.toCssColor() }
    val avatarBackgroundCss = remember(avatarBackground) { avatarBackground.toCssColor() }
    val avatarForegroundCss = remember(avatarForeground) { avatarForeground.toCssColor() }
    val requestedContentKey = remember(
        cacheKey,
        senderDomain,
        header.attachments,
        header.bottomScrollInsetCssPx,
        foregroundCss,
        backgroundCss,
        linkCss,
        mutedCss,
        headerSurfaceCss,
        avatarBackgroundCss,
        avatarForegroundCss,
        darkMode,
        topContentInsetCssPx,
        subjectBlockHeightCssPx,
        subjectFontSizeSp,
        subjectLineHeightSp,
        senderBlockHeightCssPx,
        viewportWidthCssPx,
        fontScale,
    ) {
        buildString {
            append(cacheKey)
            append("|domain=").append(senderDomain)
            append("|sender=").append(header.senderName.hashCode())
            append("|avatar=").append(header.avatarSvg.hashCode())
            append("|attachments=").append(header.attachments.hashCode())
            append("|bottom=").append(header.bottomScrollInsetCssPx)
            append("|fg=").append(foregroundCss)
            append("|bg=").append(backgroundCss)
            append("|link=").append(linkCss)
            append("|muted=").append(mutedCss)
            append("|surface=").append(headerSurfaceCss)
            append("|avatarBg=").append(avatarBackgroundCss)
            append("|avatarFg=").append(avatarForegroundCss)
            append("|dark=").append(darkMode)
            append("|top=").append(topContentInsetCssPx)
            append("|subjectHeight=").append(subjectBlockHeightCssPx)
            append("|subjectFont=").append(subjectFontSizeSp)
            append("|subjectLineHeight=").append(subjectLineHeightSp)
            append("|senderHeight=").append(senderBlockHeightCssPx)
            append("|viewport=").append(viewportWidthCssPx)
            append("|fontScale=").append(fontScale)
        }
    }
    val initialPreparedDocument = remember(
        cacheKey,
        senderDomain,
        header.attachments,
        header.bottomScrollInsetCssPx,
        foregroundCss,
        backgroundCss,
        linkCss,
        mutedCss,
        headerSurfaceCss,
        avatarBackgroundCss,
        avatarForegroundCss,
        darkMode,
        topContentInsetCssPx,
        subjectBlockHeightCssPx,
        subjectFontSizeSp,
        subjectLineHeightSp,
        senderBlockHeightCssPx,
        viewportWidthCssPx,
        fontScale,
    ) {
        MailWebViewCache.peekPreparedDocument(
            key = cacheKey,
            header = header,
            foregroundCss = foregroundCss,
            backgroundCss = backgroundCss,
            linkCss = linkCss,
            mutedCss = mutedCss,
            headerSurfaceCss = headerSurfaceCss,
            avatarBackgroundCss = avatarBackgroundCss,
            avatarForegroundCss = avatarForegroundCss,
            darkMode = darkMode,
            topContentInsetCssPx = topContentInsetCssPx,
            subjectBlockHeightCssPx = subjectBlockHeightCssPx,
            subjectFontSizeSp = subjectFontSizeSp,
            subjectLineHeightSp = subjectLineHeightSp,
            senderBlockHeightCssPx = senderBlockHeightCssPx,
            viewportWidthCssPx = viewportWidthCssPx,
            fontScale = fontScale,
        )
    }
    var prepared by remember(
        cacheKey,
        senderDomain,
        header.attachments,
        header.bottomScrollInsetCssPx,
        foregroundCss,
        backgroundCss,
        linkCss,
        mutedCss,
        headerSurfaceCss,
        avatarBackgroundCss,
        avatarForegroundCss,
        darkMode,
        topContentInsetCssPx,
        subjectBlockHeightCssPx,
        subjectFontSizeSp,
        subjectLineHeightSp,
        senderBlockHeightCssPx,
        viewportWidthCssPx,
        fontScale,
        initialPreparedDocument,
    ) {
        mutableStateOf(initialPreparedDocument)
    }
    val holder = remember { WebContentHolder() }
    val retainedContentAvailable = remember(requestedContentKey) {
        MailWebViewPool.canReuseRetainedContent(requestedContentKey)
    }
    // The exact detached WebView already contains a visually committed page. Keep it visible while
    // AndroidView reattaches the same instance; otherwise every revisit shows the preview for one frame.
    // WebViewClient lives as long as this holder. Keep its state objects stable too:
    // replacing them on a content-key change leaves callbacks writing detached state,
    // so a fully committed document remains covered by the new loading placeholder.
    var pageVisible by remember {
        mutableStateOf(retainedContentAvailable)
    }
    // Paint the local HTML before allowing remote image decoding. Large Samsung newsletters can
    // otherwise decode and upload several hero images on the same frames as detail navigation.
    // Enabling WebSettings after the main document commits starts those resources without reloading.
    var mainDocumentCommitted by remember {
        mutableStateOf(retainedContentAvailable)
    }
    var placeholderVisible by remember {
        mutableStateOf(!retainedContentAvailable)
    }
    val latestOnWebViewChanged by rememberUpdatedState(onWebViewChanged)
    val latestOnExternalLink by rememberUpdatedState(onExternalLink)
    val latestOnAttachmentClick by rememberUpdatedState(onAttachmentClick)
    val latestOnRemoteImagesChanged by rememberUpdatedState(onRemoteImagesChanged)
    val latestOnChromeVisibilityChanged by rememberUpdatedState(onChromeVisibilityChanged)
    val latestOnTopChromeVisibilityChanged by rememberUpdatedState(onTopChromeVisibilityChanged)
    val latestOnContentScrollChanged by rememberUpdatedState(onContentScrollChanged)
    val latestOnRenderStarted by rememberUpdatedState(onRenderStarted)
    val latestOnDocumentReady by rememberUpdatedState(onDocumentReady)
    val latestOnRenderFailure by rememberUpdatedState(onRenderFailure)
    val latestOnRendererGone by rememberUpdatedState(onRendererGone)
    val latestOnTopPullDelta by rememberUpdatedState(onTopPullDelta)
    val latestOnTopPullRelease by rememberUpdatedState(onTopPullRelease)

    LaunchedEffect(
        cacheKey,
        senderDomain,
        header.attachments,
        header.bottomScrollInsetCssPx,
        foregroundCss,
        backgroundCss,
        linkCss,
        mutedCss,
        headerSurfaceCss,
        avatarBackgroundCss,
        avatarForegroundCss,
        darkMode,
        topContentInsetCssPx,
        subjectBlockHeightCssPx,
        subjectFontSizeSp,
        subjectLineHeightSp,
        senderBlockHeightCssPx,
        viewportWidthCssPx,
        fontScale,
    ) {
        // A synchronous LRU hit is already installed by remember(). Do not clear it and re-enter a
        // loading document: doing so made every revisit flash even though no parsing was required.
        if (prepared != null) return@LaunchedEffect

        pageVisible = false
        latestOnRenderStarted()
        prepared = runCatching {
            MailWebViewCache.preparedDocument(
                key = cacheKey,
                html = html,
                header = header,
                foregroundCss = foregroundCss,
                backgroundCss = backgroundCss,
                linkCss = linkCss,
                mutedCss = mutedCss,
                headerSurfaceCss = headerSurfaceCss,
                avatarBackgroundCss = avatarBackgroundCss,
                avatarForegroundCss = avatarForegroundCss,
                darkMode = darkMode,
                topContentInsetCssPx = topContentInsetCssPx,
                subjectBlockHeightCssPx = subjectBlockHeightCssPx,
                subjectFontSizeSp = subjectFontSizeSp,
                subjectLineHeightSp = subjectLineHeightSp,
                senderBlockHeightCssPx = senderBlockHeightCssPx,
                viewportWidthCssPx = viewportWidthCssPx,
                fontScale = fontScale,
            )
        }.onFailure { error ->
            // Leaving/restarting this composition cancels preparation normally. Reporting that
            // cancellation as a render error poisons the retained detail state on app return.
            if (error is CancellationException) throw error
            MailLog.e(MailLog.WEB, "document prepare failed cause=${MailLog.causeSummary(error)}", error)
            latestOnRenderFailure()
        }.getOrNull()
    }

    LaunchedEffect(prepared?.hasRemoteImages) {
        latestOnRemoteImagesChanged(prepared?.hasRemoteImages == true)
    }

    LaunchedEffect(pageVisible) {
        placeholderVisible = !pageVisible
    }

    Box(modifier = modifier) {
        val document = prepared
        val revealMotionEnabled = bondMotionEnabled()
        val placeholderAlpha by animateFloatAsState(
            targetValue = if (placeholderVisible) 1f else 0f,
            // Fade the page-colored mask only after Chromium's visual-state fence. Never animate
            // WebView alpha or document height: short and long messages share the same handoff.
            animationSpec = if (placeholderVisible || !revealMotionEnabled) snap()
                else tween(240, easing = BondMotionEasing.Standard),
            label = "mail-framework-fade",
        )
        if (document != null) {
            key(cacheKey) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    // These fields describe a specific WebView, not just the Compose holder.
                    // Window/configuration changes can remove and recreate AndroidView while
                    // this holder survives. A new blank instance must never inherit a loaded key.
                    holder.contentKey = null
                    holder.messageKey = null
                    holder.hasCommittedContent = false
                    holder.rendererGone = false
                    MailWebViewPool.acquire(context, requestedContentKey).apply {
                        animate().cancel()
                        val retainedPage = MailWebViewPool.retainedContentKey(this) == requestedContentKey
                        // Keep the native surface drawable from attachment. The opaque Compose
                        // placeholder masks it; toggling native alpha during parent translation
                        // can expose an untransformed blank surface on some vendor WebViews.
                        alpha = 1f
                        translationY = 0f
                        setBackgroundColor(background)
                        isVerticalScrollBarEnabled = true
                        scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
                        isHorizontalScrollBarEnabled = false
                        isScrollbarFadingEnabled = true
                        overScrollMode = View.OVER_SCROLL_NEVER
                        isNestedScrollingEnabled = false
                        setLayerType(webViewLayerType, null)
                        // The reader is translated off-screen until ready. Chromium otherwise
                        // defers rasterizing its tiles until navigation has already started.
                        settings.offscreenPreRaster = true
                        settings.javaScriptEnabled = false
                        settings.domStorageEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.loadsImagesAutomatically = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.setSupportZoom(false)
                        settings.builtInZoomControls = false
                        settings.displayZoomControls = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
                        settings.textZoom = document.textZoomPercent
                        settings.defaultTextEncodingName = "utf-8"
                        settings.mediaPlaybackRequiresUserGesture = true
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                            // Preserve the sender's complete light palette. Algorithmic darkening
                            // changed Google backgrounds without changing its #202124 text, leaving
                            // black text on a dark panel.
                            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, false)
                        }
                        // Keep one complete touch sequence inside Chromium. At the document top,
                        // replace WebView's private stretch effect with a shared pull distance so the
                        // HTML and the native subject/sender layer move as one physical sheet. rawY is
                        // used because the view itself is translated during the gesture.
                        setOnTouchListener { view, event ->
                            if (event.actionMasked == MotionEvent.ACTION_DOWN) holder.multiTouch = false
                            if (event.pointerCount > 1 && !holder.multiTouch) {
                                holder.multiTouch = true
                                // End Chromium's single-finger scroll/link gesture before the
                                // body-only detector takes ownership of both fingers.
                                MotionEvent.obtain(event).let { cancel ->
                                    cancel.action = MotionEvent.ACTION_CANCEL
                                    view.onTouchEvent(cancel)
                                    cancel.recycle()
                                }
                            }
                            (view as? WebView)?.mailBodyZoomController()?.onTouch(event)
                            // Keep the remaining finger after pointer-up out of pull/stretch too.
                            if (holder.multiTouch) {
                                holder.touchLastY = event.rawY
                                chromeScrollPolicy.reset()
                                if (holder.topPullActive) {
                                    holder.topPullActive = false
                                    latestOnTopPullRelease()
                                }
                                view.parent?.requestDisallowInterceptTouchEvent(
                                    event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL)
                                return@setOnTouchListener true
                            }
                            if (event.actionMasked == MotionEvent.ACTION_MOVE &&
                                abs(event.rawX - holder.touchStartX) > 8f * density.density &&
                                abs(event.rawX - holder.touchStartX) > abs(event.rawY - holder.touchStartY)) {
                                holder.touchLastY = event.rawY
                                if (holder.topPullActive) {
                                    holder.topPullActive = false
                                    latestOnTopPullRelease()
                                }
                                return@setOnTouchListener false
                            }
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    view.parent?.requestDisallowInterceptTouchEvent(true)
                                    holder.touchLastY = event.rawY
                                    holder.touchStartX = event.rawX
                                    holder.touchStartY = event.rawY
                                    holder.touchTravel = 0f
                                    chromeScrollPolicy.reset()
                                }

                                MotionEvent.ACTION_MOVE -> {
                                    val fingerDelta = event.rawY - holder.touchLastY
                                    holder.touchLastY = event.rawY
                                    holder.touchTravel += abs(fingerDelta)
                                    val webView = view as? WebView
                                    val shouldDriveTopPull =
                                        abs((webView?.mailBodyZoomController()?.factor ?: 1f) - 1f) < .01f &&
                                            (((webView?.scrollY ?: 0) <= 0 && fingerDelta > 0f) || holder.topPullActive)
                                    if (shouldDriveTopPull) {
                                        val pull = latestOnTopPullDelta(fingerDelta)
                                        holder.topPullActive = pull > 0.5f
                                        chromeScrollPolicy.reset()
                                        latestOnTopChromeVisibilityChanged(true)
                                        if (!holder.requestedChromeVisible) {
                                            holder.requestedChromeVisible = true
                                            latestOnChromeVisibilityChanged(true)
                                        }
                                    }

                                    // A short mail (or a reader already at its bottom) cannot
                                    // consume an upward swipe. Still let that deliberate reading
                                    // gesture dismiss the floating actions covering its footer.
                                    if (!shouldDriveTopPull && webView != null && fingerDelta < 0f &&
                                        !webView.canScrollVertically(1) &&
                                        abs(event.rawY - holder.touchStartY) > abs(event.rawX - holder.touchStartX)) {
                                        val next = chromeScrollPolicy.scroll(-fingerDelta, holder.requestedChromeVisible)
                                        if (next != holder.requestedChromeVisible) {
                                            holder.requestedChromeVisible = next
                                            latestOnChromeVisibilityChanged(next)
                                        }
                                    }
                                }

                                MotionEvent.ACTION_UP,
                                MotionEvent.ACTION_CANCEL -> {
                                    view.parent?.requestDisallowInterceptTouchEvent(false)
                                    if (holder.topPullActive) {
                                        holder.topPullActive = false
                                        latestOnTopPullRelease()
                                    }
                                    if (holder.touchTravel >= 8f) {
                                        val webView = view as? WebView
                                        val scale = webView?.scale?.takeIf { it > 0f } ?: 1f
                                        val viewportCss = ((webView?.height ?: 0) / scale).roundToInt()
                                        MailLog.d(
                                            MailLog.WEB,
                                            "gesture travel=${holder.touchTravel.roundToInt()}px " +
                                                "scrollY=${webView?.scrollY ?: 0} " +
                                                "contentCss=${webView?.contentHeight ?: 0} " +
                                                "viewportCss=$viewportCss scale=$scale " +
                                                "canUp=${webView?.canScrollVertically(-1) == true} " +
                                                "canDown=${webView?.canScrollVertically(1) == true}",
                                        )
                                    }
                                }
                            }
                            false
                        }
                        setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                            latestOnContentScrollChanged(scrollY.coerceAtLeast(0))
                            if (holder.multiTouch || android.os.SystemClock.uptimeMillis() < holder.zoomSettlingUntil) {
                                return@setOnScrollChangeListener
                            }
                            if (scrollY > 0 && holder.topPullActive) {
                                holder.topPullActive = false
                                latestOnTopPullRelease()
                            }
                            val range = (contentHeight * scale - height).coerceAtLeast(0f)
                            val next = chromeScrollPolicy.scroll(
                                delta = (scrollY - oldScrollY).toFloat(),
                                visible = holder.requestedChromeVisible,
                                atStart = scrollY <= 8,
                                scrollRange = range,
                            )
                            latestOnTopChromeVisibilityChanged(range < chromeHideThresholdPx || next)
                            if (next != holder.requestedChromeVisible) {
                                holder.requestedChromeVisible = next
                                latestOnChromeVisibilityChanged(next)
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageCommitVisible(view: WebView?, url: String?) {
                                if (holder.webView !== view) return
                                // Commit prevents stale-document pixels, but cold Chromium may
                                // not have submitted this document's first composed frame yet.
                                mainDocumentCommitted = true
                                requestReveal(view, committedVisible = true)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (holder.webView !== view) return
                                holder.pageFinishedGeneration = holder.contentGeneration
                                requestReveal(view, committedVisible = false)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                if (holder.webView !== view) return
                                if (request?.isForMainFrame == true) {
                                    MailLog.w(
                                        MailLog.WEB,
                                        "main document error code=${error?.errorCode} " +
                                            "description=${error?.description?.toString().orEmpty()}",
                                    )
                                    pageVisible = true
                                    latestOnRenderFailure()
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?,
                            ) {
                                val url = request?.url?.toString().orEmpty()
                                if (request?.isForMainFrame != true && looksLikeImageUrl(url)) {
                                    MailLog.w(
                                        MailLog.WEB,
                                        "image http=${errorResponse?.statusCode ?: 0} host=${request?.url?.host.orEmpty()}",
                                    )
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView,
                                detail: RenderProcessGoneDetail,
                            ): Boolean {
                                if (holder.webView !== view) {
                                    MailWebViewPool.discard(view)
                                    return true
                                }
                                MailLog.e(
                                    MailLog.WEB,
                                    "renderer gone crashed=${detail.didCrash()} " +
                                        "priority=${detail.rendererPriorityAtExit()}",
                                )
                                pageVisible = false
                                holder.rendererGone = true
                                holder.webView = null
                                latestOnWebViewChanged(null)
                                MailWebViewPool.discard(view)
                                latestOnRendererGone()
                                return true
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean = handleLink(request?.url?.toString())

                            @Deprecated("Deprecated in Java")
                            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean =
                                handleLink(url)

                            private fun requestReveal(
                                view: WebView?,
                                committedVisible: Boolean,
                            ) {
                                val committedContentKey = holder.contentKey ?: return
                                val generation = holder.contentGeneration
                                if (
                                    holder.visualCommitRequestedGeneration == generation &&
                                    (!committedVisible || holder.hasCommittedContent)
                                ) {
                                    return
                                }
                                holder.visualCommitRequestedGeneration = generation

                                val revealCommittedPage: () -> Unit = reveal@{
                                    if (
                                        holder.contentKey != committedContentKey ||
                                        holder.contentGeneration != generation
                                    ) {
                                        return@reveal
                                    }
                                    holder.hasCommittedContent = true
                                    if (holder.scrollToTopOnCommit) {
                                        holder.scrollToTopOnCommit = false
                                        view?.scrollTo(0, 0)
                                        latestOnContentScrollChanged(0)
                                    }
                                    if (view != null) {
                                        MailWebViewPool.markContentCommitted(view, committedContentKey)
                                    }
                                    // The drawable document has now crossed the visual-state fence
                                    // and stable frames. Release the placeholder and opening gate.
                                    view?.showMailDocumentImmediately()
                                    pageVisible = true
                                    placeholderVisible = false
                                    latestOnDocumentReady()
                                }
                                val scheduleReveal: () -> Unit = schedule@{
                                    if (
                                        holder.contentKey != committedContentKey ||
                                        holder.contentGeneration != generation ||
                                        holder.revealScheduledGeneration == generation
                                    ) {
                                        return@schedule
                                    }
                                    holder.revealScheduledGeneration = generation
                                    // Make Chromium drawable underneath the native placeholder first.
                                    // Only hand off the placeholder/start navigation after it has had
                                    // two frames to submit the new document, not in the same frame
                                    // that alpha changes from zero to one.
                                    view?.showMailDocumentImmediately()
                                    val revealAfterStableFrames = Runnable {
                                        if (view == null) {
                                            revealCommittedPage()
                                        } else {
                                            view.postOnAnimation {
                                                view.postOnAnimation { revealCommittedPage() }
                                            }
                                        }
                                    }
                                    revealAfterStableFrames.run()
                                }

                                if (view == null) {
                                    scheduleReveal()
                                    return
                                }

                                // Repair collapsed text flows and night contrast before revealing pixels.
                                view.applyMailPresentation {
                                    if (holder.contentKey != committedContentKey ||
                                        holder.contentGeneration != generation) return@applyMailPresentation
                                    // Both commit and finish callbacks must cross the same visual-state
                                    // fence. This waits for local HTML, not remote image downloads.
                                    runCatching {
                                        view.postVisualStateCallback(
                                            generation,
                                            object : WebView.VisualStateCallback() {
                                                override fun onComplete(requestId: Long) {
                                                    scheduleReveal()
                                                }
                                            },
                                        )
                                        // Some vendor WebViews omit the visual callback. The generation
                                        // check keeps this fallback harmless when the callback wins.
                                        view.postDelayed({ scheduleReveal() }, 420L)
                                    }.onFailure {
                                        scheduleReveal()
                                    }
                                }
                            }

                            private fun handleLink(url: String?): Boolean {
                                url ?: return false
                                if (url.startsWith("bondmail-attachment://", ignoreCase = true)) {
                                    Uri.parse(url).lastPathSegment?.toIntOrNull()?.let(latestOnAttachmentClick)
                                    return true
                                }
                                latestOnExternalLink(url)
                                return true
                            }
                        }
                        holder.webView = this
                        latestOnWebViewChanged(this)
                    }
                },
                onRelease = { webView ->
                    webView.mailBodyZoomController()?.onZoom = {}
                    // Own the lease at the AndroidView boundary. It can leave composition while
                    // a replacement document is preparing, before MailHtmlView itself disposes.
                    if (holder.webView === webView) {
                        latestOnWebViewChanged(null)
                        latestOnContentScrollChanged(0)
                        if (holder.topPullActive) {
                            holder.topPullActive = false
                            latestOnTopPullRelease()
                        }
                        holder.contentGeneration += 1L
                        holder.visualCommitRequestedGeneration = -1L
                        holder.contentKey = null
                        holder.messageKey = null
                        holder.hasCommittedContent = false
                        holder.webView = null
                        if (holder.rendererGone) MailWebViewPool.discard(webView)
                        else MailWebViewPool.release(webView)
                    }
                },
                update = { webView ->
                    if (webView.layerType != webViewLayerType) webView.setLayerType(webViewLayerType, null)
                    webView.setBackgroundColor(background)
                    val allowRemoteResources = loadImages && mainDocumentCommitted
                    runCatching { webView.settings.blockNetworkLoads = !allowRemoteResources }
                    webView.settings.blockNetworkImage = !allowRemoteResources
                    webView.settings.mixedContentMode = if (allowRemoteResources) {
                        WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    } else {
                        WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    }
                    webView.configureMailZoom(document.layout, document.textZoomPercent,
                        topContentInsetCssPx + subjectBlockHeightCssPx + senderBlockHeightCssPx + MailHeaderSpacing.BODY_GAP) {
                        holder.zoomSettlingUntil = android.os.SystemClock.uptimeMillis() + 500L
                    }
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                        WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, false)
                    }
                    holder.waitForResourceSettle = document.hasRemoteImages && allowRemoteResources

                    val contentKey = requestedContentKey
                    val retainedContentKey = MailWebViewPool.retainedContentKey(webView)
                    if (
                        holder.contentKey == null &&
                        retainedContentKey == contentKey
                    ) {
                        holder.messageKey = cacheKey
                        holder.contentKey = contentKey
                        holder.hasCommittedContent = true
                        mainDocumentCommitted = true
                        placeholderVisible = false
                        holder.scrollToTopOnCommit = false
                        holder.requestedChromeVisible = true
                        webView.scrollTo(0, 0)
                        webView.postOnAnimation { webView.scrollTo(0, 0) }
                        latestOnContentScrollChanged(0)
                        latestOnChromeVisibilityChanged(true)
                        latestOnTopChromeVisibilityChanged(true)
                        // This exact WebView still owns the fully committed pixels for this key.
                        // It is acquired preferentially, so showing it immediately avoids replaying
                        // the preview/HTML swap every time the same message is reopened.
                        webView.showMailDocumentImmediately()
                        pageVisible = true
                        latestOnDocumentReady()
                        latestOnWebViewChanged(webView)
                        MailLog.d(
                            MailLog.WEB,
                            "document reuse retained=true layout=${document.layout} " +
                                "desktopWidth=${document.desktopCanvasWidthPx ?: 0}",
                        )
                    }
                    if (holder.contentKey != contentKey) {
                        val messageChanged = holder.messageKey != cacheKey
                        val oldContentKey = holder.contentKey
                        holder.messageKey = cacheKey
                        holder.contentKey = contentKey
                        holder.contentGeneration += 1L
                        holder.visualCommitRequestedGeneration = -1L
                        holder.revealScheduledGeneration = -1L
                        holder.pageFinishedGeneration = -1L
                        holder.commitFallbackPostedGeneration = -1L
                        holder.scrollToTopOnCommit = messageChanged
                        if (messageChanged || !holder.hasCommittedContent) {
                            holder.hasCommittedContent = false
                            mainDocumentCommitted = false
                            if (holder.topPullActive) {
                                holder.topPullActive = false
                                latestOnTopPullRelease()
                            }
                            pageVisible = false
                            webView.scrollTo(0, 0)
                            latestOnContentScrollChanged(0)
                            chromeScrollPolicy.reset()
                            holder.touchTravel = 0f
                            holder.requestedChromeVisible = true
                            latestOnChromeVisibilityChanged(true)
                            latestOnTopChromeVisibilityChanged(true)
                        }
                        MailLog.d(
                            MailLog.WEB,
                            "document load changedMessage=$messageChanged images=$loadImages " +
                                "previous=${oldContentKey != null} layout=${document.layout} " +
                                "desktopWidth=${document.desktopCanvasWidthPx ?: 0} " +
                                "topInset=$topContentInsetCssPx",
                        )
                        MailWebViewPool.clearRetainedContent(webView)
                        // Loading remote images rebuilds the same document with a different
                        // network policy. Keep its current pixels on screen until Chromium commits
                        // the replacement; hiding here produced a completely blank mail view.
                        if (messageChanged || !holder.hasCommittedContent) {
                            webView.showMailDocumentImmediately()
                        } else {
                            webView.showMailDocumentImmediately()
                        }
                        webView.mailBodyZoomController()?.documentChanged()
                        webView.loadDataWithBaseURL(
                            document.baseUrl ?: "https://mail.bond.invalid/",
                            document.html,
                            "text/html",
                            "UTF-8",
                            null,
                        )
                    }
                    // setBlockNetworkImage(false) makes WebView fetch image resources already
                    // referenced by the current document. Loading images is therefore a resource
                    // policy update, not a new HTML document identity; no reload is needed.
                },
            )
            }
        }

        if (placeholderAlpha > 0.001f) {
            MailDocumentPlaceholder(
                showProgress = true,
                header = header,
                headerLayout = headerLayout,
                previewText = "",
                topContentInset = topContentInset,
                // MailHtmlView's own modifier already applies the 12 dp document gutters.
                // Applying them again here made the cold-start placeholder narrower than the
                // committed WebView, so the subject and sender row visibly expanded on reveal.
                horizontalContentInset = 0.dp,
                headerContentVisible = true,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = placeholderAlpha },
            )
        }
    }

}

private fun WebView.hideMailDocument() {
    animate().cancel()
    alpha = 0f
    translationY = 0f
}

private fun WebView.showMailDocumentImmediately() {
    animate().cancel()
    alpha = 1f
    translationY = 0f
}

@Composable
private fun MailContentFailure(
    topContentInset: Dp,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.bondSurfaces.page,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topContentInset),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = tr("mail_content_load_failed"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BondPrimaryButton(onClick = onRetry) {
                    Text(tr("retry"))
                }
            }
        }
    }
}

internal data class MailHeaderLayout(
    val subjectFontSize: TextUnit,
    val subjectLineHeight: TextUnit,
    val subjectBlockHeight: Dp,
    val senderBlockHeight: Dp,
)

private fun mailSubjectTextStyle(fontSize: TextUnit, lineHeight: TextUnit) = TextStyle(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
)

/** Keep transient window-inset measurements out of the HTML document identity. */
@Composable
internal fun rememberSettledMailTopBarHeight(measuredHeightPx: Int): Int {
    var settledHeight by remember { mutableIntStateOf(0) }
    LaunchedEffect(measuredHeightPx) {
        if (measuredHeightPx <= 0 || measuredHeightPx == settledHeight) return@LaunchedEffect
        // Vivo briefly applies the previous app's status-bar metrics on resume (180 -> 164 ->
        // 180 px in the captured trace). Only sustained geometry changes should reflow the mail.
        if (settledHeight > 0) delay(250)
        settledHeight = measuredHeightPx
    }
    // The first real measurement is available immediately, without delaying initial layout.
    return settledHeight.takeIf { it > 0 } ?: measuredHeightPx.coerceAtLeast(0)
}

@Composable
internal fun rememberMailHeaderLayout(subject: String): MailHeaderLayout {
    val density = LocalDensity.current
    val windowWidthPx = com.bond.mail.ui.components.LocalMailViewportWidthPx.current
        ?: LocalWindowInfo.current.containerSize.width
    val textMeasurer = rememberTextMeasurer()
    val availableWidthPx = with(density) {
        // Match the subject to the sender avatar edge: 12 dp document gutters plus header
        // insets on each side. Measure at that exact width so long subjects gain another line of
        // height before the sender row is placed, rather than being covered by it.
        (windowWidthPx - 2 * 12.dp.roundToPx() - 2 * MailHeaderSpacing.INSET.dp.roundToPx())
            .coerceAtLeast(1)
    }
    val fontScale = density.fontScale

    return remember(subject, availableWidthPx, fontScale, textMeasurer) {
        data class SubjectStyle(
            val fontSize: TextUnit,
            val lineHeight: TextUnit,
            val preferredMaxLines: Int,
        )

        // Keep a short subject prominent, but step down before a long transactional subject turns
        // into three oversized lines. Measure every candidate without an artificial line cap:
        // measuring with maxLines can report the capped count even when the full subject needs more
        // room, which makes the following sender row cover the remaining glyphs.
        val candidates = listOf(
            SubjectStyle(22.sp, 28.sp, preferredMaxLines = 1),
            SubjectStyle(20.sp, 26.sp, preferredMaxLines = 2),
            SubjectStyle(18.sp, 24.sp, preferredMaxLines = 3),
        )
        val chosen = candidates.firstOrNull { candidate ->
            val result = textMeasurer.measure(
                text = AnnotatedString(subject),
                style = mailSubjectTextStyle(candidate.fontSize, candidate.lineHeight),
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                overflow = TextOverflow.Clip,
                constraints = Constraints(maxWidth = availableWidthPx),
            )
            result.lineCount <= candidate.preferredMaxLines
        } ?: candidates.last()

        val finalMeasure = textMeasurer.measure(
            text = AnnotatedString(subject),
            style = mailSubjectTextStyle(chosen.fontSize, chosen.lineHeight),
            softWrap = true,
            // Normal mail subjects fit in one to three lines. Keep extra room for unusually long
            // subjects instead of silently cropping the last line; pathological subjects still
            // receive a visible ellipsis after six lines.
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = availableWidthPx),
        )
        val blockHeight = with(density) {
            // Round each inset as Compose padding does; rounding their sum can lose a pixel
            // and force a fitted two-line title down to one line with an ellipsis.
            (finalMeasure.size.height + MailHeaderSpacing.SUBJECT_TOP.dp.roundToPx() +
                MailHeaderSpacing.SUBJECT_BOTTOM.dp.roundToPx()).toDp()
        }.coerceAtLeast(48.dp)
        // Attachment actions live in the bottom row; the header only needs its address lines.
        val senderContentHeight = maxOf(MailHeaderSpacing.NAME_ROW.toFloat(), 20f * fontScale) +
            MailHeaderSpacing.DETAILS_GAP +
            (32f * fontScale + 1f)
        val senderBlockHeight = senderContentHeight.dp +
            (MailHeaderSpacing.SENDER_TOP + MailHeaderSpacing.SENDER_BOTTOM).dp

        MailHeaderLayout(
            subjectFontSize = chosen.fontSize,
            subjectLineHeight = chosen.lineHeight,
            subjectBlockHeight = blockHeight,
            senderBlockHeight = senderBlockHeight,
        )
    }
}

@Composable
private fun MailStableHeaderOverlay(
    header: MailWebHeader,
    headerLayout: MailHeaderLayout,
    topContentInset: Dp,
    contentScrollYpx: State<Int>,
    topPullOffsetPx: Float,
    onTopPullDelta: (Float) -> Float,
    onTopPullRelease: () -> Unit,
    webView: WebView?,
    modifier: Modifier = Modifier,
) {
    val latestWebView by rememberUpdatedState(webView)
    val latestTopPullOffsetPx by rememberUpdatedState(topPullOffsetPx)
    val latestOnTopPullDelta by rememberUpdatedState(onTopPullDelta)
    val latestOnTopPullRelease by rememberUpdatedState(onTopPullRelease)
    val headerDragState = rememberDraggableState { dragDeltaPx ->
        val target = latestWebView ?: return@rememberDraggableState
        if (!target.isAttachedToWindow) return@rememberDraggableState
        if (
            (target.scrollY <= 0 && dragDeltaPx > 0f) ||
            latestTopPullOffsetPx > 0.5f
        ) {
            latestOnTopPullDelta(dragDeltaPx)
        } else {
            target.scrollBy(0, -dragDeltaPx.roundToInt())
        }
    }

    Box(
        modifier = modifier.graphicsLayer { clip = true },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Offset the complete header layer before painting its background. If offset is
                // applied after background/padding, only the text moves while an opaque page-sized
                // rectangle remains pinned over the WebView body.
                .offset {
                    IntOffset(
                        0,
                        -contentScrollYpx.value.coerceAtLeast(0),
                    )
                }
                // Cover the hidden HTML header with the page tone around the rounded card,
                // including the explicit gap before the message body.
                .background(MaterialTheme.bondSurfaces.page)
                .padding(top = topContentInset)
                // WebView reports physical pixels and the offset above consumes physical pixels,
                // so there is deliberately no density conversion. Its outer position also moves
                // the pointer hit region; once the header leaves, it cannot block body links.
                // The visible title/sender layer is native Compose and sits above WebView. Give
                // only this header a vertical drag that drives the underlying document directly;
                // body links and gestures remain entirely owned by Chromium.
                .draggable(
                    state = headerDragState,
                    orientation = Orientation.Vertical,
                    enabled = webView != null,
                    onDragStarted = {
                        latestWebView?.let { target ->
                            target.parent?.requestDisallowInterceptTouchEvent(true)
                            target.requestFocus()
                        }
                    },
                    onDragStopped = { velocityPxPerSecond ->
                        val hadTopPull = latestTopPullOffsetPx > 0.5f
                        if (hadTopPull) latestOnTopPullRelease()
                        latestWebView?.let { target ->
                            if (target.isAttachedToWindow && !hadTopPull) {
                                target.flingScroll(0, -velocityPxPerSecond.roundToInt())
                            }
                            target.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    },
                ),
        ) {
            MailInformationHeader(
                header = header,
                headerLayout = headerLayout,
                contentVisible = true,

            )
        }
    }
}

@Composable
internal fun MailDocumentPlaceholder(
    showProgress: Boolean,
    header: MailWebHeader,
    headerLayout: MailHeaderLayout,
    previewText: String,
    topContentInset: Dp,
    horizontalContentInset: Dp = 12.dp,
    headerContentVisible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val skeleton = MaterialTheme.colorScheme.surfaceVariant
    val preview = remember(previewText) {
        previewText
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(420)
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.bondSurfaces.page,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = horizontalContentInset,
                    top = topContentInset,
                    end = horizontalContentInset,
                ),
        ) {
            MailInformationHeader(
                header = header,
                headerLayout = headerLayout,
                contentVisible = headerContentVisible,

            )
            // Do not suggest a body height or paint a card before its HTML dimensions are known.
            // This area is continuous with the page; the actual document fades in over it.
            if (showProgress && preview.isBlank()) {
                // Center within the remaining reading area, excluding the persistent action dock
                // and system navigation inset. A fixed-height placeholder put this near the header.
                Box(
                    Modifier.fillMaxWidth().weight(1f)
                        .navigationBarsPadding()
                        .padding(bottom = com.bond.mail.ui.theme.bottomDockHeight() + BottomDockDefaults.BottomSpacing),
                    contentAlignment = Alignment.Center,
                ) {
                    MailDocumentProgressIndicator()
                }
            } else if (preview.isNotBlank() || showProgress) {
                Box(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
                    ) {
                        if (preview.isNotBlank()) {
                            Text(
                                text = preview,
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                maxLines = 7,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            MailLoadingSkeleton(color = skeleton)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MailPlaceholderAttachments(attachments: List<MailAttachmentInfo>) {
    if (attachments.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        attachments.take(2).forEach { attachment ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = lerp(
                    MaterialTheme.bondSurfaces.content,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    0.07f,
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(text = "📎", fontSize = 20.sp, lineHeight = 20.sp)
                    Text(
                        text = attachment.name,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MailAttachmentCodec.formatSize(attachment.sizeBytes)
                        .takeIf(String::isNotBlank)
                        ?.let { sizeLabel ->
                            Text(
                                text = sizeLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                maxLines = 1,
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun MailLoadingSkeleton(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val motionEnabled = bondMotionEnabled()
    val pulse by rememberInfiniteTransition(label = "mail-skeleton-pulse").animateFloat(
        initialValue = 0.52f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 900,
                easing = BondMotionEasing.Standard,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mail-skeleton-alpha",
    )
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Two short paragraphs keep the loading state quiet and compact.
        listOf(0.96f, 0.88f, 0.60f, 0.92f, 0.82f, 0.46f).forEachIndexed { index, fraction ->
            if (index > 0) Spacer(Modifier.height(if (index == 3) 24.dp else 10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(10.dp),
                shape = RoundedCornerShape(5.dp),
                color = color.copy(alpha = if (motionEnabled) pulse else 0.68f),
            ) {}
        }
    }
}

@Composable
internal fun MailInformationHeader(
    header: MailWebHeader,
    headerLayout: MailHeaderLayout,
    contentVisible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(MailHeaderSpacing.CORNER.dp))
                .background(MaterialTheme.bondSurfaces.content),
        ) {
            MailSubjectHeader(header, headerLayout, contentVisible)
            MailSenderHeaderContent(header, headerLayout, contentVisible)
        }
        Spacer(Modifier.height(MailHeaderSpacing.BODY_GAP.dp))
    }
}

@Composable
private fun MailSubjectHeader(
    header: MailWebHeader,
    headerLayout: MailHeaderLayout,
    contentVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        text = header.subject,
        modifier = modifier
            .fillMaxWidth()
            .height(headerLayout.subjectBlockHeight)
            .padding(
                start = MailHeaderSpacing.INSET.dp, end = MailHeaderSpacing.INSET.dp,
                top = MailHeaderSpacing.SUBJECT_TOP.dp, bottom = MailHeaderSpacing.SUBJECT_BOTTOM.dp,
            )
            .mailHeaderContentVisibility(contentVisible),
        color = MaterialTheme.colorScheme.onSurface,
        // Use the measured style directly, without inheriting paragraph metrics from a theme.
        style = mailSubjectTextStyle(headerLayout.subjectFontSize, headerLayout.subjectLineHeight),
        maxLines = 6,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun MailSenderHeaderContent(
    header: MailWebHeader,
    headerLayout: MailHeaderLayout,
    contentVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(headerLayout.senderBlockHeight)
            .padding(
                start = MailHeaderSpacing.INSET.dp, end = MailHeaderSpacing.INSET.dp,
                top = MailHeaderSpacing.SENDER_TOP.dp, bottom = MailHeaderSpacing.SENDER_BOTTOM.dp,
            )
            .mailHeaderContentVisibility(contentVisible),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        ContactAvatar(
            name = header.senderName,
            email = header.senderAddress,
            customText = header.customAvatarText,
            size = 46.dp,
            monet = header.monetBrandIcons,
            messageSubject = header.subject,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MailHeaderSpacing.DETAILS_GAP.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = MailHeaderSpacing.NAME_ROW.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = header.senderName,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    // Compose resolves SemiBold to a synthesized bold face on some ColorOS
                    // builds. Medium most closely matches Chromium's CSS weight 600.
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = header.dateLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = header.senderAddress,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = header.recipient,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun Modifier.mailHeaderContentVisibility(visible: Boolean): Modifier =
    if (visible) {
        this
    } else {
        this
            .clearAndSetSemantics {}
            .graphicsLayer { alpha = 0f }
    }

private fun mergeImmediateOpenResult(
    stored: MessageEntity?,
    opened: MessageEntity?,
): MessageEntity? {
    if (stored == null) return opened
    if (opened == null || stored.hasDisplayBody() || !opened.hasDisplayBody()) return stored

    // The BODY result is newer only for MIME content. Preserve flags and user-controlled fields
    // from the latest Room row while its invalidation catches up.
    return opened.copy(
        unread = stored.unread,
        starred = stored.starred,
        remoteImageAllowed = stored.remoteImageAllowed,
        deliveryState = stored.deliveryState,
    )
}

private fun MessageEntity.hasDisplayBody(): Boolean =
    !bodyHtml.isNullOrBlank() || bodyText.isNotBlank() || (bodyLoaded && hasAttachments)

private fun MessageEntity.needsBodyRefresh(): Boolean =
    !bodyLoaded || !hasDisplayBody() || bodyParserVersion < MimeParser.CURRENT_VERSION

private fun plainTextHtml(text: String): String =
    "<html><body><pre class=\"bondmail-plain\">${TextUtils.htmlEncode(text)}</pre></body></html>"

private fun formatDetailMailTime(epochMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
    return if (dateTime.toLocalDate() == LocalDate.now(zone)) {
        dateTime.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    } else {
        dateTime.format(DateTimeFormatter.ofPattern("M/d"))
    }
}

private fun Int.toCssColor(): String = String.format("#%06X", 0xFFFFFF and this)

private class WebContentHolder(
    var contentKey: String? = null,
    var messageKey: String? = null,
    var contentGeneration: Long = 0L,
    var visualCommitRequestedGeneration: Long = -1L,
    var revealScheduledGeneration: Long = -1L,
    var pageFinishedGeneration: Long = -1L,
    var commitFallbackPostedGeneration: Long = -1L,
    var waitForResourceSettle: Boolean = false,
    var hasCommittedContent: Boolean = false,
    var scrollToTopOnCommit: Boolean = false,
    var requestedChromeVisible: Boolean = true,
    var touchLastY: Float = 0f,
    var touchStartX: Float = 0f,
    var touchStartY: Float = 0f,
    var touchTravel: Float = 0f,
    var multiTouch: Boolean = false,
    var zoomSettlingUntil: Long = 0L,
    var topPullActive: Boolean = false,
    var webView: WebView? = null,
    var rendererGone: Boolean = false,
)

private fun looksLikeImageUrl(url: String): Boolean =
    IMAGE_RESOURCE_PATTERN.containsMatchIn(url)

private val IMAGE_RESOURCE_PATTERN = Regex(
    """(?i)(?:\.(?:png|jpe?g|gif|webp|svg|bmp|ico)(?:[?#]|$)|/images?/|image[_-])""",
)

private fun isWifiConnected(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
}
