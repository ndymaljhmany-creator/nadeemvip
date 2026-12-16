package com.pulse.social

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.UUID

private val MauvePrimary = Color(0xFF6A3EA1)
private val MauveDark = Color(0xFF4A2574)
private val MauveLight = Color(0xFFF3ECFF)
private val MauveAccent = Color(0xFF8E5CD0)
private val MauveSoftBg = Color(0xFFF6F2FC)
private val CardSurface = Color(0xFFFFFFFF)
private val TextDark = Color(0xFF1E132B)
private val TextMuted = Color(0xFF67587A)
private val LoveColor = Color(0xFFE53969)

private val NadeemColorScheme = lightColorScheme(
    primary = MauvePrimary,
    onPrimary = Color.White,
    primaryContainer = MauveLight,
    onPrimaryContainer = MauveDark,
    secondary = MauveAccent,
    onSecondary = Color.White,
    background = MauveSoftBg,
    onBackground = TextDark,
    surface = CardSurface,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFECE3FA),
    onSurfaceVariant = TextMuted
)

private enum class MediaKind {
    NONE,
    IMAGE,
    VIDEO
}

private enum class ReactionKind {
    NONE,
    LIKE,
    LOVE,
    CARE
}

private enum class NotificationKind {
    LIKE,
    LOVE,
    COMMENT,
    FRIEND,
    MESSAGE,
    GROUP
}

private data class MediaAttachment(
    val kind: MediaKind = MediaKind.NONE,
    val uriString: String? = null,
    val label: String = ""
)

private data class AppNotification(
    val id: Int,
    val title: String,
    val body: String,
    val timeAgo: String,
    val kind: NotificationKind,
    val isRead: Boolean = false
)

private data class SavedAccount(
    val fullName: String,
    val email: String,
    val bio: String = "أهلاً بكم في حسابي على نديم ✨",
    val city: String = "دمشق",
    val avatarUri: String? = null,
    val coverUri: String? = null
)

private data class UserAppSettings(
    val showOnlineStatus: Boolean = true,
    val privateMessagesAllowed: Boolean = true,
    val friendRequestsAllowed: Boolean = true,
    val soundNotifications: Boolean = true,
    val pushNotifications: Boolean = true,
    val hdVideoCalls: Boolean = true,
    val autoSaveMedia: Boolean = false,
    val selectedLanguage: String = "العربية"
)

private class AuthStorage(context: Context) {
    private val prefs = context.getSharedPreferences("nadeem_auth_prefs", Context.MODE_PRIVATE)

    init {
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.endsWith("_password") }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    fun saveAccount(account: SavedAccount) {
        val key = account.email.trim().lowercase()
        prefs.edit()
            .putString("acc_${key}_name", account.fullName)
            .putString("acc_${key}_bio", account.bio)
            .putString("acc_${key}_city", account.city)
            .putString("acc_${key}_avatar", account.avatarUri)
            .putString("acc_${key}_cover", account.coverUri)
            .apply()
    }

    fun updateProfile(
        email: String,
        name: String,
        bio: String,
        city: String,
        avatarUri: String?,
        coverUri: String?
    ) {
        val key = email.trim().lowercase()
        prefs.edit()
            .putString("acc_${key}_name", name)
            .putString("acc_${key}_bio", bio)
            .putString("acc_${key}_city", city)
            .putString("acc_${key}_avatar", avatarUri)
            .putString("acc_${key}_cover", coverUri)
            .putString("session_name", name)
            .apply()
    }

    fun findAccount(email: String): SavedAccount? {
        val cleanEmail = email.trim().lowercase()
        val name = prefs.getString("acc_${cleanEmail}_name", null) ?: return null
        val bio = prefs.getString("acc_${cleanEmail}_bio", "أهلاً بكم في حسابي على نديم ✨") ?: ""
        val city = prefs.getString("acc_${cleanEmail}_city", "دمشق") ?: "دمشق"
        val avatar = prefs.getString("acc_${cleanEmail}_avatar", null)
        val cover = prefs.getString("acc_${cleanEmail}_cover", null)
        return SavedAccount(
            fullName = name,
            email = cleanEmail,
            bio = bio,
            city = city,
            avatarUri = avatar,
            coverUri = cover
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

private class FirebaseAccountService {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun isSignedInAs(email: String): Boolean =
        auth.currentUser?.email.equals(email, ignoreCase = true)

    fun signOut() {
        auth.signOut()
    }

    fun register(
        name: String,
        email: String,
        password: String,
        onComplete: (String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    onComplete("تعذر إنشاء الحساب. حاول مرة أخرى.")
                    return@addOnSuccessListener
                }

                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                user.updateProfile(profileUpdate)
                    .addOnSuccessListener {
                        writeProfile(user.uid, name, "", "أهلاً بكم في حسابي على نديم ✨", onComplete)
                    }
                    .addOnFailureListener { error ->
                        onComplete(error.localizedMessage ?: "تعذر حفظ اسم الحساب.")
                    }
            }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر إنشاء الحساب.")
            }
    }

    fun signIn(
        email: String,
        password: String,
        onComplete: (SavedAccount?, String?) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    onComplete(null, "تعذر تسجيل الدخول. حاول مرة أخرى.")
                    return@addOnSuccessListener
                }

                firestore.collection("users").document(user.uid).get()
                    .addOnSuccessListener { document ->
                        val name = document.getString("name")
                            ?: user.displayName
                            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                        val city = document.getString("city").orEmpty()
                        val bio = document.getString("bio") ?: "أهلاً بكم في حسابي على نديم ✨"
                        writeProfile(user.uid, name, city, bio) { error ->
                            val account = if (error == null) {
                                SavedAccount(
                                    fullName = name,
                                    email = email,
                                    bio = bio,
                                    city = city.ifBlank { "دمشق" }
                                )
                            } else {
                                null
                            }
                            onComplete(account, error)
                        }
                    }
                    .addOnFailureListener { error ->
                        onComplete(null, error.localizedMessage ?: "تعذر تحميل ملف الحساب.")
                    }
            }
            .addOnFailureListener { error ->
                onComplete(null, error.localizedMessage ?: "تعذر تسجيل الدخول.")
            }
    }

    fun updateProfile(
        name: String,
        city: String,
        bio: String,
        onComplete: (String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete("يجب تسجيل الدخول لمزامنة الملف الشخصي.")
            return
        }
        writeProfile(uid, name, city, bio, onComplete)
    }

    fun listenSettings(
        onSettings: (UserAppSettings) -> Unit,
        onFailure: (String) -> Unit
    ): ListenerRegistration? {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure("يجب تسجيل الدخول لتحميل الإعدادات.")
            return null
        }
        return firestore.collection("users").document(uid)
            .collection("settings").document("app")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.localizedMessage ?: "تعذر تحميل الإعدادات.")
                } else if (snapshot != null && snapshot.exists()) {
                    onSettings(
                        UserAppSettings(
                            showOnlineStatus = snapshot.getBoolean("showOnlineStatus") ?: true,
                            privateMessagesAllowed = snapshot.getBoolean("privateMessagesAllowed") ?: true,
                            friendRequestsAllowed = snapshot.getBoolean("friendRequestsAllowed") ?: true,
                            soundNotifications = snapshot.getBoolean("soundNotifications") ?: true,
                            pushNotifications = snapshot.getBoolean("pushNotifications") ?: true,
                            hdVideoCalls = snapshot.getBoolean("hdVideoCalls") ?: true,
                            autoSaveMedia = snapshot.getBoolean("autoSaveMedia") ?: false,
                            selectedLanguage = snapshot.getString("selectedLanguage") ?: "العربية"
                        )
                    )
                }
            }
    }

    fun saveSettings(settings: UserAppSettings, onComplete: (String?) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete("يجب تسجيل الدخول لحفظ الإعدادات.")
            return
        }
        val values = mapOf(
            "showOnlineStatus" to settings.showOnlineStatus,
            "privateMessagesAllowed" to settings.privateMessagesAllowed,
            "friendRequestsAllowed" to settings.friendRequestsAllowed,
            "soundNotifications" to settings.soundNotifications,
            "pushNotifications" to settings.pushNotifications,
            "hdVideoCalls" to settings.hdVideoCalls,
            "autoSaveMedia" to settings.autoSaveMedia,
            "selectedLanguage" to settings.selectedLanguage
        )
        firestore.collection("users").document(uid)
            .collection("settings").document("app")
            .set(values, SetOptions.merge())
            .addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر حفظ الإعدادات.")
            }
    }

    fun searchUsers(
        queryText: String,
        onComplete: (List<FriendItem>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            onFailure(IllegalStateException("يجب تسجيل الدخول للبحث عن الحسابات."))
            return
        }

        val query = queryText.trim().lowercase(Locale.ROOT)
        if (query.isBlank()) {
            onComplete(emptyList())
            return
        }

        val results = linkedMapOf<String, FriendItem>()
        var completedQueries = 0
        var failureReported = false
        val onQueryComplete: () -> Unit = {
            completedQueries++
            if (completedQueries == 2 && !failureReported) {
                onComplete(results.values.toList())
            }
        }
        val onQueryFailure: (Exception) -> Unit = { error ->
            if (!failureReported) {
                failureReported = true
                onFailure(error)
            }
        }

        listOf("nameSearch", "citySearch").forEach { field ->
            firestore.collection("users")
                .orderBy(field)
                .startAt(query)
                .endAt("$query\uf8ff")
                .limit(30)
                .get()
                .addOnSuccessListener { snapshot ->
                    snapshot.documents.forEach { document ->
                        if (document.id != currentUid) {
                            val name = document.getString("name").orEmpty()
                            if (name.isNotBlank()) {
                                results[document.id] = FriendItem(
                                    id = document.id.hashCode(),
                                    name = name,
                                    mutualFriends = 0,
                                    city = document.getString("city").orEmpty(),
                                    lastMessage = "",
                                    isOnline = false,
                                    isFriend = false,
                                    firebaseUid = document.id
                                )
                            }
                        }
                    }
                    onQueryComplete()
                }
                .addOnFailureListener(onQueryFailure)
        }
    }

    private fun writeProfile(
        uid: String,
        name: String,
        city: String,
        bio: String,
        onComplete: (String?) -> Unit
    ) {
        val normalizedName = name.trim().lowercase(Locale.ROOT)
        val normalizedCity = city.trim().lowercase(Locale.ROOT)
        val profile = mapOf(
            "name" to name.trim(),
            "nameSearch" to normalizedName,
            "city" to city.trim(),
            "citySearch" to normalizedCity,
            "bio" to bio.trim()
        )
        firestore.collection("users").document(uid)
            .set(profile, SetOptions.merge())
            .addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر مزامنة ملف الحساب.")
            }
    }
}

