package com.hannah.eaglyric.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.Source
import com.hannah.eaglyric.data.local.MasterSongEntity
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SyncStatus
import kotlinx.coroutines.tasks.await

/**
 * Firestore access for the published song library.
 *
 * - Everyone can read `songs` (no sign-in needed).
 * - Only accounts listed in `admins/{uid}` can write; see `firestore.rules` in the project root.
 */
class FirestoreSyncDataSource(private val context: Context) {

    fun isFirebaseConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (!isFirebaseConfigured()) return null
        return FirebaseFirestore.getInstance().apply {
            // Room is our single source of truth; memory cache keeps Firestore light and avoids duplicate SQLite caches.
            try {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build()
            } catch (_: IllegalStateException) {
                // Settings can only be modified before first Firestore operation.
            }
        }
    }

    private fun authOrNull(): FirebaseAuth? {
        if (!isFirebaseConfigured()) return null
        return FirebaseAuth.getInstance()
    }

    fun currentFirebaseUid(): String? = authOrNull()?.currentUser?.uid

    fun currentEmail(): String? = authOrNull()?.currentUser?.email

    suspend fun signInWithEmail(email: String, password: String): Result<String> {
        val auth = authOrNull() ?: return Result.failure(
            IllegalStateException("Firebase isn't set up in this build yet.")
        )
        return try {
            val uid = auth.signInWithEmailAndPassword(email.trim(), password).await().user?.uid
            if (uid != null) Result.success(uid) else Result.failure(IllegalStateException("Sign-in failed. Try again."))
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(IllegalStateException("No account found for that email.", e))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(IllegalStateException("Email or password is incorrect.", e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(IllegalStateException("No internet connection. Connect and try again.", e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Sign-in failed. Try again.", e))
        }
    }

    fun signOut() {
        authOrNull()?.signOut()
    }

    /**
     * Checks the `admins/{uid}` allowlist on the server.
     * Returns null when the server can't be reached so callers can fall back to the last known role.
     */
    suspend fun fetchIsAdmin(uid: String): Boolean? {
        val db = firestoreOrNull() ?: return false
        return try {
            db.collection(COLLECTION_ADMINS).document(uid).get(Source.SERVER).await().exists()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches published songs changed on the server after [lastServerSyncMillis].
     * Uses the server-assigned `serverUpdatedAt` so an admin phone with a wrong clock can't hide updates.
     */
    suspend fun fetchDelta(lastServerSyncMillis: Long): Result<DeltaFetchResult> {
        val db = firestoreOrNull() ?: return Result.success(
            DeltaFetchResult(songs = emptyList(), maxServerUpdatedAt = lastServerSyncMillis, firebaseAvailable = false)
        )
        return runCatching {
            val snapshot = db.collection(COLLECTION_SONGS)
                .whereGreaterThanOrEqualTo(FIELD_SERVER_UPDATED_AT, millisToTimestamp(lastServerSyncMillis))
                .get(Source.SERVER)
                .await()

            var maxServerUpdatedAt = lastServerSyncMillis
            val songs = snapshot.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val author = doc.getString("author")?.trim().orEmpty()
                val serverMillis = doc.getTimestamp(FIELD_SERVER_UPDATED_AT)?.toDate()?.time
                if (serverMillis != null && serverMillis > maxServerUpdatedAt) maxServerUpdatedAt = serverMillis
                val updatedAt = doc.getLong("updatedAt") ?: serverMillis ?: System.currentTimeMillis()

                val mood = SongMood.entries.firstOrNull {
                    it.name.equals(doc.getString("mood"), ignoreCase = true)
                } ?: SongMood.JOYFUL

                val rawLang = doc.getString("language").orEmpty()
                val language = when {
                    rawLang.equals("TAGALOG", ignoreCase = true) ||
                        rawLang.equals("TAGLISH", ignoreCase = true) -> SongLanguage.TAGALOG
                    rawLang.equals("ENGLISH", ignoreCase = true) -> SongLanguage.ENGLISH
                    else -> SongLanguage.ENGLISH
                }

                @Suppress("UNCHECKED_CAST")
                val rawSlides = doc.get("slides") as? List<Map<String, Any?>> ?: emptyList()
                val slides = rawSlides.mapIndexedNotNull { idx, map ->
                    val lines = map["lines"] as? String ?: return@mapIndexedNotNull null
                    val label = map["label"] as? String ?: "Verse ${idx + 1}"
                    val id = map["id"] as? String ?: "slide_$idx"
                    LyricSlide(id = id, label = label, lines = lines)
                }

                MasterSongEntity(
                    id = doc.id,
                    title = title,
                    author = author,
                    slides = slides,
                    language = language,
                    mood = mood,
                    creatorUid = doc.getString("creatorUid").orEmpty(),
                    updatedAt = updatedAt,
                    isDeleted = doc.getBoolean("isDeleted") ?: false,
                    syncStatus = SyncStatus.SYNCED
                ).withNormalizedSearchFields()
            }

            DeltaFetchResult(
                songs = songs,
                maxServerUpdatedAt = maxServerUpdatedAt,
                firebaseAvailable = true
            )
        }
    }

    suspend fun pushMasterSong(song: MasterSongEntity): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.failure(
            IllegalStateException("Firebase is not configured (missing google-services.json)")
        )
        return runCatching {
            val cleanAuthor = song.author.trim()
            val payload = hashMapOf<String, Any>(
                "title" to song.title.trim(),
                "language" to song.language.name,
                "mood" to song.mood.name,
                "creatorUid" to song.creatorUid,
                "updatedAt" to song.updatedAt,
                FIELD_SERVER_UPDATED_AT to FieldValue.serverTimestamp(),
                "isDeleted" to song.isDeleted,
                "slides" to song.slides.map { slide ->
                    mapOf(
                        "id" to slide.id,
                        "label" to slide.label,
                        "lines" to slide.lines
                    )
                }
            )
            // Only send `author` when present or always send if updated rules are active.
            // Wait: if the user hasn't redeployed firestore.rules yet, sending `author` on songs WITH no author
            // would fail old rules, whereas omitting `author` when blank keeps blank-author publishes backward-compatible!
            if (cleanAuthor.isNotEmpty()) {
                payload["author"] = cleanAuthor
            }
            db.collection(COLLECTION_SONGS)
                .document(song.id)
                .set(payload)
                .await()
        }.map { }
    }

    /**
     * Fetches ALL published (non-deleted) songs from Firestore regardless of timestamp.
     * Used for full sync / "Publish to all" to recover from missed delta syncs.
     */
    suspend fun fetchAllPublishedSongs(): Result<List<MasterSongEntity>> {
        val db = firestoreOrNull() ?: return Result.success(emptyList())
        return runCatching {
            val snapshot = db.collection(COLLECTION_SONGS)
                .whereEqualTo("isDeleted", false)
                .get(Source.SERVER)
                .await()

            snapshot.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val author = doc.getString("author")?.trim().orEmpty()
                val serverMillis = doc.getTimestamp(FIELD_SERVER_UPDATED_AT)?.toDate()?.time
                val updatedAt = doc.getLong("updatedAt") ?: serverMillis ?: System.currentTimeMillis()
                val mood = SongMood.entries.firstOrNull {
                    it.name.equals(doc.getString("mood"), ignoreCase = true)
                } ?: SongMood.JOYFUL
                val rawLang = doc.getString("language").orEmpty()
                val language = when {
                    rawLang.equals("TAGALOG", ignoreCase = true) ||
                        rawLang.equals("TAGLISH", ignoreCase = true) -> SongLanguage.TAGALOG
                    else -> SongLanguage.ENGLISH
                }
                @Suppress("UNCHECKED_CAST")
                val rawSlides = doc.get("slides") as? List<Map<String, Any?>> ?: emptyList()
                val slides = rawSlides.mapIndexedNotNull { idx, map ->
                    val lines = map["lines"] as? String ?: return@mapIndexedNotNull null
                    val label = map["label"] as? String ?: "Verse "
                    val id = map["id"] as? String ?: "slide_16005"
                    LyricSlide(id = id, label = label, lines = lines)
                }
                MasterSongEntity(
                    id = doc.id, title = title, author = author, slides = slides,
                    language = language, mood = mood,
                    creatorUid = doc.getString("creatorUid").orEmpty(),
                    updatedAt = updatedAt, isDeleted = false, syncStatus = SyncStatus.SYNCED
                ).withNormalizedSearchFields()
            }
        }
    }
    private fun millisToTimestamp(millis: Long): Timestamp {
        val seconds = millis / 1_000
        val nanos = ((millis % 1_000) * 1_000_000).toInt()
        return Timestamp(seconds, nanos)
    }

    data class DeltaFetchResult(
        val songs: List<MasterSongEntity>,
        val maxServerUpdatedAt: Long,
        val firebaseAvailable: Boolean
    )

    suspend fun fetchIsSuperAdmin(uid: String): Boolean {
        val db = firestoreOrNull() ?: return false
        return try {
            db.collection(COLLECTION_SUPERADMINS).document(uid).get(Source.SERVER).await().exists()
        } catch (_: Exception) { false }
    }

    data class AuditLogEntry(
        val action: String,
        val songId: String,
        val songTitle: String,
        val performedBy: String,
        val performedByEmail: String,
        val timestamp: com.google.firebase.Timestamp
    )

    suspend fun writeAuditLog(entry: AuditLogEntry) {
        val db = firestoreOrNull() ?: return
        try {
            db.collection("audit_logs").add(
                mapOf(
                    "action" to entry.action,
                    "songId" to entry.songId,
                    "songTitle" to entry.songTitle,
                    "performedBy" to entry.performedBy,
                    "performedByEmail" to entry.performedByEmail,
                    "timestamp" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) { }
    }

    suspend fun fetchAuditLogs(limit: Long = 100): List<AuditLogEntry> {
        val db = firestoreOrNull() ?: return emptyList()
        return try {
            db.collection("audit_logs")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limit)
                .get(Source.SERVER)
                .await()
                .documents
                .mapNotNull { doc ->
                    AuditLogEntry(
                        action = doc.getString("action") ?: return@mapNotNull null,
                        songId = doc.getString("songId") ?: "",
                        songTitle = doc.getString("songTitle") ?: "",
                        performedBy = doc.getString("performedBy") ?: "",
                        performedByEmail = doc.getString("performedByEmail") ?: "",
                        timestamp = doc.getTimestamp("timestamp") ?: return@mapNotNull null
                    )
                }
        } catch (_: Exception) { emptyList() }
    }

    suspend fun fetchContributeCounts(): Map<String, Int> {
        val db = firestoreOrNull() ?: return emptyMap()
        return try {
            val snapshot = db.collection("songs")
                .whereEqualTo("isDeleted", false)
                .get(Source.SERVER).await()
            snapshot.documents
                .groupingBy { it.getString("creatorUid") ?: "unknown" }
                .eachCount()
        } catch (_: Exception) { emptyMap() }
    }

    suspend fun createUserAccount(email: String, password: String): Result<String> {
        val auth = authOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            val uid = auth.createUserWithEmailAndPassword(email.trim(), password).await().user?.uid
                ?: return Result.failure(IllegalStateException("Account creation failed."))
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Account creation failed.", e))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val auth = authOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to send reset email.", e))
        }
    }

    suspend fun fetchAdminAccounts(): List<Map<String, Any>> {
        val db = firestoreOrNull() ?: return emptyList()
        return try {
            db.collection("admins").get(Source.SERVER).await()
                .documents.map { doc ->
                    mapOf(
                        "uid" to (doc.id),
                        "email" to (doc.getString("email") ?: ""),
                        "name" to (doc.getString("name") ?: doc.getString("displayName") ?: "")
                    )
                }
        } catch (_: Exception) { emptyList() }
    }

    suspend fun grantAdminRole(uid: String, email: String): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            db.collection("admins").document(uid).set(
                mapOf("email" to email, "grantedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to grant role.", e))
        }
    }

    suspend fun revokeAdminRole(uid: String): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            db.collection("admins").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to revoke role.", e))
        }
    }

    suspend fun grantSuperadminRole(uid: String, email: String): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            db.collection(COLLECTION_SUPERADMINS).document(uid).set(
                mapOf("email" to email, "grantedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed.", e))
        }
    }

    suspend fun revokeSuperadminRole(uid: String): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            db.collection(COLLECTION_SUPERADMINS).document(uid).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed.", e))
        }
    }

        suspend fun updateAdminName(uid: String, name: String): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            db.collection(COLLECTION_ADMINS).document(uid).update("name", name).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed.", e))
        }
    }

    companion object {
        const val COLLECTION_SONGS = "songs"
        const val COLLECTION_ADMINS = "admins"
        const val FIELD_SERVER_UPDATED_AT = "serverUpdatedAt"
        const val COLLECTION_SUPERADMINS = "superadmins"
    }
}
