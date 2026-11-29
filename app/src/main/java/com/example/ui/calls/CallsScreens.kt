package com.example.ui.calls

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CallLogEntity
import com.example.data.local.ContactEntity
import com.example.ui.components.EncryptedPillBadge
import com.example.ui.components.TirsalAvatar
import com.example.ui.components.formatArabicTime
import com.example.ui.components.formatDurationTimer
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsScreen(
    callLogs: List<CallLogEntity>,
    contacts: List<ContactEntity>,
    onStartCall: (contactName: String, colorHex: Long, isVideo: Boolean, chatId: String?) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("المكالمات الصوتية والمرئية", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "اتصال مشفر تام بتحقق أمني مباشر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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
            if (callLogs.isNotEmpty()) {
                item {
                    Text("سجل المكالمات الأخيرة", style = MaterialTheme.typography.titleSmall)
                }
                items(callLogs, key = { it.id }) { log ->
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
                            TirsalAvatar(name = log.contactName, colorHex = log.contactColorHex, size = 46.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.contactName, style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (log.direction == "OUTGOING") Icons.AutoMirrored.Filled.CallMade
                                        else Icons.AutoMirrored.Filled.CallReceived,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${formatArabicTime(log.timestamp)} • ${formatDurationTimer(log.durationSeconds)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onStartCall(log.contactName, log.contactColorHex, false, log.chatId) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = "اتصال صوتي", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(
                                onClick = { onStartCall(log.contactName, log.contactColorHex, true, log.chatId) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = "اتصال فيديو", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("اتصال سريع بجهات الاتصال", style = MaterialTheme.typography.titleSmall)
            }
            items(contacts, key = { it.id }) { contact ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TirsalAvatar(name = contact.name, colorHex = contact.avatarColorHex, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.name, style = MaterialTheme.typography.titleSmall)
                            Text(contact.bioStatus, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(
                            onClick = { onStartCall(contact.name, contact.avatarColorHex, false, null) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "مكالمة صوتية")
                        }
                        IconButton(
                            onClick = { onStartCall(contact.name, contact.avatarColorHex, true, null) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = "مكالمة فيديو")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveCallScreen(
    contactName: String,
    contactColorHex: Long,
    initialIsVideo: Boolean,
    onEndCall: (durationSeconds: Long, wasVideo: Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isVideoEnabled by remember { mutableStateOf(initialIsVideo) }
    var isMicMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(initialIsVideo) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var durationSeconds by remember { mutableLongStateOf(0L) }

    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasAudioPerm = result[Manifest.permission.RECORD_AUDIO] ?: hasAudioPerm
        hasCameraPerm = result[Manifest.permission.CAMERA] ?: hasCameraPerm
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasAudioPerm) add(Manifest.permission.RECORD_AUDIO)
            if (initialIsVideo && !hasCameraPerm) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) permLauncher.launch(needed.toTypedArray())
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            durationSeconds += 1L
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF071B1A), Color(0xFF0A2E2B), Color(0xFF061013))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Real CameraX Local Video Preview when Video & Camera Permission granted
        if (isVideoEnabled && hasCameraPerm) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                            else CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                        } catch (_: Exception) {
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 72.dp, end = 18.dp)
                    .size(width = 116.dp, height = 164.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EncryptedPillBadge(label = "مكالمة مشفرة تاماً 🔐 🌿 ⚡")
                Spacer(Modifier.height(24.dp))
                TirsalAvatar(name = contactName, colorHex = contactColorHex, size = 104.dp)
                Spacer(Modifier.height(16.dp))
                Text(contactName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (durationSeconds < 2) "جاري الاتصال الآمن..."
                    else "${if (isVideoEnabled) "مكالمة فيديو" else "مكالمة صوتية"} • ${formatDurationTimer(durationSeconds)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF99F6E4)
                )
                if (!hasAudioPerm || (isVideoEnabled && !hasCameraPerm)) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            permLauncher.launch(
                                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                            )
                        }
                    ) {
                        Text("منح إذن الميكروفون والكاميرا")
                    }
                }
            }

            // Call Controls Bar
            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallControlIconButton(
                        active = isMicMuted,
                        icon = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        desc = "كتم الميكروفون",
                        onClick = { isMicMuted = !isMicMuted }
                    )
                    CallControlIconButton(
                        active = isVideoEnabled,
                        icon = if (isVideoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                        desc = "تبديل الكاميرا",
                        onClick = {
                            if (!isVideoEnabled && !hasCameraPerm) {
                                permLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                            }
                            isVideoEnabled = !isVideoEnabled
                        }
                    )
                    if (isVideoEnabled) {
                        CallControlIconButton(
                            active = false,
                            icon = Icons.Filled.Cameraswitch,
                            desc = "عكس الكاميرا",
                            onClick = { useFrontCamera = !useFrontCamera }
                        )
                    }
                    CallControlIconButton(
                        active = isSpeakerOn,
                        icon = Icons.Filled.VolumeUp,
                        desc = "مكبر الصوت",
                        onClick = { isSpeakerOn = !isSpeakerOn }
                    )
                    Surface(
                        color = Color(0xFFDC2626),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp),
                        onClick = { onEndCall(durationSeconds, isVideoEnabled) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "إنهاء المكالمة", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlIconButton(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) Color.White else Color.White.copy(alpha = 0.18f),
        shape = CircleShape,
        modifier = Modifier.size(48.dp),
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = if (active) Color(0xFF042F2E) else Color.White
            )
        }
    }
}
