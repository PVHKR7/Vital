package com.mavik.vital.ui.body

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.measurements.CheckInReminderScheduler
import com.mavik.vital.data.measurements.Measurement
import com.mavik.vital.data.measurements.MeasurementRepository
import com.mavik.vital.data.photos.PhotoPose
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.domain.body.CheckInSteps
import com.mavik.vital.domain.body.needsDoubleCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

data class DoubleCheckPrompt(
    val site: BodySite,
    val newValue: Double,
    val previous: Double,
)

data class CheckInUi(
    val stepIndex: Int = 0,
    val showProtocol: Boolean = true,
    val showPhotos: Boolean = false,
    val values: Map<String, Double> = emptyMap(),
    val draft: Map<String, String> = emptyMap(),
    val previous: Measurement? = null,
    val morningWeightKg: Double? = null,
    val doubleCheck: DoubleCheckPrompt? = null,
    val photoPresent: Map<PhotoPose, Boolean> = emptyMap(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
    val dayKey: String = LocalDate.now().toString(),
) {
    val step get() = CheckInSteps.getOrNull(stepIndex)
    val isLastStep get() = stepIndex >= CheckInSteps.lastIndex
}

class CheckInViewModel(
    private val uid: String,
    private val appContext: android.content.Context,
    private val measurementRepository: MeasurementRepository,
    private val dayRepository: DayRepository,
    private val profileRepository: ProfileRepository,
    private val photoStore: PhotoStore,
    private val dayKey: String = LocalDate.now().toString(),
) : ViewModel() {

    private val _ui = MutableStateFlow(CheckInUi(dayKey = dayKey))
    val ui: StateFlow<CheckInUi> = _ui.asStateFlow()

    val profile: StateFlow<Profile> = profileRepository.observe(uid)
        .catch { Log.e(TAG, "Check-in profile failed", it); emit(Profile()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Profile())

    init {
        viewModelScope.launch {
            try {
                val all = measurementRepository.observeAll(uid).first()
                val previous = all.filter { it.date < dayKey }.maxByOrNull { it.date }
                val day = dayRepository.getDay(uid, dayKey)
                refreshPhotoFlags()
                _ui.update {
                    it.copy(
                        previous = previous,
                        morningWeightKg = day?.morningWeight?.kg,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Check-in load failed", e)
            }
        }
    }

    fun dismissProtocol() = _ui.update { it.copy(showProtocol = false) }

    fun setDraft(siteKey: String, text: String) {
        val filtered = text.filter { it.isDigit() || it == '.' }
        _ui.update { it.copy(draft = it.draft + (siteKey to filtered)) }
    }

    fun skipStep() {
        advancePastDoubleCheck()
    }

    fun nextFromStep() {
        val state = _ui.value
        val step = state.step ?: return
        val pending = mutableListOf<Pair<BodySite, Double>>()
        for (site in step.sites) {
            val raw = state.draft[site.key]?.toDoubleOrNull()
            if (raw != null && raw > 0) {
                pending += site to raw
            }
        }
        for ((site, value) in pending) {
            val prev = state.previous?.value(site)
            if (needsDoubleCheck(value, prev) && state.doubleCheck == null) {
                _ui.update {
                    it.copy(doubleCheck = DoubleCheckPrompt(site, value, prev!!))
                }
                return
            }
        }
        commitPendingAndAdvance(pending)
    }

    fun confirmDoubleCheckKeep() {
        val prompt = _ui.value.doubleCheck ?: return
        val step = _ui.value.step ?: return
        val pending = step.sites.mapNotNull { site ->
            val raw = if (site == prompt.site) {
                prompt.newValue
            } else {
                _ui.value.draft[site.key]?.toDoubleOrNull()
            }
            if (raw != null && raw > 0) site to raw else null
        }
        _ui.update { it.copy(doubleCheck = null) }
        commitPendingAndAdvance(pending)
    }

    fun confirmDoubleCheckEdit() {
        _ui.update { it.copy(doubleCheck = null) }
    }

    fun cameraCaptureFile(): File = photoStore.cameraCaptureFile()

    fun savePhotoFromUri(pose: PhotoPose, uri: Uri) {
        viewModelScope.launch {
            photoStore.saveFromUri(dayKey, pose, uri)
            refreshPhotoFlags()
        }
    }

    fun savePhotoFromFile(pose: PhotoPose, file: File) {
        viewModelScope.launch {
            photoStore.saveFromFile(dayKey, pose, file)
            file.delete()
            refreshPhotoFlags()
        }
    }

    fun skipPhotosAndSave() = save()

    fun finishPhotosAndSave() = save()

    private fun refreshPhotoFlags() {
        _ui.update {
            it.copy(
                photoPresent = PhotoPose.entries.associateWith { pose ->
                    photoStore.exists(dayKey, pose)
                },
            )
        }
    }

    private fun commitPendingAndAdvance(pending: List<Pair<BodySite, Double>>) {
        _ui.update { state ->
            state.copy(
                values = state.values + pending.associate { it.first.key to it.second },
                doubleCheck = null,
            )
        }
        advancePastDoubleCheck()
    }

    private fun advancePastDoubleCheck() {
        val state = _ui.value
        if (state.isLastStep) {
            _ui.update { it.copy(showPhotos = true, draft = emptyMap()) }
        } else {
            _ui.update { it.copy(stepIndex = it.stepIndex + 1, draft = emptyMap()) }
        }
    }

    private fun save() {
        viewModelScope.launch {
            _ui.update { it.copy(saving = true, error = null) }
            try {
                measurementRepository.save(
                    uid = uid,
                    dateKey = dayKey,
                    sites = _ui.value.values,
                    morningWeightKg = _ui.value.morningWeightKg,
                )
                val profile = profile.value
                val all = measurementRepository.fetchAll(uid)
                val last = all.maxByOrNull { it.date }?.date?.let { LocalDate.parse(it) }
                CheckInReminderScheduler.sync(
                    appContext,
                    lastCheckInDate = last,
                    intervalDays = profile.checkInIntervalDays,
                    morningTimeHHmm = profile.reminders.morningWeight,
                )
                _ui.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Check-in save failed", e)
                _ui.update { it.copy(saving = false, error = "Couldn't save — try again") }
            }
        }
    }

    companion object {
        private const val TAG = "Vital"

        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CheckInViewModel(
                    uid = uid,
                    appContext = container.appContext,
                    measurementRepository = container.measurementRepository,
                    dayRepository = container.dayRepository,
                    profileRepository = container.profileRepository,
                    photoStore = container.photoStore,
                )
            }
        }
    }
}
