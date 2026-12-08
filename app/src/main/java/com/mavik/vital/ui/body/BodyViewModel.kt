package com.mavik.vital.ui.body

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.ai.AiPrefs
import com.mavik.vital.data.ai.AiProviderSettings
import com.mavik.vital.data.ai.BodyAnalysisRunner
import com.mavik.vital.data.analyses.AnalysisRepository
import com.mavik.vital.data.analyses.BodyAnalysis
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.measurements.Measurement
import com.mavik.vital.data.measurements.MeasurementRepository
import com.mavik.vital.data.photos.PhotoPose
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.domain.ai.AiResult
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.domain.body.BodyTableRow
import com.mavik.vital.domain.body.BodyTableRows
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.domain.body.checkInDueStatus
import com.mavik.vital.domain.body.formatChangeCm
import com.mavik.vital.domain.body.formatLeftRightDiff
import com.mavik.vital.domain.body.leftRightDiffCm
import com.mavik.vital.domain.body.morningWeight7DayAverage
import com.mavik.vital.domain.body.nearestCheckInDaysAgo
import com.mavik.vital.domain.body.siteChangeCm
import com.mavik.vital.domain.body.totalSitesCm
import com.mavik.vital.domain.body.tummyToHeightRatio
import com.mavik.vital.domain.insights.DatedValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SiteChangeCell(
    val latest: Double?,
    val vsPrevious: String?,
    val vs90d: String?,
    val vsFirst: String?,
)

data class BodyRowUi(
    val row: BodyTableRow,
    val left: SiteChangeCell,
    val right: SiteChangeCell?,
    val leftRightLabel: String?,
)

data class BodyUi(
    val measurements: List<Measurement> = emptyList(),
    val rows: List<BodyRowUi> = emptyList(),
    val totalCm: Double? = null,
    val tummyRatio: Double? = null,
    val weight7dAvg: Double? = null,
    val latestDate: String? = null,
    val selectedSite: BodySite? = null,
    val siteTrend: List<DatedValue> = emptyList(),
    val due: CheckInDueStatus = CheckInDueStatus.FirstDue,
    val intervalDays: Int = 15,
    val photoDates: List<String> = emptyList(),
    val photoTick: Long = 0L,
    val analyses: List<BodyAnalysis> = emptyList(),
    val latestAnalysis: BodyAnalysis? = null,
    val selectedAnalysisDate: String? = null,
    val aiSettings: AiProviderSettings = AiProviderSettings(),
    val includePhotos: Boolean = false,
    val analysing: Boolean = false,
    val analyseError: String? = null,
    val showPrivacyDialog: Boolean = false,
    val showReanalyseConfirm: Boolean = false,
)

