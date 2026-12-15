package com.wishbell.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.wishbell.app.MainActivity
import com.wishbell.app.R
import com.wishbell.app.WishBellApp
import com.wishbell.app.domain.DateCalculations
import java.time.LocalDate

/**
 * A small home-screen widget showing the single soonest upcoming event and
 * how many days remain. Reads straight from Room via the app's existing
 * repository — no separate widget-only data path to keep in sync.
 */
class CountdownWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = WishBellApp.from(context)
        val events = app.container.eventRepository.getAllEventsOnce()
        val today = LocalDate.now()

        val next = events
            .mapNotNull { event -> DateCalculations.daysUntil(event, today)?.let { event to it } }
            .minByOrNull { it.second }

        provideContent {
            WidgetContent(context, next)
        }
    }

    @Composable
    private fun WidgetContent(context: Context, next: Pair<com.wishbell.app.data.db.EventEntity, Int>?) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(R.color.widget_background))
                .padding(12.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            if (next == null) {
                Text(
                    text = context.getString(R.string.widget_no_events),
                    style = TextStyle(fontSize = 13.sp, color = ColorProvider(R.color.widget_on_background))
                )
            } else {
                val (event, days) = next
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_notification_bell),
                        contentDescription = null,
                        modifier = GlanceModifier.size(20.dp)
                    )
                }
                Text(
                    text = event.name,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(R.color.widget_on_background)
                    )
                )
                Text(
                    text = if (days == 0) context.getString(R.string.widget_today) else context.resources.getQuantityString(R.plurals.widget_days_to_go, days, days),
                    style = TextStyle(fontSize = 13.sp, color = ColorProvider(R.color.widget_accent))
                )
            }
        }
    }
}

class CountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownWidget()
}
