package com.pulse.social

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch

private val EmeraldDeep = Color(0xFF0D5C54)
private val EmeraldBright = Color(0xFF0F766E)
private val SkyVibrant = Color(0xFF0284C7)
private val GoldAccent = Color(0xFFD4AF37)
private val LoveRose = Color(0xFFE11D48)
private val CanvasMist = Color(0xFFF6FAF9)
private val CardPure = Color(0xFFFFFFFF)
private val SoftTint = Color(0xFFEAF4F2)

private val DarkBg = Color(0xFF0B1514)
private val DarkCard = Color(0xFF132220)
private val DarkSoft = Color(0xFF1A2E2B)
private val DarkText = Color(0xFFE8F3F1)
private val DarkMuted = Color(0xFF9BB4B0)

private fun normalizeEmail(email: String): String = email.trim().lowercase()

private fun defaultDisplayName(email: String): String {
    val prefix = normalizeEmail(email).substringBefore("@").trim()
    return if (prefix.isNotEmpty()) prefix else "مستخدم نديم"
}

private fun isValidHttpUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
}

private fun buildChatId(emailA: String, emailB: String): String {
    val a = normalizeEmail(emailA)
    val b = normalizeEmail(emailB)
    return if (a <= b) "${a.replace("/", "_")}__${b.replace("/", "_")}"
    else "${b.replace("/", "_")}__${a.replace("/", "_")}"
}

private fun isBlockedEitherWay(
    otherEmail: String,
    myBlockedEmails: Set<String>,
    otherBlockedEmails: Set<String>
): Boolean {
    val cleanOther = normalizeEmail(otherEmail)
    return cleanOther in myBlockedEmails || cleanOther in otherBlockedEmails
}

data class NadeemUserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val bio: String = "",
    val city: String = "",
    val workplace: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val privateProfile: Boolean = false,
    val hideOnlineStatus: Boolean = false,
    val darkMode: Boolean = false,
    val dataSaver: Boolean = false,
    val personalizedAds: Boolean = true,
    val dailyTimeLimitMinutes: Long = 120L,
    val appLanguage: String = "العربية",
    val visitedLinks: List<String> = emptyList(),
    val blockedEmails: List<String> = emptyList(),
    val followingEmails: List<String> = emptyList(),
    val friendsEmails: List<String> = emptyList(),
    val joinedGroupIds: List<String> = emptyList()
)

data class NadeemFriendRequest(
    val id: String = "",
    val fromEmail: String = "",
    val toEmail: String = "",
    val status: String = "pending"
)

data class NadeemPost(
    val id: String = "",
    val authorId: String = "",
    val authorEmail: String = "",
    val content: String = "",
    val mediaType: String = "TEXT",
    val mediaUrl: String = "",
    val likedBy: List<String> = emptyList(),
    val lovedBy: List<String> = emptyList(),
    val commentsCount: Long = 0L
)

data class NadeemComment(
    val id: String = "",
    val authorId: String = "",
    val authorEmail: String = "",
    val text: String = ""
)

data class NadeemStory(
    val id: String = "",
    val authorEmail: String = "",
    val caption: String = "",
    val lovedBy: List<String> = emptyList(),
    val expiresAt: Timestamp? = null
)

data class NadeemGroup(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerEmail: String = ""
)

data class NadeemGroupMessage(
    val id: String = "",
    val senderId: String = "",
    val senderEmail: String = "",
    val text: String = ""
)

