package com.wishbell.app.ui.wishes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wishbell.app.ui.common.EmptyState
import com.wishbell.app.ui.common.EventCard

@Composable
fun WishesScreen(
    viewModel: WishesViewModel,
    onOpenCelebration: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold { padding ->
        if (state.events.isEmpty() && !state.isLoading) {
            EmptyState(
                message = "Add an event first, then come back here to send a wish.",
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        "Send a Wish",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(state.events, key = { it.id }) { event ->
                    EventCard(event = event, onClick = { onOpenCelebration(event.id) })
                }
            }
        }
    }
}
