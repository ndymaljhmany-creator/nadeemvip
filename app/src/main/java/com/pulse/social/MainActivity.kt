package com.pulse.social

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

private val EmeraldDeep = Color(0xFF0D5C54)
private val EmeraldBright = Color(0xFF0F766E)
private val SkyVibrant = Color(0xFF0284C7)
private val GoldAccent = Color(0xFFD4AF37)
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
    size: Int = 40
) {
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "N"

    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(EmeraldBright, SkyVibrant)))
            .border(1.5.dp, GoldAccent.copy(alpha = 0.75f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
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

    val prefix = if (dataSaver) {
        "توفير البيانات — رابط: "
    } else if (mediaType.equals("VIDEO", true)) {
        "فيديو: "
    } else if (mediaType.equals("IMAGE", true)) {
        "صورة: "
    } else {
        "رابط: "
    }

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
                text = prefix + cleanUrl,
                style = MaterialTheme.typography.bodySmall,
                color = textTint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
private fun FeedAndStoriesTab(
    userId: String,
    userEmail: String,
    myProfile: NadeemUserProfile,
    usersByEmail: Map<String, NadeemUserProfile>,
    myBlockedEmails: Set<String>,
    usersWhoBlockedMe: Set<String>,
    onOpenLink: (String) -> Unit,
    db: FirebaseFirestore
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("الرئيسية والقصص — ${myProfile.displayName}", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Text("المستخدم: $userEmail", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SocialAndGroupsTab(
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
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("المجتمع والمجموعات (${incomingRequests.size} طلب صداقة)", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MessengerWideTab(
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
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("الرسائل", fontWeight = FontWeight.Bold)
        if (initialPartnerEmail.isNotBlank()) {
            Text("المحادثة مع: $initialPartnerEmail", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun FacebookStyleProfileTab(
    userId: String,
    userEmail: String,
    profile: NadeemUserProfile,
    db: FirebaseFirestore,
    onGoToFeed: () -> Unit,
    onGoToPrivacy: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenChat: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AvatarBadge(label = profile.displayName, size = 64)
        Spacer(modifier = Modifier.height(8.dp))
        Text(profile.displayName, fontWeight = FontWeight.Bold)
        Text(userEmail, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SettingsAndPrivacyHubTab(
    userId: String,
    userEmail: String,
    profile: NadeemUserProfile,
    db: FirebaseFirestore,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("الإعدادات والخصوصية", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onSignOut) {
            Text("تسجيل الخروج")
        }
    }
}
