package com.wishbell.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.ui.common.EmptyState
import com.wishbell.app.ui.common.EventCard

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onEventClick: (Long) -> Unit,
    onAddEvent: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddEvent) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_event))
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.totalEventCount == 0 -> EmptyState(
                    message = stringResource(R.string.home_empty),
                    modifier = Modifier.fillMaxSize().padding(32.dp)
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (state.todayEvents.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.home_section_today),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(state.todayEvents, key = { "today_${it.id}" }) { event ->
                            EventCard(event = event, onClick = { onEventClick(event.id) })
                        }
                    }
                    item {
                        Text(
                            stringResource(R.string.home_section_upcoming),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(state.upcoming, key = { "upcoming_${it.id}" }) { event ->
                        EventCard(
                            event = event,
                            onClick = { onEventClick(event.id) },
                            onToggleFavourite = { viewModel.toggleFavourite(event.id) }
                        )
                    }
                }
            }
        }
    }
}
