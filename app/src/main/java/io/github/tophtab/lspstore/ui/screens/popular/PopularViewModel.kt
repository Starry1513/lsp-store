package io.github.tophtab.lspstore.ui.screens.popular

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tophtab.lspstore.data.popular.PopularMetric
import io.github.tophtab.lspstore.data.popular.PopularPeriod
import io.github.tophtab.lspstore.data.popular.PopularRanking
import io.github.tophtab.lspstore.di.AppContainer
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PopularUiState(
    val period: PopularPeriod = PopularPeriod.WEEK,
    val metric: PopularMetric = PopularMetric.DOWNLOADS,
    val loading: Boolean = true,
    val ranking: PopularRanking? = null,
    val error: String? = null,
)

class PopularViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(PopularUiState())
    val state = _state.asStateFlow()
    private var job: Job? = null

    init {
        load(PopularPeriod.WEEK, PopularMetric.DOWNLOADS, force = false)
    }

    fun select(period: PopularPeriod) {
        val cur = _state.value
        if (period == cur.period && cur.ranking != null && cur.ranking.metric == cur.metric) return
        load(period, cur.metric, force = false)
    }

    fun selectMetric(metric: PopularMetric) {
        val cur = _state.value
        if (metric == cur.metric && cur.ranking != null && cur.ranking.period == cur.period) return
        load(cur.period, metric, force = false)
    }

    fun refresh() = load(_state.value.period, _state.value.metric, force = true)

    private fun load(period: PopularPeriod, metric: PopularMetric, force: Boolean) {
        job?.cancel()
        _state.update { it.copy(period = period, metric = metric, loading = true, error = null) }
        job = viewModelScope.launch {
            try {
                val ranking = container.popularRepository.ranking(period, metric, forceRefresh = force)
                _state.update { it.copy(loading = false, ranking = ranking) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { PopularViewModel(container) }
        }
    }
}