data class NadeemMessage(
    val id: String = "",
    val senderEmail: String = "",
    val receiverEmail: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val seen: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()

        setContent {
            var currentUser by remember { mutableStateOf(auth.currentUser) }
            var darkModeEnabled by remember { mutableStateOf(false) }

            DisposableEffect(currentUser?.uid) {
                val uid = currentUser?.uid
                if (uid.isNullOrEmpty()) {
                    onDispose {}
                } else {
                    val reg = db.collection("users").document(uid)
                        .addSnapshotListener { snap, _ ->
                            if (snap != null && snap.exists()) {
                                darkModeEnabled = snap.getBoolean("darkMode") ?: false
                            }
                        }
                    onDispose { reg.remove() }
                }
            }

            val nadeemScheme = if (darkModeEnabled) {
                darkColorScheme(
                    primary = EmeraldBright,
                    onPrimary = Color.White,
                    primaryContainer = DarkSoft,
                    onPrimaryContainer = DarkText,
                    secondary = SkyVibrant,
                    onSecondary = Color.White,
                    tertiary = GoldAccent,
                    background = DarkBg,
                    onBackground = DarkText,
                    surface = DarkCard,
                    onSurface = DarkText,
                    surfaceVariant = DarkSoft,
                    onSurfaceVariant = DarkMuted
                )
            } else {
                lightColorScheme(
                    primary = EmeraldBright,
                    onPrimary = Color.White,
                    primaryContainer = SoftTint,
                    onPrimaryContainer = EmeraldDeep,
                    secondary = SkyVibrant,
                    onSecondary = Color.White,
                    tertiary = GoldAccent,
                    background = CanvasMist,
                    onBackground = Color(0xFF102A27),
                    surface = CardPure,
                    onSurface = Color(0xFF102A27),
                    surfaceVariant = SoftTint,
                    onSurfaceVariant = Color(0xFF47625E)
                )
            }

            MaterialTheme(colorScheme = nadeemScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (currentUser == null) {
                        NadeemAuthScreen(
                            auth = auth,
                            db = db,
                            onSuccess = {
                                val user = auth.currentUser
                                currentUser = user
                                user?.let { u ->
                                    val cleanEmail = normalizeEmail(u.email ?: "")
                                    db.collection("users").document(u.uid).set(
                                        mapOf(
                                            "uid" to u.uid,
                                            "email" to cleanEmail,
                                            "displayName" to defaultDisplayName(cleanEmail),
                                            "privateProfile" to false,
                                            "hideOnlineStatus" to false,
                                            "darkMode" to false,
                                            "dataSaver" to false,
                                            "personalizedAds" to true,
                                            "dailyTimeLimitMinutes" to 120L,
                                            "appLanguage" to "العربية",
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ),
                                        SetOptions.merge()
                                    )
                                }
                            }
                        )
                    } else {
                        NadeemMainApp(
                            userId = currentUser?.uid ?: "",
                            userEmail = normalizeEmail(currentUser?.email ?: ""),
                            db = db,
                            onSignOut = {
                                auth.signOut()
                                currentUser = null
                                darkModeEnabled = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NadeemCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.12f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
private fun AvatarBadge(
    label: String,
    size: Int = 40,
    avatarUrl: String = "",
    dataSaver: Boolean = false
) {
    val cleanAvatar = avatarUrl.trim()
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "N"

    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(EmeraldBright, SkyVibrant)))
            .border(1.5.dp, GoldAccent.copy(alpha = 0.75f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!dataSaver && cleanAvatar.isNotEmpty() && isValidHttpUrl(cleanAvatar)) {
            SubcomposeAsyncImage(
                model = cleanAvatar,
                contentDescription = "الصورة الشخصية",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = initial,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        } else {
            Text(
                text = initial,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MediaPreviewBox(
    mediaType: String,
    mediaUrl: String,
    lightText: Boolean = false,
    dataSaver: Boolean = false,
    onOpenLink: (String) -> Unit = {}
) {
    val cleanUrl = mediaUrl.trim()
    if (cleanUrl.isEmpty()) return

    val surfaceBg = if (lightText) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
    val textTint = if (lightText) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    val isImage = mediaType.equals("IMAGE", ignoreCase = true) ||
        cleanUrl.endsWith(".png", true) ||
        cleanUrl.endsWith(".jpg", true) ||
        cleanUrl.endsWith(".jpeg", true) ||
        cleanUrl.endsWith(".webp", true)

    if (dataSaver) {
        Surface(
            color = surfaceBg,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenLink(cleanUrl) }
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DataSaverOn,
                    contentDescription = null,
                    tint = textTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "وضع توفير البيانات مفعّل — اضغط لعرض الرابط: $cleanUrl",
                    style = MaterialTheme.typography.bodySmall,
                    color = textTint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    if (isImage && isValidHttpUrl(cleanUrl)) {
        SubcomposeAsyncImage(
            model = cleanUrl,
            contentDescription = "مرفق صورة",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp, max = 240.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenLink(cleanUrl) },
            loading = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            },
            error = {
                Surface(
                    color = surfaceBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تعذر تحميل الصورة: $cleanUrl",
                        style = MaterialTheme.typography.bodySmall,
                        color = textTint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        )
    } else {
        Surface(
            color = surfaceBg,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenLink(cleanUrl) }
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (mediaType.equals("VIDEO", true)) Icons.Outlined.Videocam else Icons.Outlined.Link,
                    contentDescription = null,
                    tint = textTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (mediaType.equals("VIDEO", true)) "فيديو: $cleanUrl" else "رابط: $cleanUrl",
                    style = MaterialTheme.typography.bodySmall,
                    color = textTint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NadeemAuthScreen(
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    onSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(EmeraldDeep, SkyVibrant)))
                .border(2.dp, GoldAccent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Forum,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Nadeem",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "تواصل اجتماعي راقٍ وآمن في كل الأوقات",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(22.dp))

        NadeemCard {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("البريد الإلكتروني") },
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = EmeraldBright) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("كلمة المرور") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = SkyVibrant) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val cleanEmail = normalizeEmail(email)
                        if (cleanEmail.isBlank() || password.length < 6) {
                            errorMsg = "أدخل بريداً صحيحاً وكلمة مرور من 6 أحرف على الأقل"
                            return@Button
                        }
                        loading = true
                        errorMsg = ""
                        auth.signInWithEmailAndPassword(cleanEmail, password)
                            .addOnSuccessListener {
                                loading = false
                                onSuccess()
                            }
                            .addOnFailureListener { e ->
                                loading = false
                                errorMsg = e.localizedMessage ?: "تعذر تسجيل الدخول"
                            }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("دخول", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        val cleanEmail = normalizeEmail(email)
                        if (cleanEmail.isBlank() || password.length < 6) {
                            errorMsg = "أدخل بريداً صحيحاً وكلمة مرور من 6 أحرف على الأقل"
                            return@OutlinedButton
                        }
                        loading = true
                        errorMsg = ""
                        auth.createUserWithEmailAndPassword(cleanEmail, password)
                            .addOnSuccessListener { res ->
                                val uid = res.user?.uid ?: ""
                                if (uid.isNotEmpty()) {
                                    db.collection("users").document(uid).set(
                                        mapOf(
                                            "uid" to uid,
                                            "email" to cleanEmail,
                                            "displayName" to defaultDisplayName(cleanEmail),
                                            "privateProfile" to false,
                                            "hideOnlineStatus" to false,
                                            "darkMode" to false,
                                            "dataSaver" to false,
                                            "personalizedAds" to true,
                                            "dailyTimeLimitMinutes" to 120L,
                                            "appLanguage" to "العربية",
                                            "createdAt" to FieldValue.serverTimestamp()
                                        ),
                                        SetOptions.merge()
                                    )
                                }
                                loading = false
                                onSuccess()
                            }
                            .addOnFailureListener { e ->
                                loading = false
                                errorMsg = e.localizedMessage ?: "تعذر إنشاء الحساب"
                            }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, SkyVibrant),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("حساب جديد", color = SkyVibrant, fontWeight = FontWeight.SemiBold)
                }
            }

            if (errorMsg.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NadeemMainApp(
    userId: String,
    userEmail: String,
    db: FirebaseFirestore,
    onSignOut: () -> Unit
) {
    // 0: الرئيسية، 1: المجتمع، 2: الرسائل، 3: حسابي، 4: الإعدادات والخصوصية
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeChatPartner by remember { mutableStateOf("") }

    var myProfile by remember {
        mutableStateOf(
            NadeemUserProfile(
                uid = userId,
                email = userEmail,
                displayName = defaultDisplayName(userEmail)
            )
        )
    }
    var usersByEmail by remember { mutableStateOf>(emptyMap()) }
    var incomingRequests by remember { mutableStateOf<List<NadeemFriendRequest>>(emptyList()) }

    val recordVisitedLink: (String) -> Unit = { rawUrl ->
        val clean = rawUrl.trim()
        if (clean.isNotEmpty() && userId.isNotEmpty()) {
            db.collection("users").document(userId).set(
                mapOf("visitedLinks" to FieldValue.arrayUnion(clean)),
                SetOptions.merge()
            )
        }
    }

    DisposableEffect(userId, userEmail) {
        val listeners = mutableListOf<ListenerRegistration>()

        if (userId.isNotEmpty()) {
            listeners += db.collection("users").document(userId)
                .addSnapshotListener { snap, _ ->
                    if (snap != null && snap.exists()) {
                        @Suppress("UNCHECKED_CAST")
                        val blocked = ((snap.get("blockedEmails") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                        @Suppress("UNCHECKED_CAST")
                        val following = ((snap.get("followingEmails") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                        @Suppress("UNCHECKED_CAST")
                        val friends = ((snap.get("friendsEmails") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                        @Suppress("UNCHECKED_CAST")
                        val joinedGroups = (snap.get("joinedGroupIds") as? List<String>) ?: emptyList()
                        @Suppress("UNCHECKED_CAST")
                        val links = (snap.get("visitedLinks") as? List<String>) ?: emptyList()
                        val resolvedEmail = normalizeEmail(snap.getString("email") ?: userEmail)

                        myProfile = NadeemUserProfile(
                            uid = snap.getString("uid") ?: userId,
                            email = resolvedEmail,
                            displayName = (snap.getString("displayName") ?: "").ifBlank { defaultDisplayName(resolvedEmail) },
                            bio = snap.getString("bio") ?: "",
                            city = snap.getString("city") ?: "",
                            workplace = snap.getString("workplace") ?: "",
                            avatarUrl = snap.getString("avatarUrl") ?: "",
                            coverUrl = snap.getString("coverUrl") ?: "",
                            privateProfile = snap.getBoolean("privateProfile") ?: false,
                            hideOnlineStatus = snap.getBoolean("hideOnlineStatus") ?: false,
                            darkMode = snap.getBoolean("darkMode") ?: false,
                            dataSaver = snap.getBoolean("dataSaver") ?: false,
                            personalizedAds = snap.getBoolean("personalizedAds") ?: true,
                            dailyTimeLimitMinutes = snap.getLong("dailyTimeLimitMinutes") ?: 120L,
                            appLanguage = snap.getString("appLanguage") ?: "العربية",
                            visitedLinks = links,
                            blockedEmails = blocked,
                            followingEmails = following,
                            friendsEmails = friends,
                            joinedGroupIds = joinedGroups
                        )
                    }
                }
        }

        listeners += db.collection("users")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val map = mutableMapOf<String, NadeemUserProfile>()
                    snap.documents.forEach { d ->
                        val em = normalizeEmail(d.getString("email") ?: "")
                        if (em.isNotEmpty()) {
                            @Suppress("UNCHECKED_CAST")
                            val blocked = ((d.get("blockedEmails") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                            map[em] = NadeemUserProfile(
                                uid = d.getString("uid") ?: d.id,
                                email = em,
                                displayName = (d.getString("displayName") ?: "").ifBlank { defaultDisplayName(em) },
                                bio = d.getString("bio") ?: "",
                                city = d.getString("city") ?: "",
                                workplace = d.getString("workplace") ?: "",
                                avatarUrl = d.getString("avatarUrl") ?: "",
                                coverUrl = d.getString("coverUrl") ?: "",
                                privateProfile = d.getBoolean("privateProfile") ?: false,
                                hideOnlineStatus = d.getBoolean("hideOnlineStatus") ?: false,
                                blockedEmails = blocked
                            )
                        }
                    }
                    usersByEmail = map
                }
            }

        if (userEmail.isNotEmpty()) {
            listeners += db.collection("friend_requests")
                .whereEqualTo("toEmail", userEmail)
                .whereEqualTo("status", "pending")
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        incomingRequests = snap.documents.map { d ->
                            NadeemFriendRequest(
                                id = d.id,
                                fromEmail = normalizeEmail(d.getString("fromEmail") ?: ""),
                                toEmail = normalizeEmail(d.getString("toEmail") ?: ""),
                                status = d.getString("status") ?: "pending"
                            )
                        }
                    }
                }
        }

        onDispose {
            listeners.forEach { it.remove() }
        }
    }

    val myBlockedSet = remember(myProfile.blockedEmails) { myProfile.blockedEmails.toSet() }
    val usersWhoBlockedMeSet = remember(usersByEmail, userEmail) {
        usersByEmail.values
            .filter { userEmail in it.blockedEmails }
            .map { it.email }
            .toSet()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Nadeem",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(GoldAccent)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { selectedTab = 3 }) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "الملف الشخصي",
                            tint = EmeraldBright
                        )
                    }
                    IconButton(onClick = { selectedTab = 4 }) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = "الإعدادات والخصوصية",
                            tint = SkyVibrant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("الرئيسية") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Groups, contentDescription = null) },
                    label = { Text("المجتمع") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.ChatBubble, contentDescription = null) },
                    label = { Text("الرسائل") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text("حسابي") }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("الإعدادات") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> FeedAndStoriesTab(
                    userId = userId,
                    userEmail = userEmail,
                    myProfile = myProfile,
                    usersByEmail = usersByEmail,
                    myBlockedEmails = myBlockedSet,
                    usersWhoBlockedMe = usersWhoBlockedMeSet,
                    onOpenLink = recordVisitedLink,
                    db = db
                )
                1 -> SocialAndGroupsTab(
                    userId = userId,
                    userEmail = userEmail,
                    myProfile = myProfile,
                    usersByEmail = usersByEmail,
                    incomingRequests = incomingRequests,
                    myBlockedEmails = myBlockedSet,
                    usersWhoBlockedMe = usersWhoBlockedMeSet,
                    db = db,
                    onOpenChat = { partner ->
                        activeChatPartner = normalizeEmail(partner)
                        selectedTab = 2
                    }
                )
                2 -> MessengerWideTab(
                    userId = userId,
                    userEmail = userEmail,
                    myProfile = myProfile,
                    usersByEmail = usersByEmail,
                    myBlockedEmails = myBlockedSet,
                    usersWhoBlockedMe = usersWhoBlockedMeSet,
                    initialPartnerEmail = activeChatPartner,
                    onPartnerChange = { activeChatPartner = it },
                    onOpenLink = recordVisitedLink,
                    db = db
                )
                3 -> FacebookStyleProfileTab(
                    userId = userId,
                    userEmail = userEmail,
                    profile = myProfile,
                    db = db,
                    onGoToFeed = { selectedTab = 0 },
                    onGoToPrivacy = { selectedTab = 4 },
                    onOpenLink = recordVisitedLink,
                    onOpenChat = { partner ->
                        activeChatPartner = normalizeEmail(partner)
                        selectedTab = 2
                    }
                )
                4 -> SettingsAndPrivacyHubTab(
                    userId = userId,
                    userEmail = userEmail,
                    profile = myProfile,
                    db = db,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun PostCommentsDialog(
    post: NadeemPost,
    userId: String,
    userEmail: String,
    usersByEmail: Map<String, NadeemUserProfile>,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    var commentInput by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf<List<NadeemComment>>(emptyList()) }

    DisposableEffect(post.id) {
        if (post.id.isEmpty()) {
            onDispose {}
        } else {
            val reg = db.collection("posts")
                .document(post.id)
                .collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(80)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        comments = snap.documents.map { d ->
                            NadeemComment(
                                id = d.id,
                                authorId = d.getString("authorId") ?: "",
                                authorEmail = normalizeEmail(d.getString("authorEmail") ?: ""),
                                text = d.getString("text") ?: ""
                            )
                        }
                    }
                }
            onDispose { reg.remove() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "التعليقات (${comments.size})",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(comments, key = { it.id }) { c ->
                        val cName = usersByEmail[c.authorEmail]?.displayName ?: defaultDisplayName(c.authorEmail)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(text = c.text, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (c.authorId == userId) {
                                    IconButton(
                                        onClick = {
                                            db.collection("posts")
                                                .document(post.id)
                                                .collection("comments")
                                                .document(c.id)
                                                .delete()
                                            db.collection("posts").document(post.id)
                                                .update("commentsCount", FieldValue.increment(-1))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "حذف التعليق",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { if (it.length <= 300) commentInput = it },
                        placeholder = { Text("اكتب تعليقاً...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = commentInput.trim()
                            if (clean.isNotEmpty() && userId.isNotEmpty()) {
                                db.collection("posts")
                                    .document(post.id)
                                    .collection("comments")
                                    .add(
                                        mapOf(
                                            "authorId" to userId,
                                            "authorEmail" to userEmail,
                                            "text" to clean,
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                db.collection("posts").document(post.id)
                                    .update("commentsCount", FieldValue.increment(1))
                                commentInput = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال التعليق",
                            tint = EmeraldBright
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

@Composable
fun FeedAndStoriesTab(
    userId: String,
    userEmail: String,
    myProfile: NadeemUserProfile,
    usersByEmail: Map<String, NadeemUserProfile>,
    myBlockedEmails: Set<String>,
    usersWhoBlockedMe: Set<String>,
    onOpenLink: (String) -> Unit,
    db: FirebaseFirestore
) {
    var postText by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("TEXT") }
    var storyCaption by remember { mutableStateOf("") }
    var selectedStoryId by remember { mutableStateOf<String?>(null) }
    var activeCommentsPost by remember { mutableStateOf<NadeemPost?>(null) }
    var statusFeedback by remember { mutableStateOf("") }
    var isPublishingPost by remember { mutableStateOf(false) }

    var posts by remember { mutableStateOf<List<NadeemPost>>(emptyList()) }
    var stories by remember { mutableStateOf<List<NadeemStory>>(emptyList()) }

    fun toggleStoryLove(story: NadeemStory) {
        if (userEmail.isEmpty() || story.id.isEmpty()) return
        val lovedByMe = userEmail in story.lovedBy
        val op = if (lovedByMe) FieldValue.arrayRemove(userEmail) else FieldValue.arrayUnion(userEmail)
        db.collection("stories").document(story.id).update("lovedBy", op)
    }

    DisposableEffect(Unit) {
        val postReg = db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    posts = snap.documents.map { d ->
                        @Suppress("UNCHECKED_CAST")
                        val liked = ((d.get("likedBy") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                        @Suppress("UNCHECKED_CAST")
                        val loved = ((d.get("lovedBy") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                        NadeemPost(
                            id = d.id,
                            authorId = d.getString("authorId") ?: "",
                            authorEmail = normalizeEmail(d.getString("authorEmail") ?: ""),
                            content = d.getString("content") ?: "",
                            mediaType = d.getString("mediaType") ?: "TEXT",
                            mediaUrl = d.getString("mediaUrl") ?: "",
                            likedBy = liked,
                            lovedBy = loved,
                            commentsCount = d.getLong("commentsCount") ?: 0L
                        )
                    }
                }
            }

        val storyReg = db.collection("stories")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    stories = snap.documents.map { d ->
                        @Suppress("UNCHECKED_CAST")
                        val loved = ((d.get("lovedBy") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                        NadeemStory(
                            id = d.id,
                            authorEmail = normalizeEmail(d.getString("authorEmail") ?: ""),
                            caption = d.getString("caption") ?: "",
                            lovedBy = loved,
                            expiresAt = d.getTimestamp("expiresAt")
                        )
                    }
                }
            }

        onDispose {
            postReg.remove()
            storyReg.remove()
        }
    }

    val now = Timestamp.now()
    val visiblePosts = remember(posts, myBlockedEmails, usersWhoBlockedMe) {
        posts.filterNot {
            it.authorEmail in myBlockedEmails || it.authorEmail in usersWhoBlockedMe
        }
    }
    val visibleStories = remember(stories, myBlockedEmails, usersWhoBlockedMe) {
        stories.filter { story ->
            val notBlocked = story.authorEmail !in myBlockedEmails && story.authorEmail !in usersWhoBlockedMe
            val notExpired = story.expiresAt == null || story.expiresAt.compareTo(now) > 0
            notBlocked && notExpired
        }
    }

    val selectedStory = remember(visibleStories, selectedStoryId) {
        visibleStories.firstOrNull { it.id == selectedStoryId }
    }

    selectedStory?.let { story ->
        val storyLovedByMe = userEmail in story.lovedBy
        AlertDialog(
            onDismissRequest = { selectedStoryId = null },
            title = {
                Text(
                    text = "قصة ${usersByEmail[story.authorEmail]?.displayName ?: defaultDisplayName(story.authorEmail)}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(story.caption, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = story.authorEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyVibrant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { toggleStoryLove(story) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (storyLovedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "أحببته",
                                tint = LoveRose,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "أحببته (${story.lovedBy.size})",
                                color = if (storyLovedByMe) LoveRose else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedStoryId = null }) {
                    Text("إغلاق")
                }
            }
        )
    }

    activeCommentsPost?.let { targetPost ->
        PostCommentsDialog(
            post = targetPost,
            userId = userId,
            userEmail = userEmail,
            usersByEmail = usersByEmail,
            db = db,
            onDismiss = { activeCommentsPost = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            NadeemCard {
                Text(
                    text = "القصص اللحظية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    visibleStories.forEach { story ->
                        val authorDisplay = usersByEmail[story.authorEmail]?.displayName ?: defaultDisplayName(story.authorEmail)
                        val storyLovedByMe = userEmail in story.lovedBy
                        Box(
                            modifier = Modifier
                                .width(138.dp)
                                .height(114.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            EmeraldBright.copy(alpha = 0.16f),
                                            SkyVibrant.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                .border(1.5.dp, EmeraldBright.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                .clickable { selectedStoryId = story.id }
                                .padding(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = authorDisplay,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyVibrant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = story.caption,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${story.lovedBy.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (storyLovedByMe) LoveRose else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        imageVector = if (storyLovedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "أحببته",
                                        tint = LoveRose,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { toggleStoryLove(story) }
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = storyCaption,
                        onValueChange = { if (it.length <= 160) storyCaption = it },
                        label = { Text("أضف قصة جديدة...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val cleanCaption = storyCaption.trim()
                            if (cleanCaption.isNotEmpty() && userId.isNotEmpty()) {
                                val expires24h = Timestamp(Timestamp.now().seconds + 86400, 0)
                                db.collection("stories").add(
                                    mapOf(
                                        "authorId" to userId,
                                        "authorEmail" to userEmail,
                                        "caption" to cleanCaption,
                                        "lovedBy" to emptyList<String>(),
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "expiresAt" to expires24h
                                    )
                                ).addOnSuccessListener {
                                    storyCaption = ""
                                    statusFeedback = "تم نشر القصة لمدة 24 ساعة"
                                }.addOnFailureListener {
                                    statusFeedback = "تعذر نشر القصة"
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("نشر قصة")
                    }
                }
            }
        }

        item {
            NadeemCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarBadge(
                        label = myProfile.displayName.ifBlank { userEmail },
                        size = 38,
                        avatarUrl = myProfile.avatarUrl,
                        dataSaver = myProfile.dataSaver
                    )
                    Text(
                        text = "شارك منشوراً مع مجتمع Nadeem",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = postText,
                    onValueChange = { if (it.length <= 1000) postText = it },
                    label = { Text("اكتب ما يدور في ذهنك...") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${postText.length}/1000",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mediaType == "TEXT",
                        onClick = { mediaType = "TEXT" },
                        label = { Text("نص") }
                    )
                    FilterChip(
                        selected = mediaType == "IMAGE",
                        onClick = { mediaType = "IMAGE" },
                        label = { Text("صورة") }
                    )
                    FilterChip(
                        selected = mediaType == "VIDEO",
                        onClick = { mediaType = "VIDEO" },
                        label = { Text("فيديو") }
                    )
                }
                if (mediaType != "TEXT") {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mediaUrl,
                        onValueChange = { mediaUrl = it },
                        label = { Text(if (mediaType == "IMAGE") "رابط الصورة (https://...)" else "رابط الفيديو (https://...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val cleanText = postText.trim()
                        val cleanUrl = mediaUrl.trim()
                        if ((cleanText.isNotEmpty() || cleanUrl.isNotEmpty()) && userId.isNotEmpty()) {
                            isPublishingPost = true
                            statusFeedback = ""
                            db.collection("posts").add(
                                mapOf(
                                    "authorId" to userId,
                                    "authorEmail" to userEmail,
                                    "content" to cleanText,
                                    "mediaType" to mediaType,
                                    "mediaUrl" to cleanUrl,
                                    "likedBy" to emptyList<String>(),
                                    "lovedBy" to emptyList<String>(),
                                    "commentsCount" to 0L,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).addOnSuccessListener {
                                isPublishingPost = false
                                postText = ""
                                mediaUrl = ""
                                mediaType = "TEXT"
                                statusFeedback = "تم نشر المنشور بنجاح"
                            }.addOnFailureListener {
                                isPublishingPost = false
                                statusFeedback = "تعذر نشر المنشور"
                            }
                        }
                    },
                    enabled = !isPublishingPost,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (isPublishingPost) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("نشر المنشور", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (statusFeedback.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldBright
                    )
                }
            }
        }

        items(visiblePosts, key = { it.id }) { post ->
            val authorProfile = usersByEmail[post.authorEmail]
            val authorName = authorProfile?.displayName ?: defaultDisplayName(post.authorEmail)
            val isLikedByMe = userEmail in post.likedBy
            val isLovedByMe = userEmail in post.lovedBy

            NadeemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarBadge(
                            label = authorName,
                            size = 38,
                            avatarUrl = authorProfile?.avatarUrl ?: "",
                            dataSaver = myProfile.dataSaver
                        )
                        Column {
                            Text(
                                text = authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = post.authorEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyVibrant
                            )
                        }
                    }
                    if (post.authorId == userId) {
                        IconButton(onClick = {
                            db.collection("posts").document(post.id).delete()
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "حذف المنشور",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else if (post.authorEmail != userEmail && userId.isNotEmpty()) {
                        TextButton(onClick = {
                            db.collection("users").document(userId).set(
                                mapOf("blockedEmails" to FieldValue.arrayUnion(post.authorEmail)),
                                SetOptions.merge()
                            )
                        }) {
                            Text("حظر", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                if (post.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(post.content, style = MaterialTheme.typography.bodyLarge)
                }

                if (post.mediaUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    MediaPreviewBox(
                        mediaType = post.mediaType,
                        mediaUrl = post.mediaUrl,
                        dataSaver = myProfile.dataSaver,
                        onOpenLink = onOpenLink
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (userEmail.isNotEmpty()) {
                                val op = if (isLikedByMe) {
                                    FieldValue.arrayRemove(userEmail)
                                } else {
                                    FieldValue.arrayUnion(userEmail)
                                }
                                db.collection("posts").document(post.id)
                                    .update("likedBy", op)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isLikedByMe) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "إعجاب",
                            tint = if (isLikedByMe) SkyVibrant else EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${post.likedBy.size}",
                            color = if (isLikedByMe) SkyVibrant else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    TextButton(
                        onClick = {
                            if (userEmail.isNotEmpty()) {
                                val op = if (isLovedByMe) {
                                    FieldValue.arrayRemove(userEmail)
                                } else {
                                    FieldValue.arrayUnion(userEmail)
                                }
                                db.collection("posts").document(post.id)
                                    .update("lovedBy", op)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isLovedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "أحببته",
                            tint = LoveRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "أحببته (${post.lovedBy.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isLovedByMe) LoveRose else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    TextButton(onClick = { activeCommentsPost = post }) {
                        Icon(
                            imageVector = Icons.Outlined.Comment,
                            contentDescription = "تعليقات",
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${post.commentsCount}",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupChatDialog(
    group: NadeemGroup,
    userId: String,
    userEmail: String,
    usersByEmail: Map<String, NadeemUserProfile>,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    var msgInput by remember { mutableStateOf("") }
    var groupMessages by remember { mutableStateOf<List<NadeemGroupMessage>>(emptyList()) }

    DisposableEffect(group.id) {
        if (group.id.isEmpty()) {
            onDispose {}
        } else {
            val reg = db.collection("groups")
                .document(group.id)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        groupMessages = snap.documents.map { d ->
                            NadeemGroupMessage(
                                id = d.id,
                                senderId = d.getString("senderId") ?: "",
                                senderEmail = normalizeEmail(d.getString("senderEmail") ?: ""),
                                text = d.getString("text") ?: ""
                            )
                        }
                    }
                }
            onDispose { reg.remove() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "دردشة مجموعة: ${group.name}",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groupMessages, key = { it.id }) { gm ->
                        val isMine = gm.senderEmail == userEmail
                        val senderName = usersByEmail[gm.senderEmail]?.displayName ?: defaultDisplayName(gm.senderEmail)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (isMine) EmeraldBright else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.widthIn(max = 260.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMine) Color.White.copy(alpha = 0.88f) else SkyVibrant
                                    )
                                    Text(
                                        text = gm.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = msgInput,
                        onValueChange = { if (it.length <= 500) msgInput = it },
                        placeholder = { Text("رسالة للمجموعة...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = msgInput.trim()
                            if (clean.isNotEmpty() && userId.isNotEmpty()) {
                                db.collection("groups")
                                    .document(group.id)
                                    .collection("messages")
                                    .add(
                                        mapOf(
                                            "senderId" to userId,
                                            "senderEmail" to userEmail,
                                            "text" to clean,
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                msgInput = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال",
                            tint = EmeraldBright
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

@Composable
fun SocialAndGroupsTab(
    userId: String,
    userEmail: String,
    myProfile: NadeemUserProfile,
    usersByEmail: Map<String, NadeemUserProfile>,
    incomingRequests: List<NadeemFriendRequest>,
    myBlockedEmails: Set<String>,
    usersWhoBlockedMe: Set<String>,
    db: FirebaseFirestore,
    onOpenChat: (String) -> Unit
) {
    var targetEmail by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf("") }
    var activeGroupChat by remember { mutableStateOf<NadeemGroup?>(null) }
    var groups by remember { mutableStateOf<List<NadeemGroup>>(emptyList()) }

    DisposableEffect(Unit) {
        val reg = db.collection("groups")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    groups = snap.documents.map { d ->
                        NadeemGroup(
                            id = d.id,
                            name = d.getString("name") ?: "",
                            description = d.getString("description") ?: "",
                            ownerEmail = normalizeEmail(d.getString("ownerEmail") ?: "")
                        )
                    }
                }
            }
        onDispose { reg.remove() }
    }

    activeGroupChat?.let { grp ->
        GroupChatDialog(
            group = grp,
            userId = userId,
            userEmail = userEmail,
            usersByEmail = usersByEmail,
            db = db,
            onDismiss = { activeGroupChat = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        if (incomingRequests.isNotEmpty()) {
            item {
                NadeemCard {
                    Text(
                        text = "طلبات الصداقة الواردة (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    incomingRequests.forEach { req ->
                        val senderName = usersByEmail[req.fromEmail]?.displayName ?: defaultDisplayName(req.fromEmail)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = senderName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = req.fromEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyVibrant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        db.collection("friend_requests").document(req.id)
                                            .update("status", "accepted")
                                        db.collection("users").document(userId).set(
                                            mapOf("friendsEmails" to FieldValue.arrayUnion(req.fromEmail)),
                                            SetOptions.merge()
                                        )
                                        usersByEmail[req.fromEmail]?.uid?.let { otherUid ->
                                            if (otherUid.isNotEmpty()) {
                                                db.collection("users").document(otherUid).set(
                                                    mapOf("friendsEmails" to FieldValue.arrayUnion(userEmail)),
                                                    SetOptions.merge()
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("قبول", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        db.collection("friend_requests").document(req.id)
                                            .update("status", "rejected")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("رفض", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            NadeemCard {
                Text("الصداقة والمتابعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = targetEmail,
                    onValueChange = { targetEmail = it },
                    label = { Text("بريد المستخدم") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val clean = normalizeEmail(targetEmail)
                            if (clean.isEmpty() || clean == userEmail) {
                                feedbackMessage = "أدخل بريداً صحيحاً لمستخدم آخر"
                                return@Button
                            }
                            if (isBlockedEitherWay(clean, myBlockedEmails, usersWhoBlockedMe)) {
                                feedbackMessage = "لا يمكن متابعة هذا الحساب بسبب الحظر"
                                return@Button
                            }
                            db.collection("users").document(userId).set(
                                mapOf("followingEmails" to FieldValue.arrayUnion(clean)),
                                SetOptions.merge()
                            )
                            targetEmail = ""
                            feedbackMessage = "تمت إضافة الحساب إلى المتابَعين"
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("متابعة")
                    }
                    OutlinedButton(
                        onClick = {
                            val clean = normalizeEmail(targetEmail)
                            if (clean.isEmpty() || clean == userEmail) {
                                feedbackMessage = "أدخل بريداً صحيحاً لمستخدم آخر"
                                return@OutlinedButton
                            }
                            if (isBlockedEitherWay(clean, myBlockedEmails, usersWhoBlockedMe)) {
                                feedbackMessage = "لا يمكن إرسال طلب صداقة لهذا الحساب"
                                return@OutlinedButton
                            }
                            db.collection("friend_requests").add(
                                mapOf(
                                    "fromEmail" to userEmail,
                                    "toEmail" to clean,
                                    "status" to "pending",
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).addOnSuccessListener {
                                targetEmail = ""
                                feedbackMessage = "تم إرسال طلب الصداقة"
                            }.addOnFailureListener {
                                feedbackMessage = "تعذر إرسال طلب الصداقة"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("طلب صداقة")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "الأصدقاء: ${myProfile.friendsEmails.size}  •  المتابَعون: ${myProfile.followingEmails.size}  •  المجموعات: ${myProfile.joinedGroupIds.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (feedbackMessage.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(feedbackMessage, style = MaterialTheme.typography.bodySmall, color = EmeraldBright)
                }
            }
        }

        item {
            NadeemCard {
                Text("إنشاء مجموعة جديدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("اسم المجموعة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = groupDesc,
                    onValueChange = { groupDesc = it },
                    label = { Text("وصف المجموعة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val cleanName = groupName.trim()
                        if (cleanName.isNotEmpty() && userId.isNotEmpty()) {
                            db.collection("groups").add(
                                mapOf(
                                    "name" to cleanName,
                                    "description" to groupDesc.trim(),
                                    "ownerId" to userId,
                                    "ownerEmail" to userEmail,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).addOnSuccessListener { docRef ->
                                db.collection("users").document(userId).set(
                                    mapOf("joinedGroupIds" to FieldValue.arrayUnion(docRef.id)),
                                    SetOptions.merge()
                                )
                                groupName = ""
                                groupDesc = ""
                                feedbackMessage = "تم إنشاء المجموعة والانضمام إليها"
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إنشاء مجموعة")
                }
            }
        }

        items(groups, key = { it.id }) { grp ->
            val isJoined = grp.id in myProfile.joinedGroupIds
            NadeemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(grp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        if (grp.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(grp.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("المنشئ: ${grp.ownerEmail}", style = MaterialTheme.typography.labelSmall, color = SkyVibrant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (isJoined) {
                            TextButton(onClick = { activeGroupChat = grp }) {
                                Text("دردشة المجموعة", color = SkyVibrant)
                            }
                        }
                        if (userId.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    val fieldOp = if (isJoined) {
                                        FieldValue.arrayRemove(grp.id)
                                    } else {
                                        FieldValue.arrayUnion(grp.id)
                                    }
                                    db.collection("users").document(userId).set(
                                        mapOf("joinedGroupIds" to fieldOp),
                                        SetOptions.merge()
                                    )
                                }
                            ) {
                                Text(
                                    text = if (isJoined) "مغادرة" else "انضمام",
                                    color = if (isJoined) MaterialTheme.colorScheme.error else EmeraldBright
                                )
                            }
                        }
                        if (grp.ownerEmail.isNotEmpty() && grp.ownerEmail != userEmail) {
                            TextButton(onClick = { onOpenChat(grp.ownerEmail) }) {
                                Text("مراسلة")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessengerWideTab(
    userId: String,
    userEmail: String,
    myProfile: NadeemUserProfile,
    usersByEmail: Map<String, NadeemUserProfile>,
    myBlockedEmails: Set<String>,
    usersWhoBlockedMe: Set<String>,
    initialPartnerEmail: String,
    onPartnerChange: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    db: FirebaseFirestore
) {
    var selectedPartner by remember(initialPartnerEmail) { mutableStateOf(normalizeEmail(initialPartnerEmail)) }
    var newPartnerInput by remember { mutableStateOf("") }
    var contactSearchQuery by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }
    var mediaLink by remember { mutableStateOf("") }
    var chatError by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    var threadMessages by remember { mutableStateOf<List<NadeemMessage>>(emptyList()) }
    var lastPreviewByPartner by remember { mutableStateOf>(emptyMap()) }
    var unreadCountByPartner by remember { mutableStateOf>(emptyMap()) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val quickContacts = remember(
        myProfile.friendsEmails,
        myProfile.followingEmails,
        lastPreviewByPartner.keys,
        myBlockedEmails,
        usersWhoBlockedMe,
        contactSearchQuery
    ) {
        val q = contactSearchQuery.trim().lowercase()
        (myProfile.friendsEmails + myProfile.followingEmails + lastPreviewByPartner.keys)
            .map(::normalizeEmail)
            .filter { email ->
                email.isNotEmpty() &&
                    email != userEmail &&
                    !isBlockedEitherWay(email, myBlockedEmails, usersWhoBlockedMe) &&
                    (q.isEmpty() || email.contains(q) || (usersByEmail[email]?.displayName?.lowercase()?.contains(q) == true))
            }
            .distinct()
    }

    DisposableEffect(userEmail, myProfile.friendsEmails, myProfile.followingEmails) {
        if (userEmail.isEmpty()) {
            onDispose {}
        } else {
            val candidatePartners = (myProfile.friendsEmails + myProfile.followingEmails)
                .map(::normalizeEmail)
                .filter { it.isNotEmpty() && it != userEmail }
                .distinct()
                .take(25)

            val regs = candidatePartners.map { partner ->
                val cid = buildChatId(userEmail, partner)
                db.collection("chats")
                    .document(cid)
                    .collection("messages")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(10)
                    .addSnapshotListener { snap, _ ->
                        if (snap != null) {
                            val docs = snap.documents
                            val latest = docs.firstOrNull()
                            val previewText = latest?.let { d ->
                                val txt = (d.getString("text") ?: "").trim()
                                val media = (d.getString("mediaUrl") ?: "").trim()
                                when {
                                    txt.isNotEmpty() -> txt
                                    media.isNotEmpty() -> "مرفق وسائط"
                                    else -> ""
                                }
                            } ?: ""

                            val unread = docs.count { d ->
                                val sender = normalizeEmail(d.getString("senderEmail") ?: "")
                                val seen = d.getBoolean("seen") ?: false
                                sender == partner && !seen
                            }

                            lastPreviewByPartner = lastPreviewByPartner.toMutableMap().apply {
                                if (previewText.isNotEmpty()) put(partner, previewText)
                            }
                            unreadCountByPartner = unreadCountByPartner.toMutableMap().apply {
                                put(partner, unread)
                            }
                        }
                    }
            }

            onDispose { regs.forEach { it.remove() } }
        }
    }

    DisposableEffect(selectedPartner, userEmail) {
        val cleanPartner = normalizeEmail(selectedPartner)
        if (cleanPartner.isEmpty() || userEmail.isEmpty()) {
            threadMessages = emptyList()
            onDispose {}
        } else {
            val chatId = buildChatId(userEmail, cleanPartner)
            val reg = db.collection("chats")
                .document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        val mapped = snap.documents.map { d ->
                            val sender = normalizeEmail(d.getString("senderEmail") ?: "")
                            val seen = d.getBoolean("seen") ?: false
                            if (sender == cleanPartner && !seen) {
                                d.reference.update("seen", true)
                            }
                            NadeemMessage(
                                id = d.id,
                                senderEmail = sender,
                                receiverEmail = normalizeEmail(d.getString("receiverEmail") ?: ""),
                                text = d.getString("text") ?: "",
                                mediaUrl = d.getString("mediaUrl") ?: "",
                                seen = seen
                            )
                        }
                        threadMessages = mapped
                        if (mapped.isNotEmpty()) {
                            coroutineScope.launch {
                                listState.animateScrollToItem(mapped.lastIndex)
                            }
                        }
                    }
                }

            onDispose { reg.remove() }
        }
    }

    if (selectedPartner.isBlank()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                NadeemCard {
                    Text(
                        text = "الدردشات والرسائل",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPartnerInput,
                            onValueChange = { newPartnerInput = it },
                            label = { Text("ابدأ محادثة عبر البريد الإلكتروني") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = normalizeEmail(newPartnerInput)
                                if (clean.isEmpty() || clean == userEmail) {
                                    chatError = "أدخل بريد مستلم صحيح"
                                    return@Button
                                }
                                if (isBlockedEitherWay(clean, myBlockedEmails, usersWhoBlockedMe)) {
                                    chatError = "لا يمكن فتح المحادثة بسبب وجود حظر"
                                    return@Button
                                }
                                chatError = ""
                                selectedPartner = clean
                                onPartnerChange(clean)
                                newPartnerInput = ""
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("فتح")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = contactSearchQuery,
                        onValueChange = { contactSearchQuery = it },
                        label = { Text("ابحث في المحادثات وجهات الاتصال...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (chatError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(chatError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (quickContacts.isNotEmpty()) {
                item {
                    Text(
                        text = "المحادثات وجهات الاتصال",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(quickContacts, key = { contactEmail -> contactEmail }) { contactEmail ->
                    val partnerProfile = usersByEmail[contactEmail]
                    val displayTitle = partnerProfile?.displayName ?: defaultDisplayName(contactEmail)
                    val lastPreview = lastPreviewByPartner[contactEmail]
                    val unreadCount = unreadCountByPartner[contactEmail] ?: 0
                    val subtitleText = when {
                        lastPreview != null && lastPreview.isNotEmpty() -> lastPreview
                        partnerProfile == null -> contactEmail
                        partnerProfile.hideOnlineStatus -> "حالة الاتصال مخفية"
                        else -> "متاح للمراسلة"
                    }
                    NadeemCard(
                        modifier = Modifier.clickable {
                            chatError = ""
                            selectedPartner = contactEmail
                            onPartnerChange(contactEmail)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AvatarBadge(
                                    label = displayTitle,
                                    size = 46,
                                    avatarUrl = partnerProfile?.avatarUrl ?: "",
                                    dataSaver = myProfile.dataSaver
                                )
                                Column {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (unreadCount > 0) FontWeight.ExtraBold else FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (unreadCount > 0) {
                                Badge(containerColor = SkyVibrant, contentColor = Color.White) {
                                    Text(unreadCount.toString())
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = EmeraldBright
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        val partnerProfile = usersByEmail[selectedPartner]
        val partnerDisplayName = partnerProfile?.displayName ?: defaultDisplayName(selectedPartner)
        val blockedNow = isBlockedEitherWay(selectedPartner, myBlockedEmails, usersWhoBlockedMe)
        val statusText = when {
            blockedNow -> "المحادثة مقيدة بسبب الحظر"
            partnerProfile?.hideOnlineStatus == true -> "حالة الاتصال مخفية"
            else -> "دردشة مباشرة وآمنة"
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                selectedPartner = ""
                                onPartnerChange("")
                                chatError = ""
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع للدردشات",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        AvatarBadge(
                            label = partnerDisplayName,
                            size = 42,
                            avatarUrl = partnerProfile?.avatarUrl ?: "",
                            dataSaver = myProfile.dataSaver
                        )
                        Column {
                            Text(
                                text = partnerDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (blockedNow) MaterialTheme.colorScheme.error else EmeraldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (userId.isNotEmpty() && selectedPartner !in myBlockedEmails) {
                        TextButton(
                            onClick = {
                                db.collection("users").document(userId).set(
                                    mapOf("blockedEmails" to FieldValue.arrayUnion(selectedPartner)),
                                    SetOptions.merge()
                                )
                                chatError = "تم حظر $selectedPartner"
                            }
                        ) {
                            Text("حظر", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(threadMessages, key = { it.id }) { msg ->
                    val isMine = msg.senderEmail == userEmail
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isMine) 18.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 18.dp
                            ),
                            color = if (isMine) EmeraldBright else MaterialTheme.colorScheme.surface,
                            border = if (isMine) null else BorderStroke(1.dp, SkyVibrant.copy(alpha = 0.2f)),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .clickable {
                                    if (isMine) {
                                        val chatId = buildChatId(userEmail, selectedPartner)
                                        db.collection("chats")
                                            .document(chatId)
                                            .collection("messages")
                                            .document(msg.id)
                                            .delete()
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (msg.mediaUrl.isNotBlank()) {
                                    MediaPreviewBox(
                                        mediaType = "IMAGE",
                                        mediaUrl = msg.mediaUrl,
                                        lightText = isMine,
                                        dataSaver = myProfile.dataSaver,
                                        onOpenLink = onOpenLink
                                    )
                                    if (msg.text.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                                }
                                if (msg.text.isNotBlank()) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isMine) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (msg.seen) "تمت القراءة" else "تم الإرسال",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    if (mediaLink.isNotEmpty()) {
                        OutlinedTextField(
                            value = mediaLink,
                            onValueChange = { mediaLink = it },
                            label = { Text("رابط صورة أو فيديو (https://...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = {
                                if (mediaLink.isEmpty()) mediaLink = "https://"
                                else mediaLink = ""
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AttachFile,
                                contentDescription = "إرفاق رابط وسائط",
                                tint = SkyVibrant
                            )
                        }

                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { if (it.length <= 1000) messageText = it },
                            placeholder = { Text("اكتب رسالتك...") },
                            shape = RoundedCornerShape(22.dp),
                            maxLines = 4,
                            modifier = Modifier.weight(1f)
                        )

                        FilledIconButton(
                            onClick = {
                                val cleanText = messageText.trim()
                                val cleanMedia = mediaLink.trim().let { if (it == "https://") "" else it }
                                if (cleanText.isEmpty() && cleanMedia.isEmpty()) return@FilledIconButton

                                if (blockedNow) {
                                    chatError = "لا يمكن إرسال الرسالة لوجود حظر بين الطرفين"
                                    return@FilledIconButton
                                }

                                val chatId = buildChatId(userEmail, selectedPartner)
                                isSending = true
                                chatError = ""

                                db.collection("chats")
                                    .document(chatId)
                                    .collection("messages")
                                    .add(
                                        mapOf(
                                            "senderId" to userId,
                                            "senderEmail" to userEmail,
                                            "receiverEmail" to selectedPartner,
                                            "text" to cleanText,
                                            "mediaUrl" to cleanMedia,
                                            "seen" to false,
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                    ).addOnSuccessListener {
                                        isSending = false
                                        messageText = ""
                                        mediaLink = ""
                                    }.addOnFailureListener {
                                        isSending = false
                                        chatError = "تعذر إرسال الرسالة"
                                    }
                            },
                            enabled = !isSending && !blockedNow,
                            modifier = Modifier.size(48.dp)
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال"
                                )
                            }
                        }
                    }

                    if (chatError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(chatError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun FacebookStyleProfileTab(
    userId: String,
    userEmail: String,
    profile: NadeemUserProfile,
    db: FirebaseFirestore,
    onGoToFeed: () -> Unit,
    onGoToPrivacy: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenChat: (String) -> Unit
) {
    var innerSection by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }

    var editName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var editBio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var editCity by remember(profile.city) { mutableStateOf(profile.city) }
    var editWorkplace by remember(profile.workplace) { mutableStateOf(profile.workplace) }
    var editAvatarUrl by remember(profile.avatarUrl) { mutableStateOf(profile.avatarUrl) }
    var editCoverUrl by remember(profile.coverUrl) { mutableStateOf(profile.coverUrl) }
    var saveFeedback by remember { mutableStateOf("") }

    var myPosts by remember { mutableStateOf<List<NadeemPost>>(emptyList()) }

    DisposableEffect(userId, userEmail) {
        if (userId.isEmpty()) {
            onDispose {}
        } else {
            val reg = db.collection("posts")
                .whereEqualTo("authorId", userId)
                .limit(50)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        myPosts = snap.documents.map { d ->
                            @Suppress("UNCHECKED_CAST")
                            val liked = ((d.get("likedBy") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                            @Suppress("UNCHECKED_CAST")
                            val loved = ((d.get("lovedBy") as? List<String>) ?: emptyList()).map(::normalizeEmail)
                            NadeemPost(
                                id = d.id,
                                authorId = d.getString("authorId") ?: "",
                                authorEmail = normalizeEmail(d.getString("authorEmail") ?: userEmail),
                                content = d.getString("content") ?: "",
                                mediaType = d.getString("mediaType") ?: "TEXT",
                                mediaUrl = d.getString("mediaUrl") ?: "",
                                likedBy = liked,
                                lovedBy = loved,
                                commentsCount = d.getLong("commentsCount") ?: 0L
                            )
                        }
                    }
                }
            onDispose { reg.remove() }
        }
    }

    val myPhotoPosts = remember(myPosts) {
        myPosts.filter { it.mediaUrl.isNotBlank() }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = {
                Text(
                    text = "تعديل الملف الشخصي",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { if (it.length <= 60) editName = it },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { if (it.length <= 180) editBio = it },
                        label = { Text("النبذة التعريفية (Bio)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCity,
                        onValueChange = { if (it.length <= 60) editCity = it },
                        label = { Text("المدينة / الإقامة") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editWorkplace,
                        onValueChange = { if (it.length <= 80) editWorkplace = it },
                        label = { Text("العمل أو الدراسة") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editAvatarUrl,
                        onValueChange = { editAvatarUrl = it },
                        label = { Text("رابط الصورة الشخصية (اختياري)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCoverUrl,
                        onValueChange = { editCoverUrl = it },
                        label = { Text("رابط صورة الغلاف (اختياري)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (userId.isNotEmpty()) {
                            val finalName = editName.trim().ifBlank { defaultDisplayName(userEmail) }
                            db.collection("users").document(userId).set(
                                mapOf(
                                    "displayName" to finalName,
                                    "bio" to editBio.trim(),
                                    "city" to editCity.trim(),
                                    "workplace" to editWorkplace.trim(),
                                    "avatarUrl" to editAvatarUrl.trim(),
                                    "coverUrl" to editCoverUrl.trim(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                ),
                                SetOptions.merge()
                            ).addOnSuccessListener {
                                saveFeedback = "تم حفظ التعديلات بنجاح"
                            }
                        }
                        showEditDialog = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(195.dp)) {
                        val cleanCover = profile.coverUrl.trim()
                        if (!profile.dataSaver && cleanCover.isNotEmpty() && isValidHttpUrl(cleanCover)) {
                            SubcomposeAsyncImage(
                                model = cleanCover,
                                contentDescription = "غلاف الملف الشخصي",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .background(Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldBright, SkyVibrant)))
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clickable { showEditDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "تعديل الغلاف",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp)
                        ) {
                            AvatarBadge(
                                label = profile.displayName.ifBlank { userEmail },
                                size = 92,
                                avatarUrl = profile.avatarUrl,
                                dataSaver = profile.dataSaver
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.BottomEnd)
                                    .clickable { showEditDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "تغيير الصورة الشخصية",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = profile.displayName.ifBlank { defaultDisplayName(userEmail) },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (profile.privateProfile) {
                                AssistChip(
                                    onClick = onGoToPrivacy,
                                    label = { Text("حساب خاص", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = SkyVibrant
                        )

                        if (profile.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        if (saveFeedback.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = saveFeedback,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onGoToFeed,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("نشر جديد", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تعديل الملف", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onGoToPrivacy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Text("الإعدادات", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatItem(count = profile.friendsEmails.size, label = "أصدقاء")
                            ProfileStatItem(count = profile.followingEmails.size, label = "متابَعون")
                            ProfileStatItem(count = myPosts.size, label = "منشورات")
                            ProfileStatItem(count = profile.joinedGroupIds.size, label = "مجموعات")
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = innerSection == 0,
                                onClick = { innerSection = 0 },
                                label = { Text("المنشورات") }
                            )
                            FilterChip(
                                selected = innerSection == 1,
                                onClick = { innerSection = 1 },
                                label = { Text("حول") }
                            )
                            FilterChip(
                                selected = innerSection == 2,
                                onClick = { innerSection = 2 },
                                label = { Text("الصور") }
                            )
                            FilterChip(
                                selected = innerSection == 3,
                                onClick = { innerSection = 3 },
                                label = { Text("الأصدقاء") }
                            )
                        }
                    }
                }
            }
        }

        when (innerSection) {
            0 -> {
                if (myPosts.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            NadeemCard {
                                Text(
                                    text = "لم تقم بنشر أي منشورات بعد. انتقل إلى الرئيسية لمشاركة أول منشور لك.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(myPosts, key = { it.id }) { post ->
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            NadeemCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AvatarBadge(
                                            label = profile.displayName.ifBlank { userEmail },
                                            size = 38,
                                            avatarUrl = profile.avatarUrl,
                                            dataSaver = profile.dataSaver
                                        )
                                        Column {
                                            Text(
                                                text = profile.displayName.ifBlank { defaultDisplayName(userEmail) },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${post.likedBy.size} إعجاب • ${post.lovedBy.size} أحببته • ${post.commentsCount} تعليق",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldBright
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        db.collection("posts").document(post.id).delete()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "حذف المنشور",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                if (post.content.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(post.content, style = MaterialTheme.typography.bodyLarge)
                                }

                                if (post.mediaUrl.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    MediaPreviewBox(
                                        mediaType = post.mediaType,
                                        mediaUrl = post.mediaUrl,
                                        dataSaver = profile.dataSaver,
                                        onOpenLink = onOpenLink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                        NadeemCard {
                            Text(
                                text = "نبذة وحول الحساب",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            ProfileAboutRow(icon = Icons.Outlined.Email, label = "البريد الإلكتروني", value = userEmail)
                            ProfileAboutRow(
                                icon = Icons.Outlined.LocationOn,
                                label = "المدينة",
                                value = profile.city.ifBlank { "غير محددة" }
                            )
                            ProfileAboutRow(
                                icon = Icons.Outlined.WorkOutline,
                                label = "العمل أو الدراسة",
                                value = profile.workplace.ifBlank { "غير محدد" }
                            )
                            ProfileAboutRow(
                                icon = Icons.Outlined.Lock,
                                label = "خصوصية الحساب",
                                value = if (profile.privateProfile) "حساب خاص" else "حساب عام"
                            )
                            ProfileAboutRow(
                                icon = Icons.Outlined.VisibilityOff,
                                label = "حالة الاتصال",
                                value = if (profile.hideOnlineStatus) "مخفية" else "ظاهرة"
                            )
                        }
                    }
                }
            }

            2 -> {
                if (myPhotoPosts.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            NadeemCard {
                                Text(
                                    text = "لا توجد صور أو وسائط منشورة في ملفك الشخصي حالياً.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(myPhotoPosts, key = { it.id }) { mediaPost ->
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            NadeemCard {
                                MediaPreviewBox(
                                    mediaType = mediaPost.mediaType,
                                    mediaUrl = mediaPost.mediaUrl,
                                    dataSaver = profile.dataSaver,
                                    onOpenLink = onOpenLink
                                )
                                if (mediaPost.content.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(mediaPost.content, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                if (profile.friendsEmails.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            NadeemCard {
                                Text(
                                    text = "قائمة الأصدقاء فارغة حالياً. يمكنك إرسال طلبات صداقة من تبويب المجتمع.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(profile.friendsEmails, key = { it }) { friendEmail ->
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            NadeemCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AvatarBadge(friendEmail, size = 40, dataSaver = profile.dataSaver)
                                        Column {
                                            Text(
                                                text = defaultDisplayName(friendEmail),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = friendEmail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SkyVibrant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    TextButton(onClick = { onOpenChat(friendEmail) }) {
                                        Text("مراسلة")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatItem(count: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileAboutRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(20.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

private enum class SettingsSheetMode {
    NONE,
    SETTINGS_ACCOUNT,
    PRIVACY_CENTER,
    TIME_MANAGEMENT,
    DEVICE_REQUESTS,
    AD_ACTIVITY,
    LINK_HISTORY,
    LANGUAGE_PICKER,
    HELP_SUPPORT
}

@Composable
private fun SettingsMenuTile(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SettingsAndPrivacyHubTab(
    userId: String,
    userEmail: String,
    profile: NadeemUserProfile,
    db: FirebaseFirestore,
    onSignOut: () -> Unit
) {
    var activeSheet by remember { mutableStateOf(SettingsSheetMode.NONE) }
    var blockInput by remember { mutableStateOf("") }
    var supportNote by remember { mutableStateOf("") }
    var supportFeedback by remember { mutableStateOf("") }

    fun updateField(key: String, value: Any) {
        if (userId.isNotEmpty()) {
            db.collection("users").document(userId).set(
                mapOf(key to value, "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            )
        }
    }

    when (activeSheet) {
        SettingsSheetMode.SETTINGS_ACCOUNT -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("الإعدادات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الحساب النشط: $userEmail", style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حساب خاص")
                            Switch(
                                checked = profile.privateProfile,
                                onCheckedChange = { updateField("privateProfile", it) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إخفاء حالة الاتصال")
                            Switch(
                                checked = profile.hideOnlineStatus,
                                onCheckedChange = { updateField("hideOnlineStatus", it) }
                            )
                        }
                        HorizontalDivider()
                        Text("قائمة الحظر (${profile.blockedEmails.size})", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = blockInput,
                                onValueChange = { blockInput = it },
                                placeholder = { Text("بريد للحظر") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                val clean = normalizeEmail(blockInput)
                                if (clean.isNotEmpty() && clean != userEmail && userId.isNotEmpty()) {
                                    db.collection("users").document(userId).set(
                                        mapOf("blockedEmails" to FieldValue.arrayUnion(clean)),
                                        SetOptions.merge()
                                    )
                                    blockInput = ""
                                }
                            }) {
                                Text("حظر")
                            }
                        }
                        profile.blockedEmails.forEach { blocked ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(blocked, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    if (userId.isNotEmpty()) {
                                        db.collection("users").document(userId).set(
                                            mapOf("blockedEmails" to FieldValue.arrayRemove(blocked)),
                                            SetOptions.merge()
                                        )
                                    }
                                }) {
                                    Text("إلغاء", color = SkyVibrant)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("إغلاق") }
                }
            )
        }

        SettingsSheetMode.PRIVACY_CENTER -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("مركز الخصوصية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• الحظر يمنع الرسائل المتبادلة وظهور المنشورات والقصص بين الطرفين.")
                        Text("• الحساب الخاص: ${if (profile.privateProfile) "مفعّل" else "غير مفعّل"}")
                        Text("• عدد الحسابات المحظورة: ${profile.blockedEmails.size}")
                        Text("• التخزين المحلي مفعّل لقراءة البيانات عند انقطاع الاتصال.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("إغلاق") }
                }
            )
        }

        SettingsSheetMode.TIME_MANAGEMENT -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("إدارة الوقت", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الحد اليومي المحدد للتنبيه: ${profile.dailyTimeLimitMinutes} دقيقة")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30L, 60L, 120L).forEach { mins ->
                                FilterChip(
                                    selected = profile.dailyTimeLimitMinutes == mins,
                                    onClick = { updateField("dailyTimeLimitMinutes", mins) },
                                    label = { Text("$mins د") }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("تم") }
                }
            )
        }

        SettingsSheetMode.DEVICE_REQUESTS -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("طلبات الأجهزة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الجلسة النشطة الحالية: جهاز Android الحالي")
                        Text("معرّف الحساب: $userEmail")
                        Text("لا توجد طلبات تسجيل دخول معلقة من أجهزة أخرى.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("إغلاق") }
                }
            )
        }

        SettingsSheetMode.AD_ACTIVITY -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("نشاطك الإعلاني", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تخصيص المحتوى والنشاط")
                            Switch(
                                checked = profile.personalizedAds,
                                onCheckedChange = { updateField("personalizedAds", it) }
                            )
                        }
                        Text(
                            "تتحكم هذه الإعدادات في تفضيلات التخصيص المرتبطة بحسابك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("حفظ") }
                }
            )
        }

        SettingsSheetMode.LINK_HISTORY -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("سجل الروابط (${profile.visitedLinks.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (profile.visitedLinks.isEmpty()) {
                            Text("لا توجد روابط مسجلة حالياً.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            profile.visitedLinks.takeLast(15).reversed().forEach { link ->
                                Text(
                                    text = link,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    if (profile.visitedLinks.isNotEmpty()) {
                        TextButton(onClick = { updateField("visitedLinks", emptyList<String>()) }) {
                            Text("مسح السجل", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("إغلاق") }
                }
            )
        }

        SettingsSheetMode.LANGUAGE_PICKER -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("اللغة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("العربية", "English").forEach { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        updateField("appLanguage", lang)
                                        activeSheet = SettingsSheetMode.NONE
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lang)
                                if (profile.appLanguage == lang) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = EmeraldBright)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSheet = SettingsSheetMode.NONE }) { Text("إغلاق") }
                }
            )
        }

        SettingsSheetMode.HELP_SUPPORT -> {
            AlertDialog(
                onDismissRequest = { activeSheet = SettingsSheetMode.NONE },
                title = { Text("المساعدة والدعم", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("سياسة الخصوصية: نحترم خصوصية بياناتك وحسابك.", style = MaterialTheme.typography.bodySmall)
                        Text("الإبلاغ عن مشكلة أو اقتراح:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = supportNote,
                            onValueChange = { if (it.length <= 400) supportNote = it },
                            placeholder = { Text("اكتب ملاحظتك هنا...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (supportFeedback.isNotEmpty()) {
                            Text(supportFeedback, style = MaterialTheme.typography.bodySmall, color = EmeraldBright)
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (supportNote.isNotBlank() && userId.isNotEmpty()) {
                            db.collection("support_reports").add(
                                mapOf(
                                    "userId" to userId,
                                    "userEmail" to userEmail,
                                    "note" to supportNote.trim(),
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                            supportNote = ""
                            supportFeedback = "تم إرسال بلاغك بنجاح"
                        }
                    }) {
                        Text("إرسال")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        supportFeedback = ""
                        activeSheet = SettingsSheetMode.NONE
                    }) {
                        Text("إغلاق")
                    }
                }
            )
        }

        SettingsSheetMode.NONE -> Unit
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            NadeemCard {
                Text(
                    text = "المساعدة والدعم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                SettingsMenuTile(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    title = "المساعدة والدعم",
                    subtitle = "مركز المساعدة والإبلاغ عن مشكلة",
                    onClick = { activeSheet = SettingsSheetMode.HELP_SUPPORT }
                )
            }
        }

        item {
            NadeemCard {
                Text(
                    text = "الإعدادات والخصوصية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                SettingsMenuTile(
                    icon = Icons.Outlined.Settings,
                    title = "الإعدادات",
                    subtitle = if (profile.privateProfile) "حساب خاص • ${profile.blockedEmails.size} محظور" else "حساب عام • ${profile.blockedEmails.size} محظور",
                    onClick = { activeSheet = SettingsSheetMode.SETTINGS_ACCOUNT }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.Lock,
                    title = "مركز الخصوصية",
                    subtitle = "إدارة الخصوصية والحظر",
                    onClick = { activeSheet = SettingsSheetMode.PRIVACY_CENTER }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.Schedule,
                    title = "إدارة الوقت",
                    subtitle = "التنبيه اليومي: ${profile.dailyTimeLimitMinutes} دقيقة",
                    onClick = { activeSheet = SettingsSheetMode.TIME_MANAGEMENT }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.Devices,
                    title = "طلبات الأجهزة",
                    subtitle = "إدارة الجلسات والأجهزة",
                    onClick = { activeSheet = SettingsSheetMode.DEVICE_REQUESTS }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.Campaign,
                    title = "نشاطك الإعلاني",
                    subtitle = if (profile.personalizedAds) "مفعّل" else "متوقف",
                    onClick = { activeSheet = SettingsSheetMode.AD_ACTIVITY }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.Link,
                    title = "سجل الروابط",
                    subtitle = "${profile.visitedLinks.size} رابط محفوظ",
                    onClick = { activeSheet = SettingsSheetMode.LINK_HISTORY }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.DarkMode,
                    title = "الوضع المظلم",
                    subtitle = if (profile.darkMode) "مفعّل" else "إيقاف",
                    trailing = {
                        Switch(
                            checked = profile.darkMode,
                            onCheckedChange = { updateField("darkMode", it) }
                        )
                    },
                    onClick = { updateField("darkMode", !profile.darkMode) }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.Language,
                    title = "اللغة",
                    subtitle = profile.appLanguage,
                    onClick = { activeSheet = SettingsSheetMode.LANGUAGE_PICKER }
                )

                SettingsMenuTile(
                    icon = Icons.Outlined.PhoneAndroid,
                    title = "استخدام بيانات الاتصال الخلوية",
                    subtitle = if (profile.dataSaver) "توفير البيانات مفعّل" else "الوضع القياسي",
                    trailing = {
                        Switch(
                            checked = profile.dataSaver,
                            onCheckedChange = { updateField("dataSaver", it) }
                        )
                    },
                    onClick = { updateField("dataSaver", !profile.dataSaver) }
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("تسجيل الخروج ($userEmail)", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
