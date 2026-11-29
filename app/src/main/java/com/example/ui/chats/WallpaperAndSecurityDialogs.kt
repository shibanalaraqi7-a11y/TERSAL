package com.example.ui.chats

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.crypto.EncryptionManager
import com.example.data.DecryptedMessage

data class WallpaperPreset(
    val id: String,
    val title: String
)

val tirsalWallpaperPresets = listOf(
    WallpaperPreset("default", "افتراضي"),
    WallpaperPreset("emerald_dunes", "كثبان زمردية"),
    WallpaperPreset("night_constellation", "نجوم ليلية"),
    WallpaperPreset("ocean_mist", "ضباب المحيط"),
    WallpaperPreset("warm_sand", "رمال دافئة")
)

@Composable
fun ChatWallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String?,
    modifier: Modifier = Modifier
) {
    when {
        wallpaperId == "custom" && !customWallpaperUri.isNullOrBlank() -> {
            AsyncImage(
                model = Uri.parse(customWallpaperUri),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = modifier.fillMaxSize()
            )
        }
        wallpaperId == "emerald_dunes" -> {
            Image(
                painter = painterResource(R.drawable.img_wallpaper_emerald_dunes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = modifier.fillMaxSize()
            )
        }
        wallpaperId == "night_constellation" -> {
            Image(
                painter = painterResource(R.drawable.img_wallpaper_night_constellation),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = modifier.fillMaxSize()
            )
        }
        wallpaperId == "ocean_mist" -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0B6E65).copy(alpha = 0.14f),
                                Color(0xFF0284C7).copy(alpha = 0.12f)
                            )
                        )
                    )
            )
        }
        wallpaperId == "warm_sand" -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFD97706).copy(alpha = 0.12f),
                                Color(0xFF78350F).copy(alpha = 0.08f)
                            )
                        )
                    )
            )
        }
        else -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperPickerSheet(
    currentWallpaperId: String,
    onSelectPreset: (String) -> Unit,
    onSelectCustomUri: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSelectCustomUri(uri.toString())
            onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("تخصيص خلفية الدردشة", style = MaterialTheme.typography.titleLarge)
            Text(
                "اختر خلفية فنية جاهزة أو صورة من معرض جهازك",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tirsalWallpaperPresets) { preset ->
                    val selected = currentWallpaperId == preset.id
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(width = 88.dp, height = 132.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    onSelectPreset(preset.id)
                                    onDismiss()
                                }
                        ) {
                            ChatWallpaperBackdrop(wallpaperId = preset.id, customWallpaperUri = null)
                            if (selected) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(preset.title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("اختيار صورة خاصة من الجهاز")
            }
        }
    }
}

@Composable
fun SecurityVerificationDialog(
    chatTitle: String,
    encryptionKeyBase64: String,
    onDismiss: () -> Unit
) {
    val safetyCode = EncryptionManager.computeSafetyNumber(encryptionKeyBase64)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text("التحقق من التشفير التام", textAlign = TextAlign.Center)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "محادثتك مع «$chatTitle» محمية بتشفير AES-256-GCM. طابق رمز الأمان أدناه مع الطرف الآخر للتأكد من الخصوصية القصوى:",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = safetyCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("تم التحقق")
            }
        }
    )
}

@Composable
fun MessageCipherInspectorDialog(
    message: DecryptedMessage,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("تفاصيل تشفير الرسالة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الخوارزمية: AES-256-GCM (IV 96-bit + Auth Tag 128-bit)", style = MaterialTheme.typography.labelMedium)
                Text("النص المشفر المخزن:", style = MaterialTheme.typography.labelMedium)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message.entity.encryptedContent,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text("النص بعد فك التشفير المحلي:", style = MaterialTheme.typography.labelMedium)
                Text(message.plaintext, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
