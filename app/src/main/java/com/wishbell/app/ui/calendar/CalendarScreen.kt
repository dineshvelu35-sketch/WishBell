package com.wishbell.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.ui.common.EmptyState
import com.wishbell.app.ui.common.EventCard
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onEventClick: (Long) -> Unit,
    onAddEvent: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    // Derived from the live Compose configuration (not Locale.getDefault())
    // so month/weekday names update immediately and correctly when the
    // in-app language changes, regardless of how the per-app locale API
    // tracks the JVM-wide default elsewhere.
    val locale = LocalConfiguration.current.locales[0]

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddEvent) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_event)) }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::goToPreviousMonth) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.cd_previous_month))
                }
                Text(
                    "${state.month.month.getDisplayName(TextStyle.FULL, locale)} ${state.month.year}",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = viewModel::goToNextMonth) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.cd_next_month))
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                // Sunday-first narrow weekday initials, correctly localized
                // (previously hardcoded English S/M/T/W/T/F/S regardless of
                // app language).
                val weekdays = remember(locale) {
                    val sunday = DayOfWeek.SUNDAY
                    (0..6).map { offset -> sunday.plus(offset.toLong()).getDisplayName(TextStyle.NARROW, locale) }
                }
                weekdays.forEach { label ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                items(state.days, key = { it.date.toString() }) { day ->
                    val isSelected = day.date == state.selectedDate
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clickable { viewModel.selectDate(day.date) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    !day.inCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        if (day.hasEvents) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 44.dp)
                                    .size(5.dp)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            if (state.selectedDayEvents.isEmpty()) {
                EmptyState(
                    message = stringResource(R.string.calendar_empty_day),
                    modifier = Modifier.fillMaxSize().padding(32.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.selectedDayEvents, key = { it.id }) { event ->
                        EventCard(event = event, onClick = { onEventClick(event.id) })
                    }
                }
            }
        }
    }
}
