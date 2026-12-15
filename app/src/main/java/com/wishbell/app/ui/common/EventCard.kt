package com.wishbell.app.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wishbell.app.R

@Composable
fun EventCard(
    event: EventUi,
    onClick: () -> Unit,
    onToggleFavourite: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val openLabel = stringResource(R.string.cd_open_event, event.name)
    val cardDescription = stringResource(R.string.cd_event_card, event.name, countdownLabel(event.daysLeft))
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = openLabel) { onClick() }
            .semantics { contentDescription = cardDescription },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EventAvatar(
                photoPath = event.photoPath,
                categoryColor = event.categoryColor,
                fallbackIcon = iconForEventType(event.type)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(event.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                val turningSuffix = stringResource(R.string.event_card_turning_suffix)
                val subtitle = buildString {
                    append(event.categoryName)
                    event.ageOrYearNumber?.let { append(turningSuffix.format(it)) }
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 4.dp))
                CountdownBadge(event.daysLeft)
            }
            if (onToggleFavourite != null) {
                val favouriteDescription = if (event.isFavourite) stringResource(R.string.cd_favourite_remove) else stringResource(R.string.cd_favourite_add)
                IconButton(onClick = onToggleFavourite, modifier = Modifier.semantics {
                    contentDescription = favouriteDescription
                }) {
                    Icon(
                        imageVector = if (event.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = if (event.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
