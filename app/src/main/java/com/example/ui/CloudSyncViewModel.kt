package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.BeHisabiApplication
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.TransactionRepository
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ThemePreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

data class CloudSyncUiState(
    val isSignedIn: Boolean = false,
    val uid: String = "",
    val email: String? = null,
    val displayName: String? = null,
    val isSyncing: Boolean = false,
    val isRestoring: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val lastPushedCount: Int = 0,
    val lastPulledCount: Int = 0,
    val backupTxCount: Int? = null,
    val backupAtMillis: Long? = null,
    val errorMessage: String? = null
)

class CloudSyncViewModel(
    private val syncRepository: FirestoreSyncRepository,
    private val localRepository: TransactionRepository,
    private val themePreferences: ThemePreferences,
    private val currentUserId: String,
    private val userEmail: String?,
    private val userDisplayName: String?
) : ViewModel() {

    private val _syncState = MutableStateFlow(
        CloudSyncUiState(
            isSignedIn = true,
            uid = currentUserId,
            email = userEmail,
            displayName = userDisplayName,
            isSyncing = true
        )
    )
    val syncState: StateFlow<CloudSyncUiState> = _syncState.asStateFlow()

    private var remoteListenerJob: Job? = null
    private var localWatcherJob: Job? = null

    init {
        startCloudSyncSession()
    }

    private fun startCloudSyncSession() {
        syncNow(saveManualBackup = false)

        remoteListenerJob?.cancel()
        remoteListenerJob = viewModelScope.launch {
            syncRepository.observeRemoteTransactions(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing cloud transactions", rootError)
                    _syncState.value = _syncState.value.copy(
                        isSyncing = false,
                        errorMessage = rootError.localizedMessage
                            ?: stringsFor(themePreferences.settings.value.language).cloudSyncFailedError
                    )
                }
                .collect { remoteList ->
                    syncRepository.applyRemoteSnapshot(currentUserId, remoteList)
                }
        }

        localWatcherJob?.cancel()
        localWatcherJob = viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            localRepository.localMutationEvents
                .debounce(600L)
                .collect {
                    syncNow(saveManualBackup = false)
                }
        }
    }

    fun syncNow(saveManualBackup: Boolean = true, onComplete: ((Result<Int>) -> Unit)? = null) {
        viewModelScope.launch {
            _syncState.value = _syncState.value.copy(isSyncing = true, errorMessage = null)
            val result = syncRepository.syncAllWithCloud(
                userId = currentUserId,
                email = userEmail,
                displayName = userDisplayName,
                saveManualBackup = saveManualBackup
            )
            result.fold(
                onSuccess = { summary ->
                    _syncState.value = _syncState.value.copy(
                        isSyncing = false,
                        lastSyncedAtMillis = summary.syncedAtMillis,
                        lastPushedCount = summary.pushedCount,
                        lastPulledCount = summary.pulledCount,
                        backupTxCount = summary.backupSummary?.txCount ?: _syncState.value.backupTxCount,
                        backupAtMillis = summary.backupSummary?.syncedAtMillis ?: _syncState.value.backupAtMillis,
                        errorMessage = null
                    )
                    onComplete?.invoke(Result.success(summary.backupSummary?.txCount ?: summary.pushedCount))
                },
                onFailure = { error ->
                    _syncState.value = _syncState.value.copy(
                        isSyncing = false,
                        errorMessage = error.localizedMessage
                            ?: stringsFor(themePreferences.settings.value.language).syncProblemError
                    )
                    onComplete?.invoke(Result.failure(error))
                }
            )
        }
    }

    fun restoreFromGmail(onComplete: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            _syncState.value = _syncState.value.copy(isRestoring = true, errorMessage = null)
            val result = syncRepository.restoreFromManualBackup(
                userId = currentUserId,
                email = userEmail,
                displayName = userDisplayName
            )
            result.fold(
                onSuccess = { restored ->
                    val backup = syncRepository.fetchManualBackupSummary(currentUserId)
                    _syncState.value = _syncState.value.copy(
                        isRestoring = false,
                        lastSyncedAtMillis = System.currentTimeMillis(),
                        lastPulledCount = restored.restoredCount,
                        backupTxCount = backup?.txCount ?: _syncState.value.backupTxCount,
                        backupAtMillis = backup?.syncedAtMillis ?: _syncState.value.backupAtMillis,
                        errorMessage = null
                    )
                    onComplete(Result.success(restored.restoredCount))
                },
                onFailure = { error ->
                    _syncState.value = _syncState.value.copy(
                        isRestoring = false,
                        errorMessage = error.localizedMessage
                            ?: stringsFor(themePreferences.settings.value.language).syncProblemError
                    )
                    onComplete(Result.failure(error))
                }
            )
        }
    }

    fun clearCloudActiveAfterLocalWipe() {
        viewModelScope.launch {
            _syncState.value = _syncState.value.copy(isSyncing = true, errorMessage = null)
            syncRepository.clearCloudActiveTransactions(currentUserId)
            val backup = syncRepository.fetchManualBackupSummary(currentUserId)
            _syncState.value = _syncState.value.copy(
                isSyncing = false,
                lastSyncedAtMillis = System.currentTimeMillis(),
                backupTxCount = backup?.txCount ?: _syncState.value.backupTxCount,
                backupAtMillis = backup?.syncedAtMillis ?: _syncState.value.backupAtMillis
            )
        }
    }

    fun stopSyncBeforeSignOut() {
        remoteListenerJob?.cancel()
        remoteListenerJob = null
        localWatcherJob?.cancel()
        localWatcherJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopSyncBeforeSignOut()
    }

    companion object {
        private const val TAG = "CloudSyncVM"

        fun factory(
            app: BeHisabiApplication,
            uid: String,
            email: String?,
            displayName: String?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val syncRepo = FirestoreSyncRepository(app, app.repository)
                return CloudSyncViewModel(
                    syncRepository = syncRepo,
                    localRepository = app.repository,
                    themePreferences = app.themePreferences,
                    currentUserId = uid,
                    userEmail = email,
                    userDisplayName = displayName
                ) as T
            }
        }
    }
}
