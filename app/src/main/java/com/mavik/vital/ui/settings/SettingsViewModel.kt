package com.mavik.vital.ui.settings

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.ai.AiApiFormat
import com.mavik.vital.data.ai.AiPrefs
import com.mavik.vital.data.ai.AiProviderSettings
import com.mavik.vital.data.checklist.ChecklistRepository
import com.mavik.vital.data.checklist.TrackedItem
import com.mavik.vital.data.export.ExportRepository
import com.mavik.vital.data.health.HealthConnectStatus
import com.mavik.vital.data.health.HealthConnectStepsReader
import com.mavik.vital.data.profile.BodyGoal
import com.mavik.vital.data.profile.Goals
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.data.profile.Reminders
import com.mavik.vital.data.reminders.ReminderScheduler
import com.mavik.vital.data.usage.UsageStatsScreenTimeReader
import com.mavik.vital.domain.ai.AiClientFactory
import com.mavik.vital.domain.ai.AiResult
import com.mavik.vital.domain.ai.createForestGreenTestJpeg
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionsUi(
    val healthStatus: HealthConnectStatus = HealthConnectStatus.NotInstalled,
    val healthPermission: Boolean = false,
    val usageAccess: Boolean = false,
)

class SettingsViewModel(
    private val uid: String,
    private val appContext: Context,
    private val profileRepository: ProfileRepository,
    private val habitRepository: ChecklistRepository,
    private val medicineRepository: ChecklistRepository,
    private val exportRepository: ExportRepository,
    private val stepsReader: HealthConnectStepsReader,
    private val screenTimeReader: UsageStatsScreenTimeReader,
    private val aiPrefs: AiPrefs,
    private val aiClientFactory: AiClientFactory,
    private val accountDeleter: com.mavik.vital.data.account.AccountDeleter,
    private val doSignOut: () -> Unit,
) : ViewModel() {

    val profile: StateFlow<Profile> = profileRepository.observe(uid)
        .catch { Log.e(TAG, "Profile observe failed", it); emit(Profile()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Profile())

    val habits: StateFlow<List<TrackedItem>> = habitRepository.observeActive(uid)
        .catch { Log.e(TAG, "Habits observe failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val medicines: StateFlow<List<TrackedItem>> = medicineRepository.observeActive(uid)
        .catch { Log.e(TAG, "Medicines observe failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _permissions = MutableStateFlow(PermissionsUi())
    val permissions: StateFlow<PermissionsUi> = _permissions.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    private val _exporting = MutableStateFlow(false)
    val exporting: StateFlow<Boolean> = _exporting.asStateFlow()

    val aiSettings: StateFlow<AiProviderSettings> = aiPrefs.settings
        .catch { Log.e(TAG, "AI prefs failed", it); emit(AiProviderSettings()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AiProviderSettings())

    private val _aiTestStatus = MutableStateFlow<String?>(null)
    val aiTestStatus: StateFlow<String?> = _aiTestStatus.asStateFlow()

    private val _aiTesting = MutableStateFlow(false)
    val aiTesting: StateFlow<Boolean> = _aiTesting.asStateFlow()

    val healthConnectPermissions: Set<String> = stepsReader.permissions

    init {
        viewModelScope.launch {
            profile.collect { ReminderScheduler.sync(appContext, it.reminders) }
        }
        refreshPermissions()
    }

    fun saveAiProvider(
        format: AiApiFormat,
        baseUrl: String,
        model: String,
        apiKey: String?,
    ) = write {
        aiPrefs.saveProvider(format, baseUrl, model, apiKey)
        _aiTestStatus.value = "Saved"
    }

    fun removeAiProvider() = write {
        aiPrefs.clearAll()
        _aiTestStatus.value = "Provider removed"
    }

    fun testAiProvider() {
        viewModelScope.launch {
            _aiTesting.value = true
            _aiTestStatus.value = null
            try {
                val client = aiClientFactory.createOrNull()
                if (client == null) {
                    _aiTestStatus.value = "Save a provider first"
                    return@launch
                }
                val text = when (val r = client.testText()) {
                    is AiResult.Ok -> "Text ✓"
                    is AiResult.Err -> "Text: ${r.message}"
                }
                val images = when (val r = client.testImages(createForestGreenTestJpeg())) {
                    is AiResult.Ok -> if (r.value) "Images ✓" else "This model can't read images — photos will be skipped"
                    is AiResult.Err -> "Images: ${r.message}"
                }
                _aiTestStatus.value = "$text · $images"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI test failed", e)
                _aiTestStatus.value = "Test failed"
            } finally {
                _aiTesting.value = false
            }
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            _permissions.value = PermissionsUi(
                healthStatus = stepsReader.status(),
                healthPermission = stepsReader.hasPermission(),
                usageAccess = screenTimeReader.hasPermission(),
            )
        }
    }

    fun healthConnectInstallIntent() = stepsReader.installOrUpdateIntent()
    fun healthConnectPermissionContract() = stepsReader.permissionContract()
    fun usageAccessSettingsIntent() = screenTimeReader.usageAccessSettingsIntent()

    fun saveGoals(goals: Goals) = save { it.copy(goals = goals) }

    fun saveBody(
        heightCm: Int?,
        bodyGoal: BodyGoal,
        checkInIntervalDays: Int,
    ) = save {
        it.copy(
            heightCm = heightCm,
            bodyGoal = bodyGoal,
            checkInIntervalDays = if (checkInIntervalDays == 30) 30 else 15,
        )
    }

    fun saveReminders(reminders: Reminders) = save { it.copy(reminders = reminders) }

    fun addHabit(name: String) = write {
        habitRepository.add(uid, name, order = habits.value.size)
    }

    fun renameHabit(id: String, name: String) = write {
        habitRepository.rename(uid, id, name)
    }

    fun archiveHabit(id: String) = write { habitRepository.archive(uid, id) }

    fun addMedicine(name: String) = write {
        medicineRepository.add(uid, name, order = medicines.value.size)
    }

    fun renameMedicine(id: String, name: String) = write {
        medicineRepository.rename(uid, id, name)
    }

    fun archiveMedicine(id: String) = write { medicineRepository.archive(uid, id) }

    suspend fun buildJsonExport(): String = exportRepository.exportJson(uid)

    suspend fun buildCsvExport(): String = exportRepository.exportCsv(uid)

    fun setExporting(value: Boolean) {
        _exporting.value = value
    }

    fun setExportMessage(message: String?) {
        _exportMessage.value = message
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun signOut() = doSignOut()

    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting.asStateFlow()
    private val _deleteMessage = MutableStateFlow<String?>(null)
    val deleteMessage: StateFlow<String?> = _deleteMessage.asStateFlow()

    fun clearDeleteMessage() { _deleteMessage.value = null }

    /** Re-confirms the Google account, then wipes cloud data, phone data and the account. */
    fun deleteAccountAndData() {
        if (_deleting.value) return
        _deleting.value = true
        _deleteMessage.value = null
        viewModelScope.launch {
            try {
                when (val r = accountDeleter.deleteEverything(uid)) {
                    is com.mavik.vital.data.account.AccountDeleter.Result.Failed -> _deleteMessage.value = r.message
                    else -> Unit // Done: auth state change returns the app to the sign-in screen.
                }
            } finally {
                _deleting.value = false
            }
        }
    }

    private fun save(transform: (Profile) -> Profile) {
        write {
            val next = transform(profile.value)
            profileRepository.save(uid, next)
            ReminderScheduler.sync(appContext, next.reminders)
        }
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Settings write failed", e)
            }
        }
    }

    companion object {
        private const val TAG = "Vital"

        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    uid = uid,
                    appContext = container.appContext,
                    profileRepository = container.profileRepository,
                    habitRepository = container.habitRepository,
                    medicineRepository = container.medicineRepository,
                    exportRepository = container.exportRepository,
                    stepsReader = container.healthConnectStepsReader,
                    screenTimeReader = container.usageStatsScreenTimeReader,
                    aiPrefs = container.aiPrefs,
                    aiClientFactory = container.aiClientFactory,
                    accountDeleter = container.accountDeleter,
                    doSignOut = { container.authRepository.signOut() },
                )
            }
        }
    }
}
