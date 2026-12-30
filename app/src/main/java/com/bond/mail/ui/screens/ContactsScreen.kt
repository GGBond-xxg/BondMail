package com.bond.mail.ui.screens

import com.bond.mail.ui.theme.BondDialogHost
import com.bond.mail.ui.theme.BondTopChrome
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PersonAdd
import com.bond.mail.ui.theme.BondIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.lazy.LazyListState
import com.bond.mail.ui.components.MainPageTopBar
import com.bond.mail.ui.components.TopActionButton
import com.bond.mail.ui.components.ExpandingSearchOverlay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bond.mail.AppContainer
import com.bond.mail.data.db.SavedContactEntity
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.ContactAvatar
import com.bond.mail.ui.components.GroupedListSurface
import com.bond.mail.ui.components.FloatingCircleAction
import com.bond.mail.ui.theme.bottomDockAuxiliaryBounds
import com.bond.mail.ui.components.MailContentDefaults
import com.bond.mail.ui.components.groupedItemModifier
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.motion.ObserveLazyListChromeVisibility
import com.bond.mail.ui.motion.BondMotionDuration
import com.bond.mail.ui.motion.BondMotionEasing
import com.bond.mail.ui.motion.animateToTopWithMomentum
import com.bond.mail.ui.motion.bondMotionEnabled
import com.bond.mail.ui.motion.bondStaggeredEntrance
import com.bond.mail.ui.motion.rememberBondStaggeredEntranceState
import com.bond.mail.ui.theme.bondSurfaces
import com.bond.mail.ui.theme.BondAlertDialog
import com.bond.mail.ui.theme.BondIconButton
import com.bond.mail.ui.theme.BondTextAction
import com.bond.mail.ui.theme.BondTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.bond.mail.ui.theme.LocalGlassEffects
import com.bond.mail.ui.theme.LocalGlassBackdrop
import com.bond.mail.ui.theme.glassSurface
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.bond.mail.ui.theme.LocalUiStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactsScreen(
    container: AppContainer,
    settings: AppSettings,
    onCompose: (String) -> Unit,
    chromeVisible: Boolean,
    onChromeVisibilityChanged: (Boolean) -> Unit,
    chromeControllerEnabled: Boolean = true,
    staggeredEntranceEnabled: Boolean = false,
) {
    val containerContext = androidx.compose.ui.platform.LocalContext.current
    val contacts by container.repository.contacts.collectAsState(
        initial = container.repository.startupContactsSnapshot(),
    )
    val savedContacts by container.repository.savedContacts.collectAsState(initial = emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchTransformActive by remember { mutableStateOf(false) }
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    var pendingSearchAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val searchOverlayActive = showSearch || searchTransformActive
    var previousSearchActive by remember { mutableStateOf(false) }
    LaunchedEffect(searchOverlayActive) {
        if (searchOverlayActive) onChromeVisibilityChanged(false)
        else if (previousSearchActive) onChromeVisibilityChanged(true)
        previousSearchActive = searchOverlayActive
    }
    fun afterSearch(action: () -> Unit) {
        if (searchOverlayActive) {
            pendingSearchAction = action
            showSearch = false
        } else action()
    }

    var showAddContact by rememberSaveable { mutableStateOf(false) }
    var editingContactId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingExistingContact by rememberSaveable { mutableStateOf(false) }
    var contactName by rememberSaveable { mutableStateOf("") }
    var contactEmail by rememberSaveable { mutableStateOf("") }
    var contactAvatar by rememberSaveable { mutableStateOf("") }
    var contactError by remember { mutableStateOf<String?>(null) }
    var contactSaving by remember { mutableStateOf(false) }
    var deleteContactTarget by remember { mutableStateOf<SavedContactEntity?>(null) }
    var contactDeleting by remember { mutableStateOf(false) }
    var deleteContactError by remember { mutableStateOf<String?>(null) }
    val invalidContactLabel = tr("invalid_contact")
    val invalidContactAvatarLabel = tr("error_contact_avatar_single_glyph")
    val deleteContactFailureLabel = tr("error_delete_contact_failed")
    val matchingSavedContacts = remember(savedContacts, query) {
        savedContacts.filter { contact ->
            query.isBlank() ||
                contact.name.contains(query, ignoreCase = true) ||
                contact.email.contains(query, ignoreCase = true)
        }
    }
    val allContacts = remember(contacts, savedContacts) {
        val savedAddresses = savedContacts.mapTo(mutableSetOf()) { it.email.lowercase() }
        contacts.filterNot { it.senderAddress.lowercase() in savedAddresses }
            .sortedBy { it.senderName.ifBlank { it.senderAddress }.lowercase() }
    }
    val matchingContacts = remember(allContacts, query) {
        allContacts.filter { query.isBlank() || it.senderName.contains(query, true) || it.senderAddress.contains(query, true) }
    }
    val miuixLayout = LocalUiStyle.current == UiStyle.MIUIX
    val materialLayout = LocalUiStyle.current == UiStyle.MATERIAL3

    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val motionEnabled = bondMotionEnabled()
    val entranceState = rememberBondStaggeredEntranceState(
        enabled = motionEnabled && staggeredEntranceEnabled,
    )
    val scrollScope = rememberCoroutineScope()
    val listBottomContentPadding by animateDpAsState(
        targetValue = if (com.bond.mail.ui.components.LocalTabletLayout.current)
            24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else if (chromeVisible) 112.dp else 18.dp,
        animationSpec = tween(
            durationMillis = BondMotionDuration.ChromeReveal,
            easing = BondMotionEasing.Standard,
        ),
        label = "contact-list-bottom-content-padding",
    )
    val scrollToTopBottomPadding = com.bond.mail.ui.motion.floatingActionBottomPadding(chromeVisible, reserveDock = !com.bond.mail.ui.components.LocalTabletLayout.current)
    val showScrollToTop by remember(listState) {
        derivedStateOf {
            val partiallyScrolled =
                listState.firstVisibleItemIndex > 0 &&
                    listState.firstVisibleItemScrollOffset > 420
            val scrolledAwayFromTop =
                listState.firstVisibleItemIndex >= 4 || partiallyScrolled
            // Reaching the end of the list must not hide the way back to the top.
            scrolledAwayFromTop
        }
    }
    ObserveLazyListChromeVisibility(
        listState = listState,
        visible = chromeVisible,
        onVisibilityChanged = onChromeVisibilityChanged,
        enabled = chromeControllerEnabled && !searchOverlayActive,
    )

    val glassEnabled = LocalGlassEffects.current
    val chromeBackdropEnabled = com.bond.mail.ui.theme.LocalTopChromeEffects.current
    val contactBackdrop = rememberLayerBackdrop()
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topChromeHeight = statusBarInset + 68.dp


    val contactList: @Composable (Modifier, PaddingValues, LazyListState, Boolean) -> Unit = { listModifier, padding, state, searching ->
        val frequentContacts = if (searching) matchingSavedContacts else savedContacts
        val filteredContacts = if (searching) matchingContacts else allContacts
        LazyColumn(
            state = state,
            modifier = listModifier,
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(
                if (materialLayout) MailContentDefaults.ItemSpacing else 0.dp,
            ),
        ) {
            if (frequentContacts.isNotEmpty()) item(key = "contacts-title") {
                Text(
                    tr("saved_contacts"),
                    modifier = Modifier
                        .padding(start = 14.dp, top = 4.dp, bottom = 2.dp)
                        .bondStaggeredEntrance(entranceState, index = 1),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (frequentContacts.isNotEmpty()) {
                itemsIndexed(
                    items = frequentContacts,
                    key = { _, contact -> "saved-${contact.id}" },
                    contentType = { _, _ -> "saved-contact-card" },
                ) { index, contact ->
                    ContactItem(
                        modifier = groupedItemModifier().bondStaggeredEntrance(
                            entranceState,
                            index = index + 2,
                        ),
                        name = contact.name,
                        email = contact.email,
                        customAvatarText = contact.avatarText,
                        settings = settings,
                        shape = MailContentDefaults.animatedItemShape(index, frequentContacts.size, selected = false),
                        showDivider = !materialLayout && index < frequentContacts.lastIndex,
                        onCompose = { address -> afterSearch { onCompose(address) } },
                        onEdit = {
                            afterSearch {
                                editingExistingContact = true
                                editingContactId = contact.id
                                contactName = contact.name
                                contactEmail = contact.email
                                contactAvatar = com.bond.mail.data.settings.MailPresentationStore.get(containerContext).icon(contact.email) ?: contact.avatarText.orEmpty()
                                contactError = null
                                showAddContact = true
                            }
                        },
                    )
                }
                if (filteredContacts.isNotEmpty()) {
                    item(key = "all-contacts-title") {
                        Text(
                            tr("contacts"),
                            modifier = Modifier
                                .padding(start = 14.dp, top = 12.dp, bottom = 2.dp)
                                .bondStaggeredEntrance(
                                    entranceState,
                                    index = frequentContacts.size + 2,
                                ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (filteredContacts.isEmpty() && frequentContacts.isEmpty()) {
                item(key = "contacts-empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .bondStaggeredEntrance(entranceState, index = 2),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (com.bond.mail.ui.components.LocalTabletLayout.current && query.isBlank()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
                                Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .08f),
                                    RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(28.dp),
                                        tint = MaterialTheme.colorScheme.primary)
                                }
                                Text(tr("no_contacts"), style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface)
                                Text(tr("tablet_contacts_hint"), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        } else {
                        Text(
                            if (query.isBlank()) tr("no_contacts") else tr("no_search_results"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredContacts,
                    key = { _, contact -> contact.senderAddress.lowercase() },
                    contentType = { _, _ -> "contact-card" },
                ) { index, contact ->
                    ContactItem(
                        modifier = groupedItemModifier().bondStaggeredEntrance(
                            entranceState,
                            index = index + frequentContacts.size +
                                if (frequentContacts.isEmpty()) 2 else 3,
                        ),
                        name = contact.senderName.ifBlank { contact.senderAddress },
                        email = contact.senderAddress,
                        customAvatarText = null,
                        settings = settings,
                        shape = MailContentDefaults.animatedItemShape(index, filteredContacts.size, selected = false),
                        showDivider = !materialLayout && index < filteredContacts.lastIndex,
                        onCompose = { address -> afterSearch { onCompose(address) } },
                        onEdit = {
                            afterSearch {
                                editingExistingContact = true
                                editingContactId = null
                                contactName = contact.senderName.ifBlank { contact.senderAddress.substringBefore('@') }
                                contactEmail = contact.senderAddress
                                contactAvatar = com.bond.mail.data.settings.MailPresentationStore.get(containerContext).icon(contactEmail).orEmpty()
                                contactError = null
                                showAddContact = true
                            }
                        },
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.bondSurfaces.page),
    ) {
        contactList(
            Modifier.fillMaxSize().then(if (chromeBackdropEnabled) Modifier.layerBackdrop(contactBackdrop).background(MaterialTheme.bondSurfaces.page) else Modifier),
            PaddingValues(start = if (miuixLayout) 12.dp else 16.dp, end = if (miuixLayout) 12.dp else 16.dp,
                top = topChromeHeight + 6.dp, bottom = listBottomContentPadding),
            listState, false,
        )

        CompositionLocalProvider(LocalGlassBackdrop provides contactBackdrop.takeIf { glassEnabled }) {
            BondTopChrome(
                visible = chromeVisible || searchOverlayActive,
                backdrop = contactBackdrop.takeIf { chromeBackdropEnabled },
                modifier = Modifier.align(Alignment.TopCenter)
                    .bondStaggeredEntrance(entranceState, index = 0, verticalOffset = 8.dp),
            ) {
                Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    MainPageTopBar(
                        title = tr("contacts"),
                        subtitle = if (com.bond.mail.ui.components.LocalTabletLayout.current) tr("tablet_contacts_subtitle") else null,
                        searchLabel = tr("search_contacts"),
                        onSearch = { pendingSearchAction = null; showSearch = true },
                        searchOverlayActive = searchOverlayActive,
                        onSearchBoundsChanged = { searchSourceBounds = it },
                    ) {
                        TopActionButton(onClick = {
                            editingContactId = null
                            editingExistingContact = false
                            contactName = ""
                            contactEmail = ""
                            contactAvatar = ""
                            contactError = null
                            showAddContact = true
                        }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = tr("add_contact"))
                        }
                    }
                }
            }

        }

        Box(Modifier.align(Alignment.BottomCenter).bottomDockAuxiliaryBounds(scrollToTopBottomPadding)) {
            AnimatedVisibility(
                visible = showScrollToTop && !searchOverlayActive,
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
                    com.bond.mail.ui.theme.LocalGlassBackdrop provides contactBackdrop.takeIf { glassEnabled },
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

        ExpandingSearchOverlay(
            expanded = showSearch,
            sourceBounds = searchSourceBounds,
            query = query,
            onQueryChange = { query = it; scrollScope.launch { searchListState.scrollToItem(0) } },
            placeholder = tr("search_contacts"),
            onDismiss = { pendingSearchAction = null; showSearch = false },
            onClosed = {
                query = ""
                val action = pendingSearchAction
                pendingSearchAction = null
                action?.invoke()
            },
            onTransformActivityChanged = { searchTransformActive = it },
        ) {
            contactList(Modifier.fillMaxSize(), PaddingValues(
                horizontal = if (miuixLayout) 12.dp else 16.dp, vertical = 12.dp), searchListState, true)
        }

        BondDialogHost(showAddContact) {
            BondAlertDialog(
                onDismissRequest = { showAddContact = false },
                title = {
                    Text(
                        if (editingExistingContact) tr("edit_contact") else tr("add_contact"),
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        com.bond.mail.ui.components.AvatarChoiceField(
                            value = contactAvatar.ifBlank { null },
                            onChange = { contactAvatar = it.orEmpty(); contactError = null },
                            name = contactName, email = contactEmail, monet = settings.monetBrandIcons,
                        )
                        BondTextField(
                            value = contactName,
                            onValueChange = {
                                contactName = it
                                contactError = null
                            },
                            label = tr("contact_name"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                        BondTextField(
                            value = contactEmail,
                            onValueChange = {
                                contactEmail = it
                                contactError = null
                            },
                            label = tr("email_address"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done,
                            ),
                        )
                        contactError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                confirmButton = {
                    BondTextAction(
                        text = tr("save"),
                        primary = true,
                        enabled = !contactSaving,
                        onClick = {
                            scrollScope.launch {
                                contactSaving = true
                                runCatching {
                                    container.repository.saveContact(
                                        name = contactName,
                                        email = contactEmail,
                                        avatarText = contactAvatar,
                                        contactId = editingContactId,
                                    )
                                }.onSuccess {
                                    com.bond.mail.data.settings.MailPresentationStore.get(containerContext)
                                        .set("icon", contactEmail, false, contactAvatar.trim().ifBlank { null })
                                    showAddContact = false
                                }.onFailure { error ->
                                    contactError = if (
                                        error.message.orEmpty().contains("Contact avatar", ignoreCase = true)
                                    ) {
                                        invalidContactAvatarLabel
                                    } else {
                                        invalidContactLabel
                                    }
                                }
                                contactSaving = false
                            }
                        },
                    )
                },
                dismissButton = {
                    Row {
                        if (editingContactId != null) {
                            BondTextAction(
                                text = tr("delete_contact"),
                                destructive = true,
                                enabled = !contactSaving,
                                onClick = {
                                    deleteContactTarget = savedContacts.firstOrNull {
                                        it.id == editingContactId
                                    }
                                    deleteContactError = null
                                    showAddContact = false
                                },
                            )
                        }
                        BondTextAction(
                            text = tr("cancel"),
                            enabled = !contactSaving,
                            onClick = { showAddContact = false },
                        )
                    }
                },
            )
        }

        BondDialogHost(deleteContactTarget) { contact ->
            BondAlertDialog(
                onDismissRequest = {
                    if (!contactDeleting) deleteContactTarget = null
                },
                title = { Text(tr("confirm_delete_contact_title")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${contact.name}\n${tr("delete_contact_local_only")}")
                        deleteContactError?.let { error ->
                            Text(
                                error,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    BondTextAction(
                        text = tr("delete"),
                        destructive = true,
                        enabled = !contactDeleting,
                        onClick = {
                            scrollScope.launch {
                                contactDeleting = true
                                runCatching {
                                    container.repository.deleteSavedContact(contact.id)
                                }.onSuccess {
                                    val presentation = com.bond.mail.data.settings.MailPresentationStore.get(containerContext)
                                    val key = "icon:email:${com.bond.mail.data.settings.SenderPresentationRules.address(contact.email)}"
                                    // Remove only the avatar saved with this contact; preserve a later sender override.
                                    if (contact.avatarText != null && presentation.values.value[key] == contact.avatarText) {
                                        presentation.set("icon", contact.email, false, null)
                                    }
                                    deleteContactTarget = null
                                    editingContactId = null
                                }.onFailure {
                                    deleteContactError = deleteContactFailureLabel
                                }
                                contactDeleting = false
                            }
                        },
                    )
                },
                dismissButton = {
                    BondTextAction(
                        text = tr("cancel"),
                        enabled = !contactDeleting,
                        onClick = { deleteContactTarget = null },
                    )
                },
            )
        }
    }
}

@Composable
internal fun ContactItem(
    modifier: Modifier = Modifier,
    name: String,
    email: String,
    customAvatarText: String?,
    settings: AppSettings,
    shape: androidx.compose.ui.graphics.Shape,
    onCompose: (String) -> Unit,
    onEdit: (() -> Unit)? = null,
    showDivider: Boolean = false,
) {
    GroupedListSurface(
        onClick = { onCompose(email) },
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        containerColor = MaterialTheme.bondSurfaces.content,
        showDivider = showDivider,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 78.dp)
                .padding(horizontal = MailContentDefaults.RowHorizontalPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContactAvatar(
                name = name,
                email = email,
                customText = customAvatarText,
                size = 48.dp,
                monet = settings.monetBrandIcons,
                onAvatarClick = { onCompose(email) },
                onAvatarLongClick = onEdit,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 21.sp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    email,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BondIconButton(
                onClick = onEdit ?: { onCompose(email) },
                modifier = Modifier.size(40.dp).clip(CircleShape),
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = if (onEdit == null) tr("compose_mail") else tr("edit_contact"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
