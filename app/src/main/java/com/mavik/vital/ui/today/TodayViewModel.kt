package com.mavik.vital.ui.today

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Timestamp
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.DayRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val uid: String,
    private val dayRepository: DayRepository,
) : ViewModel() {

    private val _dayKey = MutableStateFlow(LocalDate.now().toString())
    val dayKey: StateFlow<String> = _dayKey.asStateFlow()

    val dayData: StateFlow<DayData?> = _dayKey
        .flatMapLatest { key -> dayRepository.observeDay(uid, key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var pendingWaterMl: Int = 0
    private var pendingWaterAt: Timestamp? = null

    fun previousDay() = shift(-1)
    fun nextDay() = shift(1)

    fun goToDate(date: LocalDate) {
        _dayKey.value = date.toString()
    }

    private fun shift(days: Long) {
        _dayKey.value = LocalDate.parse(_dayKey.value).plusDays(days).toString()
    }

    fun setWeight(session: String, kg: Double) {
        write { dayRepository.setWeight(uid, _dayKey.value, session, kg) }
    }

    fun addBpReading(session: String, sys: Int, dia: Int, pulse: Int) {
        write { dayRepository.addBpReading(uid, _dayKey.value, session, sys, dia, pulse) }
    }

    fun setSteps(count: Int) {
        write { dayRepository.setSteps(uid, _dayKey.value, count) }
    }

    fun setScreenTime(minutes: Int) {
        write { dayRepository.setScreenTime(uid, _dayKey.value, minutes) }
    }

    fun addWater(ml: Int) {
        val at = Timestamp.now()
        pendingWaterMl = ml
        pendingWaterAt = at
        write { dayRepository.addWater(uid, _dayKey.value, ml, at) }
    }

    fun undoLastWater() {
        val at = pendingWaterAt ?: return
        write { dayRepository.removeWater(uid, _dayKey.value, pendingWaterMl, at) }
        pendingWaterAt = null
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Vital", "Day write failed", e)
            }
        }
    }

    companion object {
        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { TodayViewModel(uid, container.dayRepository) }
        }
    }
}