private class FirebaseChatService {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private var messageListener: ListenerRegistration? = null
    private var activeChatId: String? = null

    fun listen(
        otherUserUid: String,
        onMessages: (List<ChatBubble>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null || otherUserUid == currentUser.uid) {
            onFailure("تعذر بدء المحادثة: الحساب غير متاح.")
            return
        }

        val chatId = chatId(currentUser.uid, otherUserUid)
        activeChatId = chatId
        messageListener?.remove()
        val chat = firestore.collection("chats").document(chatId)
        chat.set(
            mapOf(
                "participants" to listOf(currentUser.uid, otherUserUid).sorted(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).addOnSuccessListener {
            if (activeChatId != chatId) return@addOnSuccessListener
            messageListener = chat.collection("messages")
                .orderBy("sentAt")
                .limitToLast(300)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        onFailure(error.localizedMessage ?: "تعذر تحميل الرسائل.")
                    } else if (snapshot != null) {
                        val messages = snapshot.documents.mapNotNull { document ->
                            val senderUid = document.getString("senderUid") ?: return@mapNotNull null
                            ChatBubble(
                                senderName = document.getString("senderName") ?: "مستخدم",
                                text = document.getString("text").orEmpty(),
                                timeText = "الآن",
                                isMe = senderUid == currentUser.uid,
                                messageId = document.id
                            )
                        }
                        onMessages(messages)
                    }
                }
        }.addOnFailureListener { error ->
            if (activeChatId == chatId) {
                onFailure(error.localizedMessage ?: "تعذر فتح المحادثة.")
            }
        }
    }

    fun stopListening() {
        activeChatId = null
        messageListener?.remove()
        messageListener = null
    }

    fun sendText(
        otherUserUid: String,
        text: String,
        onComplete: (String?) -> Unit
    ) {
        val sender = auth.currentUser
        if (sender == null || otherUserUid == sender.uid) {
            onComplete("تعذر إرسال الرسالة: الحساب غير متاح.")
            return
        }

        val chatId = chatId(sender.uid, otherUserUid)
        val chat = firestore.collection("chats").document(chatId)
        val participants = listOf(sender.uid, otherUserUid).sorted()
        chat.set(
            mapOf(
                "participants" to participants,
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastMessage" to text.trim()
            ),
            SetOptions.merge()
        ).addOnSuccessListener {
            chat.collection("messages").add(
                mapOf(
                    "senderUid" to sender.uid,
                    "senderName" to (sender.displayName ?: "مستخدم"),
                    "text" to text.trim(),
                    "sentAt" to FieldValue.serverTimestamp()
                )
            ).addOnSuccessListener {
                onComplete(null)
            }.addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر إرسال الرسالة.")
            }
        }.addOnFailureListener { error ->
            onComplete(error.localizedMessage ?: "تعذر فتح المحادثة.")
        }
    }

    fun clearMessages(otherUserUid: String, onComplete: (String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid == null || otherUserUid == currentUid) {
            onComplete("تعذر مسح المحادثة: الحساب غير متاح.")
            return
        }

        val messages = firestore.collection("chats")
            .document(chatId(currentUid, otherUserUid))
            .collection("messages")

        fun deleteNextPage() {
            messages.limit(400).get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot.isEmpty) {
                        onComplete(null)
                    } else {
                        val batch = firestore.batch()
                        snapshot.documents.forEach { batch.delete(it.reference) }
                        batch.commit()
                            .addOnSuccessListener { deleteNextPage() }
                            .addOnFailureListener { error ->
                                onComplete(error.localizedMessage ?: "تعذر مسح المحادثة.")
                            }
                    }
                }
                .addOnFailureListener { error ->
                    onComplete(error.localizedMessage ?: "تعذر تحميل المحادثة للمسح.")
                }
        }

        deleteNextPage()
    }

    private fun chatId(firstUid: String, secondUid: String): String =
        listOf(firstUid, secondUid).sorted().joinToString("_")
}

private class FirebaseFeedService {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun listenPosts(
        onPosts: (List<PostItem>) -> Unit,
        onFailure: (String) -> Unit
    ): ListenerRegistration? {
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            onFailure("يجب تسجيل الدخول لتحميل المنشورات.")
            return null
        }

        return firestore.collection("posts")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.localizedMessage ?: "تعذر تحميل المنشورات.")
                } else if (snapshot != null) {
                    val posts = snapshot.documents.mapNotNull { document ->
                        val authorUid = document.getString("authorUid") ?: return@mapNotNull null
                        val reactions = document.get("reactions") as? Map<*, *>
                        val myReaction = ReactionKind.values().firstOrNull {
                            it.name == reactions?.get(currentUid)
                        } ?: ReactionKind.NONE
                        val comments = (document.get("comments") as? List<*>)?.mapNotNull { item ->
                            val comment = item as? Map<*, *> ?: return@mapNotNull null
                            val author = comment["author"] as? String ?: return@mapNotNull null
                            val text = comment["text"] as? String ?: return@mapNotNull null
                            PostComment(
                                author = author,
                                text = text,
                                id = comment["id"] as? String,
                                authorUid = comment["authorUid"] as? String
                            )
                        }.orEmpty()

                        PostItem(
                            id = document.id.hashCode(),
                            author = document.getString("author").orEmpty(),
                            timeAgo = "حديثاً",
                            content = document.getString("content").orEmpty(),
                            sharedFrom = document.getString("sharedFrom"),
                            reactionsCount = (document.getLong("reactionsCount") ?: 0L).toInt(),
                            myReaction = myReaction,
                            comments = comments,
                            sharesCount = (document.getLong("sharesCount") ?: 0L).toInt(),
                            firebaseId = document.id,
                            authorUid = authorUid
                        )
                    }
                    onPosts(posts)
                }
            }
    }

    fun publishPost(
        authorName: String,
        content: String,
        onComplete: (String?) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onComplete("يجب تسجيل الدخول لنشر منشور.")
            return
        }
        val post = mapOf(
            "authorUid" to user.uid,
            "author" to authorName,
            "content" to content.trim(),
            "createdAt" to FieldValue.serverTimestamp(),
            "sharedFrom" to null,
            "comments" to emptyList<Map<String, String>>(),
            "reactions" to emptyMap<String, String>(),
            "reactionsCount" to 0L,
            "sharesCount" to 0L
        )
        firestore.collection("posts")
            .add(post)
            .addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر نشر المنشور.")
            }
    }

    fun addComment(
        postId: String,
        authorName: String,
        text: String,
        onComplete: (String?) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onComplete("يجب تسجيل الدخول لإضافة تعليق.")
            return
        }
        val comment = mapOf(
            "id" to UUID.randomUUID().toString(),
            "authorUid" to user.uid,
            "author" to authorName,
            "text" to text.trim()
        )
        firestore.collection("posts").document(postId)
            .update("comments", FieldValue.arrayUnion(comment))
            .addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر إضافة التعليق.")
            }
    }

    fun setReaction(
        postId: String,
        reaction: ReactionKind,
        onComplete: (String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete("يجب تسجيل الدخول للتفاعل مع المنشور.")
            return
        }
        val postRef = firestore.collection("posts").document(postId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(postRef)
            val reactions = (snapshot.get("reactions") as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (key, value) ->
                    val userId = key as? String ?: return@mapNotNull null
                    val kind = value as? String ?: return@mapNotNull null
                    userId to kind
                }
                ?.toMap()
                ?.toMutableMap()
                ?: mutableMapOf()
            val previous = reactions[uid]
            val count = snapshot.getLong("reactionsCount") ?: 0L
            when {
                reaction == ReactionKind.NONE && previous != null -> {
                    reactions.remove(uid)
                    transaction.update(
                        postRef,
                        mapOf(
                            "reactions" to reactions,
                            "reactionsCount" to (count - 1).coerceAtLeast(0)
                        )
                    )
                }
                reaction != ReactionKind.NONE && previous != reaction.name -> {
                    reactions[uid] = reaction.name
                    val countDelta = if (previous == null) 1L else 0L
                    transaction.update(
                        postRef,
                        mapOf(
                            "reactions" to reactions,
                            "reactionsCount" to (count + countDelta)
                        )
                    )
                }
            }
            true
        }.addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر حفظ التفاعل.")
            }
    }

    fun setSaved(
        postId: String,
        isSaved: Boolean,
        onComplete: (String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete("يجب تسجيل الدخول لحفظ المنشور.")
            return
        }
        val savedRef = firestore.collection("users").document(uid)
            .collection("savedPosts").document(postId)
        val task = if (isSaved) {
            savedRef.set(mapOf("savedAt" to FieldValue.serverTimestamp()))
        } else {
            savedRef.delete()
        }
        task.addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر حفظ إعداد المنشور.")
            }
    }

    fun sharePost(
        post: PostItem,
        authorName: String,
        onComplete: (String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        val originalId = post.firebaseId
        if (uid == null || originalId == null) {
            onComplete("تعذر مشاركة هذا المنشور.")
            return
        }

        val batch = firestore.batch()
        val originalRef = firestore.collection("posts").document(originalId)
        val sharedRef = firestore.collection("posts").document()
        batch.update(originalRef, "sharesCount", FieldValue.increment(1))
        batch.set(
            sharedRef,
            mapOf(
                "authorUid" to uid,
                "author" to authorName,
                "content" to post.content,
                "createdAt" to FieldValue.serverTimestamp(),
                "sharedFrom" to post.author,
                "comments" to emptyList<Map<String, String>>(),
                "reactions" to emptyMap<String, String>(),
                "reactionsCount" to 0L,
                "sharesCount" to 0L
            )
        )
        batch.commit()
            .addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذرت مشاركة المنشور.")
            }
    }

    fun listenSavedPosts(
        onSavedIds: (Set<String>) -> Unit,
        onFailure: (String) -> Unit
    ): ListenerRegistration? {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure("يجب تسجيل الدخول لتحميل المنشورات المحفوظة.")
            return null
        }
        return firestore.collection("users").document(uid)
            .collection("savedPosts")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.localizedMessage ?: "تعذر تحميل المنشورات المحفوظة.")
                } else if (snapshot != null) {
                    onSavedIds(snapshot.documents.mapTo(mutableSetOf()) { it.id })
                }
            }
    }
}

