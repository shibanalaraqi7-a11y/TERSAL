package com.example.ui.groups

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatEntity
import com.example.data.local.ContactEntity
import com.example.data.local.GroupMemberEntity
import com.example.ui.components.EncryptedPillBadge
import com.example.ui.components.TirsalAvatar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupScreen(
    contacts: List<ContactEntity>,
    onBack: () -> Unit,
    onCreateGroup: (name: String, description: String, members: List<ContactEntity>, onlyAdminsCanSend: Boolean) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var onlyAdminsCanSend by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إنشاء مجموعة جديدة") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it },
                label = { Text("اسم المجموعة") },
                placeholder = { Text("مثال: فريق المشروع") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_name_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = groupDescription,
                onValueChange = { groupDescription = it },
                label = { Text("وصف المجموعة (اختياري)") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الإرسال للمشرفين فقط", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "تقييد إرسال الرسائل بالمالك والمشرفين المعتمدين",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = onlyAdminsCanSend, onCheckedChange = { onlyAdminsCanSend = it })
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "اختر الأعضاء (${selectedIds.size} محدد):",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(Modifier.height(6.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(contacts, key = { it.id }) { contact ->
                    val checked = contact.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (checked) selectedIds.remove(contact.id) else selectedIds.add(contact.id)
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TirsalAvatar(name = contact.name, colorHex = contact.avatarColorHex, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                contact.bioStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (checked) selectedIds.remove(contact.id) else selectedIds.add(contact.id)
                            }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = contacts.filter { it.id in selectedIds }
                    onCreateGroup(groupName, groupDescription, chosen, onlyAdminsCanSend)
                },
                enabled = groupName.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(52.dp)
                    .testTag("create_group_confirm_button")
            ) {
                Icon(Icons.Filled.GroupAdd, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إنشاء المجموعة المشفرة")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupPermissionsScreen(
    chat: ChatEntity,
    members: List<GroupMemberEntity>,
    onBack: () -> Unit,
    onToggleOnlyAdminsCanSend: (Boolean) -> Unit,
    onUpdateMember: (GroupMemberEntity) -> Unit
) {
    var editingMember by remember { mutableStateOf<GroupMemberEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعدادات وصلاحيات المجموعة") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TirsalAvatar(
                            name = chat.title,
                            colorHex = chat.avatarColorHex,
                            size = 64.dp,
                            isGroup = true
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(chat.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (chat.groupDescription.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                chat.groupDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        EncryptedPillBadge(label = "مجموعة محمية بتشفير تام")
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حصر الإرسال بالمشرفين فقط", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "منع الأعضاء العاديين من إرسال رسائل جديدة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = chat.onlyAdminsCanSend,
                            onCheckedChange = onToggleOnlyAdminsCanSend
                        )
                    }
                }
            }

            item {
                Text(
                    text = "الأعضاء وصلاحيات المشرفين الدقيقة (${members.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = "اضغط على أي عضو لتعيينه مشرفاً وتحديد صلاحياته بدقة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(members, key = { it.id }) { member ->
                val roleLabel = when (member.role) {
                    "OWNER" -> "المالك"
                    "ADMIN" -> "مشرف"
                    else -> "عضو"
                }
                val activePermsCount = listOf(
                    member.canEditGroupInfo,
                    member.canDeleteMessages,
                    member.canManageMembers,
                    member.canManageAdmins,
                    member.canPinMessages,
                    member.canSendMedia
                ).count { it }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = member.role != "OWNER") {
                            editingMember = member
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TirsalAvatar(name = member.displayName, colorHex = 0xFF0B6E65, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (member.role == "OWNER") "كامل الصلاحيات" else "$activePermsCount من 6 صلاحيات مفعلة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = when (member.role) {
                                "OWNER" -> MaterialTheme.colorScheme.primaryContainer
                                "ADMIN" -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (member.role != "MEMBER") {
                                    Icon(
                                        Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                }
                                Text(roleLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    editingMember?.let { member ->
        var draft by remember(member) { mutableStateOf(member) }
        ModalBottomSheet(onDismissRequest = { editingMember = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("صلاحيات ${draft.displayName}", style = MaterialTheme.typography.titleLarge)

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = draft.role == "MEMBER",
                        onClick = {
                            draft = draft.copy(
                                role = "MEMBER",
                                canEditGroupInfo = false,
                                canDeleteMessages = false,
                                canManageMembers = false,
                                canManageAdmins = false,
                                canPinMessages = false
                            )
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("عضو عادي") }
                    SegmentedButton(
                        selected = draft.role == "ADMIN",
                        onClick = { draft = draft.copy(role = "ADMIN") },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("مشرف") }
                }

                HorizontalDivider()
                PermissionToggleRow("تعديل معلومات ووصف المجموعة", draft.canEditGroupInfo) {
                    draft = draft.copy(canEditGroupInfo = it)
                }
                PermissionToggleRow("حذف رسائل الأعضاء", draft.canDeleteMessages) {
                    draft = draft.copy(canDeleteMessages = it)
                }
                PermissionToggleRow("إضافة وإزالة الأعضاء", draft.canManageMembers) {
                    draft = draft.copy(canManageMembers = it)
                }
                PermissionToggleRow("ترقية وتعديل صلاحيات المشرفين", draft.canManageAdmins) {
                    draft = draft.copy(canManageAdmins = it)
                }
                PermissionToggleRow("تثبيت الرسائل وإدارة الخلفية", draft.canPinMessages) {
                    draft = draft.copy(canPinMessages = it)
                }
                PermissionToggleRow("إرسال الملفات والوسائط", draft.canSendMedia) {
                    draft = draft.copy(canSendMedia = it)
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onUpdateMember(draft)
                        editingMember = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ الصلاحيات الدقيقة")
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
