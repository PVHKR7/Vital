package com.mavik.vital.ui.body

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.measurements.Measurement
import com.mavik.vital.data.measurements.MeasurementRepository
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.domain.body.BodyTableRow
import com.mavik.vital.domain.body.BodyTableRows
import com.mavik.vital.domain.body.formatChangeCm
import com.mavik.vital.domain.body.formatLeftRightDiff
import com.mavik.vital.domain.body.formatOneDecimal
import com.mavik.vital.domain.body.leftRightDiffCm
import com.mavik.vital.domain.body.morningWeight7DayAverage
import com.mavik.vital.domain.body.nearestCheckInDaysAgo
import com.mavik.vital.domain.body.siteChangeCm
import com.mavik.vital.domain.body.totalSitesCm
import com.mavik.vital.domain.body.tummyToHeightRatio
import com.mavik.vital.domain.insights.DatedValue
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
)

class BodyViewModel(
    private val uid: String,
    private val measurementRepository: MeasurementRepository,
    private val dayRepository: DayRepository,
    private val profileRepository: ProfileRepository,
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

    private val selectedSite = kotlinx.coroutines.flow.MutableStateFlow<BodySite?>(null)

    val ui: StateFlow<BodyUi> = combine(measurements, profile, days, selectedSite) { list, profile, days, site ->
        buildUi(list, profile, days, site)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodyUi())

    fun selectSite(site: BodySite?) {
        selectedSite.value = site
    }

    private fun buildUi(
        list: List<Measurement>,
        profile: Profile,
        days: List<DayData>,
        selected: BodySite?,
    ): BodyUi {
        val latest = list.lastOrNull() ?: return BodyUi(measurements = list)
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
        )
    }

    companion object {
        private const val TAG = "Vital"

        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BodyViewModel(
                    uid = uid,
                    measurementRepository = container.measurementRepository,
                    dayRepository = container.dayRepository,
                    profileRepository = container.profileRepository,
                )
            }
        }
    }
}
