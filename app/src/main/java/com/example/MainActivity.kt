package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.auth.AuthScreen
import com.example.ui.calls.ActiveCallScreen
import com.example.ui.calls.CallsScreen
import com.example.ui.chats.ArchivedChatsScreen
import com.example.ui.chats.ChatDetailScreen
import com.example.ui.chats.ChatsListScreen
import com.example.ui.components.AccountSwitcherSheet
import com.example.ui.contacts.ContactsSyncScreen
import com.example.ui.groups.CreateGroupScreen
import com.example.ui.groups.GroupPermissionsScreen
import com.example.ui.settings.NotificationSettingsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.status.StatusScreen
import com.example.ui.support.SupportScreen
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TirsalTheme
import com.example.viewmodel.TirsalViewModel

private object TirsalRoutes {
    const val CHATS = "chats"
    const val STATUS = "status"
    const val CALLS = "calls"
    const val CONTACTS = "contacts"
    const val SETTINGS = "settings"
    const val ARCHIVED = "archived"
    const val CREATE_GROUP = "create_group"
    const val NOTIF_SETTINGS = "notification_settings"
    const val SUPPORT = "support"
    const val CHAT_DETAIL = "chat/{chatId}"
    const val GROUP_PERMISSIONS = "group_permissions/{chatId}"
    const val ACTIVE_CALL = "active_call/{name}/{colorHex}/{isVideo}/{chatId}"

    fun chatDetail(chatId: String) = "chat/$chatId"
    fun groupPermissions(chatId: String) = "group_permissions/$chatId"
    fun activeCall(name: String, colorHex: Long, isVideo: Boolean, chatId: String?) =
        "active_call/${android.net.Uri.encode(name)}/$colorHex/$isVideo/${chatId ?: "none"}"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TirsalViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
            val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
            val authError by viewModel.authError.collectAsStateWithLifecycle()
            val phoneOtpState by viewModel.phoneOtpState.collectAsStateWithLifecycle()

            var addingExtraAccount by remember { mutableStateOf(false) }

