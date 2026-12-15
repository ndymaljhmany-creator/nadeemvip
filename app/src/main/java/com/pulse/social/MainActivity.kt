package com.pulse.social

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

private val EmeraldPrimary = Color(0xFF0F766E)
private val SkyAccent = Color(0xFF0284C7)
private val GoldSoft = Color(0xFFD97706)
private val SurfaceSoft = Color(0xFFF3F7F6)

data class NadeemPost(
    val id: String = "",
    val authorId: String = "",
    val authorEmail: String = "",
    val content: String = "",
    val mediaType: String = "TEXT",
    val mediaUrl: String = "",
    val groupName: String = "",
    val likesCount: Long = 0L
)

data class NadeemStory(
    val id: String = "",
    val authorEmail: String = "",
    val caption: String = ""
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

        val colorScheme = lightColorScheme(
            primary = EmeraldPrimary,
            onPrimary = Color.White,
            secondary = SkyAccent,
            onSecondary = Color.White,
            tertiary = GoldSoft,
            background = SurfaceSoft,
            surface = Color.White
        )

        setContent {
            MaterialTheme(colorScheme = colorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentUser by remember { mutableStateOf(auth.currentUser) }

                    if (currentUser == null) {
                        NadeemAuthScreen(
                            onSuccess = {
                                currentUser = auth.currentUser
                                auth.currentUser?.let { user ->
                                    db.collection("users").document(user.uid).set(
                                        mapOf(
                                            "uid" to user.uid,
                                            "email" to (user.email ?: ""),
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
                            userEmail = currentUser?.email ?: "",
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
fun NadeemAuthScreen(onSuccess: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(EmeraldPrimary, SkyAccent))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Forum,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Nadeem",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = EmeraldPrimary
        )
        Text(
            text = "تواصل اجتماعي آمن وسريع في كل وقت",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("البريد الإلكتروني") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("كلمة المرور") },
            singleLine = true,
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
                    if (email.isBlank() || password.length < 6) {
                        errorMsg = "أدخل بريداً صحيحاً وكلمة مرور من 6 أحرف على الأقل"
                        return@Button
                    }
                    loading = true
                    errorMsg = ""
                    auth.signInWithEmailAndPassword(email.trim(), password)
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
                modifier = Modifier.weight(1f)
            ) {
                Text("تسجيل الدخول")
            }

            OutlinedButton(
                onClick = {
                    if (email.isBlank() || password.length < 6) {
                        errorMsg = "أدخل بريداً صحيحاً وكلمة مرور من 6 أحرف على الأقل"
                        return@OutlinedButton
                    }
                    loading = true
                    errorMsg = ""
                    auth.createUserWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener {
                            loading = false
                            onSuccess()
                        }
                        .addOnFailureListener { e ->
                            loading = false
                            errorMsg = e.localizedMessage ?: "تعذر إنشاء الحساب"
                        }
                },
                enabled = !loading,
                modifier = Modifier.weight(1f)
            ) {
                Text("حساب جديد")
            }
        }

        if (errorMsg.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = errorMsg, color = MaterialTheme.colorScheme.error)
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
    var blockedEmails by remember { mutableStateOf<List<String>>(emptyList()) }
    var followingEmails by remember { mutableStateOf<List<String>>(emptyList()) }
    var friendRequests by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(userId) {
        db.collection("users").document(userId)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    @Suppress("UNCHECKED_CAST")
                    blockedEmails = (snap.get("blockedEmails") as? List<String>) ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    followingEmails = (snap.get("followingEmails") as? List<String>) ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    friendRequests = (snap.get("friendRequests") as? List<String>) ?: emptyList()
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Nadeem",
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                },
                actions = {
                    IconButton(onClick = { selectedTab = 3 }) {
                        Icon(Icons.Outlined.Shield, contentDescription = "الخصوصية والحظر", tint = SkyAccent)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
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
                    blockedEmails = blockedEmails,
                    db = db
                )
                1 -> SocialAndGroupsTab(
                    userId = userId,
                    userEmail = userEmail,
                    followingEmails = followingEmails,
                    friendRequests = friendRequests,
                    db = db
                )
                2 -> MessagesTab(
                    userEmail = userEmail,
                    blockedEmails = blockedEmails,
                    db = db
                )
                3 -> PrivacyAndSafetyTab(
                    userId = userId,
                    userEmail = userEmail,
                    blockedEmails = blockedEmails,
                    db = db,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
fun FeedAndStoriesTab(
    userId: String,
    userEmail: String,
    blockedEmails: List<String>,
    db: FirebaseFirestore
) {
    var postText by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("TEXT") }
    var storyCaption by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf<List<NadeemPost>>(emptyList()) }
    var stories by remember { mutableStateOf<List<NadeemStory>>(emptyList()) }

    LaunchedEffect(Unit) {
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    posts = snap.documents.map { d ->
                        NadeemPost(
                            id = d.id,
                            authorId = d.getString("authorId") ?: "",
                            authorEmail = d.getString("authorEmail") ?: "",
                            content = d.getString("content") ?: "",
                            mediaType = d.getString("mediaType") ?: "TEXT",
                            mediaUrl = d.getString("mediaUrl") ?: "",
                            groupName = d.getString("groupName") ?: "",
                            likesCount = d.getLong("likesCount") ?: 0L
                        )
                    }
                }
            }

        db.collection("stories")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    stories = snap.documents.map { d ->
                        NadeemStory(
                            id = d.id,
                            authorEmail = d.getString("authorEmail") ?: "",
                            caption = d.getString("caption") ?: ""
                        )
                    }
                }
            }
    }

    val visiblePosts = posts.filterNot { it.authorEmail in blockedEmails }
    val visibleStories = stories.filterNot { it.authorEmail in blockedEmails }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        item {
            Text("القصص", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleStories.forEach { story ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.12f)),
                        modifier = Modifier.width(120.dp).height(90.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp).fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(story.authorEmail.substringBefore("@"), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            Text(story.caption, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = storyCaption,
                    onValueChange = { storyCaption = it },
                    label = { Text("أضف قصة سريعة...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (storyCaption.isNotBlank()) {
                        db.collection("stories").add(
                            mapOf(
                                "authorId" to userId,
                                "authorEmail" to userEmail,
                                "caption" to storyCaption.trim(),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        storyCaption = ""
                    }
                }) {
                    Text("قصة")
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إنشاء منشور جديد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = postText,
                        onValueChange = { postText = it },
                        label = { Text("بماذا تفكر يا نديم؟") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = mediaType == "TEXT", onClick = { mediaType = "TEXT" }, label = { Text("نص") })
                        FilterChip(selected = mediaType == "IMAGE", onClick = { mediaType = "IMAGE" }, label = { Text("صورة") })
                        FilterChip(selected = mediaType == "VIDEO", onClick = { mediaType = "VIDEO" }, label = { Text("فيديو") })
                    }
                    if (mediaType != "TEXT") {
                        OutlinedTextField(
                            value = mediaUrl,
                            onValueChange = { mediaUrl = it },
                            label = { Text(if (mediaType == "IMAGE") "رابط الصورة" else "رابط الفيديو") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Button(
                        onClick = {
                            if (postText.isNotBlank() || mediaUrl.isNotBlank()) {
                                db.collection("posts").add(
                                    mapOf(
                                        "authorId" to userId,
                                        "authorEmail" to userEmail,
                                        "content" to postText.trim(),
                                        "mediaType" to mediaType,
                                        "mediaUrl" to mediaUrl.trim(),
                                        "likesCount" to 0L,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                postText = ""
                                mediaUrl = ""
                                mediaType = "TEXT"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("نشر الآن")
                    }
                }
            }
        }

        items(visiblePosts, key = { it.id }) { post ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(post.authorEmail, style = MaterialTheme.typography.labelMedium, color = SkyAccent)
                        if (post.authorEmail != userEmail) {
                            Text(
                                text = "حظر",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.clickable {
                                    db.collection("users").document(userId).set(
                                        mapOf("blockedEmails" to FieldValue.arrayUnion(post.authorEmail)),
                                        SetOptions.merge()
                                    )
                                }
                            )
                        }
                    }
                    if (post.content.isNotBlank()) {
                        Text(post.content, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (post.mediaUrl.isNotBlank()) {
                        Text(
                            text = "[${post.mediaType}] ${post.mediaUrl}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            db.collection("posts").document(post.id)
                                .update("likesCount", FieldValue.increment(1))
                        }) {
                            Icon(Icons.Outlined.ThumbUp, contentDescription = "إعجاب", tint = EmeraldPrimary)
                        }
                        Text("${post.likesCount} إعجاب", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun SocialAndGroupsTab(
    userId: String,
    userEmail: String,
    followingEmails: List<String>,
    friendRequests: List<String>,
    db: FirebaseFirestore
) {
    var targetEmail by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    var groups by remember { mutableStateOf<List<NadeemGroup>>(emptyList()) }

    LaunchedEffect(Unit) {
        db.collection("groups")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    groups = snap.documents.map { d ->
                        NadeemGroup(
                            id = d.id,
                            name = d.getString("name") ?: "",
                            description = d.getString("description") ?: "",
                            ownerEmail = d.getString("ownerEmail") ?: ""
                        )
                    }
                }
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الصداقة والمتابعة", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = targetEmail,
                        onValueChange = { targetEmail = it },
                        label = { Text("بريد المستخدم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val clean = targetEmail.trim()
                                if (clean.isNotEmpty()) {
                                    db.collection("users").document(userId).set(
                                        mapOf("followingEmails" to FieldValue.arrayUnion(clean)),
                                        SetOptions.merge()
                                    )
                                    targetEmail = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("متابعة")
                        }
                        OutlinedButton(
                            onClick = {
                                val clean = targetEmail.trim()
                                if (clean.isNotEmpty()) {
                                    db.collection("friend_requests").add(
                                        mapOf(
                                            "fromEmail" to userEmail,
                                            "toEmail" to clean,
                                            "status" to "pending",
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    targetEmail = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("طلب صداقة")
                        }
                    }
                    Text("المتابَعون: ${followingEmails.size} | طلبات الصداقة: ${friendRequests.size}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إنشاء مجموعة جديدة", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("اسم المجموعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text("وصف المجموعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (groupName.isNotBlank()) {
                                db.collection("groups").add(
                                    mapOf(
                                        "name" to groupName.trim(),
                                        "description" to groupDesc.trim(),
                                        "ownerId" to userId,
                                        "ownerEmail" to userEmail,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                groupName = ""
                                groupDesc = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إنشاء مجموعة")
                    }
                }
            }
        }

        items(groups, key = { it.id }) { grp ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(grp.name, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    if (grp.description.isNotBlank()) {
                        Text(grp.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("المنشئ: ${grp.ownerEmail}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun MessagesTab(
    userEmail: String,
    blockedEmails: List<String>,
    db: FirebaseFirestore
) {
    var receiverEmail by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }
    var mediaLink by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<NadeemMessage>>(emptyList()) }

    LaunchedEffect(Unit) {
        db.collection("messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    messages = snap.documents.map { d ->
                        NadeemMessage(
                            id = d.id,
                            senderEmail = d.getString("senderEmail") ?: "",
                            receiverEmail = d.getString("receiverEmail") ?: "",
                            text = d.getString("text") ?: "",
                            mediaUrl = d.getString("mediaUrl") ?: ""
                        )
                    }
                }
            }
    }

    val visibleMessages = messages.filter { msg ->
        val involvesUser = msg.senderEmail == userEmail || msg.receiverEmail == userEmail
        val notBlocked = msg.senderEmail !in blockedEmails && msg.receiverEmail !in blockedEmails
        involvesUser && notBlocked
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("الرسائل الخاصة والوسائط", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = receiverEmail,
            onValueChange = { receiverEmail = it },
            label = { Text("بريد المستلم") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = mediaLink,
            onValueChange = { mediaLink = it },
            label = { Text("رابط صورة أو فيديو (اختياري)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                label = { Text("اكتب رسالة...") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val to = receiverEmail.trim()
                if (to.isNotEmpty() && (messageText.isNotBlank() || mediaLink.isNotBlank()) && to !in blockedEmails) {
                    db.collection("messages").add(
                        mapOf(
                            "senderEmail" to userEmail,
                            "receiverEmail" to to,
                            "text" to messageText.trim(),
                            "mediaUrl" to mediaLink.trim(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    messageText = ""
                    mediaLink = ""
                }
            }) {
                Text("إرسال")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibleMessages, key = { it.id }) { msg ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${msg.senderEmail} → ${msg.receiverEmail}", style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                        if (msg.text.isNotBlank()) {
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (msg.mediaUrl.isNotBlank()) {
                            Text("مرفق وسائط: ${msg.mediaUrl}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                        }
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
    blockedEmails: List<String>,
    db: FirebaseFirestore,
    onSignOut: () -> Unit
) {
    var blockInput by remember { mutableStateOf("") }
    var privateProfile by remember { mutableStateOf(false) }
    var hideOnlineStatus by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        db.collection("users").document(userId).get().addOnSuccessListener { doc ->
            if (doc != null && doc.exists()) {
                privateProfile = doc.getBoolean("privateProfile") ?: false
                hideOnlineStatus = doc.getBoolean("hideOnlineStatus") ?: false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الخصوصية والأمان والعمل بدون إنترنت", fontWeight = FontWeight.Bold)
                    Text("الحساب: $userEmail", style = MaterialTheme.typography.bodySmall)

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
                                db.collection("users").document(userId)
                                    .set(mapOf("privateProfile" to checked), SetOptions.merge())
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
                                db.collection("users").document(userId)
                                    .set(mapOf("hideOnlineStatus" to checked), SetOptions.merge())
                            }
                        )
                    }

                    Text(
                        "التخزين المحلي المؤقت مفعل تلقائياً لقراءة المحتوى المحفوظ عند انقطاع الإنترنت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إدارة قائمة الحظر (${blockedEmails.size})", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = blockInput,
                            onValueChange = { blockInput = it },
                            label = { Text("بريد لحظر المستخدم") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val clean = blockInput.trim()
                            if (clean.isNotEmpty() && clean != userEmail) {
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
                }
            }
        }

        items(blockedEmails) { blocked ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(blocked, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        db.collection("users").document(userId).set(
                            mapOf("blockedEmails" to FieldValue.arrayRemove(blocked)),
                            SetOptions.merge()
                        )
                    }) {
                        Text("إلغاء الحظر")
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
