package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val bioStatus: String = "متاح للتواصل المشفر",
    val avatarColorHex: Long = 0xFF0B6E65,
    val isSignedIn: Boolean = true,
    val lastActiveAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val ownerAccountId: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val bioStatus: String = "متاح",
    val avatarColorHex: Long = 0xFF0284C7,
    val photoUri: String? = null,
    val isSyncedFromDevice: Boolean = false,
    val isOnTarsal: Boolean = true,
    val invitedAt: Long? = null,
    val lastSyncedAt: Long? = null,
    val publicKeyFingerprint: String,
    val isBlocked: Boolean = false
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val ownerAccountId: String,
    val title: String,
    val subtitle: String = "",
    val isGroup: Boolean = false,
    val groupDescription: String = "",
    val isSecret: Boolean = false,
    val ephemeralDurationSeconds: Long = 0L, // 0 = disabled, >0 = auto-destruct timer
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val muteUntilMillis: Long = 0L,
    val customTone: String = "ندى",
    val customVibration: String = "افتراضي",
    val wallpaperId: String = "default",
    val customWallpaperUri: String? = null,
    val stealthReadOverride: Boolean? = null, // null = follow global setting
    val encryptionKeyBase64: String,
    val onlyAdminsCanSend: Boolean = false,
    val pinnedMessageText: String? = null,
    val lastMessagePreview: String = "",
    val lastMessageTimestamp: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val avatarColorHex: Long = 0xFF0B6E65
)

@Entity(tableName = "group_members")
data class GroupMemberEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val contactId: String,
    val displayName: String,
    val email: String = "",
    val role: String = "MEMBER", // OWNER, ADMIN, MEMBER
    val canEditGroupInfo: Boolean = false,
    val canDeleteMessages: Boolean = false,
    val canManageMembers: Boolean = false,
    val canManageAdmins: Boolean = false,
    val canPinMessages: Boolean = false,
    val canSendMedia: Boolean = true
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderAccountId: String,
    val senderName: String,
    val isFromMe: Boolean,
    val encryptedContent: String,
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null,
    val attachmentSizeBytes: Long = 0L,
    val replyToMessageId: String? = null,
    val replyToPreview: String? = null,
    val reactionsEncoded: String = "", // format: "❤️:1:true|👍:2:false"
    val isEdited: Boolean = false,
    val editedAt: Long? = null,
    val readStatus: String = "SENT", // SENT, DELIVERED, READ, HIDDEN
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null // non-null for secret ephemeral messages
)

@Entity(tableName = "status_stories")
data class StatusStoryEntity(
    @PrimaryKey val id: String,
    val ownerAccountId: String,
    val authorName: String,
    val isOwnStatus: Boolean = false,
    val authorColorHex: Long = 0xFF0B6E65,
    val textContent: String,
    val mediaUri: String? = null,
    val backgroundColorHex: Long = 0xFF0F4C46,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
    val isViewed: Boolean = false,
    val viewCount: Int = 0
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey val id: String,
    val ownerAccountId: String,
    val chatId: String? = null,
    val contactName: String,
    val contactColorHex: Long = 0xFF0284C7,
    val isVideo: Boolean,
    val direction: String = "OUTGOING", // OUTGOING, INCOMING, MISSED
    val durationSeconds: Long = 0L,
    val isEncrypted: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_messages")
data class SupportMessageEntity(
    @PrimaryKey val id: String,
    val ownerAccountId: String,
    val ticketCategory: String = "عام",
    val ticketStatus: String = "متاح 24/7",
    val senderIsAgent: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
