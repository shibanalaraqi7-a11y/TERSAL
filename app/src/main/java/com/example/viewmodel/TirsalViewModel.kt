package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DecryptedMessage
import com.example.data.TirsalNotificationHelper
import com.example.data.TirsalRepository
import com.example.data.local.AccountEntity
import com.example.data.local.CallLogEntity
import com.example.data.local.ChatEntity
import com.example.data.local.ContactEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.StatusStoryEntity
import com.example.data.local.SupportMessageEntity
import com.example.data.preferences.AppSettingsState
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PhoneOtpUiState(
    val pendingPhone: String? = null,
    val generatedCode: String? = null,
    val isNewUser: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class TirsalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TirsalRepository(application)

    val settings: StateFlow<AppSettingsState> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    val allAccounts: StateFlow<List<AccountEntity>> = repository.allAccountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccount: StateFlow<AccountEntity?> = settings
        .flatMapLatest { prefs ->
            val id = prefs.activeAccountId
            if (id.isNullOrBlank()) flowOf(null) else repository.observeAccount(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allChats: StateFlow<List<ChatEntity>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else repository.observeChats(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<ContactEntity>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else repository.observeContacts(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeStatuses: StateFlow<List<StatusStoryEntity>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else repository.observeActiveStatuses(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else repository.observeCallLogs(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supportMessages: StateFlow<List<SupportMessageEntity>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else repository.observeSupportMessages(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage

    private val _isSyncingContacts = MutableStateFlow(false)
    val isSyncingContacts: StateFlow<Boolean> = _isSyncingContacts

    private val _phoneOtpState = MutableStateFlow(PhoneOtpUiState())
    val phoneOtpState: StateFlow<PhoneOtpUiState> = _phoneOtpState

    init {
        // Periodic background ticker to purge expired secret messages and 24-hour statuses
        viewModelScope.launch {
            while (isActive) {
                repository.purgeExpiredEphemeralData()
                delay(2000L)
            }
        }
    }

    fun clearBanner() {
        _statusBannerMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun registerWithEmail(email: String, displayName: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authError.value = null
            val res = repository.registerAccount(email, displayName, password)
            res.onSuccess {
                _statusBannerMessage.value = "مرحباً ${it.displayName}! تم إنشاء حسابك المشفر بنجاح"
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "تعذر إنشاء الحساب"
            }
        }
    }

    fun loginWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authError.value = null
            val res = repository.loginAccount(email, password)
            res.onSuccess {
                _statusBannerMessage.value = "تم تسجيل الدخول بحساب ${it.displayName}"
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "تعذر تسجيل الدخول"
            }
        }
    }

    fun requestPhoneOtp(countryCode: String, rawPhone: String) {
        viewModelScope.launch {
            _authError.value = null
            val digits = rawPhone.filter { it.isDigit() }.trimStart('0')
            if (digits.length < 7) {
                _authError.value = "يرجى إدخال رقم هاتف محمول صحيح"
                return@launch
            }
            val normalized = com.example.data.ContactsSyncHelper.normalizePhone("$countryCode$digits")
            val existing = repository.findAccountByPhone(normalized)
            val code = (100000..999999).random().toString()
            _phoneOtpState.value = PhoneOtpUiState(
                pendingPhone = normalized,
                generatedCode = code,
                isNewUser = existing == null
            )
        }
    }

    fun verifyPhoneOtp(otpInput: String, displayName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authError.value = null
            val state = _phoneOtpState.value
            val phone = state.pendingPhone ?: return@launch
            if (otpInput.trim() != state.generatedCode) {
                _authError.value = "رمز التحقق غير صحيح، يرجى التأكد من الرمز"
                return@launch
            }
            val res = repository.signInOrRegisterWithPhone(phone, displayName)
            res.onSuccess { acc ->
                _phoneOtpState.value = PhoneOtpUiState()
                _statusBannerMessage.value = "مرحباً ${acc.displayName}! تم تسجيل الدخول برقم الجوال بنجاح"
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "تعذر تسجيل الدخول برقم الجوال"
            }
        }
    }

    fun resetPhoneOtp() {
        _authError.value = null
        _phoneOtpState.value = PhoneOtpUiState()
    }

    fun enterDemoWorkspace(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authError.value = null
            repository.ensureDemoAccountAndSignIn()
            onSuccess()
        }
    }

    fun switchAccount(accountId: String) {
        viewModelScope.launch {
            repository.switchAccount(accountId)
            _statusBannerMessage.value = "تم التبديل إلى الحساب بنجاح"
        }
    }

    fun signOutCurrentAccount() {
        viewModelScope.launch {
            repository.signOutActiveAccount()
        }
    }

    fun updateBioStatus(newBio: String) {
        val accId = activeAccount.value?.id ?: return
        viewModelScope.launch {
            repository.updateAccountBioStatus(accId, newBio)
            _statusBannerMessage.value = "تم تحديث حالتك"
        }
    }

    fun observeChat(chatId: String): Flow<ChatEntity?> = repository.observeChat(chatId)

    fun observeChatMessages(chatId: String, keyBase64: String): Flow<List<DecryptedMessage>> =
        repository.observeDecryptedMessages(chatId, keyBase64)

    fun observeGroupMembers(chatId: String): Flow<List<GroupMemberEntity>> =
        repository.observeGroupMembers(chatId)

    fun markChatOpened(chat: ChatEntity) {
        viewModelScope.launch {
            val stealth = chat.stealthReadOverride ?: settings.value.globalStealthRead
            repository.markChatRead(chat.id, stealthReadEnabled = stealth)
        }
    }

    fun sendMessage(
        chat: ChatEntity,
        text: String,
        attachmentUri: Uri? = null,
        replyToId: String? = null,
        replyToPreview: String? = null
    ) {
        val sender = activeAccount.value ?: return
        viewModelScope.launch {
            repository.sendMessage(chat, sender, text, attachmentUri, replyToId, replyToPreview)
        }
    }

    fun editMessage(chat: ChatEntity, messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(chat, messageId, newText)
        }
    }

    fun toggleReaction(messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleMessageReaction(messageId, emoji)
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(messageId)
        }
    }

    fun setChatArchived(chatId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setChatArchived(chatId, archived)
            _statusBannerMessage.value = if (archived) "تمت أرشفة المحادثة" else "تمت استعادة المحادثة من الأرشيف"
        }
    }

    fun setChatEphemeralTimer(chatId: String, seconds: Long) {
        viewModelScope.launch {
            repository.setChatEphemeralTimer(chatId, seconds)
            _statusBannerMessage.value = if (seconds > 0) "تم ضبط الاختفاء التلقائي للرسائل" else "تم إيقاف مؤقت الاختفاء"
        }
    }

    fun setChatStealthOverride(chatId: String, stealth: Boolean?) {
        viewModelScope.launch {
            repository.setChatStealthOverride(chatId, stealth)
        }
    }

    fun setChatWallpaper(chatId: String, wallpaperId: String, customUri: String? = null) {
        viewModelScope.launch {
            repository.setChatWallpaper(chatId, wallpaperId, customUri)
            _statusBannerMessage.value = "تم تحديث خلفية الدردشة"
        }
    }

    fun setChatNotifications(chatId: String, isMuted: Boolean, tone: String, vibration: String) {
        viewModelScope.launch {
            repository.setChatNotifications(chatId, isMuted, tone, vibration)
        }
    }

    fun openOrCreateChatWithContact(contact: ContactEntity, isSecret: Boolean, onOpened: (String) -> Unit) {
        val accId = activeAccount.value?.id ?: return
        viewModelScope.launch {
            val chat = repository.openOrCreateDirectChat(accId, contact, isSecret)
            onOpened(chat.id)
        }
    }

    fun createGroup(
        name: String,
        description: String,
        selectedContacts: List<ContactEntity>,
        onlyAdminsCanSend: Boolean,
        onCreated: (String) -> Unit
    ) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            val chat = repository.createGroupChat(acc, name, description, selectedContacts, onlyAdminsCanSend)
            _statusBannerMessage.value = "تم إنشاء مجموعة «${chat.title}»"
            onCreated(chat.id)
        }
    }

    fun updateGroupMemberPermissions(member: GroupMemberEntity) {
        viewModelScope.launch {
            repository.updateGroupMemberPermissions(member)
        }
    }

    fun updateGroupOnlyAdminsCanSend(chatId: String, onlyAdmins: Boolean) {
        viewModelScope.launch {
            repository.updateGroupOnlyAdminsCanSend(chatId, onlyAdmins)
        }
    }

    fun updatePinnedMessage(chatId: String, text: String?) {
        viewModelScope.launch {
            repository.updateChatPinnedMessage(chatId, text)
        }
    }

    fun syncDeviceContacts() {
        val accId = activeAccount.value?.id ?: return
        viewModelScope.launch {
            _isSyncingContacts.value = true
            try {
                val added = repository.syncDeviceContacts(accId)
                _statusBannerMessage.value = if (added > 0) {
                    "تمت مزامنة $added جهة اتصال جديدة من الجهاز بنجاح"
                } else {
                    "جهات الاتصال محدثة بالكامل"
                }
            } finally {
                _isSyncingContacts.value = false
            }
        }
    }

    fun importPickedContact(uri: Uri) {
        val accId = activeAccount.value?.id ?: return
        viewModelScope.launch {
            val contact = repository.importPickedContact(accId, uri)
            _statusBannerMessage.value = if (contact != null) {
                "تم استيراد ${contact.name} من جهات الاتصال"
            } else {
                "تعذر قراءة بيانات جهة الاتصال المختارة"
            }
        }
    }

    fun markContactInvited(contact: ContactEntity) {
        viewModelScope.launch {
            repository.markContactInvited(contact.id)
            _statusBannerMessage.value = "تم إرسال دعوة ترسال إلى ${contact.name}"
        }
    }

    fun addManualContact(name: String, phone: String, email: String, isOnTarsal: Boolean = true) {
        val accId = activeAccount.value?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addManualContact(accId, name, phone, email, isOnTarsal)
            _statusBannerMessage.value = "تمت إضافة $name إلى جهات الاتصال"
        }
    }

    fun publishStatusStory(text: String, mediaUri: String?, bgColorHex: Long) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            repository.addStatusStory(acc, text, mediaUri, bgColorHex)
            _statusBannerMessage.value = "تم نشر حالتك لمدة 24 ساعة"
        }
    }

    fun markStatusViewed(statusId: String) {
        viewModelScope.launch {
            repository.markStatusViewed(statusId)
        }
    }

    fun recordCall(chatId: String?, contactName: String, colorHex: Long, isVideo: Boolean, durationSeconds: Long) {
        val accId = activeAccount.value?.id ?: return
        viewModelScope.launch {
            repository.recordCallLog(accId, chatId, contactName, colorHex, isVideo, durationSeconds)
        }
    }

    fun sendSupportMessage(category: String, text: String) {
        val accId = activeAccount.value?.id ?: return
        viewModelScope.launch {
            repository.sendSupportMessage(accId, category, text)
        }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun toggleDarkThemeQuick() {
        val next = when (settings.value.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            else -> ThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setGlobalStealthRead(enabled: Boolean) = viewModelScope.launch { repository.setGlobalStealthRead(enabled) }
    fun setHideLockScreenPreview(enabled: Boolean) = viewModelScope.launch { repository.setHideLockScreenPreview(enabled) }
    fun setKeepArchivedMuted(enabled: Boolean) = viewModelScope.launch { repository.setKeepArchivedMuted(enabled) }
    fun setNotificationTone(tone: String) = viewModelScope.launch { repository.setNotificationTone(tone) }
    fun setVibrationPattern(pattern: String) {
        viewModelScope.launch {
            repository.setVibrationPattern(pattern)
            TirsalNotificationHelper.previewVibration(getApplication(), pattern)
        }
    }

    fun setBadgeColor(colorName: String) = viewModelScope.launch { repository.setBadgeColor(colorName) }
    fun setDefaultWallpaper(id: String, customUri: String? = null) =
        viewModelScope.launch { repository.setDefaultWallpaper(id, customUri) }

    fun triggerTestNotification() {
        val s = settings.value
        TirsalNotificationHelper.sendTestNotification(
            context = getApplication(),
            toneName = s.notificationTone,
            hidePreview = s.hideLockScreenPreview,
            vibrationPattern = s.vibrationPattern
        )
    }
}
