package com.wishbell.app.ui.celebration

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.wishbell.app.R
import com.wishbell.app.ui.common.iconForEventType
import com.wishbell.app.ui.common.rememberEventBitmap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CelebrationScreen(
    viewModel: CelebrationViewModel,
    eventId: Long,
    focusWish: Boolean,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    LaunchedEffect(eventId) { viewModel.load(eventId) }
    val state by viewModel.state.collectAsState()
    var showWishSheet by remember(eventId) { mutableStateOf(focusWish) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading || state.notFound || state.event == null) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                Text(
                    if (state.notFound) stringResource(R.string.celebration_not_found) else "",
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            val event = state.event!!
            val bitmap = rememberEventBitmap(event.photoPath)

            Box(modifier = Modifier.fillMaxSize()) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(event.categoryColor.copy(alpha = 0.55f), Color.Black)))
                    ) {
                        Icon(
                            iconForEventType(event.type),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.align(Alignment.Center).padding(48.dp)
                        )
                    }
                }

                // Dark gradient overlay for legible text, per reference design.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to Color.Black.copy(alpha = 0.25f),
                                    1.0f to Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier.fillMaxWidth().systemBarsPadding().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                    IconButton(onClick = { onEdit(event.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.cd_edit), tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .systemBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (event.isToday) stringResource(R.string.celebration_today_banner) else pluralStringResource(R.plurals.celebration_days_left, event.daysLeft, event.daysLeft),
                        style = MaterialTheme.typography.labelLarge,
                        // Fixed light accent rather than the theme's primary:
                        // this scrim is always dark regardless of light/dark
                        // app theme, so the eyebrow text needs guaranteed
                        // contrast against it either way.
                        color = Color(0xFFBEE9EF)
                    )
                    Text(
                        text = event.name,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.celebration_tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Button(
                        onClick = { showWishSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Text(stringResource(R.string.action_send_wish))
                    }
                }
            }
        }
    }

    if (showWishSheet && state.event != null) {
        ModalBottomSheet(onDismissRequest = { showWishSheet = false }) {
            Text(
                stringResource(R.string.wishes_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyColumn(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                items(state.wishes) { wish ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(wish, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = { clipboard.setText(AnnotatedString(wish)) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy))
                                }
                                IconButton(onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, wish)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.action_send_wish)))
                                }) {
                                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_share))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
