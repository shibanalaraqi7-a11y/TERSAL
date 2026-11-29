package com.example.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.ContactsContract
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.crypto.EncryptionManager
import com.example.data.local.ContactEntity
import java.util.UUID

data class EmojiReaction(
    val emoji: String,
    val count: Int,
    val reactedByMe: Boolean
)

object ReactionCodec {
    fun decode(encoded: String): List<EmojiReaction> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split("|").mapNotNull { token ->
            val parts = token.split(":")
            if (parts.size >= 3) {
                val count = parts[1].toIntOrNull() ?: 1
                val byMe = parts[2].toBooleanStrictOrNull() ?: false
                if (count > 0) EmojiReaction(parts[0], count, byMe) else null
            } else null
        }
    }

    fun toggleReaction(encoded: String, emoji: String): String {
        val current = decode(encoded).toMutableList()
        val index = current.indexOfFirst { it.emoji == emoji }
        if (index >= 0) {
            val item = current[index]
            if (item.reactedByMe) {
                val nextCount = item.count - 1
                if (nextCount <= 0) current.removeAt(index)
                else current[index] = item.copy(count = nextCount, reactedByMe = false)
            } else {
                current[index] = item.copy(count = item.count + 1, reactedByMe = true)
            }
        } else {
            current.add(EmojiReaction(emoji, 1, true))
        }
        return current.joinToString("|") { "${it.emoji}:${it.count}:${it.reactedByMe}" }
    }
}

data class AttachmentMetadata(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

object FileAttachmentHelper {
    fun inspectUri(context: Context, uri: Uri): AttachmentMetadata {
        val cr = context.contentResolver
        val mime = cr.getType(uri) ?: "application/octet-stream"
        var name = "ملف_مشفر"
        var size = 0L
        try {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                        if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                    }
                }
        } catch (_: Exception) {
        }
        return AttachmentMetadata(uri.toString(), name, mime, size)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "ملف آمن"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}

object ContactsSyncHelper {
    private val avatarPalette = listOf(0xFF0B6E65, 0xFF0284C7, 0xFFB45309, 0xFF7C3AED, 0xFFBE185D, 0xFF0F766E)

    fun normalizePhone(rawPhone: String): String {
        val digitsOnly = rawPhone.filter { it.isDigit() || it == '+' }
        return if (digitsOnly.isBlank()) rawPhone.trim() else digitsOnly
    }

    fun readDeviceContacts(
        context: Context,
        ownerAccountId: String,
        knownTarsalEmails: Set<String> = emptySet()
    ): List<ContactEntity> {
        val now = System.currentTimeMillis()
        val emailByContactId = mutableMapOf<String, String>()
        val resultsByKey = linkedMapOf<String, ContactEntity>()

        try {
            // 1. Read emails indexed by CONTACT_ID
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Email.ADDRESS
                ),
                null,
                null,
                null
            )?.use { emailCursor ->
                val cidIdx = emailCursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                val addrIdx = emailCursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (emailCursor.moveToNext()) {
                    val cid = if (cidIdx >= 0) emailCursor.getString(cidIdx) else null
                    val addr = if (addrIdx >= 0) emailCursor.getString(addrIdx)?.trim() else null
                    if (!cid.isNullOrBlank() && !addr.isNullOrBlank() && !emailByContactId.containsKey(cid)) {
                        emailByContactId[cid] = addr
                    }
                }
            }

            // 2. Read phone numbers, display names, and photo thumbnails
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { phoneCursor ->
                val cidIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)

