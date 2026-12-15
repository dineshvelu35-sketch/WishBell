package com.wishbell.app.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.ui.common.ConfirmDialog
import com.wishbell.app.ui.common.EmptyState
import com.wishbell.app.ui.common.EventCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    viewModel: EventsViewModel,
    onEventClick: (Long) -> Unit,
    onEditEvent: (Long) -> Unit,
    onAddEvent: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddEvent) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_event)) }
        }
    ) { padding ->
        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.events_search_placeholder)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                // Outlined fields have no fill by default, so with the
                // Scaffold now transparent (for the celebration background)
                // this keeps the search input itself solid and readable.
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.selectedCategoryId == null,
                        onClick = { viewModel.onCategorySelected(null) },
                        label = { Text(stringResource(R.string.events_filter_all)) }
                    )
                }
                items(state.categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = state.selectedCategoryId == category.id,
                        onClick = {
                            viewModel.onCategorySelected(if (state.selectedCategoryId == category.id) null else category.id)
                        },
                        label = { Text(category.name) }
                    )
                }
            }

            if (state.events.isEmpty() && !state.isLoading) {
                EmptyState(
                    message = if (state.query.isBlank()) stringResource(R.string.events_empty_no_filter) else stringResource(R.string.events_empty_search, state.query),
                    modifier = Modifier.fillMaxSize().padding(32.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.events, key = { it.id }) { event ->
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            EventCard(
                                event = event,
                                onClick = { onEventClick(event.id) },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onEditEvent(event.id) }) {
                                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.cd_edit_event, event.name), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { pendingDeleteId = event.id }) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_delete_event, event.name), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { id ->
        val name = state.events.find { it.id == id }?.name ?: stringResource(R.string.events_fallback_name)
        ConfirmDialog(
            title = stringResource(R.string.event_delete_title, name),
            message = stringResource(R.string.event_delete_message),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                viewModel.deleteEvent(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}
