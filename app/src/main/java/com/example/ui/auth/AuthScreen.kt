package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountEntity
import com.example.ui.components.EncryptedPillBadge
import com.example.ui.components.TirsalAvatar
import com.example.viewmodel.PhoneOtpUiState

private enum class AuthTab(val label: String) {
    PHONE("برقم الجوال"),
    EMAIL_LOGIN("بالبريد"),
    EMAIL_REGISTER("حساب جديد")
}

private data class CountryDialOption(val code: String, val label: String)

private val countryDialOptions = listOf(
    CountryDialOption("+966", "السعودية (+966)"),
    CountryDialOption("+971", "الإمارات (+971)"),
    CountryDialOption("+20", "مصر (+20)"),
    CountryDialOption("+965", "الكويت (+965)"),
    CountryDialOption("+974", "قطر (+974)"),
    CountryDialOption("+962", "الأردن (+962)"),
    CountryDialOption("+964", "العراق (+964)"),
    CountryDialOption("+1", "دولي (+1)")
)

@Composable
fun AuthScreen(
    savedAccounts: List<AccountEntity>,
    errorMessage: String?,
    phoneOtpState: PhoneOtpUiState,
    isAddingAdditionalAccount: Boolean = false,
    onCancelAddAccount: (() -> Unit)? = null,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (email: String, name: String, password: String) -> Unit,
    onRequestPhoneOtp: (countryCode: String, rawPhone: String) -> Unit,
    onVerifyPhoneOtp: (otpCode: String, displayName: String) -> Unit,
    onResetPhoneOtp: () -> Unit,
    onSelectSavedAccount: (String) -> Unit,
    onEnterDemo: () -> Unit
) {
    var activeTab by remember { mutableStateOf(AuthTab.PHONE) }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var selectedCountry by remember { mutableStateOf(countryDialOptions.first()) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var phoneDisplayName by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Banner Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_tirsal_hero),
                    contentDescription = "شعار ترسال المشفر",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    EncryptedPillBadge(label = "تشفير تام من الطرف إلى الطرف")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isAddingAdditionalAccount) "إضافة حساب آخر إلى ترسال" else "ترسال",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "رسائل فورية، مكالمات آمنة، محادثات سرية مؤقتة",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Mode Switcher (Phone / Email Login / Email Register)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                AuthTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = AuthTab.entries.size),
                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label, maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeTab == AuthTab.PHONE) {
                        if (phoneOtpState.pendingPhone == null) {
                            Text(
                                "تسجيل الدخول برقم الهاتف المحمول",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    OutlinedButton(
                                        onClick = { showCountryMenu = true },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .height(56.dp)
                                            .testTag("country_code_selector")
                                    ) {
                                        Text(selectedCountry.code)
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "اختيار رمز الدولة")
                                    }
                                    DropdownMenu(
                                        expanded = showCountryMenu,
                                        onDismissRequest = { showCountryMenu = false }
                                    ) {
                                        countryDialOptions.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option.label) },
                                                onClick = {
                                                    selectedCountry = option
                                                    showCountryMenu = false
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { ch -> phoneInput = ch.filter { it.isDigit() || it == ' ' } },
                                    label = { Text("رقم الجوال") },
                                    placeholder = { Text("55 123 4567") },
                                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_phone_number")
                                )
                            }

                            Button(
                                onClick = {
                                    otpInput = ""
                                    onRequestPhoneOtp(selectedCountry.code, phoneInput)
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("send_otp_button")
                            ) {
                                Text("إرسال رمز التحقق (OTP)", style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            Text(
                                "أدخل رمز التحقق للرقم ${phoneOtpState.pendingPhone}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "رمز التحقق المؤقت على هذا الجهاز: ${phoneOtpState.generatedCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            AnimatedVisibility(visible = phoneOtpState.isNewUser) {
                                OutlinedTextField(
                                    value = phoneDisplayName,
                                    onValueChange = { phoneDisplayName = it },
                                    label = { Text("الاسم الكامل للحساب الجديد") },
                                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_phone_display_name")
                                )
                            }

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { value -> otpInput = value.filter { it.isDigit() }.take(6) },
                                label = { Text("رمز التحقق (6 أرقام)") },
                                leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_otp_code")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        otpInput = ""
                                        onResetPhoneOtp()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("تغيير الرقم")
                                }
                                Button(
                                    onClick = { onVerifyPhoneOtp(otpInput, phoneDisplayName) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(50.dp)
                                        .testTag("verify_otp_button")
                                ) {
                                    Text("تأكيد والدخول")
                                }
                            }
                        }
                    } else {
                        val isRegisterMode = activeTab == AuthTab.EMAIL_REGISTER
                        AnimatedVisibility(visible = isRegisterMode) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("الاسم الكامل") },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_display_name")
                            )
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("البريد الإلكتروني") },
                            placeholder = { Text("name@example.com") },
                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_email")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("كلمة المرور") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "إظهار أو إخفاء كلمة المرور"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_password")
                        )

                        Button(
                            onClick = {
                                if (isRegisterMode) onRegister(email, displayName, password)
                                else onLogin(email, password)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button")
                        ) {
                            Text(
                                text = if (isRegisterMode) "إنشاء حساب مشفر" else "دخول آمن",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (onCancelAddAccount != null) {
                        OutlinedButton(
                            onClick = onCancelAddAccount,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("العودة للحساب الحالي")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onEnterDemo,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("quick_demo_button")
                        ) {
                            Text("الدخول السريع بحساب تجريبي جاهز")
                        }
                    }
                }
            }

            if (savedAccounts.isNotEmpty() && !isAddingAdditionalAccount) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "الحسابات المسجلة على هذا الجهاز",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(8.dp))
                savedAccounts.forEach { acc ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectSavedAccount(acc.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TirsalAvatar(name = acc.displayName, colorHex = acc.avatarColorHex, size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    acc.email.ifBlank { acc.phoneNumber },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "تبديل",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