                while (phoneCursor.moveToNext() && resultsByKey.size < 100) {
                    val contactId = if (cidIdx >= 0) phoneCursor.getString(cidIdx) ?: "" else ""
                    val name = if (nameIdx >= 0) phoneCursor.getString(nameIdx)?.trim() else null
                    val rawPhone = if (phoneIdx >= 0) phoneCursor.getString(phoneIdx)?.trim() ?: "" else ""
                    val photoUri = if (photoIdx >= 0) phoneCursor.getString(photoIdx) else null
                    val email = emailByContactId[contactId].orEmpty()

                    if (!name.isNullOrBlank()) {
                        val normalizedPhone = normalizePhone(rawPhone)
                        val dedupKey = normalizedPhone.ifBlank { name.lowercase() }
                        if (!resultsByKey.containsKey(dedupKey)) {
                            val onTarsal = email.lowercase() in knownTarsalEmails ||
                                email.endsWith("@tirsal.app", ignoreCase = true)
                            val idx = resultsByKey.size
                            resultsByKey[dedupKey] = ContactEntity(
                                id = "sync_${ownerAccountId}_${contactId.ifBlank { idx.toString() }}",
                                ownerAccountId = ownerAccountId,
                                name = name,
                                phone = rawPhone,
                                email = email,
                                bioStatus = if (onTarsal) "مستخدم نشط على ترسال" else "متاح للدعوة إلى ترسال",
                                avatarColorHex = avatarPalette[idx % avatarPalette.size],
                                photoUri = photoUri,
                                isSyncedFromDevice = true,
                                isOnTarsal = onTarsal,
                                lastSyncedAt = now,
                                publicKeyFingerprint = EncryptionManager.shortFingerprint("$name:$normalizedPhone:$email")
                            )
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
        }
        return resultsByKey.values.toList()
    }

    fun readSinglePickedContact(
        context: Context,
        ownerAccountId: String,
        contactUri: Uri
    ): ContactEntity? {
        return try {
            var contactId = ""
            var name = ""
            var photoUri: String? = null
            context.contentResolver.query(
                contactUri,
                arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.Contacts.PHOTO_THUMBNAIL_URI
                ),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idIdx = c.getColumnIndex(ContactsContract.Contacts._ID)
                    val nameIdx = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val photoIdx = c.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                    if (idIdx >= 0) contactId = c.getString(idIdx) ?: ""
                    if (nameIdx >= 0) name = c.getString(nameIdx)?.trim() ?: ""
                    if (photoIdx >= 0) photoUri = c.getString(photoIdx)
                }
            }
            if (name.isBlank()) return null

            var phone = ""
            if (contactId.isNotBlank()) {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                    arrayOf(contactId),
                    null
                )?.use { pc ->
                    if (pc.moveToFirst()) {
                        val pIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        if (pIdx >= 0) phone = pc.getString(pIdx)?.trim() ?: ""
                    }
                }
            }

            ContactEntity(
                id = "pick_${ownerAccountId}_${contactId.ifBlank { UUID.randomUUID().toString().take(6) }}",
                ownerAccountId = ownerAccountId,
                name = name,
                phone = phone,
                bioStatus = "متاح للدعوة إلى ترسال",
                avatarColorHex = avatarPalette[kotlin.math.abs(name.hashCode()) % avatarPalette.size],
                photoUri = photoUri,
                isSyncedFromDevice = true,
                isOnTarsal = false,
                lastSyncedAt = System.currentTimeMillis(),
                publicKeyFingerprint = EncryptionManager.shortFingerprint("$name:$phone")
            )
        } catch (_: Exception) {
            null
        }
    }
}

object TirsalNotificationHelper {
    private const val CHANNEL_MESSAGES = "tirsal_encrypted_messages"

    fun previewVibration(context: Context, patternName: String) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (patternName == "إيقاف") return
        val timings = when (patternName) {
            "قصير" -> longArrayOf(0, 80)
            "طويل" -> longArrayOf(0, 260, 120, 260)
            else -> longArrayOf(0, 120, 80, 120)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }

    fun sendTestNotification(
        context: Context,
        toneName: String,
        hidePreview: Boolean,
        vibrationPattern: String
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_MESSAGES,
                "إشعارات ترسال المشفرة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الرسائل الفورية والمحادثات السرية ($toneName)"
                enableVibration(vibrationPattern != "إيقاف")
            }
            manager.createNotificationChannel(channel)
        }

        val bodyText = if (hidePreview) {
            "رسالة جديدة مشفرة — المحتوى مخفي لحماية خصوصيتك"
        } else {
            "مرحباً! هذا اختبار لإشعارات ترسال بنغمة ($toneName)"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.tirsal_icon_fg)
            .setContentTitle("ترسال • رسالة مشفرة")
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(1042, notification)
        previewVibration(context, vibrationPattern)
    }
}
