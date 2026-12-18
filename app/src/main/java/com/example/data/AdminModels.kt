package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CollectionCategory(val label: String) {
    CONTENT("কনটেন্ট"),
    USERS("ইউজার"),
    SYSTEM("সিস্টেম"),
    MODERATION("মডারেশন");

    companion object {
        fun fromRaw(raw: String?): CollectionCategory =
            entries.firstOrNull { it.name == raw } ?: CONTENT
    }
}

enum class LogAction(val label: String) {
    CREATE("তৈরি"),
    UPDATE("আপডেট"),
    DELETE("ডিলিট");

    companion object {
        fun fromRaw(raw: String?): LogAction =
            entries.firstOrNull { it.name == raw } ?: UPDATE
    }
}

enum class UserFilterTab(val label: String) {
    ALL("সব"),
    ONLINE("অনলাইন"),
    TODAY("আজকে"),
    BLOCKED("ব্লকড"),
    NEW("নতুন")
}

@Keep
@IgnoreExtraProperties
data class AdminCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val path: String = "",
    val label: String = "",
    val category: String = CollectionCategory.CONTENT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedCategory: CollectionCategory
        get() = CollectionCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = LogAction.UPDATE.name,
    val collectionPath: String = "",
    val documentId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedAction: LogAction
        get() = LogAction.fromRaw(action)
}

data class NoticeConfig(
    val enabled: Boolean = false,
    val title: String = "",
    val message: String = "",
    val type: String = "INFO",
    val updatedAt: Timestamp? = null
)

data class AdConfig(
    val enabled: Boolean = false,
    val durationSeconds: Long = 5L,
    val title: String = "",
    val message: String = "",
    val imageUrl: String = "",
    val targetUrl: String = "",
    val buttonText: String = "বিস্তারিত দেখুন",
    val updatedAt: Timestamp? = null
)

data class UpdateConfig(
    val enabled: Boolean = false,
    val forceUpdate: Boolean = false,
    val latestVersion: String = "1.0.0",
    val message: String = "",
    val downloadUrl: String = "",
    val updatedAt: Timestamp? = null
)

