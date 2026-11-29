package com.example.ui.contacts

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.ContactEntity
import com.example.ui.components.TirsalAvatar
import com.example.ui.components.formatArabicTime
import com.example.ui.theme.SecretAccentGold

private enum class ContactFilter(val label: String) {
    ALL("الكل"),
    ON_TARSAL("على ترسال"),
    INVITE("دعوة أصدقاء")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsSyncScreen(
    contacts: List<ContactEntity>,
    isSyncing: Boolean,
    senderDisplayName: String,
    onSyncDeviceContacts: () -> Unit,
    onImportPickedContact: (Uri) -> Unit,
    onMarkContactInvited: (ContactEntity) -> Unit,
    onAddManualContact: (name: String, phone: String, email: String, isOnTarsal: Boolean) -> Unit,
    onOpenChat: (ContactEntity, isSecret: Boolean) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var permissionDeniedBanner by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ContactFilter.ALL) }
    var inviteTargetContact by remember { mutableStateOf<ContactEntity?>(null) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedBanner = false
            onSyncDeviceContacts()
        } else {
            permissionDeniedBanner = true
        }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            onImportPickedContact(uri)
        }
    }

    val hasContactsPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    val filteredContacts = remember(contacts, searchQuery, selectedFilter) {
        contacts
            .filter { c ->
                when (selectedFilter) {
                    ContactFilter.ALL -> true
                    ContactFilter.ON_TARSAL -> c.isOnTarsal
                    ContactFilter.INVITE -> !c.isOnTarsal
                }
            }
            .filter { c ->
                searchQuery.isBlank() ||
                    c.name.contains(searchQuery, ignoreCase = true) ||
                    c.phone.contains(searchQuery, ignoreCase = true) ||
                    c.email.contains(searchQuery, ignoreCase = true)
            }
    }

    val onTarsalList = remember(filteredContacts) { filteredContacts.filter { it.isOnTarsal } }
    val inviteList = remember(filteredContacts) { filteredContacts.filter { !it.isOnTarsal } }
    val syncedCount = remember(contacts) { contacts.count { it.isSyncedFromDevice } }
    val lastSyncedAt = remember(contacts) { contacts.mapNotNull { it.lastSyncedAt }.maxOrNull() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("جهات الاتصال والمزامنة") },
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_contact_button")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = "إضافة جهة اتصال")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sync Hero Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.ContactPhone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "تزامن جهات الاتصال واكتشاف الأصدقاء",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (lastSyncedAt != null)
                                        "متزامن: $syncedCount جهة اتصال • آخر تحديث ${formatArabicTime(lastSyncedAt)}"
                                    else
                                        "ابحث عن أصدقائك على ترسال أو ادعُهم للانضمام بأمان تام",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (permissionDeniedBanner && !hasContactsPermission) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "تم رفض إذن جهات الاتصال. يمكنك منحه من الإعدادات أو استخدام منتقي الجهاز.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { openAppSettings(context) }) {
                                        Text("الإعدادات")
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (hasContactsPermission) onSyncDeviceContacts()
                                    else contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                },
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_contacts_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Filled.Sync, contentDescription = null)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (hasContactsPermission) "مزامنة الآن" else "السماح والمزامنة")
                            }
                            OutlinedButton(
                                onClick = { contactPickerLauncher.launch(null) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("pick_single_contact_button")
                            ) {
                                Text("اختيار صديق")
                            }
                        }
                    }
                }
            }

            // Search & Filters
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث بالاسم أو الرقم أو البريد...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contacts_search_input")
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ContactFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            if (onTarsalList.isNotEmpty()) {
                item {
                    Text(
                        "على ترسال (${onTarsalList.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(onTarsalList, key = { it.id }) { contact ->
                    ContactRowCard(
                        contact = contact,
                        onOpenChat = { onOpenChat(contact, false) },
                        onOpenSecretChat = { onOpenChat(contact, true) },
                        onInvite = { inviteTargetContact = contact }
                    )
                }
            }

            if (inviteList.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "دعوة أصدقاء إلى ترسال (${inviteList.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(inviteList, key = { it.id }) { contact ->
                    ContactRowCard(
                        contact = contact,
                        onOpenChat = { onOpenChat(contact, false) },
                        onOpenSecretChat = { onOpenChat(contact, true) },
                        onInvite = { inviteTargetContact = contact }
                    )
                }
            }
        }
    }

    // Invite Sheet
    inviteTargetContact?.let { contact ->
        val inviteText = buildInviteMessage(senderDisplayName, contact.name)
        ModalBottomSheet(onDismissRequest = { inviteTargetContact = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("دعوة ${contact.name} إلى ترسال", style = MaterialTheme.typography.titleLarge)
                Text(
                    "اختر طريقة إرسال الدعوة الآمنة:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (contact.phone.isNotBlank()) {
                    Button(
                        onClick = {
                            launchSmsInvite(context, contact.phone, inviteText)
                            onMarkContactInvited(contact)
                            inviteTargetContact = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Sms, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("دعوة عبر SMS (${contact.phone})")
                    }
                }

                if (contact.email.isNotBlank()) {
                    FilledTonalButton(
                        onClick = {
                            launchEmailInvite(context, contact.email, inviteText)
                            onMarkContactInvited(contact)
                            inviteTargetContact = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("دعوة عبر البريد (${contact.email})")
                    }
                }

                OutlinedButton(
                    onClick = {
                        launchShareSheetInvite(context, inviteText)
                        onMarkContactInvited(contact)
                        inviteTargetContact = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("مشاركة رابط الدعوة عبر أي تطبيق")
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var isOnTarsal by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة جهة اتصال جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("مسجل مسبقاً في ترسال", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = isOnTarsal, onCheckedChange = { isOnTarsal = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddManualContact(name, phone, email, isOnTarsal)
                        showAddDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ContactRowCard(
    contact: ContactEntity,
    onOpenChat: () -> Unit,
    onOpenSecretChat: () -> Unit,
    onInvite: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!contact.photoUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(contact.photoUri),
                    contentDescription = contact.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                )
            } else {
                TirsalAvatar(name = contact.name, colorHex = contact.avatarColorHex, size = 46.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    contact.phone.ifBlank { contact.email.ifBlank { contact.bioStatus } },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (contact.isOnTarsal) {
                    Text(
                        "بصمة المفتاح: ${contact.publicKeyFingerprint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (contact.invitedAt != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "تمت الدعوة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (contact.isOnTarsal) {
                IconButton(
                    onClick = onOpenChat,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "محادثة مشفرة")
                }
                IconButton(
                    onClick = onOpenSecretChat,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = "محادثة سرية مؤقتة", tint = SecretAccentGold)
                }
            } else {
                FilledTonalButton(
                    onClick = onInvite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("invite_button_${contact.id}")
                ) {
                    Text(if (contact.invitedAt != null) "إعادة دعوة" else "دعوة")
                }
            }
        }
    }
}

private fun buildInviteMessage(senderName: String, friendName: String): String {
    return "مرحباً $friendName، يدعوك $senderName للانضمام إلى تطبيق ترسال للرسائل الفورية المشفرة والمكالمات الآمنة والمحادثات السرية: https://tirsal.app/invite"
}

private fun launchSmsInvite(context: Context, phone: String, message: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("smsto:${Uri.encode(phone)}")
        putExtra("sms_body", message)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        launchShareSheetInvite(context, message)
    }
}

private fun launchEmailInvite(context: Context, email: String, message: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${Uri.encode(email)}")
        putExtra(Intent.EXTRA_SUBJECT, "دعوة للانضمام إلى تطبيق ترسال")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        launchShareSheetInvite(context, message)
    }
}

private fun launchShareSheetInvite(context: Context, message: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "دعوة إلى ترسال")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(sendIntent, "دعوة صديق إلى ترسال"))
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    )
    context.startActivity(intent)
}
