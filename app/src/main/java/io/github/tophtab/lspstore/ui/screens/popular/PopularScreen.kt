package io.github.tophtab.lspstore.ui.screens.popular

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.tophtab.lspstore.R
import io.github.tophtab.lspstore.data.popular.PopularEntry
import io.github.tophtab.lspstore.data.popular.PopularMetric
import io.github.tophtab.lspstore.data.popular.PopularPeriod
import io.github.tophtab.lspstore.ui.LocalAppContainer
import io.github.tophtab.lspstore.ui.components.ModuleAvatar
import io.github.tophtab.lspstore.ui.design.KomiButton
import io.github.tophtab.lspstore.ui.design.KomiButtonVariant
import io.github.tophtab.lspstore.ui.design.KomiConstrainedContent
import io.github.tophtab.lspstore.ui.design.KomiEmpty
import io.github.tophtab.lspstore.ui.design.KomiError
import io.github.tophtab.lspstore.ui.design.KomiLoading
import io.github.tophtab.lspstore.ui.design.KomiSegment
import io.github.tophtab.lspstore.ui.design.KomiSegmented
import io.github.tophtab.lspstore.ui.design.KomiText
import io.github.tophtab.lspstore.ui.design.KomiTopBar
import io.github.tophtab.lspstore.ui.theme.KomiTextRole
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PopularScreen(
    onBack: () -> Unit,
    onOpenModule: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: PopularViewModel = viewModel(factory = PopularViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    val periods = PopularPeriod.entries
    val metrics = PopularMetric.entries
    val metricLabels = listOf(
        stringResource(R.string.popular_metric_downloads),
        stringResource(R.string.popular_metric_stars),
    )
    val labels = listOf(
        stringResource(R.string.popular_day),
        stringResource(R.string.popular_week),
        stringResource(R.string.popular_month),
        stringResource(R.string.popular_year),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KomiTopBar(
                title = stringResource(R.string.popular_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
                actions = {
                    KomiButton(
                        onClick = viewModel::refresh,
                        label = stringResource(R.string.popular_refresh),
                        variant = KomiButtonVariant.Text,
                        enabled = !state.loading,
                    )
                },
            )
        },
    ) { innerPadding ->
        KomiConstrainedContent(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                KomiSegmented(
                    segments = metricLabels.map { KomiSegment(it) },
                    selectedIndex = metrics.indexOf(state.metric),
                    onSelect = { viewModel.selectMetric(metrics[it]) },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 4.dp),
                )
                KomiSegmented(
                    segments = labels.map { KomiSegment(it) },
                    selectedIndex = periods.indexOf(state.period),
                    onSelect = { viewModel.select(periods[it]) },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 8.dp),
                )
                val ranking = state.ranking
                if (ranking != null && ranking.period == state.period && ranking.metric == state.metric) {
                    val updatedAt = ranking.fetchedAt.atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    val detail = when (ranking.metric) {
                        PopularMetric.DOWNLOADS -> ranking.baselineDay?.let {
                            stringResource(R.string.popular_exact, it.format(DateTimeFormatter.ISO_LOCAL_DATE))
                        } ?: stringResource(R.string.popular_estimated)
                        PopularMetric.STARS -> ranking.baselineDay?.let {
                            stringResource(R.string.popular_stars_exact, it.format(DateTimeFormatter.ISO_LOCAL_DATE))
                        } ?: stringResource(R.string.popular_stars_estimated)
                    }
                    val note = stringResource(R.string.popular_as_of, updatedAt) + "  " + detail
                    KomiText(
                        text = note,
                        role = KomiTextRole.Body,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp),
                    )
                }
                when {
                    state.loading && (ranking == null || ranking.period != state.period || ranking.metric != state.metric) -> KomiLoading()
                    state.error != null && ranking == null -> KomiError(
                        message = state.error.orEmpty(),
                        onRetry = viewModel::refresh,
                    )
                    ranking == null || ranking.entries.isEmpty() -> KomiEmpty(stringResource(R.string.popular_empty))
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        itemsIndexed(ranking.entries, key = { _, e -> e.module.packageName }) { index, entry ->
                            PopularRow(index + 1, entry, ranking.metric, onClick = { onOpenModule(entry.module.packageName) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularRow(rank: Int, entry: PopularEntry, metric: PopularMetric, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KomiText(
            text = rank.toString(),
            role = KomiTextRole.Stamp,
            textAlign = TextAlign.Center,
            color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp),
        )
        ModuleAvatar(entry.module, size = 40)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            KomiText(
                text = entry.module.title,
                role = KomiTextRole.Body,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            KomiText(
                text = entry.module.summary ?: entry.module.packageName,
                role = KomiTextRole.Body,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            if (metric == PopularMetric.STARS) {
                val starVal = (entry.starsGained ?: entry.module.stars).toLong()
                KomiText(
                    text = if (entry.exact) "★ +" + compact(starVal) else "★ " + compact(starVal) + "*",
                    role = KomiTextRole.Mono,
                    fontSize = 13.sp,
                )
                KomiText(
                    text = "★ " + compact(entry.module.stars.toLong()) + (if (entry.downloads > 0) " · ↓ " + compact(entry.downloads) else ""),
                    role = KomiTextRole.Mono,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                KomiText(
                    text = "↓ " + compact(entry.downloads) + if (entry.exact) "" else "*",
                    role = KomiTextRole.Mono,
                    fontSize = 13.sp,
                )
                KomiText(
                    text = "★ " + entry.module.stars + (entry.starsGained?.takeIf { it > 0 }?.let { " +$it" } ?: ""),
                    role = KomiTextRole.Mono,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun compact(n: Long): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0)
    n >= 10_000 -> String.format(java.util.Locale.ROOT, "%.0fk", n / 1_000.0)
    n >= 1_000 -> String.format(java.util.Locale.ROOT, "%.1fk", n / 1_000.0)
    else -> n.toString()
}
