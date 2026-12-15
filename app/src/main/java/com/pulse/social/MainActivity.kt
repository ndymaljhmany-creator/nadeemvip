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
import coil.compose.AsyncImage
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
            AsyncImage(
                model = cleanAvatar,
                contentDescription = "الصورة الشخصية",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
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
        AsyncImage(
            model = cleanUrl,
            contentDescription = "مرفق صورة",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp, max = 240.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenLink(cleanUrl) }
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
