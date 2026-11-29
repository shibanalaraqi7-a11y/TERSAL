package com.example.ui.chats

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DecryptedMessage
import com.example.data.FileAttachmentHelper
import com.example.data.local.ChatEntity
import com.example.ui.components.TirsalAvatar
import com.example.ui.components.formatArabicTime
import com.example.ui.theme.IncomingBubbleDark
import com.example.ui.theme.IncomingBubbleLight
import com.example.ui.theme.OutgoingBubbleDark
import com.example.ui.theme.OutgoingBubbleLight
import com.example.ui.theme.SecretAccentGold
import com.example.ui.theme.StealthViolet
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatDetailScreen(
    chat: ChatEntity,
    messages: List<DecryptedMessage>,
    globalStealthRead: Boolean,
    isDarkTheme: Boolean,
    onBack: () -> Unit,
    onSendMessage: (text: String, attachmentUri: Uri?, replyId: String?, replyPreview: String?) -> Unit,
    onEditMessage: (messageId: String, newText: String) -> Unit,
    onToggleReaction: (messageId: String, emoji: String) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onSetEphemeralTimer: (seconds: Long) -> Unit,
    onSetStealthOverride: (Boolean?) -> Unit,
    onSetWallpaper: (id: String, customUri: String?) -> Unit,
    onPinMessage: (String?) -> Unit,
    onArchiveChat: () -> Unit,
    onOpenGroupPermissions: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<DecryptedMessage?>(null) }
    var replyingTo by remember { mutableStateOf<DecryptedMessage?>(null) }
    var selectedMessageForMenu by remember { mutableStateOf<DecryptedMessage?>(null) }
    var inspectCipherMessage by remember { mutableStateOf<DecryptedMessage?>(null) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }

    val effectiveStealth = chat.stealthReadOverride ?: globalStealthRead

    // Toggle FLAG_SECURE dynamically while viewing a Secret Ephemeral Chat
    DisposableEffect(chat.isSecret) {
        val window = (context as? Activity)?.window
        if (chat.isSecret) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (chat.isSecret) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    // Live ticker for ephemeral countdown badges
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chat.isSecret, messages.size) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendMessage(inputText, uri, replyingTo?.entity?.id, replyingTo?.plaintext)
            inputText = ""
            replyingTo = null
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSendMessage(inputText, uri, replyingTo?.entity?.id, replyingTo?.plaintext)
            inputText = ""
            replyingTo = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (chat.isGroup) onOpenGroupPermissions()
                                else showSecurityDialog = true
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        TirsalAvatar(
                            name = chat.title,
                            colorHex = chat.avatarColorHex,
                            size = 38.dp,
                            isSecret = chat.isSecret,
                            isGroup = chat.isGroup
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = chat.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    chat.isGroup -> "مجموعة مشفرة • اضغط لإدارة الصلاحيات"
                                    chat.isSecret -> "محادثة سرية مؤقتة • تشفير تام"
                                    effectiveStealth -> "وضع القراءة الخفي مفعل"
                                    else -> "تشفير تام من الطرف إلى الطرف"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (chat.isSecret) SecretAccentGold
                                else if (effectiveStealth) StealthViolet
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    if (!chat.isGroup) {
                        IconButton(
                            onClick = onStartVoiceCall,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "اتصال صوتي")
                        }
                        IconButton(
                            onClick = onStartVideoCall,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("video_call_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = "اتصال فيديو")
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showTopMenu = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "خيارات المحادثة")
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (effectiveStealth) "إيقاف القراءة الخفية" else "تفعيل القراءة دون علامة الاستلام") },
                                leadingIcon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    onSetStealthOverride(!effectiveStealth)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("مؤقت الرسائل المؤقتة") },
                                leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    showTimerSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تغيير خلفية الدردشة") },
                                leadingIcon = { Icon(Icons.Filled.Wallpaper, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    showWallpaperSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("التحقق من مفتاح التشفير") },
                                leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    showSecurityDialog = true
                                }
                            )
                            if (chat.isGroup) {
                                DropdownMenuItem(
                                    text = { Text("صلاحيات المشرفين والأعضاء") },
                                    leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                                    onClick = {
                                        showTopMenu = false
                                        onOpenGroupPermissions()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("أرشفة سريعة") },
                                leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    onArchiveChat()
                                    onBack()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ChatWallpaperBackdrop(
                wallpaperId = chat.wallpaperId,
                customWallpaperUri = chat.customWallpaperUri
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                // Secret Ephemeral Banner
                if (chat.isSecret || chat.ephemeralDurationSeconds > 0L) {
                    Surface(
                        color = SecretAccentGold.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTimerSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = SecretAccentGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (chat.ephemeralDurationSeconds > 0)
                                    "محادثة سرية • تختفي الرسائل خلال ${formatEphemeralLabel(chat.ephemeralDurationSeconds)} • الحماية من التصوير مفعلة"
                                else "محادثة سرية محمية • اضغط لضبط مؤقت الاختفاء",
                                style = MaterialTheme.typography.labelMedium,
                                color = SecretAccentGold
                            )
                        }
                    }
                }

                // Pinned Message Banner
                if (!chat.pinnedMessageText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = chat.pinnedMessageText,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onPinMessage(null) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "إزالة التثبيت", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Messages List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.entity.id }) { msg ->
                        MessageBubble(
                            msg = msg,
                            isGroup = chat.isGroup,
                            isDarkTheme = isDarkTheme,
                            nowMillis = nowMillis,
                            onLongClick = { selectedMessageForMenu = msg },
                            onReactionTap = { emoji -> onToggleReaction(msg.entity.id, emoji) }
                        )
                    }
                }

                // Reply or Edit indicator bar
                AnimatedVisibility(visible = editingMessage != null || replyingTo != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (editingMessage != null) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (editingMessage != null) "تعديل الرسالة المرسلة" else "الرد على ${replyingTo?.entity?.senderName ?: ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = editingMessage?.plaintext ?: replyingTo?.plaintext ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                editingMessage = null
                                replyingTo = null
                                inputText = ""
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "إلغاء")
                            }
                        }
                    }
                }

                // Composer Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showAttachSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("attach_file_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = "إرفاق ملف مشفر")
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(if (chat.isSecret) "رسالة سرية مشفرة..." else "اكتب رسالة مشفرة...")
                            },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("message_input_field")
                        )

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            color = if (chat.isSecret) SecretAccentGold else MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val editing = editingMessage
                                    if (editing != null) {
                                        onEditMessage(editing.entity.id, inputText)
                                        editingMessage = null
                                        inputText = ""
                                    } else if (inputText.isNotBlank()) {
                                        onSendMessage(
                                            inputText,
                                            null,
                                            replyingTo?.entity?.id,
                                            replyingTo?.plaintext
                                        )
                                        inputText = ""
                                        replyingTo = null
                                    }
                                }
                                .testTag("send_message_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال",
                                    tint = if (chat.isSecret) Color.Black else MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Message Action & Emoji Reaction Sheet
    selectedMessageForMenu?.let { msg ->
        val emojis = listOf("❤️", "👍", "😂", "😮", "😢", "🙏", "🔥")
        ModalBottomSheet(onDismissRequest = { selectedMessageForMenu = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text("تفاعل سريع", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    emojis.forEach { emoji ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(msg.entity.id, emoji)
                                    selectedMessageForMenu = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ListItem(
                    headlineContent = { Text("رد على الرسالة") },
                    leadingContent = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    modifier = Modifier.clickable {
                        replyingTo = msg
                        editingMessage = null
                        selectedMessageForMenu = null
                    }
                )
                if (msg.entity.isFromMe) {
                    ListItem(
                        headlineContent = { Text("تعديل الرسالة") },
                        leadingContent = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        modifier = Modifier.clickable {
                            editingMessage = msg
                            replyingTo = null
                            inputText = msg.plaintext
                            selectedMessageForMenu = null
                        }
                    )
                }
                if (chat.isGroup) {
                    ListItem(
                        headlineContent = { Text("تثبيت في المجموعة") },
                        leadingContent = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onPinMessage(msg.plaintext)
                            selectedMessageForMenu = null
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text("فحص تشفير AES-256") },
                    leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    modifier = Modifier.clickable {
                        inspectCipherMessage = msg
                        selectedMessageForMenu = null
                    }
                )
                ListItem(
                    headlineContent = { Text("نسخ النص") },
                    leadingContent = { Icon(Icons.Filled.InsertDriveFile, contentDescription = null) },
                    modifier = Modifier.clickable {
                        clipboard.setText(AnnotatedString(msg.plaintext))
                        selectedMessageForMenu = null
                    }
                )
                ListItem(
                    headlineContent = { Text("حذف الرسالة", color = MaterialTheme.colorScheme.error) },
                    leadingContent = {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier.clickable {
                        onDeleteMessage(msg.entity.id)
                        selectedMessageForMenu = null
                    }
                )
            }
        }
    }

    // Attachment Picker Sheet (Photo Picker & OpenDocument)
    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("مشاركة ملف آمن ومشفر", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                ListItem(
                    headlineContent = { Text("صورة أو فيديو من المعرض") },
                    supportingContent = { Text("عبر منتقي الصور الآمن دون أذونات تخزين") },
                    leadingContent = { Icon(Icons.Filled.Image, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showAttachSheet = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    }
                )
                ListItem(
                    headlineContent = { Text("مستند أو ملف مضغوط (PDF, DOCX, ZIP)") },
                    supportingContent = { Text("نقل سريع ومشفر بتقنية AES-256") },
                    leadingContent = { Icon(Icons.Filled.InsertDriveFile, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showAttachSheet = false
                        documentPicker.launch(arrayOf("*/*"))
                    }
                )
            }
        }
    }

    // Ephemeral Timer Sheet
    if (showTimerSheet) {
        val options = listOf(0L to "إيقاف المؤقت", 10L to "10 ثوانٍ", 30L to "30 ثانية", 60L to "دقيقة واحدة", 3600L to "ساعة واحدة", 86400L to "24 ساعة")
        ModalBottomSheet(onDismissRequest = { showTimerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("مؤقت الرسائل المؤقتة السرية", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                options.forEach { (secs, label) ->
                    ListItem(
                        headlineContent = { Text(label) },
                        leadingContent = { Icon(Icons.Filled.Timer, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onSetEphemeralTimer(secs)
                            showTimerSheet = false
                        }
                    )
                }
            }
        }
    }

    if (showWallpaperSheet) {
        WallpaperPickerSheet(
            currentWallpaperId = chat.wallpaperId,
            onSelectPreset = { id -> onSetWallpaper(id, null) },
            onSelectCustomUri = { uri -> onSetWallpaper("custom", uri) },
            onDismiss = { showWallpaperSheet = false }
        )
    }

    if (showSecurityDialog) {
        SecurityVerificationDialog(
            chatTitle = chat.title,
            encryptionKeyBase64 = chat.encryptionKeyBase64,
            onDismiss = { showSecurityDialog = false }
        )
    }

    inspectCipherMessage?.let { msg ->
        MessageCipherInspectorDialog(
            message = msg,
            onDismiss = { inspectCipherMessage = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(
    msg: DecryptedMessage,
    isGroup: Boolean,
    isDarkTheme: Boolean,
    nowMillis: Long,
    onLongClick: () -> Unit,
    onReactionTap: (String) -> Unit
) {
    val isMe = msg.entity.isFromMe
    val bubbleColor = when {
        isMe -> if (isDarkTheme) OutgoingBubbleDark else OutgoingBubbleLight
        else -> if (isDarkTheme) IncomingBubbleDark else IncomingBubbleLight
    }
    val textColor = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMe) 20.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 20.dp
            ),
            tonalElevation = if (isMe) 0.dp else 2.dp,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(
                    onClick = onLongClick,
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (isGroup && !isMe) {
                    Text(
                        text = msg.entity.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                }

                if (!msg.entity.replyToPreview.isNullOrBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = msg.entity.replyToPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                if (!msg.entity.attachmentUri.isNullOrBlank()) {
                    val isImage = msg.entity.attachmentMimeType?.startsWith("image/") == true
                    if (isImage) {
                        AsyncImage(
                            model = Uri.parse(msg.entity.attachmentUri),
                            contentDescription = msg.entity.attachmentName ?: "صورة مرفقة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                    } else {
                        Surface(
                            color = Color.Black.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = textColor)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = msg.entity.attachmentName ?: "ملف مشفر",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${FileAttachmentHelper.formatFileSize(msg.entity.attachmentSizeBytes)} • مشفر AES-256",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = msg.plaintext,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (msg.entity.expiresAt != null) {
                        val remainingSecs = ((msg.entity.expiresAt - nowMillis) / 1000L).coerceAtLeast(0L)
                        Text(
                            text = "⏳ ${remainingSecs}ث",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecretAccentGold
                        )
                    }
                    if (msg.entity.isEdited) {
                        Text(
                            text = "تم التعديل",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.75f)
                        )
                    }
                    Text(
                        text = formatArabicTime(msg.entity.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.75f)
                    )
                    if (isMe) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "حالة القراءة",
                            tint = if (msg.entity.readStatus == "READ") Color(0xFF67E8F9)
                            else textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        if (msg.reactions.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                msg.reactions.forEach { reaction ->
                    Surface(
                        color = if (reaction.reactedByMe) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onReactionTap(reaction.emoji) }
                    ) {
                        Text(
                            text = "${reaction.emoji} ${reaction.count}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatEphemeralLabel(seconds: Long): String = when {
    seconds < 60L -> "$seconds ثانية"
    seconds < 3600L -> "${seconds / 60} دقيقة"
    seconds < 86400L -> "${seconds / 3600} ساعة"
    else -> "24 ساعة"
}
