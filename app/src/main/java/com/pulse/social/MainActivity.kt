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

private data class SavedAccount(
    val fullName: String,
    val email: String,
    val password: String
)

private class AuthStorage(context: Context) {
    private val prefs = context.getSharedPreferences("nadeem_auth_prefs", Context.MODE_PRIVATE)

    fun saveAccount(account: SavedAccount) {
        val key = account.email.trim().lowercase()
        prefs.edit()
            .putString("acc_${key}_name", account.fullName)
            .putString("acc_${key}_password", account.password)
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
    currentUserName: String,
    currentUserEmail: String,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var newPostText by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(100) }
    var activeCall by remember { mutableStateOf<ActiveCallState?>(null) }
    var activeCommentPostId by remember { mutableStateOf<Int?>(null) }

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
                content = "أضفنا واجهة المكالمات الصوتية ومكالمات الفيديو لنجعل التواصل أقرب وأسهل داخل التطبيق.",
                likesCount = 41,
                comments = listOf(PostComment("سارة المنصور", "خطوة رائعة جداً")),
                isLiked = true
            )
        )
    }

    val chats = remember {
        listOf(
            ChatContact(1, "سارة المنصور", "شفت التحديث الجديد لـ nadeem؟", true),
            ChatContact(2, "كريم حسن", "ممتاز، الواجهة طالعة حديثة جداً", true),
            ChatContact(3, "ليلى محمود", "يعطيك العافية على التصميم", false)
        )
    }

    var activeChatContact by remember { mutableStateOf<ChatContact?>(null) }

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
                                .clickable { selectedTab = 2 }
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
                                .clickable { selectedTab = 3 }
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
                        label = { Text("الرئيسية", fontWeight = FontWeight.SemiBold) }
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
                        label = { Text("الأصدقاء", fontWeight = FontWeight.SemiBold) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Filled.Chat else Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "الدردشة"
                            )
                        },
                        label = { Text("الدردشة", fontWeight = FontWeight.SemiBold) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 3) Icons.Filled.Person else Icons.Outlined.PersonOutline,
                                contentDescription = "حسابي"
                            )
                        },
                        label = { Text("حسابي", fontWeight = FontWeight.SemiBold) }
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
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = {
                                            val text = newPostText.trim()
                                            if (text.isNotEmpty()) {
                                                nextId++
                                                posts.add(
                                                    0,
                                                    PostItem(
                                                        id = nextId,
                                                        author = currentUserName,
                                                        timeAgo = "الآن",
                                                        content = text,
                                                        likesCount = 0,
                                                        comments = emptyList(),
                                                        isLiked = false
                                                    )
                                                )
                                                newPostText = ""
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "الأصدقاء والمكالمات",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                    }
                    items(chats, key = { it.id }) { friend ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardSurface,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(TurquoiseLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = friend.name.take(1),
                                            color = TurquoiseDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = friend.name,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        fontSize = 15.sp
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(
                                        onClick = {
                                            activeCall = ActiveCallState(friend.name, isVideoCall = false)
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
                                            activeCall = ActiveCallState(friend.name, isVideoCall = true)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = "مكالمة فيديو",
                                            tint = TurquoiseDark
                                        )
                                    }
                                    Button(
                                        onClick = { activeChatContact = friend },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                                    ) {
                                        Text("مراسلة", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "الرسائل والمكالمات",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                    }
                    items(chats, key = { it.id }) { chat ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardSurface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeChatContact = chat }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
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
                                        text = chat.name.take(1),
                                        color = TurquoiseDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = chat.name, fontWeight = FontWeight.Bold, color = TextDark, fontSize = 15.sp)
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
                                        imageVector = Icons.Outlined.Call,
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
                                        imageVector = Icons.Outlined.Videocam,
                                        contentDescription = "مكالمة فيديو",
                                        tint = TurquoiseDark
                                    )
                                }
                                if (chat.isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(TurquoiseAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = CardSurface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(TurquoisePrimary, TurquoiseDark))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentUserName.take(1).ifEmpty { "ن" },
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(text = currentUserName, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = currentUserEmail, fontSize = 14.sp, color = TextMuted)
                            Spacer(modifier = Modifier.height(22.dp))
                            OutlinedButton(
                                onClick = onLogout,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("تسجيل الخروج", color = TurquoiseDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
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

        activeChatContact?.let { contact ->
            var replyText by remember(contact.id) { mutableStateOf("") }
            var bubbles by remember(contact.id) {
                mutableStateOf(listOf(ChatBubble(text = contact.lastMessage, isMe = false)))
            }

            AlertDialog(
                onDismissRequest = { activeChatContact = null },
                shape = RoundedCornerShape(24.dp),
                containerColor = CardSurface,
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = contact.name,
                            color = TurquoiseDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    activeCall = ActiveCallState(contact.name, isVideoCall = false)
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
                                    activeCall = ActiveCallState(contact.name, isVideoCall = true)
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
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        bubbles.forEach { bubble ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (bubble.isMe) Alignment.CenterStart else Alignment.CenterEnd
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (bubble.isMe) TurquoisePrimary else SoftBackground
                                ) {
                                    Text(
                                        text = bubble.text,
                                        color = if (bubble.isMe) Color.White else TextDark,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text("اكتب رسالتك...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                bubbles = bubbles + ChatBubble(text = replyText.trim(), isMe = true)
                                replyText = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                    ) {
                        Text("إرسال", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeChatContact = null }) {
                        Text("إغلاق", color = TextMuted)
                    }
                }
            )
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
