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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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

private val EmeraldDeep = Color(0xFF0D5C54)
private val EmeraldBright = Color(0xFF0F766E)
private val SkyVibrant = Color(0xFF0284C7)
private val GoldAccent = Color(0xFFD4AF37)
private val CanvasMist = Color(0xFFF6FAF9)
private val CardPure = Color(0xFFFFFFFF)
private val SoftTint = Color(0xFFEAF4F2)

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
    val likesCount: Long = 0L
)

data class NadeemStory(
    val id: String = "",
    val authorEmail: String = "",
    val caption: String = "",
    val expiresAt: Timestamp? = null
)

data class NadeemGroup(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerEmail: String = ""
)

data class NadeemMessage(
    val id: String = "",
    val senderEmail: String = "",
    val receiverEmail: String = "",
    val text: String = "",
    val mediaUrl: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()

        val nadeemScheme = lightColorScheme(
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

        setContent {
            MaterialTheme(colorScheme = nadeemScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentUser by remember { mutableStateOf(auth.currentUser) }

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
        colors = CardDefaults.cardColors(containerColor = CardPure),
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.08f)),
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
    avatarUrl: String = ""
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
        if (cleanAvatar.isNotEmpty() && isValidHttpUrl(cleanAvatar)) {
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
    lightText: Boolean = false
) {
    val cleanUrl = mediaUrl.trim()
    if (cleanUrl.isEmpty()) return

    val isImage = mediaType.equals("IMAGE", ignoreCase = true) ||
        cleanUrl.endsWith(".png", true) ||
        cleanUrl.endsWith(".jpg", true) ||
        cleanUrl.endsWith(".jpeg", true) ||
        cleanUrl.endsWith(".webp", true)

    if (isImage && isValidHttpUrl(cleanUrl)) {
        SubcomposeAsyncImage(
            model = cleanUrl,
            contentDescription = "مرفق صورة",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp, max = 240.dp)
                .clip(RoundedCornerShape(14.dp)),
            loading = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(SoftTint),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            },
            error = {
                Surface(
                    color = if (lightText) Color.White.copy(alpha = 0.16f) else SoftTint,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تعذر تحميل الصورة: $cleanUrl",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lightText) Color.White else EmeraldDeep,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        )
    } else {
        Surface(
            color = if (lightText) Color.White.copy(alpha = 0.16f) else SoftTint,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (mediaType.equals("VIDEO", true)) Icons.Outlined.Videocam else Icons.Outlined.Link,
                    contentDescription = null,
                    tint = if (lightText) Color.White else EmeraldDeep,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (mediaType.equals("VIDEO", true)) "فيديو: $cleanUrl" else "رابط: $cleanUrl",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (lightText) Color.White else EmeraldDeep,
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
            color = EmeraldDeep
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
    // 0: الرئيسية، 1: المجتمع، 2: الرسائل، 3: الملف الشخصي، 4: الخصوصية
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
        containerColor = CanvasMist,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardPure),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Nadeem",
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldDeep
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
                            contentDescription = "الخصوصية والحظر",
                            tint = SkyVibrant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardPure, tonalElevation = 4.dp) {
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
                    label = { Text("الخصوصية") }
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
                    db = db
                )
                1 -> SocialAndGroupsTab(
                    userId = userId,
                    userEmail = userEmail,
                    myProfile = myProfile,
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
                    db = db
                )
                3 -> FacebookStyleProfileTab(
                    userId = userId,
                    userEmail = userEmail,
                    profile = myProfile,
                    db = db,
                    onGoToFeed = { selectedTab = 0 },
                    onGoToPrivacy = { selectedTab = 4 },
                    onOpenChat = { partner ->
                        activeChatPartner = normalizeEmail(partner)
                        selectedTab = 2
                    }
                )
                4 -> PrivacyAndSafetyTab(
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
fun FacebookStyleProfileTab(
    userId: String,
    userEmail: String,
    profile: NadeemUserProfile,
    db: FirebaseFirestore,
    onGoToFeed: () -> Unit,
    onGoToPrivacy: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    var innerSection by remember { mutableIntStateOf(0) } // 0: المنشورات، 1: حول، 2: الصور، 3: الأصدقاء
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
                            NadeemPost(
                                id = d.id,
                                authorId = d.getString("authorId") ?: "",
                                authorEmail = normalizeEmail(d.getString("authorEmail") ?: userEmail),
                                content = d.getString("content") ?: "",
                                mediaType = d.getString("mediaType") ?: "TEXT",
                                mediaUrl = d.getString("mediaUrl") ?: "",
                                likesCount = d.getLong("likesCount") ?: 0L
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
                    color = EmeraldDeep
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
                colors = CardDefaults.cardColors(containerColor = CardPure),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // غلاف الملف الشخصي + الصورة الشخصية بأسلوب فيسبوك
                    Box(modifier = Modifier.fillMaxWidth().height(195.dp)) {
                        val cleanCover = profile.coverUrl.trim()
                        if (cleanCover.isNotEmpty() && isValidHttpUrl(cleanCover)) {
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

                        // زر تغيير الغلاف السريع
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

                        // صورة البروفايل المتداخلة
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp)
                        ) {
                            AvatarBadge(
                                label = profile.displayName.ifBlank { userEmail },
                                size = 92,
                                avatarUrl = profile.avatarUrl
                            )
                            Surface(
                                color = CardPure,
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
                                        tint = EmeraldDeep,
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
                                color = EmeraldDeep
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

                        // أزرار الإجراءات السريعة بأسلوب فيسبوك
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
                                Text("الخصوصية", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = SoftTint)
                        Spacer(modifier = Modifier.height(10.dp))

                        // شريط الإحصائيات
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

                        // تبويبات الملف الشخصي الداخلية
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
                                            avatarUrl = profile.avatarUrl
                                        )
                                        Column {
                                            Text(
                                                text = profile.displayName.ifBlank { defaultDisplayName(userEmail) },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${post.likesCount} إعجاب",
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
                                    MediaPreviewBox(mediaType = post.mediaType, mediaUrl = post.mediaUrl)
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
                                color = EmeraldDeep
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
                                    mediaUrl = mediaPost.mediaUrl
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
                                        AvatarBadge(friendEmail, size = 40)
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
            color = EmeraldDeep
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@Composable
fun FeedAndStoriesTab(
    userId: String,
    userEmail: String,
    myProfile: NadeemUserProfile,
    usersByEmail: Map<String, NadeemUserProfile>,
    myBlockedEmails: Set<String>,
    usersWhoBlockedMe: Set<String>,
    db: FirebaseFirestore
) {
    var postText by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("TEXT") }
    var storyCaption by remember { mutableStateOf("") }
    var selectedStory by remember { mutableStateOf<NadeemStory?>(null) }
    var statusFeedback by remember { mutableStateOf("") }
    var isPublishingPost by remember { mutableStateOf(false) }

    var posts by remember { mutableStateOf<List<NadeemPost>>(emptyList()) }
    var stories by remember { mutableStateOf<List<NadeemStory>>(emptyList()) }

    DisposableEffect(Unit) {
        val postReg = db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    posts = snap.documents.map { d ->
                        NadeemPost(
                            id = d.id,
                            authorId = d.getString("authorId") ?: "",
                            authorEmail = normalizeEmail(d.getString("authorEmail") ?: ""),
                            content = d.getString("content") ?: "",
                            mediaType = d.getString("mediaType") ?: "TEXT",
                            mediaUrl = d.getString("mediaUrl") ?: "",
                            likesCount = d.getLong("likesCount") ?: 0L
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
                        NadeemStory(
                            id = d.id,
                            authorEmail = normalizeEmail(d.getString("authorEmail") ?: ""),
                            caption = d.getString("caption") ?: "",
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

    selectedStory?.let { story ->
        AlertDialog(
            onDismissRequest = { selectedStory = null },
            title = {
                Text(
                    text = "قصة ${usersByEmail[story.authorEmail]?.displayName ?: defaultDisplayName(story.authorEmail)}",
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(story.caption, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = story.authorEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyVibrant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedStory = null }) {
                    Text("إغلاق")
                }
            }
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
                    color = EmeraldDeep
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    visibleStories.forEach { story ->
                        val authorDisplay = usersByEmail[story.authorEmail]?.displayName ?: defaultDisplayName(story.authorEmail)
                        Box(
                            modifier = Modifier
                                .width(132.dp)
                                .height(106.dp)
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
                                .clickable { selectedStory = story }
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
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                        avatarUrl = myProfile.avatarUrl
                    )
                    Text(
                        text = "شارك منشوراً مع مجتمع Nadeem",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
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
                                    "likesCount" to 0L,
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
                            avatarUrl = authorProfile?.avatarUrl ?: ""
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
                    MediaPreviewBox(mediaType = post.mediaType, mediaUrl = post.mediaUrl)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        db.collection("posts").document(post.id)
                            .update("likesCount", FieldValue.increment(1))
                    }) {
                        Icon(Icons.Outlined.ThumbUp, contentDescription = "إعجاب", tint = EmeraldBright)
                    }
                    Text("${post.likesCount} إعجاب", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun SocialAndGroupsTab(
    userId: String,
    userEmail: String,
    myProfile: NadeemUserProfile,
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
                        color = EmeraldDeep
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    incomingRequests.forEach { req ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = req.fromEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        db.collection("friend_requests").document(req.id)
                                            .update("status", "accepted")
                                        db.collection("users").document(userId).set(
                                            mapOf("friendsEmails" to FieldValue.arrayUnion(req.fromEmail)),
                                            SetOptions.merge()
                                        )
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
                Text("الصداقة والمتابعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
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
                Text("إنشاء مجموعة جديدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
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
                        Text(grp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                        if (grp.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(grp.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("المنشئ: ${grp.ownerEmail}", style = MaterialTheme.typography.labelSmall, color = SkyVibrant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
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

    val quickContacts = remember(
        myProfile.friendsEmails,
        myProfile.followingEmails,
        myBlockedEmails,
        usersWhoBlockedMe,
        contactSearchQuery
    ) {
        val q = contactSearchQuery.trim().lowercase()
        (myProfile.friendsEmails + myProfile.followingEmails)
            .map(::normalizeEmail)
            .filter { email ->
                email.isNotEmpty() &&
                    email != userEmail &&
                    !isBlockedEitherWay(email, myBlockedEmails, usersWhoBlockedMe) &&
                    (q.isEmpty() || email.contains(q))
            }
            .distinct()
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
                        threadMessages = snap.documents.map { d ->
                            NadeemMessage(
                                id = d.id,
                                senderEmail = normalizeEmail(d.getString("senderEmail") ?: ""),
                                receiverEmail = normalizeEmail(d.getString("receiverEmail") ?: ""),
                                text = d.getString("text") ?: "",
                                mediaUrl = d.getString("mediaUrl") ?: ""
                            )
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
                        color = EmeraldDeep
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
                        label = { Text("ابحث في جهات الاتصال...") },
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
                        text = "جهات الاتصال المتاحة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(quickContacts, key = { it }) { contactEmail ->
                    val partnerProfile = usersByEmail[contactEmail]
                    val displayTitle = partnerProfile?.displayName ?: defaultDisplayName(contactEmail)
                    val onlineLabel = when {
                        partnerProfile == null -> "حساب Nadeem"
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
                                    size = 44,
                                    avatarUrl = partnerProfile?.avatarUrl ?: ""
                                )
                                Column {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = contactEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SkyVibrant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = onlineLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.ChatBubbleOutline,
                                contentDescription = null,
                                tint = EmeraldBright
                            )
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
                color = CardPure,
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
                                tint = EmeraldDeep
                            )
                        }
                        AvatarBadge(
                            label = partnerDisplayName,
                            size = 42,
                            avatarUrl = partnerProfile?.avatarUrl ?: ""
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
                            color = if (isMine) EmeraldBright else CardPure,
                            border = if (isMine) null else BorderStroke(1.dp, SkyVibrant.copy(alpha = 0.16f)),
                            shadowElevation = 1.dp,
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (msg.mediaUrl.isNotBlank()) {
                                    MediaPreviewBox(
                                        mediaType = "IMAGE",
                                        mediaUrl = msg.mediaUrl,
                                        lightText = isMine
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
                            }
                        }
                    }
                }
            }

            Surface(
                color = CardPure,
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
fun PrivacyAndSafetyTab(
    userId: String,
    userEmail: String,
    profile: NadeemUserProfile,
    db: FirebaseFirestore,
    onSignOut: () -> Unit
) {
    var blockInput by remember { mutableStateOf("") }
    var privateProfile by remember(profile.privateProfile) { mutableStateOf(profile.privateProfile) }
    var hideOnlineStatus by remember(profile.hideOnlineStatus) { mutableStateOf(profile.hideOnlineStatus) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            NadeemCard {
                Text("الخصوصية والأمان والعمل بدون إنترنت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                Spacer(modifier = Modifier.height(4.dp))
                Text("الحساب النشط: $userEmail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حساب خاص")
                    Switch(
                        checked = privateProfile,
                        onCheckedChange = { checked ->
                            privateProfile = checked
                            if (userId.isNotEmpty()) {
                                db.collection("users").document(userId)
                                    .set(mapOf("privateProfile" to checked), SetOptions.merge())
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إخفاء حالة الاتصال")
                    Switch(
                        checked = hideOnlineStatus,
                        onCheckedChange = { checked ->
                            hideOnlineStatus = checked
                            if (userId.isNotEmpty()) {
                                db.collection("users").document(userId)
                                    .set(mapOf("hideOnlineStatus" to checked), SetOptions.merge())
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "التخزين المحلي مفعل تلقائياً لقراءة البيانات المحفوظة عند انقطاع الاتصال.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright
                )
            }
        }

        item {
            NadeemCard {
                Text("قائمة الحظر (${profile.blockedEmails.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = blockInput,
                        onValueChange = { blockInput = it },
                        label = { Text("بريد المستخدم للحظر") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = normalizeEmail(blockInput)
                            if (clean.isNotEmpty() && clean != userEmail && userId.isNotEmpty()) {
                                db.collection("users").document(userId).set(
                                    mapOf("blockedEmails" to FieldValue.arrayUnion(clean)),
                                    SetOptions.merge()
                                )
                                blockInput = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("حظر")
                    }
                }
            }
        }

        items(profile.blockedEmails, key = { it }) { blocked ->
            NadeemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(blocked, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        if (userId.isNotEmpty()) {
                            db.collection("users").document(userId).set(
                                mapOf("blockedEmails" to FieldValue.arrayRemove(blocked)),
                                SetOptions.merge()
                            )
                        }
                    }) {
                        Text("إلغاء الحظر", color = SkyVibrant)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