private class FirebaseGroupService {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private var messageListener: ListenerRegistration? = null
    private var activeGroupId: String? = null

    fun listenGroups(
        onGroups: (List<GroupItem>) -> Unit,
        onFailure: (String) -> Unit
    ): ListenerRegistration? {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure("يجب تسجيل الدخول لتحميل المجموعات.")
            return null
        }
        return firestore.collection("groups")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.localizedMessage ?: "تعذر تحميل المجموعات.")
                } else if (snapshot != null) {
                    onGroups(snapshot.documents.mapNotNull { document ->
                        val name = document.getString("name") ?: return@mapNotNull null
                        val members = (document.get("members") as? Map<*, *>)
                            ?.entries
                            ?.mapNotNull { (memberId, isJoined) ->
                                val memberUid = memberId as? String ?: return@mapNotNull null
                                if (isJoined == true) memberUid else null
                            }
                            ?.toSet()
                            .orEmpty()
                        GroupItem(
                            id = document.id.hashCode(),
                            name = name,
                            description = document.getString("description").orEmpty(),
                            membersCount = (document.getLong("membersCount") ?: 0L).toInt(),
                            isJoined = uid in members,
                            accentColor = MauvePrimary,
                            firebaseId = document.id,
                            memberUids = members
                        )
                    })
                }
            }
    }

    fun createGroup(name: String, description: String, onComplete: (String?) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete("يجب تسجيل الدخول لإنشاء مجموعة.")
            return
        }
        firestore.collection("groups").add(
            mapOf(
                "name" to name.trim(),
                "description" to description.trim(),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "members" to mapOf(uid to true),
                "membersCount" to 1L
            )
        ).addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر إنشاء المجموعة.")
            }
    }

    fun setJoined(groupId: String, joined: Boolean, onComplete: (String?) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onComplete("يجب تسجيل الدخول للانضمام إلى المجموعة.")
            return
        }
        val groupRef = firestore.collection("groups").document(groupId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(groupRef)
            val members = (snapshot.get("members") as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (memberId, isJoined) ->
                    val memberUid = memberId as? String ?: return@mapNotNull null
                    val value = isJoined as? Boolean ?: return@mapNotNull null
                    memberUid to value
                }
                ?.toMap()
                ?.toMutableMap()
                ?: mutableMapOf()
            val wasJoined = members[uid] == true
            if (wasJoined != joined) {
                members[uid] = joined
                val count = snapshot.getLong("membersCount") ?: 0L
                transaction.update(
                    groupRef,
                    mapOf(
                        "members" to members,
                        "membersCount" to (count + if (joined) 1L else -1L).coerceAtLeast(0)
                    )
                )
            }
            true
        }.addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر تحديث عضوية المجموعة.")
            }
    }

    fun listenMessages(
        groupId: String,
        onMessages: (List<ChatBubble>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure("يجب تسجيل الدخول لفتح محادثة المجموعة.")
            return
        }
        activeGroupId = groupId
        messageListener?.remove()
        messageListener = firestore.collection("groups").document(groupId)
            .collection("messages")
            .orderBy("sentAt")
            .limitToLast(300)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error.localizedMessage ?: "تعذر تحميل رسائل المجموعة.")
                } else if (snapshot != null && activeGroupId == groupId) {
                    onMessages(snapshot.documents.mapNotNull { document ->
                        val senderUid = document.getString("senderUid")
                            ?: return@mapNotNull null
                        ChatBubble(
                            senderName = document.getString("senderName") ?: "مستخدم",
                            text = document.getString("text").orEmpty(),
                            timeText = "الآن",
                            isMe = senderUid == uid,
                            messageId = document.id
                        )
                    })
                }
            }
    }

    fun sendText(groupId: String, text: String, onComplete: (String?) -> Unit) {
        val sender = auth.currentUser
        if (sender == null) {
            onComplete("يجب تسجيل الدخول لإرسال رسالة.")
            return
        }
        firestore.collection("groups").document(groupId)
            .collection("messages")
            .add(
                mapOf(
                    "senderUid" to sender.uid,
                    "senderName" to (sender.displayName ?: "مستخدم"),
                    "text" to text.trim(),
                    "sentAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onComplete(null) }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "تعذر إرسال الرسالة.")
            }
    }

    fun stopListening() {
        activeGroupId = null
        messageListener?.remove()
        messageListener = null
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
    val text: String,
    val id: String? = null,
    val authorUid: String? = null
)

private data class PostItem(
    val id: Int,
    val author: String,
    val timeAgo: String,
    val content: String,
    val sharedFrom: String? = null,
    val attachment: MediaAttachment = MediaAttachment(),
    val reactionsCount: Int,
    val myReaction: ReactionKind = ReactionKind.NONE,
    val comments: List<PostComment> = emptyList(),
    val sharesCount: Int = 0,
    val isSaved: Boolean = false,
    val firebaseId: String? = null,
    val authorUid: String? = null
)

private data class FriendItem(
    val id: Int,
    val name: String,
    val mutualFriends: Int,
    val city: String,
    val lastMessage: String,
    val isOnline: Boolean,
    val isFriend: Boolean = true,
    val isRequested: Boolean = false,
    val isBlocked: Boolean = false,
    val isMuted: Boolean = false,
    val hideStatus: Boolean = false,
    val firebaseUid: String? = null
)

private data class GroupItem(
    val id: Int,
    val name: String,
    val description: String,
    val membersCount: Int,
    val isJoined: Boolean,
    val accentColor: Color,
    val firebaseId: String? = null,
    val memberUids: Set<String> = emptySet()
)

private data class ChatBubble(
    val senderName: String,
    val text: String,
    val timeText: String,
    val isMe: Boolean,
    val attachment: MediaAttachment = MediaAttachment(),
    val messageId: String? = null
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

private fun loadImageBitmapFromUri(context: Context, uriString: String?): ImageBitmap? {
    if (uriString.isNullOrBlank()) return null
    return try {
        val uri = Uri.parse(uriString)
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val options = BitmapFactory.Options().apply {
                inSampleSize = 2
            }
            BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

private fun findAppIconResId(context: Context): Int {
    val resId = context.resources.getIdentifier("ic_nadeem_logo", "drawable", context.packageName)
    return if (resId != 0) resId else 0
}

private fun reactionLabel(reaction: ReactionKind): String {
    return when (reaction) {
        ReactionKind.LOVE -> "أحببته ❤️"
        ReactionKind.CARE -> "أهتم به 💜"
        ReactionKind.LIKE -> "أعجبني 👍"
        ReactionKind.NONE -> "أحببته"
    }
}

private fun reactionColor(reaction: ReactionKind): Color {
    return when (reaction) {
        ReactionKind.LOVE -> LoveColor
        ReactionKind.CARE -> MauvePrimary
        ReactionKind.LIKE -> MauveAccent
        ReactionKind.NONE -> TextMuted
    }
}

@Composable
private fun NadeemBrandBadge(
    sizeDp: Int = 38,
    fallbackText: String = "ن",
    fontSizeSp: Int = 18
) {
    val context = LocalContext.current
    val iconResId = remember { findAppIconResId(context) }

    if (iconResId != 0) {
        Image(
            painter = painterResource(id = iconResId),
            contentDescription = "أيقونة نديم",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .border(1.5.dp, MauveLight, CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(MauvePrimary, MauveDark))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fallbackText,
                color = Color.White,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        try {
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MaterialTheme(colorScheme = NadeemColorScheme) {
                        val context = LocalContext.current
                        val authStorage = remember { AuthStorage(context) }
                        val accountService = remember { FirebaseAccountService() }
                        var loggedInUser by remember {
                            mutableStateOf(
                                authStorage.getCurrentSession()
                                    ?.takeIf { accountService.isSignedInAs(it.second) }
                            )
                        }

                        if (loggedInUser == null) {
                            NadeemAuthScreen(
                                authStorage = authStorage,
                                accountService = accountService,
                                onAuthSuccess = { name, email ->
                                    loggedInUser = name to email
                                }
                            )
                        } else {
                            NadeemMainScreen(
                                authStorage = authStorage,
                                accountService = accountService,
                                currentUserName = loggedInUser!!.first,
                                currentUserEmail = loggedInUser!!.second,
                                onUserNameUpdated = { updatedName ->
                                    loggedInUser = updatedName to loggedInUser!!.second
                                },
                                onLogout = {
                                    accountService.signOut()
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
                        Surface(modifier = Modifier.fillMaxSize(), color = MauveSoftBg) {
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
                                    color = MauveDark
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
    darkSurface: Boolean = false,
    imageHeightDp: Int = 185
) {
    if (attachment.kind == MediaKind.NONE) return

    val context = LocalContext.current
    val isVideo = attachment.kind == MediaKind.VIDEO
    val bitmap by remember(attachment.uriString, attachment.kind) {
        mutableStateOf(
            if (attachment.kind == MediaKind.IMAGE) {
                loadImageBitmapFromUri(context, attachment.uriString)
            } else {
                null
            }
        )
    }

    val bgColor = if (darkSurface) Color.White.copy(alpha = 0.16f) else MauveLight.copy(alpha = 0.75f)
    val fgColor = if (darkSurface) Color.White else MauveDark

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onPreviewClick != null) Modifier.clickable(onClick = onPreviewClick) else Modifier)
    ) {
        if (attachment.kind == MediaKind.IMAGE && bitmap != null) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = attachment.label.ifBlank { "صورة" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeightDp.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                if (onRemove != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(30.dp)
                            .clickable(onClick = onRemove)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إزالة الصورة",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isVideo) MauveDark else MauvePrimary),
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
}

@Composable
private fun NadeemAuthScreen(
    authStorage: AuthStorage,
    accountService: FirebaseAccountService,
    onAuthSuccess: (userName: String, email: String) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MauveDark,
                        MauvePrimary,
                        MauveAccent.copy(alpha = 0.25f),
                        MauveSoftBg
                    )
                )
            )
            .imePadding()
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
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = CardSurface,
                shadowElevation = 10.dp
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    NadeemBrandBadge(sizeDp = 92, fallbackText = "نديم", fontSizeSp = 24)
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
                text = "مجتمعك الاجتماعي العصري للتواصل والمشاركة",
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
                            .background(MauveSoftBg)
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (!isRegisterMode) MauvePrimary else Color.Transparent)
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
                                .background(if (isRegisterMode) MauvePrimary else Color.Transparent)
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
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MauvePrimary)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MauvePrimary,
                                    unfocusedBorderColor = MauvePrimary.copy(alpha = 0.25f)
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
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = MauvePrimary)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MauvePrimary,
                            unfocusedBorderColor = MauvePrimary.copy(alpha = 0.25f)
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
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MauvePrimary)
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
                            focusedBorderColor = MauvePrimary,
                            unfocusedBorderColor = MauvePrimary.copy(alpha = 0.25f)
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
                            if (isSubmitting) return@Button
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
                            if (cleanPass.length < 6) {
                                errorMessage = "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                                return@Button
                            }

                            isSubmitting = true
                            errorMessage = null
                            if (isRegisterMode) {
                                accountService.register(cleanName, cleanEmail, cleanPass) { error ->
                                    isSubmitting = false
                                    if (error != null) {
                                        errorMessage = error
                                    } else {
                                        authStorage.saveAccount(
                                            SavedAccount(fullName = cleanName, email = cleanEmail)
                                        )
                                        authStorage.setCurrentSession(cleanName, cleanEmail)
                                        onAuthSuccess(cleanName, cleanEmail)
                                    }
                                }
                            } else {
                                accountService.signIn(cleanEmail, cleanPass) { account, error ->
                                    isSubmitting = false
                                    if (error != null || account == null) {
                                        errorMessage = error ?: "تعذر تسجيل الدخول."
                                    } else {
                                        authStorage.saveAccount(account)
                                        authStorage.setCurrentSession(account.fullName, cleanEmail)
                                        onAuthSuccess(account.fullName, cleanEmail)
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MauvePrimary,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = when {
                                isSubmitting -> "جارٍ الاتصال..."
                                isRegisterMode -> "إنشاء الحساب الآن"
                                else -> "دخول إلى nadeem"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NadeemMainScreen(
    authStorage: AuthStorage,
    accountService: FirebaseAccountService,
    currentUserName: String,
    currentUserEmail: String,
    onUserNameUpdated: (String) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showTopFriendSearchBar by remember { mutableStateOf(false) }
    var topFriendSearchQuery by remember { mutableStateOf("") }
    var showOnlySavedPosts by remember { mutableStateOf(false) }
    var newPostText by remember { mutableStateOf("") }
    var isPublishingPost by remember { mutableStateOf(false) }
    var draftPostAttachment by remember { mutableStateOf(MediaAttachment()) }
    var nextId by remember { mutableIntStateOf(400) }
    var activeCall by remember { mutableStateOf<ActiveCallState?>(null) }
    var activeCommentPostId by remember { mutableStateOf<Int?>(null) }
    var activeReactionPickerPostId by remember { mutableStateOf<Int?>(null) }
    var activeChatFriendId by remember { mutableStateOf<Int?>(null) }
    var activeGroupChat by remember { mutableStateOf<GroupItem?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var expandedImageAttachment by remember { mutableStateOf<MediaAttachment?>(null) }
    var infoBannerMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val chatService = remember { FirebaseChatService() }
    val feedService = remember { FirebaseFeedService() }
    val groupService = remember { FirebaseGroupService() }

    val savedAccount = remember(currentUserEmail, currentUserName) {
        authStorage.findAccount(currentUserEmail)
    }
    var bioText by remember(currentUserEmail) {
        mutableStateOf(savedAccount?.bio ?: "أهلاً بكم في حسابي على نديم ✨")
    }
    var cityText by remember(currentUserEmail) {
        mutableStateOf(savedAccount?.city ?: "دمشق")
    }
    var avatarUriString by remember(currentUserEmail) {
        mutableStateOf(savedAccount?.avatarUri)
    }
    var coverUriString by remember(currentUserEmail) {
        mutableStateOf(savedAccount?.coverUri)
    }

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

    val avatarImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val uriStr = uri.toString()
            avatarUriString = uriStr
            authStorage.updateProfile(
                email = currentUserEmail,
                name = currentUserName,
                bio = bioText,
                city = cityText,
                avatarUri = uriStr,
                coverUri = coverUriString
            )
            accountService.updateProfile(currentUserName, cityText, bioText) { error ->
                if (error != null) infoBannerMessage = "تعذرت مزامنة الملف: $error"
            }
        }
    }

    val coverImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val uriStr = uri.toString()
            coverUriString = uriStr
            authStorage.updateProfile(
                email = currentUserEmail,
                name = currentUserName,
                bio = bioText,
                city = cityText,
                avatarUri = avatarUriString,
                coverUri = uriStr
            )
            accountService.updateProfile(currentUserName, cityText, bioText) { error ->
                if (error != null) infoBannerMessage = "تعذرت مزامنة الملف: $error"
            }
        }
    }

    var appSettings by remember { mutableStateOf(UserAppSettings()) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    DisposableEffect(currentUserEmail) {
        val settingsListener = accountService.listenSettings(
            onSettings = { settings -> appSettings = settings },
            onFailure = { error -> infoBannerMessage = error }
        )
        onDispose { settingsListener?.remove() }
    }

    fun saveSettings(settings: UserAppSettings) {
        accountService.saveSettings(settings) { error ->
            if (error != null) infoBannerMessage = error
        }
    }

    fun updateSettings(transform: UserAppSettings.() -> UserAppSettings): UserAppSettings {
        val updated = appSettings.transform()
        appSettings = updated
        saveSettings(updated)
        return updated
    }

    val avatarBitmap by remember(avatarUriString) {
        mutableStateOf(loadImageBitmapFromUri(context, avatarUriString))
    }

    val stories = remember {
        mutableStateListOf(
            StoryItem(1, "قصتك", "+", listOf(MauvePrimary, MauveAccent), isAddStory = true)
        )
    }

    val posts = remember {
        mutableStateListOf<PostItem>()
    }

    // إزالة الأشخاص الوهميين: القائمة تبدأ فارغة وتُعرض الحقيقيون فقط
    val people = remember {
        mutableStateListOf<FriendItem>()
    }

    val chatHistories = remember {
        mutableStateMapOf<Int, List<ChatBubble>>()
    }

    val groups = remember {
        mutableStateListOf<GroupItem>()
    }

    val notifications = remember {
        mutableStateListOf<AppNotification>()
    }

    var savedPostIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    DisposableEffect(groupService) {
        val groupsListener = groupService.listenGroups(
            onGroups = { remoteGroups ->
                groups.clear()
                groups.addAll(remoteGroups)
            },
            onFailure = { error -> infoBannerMessage = error }
        )
        onDispose {
            groupsListener?.remove()
            groupService.stopListening()
        }
    }

    DisposableEffect(feedService) {
        val postsListener = feedService.listenPosts(
            onPosts = { remotePosts ->
                posts.clear()
                posts.addAll(
                    remotePosts.map { post ->
                        post.copy(isSaved = post.firebaseId?.let { it in savedPostIds } == true)
                    }
                )
            },
            onFailure = { error -> infoBannerMessage = error }
        )
        val savedPostsListener = feedService.listenSavedPosts(
            onSavedIds = { ids ->
                savedPostIds = ids
                posts.indices.forEach { index ->
                    val postId = posts[index].firebaseId
                    val shouldBeSaved = postId != null && postId in ids
                    if (posts[index].isSaved != shouldBeSaved) {
                        posts[index] = posts[index].copy(isSaved = shouldBeSaved)
                    }
                }
            },
            onFailure = { error -> infoBannerMessage = error }
        )
        onDispose {
            postsListener?.remove()
            savedPostsListener?.remove()
        }
    }

    val unreadNotificationsCount = notifications.count { !it.isRead }
    val visiblePosts = posts.filter { item -> !showOnlySavedPosts || item.isSaved }

    val activeFriend = activeChatFriendId?.let { id -> people.firstOrNull { it.id == id } }

    if (activeFriend != null) {
        val friendIdx = people.indexOfFirst { it.id == activeFriend.id }
        val currentBubbles = chatHistories[activeFriend.id] ?: emptyList()

        NadeemFullChatScreen(
            friend = activeFriend,
            chatService = chatService,
            bubbles = currentBubbles,
            onBubblesChange = { updatedBubbles ->
                chatHistories[activeFriend.id] = updatedBubbles
            },
            onBack = { activeChatFriendId = null },
            onLastMessageChange = { newLast ->
                if (friendIdx != -1) {
                    people[friendIdx] = people[friendIdx].copy(lastMessage = newLast)
                }
            },
            onUpdateFriendSettings = { updated ->
                if (friendIdx != -1) {
                    people[friendIdx] = updated
                }
            },
            onPreviewAttachment = { att ->
                if (att.kind == MediaKind.IMAGE) {
                    expandedImageAttachment = att
                } else {
                    infoBannerMessage = "فيديو في المحادثة: ${att.label}"
                }
            },
            onStartVoiceCall = {
                activeChatFriendId = null
                activeCall = ActiveCallState(activeFriend.name, isVideoCall = false)
            },
            onStartVideoCall = {
                activeChatFriendId = null
                activeCall = ActiveCallState(activeFriend.name, isVideoCall = true)
            }
        )
        return
    }

    Scaffold(
        topBar = {
            Surface(
                color = CardSurface,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NadeemBrandBadge(sizeDp = 36, fallbackText = "ن", fontSizeSp = 18)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "nadeem",
                                    color = MauvePrimary,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        },
                        actions = {
                            Surface(
                                shape = CircleShape,
                                color = if (showTopFriendSearchBar) MauveLight else MauveSoftBg,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(38.dp)
                                    .clickable {
                                        showTopFriendSearchBar = !showTopFriendSearchBar
                                        if (showTopFriendSearchBar) {
                                            selectedTab = 1
                                        } else {
                                            topFriendSearchQuery = ""
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (showTopFriendSearchBar) Icons.Filled.Close else Icons.Outlined.Search,
                                        contentDescription = "بحث عن أصدقاء",
                                        tint = MauveDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MauveSoftBg,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(38.dp)
                                    .clickable {
                                        val firstFriend = people.firstOrNull { it.isFriend }
                                        if (firstFriend != null) {
                                            activeChatFriendId = firstFriend.id
                                        } else {
                                            selectedTab = 1
                                            infoBannerMessage = "لا يوجد أصدقاء مضافون بعد لفتح محادثة."
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "المحادثة",
                                        tint = MauveDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MauveLight,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(38.dp)
                                    .clickable { selectedTab = 4 }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (avatarBitmap != null) {
                                        Image(
                                            bitmap = avatarBitmap!!,
                                            contentDescription = currentUserName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Text(
                                            text = currentUserName.take(1).ifEmpty { "ن" },
                                            color = MauveDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
                    )

                    AnimatedVisibility(visible = showTopFriendSearchBar) {
                        OutlinedTextField(
                            value = topFriendSearchQuery,
                            onValueChange = {
                                topFriendSearchQuery = it
                                if (selectedTab != 1) selectedTab = 1
                            },
                            placeholder = { Text("ابحث عن أصدقاء بالاسم أو المدينة...", fontSize = 13.sp, color = TextMuted) },
                            leadingIcon = {
                                Icon(Icons.Outlined.PersonSearch, contentDescription = null, tint = MauvePrimary)
                            },
                            trailingIcon = {
                                if (topFriendSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { topFriendSearchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "مسح البحث", tint = TextMuted)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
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
                        selectedIconColor = MauvePrimary,
                        selectedTextColor = MauveDark,
                        indicatorColor = MauveLight,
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
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge(containerColor = MauvePrimary) {
                                            Text("$unreadNotificationsCount", color = Color.White, fontSize = 10.sp)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selectedTab == 3) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                    contentDescription = "الإشعارات"
                                )
                            }
                        },
                        label = { Text("الإشعارات", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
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
        containerColor = MauveSoftBg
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آخر المنشورات",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextDark
                            )
                            FilterChip(
                                selected = showOnlySavedPosts,
                                onClick = { showOnlySavedPosts = !showOnlySavedPosts },
                                label = { Text("المحفوظة", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MauvePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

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
                                                            gradientColors = listOf(MauvePrimary, MauveDark),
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
                                                        Brush.linearGradient(listOf(MauveLight, MauveLight))
                                                    } else {
                                                        Brush.linearGradient(story.gradientColors)
                                                    }
                                                )
                                                .border(
                                                    width = 2.5.dp,
                                                    color = if (story.isAddStory) MauvePrimary else MauveAccent,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = story.initial,
                                                color = if (story.isAddStory) MauvePrimary else Color.White,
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
                                                Brush.linearGradient(listOf(MauvePrimary, MauveDark))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap!!,
                                                contentDescription = currentUserName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Text(
                                                text = currentUserName.take(1).ifEmpty { "ن" },
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                        }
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
                                            focusedBorderColor = MauvePrimary,
                                            unfocusedBorderColor = MauveSoftBg,
                                            focusedContainerColor = MauveSoftBg.copy(alpha = 0.6f),
                                            unfocusedContainerColor = MauveSoftBg.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (draftPostAttachment.kind != MediaKind.NONE) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    MediaPreviewCard(
                                        attachment = draftPostAttachment,
                                        onRemove = { draftPostAttachment = MediaAttachment() },
                                        imageHeightDp = 190
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = MauveSoftBg)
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
                                                tint = MauvePrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("صورة", color = MauveDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                                tint = MauveDark,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("فيديو", color = MauveDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val text = newPostText.trim()
                                            if (draftPostAttachment.kind != MediaKind.NONE) {
                                                infoBannerMessage = "نشر الصور والفيديوهات يحتاج تفعيل Firebase Storage أولاً."
                                            } else if (text.isNotEmpty() && !isPublishingPost) {
                                                isPublishingPost = true
                                                feedService.publishPost(currentUserName, text) { error ->
                                                    isPublishingPost = false
                                                    if (error != null) {
                                                        infoBannerMessage = error
                                                    } else {
                                                        newPostText = ""
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isPublishingPost,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary)
                                    ) {
                                        Text(
                                            if (isPublishingPost) "جارٍ النشر..." else "نشر",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (visiblePosts.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = CardSurface,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "لا توجد منشورات معروضة حالياً. ابدأ بنشر أول منشور لك على نديم.",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }

                    items(visiblePosts, key = { it.id }) { post ->
                        val index = posts.indexOfFirst { it.id == post.id }
                        val activeColor = reactionColor(post.myReaction)
                        val activeLabel = reactionLabel(post.myReaction)

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CardSurface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(MauveLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = post.author.take(1),
                                            color = MauveDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.author,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = TextDark
                                        )
                                        Text(
                                            text = if (post.sharedFrom != null) "${post.timeAgo} • مشاركة من ${post.sharedFrom}" else post.timeAgo,
                                            fontSize = 12.sp,
                                            color = TextMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val postId = post.firebaseId
                                            if (postId == null) {
                                                infoBannerMessage = "لا يمكن حفظ هذا المنشور حالياً."
                                            } else {
                                                val save = !post.isSaved
                                                feedService.setSaved(postId, save) { error ->
                                                    if (error != null) {
                                                        infoBannerMessage = error
                                                    } else {
                                                        val currentIndex = posts.indexOfFirst {
                                                            it.firebaseId == postId
                                                        }
                                                        if (currentIndex != -1) {
                                                            posts[currentIndex] =
                                                                posts[currentIndex].copy(isSaved = save)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (post.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "حفظ المنشور",
                                            tint = if (post.isSaved) MauvePrimary else TextMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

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
                                        imageHeightDp = 220,
                                        onPreviewClick = {
                                            if (post.attachment.kind == MediaKind.IMAGE) {
                                                expandedImageAttachment = post.attachment
                                            } else {
                                                infoBannerMessage = "معاينة الفيديو: ${post.attachment.label}"
                                            }
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${post.reactionsCount} تفاعل",
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = "${post.comments.size} تعليق • ${post.sharesCount} مشاركة",
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                }

                                AnimatedVisibility(visible = activeReactionPickerPostId == post.id) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MauveLight,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            listOf(
                                                ReactionKind.LOVE to "أحببته ❤️",
                                                ReactionKind.CARE to "أهتم به 💜",
                                                ReactionKind.LIKE to "أعجبني 👍"
                                            ).forEach { (kind, label) ->
                                                TextButton(
                                                    onClick = {
                                                        val postId = post.firebaseId
                                                        if (postId == null) {
                                                            infoBannerMessage = "لا يمكن التفاعل مع هذا المنشور حالياً."
                                                        } else {
                                                            feedService.setReaction(postId, kind) { error ->
                                                                if (error != null) infoBannerMessage = error
                                                            }
                                                        }
                                                        activeReactionPickerPostId = null
                                                    }
                                                ) {
                                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MauveDark)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = MauveSoftBg)
                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = {
                                                    val postId = post.firebaseId
                                                    if (postId == null) {
                                                        infoBannerMessage = "لا يمكن التفاعل مع هذا المنشور حالياً."
                                                    } else {
                                                        val targetReaction = if (post.myReaction == ReactionKind.NONE) {
                                                            ReactionKind.LOVE
                                                        } else {
                                                            ReactionKind.NONE
                                                        }
                                                        feedService.setReaction(postId, targetReaction) { error ->
                                                            if (error != null) infoBannerMessage = error
                                                        }
                                                    }
                                                },
                                                onLongClick = {
                                                    activeReactionPickerPostId =
                                                        if (activeReactionPickerPostId == post.id) null else post.id
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (post.myReaction == ReactionKind.LOVE) Icons.Filled.Favorite
                                                else if (post.myReaction != ReactionKind.NONE) Icons.Filled.ThumbUp
                                                else Icons.Outlined.FavoriteBorder,
                                                contentDescription = null,
                                                tint = activeColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = activeLabel,
                                                color = activeColor,
                                                fontSize = 13.sp,
                                                fontWeight = if (post.myReaction != ReactionKind.NONE) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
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
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "تعليق",
                                            color = TextMuted,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            feedService.sharePost(post, currentUserName) { error ->
                                                infoBannerMessage = error
                                                    ?: "تمت مشاركة منشور ${post.author} على صفحتك."
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "مشاركة",
                                            color = TextMuted,
                                            fontSize = 13.sp,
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
                    accountService = accountService,
                    searchQuery = topFriendSearchQuery,
                    onSearchQueryChange = { topFriendSearchQuery = it },
                    innerPadding = innerPadding,
                    onOpenChat = { friend -> activeChatFriendId = friend.id },
                    onStartCall = { friend, isVideo ->
                        activeCall = ActiveCallState(friend.name, isVideo)
                    }
                )
            }

            2 -> {
                FacebookStyleGroupsTab(
                    groups = groups,
                    groupService = groupService,
                    innerPadding = innerPadding,
                    onCreateGroupClick = { showCreateGroupDialog = true },
                    onOpenGroupChat = { group -> activeGroupChat = group },
                    onError = { message -> infoBannerMessage = message }
                )
            }

            3 -> {
                FacebookStyleNotificationsTab(
                    notifications = notifications,
                    innerPadding = innerPadding,
                    onMarkAllRead = {
                        for (i in notifications.indices) {
                            notifications[i] = notifications[i].copy(isRead = true)
                        }
                    },
                    onNotificationClick = { item ->
                        val idx = notifications.indexOfFirst { it.id == item.id }
                        if (idx != -1) {
                            notifications[idx] = notifications[idx].copy(isRead = true)
                        }
                        when (item.kind) {
                            NotificationKind.MESSAGE -> activeChatFriendId = people.firstOrNull { it.isFriend }?.id
                            NotificationKind.GROUP -> activeGroupChat = groups.firstOrNull()
                            NotificationKind.FRIEND -> selectedTab = 1
                            else -> selectedTab = 0
                        }
                    }
                )
            }

            else -> {
                FacebookStyleFullProfileTab(
                    userName = currentUserName,
                    userEmail = currentUserEmail,
                    bio = bioText,
                    city = cityText,
                    avatarUri = avatarUriString,
                    coverUri = coverUriString,
                    friendsCount = people.count { it.isFriend },
                    groupsCount = groups.count { it.isJoined },
                    postsCount = posts.count { it.author == currentUserName },
                    innerPadding = innerPadding,
                    onPickAvatarClick = {
                        avatarImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickCoverClick = {
                        coverImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPreviewImageUri = { uriStr, title ->
                        if (!uriStr.isNullOrBlank()) {
                            expandedImageAttachment = MediaAttachment(
                                kind = MediaKind.IMAGE,
                                uriString = uriStr,
                                label = title
                            )
                        }
                    },
                    onEditProfileClick = { showEditProfileDialog = true },
                    onOpenSettingsClick = { showSettingsSheet = true },
                    onLogout = onLogout
                )
            }
        }

        if (showSettingsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                containerColor = MauveSoftBg,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "الإعدادات",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                        IconButton(onClick = { showSettingsSheet = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextDark)
                        }
                    }

                    SettingsSectionCard(title = "الخصوصية والأمان") {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Visibility,
                            title = "إظهار حالة الاتصال",
                            subtitle = "السماح للأصدقاء برؤية متى تكون متصلاً",
                            checked = appSettings.showOnlineStatus,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(showOnlineStatus = enabled) }
                            }
                        )
                        HorizontalDivider(color = MauveSoftBg, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Chat,
                            title = "استقبال الرسائل الخاصة",
                            subtitle = "السماح للأعضاء بإرسال رسائل خاصة لك",
                            checked = appSettings.privateMessagesAllowed,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(privateMessagesAllowed = enabled) }
                            }
                        )
                        HorizontalDivider(color = MauveSoftBg, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.PersonAdd,
                            title = "طلبات الصداقة",
                            subtitle = "السماح للآخرين بإرسال طلبات إضافة صديق",
                            checked = appSettings.friendRequestsAllowed,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(friendRequestsAllowed = enabled) }
                            }
                        )
                    }

                    SettingsSectionCard(title = "الإشعارات والأصوات") {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "الإشعارات الفورية",
                            subtitle = "تنبيهات المنشورات والتعليقات والرسائل",
                            checked = appSettings.pushNotifications,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(pushNotifications = enabled) }
                            }
                        )
                        HorizontalDivider(color = MauveSoftBg, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.VolumeUp,
                            title = "أصوات الإشعارات",
                            subtitle = "تشغيل نغمة عند وصول رسالة أو مكالمة",
                            checked = appSettings.soundNotifications,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(soundNotifications = enabled) }
                            }
                        )
                    }

                    SettingsSectionCard(title = "المكالمات والوسائط واللغة") {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.HighQuality,
                            title = "جودة عالية لمكالمات الفيديو",
                            subtitle = "تحسين جودة الصوت والصورة أثناء الاتصال",
                            checked = appSettings.hdVideoCalls,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(hdVideoCalls = enabled) }
                            }
                        )
                        HorizontalDivider(color = MauveSoftBg, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.SaveAlt,
                            title = "حفظ الوسائط تلقائياً",
                            subtitle = "حفظ الصور والملفات المشتركة على الجهاز",
                            checked = appSettings.autoSaveMedia,
                            onCheckedChange = { enabled ->
                                updateSettings { copy(autoSaveMedia = enabled) }
                            }
                        )
                        HorizontalDivider(color = MauveSoftBg, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsActionRow(
                            icon = Icons.Outlined.Language,
                            title = "لغة التطبيق",
                            valueText = appSettings.selectedLanguage,
                            onClick = {
                                val updated = updateSettings {
                                    copy(selectedLanguage = if (selectedLanguage == "العربية") "English" else "العربية")
                                }
                                infoBannerMessage = "تم اختيار اللغة: ${updated.selectedLanguage}"
                            }
                        )
                    }

                    SettingsSectionCard(title = "الدعم والحساب") {
                        SettingsActionRow(
                            icon = Icons.Outlined.HelpOutline,
                            title = "مركز المساعدة والدعم",
                            valueText = "عرض",
                            onClick = {
                                infoBannerMessage = "مرحباً بك في مركز مساعدة نديم. يمكنك إدارة حسابك وأصدقائك ومجموعاتك بسهولة."
                            }
                        )
                        HorizontalDivider(color = MauveSoftBg, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsActionRow(
                            icon = Icons.Outlined.Info,
                            title = "حول تطبيق نديم",
                            valueText = "v1.0",
                            onClick = {
                                infoBannerMessage = "نديم (nadeem) — منصة تواصل اجتماعي عصرية."
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                showSettingsSheet = false
                                onLogout()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MauveDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تسجيل الخروج", color = MauveDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        expandedImageAttachment?.let { imgAtt ->
            val fullBitmap = remember(imgAtt.uriString) {
                loadImageBitmapFromUri(context, imgAtt.uriString)
            }
            AlertDialog(
                onDismissRequest = { expandedImageAttachment = null },
                shape = RoundedCornerShape(22.dp),
                containerColor = CardSurface,
                title = {
                    Text(
                        text = imgAtt.label.ifBlank { "عرض الصورة" },
                        color = MauveDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                text = {
                    if (fullBitmap != null) {
                        Image(
                            bitmap = fullBitmap,
                            contentDescription = imgAtt.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 380.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Text("تعذر فتح الصورة للمعاينة.", color = TextMuted)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { expandedImageAttachment = null },
                        colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary)
                    ) {
                        Text("إغلاق", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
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
                        color = MauveDark,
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
                                groupService.createGroup(
                                    name = cleanName,
                                    description = groupDesc.trim().ifEmpty { "مجموعة جديدة على نديم" }
                                ) { error ->
                                    if (error != null) {
                                        infoBannerMessage = error
                                    } else {
                                        showCreateGroupDialog = false
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary)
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
            NadeemFullGroupChatScreen(
                group = group,
                groupService = groupService,
                onBack = { activeGroupChat = null },
                onPreviewAttachment = { att ->
                    if (att.kind == MediaKind.IMAGE) {
                        expandedImageAttachment = att
                    } else {
                        infoBannerMessage = "فيديو في المجموعة: ${att.label}"
                    }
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
                        color = MauveDark,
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
                                city = finalCity,
                                avatarUri = avatarUriString,
                                coverUri = coverUriString
                            )
                            accountService.updateProfile(finalName, finalCity, finalBio) { error ->
                                if (error != null) infoBannerMessage = "تعذرت مزامنة الملف: $error"
                            }
                            bioText = finalBio
                            cityText = finalCity
                            onUserNameUpdated(finalName)
                            showEditProfileDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary)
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
                    Text("نديم", color = MauveDark, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(msg, color = TextDark, fontSize = 14.sp)
                },
                confirmButton = {
                    Button(
                        onClick = { infoBannerMessage = null },
                        colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary)
                    ) {
                        Text("حسناً", color = Color.White, fontWeight = FontWeight.Bold)
                    }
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
                            color = MauveDark,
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
                                        color = MauveSoftBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = comment.author,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MauveDark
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
                                    val postFirebaseId = targetPost.firebaseId
                                    if (postFirebaseId == null) {
                                        infoBannerMessage = "لا يمكن التعليق على هذا المنشور حالياً."
                                    } else {
                                        feedService.addComment(
                                            postId = postFirebaseId,
                                            authorName = currentUserName,
                                            text = clean
                                        ) { error ->
                                            if (error != null) {
                                                infoBannerMessage = error
                                            } else {
                                                commentInput = ""
                                            }
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary)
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
private fun NadeemFullGroupChatScreen(
    group: GroupItem,
    groupService: FirebaseGroupService,
    onBack: () -> Unit,
    onPreviewAttachment: (MediaAttachment) -> Unit
) {
    var msgText by remember(group.id) { mutableStateOf("") }
    var draftAttachment by remember(group.id) { mutableStateOf(MediaAttachment()) }
    var bubbles by remember(group.id) {
        mutableStateOf(emptyList<ChatBubble>())
    }
    var groupError by remember(group.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(group.firebaseId) {
        val groupId = group.firebaseId
        if (groupId == null) {
            groupError = "تعذر فتح المجموعة: لم يتم العثور عليها في Firestore."
        } else {
            groupService.listenMessages(
                groupId = groupId,
                onMessages = { bubbles = it },
                onFailure = { groupError = it }
            )
        }
    }

    DisposableEffect(group.firebaseId) {
        onDispose { groupService.stopListening() }
    }

    val listState = rememberLazyListState()
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)

    LaunchedEffect(bubbles.size, imeBottom) {
        if (bubbles.isNotEmpty()) {
            listState.animateScrollToItem(bubbles.size - 1)
        }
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

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = CardSurface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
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

            HorizontalDivider(color = MauveSoftBg)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MauveSoftBg)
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
                                color = MauveDark,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (bubble.isMe) MauvePrimary else CardSurface,
                            shadowElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (bubble.attachment.kind != MediaKind.NONE) {
                                    MediaPreviewCard(
                                        attachment = bubble.attachment,
                                        onPreviewClick = { onPreviewAttachment(bubble.attachment) },
                                        darkSurface = bubble.isMe,
                                        imageHeightDp = 150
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
                    .background(MauveLight.copy(alpha = 0.7f))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (draftAttachment.kind != MediaKind.NONE) {
                    MediaPreviewCard(
                        attachment = draftAttachment,
                        onRemove = { draftAttachment = MediaAttachment() },
                        imageHeightDp = 120
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MauvePrimary,
                        modifier = Modifier
                            .size(44.dp)
                            .clickable {
                                val clean = msgText.trim()
                                if (clean.isNotEmpty() || draftAttachment.kind != MediaKind.NONE) {
                                    val groupId = group.firebaseId
                                    if (draftAttachment.kind != MediaKind.NONE) {
                                        groupError = "إرسال الصور والفيديوهات يحتاج تفعيل Firebase Storage أولاً."
                                    } else if (groupId == null) {
                                        groupError = "تعذر إرسال الرسالة: المجموعة غير متاحة."
                                    } else {
                                        groupService.sendText(groupId, clean) { error ->
                                            if (error != null) {
                                                groupError = error
                                            } else {
                                                msgText = ""
                                            }
                                        }
                                    }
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
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = msgText,
                        onValueChange = { msgText = it },
                        placeholder = { Text("اكتب رسالتك...", fontSize = 14.sp, color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MauvePrimary,
                            unfocusedBorderColor = MauvePrimary,
                            focusedContainerColor = CardSurface,
                            unfocusedContainerColor = CardSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            groupVideoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.Videocam, contentDescription = "إرسال فيديو", tint = MauveDark)
                    }
                    IconButton(
                        onClick = {
                            groupImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "إرسال صورة", tint = MauvePrimary)
                    }
                }
            }

            groupError?.let { message ->
                AlertDialog(
                    onDismissRequest = { groupError = null },
                    title = { Text("تنبيه المجموعة", color = MauveDark, fontWeight = FontWeight.Bold) },
                    text = { Text(message, color = TextDark) },
                    confirmButton = {
                        TextButton(onClick = { groupError = null }) {
                            Text("حسناً", color = MauvePrimary)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NadeemFullChatScreen(
    friend: FriendItem,
    chatService: FirebaseChatService,
    bubbles: List<ChatBubble>,
    onBubblesChange: (List<ChatBubble>) -> Unit,
    onBack: () -> Unit,
    onLastMessageChange: (String) -> Unit,
    onUpdateFriendSettings: (FriendItem) -> Unit,
    onPreviewAttachment: (MediaAttachment) -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit
) {
    var replyText by remember(friend.id) { mutableStateOf("") }
    var draftAttachment by remember(friend.id) { mutableStateOf(MediaAttachment()) }
    var showFriendInfoDialog by remember(friend.id) { mutableStateOf(false) }
    var showChatSearchBar by remember(friend.id) { mutableStateOf(false) }
    var chatSearchQuery by remember(friend.id) { mutableStateOf("") }
    var chatError by remember(friend.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(friend.firebaseUid) {
        val firebaseUid = friend.firebaseUid
        if (firebaseUid == null) {
            chatError = "تعذر فتح المحادثة: لم يتم العثور على حساب Firebase لهذا المستخدم."
        } else {
            chatService.listen(
                otherUserUid = firebaseUid,
                onMessages = onBubblesChange,
                onFailure = { chatError = it }
            )
        }
    }

    DisposableEffect(friend.firebaseUid) {
        onDispose { chatService.stopListening() }
    }

    val visibleBubbles = bubbles.filter { b ->
        val q = chatSearchQuery.trim()
        q.isEmpty() || b.text.contains(q, ignoreCase = true)
    }

    val listState = rememberLazyListState()
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)

    LaunchedEffect(visibleBubbles.size, imeBottom) {
        if (visibleBubbles.isNotEmpty()) {
            listState.animateScrollToItem(visibleBubbles.size - 1)
        }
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

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = MauveSoftBg
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = CardSurface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onStartVideoCall,
                            enabled = !friend.isBlocked
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = "مكالمة فيديو",
                                tint = if (friend.isBlocked) TextMuted else MauveDark
                            )
                        }
                        IconButton(
                            onClick = onStartVoiceCall,
                            enabled = !friend.isBlocked
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "مكالمة صوتية",
                                tint = if (friend.isBlocked) TextMuted else MauvePrimary
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showFriendInfoDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = friend.name,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextDark,
                                fontSize = 16.sp
                            )
                            Text(
                                text = when {
                                    friend.isBlocked -> "محظور"
                                    friend.hideStatus -> "الخصوصية مفعّلة • اضغط للخيارات"
                                    friend.isOnline -> "نشط الآن • نديم"
                                    else -> "غير متصل"
                                },
                                fontSize = 12.sp,
                                color = if (friend.isBlocked) LoveColor else if (friend.isOnline && !friend.hideStatus) MauvePrimary else TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier.clickable { showFriendInfoDialog = true }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MauvePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = friend.name.take(1),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                            if (friend.isOnline && !friend.hideStatus) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2ECC71))
                                        .border(2.dp, CardSurface, CircleShape)
                                )
                            }
                        }
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "رجوع",
                                tint = TextDark
                            )
                        }
                    }

                    AnimatedVisibility(visible = showChatSearchBar) {
                        OutlinedTextField(
                            value = chatSearchQuery,
                            onValueChange = { chatSearchQuery = it },
                            placeholder = { Text("ابحث داخل الرسائل...", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleBubbles) { bubble ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (bubble.isMe) Alignment.Start else Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (bubble.isMe) MauvePrimary else CardSurface,
                            shadowElevation = 1.dp,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (bubble.attachment.kind != MediaKind.NONE) {
                                    MediaPreviewCard(
                                        attachment = bubble.attachment,
                                        onPreviewClick = { onPreviewAttachment(bubble.attachment) },
                                        darkSurface = bubble.isMe,
                                        imageHeightDp = 150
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

            Surface(
                color = MauveLight.copy(alpha = 0.72f),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (friend.isBlocked) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "لقد قمت بحظر ${friend.name}.",
                                color = LoveColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    onUpdateFriendSettings(friend.copy(isBlocked = false))
                                }
                            ) {
                                Text("إلغاء الحظر", color = MauvePrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        if (draftAttachment.kind != MediaKind.NONE) {
                            MediaPreviewCard(
                                attachment = draftAttachment,
                                onRemove = { draftAttachment = MediaAttachment() },
                                imageHeightDp = 120
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MauvePrimary,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable {
                                        val clean = replyText.trim()
                                        if (clean.isNotEmpty() || draftAttachment.kind != MediaKind.NONE) {
                                            val otherUid = friend.firebaseUid
                                            if (draftAttachment.kind != MediaKind.NONE) {
                                                chatError = "رفع الصور والفيديوهات يحتاج تفعيل Firebase Storage أولاً."
                                            } else if (otherUid == null) {
                                                chatError = "تعذر إرسال الرسالة: حساب المستلم غير متاح."
                                            } else {
                                                chatService.sendText(otherUid, clean) { error ->
                                                    if (error != null) {
                                                        chatError = error
                                                    } else {
                                                        onLastMessageChange(clean)
                                                        replyText = ""
                                                    }
                                                }
                                            }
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
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text("اكتب رسالتك...", fontSize = 14.sp, color = TextMuted) },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MauvePrimary,
                                    unfocusedBorderColor = MauvePrimary,
                                    focusedContainerColor = CardSurface,
                                    unfocusedContainerColor = CardSurface
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    chatVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                            ) {
                                Icon(Icons.Outlined.Videocam, contentDescription = "إرسال فيديو", tint = MauveDark)
                            }
                            IconButton(
                                onClick = {
                                    chatImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = "إرسال صورة", tint = MauvePrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFriendInfoDialog) {
        AlertDialog(
            onDismissRequest = { showFriendInfoDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = CardSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MauveLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = friend.name.take(1),
                            color = MauveDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(friend.name, fontWeight = FontWeight.ExtraBold, color = TextDark, fontSize = 17.sp)
                        Text("المدينة: ${friend.city} • ${friend.mutualFriends} أصدقاء مشتركين", fontSize = 12.sp, color = TextMuted)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "إعدادات المحادثة والخصوصية",
                        fontWeight = FontWeight.Bold,
                        color = MauveDark,
                        fontSize = 14.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("كتم إشعارات المحادثة", fontSize = 13.sp, color = TextDark)
                        Switch(
                            checked = friend.isMuted,
                            onCheckedChange = { checked ->
                                onUpdateFriendSettings(friend.copy(isMuted = checked))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = MauvePrimary)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("خصوصية إخفاء حالة النشاط", fontSize = 13.sp, color = TextDark)
                        Switch(
                            checked = friend.hideStatus,
                            onCheckedChange = { checked ->
                                onUpdateFriendSettings(friend.copy(hideStatus = checked))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = MauvePrimary)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("حظر هذا المستخدم", fontSize = 13.sp, color = LoveColor, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = friend.isBlocked,
                            onCheckedChange = { checked ->
                                onUpdateFriendSettings(friend.copy(isBlocked = checked))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = LoveColor)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showChatSearchBar = true
                                showFriendInfoDialog = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("بحث بالرسائل", fontSize = 12.sp, color = MauveDark, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val otherUid = friend.firebaseUid
                                if (otherUid == null) {
                                    chatError = "تعذر مسح المحادثة: حساب المستخدم غير متاح."
                                } else {
                                    chatService.clearMessages(otherUid) { error ->
                                        chatError = error
                                        if (error == null) showFriendInfoDialog = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("مسح الدردشة", fontSize = 12.sp, color = LoveColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFriendInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("تم", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    chatError?.let { message ->
        AlertDialog(
            onDismissRequest = { chatError = null },
            title = { Text("تنبيه المحادثة", color = MauveDark, fontWeight = FontWeight.Bold) },
            text = { Text(message, color = TextDark) },
            confirmButton = {
                TextButton(onClick = { chatError = null }) {
                    Text("حسناً", color = MauvePrimary)
                }
            }
        )
    }
}

@Composable
private fun FacebookStyleFriendsTab(
    people: MutableList<FriendItem>,
    accountService: FirebaseAccountService,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    innerPadding: PaddingValues,
    onOpenChat: (FriendItem) -> Unit,
    onStartCall: (FriendItem, Boolean) -> Unit
) {
    var filterMode by remember { mutableIntStateOf(0) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var searchRequestId by remember { mutableIntStateOf(0) }

    val q = searchQuery.trim()
    LaunchedEffect(q) {
        val requestId = ++searchRequestId
        people.clear()
        searchError = null
        if (q.isBlank()) {
            isSearching = false
        } else {
            isSearching = true
            delay(300)
            accountService.searchUsers(
                queryText = q,
                onComplete = { results ->
                    if (requestId == searchRequestId) {
                        people.clear()
                        people.addAll(results)
                        isSearching = false
                    }
                },
                onFailure = { error ->
                    if (requestId == searchRequestId) {
                        searchError = error.localizedMessage ?: "تعذر البحث عن الحسابات."
                        isSearching = false
                    }
                }
            )
        }
    }

    val filteredPeople = people.filter { item ->
        q.isEmpty() ||
            item.name.contains(q, ignoreCase = true) ||
            item.city.contains(q, ignoreCase = true)
    }

    val friendsList = filteredPeople.filter { it.isFriend }
    val suggestionsList = filteredPeople.filter { !it.isFriend }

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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("ابحث عن صديق بالاسم أو المدينة...", fontSize = 13.sp, color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MauvePrimary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MauvePrimary,
                    unfocusedBorderColor = MauvePrimary.copy(alpha = 0.25f),
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterMode == 0,
                    onClick = { filterMode = 0 },
                    label = { Text("الكل", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MauvePrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = filterMode == 1,
                    onClick = { filterMode = 1 },
                    label = { Text("أصدقائي (${friendsList.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MauvePrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = filterMode == 2,
                    onClick = { filterMode = 2 },
                    label = { Text("إضافة صديق", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MauvePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        if (filteredPeople.isEmpty() || (filterMode == 1 && friendsList.isEmpty())) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(color = MauvePrimary)
                        } else {
                            Text(
                                text = searchError
                                    ?: if (q.isBlank()) {
                                        "اكتب اسم الحساب أو المدينة للبحث عن مستخدمي نديم."
                                    } else {
                                        "لم نعثر على حساب مطابق. جرّب بداية الاسم أو المدينة."
                                    },
                                color = if (searchError == null) TextMuted else MaterialTheme.colorScheme.error,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        if (filterMode == 0 || filterMode == 1) {
            if (friendsList.isNotEmpty()) {
                item {
                    Text(
                        text = "قائمة الأصدقاء",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MauveDark
                    )
                }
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
                                .background(MauveLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = friend.name.take(1),
                                color = MauveDark,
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
                                tint = MauvePrimary
                            )
                        }
                        IconButton(
                            onClick = { onStartCall(friend, true) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = "مكالمة فيديو",
                                tint = MauveDark
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MauvePrimary,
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
            if (suggestionsList.isNotEmpty()) {
                item {
                    Text(
                        text = "أشخاص قد تعرفهم (إضافة صديق)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MauveDark
                    )
                }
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
                                .background(MauveLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = person.name.take(1),
                                color = MauveDark,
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
                                containerColor = if (person.isFriend) MauveLight else MauvePrimary,
                                contentColor = if (person.isFriend) MauveDark else Color.White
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

@Composable
private fun FacebookStyleGroupsTab(
    groups: MutableList<GroupItem>,
    groupService: FirebaseGroupService,
    innerPadding: PaddingValues,
    onCreateGroupClick: () -> Unit,
    onOpenGroupChat: (GroupItem) -> Unit,
    onError: (String) -> Unit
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
                    colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إنشاء مجموعة", fontWeight = FontWeight.Bold, fontSize = 13.sp, softWrap = false, maxLines = 1)
                }
            }
        }

        if (groups.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد مجموعات حالياً. اضغط على (إنشاء مجموعة) لبدء مجموعة جديدة.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        items(groups, key = { it.id }) { group ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = group.isJoined) { onOpenGroupChat(group) }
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
                                color = MauvePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                val groupId = group.firebaseId
                                if (groupId == null) {
                                    onError("لا يمكن تحديث عضوية هذه المجموعة.")
                                } else {
                                    groupService.setJoined(groupId, !group.isJoined) { error ->
                                        if (error != null) onError(error)
                                    }
                                }
                            },
                            enabled = group.firebaseId != null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (group.isJoined) MauveLight else MauvePrimary,
                                contentColor = if (group.isJoined) MauveDark else Color.White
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

@Composable
private fun FacebookStyleNotificationsTab(
    notifications: List<AppNotification>,
    innerPadding: PaddingValues,
    onMarkAllRead: () -> Unit,
    onNotificationClick: (AppNotification) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "الإشعارات",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextDark
                )
                TextButton(onClick = onMarkAllRead) {
                    Text(
                        text = "قراءة الكل",
                        color = MauvePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد إشعارات حالياً.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        items(notifications, key = { it.id }) { item ->
            val icon = when (item.kind) {
                NotificationKind.LIKE -> Icons.Filled.ThumbUp
                NotificationKind.LOVE -> Icons.Filled.Favorite
                NotificationKind.COMMENT -> Icons.Filled.ModeComment
                NotificationKind.FRIEND -> Icons.Filled.PersonAdd
                NotificationKind.MESSAGE -> Icons.Filled.Chat
                NotificationKind.GROUP -> Icons.Filled.Groups
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (item.isRead) CardSurface else MauveLight.copy(alpha = 0.65f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNotificationClick(item) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (item.kind == NotificationKind.LOVE) LoveColor else MauvePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            fontSize = 14.sp
                        )
                        Text(
                            text = item.body,
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.timeAgo,
                            color = MauveDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!item.isRead) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MauvePrimary)
                        )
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
                color = MauveDark,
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
        Icon(icon, contentDescription = null, tint = MauvePrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = TextDark, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MauvePrimary)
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
        Icon(icon, contentDescription = null, tint = MauvePrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, fontWeight = FontWeight.SemiBold, color = TextDark, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(valueText, fontSize = 12.sp, color = MauveDark, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun FacebookStyleFullProfileTab(
    userName: String,
    userEmail: String,
    bio: String,
    city: String,
    avatarUri: String?,
    coverUri: String?,
    friendsCount: Int,
    groupsCount: Int,
    postsCount: Int,
    innerPadding: PaddingValues,
    onPickAvatarClick: () -> Unit,
    onPickCoverClick: () -> Unit,
    onPreviewImageUri: (String?, String) -> Unit,
    onEditProfileClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val avatarBitmap by remember(avatarUri) {
        mutableStateOf(loadImageBitmapFromUri(context, avatarUri))
    }
    val coverBitmap by remember(coverUri) {
        mutableStateOf(loadImageBitmapFromUri(context, coverUri))
    }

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
                        .height(152.dp)
                        .clickable {
                            if (coverBitmap != null) onPreviewImageUri(coverUri, "صورة الغلاف")
                        }
                ) {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap!!,
                            contentDescription = "صورة الغلاف",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(MauveDark, MauvePrimary, MauveAccent)
                                    )
                                )
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.52f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clickable(onClick = onPickCoverClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "تغيير الغلاف",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تغيير الغلاف",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Box(
                        modifier = Modifier
                            .offset(y = (-46).dp)
                            .size(96.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(MauvePrimary)
                                .border(4.dp, CardSurface, CircleShape)
                                .clickable {
                                    if (avatarBitmap != null) onPreviewImageUri(avatarUri, "الصورة الشخصية")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap!!,
                                    contentDescription = "الصورة الشخصية",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = userName.take(1).ifEmpty { "ن" },
                                    color = Color.White,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MauvePrimary,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(32.dp)
                                .border(2.dp, CardSurface, CircleShape)
                                .clickable(onClick = onPickAvatarClick)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "تغيير الصورة الشخصية",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.offset(y = (-34).dp)) {
                        Text(
                            text = userName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                        Text(userEmail, fontSize = 13.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(bio, fontSize = 14.sp, color = TextDark, lineHeight = 20.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MauvePrimary,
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
                                Text("$friendsCount", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MauveDark)
                                Text("أصدقاء", fontSize = 12.sp, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$groupsCount", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MauveDark)
                                Text("مجموعات", fontSize = 12.sp, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$postsCount", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MauveDark)
                                Text("منشورات", fontSize = 12.sp, color = TextMuted)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onEditProfileClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MauvePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تعديل الملف", fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
                            }

                            OutlinedButton(
                                onClick = onOpenSettingsClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, tint = MauveDark, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("الإعدادات", fontWeight = FontWeight.Bold, color = MauveDark, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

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
                    text = "تفاصيل الحساب",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MauveDark
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("• الاسم الكامل: $userName", fontSize = 14.sp, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• البريد الإلكتروني: $userEmail", fontSize = 14.sp, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• مكان الإقامة: $city", fontSize = 14.sp, color = TextDark)

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MauveDark)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الخروج", color = MauveDark, fontWeight = FontWeight.Bold)
                }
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
        containerColor = MauveDark,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isVideoCall) "مكالمة فيديو عبر نديم" else "مكالمة صوتية عبر نديم",
                    color = MauveLight,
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
                                colors = listOf(MauveAccent, MauvePrimary)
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
                            tint = if (isMuted) MauveDark else Color.White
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
                                tint = if (!isCameraOn) MauveDark else Color.White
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
                            tint = if (isSpeakerOn) MauveDark else Color.White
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
