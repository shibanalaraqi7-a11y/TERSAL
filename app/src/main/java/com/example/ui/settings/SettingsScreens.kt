package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AccountEntity
import com.example.data.preferences.AppSettingsState
import com.example.ui.chats.WallpaperPickerSheet
import com.example.ui.components.EncryptedPillBadge
import com.example.ui.components.TirsalAvatar
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    account: AccountEntity,
    settings: AppSettingsState,
    onOpenAccountSwitcher: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleStealthRead: (Boolean) -> Unit,
    onSetDefaultWallpaper: (String, String?) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenArchived: () -> Unit,
    onOpenSupport: () -> Unit
) {
    var showWallpaperSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("الإعدادات والخصوصية") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenAccountSwitcher)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TirsalAvatar(name = account.displayName, colorHex = account.avatarColorHex, size = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(account.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                account.email.ifBlank { account.phoneNumber },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                account.bioStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(Icons.Filled.SwitchAccount, contentDescription = "تبديل الحساب")
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("مظهر التطبيق", style = MaterialTheme.typography.titleSmall)
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = settings.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                shape = SegmentedButtonDefaults.itemShape(0, 3)
                            ) { Text("تلقائي") }
                            SegmentedButton(
                                selected = settings.themeMode == ThemeMode.LIGHT,
                                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                shape = SegmentedButtonDefaults.itemShape(1, 3)
                            ) { Text("فاتح") }
                            SegmentedButton(
                                selected = settings.themeMode == ThemeMode.DARK,
                                onClick = { onSetThemeMode(ThemeMode.DARK) },
                                shape = SegmentedButtonDefaults.itemShape(2, 3),
                                modifier = Modifier.testTag("dark_theme_segment")
                            ) { Text("داكن") }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        ListItem(
                            headlineContent = { Text("القراءة دون ظهور علامة الاستلام") },
                            supportingContent = { Text("قراءة جميع الرسائل بسرية تامة دون إرسال إشعار القراءة") },
                            leadingContent = {
                                Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.globalStealthRead,
                                    onCheckedChange = onToggleStealthRead,
                                    modifier = Modifier.testTag("stealth_read_switch")
                                )
                            }
                        )
                        ListItem(
                            headlineContent = { Text("خيارات تخصيص الإشعارات المتقدمة") },
                            supportingContent = { Text("النغمات، الاهتزاز، إخفاء المحتوى على شاشة القفل") },
                            leadingContent = {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                            modifier = Modifier
                                .clickable(onClick = onOpenNotificationSettings)
                                .testTag("notification_settings_item")
                        )
                        ListItem(
                            headlineContent = { Text("خلفية الدردشة الافتراضية") },
                            supportingContent = { Text("تخصيص خلفيات فنية أو صور من جهازك") },
                            leadingContent = {
                                Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                            modifier = Modifier.clickable { showWallpaperSheet = true }
                        )
                        ListItem(
                            headlineContent = { Text("المحادثات المؤرشفة") },
                            supportingContent = { Text("استعراض وإدارة الأرشيف السريع") },
                            leadingContent = {
                                Icon(Icons.Filled.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onOpenArchived)
                        )
                        ListItem(
                            headlineContent = { Text("الدعم الفني المتاح 24/7") },
                            supportingContent = { Text("تواصل مباشر مع فريق ترسال على مدار الساعة") },
                            leadingContent = {
                                Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                            modifier = Modifier
                                .clickable(onClick = onOpenSupport)
                                .testTag("support_settings_item")
                        )
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            EncryptedPillBadge(label = "حماية البيانات القصوى AES-256-GCM")
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "يتم تشفير رسائلك وملفاتك محلياً بمفاتيح فريدة لكل محادثة ولا يمكن لأي طرف ثالث الاطلاع عليها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWallpaperSheet) {
        WallpaperPickerSheet(
            currentWallpaperId = settings.defaultWallpaperId,
            onSelectPreset = { id -> onSetDefaultWallpaper(id, null) },
            onSelectCustomUri = { uri -> onSetDefaultWallpaper("custom", uri) },
            onDismiss = { showWallpaperSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    settings: AppSettingsState,
    onBack: () -> Unit,
    onSetHideLockPreview: (Boolean) -> Unit,
    onSetKeepArchivedMuted: (Boolean) -> Unit,
    onSetTone: (String) -> Unit,
    onSetVibration: (String) -> Unit,
    onSetBadgeColor: (String) -> Unit,
    onTestNotification: () -> Unit
) {
    val context = LocalContext.current
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestNotification()
    }

    val tones = listOf("ندى", "نبض", "رنين هادئ", "صامت")
    val vibrations = listOf("افتراضي", "قصير", "طويل", "إيقاف")
    val badgeColors = listOf("زمردي", "ذهبي", "أزرق", "بنفسجي")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تخصيص الإشعارات المتقدم") },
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
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text("إخفاء محتوى الرسالة على شاشة القفل") },
                            supportingContent = { Text("عرض تنبيه «رسالة مشفرة» فقط دون اسم المرسل أو النص") },
                            trailingContent = {
                                Switch(
                                    checked = settings.hideLockScreenPreview,
                                    onCheckedChange = onSetHideLockPreview
                                )
                            }
                        )
                        ListItem(
                            headlineContent = { Text("كتم المحادثات المؤرشفة تلقائياً") },
                            supportingContent = { Text("عدم إصدار تنبيهات للمحادثات في الأرشيف") },
                            trailingContent = {
                                Switch(
                                    checked = settings.keepArchivedMuted,
                                    onCheckedChange = onSetKeepArchivedMuted
                                )
                            }
                        )
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("نغمة الرسائل الواردة", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tones.forEach { tone ->
                                FilterChip(
                                    selected = settings.notificationTone == tone,
                                    onClick = { onSetTone(tone) },
                                    label = { Text(tone) }
                                )
                            }
                        }

                        Text("نمط الاهتزاز", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            vibrations.forEach { vib ->
                                FilterChip(
                                    selected = settings.vibrationPattern == vib,
                                    onClick = { onSetVibration(vib) },
                                    leadingIcon = { Icon(Icons.Filled.Vibration, contentDescription = null) },
                                    label = { Text(vib) }
                                )
                            }
                        }

                        Text("لون مؤشر الإشعارات", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            badgeColors.forEach { colorName ->
                                FilterChip(
                                    selected = settings.badgeColorName == colorName,
                                    onClick = { onSetBadgeColor(colorName) },
                                    label = { Text(colorName) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onTestNotification()
                            else notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onTestNotification()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إرسال إشعار تجريبي بالإعدادات الحالية")
                }
            }
        }
    }
}
