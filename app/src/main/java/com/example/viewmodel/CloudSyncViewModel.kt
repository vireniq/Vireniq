package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudBackupRepository
import com.example.data.CloudProject
import com.example.data.StudioProject
import com.example.data.SyncState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface CloudListState {
    data object SignedOut : CloudListState
    data object Loading : CloudListState
    data class Ready(val projects: List<CloudProject>) : CloudListState
    data class Error(val message: String) : CloudListState
}

class CloudSyncViewModel(application: Application) : AndroidViewModel(application) {

    private val auth: FirebaseAuth? = try {
        if (FirebaseApp.getApps(application).isNotEmpty()) Firebase.auth else null
    } catch (e: Exception) {
        Log.w("CloudSyncVM", "Firebase Auth unavailable: ${e.message}")
        null
    }
    private val cloudRepo by lazy { CloudBackupRepository(application) }

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth?.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _cloudState = MutableStateFlow<CloudListState>(CloudListState.SignedOut)
    val cloudState: StateFlow<CloudListState> = _cloudState.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private var listenerJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _currentUser.value = user
        if (user == null) {
            stopObserving()
            _cloudState.value = CloudListState.SignedOut
        } else {
            startObserving(user.uid)
        }
    }

    init {
        auth?.addAuthStateListener(authListener)
        auth?.currentUser?.let { startObserving(it.uid) }
    }

    private fun startObserving(uid: String) {
        if (uid.isBlank()) return
        listenerJob?.cancel()
        _cloudState.value = CloudListState.Loading
        listenerJob = viewModelScope.launch {
            cloudRepo.observeCloudProjects()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _cloudState.value = CloudListState.Error(
                        root.message ?: "Could not load cloud backups."
                    )
                }
                .collect { items ->
                    _cloudState.value = CloudListState.Ready(items)
                }
        }
    }

    fun stopObserving() {
        listenerJob?.cancel()
        listenerJob = null
    }

    fun syncAllLocalProjects(
        localProjects: List<StudioProject>,
        onMarkSynced: (String, SyncState) -> Unit
    ) {
        val currentAuth = auth
        if (currentAuth == null) {
            _syncMessage.value = "Cloud sync is unavailable in this build. Your projects are saved locally."
            return
        }
        if (currentAuth.currentUser == null) {
            _syncMessage.value = "Sign in with Google to back up projects."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            var successCount = 0
            var failMsg: String? = null
            for (proj in localProjects) {
                val res = cloudRepo.backupProject(proj)
                res.fold(
                    onSuccess = {
                        successCount++
                        onMarkSynced(proj.id, SyncState.SYNCED)
                    },
                    onFailure = { err ->
                        failMsg = err.localizedMessage ?: "Sync error"
                        onMarkSynced(proj.id, SyncState.PENDING_SYNC)
                    }
                )
            }
            _isSyncing.value = false
            _syncMessage.value = when {
                localProjects.isEmpty() -> "No local projects to back up yet."
                failMsg != null -> "Synced $successCount/${localProjects.size}. Error: $failMsg"
                else -> "Backed up $successCount project${if (successCount == 1) "" else "s"} to Google cloud."
            }
        }
    }

    fun restoreProject(cloud: CloudProject, onRestore: (StudioProject) -> Unit) {
        onRestore(cloudRepo.restoreToLocalProject(cloud))
    }

    fun deleteBackup(projectId: String) {
        if (auth == null) {
            _syncMessage.value = "Cloud sync is unavailable in this build."
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.deleteCloudProject(projectId)
            res.onFailure { err ->
                _syncMessage.value = err.localizedMessage ?: "Could not delete cloud backup."
            }
        }
    }

    fun deleteAccountAndCloudData(
        onDone: (String) -> Unit
    ) {
        val user = auth?.currentUser
        if (user == null) {
            onDone("Not signed in to a cloud account.")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                stopObserving()
                val delRes = cloudRepo.deleteAllCloudProjects()
                val deletedCount = delRes.getOrDefault(0)
                try {
                    user.delete()
                } catch (_: Exception) {}
                try {
                    auth?.signOut()
                } catch (_: Exception) {}
                _isSyncing.value = false
                _syncMessage.value = "Deleted $deletedCount cloud backup${if (deletedCount == 1) "" else "s"} and signed out."
                onDone("Account & cloud data deleted. Local drafts remain on device.")
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    override fun onCleared() {
        stopObserving()
        auth?.removeAuthStateListener(authListener)
        super.onCleared()
    }
}
