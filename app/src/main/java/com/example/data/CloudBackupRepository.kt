package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

class CloudBackupRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth by lazy { Firebase.auth }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in with Google before accessing cloud backups." }
        return uid
    }

    private fun sanitizeProjectId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "proj_backup" }
    }

    fun observeCloudProjects(): Flow<List<CloudProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun backupProject(project: StudioProject): Result<Unit> {
        val safeId = sanitizeProjectId(project.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$safeId"
        return try {
            val uid = requireUserId()
            require(VALID_ID_REGEX.matches(safeId)) { "Invalid project ID format." }
            val docRef = db.collection("users").document(uid).collection("projects").document(safeId)
            docPath = docRef.path

            val safeTitle = project.title.trim().take(80).ifBlank { "Untitled Edit" }
            val safeFilter = project.filterId.trim().take(40).ifBlank { "normal" }
            val safeResolution = if (project.exportConfig.resolution in listOf("720p", "1080p", "2K", "4K")) {
                project.exportConfig.resolution
            } else {
                "1080p"
            }
            val safeColorHex = project.canvasColorHex.take(10).ifBlank { "#0C0C10" }
            val primaryAudio = project.audioTracks.firstOrNull()
            val adjustmentsMap = project.adjustments.toFirestoreMap(
                fadeInMs = primaryAudio?.fadeInMs ?: 0L,
                fadeOutMs = primaryAudio?.fadeOutMs ?: 0L,
                stabilizeLevel = project.stabilizeLevel,
                chromaEnabled = project.chromaKey.chromaEnabled
            )

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mapOf(
                    "title" to safeTitle,
                    "kind" to project.kind.name,
                    "aspectRatio" to project.aspectRatio.id.take(20),
                    "canvasStyle" to project.canvasStyle.name,
                    "canvasColorHex" to safeColorHex,
                    "durationMs" to project.totalDurationMs.coerceIn(0L, 86400000L),
                    "clipCount" to project.clips.size.toLong().coerceIn(0L, 500L),
                    "audioTrackCount" to project.audioTracks.size.toLong().coerceIn(0L, 64L),
                    "filterId" to safeFilter,
                    "exportResolution" to safeResolution,
                    "exportFps" to project.exportConfig.fps.toLong().coerceIn(12L, 240L),
                    "exportBitrateMbps" to project.exportConfig.bitrateMbps.toLong().coerceIn(1L, 120L),
                    "adjustments" to adjustmentsMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "kind" to project.kind.name,
                    "aspectRatio" to project.aspectRatio.id.take(20),
                    "canvasStyle" to project.canvasStyle.name,
                    "canvasColorHex" to safeColorHex,
                    "durationMs" to project.totalDurationMs.coerceIn(0L, 86400000L),
                    "clipCount" to project.clips.size.toLong().coerceIn(0L, 500L),
                    "audioTrackCount" to project.audioTracks.size.toLong().coerceIn(0L, 64L),
                    "filterId" to safeFilter,
                    "exportResolution" to safeResolution,
                    "exportFps" to project.exportConfig.fps.toLong().coerceIn(12L, 240L),
                    "exportBitrateMbps" to project.exportConfig.bitrateMbps.toLong().coerceIn(1L, 120L),
                    "adjustments" to adjustmentsMap,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudProject(projectId: String): Result<Unit> {
        val safeId = sanitizeProjectId(projectId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document(safeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllCloudProjects(): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in."))
        val colPath = "users/$uid/projects"
        return try {
            val col = db.collection("users").document(uid).collection("projects")
            val snap = col.get().await()
            var count = 0
            snap.documents.forEach { doc ->
                doc.reference.delete().await()
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    fun restoreToLocalProject(cloud: CloudProject): StudioProject {
        val adj = cloud.adjustments ?: emptyMap()
        return StudioProject(
            id = cloud.id.ifBlank { "proj_restored" },
            title = cloud.title.ifBlank { "Restored Edit" },
            kind = ProjectKind.entries.firstOrNull { it.name == cloud.kind } ?: ProjectKind.VIDEO,
            aspectRatio = AspectRatioPreset.entries.firstOrNull {
                it.id == cloud.aspectRatio
            } ?: AspectRatioPreset.VERTICAL_9_16,
            canvasStyle = CanvasStyle.entries.firstOrNull {
                it.name == cloud.canvasStyle
            } ?: CanvasStyle.BLUR,
            canvasColorHex = cloud.canvasColorHex.ifBlank { "#0C0C10" },
            filterId = cloud.filterId.ifBlank { "normal" },
            adjustments = ColorAdjustments(
                brightness = (adj["brightness"] as? Number)?.toFloat() ?: 0f,
                contrast = (adj["contrast"] as? Number)?.toFloat() ?: 1f,
                saturation = (adj["saturation"] as? Number)?.toFloat() ?: 1f,
                warmth = (adj["warmth"] as? Number)?.toFloat() ?: 0f,
                tint = (adj["tint"] as? Number)?.toFloat() ?: 0f,
                exposure = (adj["exposure"] as? Number)?.toFloat() ?: 0f,
                sharpness = (adj["sharpness"] as? Number)?.toFloat() ?: 0f,
                vignette = (adj["vignette"] as? Number)?.toFloat() ?: 0f,
                denoise = (adj["denoise"] as? Number)?.toFloat() ?: 0f
            ),
            chromaKey = ChromaKeyConfig(
                chromaEnabled = (adj["chromaEnabled"] as? Boolean) ?: false
            ),
            stabilizeLevel = (adj["stabilizeLevel"] as? Number)?.toInt() ?: 0,
            exportConfig = ExportConfig(
                resolution = cloud.exportResolution.ifBlank { "1080p" },
                fps = cloud.exportFps.toInt().coerceIn(24, 120),
                bitrateMbps = cloud.exportBitrateMbps.toInt().coerceIn(2, 80)
            ),
            syncState = SyncState.SYNCED,
            updatedAtMs = (cloud.updatedAt?.seconds ?: 0L) * 1000L
        )
    }
}
