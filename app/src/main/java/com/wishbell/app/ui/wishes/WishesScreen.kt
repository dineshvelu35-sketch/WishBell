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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.ui.common.EmptyState
import com.wishbell.app.ui.common.EventCard

@Composable
fun WishesScreen(
    viewModel: WishesViewModel,
    onOpenCelebration: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
        if (state.events.isEmpty() && !state.isLoading) {
            EmptyState(
                message = stringResource(R.string.wishes_empty),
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
                        stringResource(R.string.wishes_title),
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
