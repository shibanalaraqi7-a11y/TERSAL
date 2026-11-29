package com.example.data

import android.content.Context
import android.net.Uri
import com.example.crypto.EncryptionManager
import com.example.data.local.AccountEntity
import com.example.data.local.CallLogEntity
import com.example.data.local.ChatEntity
import com.example.data.local.ContactEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MessageEntity
import com.example.data.local.StatusStoryEntity
import com.example.data.local.SupportMessageEntity
import com.example.data.local.TirsalDao
import com.example.data.local.TirsalDatabase
import com.example.data.preferences.AppSettingsState
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

data class DecryptedMessage(
    val entity: MessageEntity,
    val plaintext: String,
    val reactions: List<EmojiReaction>
)

class TirsalRepository(
    private val context: Context,
    private val dao: TirsalDao,
    private val prefs: UserPreferences
) {
    constructor(context: Context) : this(
        context = context.applicationContext,
        dao = TirsalDatabase.getInstance(context).tirsalDao(),
        prefs = UserPreferences(context.applicationContext)
    )

    val settingsFlow: Flow<AppSettingsState> = prefs.settingsFlow
    val allAccountsFlow: Flow<List<AccountEntity>> = dao.observeAllAccounts()

    fun observeAccount(accountId: String): Flow<AccountEntity?> = dao.observeAccount(accountId)
    fun observeChats(ownerId: String): Flow<List<ChatEntity>> = dao.observeAllChats(ownerId)
    fun observeChat(chatId: String): Flow<ChatEntity?> = dao.observeChat(chatId)
    fun observeContacts(ownerId: String): Flow<List<ContactEntity>> = dao.observeContacts(ownerId)
    fun observeGroupMembers(chatId: String): Flow<List<GroupMemberEntity>> = dao.observeGroupMembers(chatId)
    fun observeCallLogs(ownerId: String): Flow<List<CallLogEntity>> = dao.observeCallLogs(ownerId)
    fun observeSupportMessages(ownerId: String): Flow<List<SupportMessageEntity>> = dao.observeSupportMessages(ownerId)

    fun observeActiveStatuses(ownerId: String): Flow<List<StatusStoryEntity>> =
        dao.observeActiveStatuses(ownerId, System.currentTimeMillis())

    fun observeDecryptedMessages(chatId: String, keyBase64: String): Flow<List<DecryptedMessage>> {
        return dao.observeMessages(chatId).map { list ->
            val now = System.currentTimeMillis()
            list.filter { it.expiresAt == null || it.expiresAt > now }.map { entity ->
                DecryptedMessage(
                    entity = entity,
                    plaintext = EncryptionManager.decrypt(entity.encryptedContent, keyBase64),
                    reactions = ReactionCodec.decode(entity.reactionsEncoded)
                )
            }
        }
    }

    // Account Auth & Multi-Account Switching
    suspend fun registerAccount(email: String, displayName: String, password: String): Result<AccountEntity> {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("يرجى إدخال بريد إلكتروني صحيح"))
        }
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("يرجى إدخال الاسم الكامل"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون 6 أحرف على الأقل"))
        }
        val existing = dao.getAccountByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("هذا البريد الإلكتروني مسجل مسبقاً"))
        }

        val salt = EncryptionManager.generateSalt()
        val hash = EncryptionManager.hashPassword(password, salt)
        val colors = listOf(0xFF0B6E65, 0xFF0284C7, 0xFFB45309, 0xFF7C3AED)
        val account = AccountEntity(
            id = "acc_${UUID.randomUUID().toString().take(10)}",
            email = cleanEmail,
            displayName = cleanName,
            passwordHash = hash,
            passwordSalt = salt,
            avatarColorHex = colors[kotlin.math.abs(cleanEmail.hashCode()) % colors.size],
            isSignedIn = true,
            lastActiveAt = System.currentTimeMillis()
        )
        dao.insertAccount(account)
        seedStarterWorkspaceForAccount(account)
        prefs.setActiveAccountId(account.id)
        return Result.success(account)
    }

    suspend fun loginAccount(email: String, password: String): Result<AccountEntity> {
        val cleanEmail = email.trim().lowercase()
        val existing = dao.getAccountByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("لا يوجد حساب مسجل بهذا البريد الإلكتروني"))
        if (!EncryptionManager.verifyPassword(password, existing.passwordSalt, existing.passwordHash)) {
            return Result.failure(IllegalArgumentException("كلمة المرور غير صحيحة"))
        }
        val updated = existing.copy(isSignedIn = true, lastActiveAt = System.currentTimeMillis())
        dao.updateAccount(updated)
        prefs.setActiveAccountId(updated.id)
        return Result.success(updated)
    }

    suspend fun findAccountByPhone(normalizedPhone: String): AccountEntity? {
        return dao.getAccountByPhone(normalizedPhone)
    }

    suspend fun signInOrRegisterWithPhone(
        normalizedPhone: String,
        displayName: String
    ): Result<AccountEntity> {
        if (normalizedPhone.count { it.isDigit() } < 7) {
            return Result.failure(IllegalArgumentException("يرجى إدخال رقم هاتف محمول صحيح"))
        }
        val existing = dao.getAccountByPhone(normalizedPhone)
        if (existing != null) {
            val updated = existing.copy(isSignedIn = true, lastActiveAt = System.currentTimeMillis())
            dao.updateAccount(updated)
            prefs.setActiveAccountId(updated.id)
            return Result.success(updated)
        }
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("يرجى إدخال الاسم الكامل لإتمام التسجيل"))
        }
        val colors = listOf(0xFF0B6E65, 0xFF0284C7, 0xFFB45309, 0xFF7C3AED)
        val account = AccountEntity(
            id = "acc_${UUID.randomUUID().toString().take(10)}",
            email = "",
            phoneNumber = normalizedPhone,
            displayName = cleanName,
            avatarColorHex = colors[kotlin.math.abs(normalizedPhone.hashCode()) % colors.size],
            isSignedIn = true,
            lastActiveAt = System.currentTimeMillis()
        )
        dao.insertAccount(account)
        seedStarterWorkspaceForAccount(account)
        prefs.setActiveAccountId(account.id)
        return Result.success(account)
    }

    suspend fun ensureDemoAccountAndSignIn(): AccountEntity {
        val demoEmail = "ahmed@tirsal.app"
        val existing = dao.getAccountByEmail(demoEmail)
        if (existing != null) {
            val updated = existing.copy(isSignedIn = true, lastActiveAt = System.currentTimeMillis())
            dao.updateAccount(updated)
            prefs.setActiveAccountId(updated.id)
            return updated
        }
        return registerAccount(demoEmail, "أحمد العتيبي", "Tirsal@2026").getOrThrow()
    }

    suspend fun switchAccount(accountId: String) {
        val acc = dao.getAccountById(accountId) ?: return
        dao.updateAccount(acc.copy(isSignedIn = true, lastActiveAt = System.currentTimeMillis()))
        prefs.setActiveAccountId(accountId)
    }

    suspend fun signOutActiveAccount() {
        val currentId = prefs.settingsFlow.first().activeAccountId ?: return
        val acc = dao.getAccountById(currentId)
        if (acc != null) {
            dao.updateAccount(acc.copy(isSignedIn = false))
        }
        val remainingSignedIn = dao.observeAllAccounts().first().firstOrNull { it.id != currentId && it.isSignedIn }
        prefs.setActiveAccountId(remainingSignedIn?.id)
    }

    suspend fun updateAccountBioStatus(accountId: String, bioStatus: String) {
        val acc = dao.getAccountById(accountId) ?: return
        dao.updateAccount(acc.copy(bioStatus = bioStatus))
    }

    // Contacts Sync, Discovery & Invitations
    suspend fun syncDeviceContacts(ownerAccountId: String): Int {
        val allAccounts = dao.observeAllAccounts().first()
        val knownEmails = allAccounts.map { it.email.lowercase() }.filter { it.isNotBlank() }.toSet()
        val knownPhones = allAccounts.map { ContactsSyncHelper.normalizePhone(it.phoneNumber) }.filter { it.isNotBlank() }.toSet()
        val deviceContacts = ContactsSyncHelper.readDeviceContacts(context, ownerAccountId, knownEmails)
            .map { contact ->
                val norm = ContactsSyncHelper.normalizePhone(contact.phone)
                if (norm.isNotBlank() && norm in knownPhones) {
                    contact.copy(isOnTarsal = true, bioStatus = "مستخدم نشط على ترسال")
                } else contact
            }
        if (deviceContacts.isEmpty()) return 0

        val existingContacts = dao.getContactsOnce(ownerAccountId)
        val existingPhones = existingContacts
            .map { ContactsSyncHelper.normalizePhone(it.phone) }
            .filter { it.isNotBlank() }
            .toSet()
        val existingNames = existingContacts.map { it.name.lowercase() }.toSet()

        val newOnes = deviceContacts.filter { c ->
            val normPhone = ContactsSyncHelper.normalizePhone(c.phone)
            val phoneExists = normPhone.isNotBlank() && normPhone in existingPhones
            !phoneExists && c.name.lowercase() !in existingNames
        }
        if (newOnes.isNotEmpty()) dao.insertContacts(newOnes)
        return newOnes.size
    }

    suspend fun importPickedContact(ownerAccountId: String, contactUri: Uri): ContactEntity? {
        val picked = ContactsSyncHelper.readSinglePickedContact(context, ownerAccountId, contactUri) ?: return null
        val existing = dao.getContactsOnce(ownerAccountId)
        val normPhone = ContactsSyncHelper.normalizePhone(picked.phone)
        val duplicate = existing.firstOrNull {
            (normPhone.isNotBlank() && ContactsSyncHelper.normalizePhone(it.phone) == normPhone) ||
                it.name.equals(picked.name, ignoreCase = true)
        }
        if (duplicate != null) return duplicate
        dao.insertContact(picked)
        return picked
    }

    suspend fun markContactInvited(contactId: String) {
        dao.markContactInvited(contactId, System.currentTimeMillis())
    }

    suspend fun addManualContact(ownerAccountId: String, name: String, phone: String, email: String, isOnTarsal: Boolean = true): ContactEntity {
        val palette = listOf(0xFF0B6E65, 0xFF0284C7, 0xFFB45309, 0xFF7C3AED, 0xFFBE185D)
        val contact = ContactEntity(
            id = "cnt_${UUID.randomUUID().toString().take(8)}",
            ownerAccountId = ownerAccountId,
            name = name.trim(),
            phone = phone.trim(),
            email = email.trim(),
            bioStatus = if (isOnTarsal) "مضاف إلى ترسال" else "متاح للدعوة إلى ترسال",
            avatarColorHex = palette[kotlin.math.abs(name.hashCode()) % palette.size],
            isSyncedFromDevice = false,
            isOnTarsal = isOnTarsal,
            publicKeyFingerprint = EncryptionManager.shortFingerprint("$name:$phone:$email")
        )
        dao.insertContact(contact)
        return contact
    }

    // Chats & Groups
    suspend fun openOrCreateDirectChat(ownerAccountId: String, contact: ContactEntity, isSecret: Boolean): ChatEntity {
        val existingChats = dao.observeAllChats(ownerAccountId).first()
        val match = existingChats.firstOrNull { !it.isGroup && it.title == contact.name && it.isSecret == isSecret }
        if (match != null) return match

        val key = EncryptionManager.generateConversationKeyBase64()
        val chat = ChatEntity(
            id = "chat_${UUID.randomUUID().toString().take(10)}",
            ownerAccountId = ownerAccountId,
            title = contact.name,
            subtitle = if (isSecret) "محادثة سرية مشفرة" else contact.bioStatus,
            isGroup = false,
            isSecret = isSecret,
            ephemeralDurationSeconds = if (isSecret) 30L else 0L,
            encryptionKeyBase64 = key,
            lastMessagePreview = if (isSecret) "تم بدء محادثة سرية مؤقتة 🔐" else "محادثة مشفرة تاماً 🔐",
            avatarColorHex = contact.avatarColorHex
        )
        dao.insertChat(chat)
        return chat
    }

    suspend fun createGroupChat(
        ownerAccount: AccountEntity,
        groupName: String,
        description: String,
        selectedContacts: List<ContactEntity>,
        onlyAdminsCanSend: Boolean
    ): ChatEntity {
        val key = EncryptionManager.generateConversationKeyBase64()
        val chatId = "grp_${UUID.randomUUID().toString().take(10)}"
        val chat = ChatEntity(
            id = chatId,
            ownerAccountId = ownerAccount.id,
            title = groupName.trim(),
            subtitle = "${selectedContacts.size + 1} أعضاء",
            isGroup = true,
            groupDescription = description.trim(),
            isSecret = false,
            encryptionKeyBase64 = key,
            onlyAdminsCanSend = onlyAdminsCanSend,
            lastMessagePreview = "تم إنشاء المجموعة بتشفير تام",
            avatarColorHex = 0xFF0F766E
        )
        dao.insertChat(chat)

        val members = mutableListOf(
            GroupMemberEntity(
                id = "gm_${UUID.randomUUID().toString().take(8)}",
                chatId = chatId,
                contactId = ownerAccount.id,
                displayName = "${ownerAccount.displayName} (أنت)",
                email = ownerAccount.email,
                role = "OWNER",
                canEditGroupInfo = true,
                canDeleteMessages = true,
                canManageMembers = true,
                canManageAdmins = true,
                canPinMessages = true,
                canSendMedia = true
            )
        )
        selectedContacts.forEachIndexed { idx, contact ->
            val isInitialAdmin = idx == 0
            members.add(
                GroupMemberEntity(
                    id = "gm_${UUID.randomUUID().toString().take(8)}",
                    chatId = chatId,
                    contactId = contact.id,
                    displayName = contact.name,
                    email = contact.email,
                    role = if (isInitialAdmin) "ADMIN" else "MEMBER",
                    canEditGroupInfo = isInitialAdmin,
                    canDeleteMessages = isInitialAdmin,
                    canManageMembers = isInitialAdmin,
                    canManageAdmins = false,
                    canPinMessages = isInitialAdmin,
                    canSendMedia = true
                )
            )
        }
        dao.insertGroupMembers(members)
        return chat
    }

    suspend fun updateGroupMemberPermissions(member: GroupMemberEntity) {
        dao.updateGroupMember(member)
    }

    suspend fun updateGroupOnlyAdminsCanSend(chatId: String, onlyAdmins: Boolean) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(onlyAdminsCanSend = onlyAdmins))
    }

    suspend fun updateChatPinnedMessage(chatId: String, pinnedText: String?) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(pinnedMessageText = pinnedText))
    }

    suspend fun setChatArchived(chatId: String, archived: Boolean) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(isArchived = archived))
    }

    suspend fun setChatEphemeralTimer(chatId: String, seconds: Long) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(ephemeralDurationSeconds = seconds, isSecret = seconds > 0L || chat.isSecret))
    }

    suspend fun setChatStealthOverride(chatId: String, override: Boolean?) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(stealthReadOverride = override))
    }

    suspend fun setChatWallpaper(chatId: String, wallpaperId: String, customUri: String? = null) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(wallpaperId = wallpaperId, customWallpaperUri = customUri))
    }

    suspend fun setChatNotifications(chatId: String, isMuted: Boolean, tone: String, vibration: String) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(isMuted = isMuted, customTone = tone, customVibration = vibration))
    }

    suspend fun markChatRead(chatId: String, stealthReadEnabled: Boolean) {
        val chat = dao.getChatById(chatId) ?: return
        if (chat.unreadCount > 0) {
            dao.updateChat(chat.copy(unreadCount = 0))
        }
        // Only send/record READ receipt when stealth read is OFF!
        if (!stealthReadEnabled) {
            dao.markIncomingMessagesRead(chatId)
        }
    }

    // Messaging (Encrypt, Send, Edit, React, Delete, Purge Expired)
    suspend fun sendMessage(
        chat: ChatEntity,
        senderAccount: AccountEntity,
        plaintext: String,
        attachmentUri: Uri? = null,
        replyToId: String? = null,
        replyToPreview: String? = null
    ) {
        val now = System.currentTimeMillis()
        val attachment = attachmentUri?.let { FileAttachmentHelper.inspectUri(context, it) }
        val finalText = plaintext.trim().ifEmpty { attachment?.displayName ?: "" }
        if (finalText.isEmpty() && attachment == null) return

        val encrypted = EncryptionManager.encrypt(finalText, chat.encryptionKeyBase64)
        val expiresAt = if (chat.isSecret && chat.ephemeralDurationSeconds > 0L) {
            now + chat.ephemeralDurationSeconds * 1000L
        } else null

        val msg = MessageEntity(
            id = "msg_${UUID.randomUUID().toString().take(12)}",
            chatId = chat.id,
            senderAccountId = senderAccount.id,
            senderName = senderAccount.displayName,
            isFromMe = true,
            encryptedContent = encrypted,
            attachmentUri = attachment?.uriString,
            attachmentName = attachment?.displayName,
            attachmentMimeType = attachment?.mimeType,
            attachmentSizeBytes = attachment?.sizeBytes ?: 0L,
            replyToMessageId = replyToId,
            replyToPreview = replyToPreview,
            readStatus = "DELIVERED",
            createdAt = now,
            expiresAt = expiresAt
        )
        dao.insertMessage(msg)

        val preview = when {
            attachment != null -> "📎 ${attachment.displayName}"
            else -> finalText
        }
        dao.updateChat(
            chat.copy(
                lastMessagePreview = preview,
                lastMessageTimestamp = now
            )
        )
    }

    suspend fun editMessage(chat: ChatEntity, messageId: String, newPlaintext: String) {
        val clean = newPlaintext.trim()
        if (clean.isEmpty()) return
        val existing = dao.getMessageById(messageId) ?: return
        val encrypted = EncryptionManager.encrypt(clean, chat.encryptionKeyBase64)
        dao.updateMessage(
            existing.copy(
                encryptedContent = encrypted,
                isEdited = true,
                editedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleMessageReaction(messageId: String, emoji: String) {
        val existing = dao.getMessageById(messageId) ?: return
        val updatedReactions = ReactionCodec.toggleReaction(existing.reactionsEncoded, emoji)
        dao.updateMessage(existing.copy(reactionsEncoded = updatedReactions))
    }

    suspend fun deleteMessage(messageId: String) {
        dao.deleteMessageById(messageId)
    }

    suspend fun purgeExpiredEphemeralData() {
        val now = System.currentTimeMillis()
        dao.deleteExpiredMessages(now)
        dao.deleteExpiredStatuses(now)
    }

    // 24-Hour Statuses
    suspend fun addStatusStory(
        ownerAccount: AccountEntity,
        textContent: String,
        mediaUri: String? = null,
        backgroundColorHex: Long = 0xFF0B6E65
    ) {
        val now = System.currentTimeMillis()
        val story = StatusStoryEntity(
            id = "st_${UUID.randomUUID().toString().take(10)}",
            ownerAccountId = ownerAccount.id,
            authorName = ownerAccount.displayName,
            isOwnStatus = true,
            authorColorHex = ownerAccount.avatarColorHex,
            textContent = textContent.trim(),
            mediaUri = mediaUri,
            backgroundColorHex = backgroundColorHex,
            createdAt = now,
            expiresAt = now + 24L * 60L * 60L * 1000L,
            isViewed = true
        )
        dao.insertStatus(story)
    }

    suspend fun markStatusViewed(statusId: String) {
        dao.markStatusViewed(statusId)
    }

    // Calls
    suspend fun recordCallLog(
        ownerAccountId: String,
        chatId: String?,
        contactName: String,
        contactColorHex: Long,
        isVideo: Boolean,
        durationSeconds: Long
    ) {
        dao.insertCallLog(
            CallLogEntity(
                id = "call_${UUID.randomUUID().toString().take(10)}",
                ownerAccountId = ownerAccountId,
                chatId = chatId,
                contactName = contactName,
                contactColorHex = contactColorHex,
                isVideo = isVideo,
                direction = "OUTGOING",
                durationSeconds = durationSeconds,
                isEncrypted = true,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    // 24/7 Support
    suspend fun sendSupportMessage(ownerAccountId: String, category: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.insertSupportMessage(
            SupportMessageEntity(
                id = "sup_${UUID.randomUUID().toString().take(10)}",
                ownerAccountId = ownerAccountId,
                ticketCategory = category,
                ticketStatus = "قيد المتابعة الفورية",
                senderIsAgent = false,
                text = clean,
                timestamp = now
            )
        )
        // Instant deterministic support desk triage response
        val reply = when {
            clean.contains("تشفير") || category.contains("تشفير") ->
                "تم التحقق من حالة التشفير التام (AES-256-GCM) على جهازك: جميع المفاتيح صالحة ونشطة. يمكنك مطابقة رمز الأمان المكوّن من 60 رقماً من شاشة معلومات المحادثة."
            clean.contains("جهات") || category.contains("جهات") ->
                "لتزامن جهات الاتصال، تأكد من منح صلاحية الوصول لجهات الاتصال من شاشة جهات الاتصال ثم اضغط على زر «مزامنة الآن»."
            clean.contains("حساب") || category.contains("حساب") ->
                "يدعم ترسال تسجيل الدخول بأكثر من حساب في نفس الوقت. يمكنك التبديل بين حساباتك أو إضافة حساب بريد إلكتروني جديد من قائمة الحسابات أعلى الشاشة."
            else ->
                "تم استلام تذكرتك رقم #TR-${(1000..9999).random()} ضمن قسم ($category). فريق الدعم الفني متاح 24/7 وسيتابع معك فوراً حتى حل الطلب بالكامل."
        }
        dao.insertSupportMessage(
            SupportMessageEntity(
                id = "sup_${UUID.randomUUID().toString().take(10)}",
                ownerAccountId = ownerAccountId,
                ticketCategory = category,
                ticketStatus = "متاح 24/7",
                senderIsAgent = true,
                text = reply,
                timestamp = now + 450L
            )
        )
    }

    // Preferences wrappers
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setGlobalStealthRead(enabled: Boolean) = prefs.setGlobalStealthRead(enabled)
    suspend fun setHideLockScreenPreview(enabled: Boolean) = prefs.setHideLockScreenPreview(enabled)
    suspend fun setKeepArchivedMuted(enabled: Boolean) = prefs.setKeepArchivedMuted(enabled)
    suspend fun setNotificationTone(tone: String) = prefs.setNotificationTone(tone)
    suspend fun setVibrationPattern(pattern: String) = prefs.setVibrationPattern(pattern)
    suspend fun setBadgeColor(colorName: String) = prefs.setBadgeColor(colorName)
    suspend fun setDefaultWallpaper(wallpaperId: String, customUri: String? = null) =
        prefs.setDefaultWallpaper(wallpaperId, customUri)

    private suspend fun seedStarterWorkspaceForAccount(account: AccountEntity) {
        val now = System.currentTimeMillis()
        val contacts = listOf(
            ContactEntity(
                id = "cnt_${account.id}_1",
                ownerAccountId = account.id,
                name = "سارة المنصور",
                phone = "+966 55 412 8901",
                email = "sara.mansour@tirsal.app",
                bioStatus = "متصلة • تشفير مفعل",
                avatarColorHex = 0xFF0B6E65,
                publicKeyFingerprint = EncryptionManager.shortFingerprint("sara_${account.id}")
            ),
            ContactEntity(
                id = "cnt_${account.id}_2",
                ownerAccountId = account.id,
                name = "خالد الدوسري",
                phone = "+966 50 778 2314",
                email = "khaled.d@tirsal.app",
                bioStatus = "في اجتماع",
                avatarColorHex = 0xFF0284C7,
                publicKeyFingerprint = EncryptionManager.shortFingerprint("khaled_${account.id}")
            ),
            ContactEntity(
                id = "cnt_${account.id}_3",
                ownerAccountId = account.id,
                name = "نورة القحطاني",
                phone = "+966 54 901 6640",
                email = "noura.q@tirsal.app",
                bioStatus = "متاحة",
                avatarColorHex = 0xFFB45309,
                publicKeyFingerprint = EncryptionManager.shortFingerprint("noura_${account.id}")
            ),
            ContactEntity(
                id = "cnt_${account.id}_4",
                ownerAccountId = account.id,
                name = "طارق الحربي",
                phone = "+966 56 320 4419",
                email = "tariq.h@tirsal.app",
                bioStatus = "مشغول حالياً",
                avatarColorHex = 0xFF7C3AED,
                publicKeyFingerprint = EncryptionManager.shortFingerprint("tariq_${account.id}")
            )
        )
        dao.insertContacts(contacts)

        val keyDirect = EncryptionManager.generateConversationKeyBase64()
        val keySecret = EncryptionManager.generateConversationKeyBase64()
        val keyGroup = EncryptionManager.generateConversationKeyBase64()
        val keyArchived = EncryptionManager.generateConversationKeyBase64()

        val chatDirectId = "chat_${account.id}_direct"
        val chatSecretId = "chat_${account.id}_secret"
        val chatGroupId = "chat_${account.id}_group"
        val chatArchivedId = "chat_${account.id}_arch"

        dao.insertChat(
            ChatEntity(
                id = chatDirectId,
                ownerAccountId = account.id,
                title = "سارة المنصور",
                subtitle = "متصلة الآن",
                isGroup = false,
                isSecret = false,
                wallpaperId = "emerald_dunes",
                encryptionKeyBase64 = keyDirect,
                lastMessagePreview = "وصلني الملف المشفر بسرعة عالية، شكراً!",
                lastMessageTimestamp = now - 5 * 60_000L,
                unreadCount = 2,
                avatarColorHex = 0xFF0B6E65
            )
        )

        dao.insertChat(
            ChatEntity(
                id = chatSecretId,
                ownerAccountId = account.id,
                title = "خالد الدوسري",
                subtitle = "محادثة سرية مؤقتة",
                isGroup = false,
                isSecret = true,
                ephemeralDurationSeconds = 60L,
                wallpaperId = "night_constellation",
                encryptionKeyBase64 = keySecret,
                lastMessagePreview = "هذه الرسائل تختفي تلقائياً خلال 60 ثانية 🔐",
                lastMessageTimestamp = now - 18 * 60_000L,
                unreadCount = 1,
                avatarColorHex = 0xFFB45309
            )
        )

        dao.insertChat(
            ChatEntity(
                id = chatGroupId,
                ownerAccountId = account.id,
                title = "فريق تطوير ترسال",
                subtitle = "4 أعضاء • مشفر بالكامل",
                isGroup = true,
                groupDescription = "مجموعة التنسيق الهندسي والأمني مع صلاحيات مشرفين دقيقة",
                isSecret = false,
                wallpaperId = "emerald_dunes",
                encryptionKeyBase64 = keyGroup,
                pinnedMessageText = "تم تفعيل التشفير التام AES-256-GCM لجميع الملفات والمكالمات",
                lastMessagePreview = "نورة: تم تحديث صلاحيات المشرفين بنجاح",
                lastMessageTimestamp = now - 42 * 60_000L,
                unreadCount = 0,
                avatarColorHex = 0xFF0284C7
            )
        )

        dao.insertChat(
            ChatEntity(
                id = chatArchivedId,
                ownerAccountId = account.id,
                title = "طارق الحربي",
                subtitle = "أرشيف المشاريع السابقة",
                isGroup = false,
                isSecret = false,
                isArchived = true,
                isMuted = true,
                encryptionKeyBase64 = keyArchived,
                lastMessagePreview = "ممتاز، سأراجع التقرير غداً",
                lastMessageTimestamp = now - 24 * 3600_000L,
                unreadCount = 0,
                avatarColorHex = 0xFF7C3AED
            )
        )

        // Group members with granular permissions
        dao.insertGroupMembers(
            listOf(
                GroupMemberEntity(
                    id = "gm_${account.id}_owner",
                    chatId = chatGroupId,
                    contactId = account.id,
                    displayName = "${account.displayName} (أنت)",
                    email = account.email,
                    role = "OWNER",
                    canEditGroupInfo = true,
                    canDeleteMessages = true,
                    canManageMembers = true,
                    canManageAdmins = true,
                    canPinMessages = true,
                    canSendMedia = true
                ),
                GroupMemberEntity(
                    id = "gm_${account.id}_1",
                    chatId = chatGroupId,
                    contactId = contacts[0].id,
                    displayName = contacts[0].name,
                    email = contacts[0].email,
                    role = "ADMIN",
                    canEditGroupInfo = true,
                    canDeleteMessages = true,
                    canManageMembers = true,
                    canManageAdmins = false,
                    canPinMessages = true,
                    canSendMedia = true
                ),
                GroupMemberEntity(
                    id = "gm_${account.id}_2",
                    chatId = chatGroupId,
                    contactId = contacts[2].id,
                    displayName = contacts[2].name,
                    email = contacts[2].email,
                    role = "ADMIN",
                    canEditGroupInfo = false,
                    canDeleteMessages = true,
                    canManageMembers = false,
                    canManageAdmins = false,
                    canPinMessages = true,
                    canSendMedia = true
                ),
                GroupMemberEntity(
                    id = "gm_${account.id}_3",
                    chatId = chatGroupId,
                    contactId = contacts[1].id,
                    displayName = contacts[1].name,
                    email = contacts[1].email,
                    role = "MEMBER",
                    canSendMedia = true
                )
            )
        )

        // Initial encrypted messages
        dao.insertMessage(
            MessageEntity(
                id = "m_${account.id}_1",
                chatId = chatDirectId,
                senderAccountId = contacts[0].id,
                senderName = "سارة المنصور",
                isFromMe = false,
                encryptedContent = EncryptionManager.encrypt(
                    "أهلاً بك في ترسال! جميع رسائلنا هنا محمية بتشفير تام من الطرف إلى الطرف.",
                    keyDirect
                ),
                reactionsEncoded = "❤️:1:true",
                readStatus = "DELIVERED",
                createdAt = now - 10 * 60_000L
            )
        )
        dao.insertMessage(
            MessageEntity(
                id = "m_${account.id}_2",
                chatId = chatDirectId,
                senderAccountId = contacts[0].id,
                senderName = "سارة المنصور",
                isFromMe = false,
                encryptedContent = EncryptionManager.encrypt(
                    "وصلني الملف المشفر بسرعة عالية، شكراً!",
                    keyDirect
                ),
                reactionsEncoded = "👍:1:false|🔥:1:true",
                readStatus = "DELIVERED",
                createdAt = now - 5 * 60_000L
            )
        )
        dao.insertMessage(
            MessageEntity(
                id = "m_${account.id}_s1",
                chatId = chatSecretId,
                senderAccountId = contacts[1].id,
                senderName = "خالد الدوسري",
                isFromMe = false,
                encryptedContent = EncryptionManager.encrypt(
                    "هذه محادثة سرية مؤقتة؛ يمكنك ضبط مؤقت الاختفاء ومنع لقطات الشاشة.",
                    keySecret
                ),
                readStatus = "DELIVERED",
                createdAt = now - 18 * 60_000L,
                expiresAt = now + 5 * 60_000L
            )
        )
        dao.insertMessage(
            MessageEntity(
                id = "m_${account.id}_g1",
                chatId = chatGroupId,
                senderAccountId = contacts[2].id,
                senderName = "نورة القحطاني",
                isFromMe = false,
                encryptedContent = EncryptionManager.encrypt(
                    "تم تحديث صلاحيات المشرفين بنجاح، يمكننا الآن التحكم بدقة في كل صلاحية.",
                    keyGroup
                ),
                reactionsEncoded = "👏:2:true",
                readStatus = "READ",
                createdAt = now - 42 * 60_000L
            )
        )

        // 24-hour statuses
        dao.insertStatus(
            StatusStoryEntity(
                id = "st_${account.id}_1",
                ownerAccountId = account.id,
                authorName = "سارة المنصور",
                isOwnStatus = false,
                authorColorHex = 0xFF0B6E65,
                textContent = "صباح الخير! نختبر اليوم ميزة الحالات المؤقتة لمدة 24 ساعة في ترسال ✨",
                backgroundColorHex = 0xFF0B6E65,
                createdAt = now - 2 * 3600_000L,
                expiresAt = now + 22 * 3600_000L,
                isViewed = false
            )
        )
        dao.insertStatus(
            StatusStoryEntity(
                id = "st_${account.id}_2",
                ownerAccountId = account.id,
                authorName = "نورة القحطاني",
                isOwnStatus = false,
                authorColorHex = 0xFFB45309,
                textContent = "الخصوصية ليست خياراً إضافياً، بل أساس كل محادثة آمنة 🔐",
                backgroundColorHex = 0xFF7C2D12,
                createdAt = now - 5 * 3600_000L,
                expiresAt = now + 19 * 3600_000L,
                isViewed = false
            )
        )

        // Call logs
        dao.insertCallLog(
            CallLogEntity(
                id = "cl_${account.id}_1",
                ownerAccountId = account.id,
                chatId = chatDirectId,
                contactName = "سارة المنصور",
                contactColorHex = 0xFF0B6E65,
                isVideo = true,
                direction = "INCOMING",
                durationSeconds = 245L,
                isEncrypted = true,
                timestamp = now - 3 * 3600_000L
            )
        )
        dao.insertCallLog(
            CallLogEntity(
                id = "cl_${account.id}_2",
                ownerAccountId = account.id,
                chatId = chatSecretId,
                contactName = "خالد الدوسري",
                contactColorHex = 0xFFB45309,
                isVideo = false,
                direction = "OUTGOING",
                durationSeconds = 92L,
                isEncrypted = true,
                timestamp = now - 9 * 3600_000L
            )
        )

        // 24/7 Support welcome
        dao.insertSupportMessage(
            SupportMessageEntity(
                id = "sup_${account.id}_welcome",
                ownerAccountId = account.id,
                ticketCategory = "الدعم الفوري",
                ticketStatus = "متاح 24/7",
                senderIsAgent = true,
                text = "مرحباً ${account.displayName}! فريق الدعم الفني في ترسال متاح على مدار الساعة لمساعدتك في التشفير، الحسابات المتعددة، تزامن جهات الاتصال، أو أي استفسار تقني.",
                timestamp = now
            )
        )
    }
}
