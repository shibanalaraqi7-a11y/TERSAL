package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TirsalDao {
    // Accounts
    @Query("SELECT * FROM accounts ORDER BY lastActiveAt DESC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    fun observeAccount(id: String): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE LOWER(email) = LOWER(:email) AND email != '' LIMIT 1")
    suspend fun getAccountByEmail(email: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE phoneNumber = :normalizedPhone AND phoneNumber != '' LIMIT 1")
    suspend fun getAccountByPhone(normalizedPhone: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    // Contacts
    @Query("SELECT * FROM contacts WHERE ownerAccountId = :ownerId ORDER BY isOnTarsal DESC, name ASC")
    fun observeContacts(ownerId: String): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE ownerAccountId = :ownerId")
    suspend fun getContactsOnce(ownerId: String): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<ContactEntity>)

    @Query("UPDATE contacts SET invitedAt = :invitedAt WHERE id = :contactId")
    suspend fun markContactInvited(contactId: String, invitedAt: Long)

    // Chats
    @Query("SELECT * FROM chats WHERE ownerAccountId = :ownerId ORDER BY lastMessageTimestamp DESC")
    fun observeAllChats(ownerId: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    fun observeChat(chatId: String): Flow<ChatEntity?>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: String): ChatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatEntity)

    @Update
    suspend fun updateChat(chat: ChatEntity)

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteChatById(chatId: String)

    // Group Members & Admin Permissions
    @Query("SELECT * FROM group_members WHERE chatId = :chatId ORDER BY CASE role WHEN 'OWNER' THEN 0 WHEN 'ADMIN' THEN 1 ELSE 2 END, displayName ASC")
    fun observeGroupMembers(chatId: String): Flow<List<GroupMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupMembers(members: List<GroupMemberEntity>)

    @Update
    suspend fun updateGroupMember(member: GroupMemberEntity)

    @Query("DELETE FROM group_members WHERE id = :memberId")
    suspend fun removeGroupMember(memberId: String)

    // Messages
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeMessages(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("DELETE FROM messages WHERE expiresAt IS NOT NULL AND expiresAt <= :nowMillis")
    suspend fun deleteExpiredMessages(nowMillis: Long): Int

    @Query("UPDATE messages SET readStatus = 'READ' WHERE chatId = :chatId AND isFromMe = 0 AND readStatus != 'READ'")
    suspend fun markIncomingMessagesRead(chatId: String)

    // 24-Hour Status Stories
    @Query("SELECT * FROM status_stories WHERE ownerAccountId = :ownerId AND expiresAt > :nowMillis ORDER BY isOwnStatus DESC, createdAt DESC")
    fun observeActiveStatuses(ownerId: String, nowMillis: Long): Flow<List<StatusStoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatus(status: StatusStoryEntity)

    @Query("UPDATE status_stories SET isViewed = 1, viewCount = viewCount + 1 WHERE id = :statusId")
    suspend fun markStatusViewed(statusId: String)

    @Query("DELETE FROM status_stories WHERE expiresAt <= :nowMillis")
    suspend fun deleteExpiredStatuses(nowMillis: Long)

    // Call Logs
    @Query("SELECT * FROM call_logs WHERE ownerAccountId = :ownerId ORDER BY timestamp DESC")
    fun observeCallLogs(ownerId: String): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(callLog: CallLogEntity)

    // 24/7 Support Chat
    @Query("SELECT * FROM support_messages WHERE ownerAccountId = :ownerId ORDER BY timestamp ASC")
    fun observeSupportMessages(ownerId: String): Flow<List<SupportMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportMessage(message: SupportMessageEntity)
}
