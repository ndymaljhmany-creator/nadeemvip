package com.pulse.social

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import java.util.Locale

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

private enum class MediaKind {
    NONE,
    IMAGE,
    VIDEO
}

private data class MediaAttachment(
    val kind: MediaKind = MediaKind.NONE,
    val uriString: String? = null,
    val label: String = ""
)

private data class SavedAccount(
    val fullName: String,
    val email: String,
    val password: String,
    val bio: String = "أهلاً بكم في حسابي على نديم ✨",
    val city: String = "دمشق"
)

private class AuthStorage(context: Context) {
    private val prefs = context.getSharedPreferences("nadeem_auth_prefs", Context.MODE_PRIVATE)

    fun saveAccount(account: SavedAccount) {
        val key = account.email.trim().lowercase()
        prefs.edit()
            .putString("acc_${key}_name", account.fullName)
            .putString("acc_${key}_password", account.password)
            .putString("acc_${key}_bio", account.bio)
            .putString("acc_${key}_city", account.city)
            .apply()
    }

    fun updateProfile(email: String, name: String, bio: String, city: String) {
        val key = email.trim().lowercase()
        prefs.edit()
            .putString("acc_${key}_name", name)
            .putString("acc_${key}_bio", bio)
            .putString("acc_${key}_city", city)
            .putString("session_name", name)
            .apply()
    }

