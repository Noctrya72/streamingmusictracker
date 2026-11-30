
package fr.alessio.amazonmusicstats.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import fr.alessio.amazonmusicstats.data.local.ArtistListeningStat
import fr.alessio.amazonmusicstats.data.local.ListenEntity
import fr.alessio.amazonmusicstats.data.local.TrackListeningStat
import fr.alessio.amazonmusicstats.data.repository.ListenRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ListeningPeriod {
    DAY,
    WEEK,
    MONTH,
    YEAR
}

data class DashboardUiState(
    val totalListeningTimeMs: Long = 0L,
    val listenCount: Int = 0,
    val topArtists: List<ArtistListeningStat> = emptyList(),
    val topTracks: List<TrackListeningStat> = emptyList(),
    val recentListens: List<ListenEntity> = emptyList()
)

class DashboardViewModel(
    private val repository: ListenRepository
) : ViewModel() {

    private val today = LocalDate.now()

    private val _selectedPeriod =
        MutableStateFlow(ListeningPeriod.DAY)

    val selectedPeriod: StateFlow<ListeningPeriod> =
        _selectedPeriod.asStateFlow()

    private val _selectedDate =
        MutableStateFlow(today)

    val selectedDate: StateFlow<LocalDate> =
        _selectedDate.asStateFlow()

    private val oldestAllowedDate = today.minusYears(2)

    fun selectPeriod(period: ListeningPeriod) {
        _selectedPeriod.value = period
        _selectedDate.value = today
    }

    fun previousPeriod() {
        val current = _selectedDate.value
        val period = _selectedPeriod.value

        val previous = when (period) {
            ListeningPeriod.DAY -> current.minusDays(1)
            ListeningPeriod.WEEK -> current.minusWeeks(1)
            ListeningPeriod.MONTH -> current.minusMonths(1)
            ListeningPeriod.YEAR -> current.minusYears(1)
        }

        val previousStart = getPeriodStart(previous, period)

        if (!previousStart.isBefore(oldestAllowedDate)) {
            _selectedDate.value = previous
        }
    }

    fun nextPeriod() {
        val current = _selectedDate.value
        val period = _selectedPeriod.value

        val next = when (period) {
            ListeningPeriod.DAY -> current.plusDays(1)
            ListeningPeriod.WEEK -> current.plusWeeks(1)
            ListeningPeriod.MONTH -> current.plusMonths(1)
            ListeningPeriod.YEAR -> current.plusYears(1)
        }

        if (!next.isAfter(today)) {
            _selectedDate.value = next
        }
    }

    fun canGoPrevious(): Boolean {
        val current = _selectedDate.value
        val period = _selectedPeriod.value

        val previous = when (period) {
            ListeningPeriod.DAY -> current.minusDays(1)
            ListeningPeriod.WEEK -> current.minusWeeks(1)
            ListeningPeriod.MONTH -> current.minusMonths(1)
            ListeningPeriod.YEAR -> current.minusYears(1)
        }

        return !getPeriodStart(previous, period)
            .isBefore(oldestAllowedDate)
    }

    fun canGoNext(): Boolean {
        return when (_selectedPeriod.value) {
            ListeningPeriod.DAY -> !_selectedDate.value.isEqual(today)
            ListeningPeriod.WEEK ->
                getPeriodStart(_selectedDate.value, ListeningPeriod.WEEK)
                    .plusWeeks(1).isBefore(today.plusDays(1))
            ListeningPeriod.MONTH ->
                getPeriodStart(_selectedDate.value, ListeningPeriod.MONTH)
                    .plusMonths(1).isBefore(today.plusDays(1))
            ListeningPeriod.YEAR ->
                getPeriodStart(_selectedDate.value, ListeningPeriod.YEAR)
                    .plusYears(1).isBefore(today.plusDays(1))
        }
    }

    fun getPeriodLabel(): String {
        val date = _selectedDate.value

        return when (_selectedPeriod.value) {
            ListeningPeriod.DAY -> {
                when (date) {
                    today -> "Aujourd'hui"
                    today.minusDays(1) -> "Hier"
                    else -> date.format(
                        DateTimeFormatter.ofPattern(
                            "EEEE d MMMM yyyy",
                            Locale.FRANCE
                        )
                    )
                }
            }

            ListeningPeriod.WEEK -> {
                val start = getPeriodStart(date, ListeningPeriod.WEEK)
                val end = start.plusDays(6)

                "${start.format(DateTimeFormatter.ofPattern("d MMM", Locale.FRANCE))} – " +
                        end.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRANCE))
            }

            ListeningPeriod.MONTH -> {
                date.format(
                    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRANCE)
                )
            }

            ListeningPeriod.YEAR -> date.year.toString()
        }.replaceFirstChar { it.uppercase(Locale.FRANCE) }
    }

    private fun getPeriodStart(
        date: LocalDate,
        period: ListeningPeriod
    ): LocalDate {
        return when (period) {
            ListeningPeriod.DAY -> date
            ListeningPeriod.WEEK ->
                date.with(DayOfWeek.MONDAY)
            ListeningPeriod.MONTH ->
                date.withDayOfMonth(1)
            ListeningPeriod.YEAR ->
                date.withDayOfYear(1)
        }
    }

    private fun getPeriodBounds(
        date: LocalDate,
        period: ListeningPeriod
    ): Pair<Long, Long> {
        val startDate = getPeriodStart(date, period)

        val endDate = when (period) {
            ListeningPeriod.DAY -> startDate.plusDays(1)
            ListeningPeriod.WEEK -> startDate.plusWeeks(1)
            ListeningPeriod.MONTH -> startDate.plusMonths(1)
            ListeningPeriod.YEAR -> startDate.plusYears(1)
        }

        val zone = ZoneId.systemDefault()

        val start = startDate
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        val end = endDate
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        return start to end
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val dashboardState: StateFlow<DashboardUiState> =
        combine(selectedPeriod, selectedDate) { period, date ->
            getPeriodBounds(date, period)
        }.flatMapLatest { (start, end) ->
            combine(
                repository.observeTotalListeningTime(start, end),
                repository.observeListenCount(start, end),
                repository.observeTopArtists(start, end),
                repository.observeTopTracks(start, end),
                repository.observeListensInPeriod(start, end, 50)
            ) { total, count, artists, tracks, recent ->
                DashboardUiState(
                    totalListeningTimeMs = total,
                    listenCount = count,
                    topArtists = artists,
                    topTracks = tracks,
                    recentListens = recent
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardUiState()
        )
}

class DashboardViewModelFactory(
    private val repository: ListenRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(repository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