            TirsalTheme(themeMode = settings.themeMode) {
                if (activeAccount == null || addingExtraAccount) {
                    AuthScreen(
                        savedAccounts = allAccounts,
                        errorMessage = authError,
                        phoneOtpState = phoneOtpState,
                        isAddingAdditionalAccount = addingExtraAccount && activeAccount != null,
                        onCancelAddAccount = if (addingExtraAccount && activeAccount != null) {
                            {
                                addingExtraAccount = false
                                viewModel.clearAuthError()
                                viewModel.resetPhoneOtp()
                            }
                        } else null,
                        onLogin = { email, pass ->
                            viewModel.loginWithEmail(email, pass) { addingExtraAccount = false }
                        },
                        onRegister = { email, name, pass ->
                            viewModel.registerWithEmail(email, name, pass) { addingExtraAccount = false }
                        },
                        onRequestPhoneOtp = viewModel::requestPhoneOtp,
                        onVerifyPhoneOtp = { otp, name ->
                            viewModel.verifyPhoneOtp(otp, name) { addingExtraAccount = false }
                        },
                        onResetPhoneOtp = viewModel::resetPhoneOtp,
                        onSelectSavedAccount = { id ->
                            viewModel.switchAccount(id)
                            addingExtraAccount = false
                        },
                        onEnterDemo = {
                            viewModel.enterDemoWorkspace { addingExtraAccount = false }
                        }
                    )
                } else {
                    TirsalMainShell(
                        viewModel = viewModel,
                        onRequestAddAccount = {
                            viewModel.clearAuthError()
                            addingExtraAccount = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TirsalMainShell(
    viewModel: TirsalViewModel,
    onRequestAddAccount: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val allChats by viewModel.allChats.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val statuses by viewModel.activeStatuses.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val supportMessages by viewModel.supportMessages.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    var showAccountSwitcher by remember { mutableStateOf(false) }

    val account = activeAccount ?: return
    val isDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage!!)
            viewModel.clearBanner()
        }
    }

    val topTabs = remember {
        listOf(
            BottomTab(TirsalRoutes.CHATS, "المحادثات", Icons.AutoMirrored.Filled.Chat),
            BottomTab(TirsalRoutes.STATUS, "الحالات", Icons.Filled.AutoAwesomeMotion),
            BottomTab(TirsalRoutes.CALLS, "المكالمات", Icons.Filled.Call),
            BottomTab(TirsalRoutes.CONTACTS, "جهات الاتصال", Icons.Filled.Contacts),
            BottomTab(TirsalRoutes.SETTINGS, "الإعدادات", Icons.Filled.Settings)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in topTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar {
                        topTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(TirsalRoutes.CHATS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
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
                if (showTopLevelNav && useRail) {
                    NavigationRail {
                        topTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(TirsalRoutes.CHATS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = TirsalRoutes.CHATS,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(TirsalRoutes.CHATS) {
                        ChatsListScreen(
                            account = account,
                            chats = allChats,
                            contacts = contacts,
                            themeMode = settings.themeMode,
                            globalStealthRead = settings.globalStealthRead,
                            onOpenAccountSwitcher = { showAccountSwitcher = true },
                            onToggleTheme = viewModel::toggleDarkThemeQuick,
                            onOpenSupport = { navController.navigate(TirsalRoutes.SUPPORT) },
                            onOpenArchived = { navController.navigate(TirsalRoutes.ARCHIVED) },
                            onOpenChat = { id -> navController.navigate(TirsalRoutes.chatDetail(id)) },
                            onArchiveChat = { id -> viewModel.setChatArchived(id, true) },
                            onStartChatWithContact = { contact, isSecret ->
                                viewModel.openOrCreateChatWithContact(contact, isSecret) { chatId ->
                                    navController.navigate(TirsalRoutes.chatDetail(chatId))
                                }
                            },
                            onNavigateCreateGroup = { navController.navigate(TirsalRoutes.CREATE_GROUP) }
                        )
                    }

                    composable(TirsalRoutes.STATUS) {
                        StatusScreen(
                            account = account,
                            statuses = statuses,
                            onPublishStatus = viewModel::publishStatusStory,
                            onMarkViewed = viewModel::markStatusViewed
                        )
                    }

                    composable(TirsalRoutes.CALLS) {
                        CallsScreen(
                            callLogs = callLogs,
                            contacts = contacts,
                            onStartCall = { name, colorHex, isVideo, chatId ->
                                navController.navigate(TirsalRoutes.activeCall(name, colorHex, isVideo, chatId))
                            }
                        )
                    }

                    composable(TirsalRoutes.CONTACTS) {
                        val isSyncing by viewModel.isSyncingContacts.collectAsStateWithLifecycle()
                        ContactsSyncScreen(
                            contacts = contacts,
                            isSyncing = isSyncing,
                            senderDisplayName = account.displayName,
                            onSyncDeviceContacts = viewModel::syncDeviceContacts,
                            onImportPickedContact = viewModel::importPickedContact,
                            onMarkContactInvited = viewModel::markContactInvited,
                            onAddManualContact = viewModel::addManualContact,
                            onOpenChat = { contact, isSecret ->
                                viewModel.openOrCreateChatWithContact(contact, isSecret) { chatId ->
                                    navController.navigate(TirsalRoutes.chatDetail(chatId))
                                }
                            }
                        )
                    }

                    composable(TirsalRoutes.SETTINGS) {
                        SettingsScreen(
                            account = account,
                            settings = settings,
                            onOpenAccountSwitcher = { showAccountSwitcher = true },
                            onSetThemeMode = viewModel::setThemeMode,
                            onToggleStealthRead = viewModel::setGlobalStealthRead,
                            onSetDefaultWallpaper = viewModel::setDefaultWallpaper,
                            onOpenNotificationSettings = { navController.navigate(TirsalRoutes.NOTIF_SETTINGS) },
                            onOpenArchived = { navController.navigate(TirsalRoutes.ARCHIVED) },
                            onOpenSupport = { navController.navigate(TirsalRoutes.SUPPORT) }
                        )
                    }

                    composable(TirsalRoutes.ARCHIVED) {
                        ArchivedChatsScreen(
                            archivedChats = allChats.filter { it.isArchived },
                            keepArchivedMuted = settings.keepArchivedMuted,
                            onToggleKeepMuted = viewModel::setKeepArchivedMuted,
                            onOpenChat = { id -> navController.navigate(TirsalRoutes.chatDetail(id)) },
                            onUnarchive = { id -> viewModel.setChatArchived(id, false) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(TirsalRoutes.CREATE_GROUP) {
                        CreateGroupScreen(
                            contacts = contacts,
                            onBack = { navController.popBackStack() },
                            onCreateGroup = { name, desc, members, onlyAdmins ->
                                viewModel.createGroup(name, desc, members, onlyAdmins) { newChatId ->
                                    navController.popBackStack()
                                    navController.navigate(TirsalRoutes.chatDetail(newChatId))
                                }
                            }
                        )
                    }

                    composable(TirsalRoutes.NOTIF_SETTINGS) {
                        NotificationSettingsScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onSetHideLockPreview = viewModel::setHideLockScreenPreview,
                            onSetKeepArchivedMuted = viewModel::setKeepArchivedMuted,
                            onSetTone = viewModel::setNotificationTone,
                            onSetVibration = viewModel::setVibrationPattern,
                            onSetBadgeColor = viewModel::setBadgeColor,
                            onTestNotification = viewModel::triggerTestNotification
                        )
                    }

                    composable(TirsalRoutes.SUPPORT) {
                        SupportScreen(
                            messages = supportMessages,
                            onBack = { navController.popBackStack() },
                            onSendTicket = viewModel::sendSupportMessage
                        )
                    }

                    composable(
                        route = TirsalRoutes.CHAT_DETAIL,
                        arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
                        val chat by viewModel.observeChat(chatId).collectAsStateWithLifecycle(initialValue = null)
                        val activeChat = chat ?: return@composable
                        val messages by remember(activeChat.id, activeChat.encryptionKeyBase64) {
                            viewModel.observeChatMessages(activeChat.id, activeChat.encryptionKeyBase64)
                        }.collectAsStateWithLifecycle(initialValue = emptyList())

                        LaunchedEffect(activeChat.id) {
                            viewModel.markChatOpened(activeChat)
                        }

                        ChatDetailScreen(
                            chat = activeChat,
                            messages = messages,
                            globalStealthRead = settings.globalStealthRead,
                            isDarkTheme = isDark,
                            onBack = { navController.popBackStack() },
                            onSendMessage = { text, uri, replyId, replyPreview ->
                                viewModel.sendMessage(activeChat, text, uri, replyId, replyPreview)
                            },
                            onEditMessage = { msgId, newText ->
                                viewModel.editMessage(activeChat, msgId, newText)
                            },
                            onToggleReaction = viewModel::toggleReaction,
                            onDeleteMessage = viewModel::deleteMessage,
                            onSetEphemeralTimer = { secs -> viewModel.setChatEphemeralTimer(activeChat.id, secs) },
                            onSetStealthOverride = { stealth -> viewModel.setChatStealthOverride(activeChat.id, stealth) },
                            onSetWallpaper = { wId, uri -> viewModel.setChatWallpaper(activeChat.id, wId, uri) },
                            onPinMessage = { pinned -> viewModel.updatePinnedMessage(activeChat.id, pinned) },
                            onArchiveChat = { viewModel.setChatArchived(activeChat.id, true) },
                            onOpenGroupPermissions = {
                                navController.navigate(TirsalRoutes.groupPermissions(activeChat.id))
                            },
                            onStartVoiceCall = {
                                navController.navigate(
                                    TirsalRoutes.activeCall(
                                        activeChat.title,
                                        activeChat.avatarColorHex,
                                        false,
                                        activeChat.id
                                    )
                                )
                            },
                            onStartVideoCall = {
                                navController.navigate(
                                    TirsalRoutes.activeCall(
                                        activeChat.title,
                                        activeChat.avatarColorHex,
                                        true,
                                        activeChat.id
                                    )
                                )
                            }
                        )
                    }

                    composable(
                        route = TirsalRoutes.GROUP_PERMISSIONS,
                        arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
                        val chat by viewModel.observeChat(chatId).collectAsStateWithLifecycle(initialValue = null)
                        val activeChat = chat ?: return@composable
                        val members by remember(chatId) {
                            viewModel.observeGroupMembers(chatId)
                        }.collectAsStateWithLifecycle(initialValue = emptyList())

                        GroupPermissionsScreen(
                            chat = activeChat,
                            members = members,
                            onBack = { navController.popBackStack() },
                            onToggleOnlyAdminsCanSend = { onlyAdmins ->
                                viewModel.updateGroupOnlyAdminsCanSend(activeChat.id, onlyAdmins)
                            },
                            onUpdateMember = viewModel::updateGroupMemberPermissions
                        )
                    }

                    composable(
                        route = TirsalRoutes.ACTIVE_CALL,
                        arguments = listOf(
                            navArgument("name") { type = NavType.StringType },
                            navArgument("colorHex") { type = NavType.LongType },
                            navArgument("isVideo") { type = NavType.BoolType },
                            navArgument("chatId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val name = backStackEntry.arguments?.getString("name") ?: "مكالمة"
                        val colorHex = backStackEntry.arguments?.getLong("colorHex") ?: 0xFF0B6E65L
                        val isVideo = backStackEntry.arguments?.getBoolean("isVideo") ?: false
                        val rawChatId = backStackEntry.arguments?.getString("chatId")
                        val chatId = if (rawChatId == "none") null else rawChatId

                        ActiveCallScreen(
                            contactName = name,
                            contactColorHex = colorHex,
                            initialIsVideo = isVideo,
                            onEndCall = { durationSecs, wasVideo ->
                                viewModel.recordCall(chatId, name, colorHex, wasVideo, durationSecs)
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAccountSwitcher) {
        AccountSwitcherSheet(
            activeAccount = account,
            allAccounts = allAccounts,
            onDismiss = { showAccountSwitcher = false },
            onUpdateBio = viewModel::updateBioStatus,
            onSwitchAccount = viewModel::switchAccount,
            onAddAccount = onRequestAddAccount,
            onSignOutCurrent = viewModel::signOutCurrentAccount
        )
    }
}