class BodyViewModel(
    private val uid: String,
    private val measurementRepository: MeasurementRepository,
    private val dayRepository: DayRepository,
    private val profileRepository: ProfileRepository,
    private val analysisRepository: AnalysisRepository,
    private val aiPrefs: AiPrefs,
    private val photoStore: PhotoStore,
    private val bodyAnalysisRunner: BodyAnalysisRunner,
) : ViewModel() {

    private val measurements: StateFlow<List<Measurement>> = measurementRepository.observeAll(uid)
        .catch { Log.e(TAG, "Body measurements failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val profile: StateFlow<Profile> = profileRepository.observe(uid)
        .catch { Log.e(TAG, "Body profile failed", it); emit(Profile()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Profile())

    private val days: StateFlow<List<DayData>> = dayRepository.observeAllDays(uid)
        .catch { Log.e(TAG, "Body days failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val analyses: StateFlow<List<BodyAnalysis>> = analysisRepository.observeAll(uid)
        .catch { Log.e(TAG, "Body analyses failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val aiSettings: StateFlow<AiProviderSettings> = aiPrefs.settings
        .catch { Log.e(TAG, "AI prefs failed", it); emit(AiProviderSettings()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AiProviderSettings())

    private val selectedSite = MutableStateFlow<BodySite?>(null)
    private val photoTick = MutableStateFlow(0L)
    private val analyseState = MutableStateFlow(AnalyseUi())

    private data class AnalyseUi(
        val analysing: Boolean = false,
        val error: String? = null,
        val showPrivacy: Boolean = false,
        val showReanalyse: Boolean = false,
        val selectedAnalysisDate: String? = null,
    )

    val ui: StateFlow<BodyUi> = combine(
        combine(measurements, profile, days, selectedSite) { m, p, d, s -> Quad(m, p, d, s) },
        combine(analyses, aiSettings, photoTick, analyseState) { a, ai, tick, an -> Quad(a, ai, tick, an) },
    ) { left, right ->
        buildUi(left.a, left.b, left.c, left.d, right.a, right.b, right.c, right.d)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodyUi())

    fun selectSite(site: BodySite?) {
        selectedSite.value = site
    }

    fun setIncludePhotos(value: Boolean) {
        viewModelScope.launch { aiPrefs.setIncludePhotosPreference(value) }
    }

    fun selectAnalysis(date: String) {
        analyseState.update { it.copy(selectedAnalysisDate = date) }
    }

    fun requestAnalyse() {
        val settings = aiSettings.value
        val host = settings.host
        if (host != null && host !in settings.trustedHosts) {
            analyseState.update { it.copy(showPrivacy = true, error = null) }
            return
        }
        runAnalyse()
    }

    fun confirmPrivacy() {
        viewModelScope.launch {
            aiSettings.value.host?.let { aiPrefs.trustHost(it) }
            analyseState.update { it.copy(showPrivacy = false) }
            runAnalyse()
        }
    }

    fun cancelPrivacy() = analyseState.update { it.copy(showPrivacy = false) }

    fun askReanalyse() = analyseState.update { it.copy(showReanalyse = true) }

    fun dismissReanalyse() = analyseState.update { it.copy(showReanalyse = false) }

    fun deletePhoto(date: String, pose: PhotoPose) {
        viewModelScope.launch {
            photoStore.delete(date, pose)
            photoTick.value = System.currentTimeMillis()
        }
    }

    fun refreshPhotos() {
        photoTick.value = System.currentTimeMillis()
    }

    private fun runAnalyse() {
        viewModelScope.launch {
            analyseState.update { it.copy(analysing = true, error = null, showReanalyse = false) }
            try {
                when (
                    val result = bodyAnalysisRunner.analyse(
                        uid = uid,
                        includePhotos = aiSettings.value.includePhotosPreference &&
                            aiSettings.value.supportsImages != false,
                    )
                ) {
                    is AiResult.Ok -> analyseState.update {
                        it.copy(
                            analysing = false,
                            selectedAnalysisDate = result.value.checkInDate,
                        )
                    }
                    is AiResult.Err -> analyseState.update {
                        it.copy(analysing = false, error = result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analyse failed", e)
                analyseState.update {
                    it.copy(analysing = false, error = "Something went wrong — try again")
                }
            }
        }
    }

    private fun buildUi(
        list: List<Measurement>,
        profile: Profile,
        days: List<DayData>,
        selected: BodySite?,
        analyses: List<BodyAnalysis>,
        ai: AiProviderSettings,
        tick: Long,
        analyse: AnalyseUi,
    ): BodyUi {
        val lastDate = list.lastOrNull()?.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val due = checkInDueStatus(lastDate, profile.checkInIntervalDays)
        val latest = list.lastOrNull()
        val photoDates = photoStore.listDatesWithPhotos()
        val latestAnalysis = latest?.date?.let { d -> analyses.firstOrNull { it.checkInDate == d } }
            ?: analyses.firstOrNull()

        if (latest == null) {
            return BodyUi(
                measurements = list,
                due = due,
                intervalDays = profile.checkInIntervalDays,
                photoDates = photoDates,
                photoTick = tick,
                analyses = analyses,
                latestAnalysis = latestAnalysis,
                selectedAnalysisDate = analyse.selectedAnalysisDate,
                aiSettings = ai,
                includePhotos = ai.includePhotosPreference,
                analysing = analyse.analysing,
                analyseError = analyse.error,
                showPrivacyDialog = analyse.showPrivacy,
                showReanalyseConfirm = analyse.showReanalyse,
            )
        }

        val previous = list.dropLast(1).lastOrNull()
        val first = list.firstOrNull()
        val dated = list.mapNotNull { it.toDatedSites() }
        val earlier = dated.dropLast(1)
        val near90 = latest.toDatedSites()?.let { nearestCheckInDaysAgo(earlier, it.date) }

        fun cell(site: BodySite): SiteChangeCell {
            val cur = latest.value(site)
            val prev = previous?.value(site)
            val firstVal = first?.value(site)
            val ago90 = near90?.sites?.get(site.key)
            return SiteChangeCell(
                latest = cur,
                vsPrevious = formatChangeCm(siteChangeCm(cur, prev)),
                vs90d = formatChangeCm(siteChangeCm(cur, ago90)),
                vsFirst = formatChangeCm(siteChangeCm(cur, firstVal)),
            )
        }

        val rows = BodyTableRows.map { row ->
            val left = cell(row.left)
            val right = row.right?.let { cell(it) }
            val lr = row.right?.let {
                formatLeftRightDiff(leftRightDiffCm(latest.value(row.left), latest.value(it)))
            }
            BodyRowUi(row = row, left = left, right = right, leftRightLabel = lr)
        }

        val weights = days.mapNotNull { day ->
            val d = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
            val kg = day.morningWeight?.kg ?: return@mapNotNull null
            d to kg
        }.toMap()
        val latestDate = runCatching { LocalDate.parse(latest.date) }.getOrNull()

        val trend = selected?.let { site ->
            list.mapNotNull { m ->
                val v = m.value(site) ?: return@mapNotNull null
                val d = runCatching { LocalDate.parse(m.date) }.getOrNull() ?: return@mapNotNull null
                DatedValue(d, v)
            }
        }.orEmpty()

        return BodyUi(
            measurements = list,
            rows = rows,
            totalCm = totalSitesCm(latest.sites).takeIf { latest.sites.isNotEmpty() },
            tummyRatio = tummyToHeightRatio(latest.value(BodySite.TUMMY), profile.heightCm),
            weight7dAvg = latestDate?.let { morningWeight7DayAverage(it, weights) },
            latestDate = latest.date,
            selectedSite = selected,
            siteTrend = trend,
            due = due,
            intervalDays = profile.checkInIntervalDays,
            photoDates = photoDates,
            photoTick = tick,
            analyses = analyses,
            latestAnalysis = latestAnalysis,
            selectedAnalysisDate = analyse.selectedAnalysisDate ?: latestAnalysis?.checkInDate,
            aiSettings = ai,
            includePhotos = ai.includePhotosPreference,
            analysing = analyse.analysing,
            analyseError = analyse.error,
            showPrivacyDialog = analyse.showPrivacy,
            showReanalyseConfirm = analyse.showReanalyse,
        )
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        private const val TAG = "Vital"

        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BodyViewModel(
                    uid = uid,
                    measurementRepository = container.measurementRepository,
                    dayRepository = container.dayRepository,
                    profileRepository = container.profileRepository,
                    analysisRepository = container.analysisRepository,
                    aiPrefs = container.aiPrefs,
                    photoStore = container.photoStore,
                    bodyAnalysisRunner = container.bodyAnalysisRunner,
                )
            }
        }
    }
}
