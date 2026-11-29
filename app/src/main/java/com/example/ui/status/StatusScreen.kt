package com.example.ui.status

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.AccountEntity
import com.example.data.local.StatusStoryEntity
import com.example.ui.components.TirsalAvatar
import com.example.ui.components.formatArabicTime
import com.example.ui.theme.SecretAccentGold
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusScreen(
    account: AccountEntity,
    statuses: List<StatusStoryEntity>,
    onPublishStatus: (text: String, mediaUri: String?, bgColorHex: Long) -> Unit,
    onMarkViewed: (String) -> Unit
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var viewingStory by remember { mutableStateOf<StatusStoryEntity?>(null) }

    val ownStatuses = remember(statuses) { statuses.filter { it.isOwnStatus } }
    val contactStatuses = remember(statuses) { statuses.filter { !it.isOwnStatus } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("الحالات (24 ساعة)", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "تختفي الحالات تلقائياً بعد 24 ساعة من النشر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_status_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة حالة 24 ساعة")
            }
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
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (ownStatuses.isNotEmpty()) viewingStory = ownStatuses.first()
                            else showCreateSheet = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .border(
                                    width = 2.5.dp,
                                    brush = Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, SecretAccentGold)
                                    ),
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                        ) {
                            TirsalAvatar(
                                name = account.displayName,
                                colorHex = account.avatarColorHex,
                                size = 50.dp
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حالتي (تختفي بعد 24 ساعة)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (ownStatuses.isEmpty()) "اضغط لإضافة صورة أو حالة نصية مشفرة"
                                else "لديك ${ownStatuses.size} حالة نشطة • اضغط للمعاينة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (ownStatuses.isNotEmpty()) {
                item {
                    Text("حالاتي النشطة", style = MaterialTheme.typography.titleSmall)
                }
                items(ownStatuses, key = { it.id }) { story ->
                    StatusRowCard(story = story, onClick = { viewingStory = story })
                }
            }

            item {
                Text(
                    "تحديثات جهات الاتصال",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(contactStatuses, key = { it.id }) { story ->
                StatusRowCard(
                    story = story,
                    onClick = {
                        onMarkViewed(story.id)
                        viewingStory = story
                    }
                )
            }
        }
    }

    if (showCreateSheet) {
        CreateStatusBottomSheet(
            onDismiss = { showCreateSheet = false },
            onPublish = { text, uri, bgHex ->
                onPublishStatus(text, uri, bgHex)
                showCreateSheet = false
            }
        )
    }

    viewingStory?.let { story ->
        StoryViewerDialog(
            story = story,
            onDismiss = { viewingStory = null }
        )
    }
}

@Composable
private fun StatusRowCard(story: StatusStoryEntity, onClick: () -> Unit) {
    val hoursLeft = ((story.expiresAt - System.currentTimeMillis()) / 3600_000L).coerceAtLeast(1L)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .border(
                        width = if (story.isViewed) 1.5.dp else 2.5.dp,
                        brush = if (story.isViewed) Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)
                        ) else Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, SecretAccentGold)
                        ),
                        shape = CircleShape
                    )
                    .padding(4.dp)
            ) {
                TirsalAvatar(name = story.authorName, colorHex = story.authorColorHex, size = 48.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(story.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    story.textContent.ifBlank { "صورة مرفقة" },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${formatArabicTime(story.createdAt)} • متبقي $hoursLeft ساعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (story.isOwnStatus) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${story.viewCount}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateStatusBottomSheet(
    onDismiss: () -> Unit,
    onPublish: (text: String, mediaUri: String?, bgColorHex: Long) -> Unit
) {
    var statusText by remember { mutableStateOf("") }
    var selectedMediaUri by remember { mutableStateOf<String?>(null) }
    val bgPalette = listOf(0xFF0B6E65, 0xFF7C2D12, 0xFF1E3A8A, 0xFF581C87, 0xFF134E4A)
    var selectedBg by remember { mutableStateOf(bgPalette.first()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedMediaUri = uri.toString()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("نشر حالة جديدة (24 ساعة)", style = MaterialTheme.typography.titleLarge)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(selectedBg)),
                contentAlignment = Alignment.Center
            ) {
                if (!selectedMediaUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(selectedMediaUri),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = statusText.ifBlank { "اكتب رسالتك التي تختفي بعد 24 ساعة..." },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                bgPalette.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selectedBg == hex) 3.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { selectedBg = hex }
                    )
                }
            }

            OutlinedTextField(
                value = statusText,
                onValueChange = { statusText = it },
                label = { Text("نص الحالة") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("إرفاق صورة")
                }
                Button(
                    onClick = { onPublish(statusText, selectedMediaUri, selectedBg) },
                    enabled = statusText.isNotBlank() || !selectedMediaUri.isNullOrBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("نشر 24 ساعة")
                }
            }
        }
    }
}

@Composable
private fun StoryViewerDialog(
    story: StatusStoryEntity,
    onDismiss: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(story.id) {
        val steps = 50
        repeat(steps) {
            delay(100L)
            progress = (it + 1) / steps.toFloat()
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(story.backgroundColorHex))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (!story.mediaUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(story.mediaUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TirsalAvatar(name = story.authorName, colorHex = story.authorColorHex, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(story.authorName, color = Color.White, style = MaterialTheme.typography.titleSmall)
                        Text(formatArabicTime(story.createdAt), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }
            }

            Text(
                text = story.textContent,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(28.dp)
            )
        }
    }
}
