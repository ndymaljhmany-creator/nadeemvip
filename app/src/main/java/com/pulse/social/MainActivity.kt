package com.pulse.social

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val TurquoisePrimary = Color(0xFF0097A7)
private val TurquoiseDark = Color(0xFF006978)
private val TurquoiseLight = Color(0xFFE0F7FA)
private val TurquoiseAccent = Color(0xFF00BCD4)
private val SoftBackground = Color(0xFFF0F7F9)
private val CardSurface = Color(0xFFFFFFFF)
private val TextDark = Color(0xFF0F292E)
private val TextMuted = Color(0xFF5A7378)

private val NadeemColorScheme = lightColorScheme(
    primary = TurquoisePrimary,
    onPrimary = Color.White,
    primaryContainer = TurquoiseLight,
    onPrimaryContainer = TurquoiseDark,
    secondary = TurquoiseAccent,
    onSecondary = Color.White,
    background = SoftBackground,
    onBackground = TextDark,
    surface = CardSurface,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFE6F1F3),
    onSurfaceVariant = TextMuted
)

private data class SavedAccount(
    val fullName: String,
    val email: String,
    val password: String
)

private class AuthStorage(context: Context) {
    private val prefs = context.getSharedPreferences("nadeem_auth_prefs", Context.MODE_PRIVATE)

    fun saveAccount(account: SavedAccount) {
        prefs.edit()
            .putString("acc_${account.email.lowercase()}_name", account.fullName)
            .putString("acc_${account.email.lowercase()}_password", account.password)
            .apply()
    }

    fun findAccount(email: String): SavedAccount? {
        val cleanEmail = email.trim().lowercase()
        val name = prefs.getString("acc_${cleanEmail}_name", null) ?: return null
        val password = prefs.getString("acc_${cleanEmail}_password", null) ?: return null
        return SavedAccount(fullName = name, email = cleanEmail, password = password)
    }

    fun setCurrentSession(name: String, email: String) {
        prefs.edit()
            .putString("session_name", name)
            .putString("session_email", email)
            .apply()
    }

    fun getCurrentSession(): Pair<String, String>? {
        val name = prefs.getString("session_name", null)
        val email = prefs.getString("session_email", null)
        return if (!name.isNullOrBlank() && !email.isNullOrBlank()) {
            name to email
        } else {
            null
        }
    }

    fun clearSession() {
        prefs.edit()
            .remove("session_name")
            .remove("session_email")
            .apply()
    }
}

private data class StoryItem(
    val id: Int,
    val author: String,
    val initial: String,
    val gradientColors: List<Color>,
    val note: String = "",
    val isAddStory: Boolean = false
)

private data class PostComment(
    val author: String,
    val text: String
)

private data class PostItem(
    val id: Int,
    val author: String,
    val timeAgo: String,
    val content: String,
    val likesCount: Int,
    val comments: List<PostComment> = emptyList(),
    val isLiked: Boolean = false
)

private data class ChatContact(
    val id: Int,
    val name: String,
    val lastMessage: String,
    val isOnline: Boolean
)

private data class ChatBubble(
    val text: String,
    val isMe: Boolean
)

private data class ActiveCallState(
    val contactName: String,
    val isVideoCall: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MaterialTheme(colorScheme = NadeemColorScheme) {
                        val context = LocalContext.current
                        val authStorage = remember { AuthStorage(context) }
                        var loggedInUser by remember {
                            mutableStateOf(authStorage.getCurrentSession())
                        }

                        if (loggedInUser == null) {
                            NadeemAuthScreen(
                                authStorage = authStorage,
                                onAuthSuccess = { name, email ->
                                    loggedInUser = name to email
                                }
                            )
                        } else {
                            NadeemMainScreen(
                                currentUserName = loggedInUser!!.first,
                                currentUserEmail = loggedInUser!!.second,
                                onLogout = {
                                    authStorage.clearSession()
                                    loggedInUser = null
                                }
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MaterialTheme(colorScheme = NadeemColorScheme) {
                        Surface(modifier = Modifier.fillMaxSize(), color = SoftBackground) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "تعذر تشغيل واجهة نديم",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TurquoiseDark
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = e.localizedMessage ?: "خطأ غير متوقع أثناء التهيئة",
                                    fontSize = 14.sp,
                                    color = TextMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NadeemAuthScreen(
    authStorage: AuthStorage,
    onAuthSuccess: (userName: String, email: String) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        TurquoiseDark,
                        TurquoisePrimary,
                        TurquoiseAccent.copy(alpha = 0.25f),
                        SoftBackground
                    )
                )
            )
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(92.dp),
                shape = CircleShape,
                color = CardSurface,
                shadowElevation = 10.dp
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TurquoiseLight, CardSurface)
                            )
                        )
                ) {
                    Text(
                        text = "نديم",
                        color = TurquoisePrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "nadeem",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "مجتمعك الاجتماعي العصري بلون التركواز",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = CardSurface,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftBackground)
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (!isRegisterMode) TurquoisePrimary else Color.Transparent)
                                .clickable {
                                    isRegisterMode = false
                                    errorMessage = null
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "تسجيل الدخول",
                                color = if (!isRegisterMode) Color.White else TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isRegisterMode) TurquoisePrimary else Color.Transparent)
                                .clickable {
                                    isRegisterMode = true
                                    errorMessage = null
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "إنشاء حساب",
                                color = if (isRegisterMode) Color.White else TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    AnimatedVisibility(visible = isRegisterMode) {
                        Column {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    errorMessage = null
                                },
                                label = { Text("الاسم الكامل") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = TurquoisePrimary)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TurquoisePrimary,
                                    unfocusedBorderColor = TurquoisePrimary.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        label = { Text("البريد الإلكتروني") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = TurquoisePrimary)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TurquoisePrimary,
                            unfocusedBorderColor = TurquoisePrimary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        label = { Text("كلمة المرور") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = TurquoisePrimary)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    tint = TextMuted
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TurquoisePrimary,
                            unfocusedBorderColor = TurquoisePrimary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedVisibility(visible = errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