data class AppUserSummary(
    val id: String,
    val path: String,
    val displayName: String,
    val contactText: String,
    val activityText: String,
    val isOnline: Boolean,
    val isBlocked: Boolean,
    val isNewToday: Boolean,
    val usedToday: Boolean,
    val hasDevice: Boolean,
    val deviceSummary: String,
    val lastSeenLabel: String,
    val joinedLabel: String,
    val rawFields: Map<String, Any?>
) {
    companion object {
        fun fromSnapshot(snapshot: DocumentSnapshot): AppUserSummary {
            val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: emptyMap()

            val name = listOf("displayName", "name", "fullName", "username", "userName")
                .firstNotNullOfOrNull { key -> data[key]?.toString()?.takeIf { it.isNotBlank() } }
                ?: data["email"]?.toString()?.substringBefore('@')?.takeIf { it.isNotBlank() }
                ?: "ইউজার (${snapshot.id.take(6)})"

            val phone = listOf("phone", "phoneNumber", "mobile")
                .firstNotNullOfOrNull { key -> data[key]?.toString()?.takeIf { it.isNotBlank() } }
            val email = data["email"]?.toString()?.takeIf { it.isNotBlank() }
            val pin = data["pin"]?.toString()?.takeIf { it.isNotBlank() }
            val contactParts = buildList {
                if (phone != null) add(phone)
                if (email != null) add(email)
                if (pin != null) add("PIN $pin")
                if (isEmpty()) add("ID: ${snapshot.id.take(12)}")
            }

            val nowMillis = System.currentTimeMillis()
            val lastSeenTs = listOf("lastSeen", "lastActive", "lastOpened", "updatedAt")
                .firstNotNullOfOrNull { key -> snapshot.getTimestamp(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            val createdTs = listOf("createdAt", "joinedAt", "registeredAt")
                .firstNotNullOfOrNull { key -> snapshot.getTimestamp(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

            val blockedFlag = (data["isBlocked"] as? Boolean)
                ?: (data["blocked"] as? Boolean)
                ?: (data["banned"] as? Boolean)
                ?: (data["status"]?.toString()?.equals("blocked", ignoreCase = true) == true)

            val recentOnline = lastSeenTs != null && (nowMillis - lastSeenTs.toDate().time) <= 5 * 60 * 1000L
            val onlineFlag = !blockedFlag && (
                (data["isOnline"] as? Boolean) == true ||
                    (data["online"] as? Boolean) == true ||
                    data["status"]?.toString()?.equals("online", ignoreCase = true) == true ||
                    recentOnline
                )

            val usedToday = lastSeenTs?.toDate()?.let { isSameDay(it, Date(nowMillis)) } == true || onlineFlag
            val newToday = createdTs?.toDate()?.let { isSameDay(it, Date(nowMillis)) } == true

            val deviceModel = listOf("deviceModel", "deviceName", "device", "platform")
                .firstNotNullOfOrNull { key -> data[key]?.toString()?.takeIf { it.isNotBlank() } }
            val hasDevice = deviceModel != null || data.containsKey("deviceId") || data.containsKey("fcmToken") || true

            val activity = listOf("currentActivity", "currentScreen", "lastAction", "activity", "statusMessage")
                .firstNotNullOfOrNull { key -> data[key]?.toString()?.takeIf { it.isNotBlank() } }
                ?: when {
                    blockedFlag -> "অ্যাকাউন্ট ব্লক করা"
                    onlineFlag -> "এখন অ্যাপ ব্যবহার করছে"
                    usedToday -> "আজ অ্যাপ ব্যবহার করেছে"
                    else -> "অ্যাপে সক্রিয় নয়"
                }

            return AppUserSummary(
                id = snapshot.id,
                path = snapshot.reference.path,
                displayName = name,
                contactText = contactParts.joinToString(" · "),
                activityText = activity,
                isOnline = onlineFlag,
                isBlocked = blockedFlag,
                isNewToday = newToday,
                usedToday = usedToday,
                hasDevice = hasDevice,
                deviceSummary = deviceModel ?: "Android ডিভাইস",
                lastSeenLabel = lastSeenTs?.let { formatTimeOnly(it) } ?: "অজানা",
                joinedLabel = createdTs?.let { formatDateOnly(it) } ?: "অজানা",
                rawFields = data.toSortedMap()
            )
        }
    }
}

enum class FieldValueType(val label: String) {
    STRING("লেখা (Text)"),
    INTEGER("সংখ্যা (Integer)"),
    DOUBLE("দশমিক (Decimal)"),
    BOOLEAN("হ্যাঁ/না (Boolean)"),
    TIMESTAMP("সার্ভার সময়"),
    STRING_LIST("তালিকা (List)"),
    NULL("খালি (Null)")
}

data class TargetDocument(
    val id: String,
    val path: String,
    val fields: Map<String, Any?>,
    val summaryTitle: String,
    val summarySubtitle: String,
    val createdAt: Timestamp?,
    val updatedAt: Timestamp?
) {
    companion object {
        private val preferredTitleKeys = listOf(
            "title", "name", "displayName", "username", "subject",
            "arabicTitle", "banglaTitle", "question", "email", "key", "label"
        )
        private val preferredSubtitleKeys = listOf(
            "email", "subtitle", "description", "body", "message",
            "content", "status", "role", "category", "bangla", "meaning"
        )

        fun fromSnapshot(snapshot: DocumentSnapshot): TargetDocument {
            val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: emptyMap()

            val titleValue = preferredTitleKeys.firstNotNullOfOrNull { key ->
                data[key]?.toString()?.takeIf { it.isNotBlank() }
            } ?: snapshot.id

            val subtitleValue = preferredSubtitleKeys.firstNotNullOfOrNull { key ->
                val v = data[key]
                if (v != null && v.toString() != titleValue && v.toString().isNotBlank()) {
                    "$key: ${formatPreviewValue(v)}"
                } else null
            } ?: "${data.size}টি ফিল্ড"

            return TargetDocument(
                id = snapshot.id,
                path = snapshot.reference.path,
                fields = data.toSortedMap(),
                summaryTitle = titleValue.take(80),
                summarySubtitle = subtitleValue.take(120),
                createdAt = snapshot.getTimestamp(
                    "createdAt",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ),
                updatedAt = snapshot.getTimestamp(
                    "updatedAt",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        }
    }
}

enum class ProbeStatus {
    POPULATED,
    EMPTY,
    DENIED,
    ERROR
}

data class CollectionProbePreset(
    val path: String,
    val label: String,
    val category: CollectionCategory
)

data class CollectionProbeResult(
    val preset: CollectionProbePreset,
    val status: ProbeStatus,
    val sampledCount: Int = 0,
    val errorDetail: String? = null
)

object DefaultCollectionCatalog {
    val userCollectionCandidates: List<String> = listOf(
        "users", "app_users", "user_profiles", "profiles", "devices", "sessions"
    )

    val commonPresets: List<CollectionProbePreset> = listOf(
        CollectionProbePreset("users", "ইউজার তালিকা", CollectionCategory.USERS),
        CollectionProbePreset("app_users", "অ্যাপ ইউজার", CollectionCategory.USERS),
        CollectionProbePreset("notices", "নোটিশ বোর্ড", CollectionCategory.CONTENT),
        CollectionProbePreset("ads", "অ্যাড ও ব্যানার", CollectionCategory.CONTENT),
        CollectionProbePreset("app_config", "অ্যাপ কনফিগ ও আপডেট", CollectionCategory.SYSTEM),
        CollectionProbePreset("settings", "সেটিংস", CollectionCategory.SYSTEM),
        CollectionProbePreset("duas", "দোয়া সমূহ", CollectionCategory.CONTENT),
        CollectionProbePreset("hadiths", "হাদিস", CollectionCategory.CONTENT),
        CollectionProbePreset("surahs", "সূরা", CollectionCategory.CONTENT),
        CollectionProbePreset("categories", "ক্যাটাগরি", CollectionCategory.CONTENT),
        CollectionProbePreset("lessons", "শিক্ষা/পাঠ", CollectionCategory.CONTENT),
        CollectionProbePreset("quizzes", "কুইজ", CollectionCategory.CONTENT),
        CollectionProbePreset("feedback", "ফিডব্যাক", CollectionCategory.MODERATION),
        CollectionProbePreset("admins", "অ্যাডমিন", CollectionCategory.SYSTEM)
    )
}

private fun isSameDay(a: Date, b: Date): Boolean {
    val calA = Calendar.getInstance().apply { time = a }
    val calB = Calendar.getInstance().apply { time = b }
    return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
        calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
}

fun formatTimeOnly(ts: Timestamp): String {
    val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
    return formatter.format(ts.toDate())
}

fun formatDateOnly(ts: Timestamp): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    return formatter.format(ts.toDate())
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "অপেক্ষমান"
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return formatter.format(ts.toDate())
}

fun describeFieldType(value: Any?): String = when (value) {
    null -> "null"
    is String -> "text"
    is Boolean -> "boolean"
    is Long, is Int -> "number"
    is Double, is Float -> "decimal"
    is Timestamp -> "time"
    is List<*> -> "list(${value.size})"
    is Map<*, *> -> "map(${value.size})"
    is GeoPoint -> "geopoint"
    is DocumentReference -> "ref"
    else -> value::class.java.simpleName.lowercase()
}

fun formatPreviewValue(value: Any?): String = when (value) {
    null -> "null"
    is String -> value
    is Boolean -> if (value) "হ্যাঁ (true)" else "না (false)"
    is Number -> value.toString()
    is Timestamp -> formatTimestamp(value)
    is GeoPoint -> "${value.latitude}, ${value.longitude}"
    is DocumentReference -> value.path
    is List<*> -> "[${value.joinToString(", ") { formatPreviewValue(it) }}]"
    is Map<*, *> -> "{${value.entries.joinToString(", ") { "${it.key}: ${formatPreviewValue(it.value)}" }}}"
    else -> value.toString()
}

fun isValidCollectionPath(path: String): Boolean {
    val segments = path.trim().trim('/').split('/').filter { it.isNotBlank() }
    return segments.isNotEmpty() && segments.size % 2 == 1
}

fun isValidDocumentPath(path: String): Boolean {
    val segments = path.trim().trim('/').split('/').filter { it.isNotBlank() }
    return segments.size >= 2 && segments.size % 2 == 0
}

fun normalizeFirestorePath(path: String): String =
    path.trim().trim('/').split('/').filter { it.isNotBlank() }.joinToString("/")