    fun findAccount(email: String): SavedAccount? {
        val cleanEmail = email.trim().lowercase()
        val name = prefs.getString("acc_${cleanEmail}_name", null) ?: return null
        val password = prefs.getString("acc_${cleanEmail}_password", null) ?: return null
        val bio = prefs.getString("acc_${cleanEmail}_bio", "أهلاً بكم في حسابي على نديم ✨") ?: ""
        val city = prefs.getString("acc_${cleanEmail}_city", "دمشق") ?: "دمشق"
        return SavedAccount(
            fullName = name,
            email = cleanEmail,
            password = password,
            bio = bio,
            city = city
        )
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
    val attachment: MediaAttachment = MediaAttachment(),
    val likesCount: Int,
    val comments: List<PostComment> = emptyList(),
    val isLiked: Boolean = false
)

private data class FriendItem(
    val id: Int,
    val name: String,
    val mutualFriends: Int,
    val city: String,
    val lastMessage: String,
    val isOnline: Boolean,
    val isFriend: Boolean = true,
    val isRequested: Boolean = false
)

private data class GroupItem(
    val id: Int,
    val name: String,
    val description: String,
    val membersCount: Int,
    val isJoined: Boolean,
    val accentColor: Color
)

private data class ChatBubble(
    val senderName: String,
    val text: String,
    val timeText: String,
    val isMe: Boolean,
    val attachment: MediaAttachment = MediaAttachment()
)

private data class ActiveCallState(
    val contactName: String,
    val isVideoCall: Boolean
)

private fun uriToDisplayLabel(uri: Uri?, defaultKind: MediaKind): String {
    if (uri == null) return if (defaultKind == MediaKind.VIDEO) "فيديو مرفق" else "صورة مرفقة"
    val last = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
    return if (!last.isNullOrBlank() && last.length <= 36) last
    else if (defaultKind == MediaKind.VIDEO) "مقطع فيديو من الجهاز"
    else "صورة من الجهاز"
}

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
                                authStorage = authStorage,
                                currentUserName = loggedInUser!!.first,
                                currentUserEmail = loggedInUser!!.second,
                                onUserNameUpdated = { updatedName ->
                                    loggedInUser = updatedName to loggedInUser!!.second
                                },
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
private fun MediaPreviewCard(
    attachment: MediaAttachment,
    onRemove: (() -> Unit)? = null,
    onPreviewClick: (() -> Unit)? = null,
    darkSurface: Boolean = false
) {
    if (attachment.kind == MediaKind.NONE) return

    val isVideo = attachment.kind == MediaKind.VIDEO
    val bgColor = if (darkSurface) Color.White.copy(alpha = 0.16f) else TurquoiseLight.copy(alpha = 0.65f)
    val fgColor = if (darkSurface) Color.White else TurquoiseDark

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onPreviewClick != null) Modifier.clickable(onClick = onPreviewClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isVideo) TurquoiseDark else TurquoisePrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVideo) Icons.Filled.PlayCircle else Icons.Filled.Image,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isVideo) "فيديو مرفق" else "صورة مرفقة",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                Text(
                    text = attachment.label.ifBlank { if (isVideo) "مقطع فيديو" else "صورة" },
                    fontSize = 12.sp,
                    color = if (darkSurface) Color.White.copy(alpha = 0.85f) else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إزالة المرفق",
                        tint = fgColor,
                        modifier = Modifier.size(18.dp)
                    )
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
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            val cleanEmail = email.trim().lowercase()
                            val cleanPass = password.trim()
                            val cleanName = fullName.trim()

                            if (isRegisterMode && cleanName.isEmpty()) {
                                errorMessage = "يرجى إدخال الاسم الكامل"
                                return@Button
                            }
                            if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
                                errorMessage = "يرجى إدخال بريد إلكتروني صحيح"
                                return@Button
                            }
                            if (cleanPass.length < 4) {
                                errorMessage = "كلمة المرور يجب أن تكون 4 أحرف على الأقل"
                                return@Button
                            }

                            if (isRegisterMode) {
                                val existing = authStorage.findAccount(cleanEmail)
                                if (existing != null) {
                                    errorMessage = "هذا البريد مسجل مسبقاً، انتقل إلى تسجيل الدخول"
                                    return@Button
                                }
                                authStorage.saveAccount(
                                    SavedAccount(
                                        fullName = cleanName,
                                        email = cleanEmail,
                                        password = cleanPass
                                    )
                                )
                                authStorage.setCurrentSession(cleanName, cleanEmail)
                                onAuthSuccess(cleanName, cleanEmail)
                            } else {
                                val saved = authStorage.findAccount(cleanEmail)
                                if (saved != null && saved.password != cleanPass) {
                                    errorMessage = "كلمة المرور غير صحيحة"
                                    return@Button
                                }
                                val resolvedName = saved?.fullName
                                    ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                                authStorage.setCurrentSession(resolvedName, cleanEmail)
                                onAuthSuccess(resolvedName, cleanEmail)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TurquoisePrimary,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (isRegisterMode) "إنشاء الحساب الآن" else "دخول إلى nadeem",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NadeemMainScreen(
    authStorage: AuthStorage,
    currentUserName: String,
    currentUserEmail: String,
    onUserNameUpdated: (String) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var newPostText by remember { mutableStateOf("") }
    var draftPostAttachment by remember { mutableStateOf(MediaAttachment()) }
    var nextId by remember { mutableIntStateOf(200) }
    var activeCall by remember { mutableStateOf<ActiveCallState?>(null) }
    var activeCommentPostId by remember { mutableStateOf<Int?>(null) }
    var activeChatFriend by remember { mutableStateOf<FriendItem?>(null) }
    var activeGroupChat by remember { mutableStateOf<GroupItem?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var infoBannerMessage by remember { mutableStateOf<String?>(null) }

    val postImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draftPostAttachment = MediaAttachment(
                kind = MediaKind.IMAGE,
                uriString = uri.toString(),
                label = uriToDisplayLabel(uri, MediaKind.IMAGE)
            )
        }
    }

    val postVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draftPostAttachment = MediaAttachment(
                kind = MediaKind.VIDEO,
                uriString = uri.toString(),
                label = uriToDisplayLabel(uri, MediaKind.VIDEO)
            )
        }
    }

    val savedAccount = remember(currentUserEmail, currentUserName) {
        authStorage.findAccount(currentUserEmail)
    }
    var bioText by remember(currentUserEmail) {
        mutableStateOf(savedAccount?.bio ?: "أهلاً بكم في حسابي على نديم ✨")
    }
    var cityText by remember(currentUserEmail) {
        mutableStateOf(savedAccount?.city ?: "دمشق")
    }
    var showOnlineStatus by remember { mutableStateOf(true) }
    var privateMessagesAllowed by remember { mutableStateOf(true) }
    var friendRequestsAllowed by remember { mutableStateOf(true) }
    var soundNotifications by remember { mutableStateOf(true) }
    var pushNotifications by remember { mutableStateOf(true) }
    var hdVideoCalls by remember { mutableStateOf(true) }
    var autoSaveMedia by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("العربية") }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val stories = remember {
        mutableStateListOf(
            StoryItem(1, "قصتك", "+", listOf(TurquoisePrimary, TurquoiseAccent), isAddStory = true),
            StoryItem(2, "سارة", "س", listOf(Color(0xFF00ACC1), Color(0xFF006978)), note = "أجواء جميلة اليوم في نديم"),
            StoryItem(3, "كريم", "ك", listOf(Color(0xFF0288D1), Color(0xFF00838F)), note = "نختبر المكالمات والواجهات الجديدة"),
            StoryItem(4, "ليلى", "ل", listOf(Color(0xFF0097A7), Color(0xFF26A69A)), note = "صباح التركواز والنشاط"),
            StoryItem(5, "طارق", "ط", listOf(Color(0xFF006064), Color(0xFF00ACC1)), note = "تواصل سريع وسلس")
        )
    }

    val posts = remember {
        mutableStateListOf(
            PostItem(
                id = 1,
                author = "سارة المنصور",
                timeAgo = "منذ 15 دقيقة",
                content = "أهلاً بالجميع في منصة nadeem! واجهة عصرية ناعمة واللون التركوازي المزرق يمنح إحساساً مريحاً جداً.",
                likesCount = 24,
                comments = listOf(PostComment("كريم حسن", "واجهة مرتبة وهادئة جداً!")),
                isLiked = false
            ),
            PostItem(
                id = 2,
                author = "كريم حسن",
                timeAgo = "منذ ساعة",
                content = "أضفنا المجموعات والقائمة الشاملة للإعدادات لتجربة متكاملة على نديم.",
                likesCount = 41,
                comments = listOf(PostComment("سارة المنصور", "خطوة رائعة جداً")),
                isLiked = true
            )
        )
    }

    val people = remember {
        mutableStateListOf(
            FriendItem(1, "سارة المنصور", 12, "دمشق", "شفت التحديث الجديد لـ nadeem؟", isOnline = true, isFriend = true),
            FriendItem(2, "كريم حسن", 8, "حلب", "ممتاز، الواجهة طالعة حديثة جداً", isOnline = true, isFriend = true),
            FriendItem(3, "ليلى محمود", 5, "حمص", "يعطيك العافية على التصميم", isOnline = false, isFriend = true),
            FriendItem(4, "رامي الخالد", 14, "دمشق", "أهلاً بك في نديم", isOnline = true, isFriend = false),
            FriendItem(5, "نور الدين", 6, "اللاذقية", "مرحباً صديقي", isOnline = false, isFriend = false),
            FriendItem(6, "هبة العمر", 9, "دمشق", "كيف حالك اليوم؟", isOnline = true, isFriend = false)
        )
    }

    val groups = remember {
        mutableStateListOf(
            GroupItem(1, "مجتمع مطوري نديم", "مناقشة التطوير، الواجهات، والأفكار الجديدة", 128, isJoined = true, accentColor = TurquoisePrimary),
            GroupItem(2, "أصدقاء دمشق والشرق", "لقاءات، أخبار، وتواصل يومي بين الأعضاء", 340, isJoined = true, accentColor = TurquoiseDark),
            GroupItem(3, "تصميم وواجهات عصرية", "مشاركة التصاميم والألوان واللمسات الجمالية", 86, isJoined = false, accentColor = Color(0xFF0288D1)),
            GroupItem(4, "نادي القراءة والحوار", "كتب، مقالات، ونقاشات أسبوعية ممتعة", 64, isJoined = false, accentColor = Color(0xFF00838F))
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = CardSurface,
                shadowElevation = 2.dp
            ) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(TurquoisePrimary, TurquoiseDark))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ن",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "nadeem",
                                color = TurquoisePrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = SoftBackground,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(38.dp)
                                .clickable { selectedTab = 3 }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "الدردشة",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = TurquoiseLight,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(38.dp)
                                .clickable { selectedTab = 4 }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = currentUserName.take(1).ifEmpty { "ن" },
                                    color = TurquoiseDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
                )
            }
        },
        bottomBar = {
            Surface(
                color = CardSurface,
                shadowElevation = 8.dp
            ) {
                NavigationBar(
                    containerColor = CardSurface,
                    tonalElevation = 0.dp
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = TurquoisePrimary,
                        selectedTextColor = TurquoiseDark,
                        indicatorColor = TurquoiseLight,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )

                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "الرئيسية"
                            )
                        },
                        label = { Text("الرئيسية", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 1) Icons.Filled.Group else Icons.Outlined.Group,
                                contentDescription = "الأصدقاء"
                            )
                        },
                        label = { Text("الأصدقاء", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Filled.Groups else Icons.Outlined.Groups,
                                contentDescription = "المجموعات"
                            )
                        },
                        label = { Text("المجموعات", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 3) Icons.Filled.Chat else Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "الدردشة"
                            )
                        },
                        label = { Text("الدردشة", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 4) Icons.Filled.Person else Icons.Outlined.PersonOutline,
                                contentDescription = "حسابي"
                            )
                        },
                        label = { Text("حسابي", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                    )
                }
            }
        },
        containerColor = SoftBackground
    ) { innerPadding ->
        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = CardSurface,
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        ) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(stories, key = { it.id }) { story ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable {
                                                if (story.isAddStory) {
                                                    nextId++
                                                    stories.add(
                                                        1,
                                                        StoryItem(
                                                            id = nextId,
                                                            author = currentUserName.substringBefore(" "),
                                                            initial = currentUserName.take(1).ifEmpty { "ن" },
                                                            gradientColors = listOf(TurquoisePrimary, TurquoiseDark),
                                                            note = "قصة جديدة من ${currentUserName.substringBefore(" ")}"
                                                        )
                                                    )
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (story.isAddStory) {
                                                        Brush.linearGradient(listOf(TurquoiseLight, TurquoiseLight))
                                                    } else {
                                                        Brush.linearGradient(story.gradientColors)
                                                    }
                                                )
                                                .border(
                                                    width = 2.5.dp,
                                                    color = if (story.isAddStory) TurquoisePrimary else TurquoiseAccent,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = story.initial,
                                                color = if (story.isAddStory) TurquoisePrimary else Color.White,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = story.author,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CardSurface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(TurquoisePrimary, TurquoiseDark))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = currentUserName.take(1).ifEmpty { "ن" },
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    OutlinedTextField(
                                        value = newPostText,
                                        onValueChange = { newPostText = it },
                                        placeholder = {
                                            Text(
                                                "بماذا تفكر يا ${currentUserName.substringBefore(" ")}؟",
                                                color = TextMuted,
                                                fontSize = 14.sp
                                            )
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TurquoisePrimary,
                                            unfocusedBorderColor = SoftBackground,
                                            focusedContainerColor = SoftBackground.copy(alpha = 0.5f),
                                            unfocusedContainerColor = SoftBackground.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (draftPostAttachment.kind != MediaKind.NONE) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    MediaPreviewCard(
                                        attachment = draftPostAttachment,
                                        onRemove = { draftPostAttachment = MediaAttachment() }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = SoftBackground)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                postImagePicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Image,
                                                contentDescription = "إضافة صورة",
                                                tint = TurquoisePrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("صورة", color = TurquoiseDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                postVideoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Videocam,
                                                contentDescription = "إضافة فيديو",
                                                tint = TurquoiseDark,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("فيديو", color = TurquoiseDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val text = newPostText.trim()
                                            if (text.isNotEmpty() || draftPostAttachment.kind != MediaKind.NONE) {
                                                nextId++
                                                val finalText = text.ifEmpty {
                                                    if (draftPostAttachment.kind == MediaKind.VIDEO) "شارك مقطع فيديو"
                                                    else "شارك صورة"
                                                }
                                                posts.add(
                                                    0,
                                                    PostItem(
                                                        id = nextId,
                                                        author = currentUserName,
                                                        timeAgo = "الآن",
                                                        content = finalText,
                                                        attachment = draftPostAttachment,
                                                        likesCount = 0,
                                                        comments = emptyList(),
                                                        isLiked = false
                                                    )
                                                )
                                                newPostText = ""
                                                draftPostAttachment = MediaAttachment()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                                    ) {
                                        Text("نشر", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    items(posts, key = { it.id }) { post ->
                        val index = posts.indexOfFirst { it.id == post.id }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CardSurface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(TurquoiseLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = post.author.take(1),
                                            color = TurquoiseDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = post.author,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = TextDark
                                        )
                                        Text(
                                            text = post.timeAgo,
                                            fontSize = 12.sp,
                                            color = TextMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = post.content,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = TextDark
                                )

                                if (post.attachment.kind != MediaKind.NONE) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    MediaPreviewCard(
                                        attachment = post.attachment,
                                        onPreviewClick = {
                                            infoBannerMessage =
                                                if (post.attachment.kind == MediaKind.VIDEO)
                                                    "معاينة الفيديو: ${post.attachment.label}"
                                                else
                                                    "معاينة الصورة: ${post.attachment.label}"
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = SoftBackground)
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    TextButton(
                                        onClick = {
                                            if (index != -1) {
                                                val current = posts[index]
                                                val nowLiked = !current.isLiked
                                                posts[index] = current.copy(
                                                    isLiked = nowLiked,
                                                    likesCount = if (nowLiked) current.likesCount + 1 else (current.likesCount - 1).coerceAtLeast(0)
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (post.isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = null,
                                            tint = if (post.isLiked) TurquoisePrimary else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "أعجبني (${post.likesCount})",
                                            color = if (post.isLiked) TurquoisePrimary else TextMuted,
                                            fontWeight = if (post.isLiked) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }

                                    TextButton(
                                        onClick = { activeCommentPostId = post.id },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ModeComment,
                                            contentDescription = null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "تعليق (${post.comments.size})",
                                            color = TextMuted,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                FacebookStyleFriendsTab(
                    people = people,
                    innerPadding = innerPadding,
                    onOpenChat = { friend -> activeChatFriend = friend },
                    onStartCall = { friend, isVideo ->
                        activeCall = ActiveCallState(friend.name, isVideo)
                    }
                )
            }

            2 -> {
                FacebookStyleGroupsTab(
                    groups = groups,
                    innerPadding = innerPadding,
                    onCreateGroupClick = { showCreateGroupDialog = true },
                    onOpenGroupChat = { group -> activeGroupChat = group }
                )
            }

            3 -> {
                val friendChats = people.filter { it.isFriend }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "الدردشات",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                    }
                    items(friendChats, key = { it.id }) { chat ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CardSurface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeChatFriend = chat }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(TurquoiseLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = chat.name.take(1),
                                            color = TurquoiseDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                    }
                                    if (chat.isOnline) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF2ECC71))
                                                .border(2.dp, CardSurface, CircleShape)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chat.name,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = chat.lastMessage,
                                        fontSize = 13.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        activeCall = ActiveCallState(chat.name, isVideoCall = false)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = "مكالمة صوتية",
                                        tint = TurquoisePrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        activeCall = ActiveCallState(chat.name, isVideoCall = true)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = "مكالمة فيديو",
                                        tint = TurquoiseDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                FacebookStyleProfileAndSettingsTab(
                    userName = currentUserName,
                    userEmail = currentUserEmail,
                    bio = bioText,
                    city = cityText,
                    friendsCount = people.count { it.isFriend },
                    groupsCount = groups.count { it.isJoined },
                    postsCount = posts.count { it.author == currentUserName } + 12,
                    showOnlineStatus = showOnlineStatus,
                    privateMessagesAllowed = privateMessagesAllowed,
                    friendRequestsAllowed = friendRequestsAllowed,
                    soundNotifications = soundNotifications,
                    pushNotifications = pushNotifications,
                    hdVideoCalls = hdVideoCalls,
                    autoSaveMedia = autoSaveMedia,
                    selectedLanguage = selectedLanguage,
                    innerPadding = innerPadding,
                    onEditProfileClick = { showEditProfileDialog = true },
                    onToggleOnlineStatus = { showOnlineStatus = it },
                    onTogglePrivateMessages = { privateMessagesAllowed = it },
                    onToggleFriendRequests = { friendRequestsAllowed = it },
                    onToggleSound = { soundNotifications = it },
                    onTogglePush = { pushNotifications = it },
                    onToggleHdCalls = { hdVideoCalls = it },
                    onToggleAutoSaveMedia = { autoSaveMedia = it },
                    onCycleLanguage = {
                        selectedLanguage = if (selectedLanguage == "العربية") "English" else "العربية"
                        infoBannerMessage = "تم اختيار اللغة: $selectedLanguage"
                    },
                    onShowInfo = { msg -> infoBannerMessage = msg },
                    onLogout = onLogout
                )
            }
        }

        if (showCreateGroupDialog) {
            var groupName by remember { mutableStateOf("") }
            var groupDesc by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { showCreateGroupDialog = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = CardSurface,
                title = {
                    Text(
                        text = "إنشاء مجموعة جديدة",
                        color = TurquoiseDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = groupName,
                            onValueChange = { groupName = it },
                            label = { Text("اسم المجموعة") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = groupDesc,
                            onValueChange = { groupDesc = it },
                            label = { Text("وصف المجموعة") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val cleanName = groupName.trim()
                            if (cleanName.isNotEmpty()) {
                                nextId++
                                groups.add(
                                    0,
                                    GroupItem(
                                        id = nextId,
                                        name = cleanName,
                                        description = groupDesc.trim().ifEmpty { "مجموعة جديدة على نديم" },
                                        membersCount = 1,
                                        isJoined = true,
                                        accentColor = TurquoisePrimary
                                    )
                                )
                                showCreateGroupDialog = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                    ) {
                        Text("إنشاء", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateGroupDialog = false }) {
                        Text("إلغاء", color = TextMuted)
                    }
                }
            )
        }

        activeGroupChat?.let { group ->
            FacebookStyleGroupChatSheet(
                group = group,
                currentUserName = currentUserName,
                onDismiss = { activeGroupChat = null },
                onPreviewAttachment = { att ->
                    infoBannerMessage =
                        if (att.kind == MediaKind.VIDEO) "فيديو في المجموعة: ${att.label}"
                        else "صورة في المجموعة: ${att.label}"
                }
            )
        }

        if (showEditProfileDialog) {
            var editName by remember { mutableStateOf(currentUserName) }
            var editBio by remember { mutableStateOf(bioText) }
            var editCity by remember { mutableStateOf(cityText) }

            AlertDialog(
                onDismissRequest = { showEditProfileDialog = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = CardSurface,
                title = {
                    Text(
                        text = "تعديل الملف الشخصي",
                        color = TurquoiseDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("الاسم الكامل") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editCity,
                            onValueChange = { editCity = it },
                            label = { Text("المدينة") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { editBio = it },
                            label = { Text("النبذة التعريفية") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val finalName = editName.trim().ifEmpty { currentUserName }
                            val finalBio = editBio.trim().ifEmpty { "أهلاً بكم في حسابي على نديم ✨" }
                            val finalCity = editCity.trim().ifEmpty { "دمشق" }
                            authStorage.updateProfile(
                                email = currentUserEmail,
                                name = finalName,
                                bio = finalBio,
                                city = finalCity
                            )
                            bioText = finalBio
                            cityText = finalCity
                            onUserNameUpdated(finalName)
                            showEditProfileDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                    ) {
                        Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditProfileDialog = false }) {
                        Text("إلغاء", color = TextMuted)
                    }
                }
            )
        }

        infoBannerMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { infoBannerMessage = null },
                shape = RoundedCornerShape(22.dp),
                containerColor = CardSurface,
                title = {
                    Text("نديم", color = TurquoiseDark, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(msg, color = TextDark, fontSize = 14.sp)
                },
                confirmButton = {
                    Button(
                        onClick = { infoBannerMessage = null },
                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                    ) {
                        Text("حسناً", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        activeChatFriend?.let { friend ->
            val friendIdx = people.indexOfFirst { it.id == friend.id }
            FacebookStyleChatSheet(
                friend = friend,
                onDismiss = { activeChatFriend = null },
                onLastMessageChange = { newLast ->
                    if (friendIdx != -1) {
                        people[friendIdx] = people[friendIdx].copy(lastMessage = newLast)
                    }
                },
                onPreviewAttachment = { att ->
                    infoBannerMessage =
                        if (att.kind == MediaKind.VIDEO) "فيديو في المحادثة: ${att.label}"
                        else "صورة في المحادثة: ${att.label}"
                },
                onStartVoiceCall = {
                    activeChatFriend = null
                    activeCall = ActiveCallState(friend.name, isVideoCall = false)
                },
                onStartVideoCall = {
                    activeChatFriend = null
                    activeCall = ActiveCallState(friend.name, isVideoCall = true)
                }
            )
        }

        activeCommentPostId?.let { postId ->
            val postIndex = posts.indexOfFirst { it.id == postId }
            if (postIndex != -1) {
                var commentInput by remember(postId) { mutableStateOf("") }
                val targetPost = posts[postIndex]

                AlertDialog(
                    onDismissRequest = { activeCommentPostId = null },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = CardSurface,
                    title = {
                        Text(
                            text = "تعليقات منشور ${targetPost.author}",
                            color = TurquoiseDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (targetPost.comments.isEmpty()) {
                                Text(
                                    text = "لا توجد تعليقات بعد.",
                                    color = TextMuted,
                                    fontSize = 13.sp
                                )
                            } else {
                                targetPost.comments.forEach { comment ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SoftBackground,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = comment.author,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = TurquoiseDark
                                            )
                                            Text(
                                                text = comment.text,
                                                fontSize = 13.sp,
                                                color = TextDark
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = commentInput,
                                onValueChange = { commentInput = it },
                                placeholder = { Text("اكتب تعليقاً...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val clean = commentInput.trim()
                                if (clean.isNotEmpty()) {
                                    posts[postIndex] = targetPost.copy(
                                        comments = targetPost.comments + PostComment(
                                            author = currentUserName,
                                            text = clean
                                        )
                                    )
                                    commentInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                        ) {
                            Text("إضافة", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { activeCommentPostId = null }) {
                            Text("إغلاق", color = TextMuted)
                        }
                    }
                )
            }
        }

        activeCall?.let { call ->
            NadeemCallDialog(
                contactName = call.contactName,
                isVideoCall = call.isVideoCall,
                onDismiss = { activeCall = null }
            )
        }
    }
}

@Composable
private fun FacebookStyleGroupsTab(
    groups: MutableList<GroupItem>,
    innerPadding: PaddingValues,
    onCreateGroupClick: () -> Unit,
    onOpenGroupChat: (GroupItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "المجموعات",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextDark
                )
                Button(
                    onClick = onCreateGroupClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إنشاء مجموعة", fontWeight = FontWeight.Bold, fontSize = 13.sp, softWrap = false, maxLines = 1)
                }
            }
        }

        items(groups, key = { it.id }) { group ->
            val idx = groups.indexOfFirst { it.id == group.id }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGroupChat(group) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(group.accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.name,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "${group.membersCount} عضو",
                                fontSize = 12.sp,
                                color = TurquoisePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                if (idx != -1) {
                                    val cur = groups[idx]
                                    val nextJoined = !cur.isJoined
                                    groups[idx] = cur.copy(
                                        isJoined = nextJoined,
                                        membersCount = if (nextJoined) cur.membersCount + 1 else (cur.membersCount - 1).coerceAtLeast(1)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (group.isJoined) TurquoiseLight else TurquoisePrimary,
                                contentColor = if (group.isJoined) TurquoiseDark else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (group.isJoined) "منضم" else "انضمام",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = group.description,
                        fontSize = 13.sp,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FacebookStyleGroupChatSheet(
    group: GroupItem,
    currentUserName: String,
    onDismiss: () -> Unit,
    onPreviewAttachment: (MediaAttachment) -> Unit
) {
    var msgText by remember(group.id) { mutableStateOf("") }
    var draftAttachment by remember(group.id) { mutableStateOf(MediaAttachment()) }
    var bubbles by remember(group.id) {
        mutableStateOf(
            listOf(
                ChatBubble("سارة المنصور", "أهلاً بكم في مجموعة ${group.name} 👋", "17:45", isMe = false),
                ChatBubble("كريم حسن", "شاركونا أفكاركم هنا", "17:50", isMe = false)
            )
        )
    }

    val groupImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draftAttachment = MediaAttachment(
                kind = MediaKind.IMAGE,
                uriString = uri.toString(),
                label = uriToDisplayLabel(uri, MediaKind.IMAGE)
            )
        }
    }

    val groupVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draftAttachment = MediaAttachment(
                kind = MediaKind.VIDEO,
                uriString = uri.toString(),
                label = uriToDisplayLabel(uri, MediaKind.VIDEO)
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "رجوع",
                        tint = TextDark
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(group.accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = Color.White)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(group.name, fontWeight = FontWeight.Bold, color = TextDark, fontSize = 16.sp)
                    Text("${group.membersCount} عضو", fontSize = 12.sp, color = TextMuted)
                }
            }

            HorizontalDivider(color = SoftBackground)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(SoftBackground)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(bubbles) { bubble ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (bubble.isMe) Alignment.Start else Alignment.End
                    ) {
                        if (!bubble.isMe) {
                            Text(
                                text = bubble.senderName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TurquoiseDark,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (bubble.isMe) TurquoisePrimary else CardSurface,
                            shadowElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (bubble.attachment.kind != MediaKind.NONE) {
                                    MediaPreviewCard(
                                        attachment = bubble.attachment,
                                        onPreviewClick = { onPreviewAttachment(bubble.attachment) },
                                        darkSurface = bubble.isMe
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                Text(
                                    text = bubble.text,
                                    color = if (bubble.isMe) Color.White else TextDark,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(bubble.timeText, fontSize = 10.sp, color = TextMuted)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (draftAttachment.kind != MediaKind.NONE) {
                    MediaPreviewCard(
                        attachment = draftAttachment,
                        onRemove = { draftAttachment = MediaAttachment() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            groupImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "إرسال صورة", tint = TurquoisePrimary)
                    }
                    IconButton(
                        onClick = {
                            groupVideoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.Videocam, contentDescription = "إرسال فيديو", tint = TurquoiseDark)
                    }
                    OutlinedTextField(
                        value = msgText,
                        onValueChange = { msgText = it },
                        placeholder = { Text("اكتب رسالة للمجموعة...", fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = TurquoisePrimary,
                        modifier = Modifier
                            .size(46.dp)
                            .clickable {
                                val clean = msgText.trim()
                                if (clean.isNotEmpty() || draftAttachment.kind != MediaKind.NONE) {
                                    val finalText = clean.ifEmpty {
                                        if (draftAttachment.kind == MediaKind.VIDEO) "أرسل مقطع فيديو"
                                        else "أرسل صورة"
                                    }
                                    bubbles = bubbles + ChatBubble(
                                        senderName = currentUserName,
                                        text = finalText,
                                        timeText = "الآن",
                                        isMe = true,
                                        attachment = draftAttachment
                                    )
                                    msgText = ""
                                    draftAttachment = MediaAttachment()
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FacebookStyleFriendsTab(
    people: MutableList<FriendItem>,
    innerPadding: PaddingValues,
    onOpenChat: (FriendItem) -> Unit,
    onStartCall: (FriendItem, Boolean) -> Unit
) {
    var filterMode by remember { mutableIntStateOf(0) }

    val friendsList = people.filter { it.isFriend }
    val suggestionsList = people.filter { !it.isFriend }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "الأصدقاء",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterMode == 0,
                    onClick = { filterMode = 0 },
                    label = { Text("الكل", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TurquoisePrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = filterMode == 1,
                    onClick = { filterMode = 1 },
                    label = { Text("أصدقائي (${friendsList.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TurquoisePrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = filterMode == 2,
                    onClick = { filterMode = 2 },
                    label = { Text("إضافة صديق", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TurquoisePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        if (filterMode == 0 || filterMode == 1) {
            item {
                Text(
                    text = "قائمة الأصدقاء",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TurquoiseDark
                )
            }
            items(friendsList, key = { "friend_${it.id}" }) { friend ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CardSurface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(TurquoiseLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = friend.name.take(1),
                                color = TurquoiseDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = friend.name,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${friend.mutualFriends} أصدقاء مشتركين • ${friend.city}",
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onStartCall(friend, false) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "اتصال صوتي",
                                tint = TurquoisePrimary
                            )
                        }
                        IconButton(
                            onClick = { onStartCall(friend, true) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = "مكالمة فيديو",
                                tint = TurquoiseDark
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TurquoisePrimary,
                            modifier = Modifier.clickable { onOpenChat(friend) }
                        ) {
                            Text(
                                text = "مراسلة",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filterMode == 0 || filterMode == 2) {
            item {
                Text(
                    text = "أشخاص قد تعرفهم (إضافة صديق)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TurquoiseDark
                )
            }
            items(suggestionsList, key = { "sug_${it.id}" }) { person ->
                val idx = people.indexOfFirst { it.id == person.id }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CardSurface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(TurquoiseLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = person.name.take(1),
                                color = TurquoiseDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = person.name,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${person.mutualFriends} أصدقاء مشتركين • ${person.city}",
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (idx != -1) {
                                    val current = people[idx]
                                    val nextRequested = !current.isRequested
                                    people[idx] = current.copy(
                                        isRequested = nextRequested,
                                        isFriend = nextRequested
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (person.isFriend) TurquoiseLight else TurquoisePrimary,
                                contentColor = if (person.isFriend) TurquoiseDark else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (person.isFriend) Icons.Filled.Check else Icons.Filled.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (person.isFriend) "صديق" else "إضافة صديق",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FacebookStyleChatSheet(
    friend: FriendItem,
    onDismiss: () -> Unit,
    onLastMessageChange: (String) -> Unit,
    onPreviewAttachment: (MediaAttachment) -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit
) {
    var replyText by remember(friend.id) { mutableStateOf("") }
    var draftAttachment by remember(friend.id) { mutableStateOf(MediaAttachment()) }
    var bubbles by remember(friend.id) {
        mutableStateOf(
            listOf(
                ChatBubble(friend.name, "أهلاً بك! كيف يمكنني مساعدتك اليوم؟", "17:50", isMe = false),
                ChatBubble(friend.name, friend.lastMessage, "17:55", isMe = false)
            )
        )
    }

    val chatImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draftAttachment = MediaAttachment(
                kind = MediaKind.IMAGE,
                uriString = uri.toString(),
                label = uriToDisplayLabel(uri, MediaKind.IMAGE)
            )
        }
    }

    val chatVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draftAttachment = MediaAttachment(
                kind = MediaKind.VIDEO,
                uriString = uri.toString(),
                label = uriToDisplayLabel(uri, MediaKind.VIDEO)
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "رجوع",
                        tint = TextDark
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(TurquoiseLight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = friend.name.take(1),
                        color = TurquoiseDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = friend.name,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (friend.isOnline) "نشط الآن" else "غير متصل",
                        fontSize = 12.sp,
                        color = if (friend.isOnline) TurquoisePrimary else TextMuted
                    )
                }
                IconButton(onClick = onStartVoiceCall) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "مكالمة صوتية",
                        tint = TurquoisePrimary
                    )
                }
                IconButton(onClick = onStartVideoCall) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = "مكالمة فيديو",
                        tint = TurquoiseDark
                    )
                }
            }

            HorizontalDivider(color = SoftBackground)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(SoftBackground)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(bubbles) { bubble ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (bubble.isMe) Alignment.Start else Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (bubble.isMe) 4.dp else 18.dp,
                                bottomEnd = if (bubble.isMe) 18.dp else 4.dp
                            ),
                            color = if (bubble.isMe) TurquoisePrimary else CardSurface,
                            shadowElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (bubble.attachment.kind != MediaKind.NONE) {
                                    MediaPreviewCard(
                                        attachment = bubble.attachment,
                                        onPreviewClick = { onPreviewAttachment(bubble.attachment) },
                                        darkSurface = bubble.isMe
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                Text(
                                    text = bubble.text,
                                    color = if (bubble.isMe) Color.White else TextDark,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = bubble.timeText,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (draftAttachment.kind != MediaKind.NONE) {
                    MediaPreviewCard(
                        attachment = draftAttachment,
                        onRemove = { draftAttachment = MediaAttachment() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            chatImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "إرسال صورة", tint = TurquoisePrimary)
                    }
                    IconButton(
                        onClick = {
                            chatVideoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.Videocam, contentDescription = "إرسال فيديو", tint = TurquoiseDark)
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("اكتب رسالة في نديم...", fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = TurquoisePrimary,
                        modifier = Modifier
                            .size(46.dp)
                            .clickable {
                                val clean = replyText.trim()
                                if (clean.isNotEmpty() || draftAttachment.kind != MediaKind.NONE) {
                                    val summary = clean.ifEmpty {
                                        if (draftAttachment.kind == MediaKind.VIDEO) "أرسل مقطع فيديو"
                                        else "أرسل صورة"
                                    }
                                    bubbles = bubbles + ChatBubble(
                                        senderName = "أنا",
                                        text = summary,
                                        timeText = "الآن",
                                        isMe = true,
                                        attachment = draftAttachment
                                    )
                                    onLastMessageChange(summary)
                                    replyText = ""
                                    draftAttachment = MediaAttachment()
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TurquoiseDark,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TurquoisePrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = TextDark, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = TurquoisePrimary)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TurquoisePrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, fontWeight = FontWeight.SemiBold, color = TextDark, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(valueText, fontSize = 12.sp, color = TurquoiseDark, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun FacebookStyleProfileAndSettingsTab(
    userName: String,
    userEmail: String,
    bio: String,
    city: String,
    friendsCount: Int,
    groupsCount: Int,
    postsCount: Int,
    showOnlineStatus: Boolean,
    privateMessagesAllowed: Boolean,
    friendRequestsAllowed: Boolean,
    soundNotifications: Boolean,
    pushNotifications: Boolean,
    hdVideoCalls: Boolean,
    autoSaveMedia: Boolean,
    selectedLanguage: String,
    innerPadding: PaddingValues,
    onEditProfileClick: () -> Unit,
    onToggleOnlineStatus: (Boolean) -> Unit,
    onTogglePrivateMessages: (Boolean) -> Unit,
    onToggleFriendRequests: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onTogglePush: (Boolean) -> Unit,
    onToggleHdCalls: (Boolean) -> Unit,
    onToggleAutoSaveMedia: (Boolean) -> Unit,
    onCycleLanguage: () -> Unit,
    onShowInfo: (String) -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(TurquoiseDark, TurquoisePrimary, TurquoiseAccent)
                            )
                        )
                )

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Box(
                        modifier = Modifier
                            .offset(y = (-42).dp)
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(TurquoisePrimary)
                            .border(4.dp, CardSurface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userName.take(1).ifEmpty { "ن" },
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Column(modifier = Modifier.offset(y = (-32).dp)) {
                        Text(
                            text = userName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                        Text(userEmail, fontSize = 13.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(bio, fontSize = 14.sp, color = TextDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = TurquoisePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("يقيم في $city", fontSize = 13.sp, color = TextMuted)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$friendsCount", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = TurquoiseDark)
                                Text("أصدقاء", fontSize = 12.sp, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$groupsCount", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = TurquoiseDark)
                                Text("مجموعات", fontSize = 12.sp, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$postsCount", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = TurquoiseDark)
                                Text("منشورات", fontSize = 12.sp, color = TextMuted)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onEditProfileClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تعديل الملف الشخصي", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        SettingsSectionCard(title = "الخصوصية والأمان") {
            SettingsSwitchRow(
                icon = Icons.Outlined.Visibility,
                title = "إظهار حالة الاتصال",
                subtitle = "السماح للأصدقاء برؤية متى تكون متصلاً",
                checked = showOnlineStatus,
                onCheckedChange = onToggleOnlineStatus
            )
            HorizontalDivider(color = SoftBackground, modifier = Modifier.padding(vertical = 4.dp))
            SettingsSwitchRow(
                icon = Icons.Outlined.Chat,
                title = "استقبال الرسائل الخاصة",
                subtitle = "السماح للأعضاء بإرسال رسائل خاصة لك",
                checked = privateMessagesAllowed,
                onCheckedChange = onTogglePrivateMessages
            )
            HorizontalDivider(color = SoftBackground, modifier = Modifier.padding(vertical = 4.dp))
            SettingsSwitchRow(
                icon = Icons.Outlined.PersonAdd,
                title = "طلبات الصداقة",
                subtitle = "السماح للآخرين بإرسال طلبات إضافة صديق",
                checked = friendRequestsAllowed,
                onCheckedChange = onToggleFriendRequests
            )
        }

        SettingsSectionCard(title = "الإشعارات والأصوات") {
            SettingsSwitchRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "الإشعارات الفورية",
                subtitle = "تنبيهات المنشورات والتعليقات والرسائل",
                checked = pushNotifications,
                onCheckedChange = onTogglePush
            )
            HorizontalDivider(color = SoftBackground, modifier = Modifier.padding(vertical = 4.dp))
            SettingsSwitchRow(
                icon = Icons.Outlined.VolumeUp,
                title = "أصوات الإشعارات",
                subtitle = "تشغيل نغمة عند وصول رسالة أو مكالمة",
                checked = soundNotifications,
                onCheckedChange = onToggleSound
            )
        }

        SettingsSectionCard(title = "المكالمات والوسائط واللغة") {
            SettingsSwitchRow(
                icon = Icons.Outlined.HighQuality,
                title = "جودة عالية لمكالمات الفيديو",
                subtitle = "تحسين جودة الصوت والصورة أثناء الاتصال",
                checked = hdVideoCalls,
                onCheckedChange = onToggleHdCalls
            )
            HorizontalDivider(color = SoftBackground, modifier = Modifier.padding(vertical = 4.dp))
            SettingsSwitchRow(
                icon = Icons.Outlined.SaveAlt,
                title = "حفظ الوسائط تلقائياً",
                subtitle = "حفظ الصور والملفات المشتركة على الجهاز",
                checked = autoSaveMedia,
                onCheckedChange = onToggleAutoSaveMedia
            )
            HorizontalDivider(color = SoftBackground, modifier = Modifier.padding(vertical = 4.dp))
            SettingsActionRow(
                icon = Icons.Outlined.Language,
                title = "لغة التطبيق",
                valueText = selectedLanguage,
                onClick = onCycleLanguage
            )
        }

        SettingsSectionCard(title = "الدعم والحساب") {
            SettingsActionRow(
                icon = Icons.Outlined.HelpOutline,
                title = "مركز المساعدة والدعم",
                valueText = "عرض",
                onClick = { onShowInfo("مرحباً بك في مركز مساعدة نديم. يمكنك إدارة حسابك وأصدقائك ومجموعاتك بسهولة.") }
            )
            HorizontalDivider(color = SoftBackground, modifier = Modifier.padding(vertical = 4.dp))
            SettingsActionRow(
                icon = Icons.Outlined.Info,
                title = "حول تطبيق نديم",
                valueText = "v1.0",
                onClick = { onShowInfo("نديم (nadeem) — منصة تواصل اجتماعي بهوية تركوازية عصرية.") }
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = TurquoiseDark)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تسجيل الخروج", color = TurquoiseDark, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NadeemCallDialog(
    contactName: String,
    isVideoCall: Boolean,
    onDismiss: () -> Unit
) {
    var isMuted by remember { mutableStateOf(false) }
    var isCameraOn by remember { mutableStateOf(isVideoCall) }
    var isSpeakerOn by remember { mutableStateOf(isVideoCall) }
    var secondsElapsed by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            secondsElapsed++
        }
    }

    val mins = secondsElapsed / 60
    val secs = secondsElapsed % 60
    val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = TurquoiseDark,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isVideoCall) "مكالمة فيديو عبر نديم" else "مكالمة صوتية عبر نديم",
                    color = TurquoiseLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = contactName,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedTime,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TurquoiseAccent, TurquoisePrimary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVideoCall && isCameraOn) Icons.Filled.Videocam else Icons.Filled.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(52.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isMuted) Color.White else Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = "كتم الصوت",
                            tint = if (isMuted) TurquoiseDark else Color.White
                        )
                    }

                    if (isVideoCall) {
                        IconButton(
                            onClick = { isCameraOn = !isCameraOn },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (!isCameraOn) Color.White else Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = if (isCameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                contentDescription = "الكاميرا",
                                tint = if (!isCameraOn) TurquoiseDark else Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = { isSpeakerOn = !isSpeakerOn },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isSpeakerOn) Color.White else Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (isSpeakerOn) Icons.Filled.VolumeUp else Icons.Filled.Hearing,
                            contentDescription = "مكبر الصوت",
                            tint = if (isSpeakerOn) TurquoiseDark else Color.White
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.CallEnd,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("إنهاء المكالمة", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}
