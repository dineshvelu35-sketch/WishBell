package com.wishbell.app.ui.common

import androidx.compose.ui.graphics.Color
import com.wishbell.app.data.db.CategoryEntity
import com.wishbell.app.data.db.EventEntity
import com.wishbell.app.data.model.EventType
import com.wishbell.app.domain.DateCalculations
import java.time.LocalDate

/** Flat, screen-ready projection of an [EventEntity] plus its resolved
 * category — every list/grid screen renders from this instead of re-deriving
 * date math and category lookups in the UI layer. */
data class EventUi(
    val id: Long,
    val name: String,
    val type: EventType,
    val photoPath: String?,
    val categoryName: String,
    val categoryColor: Color,
    val categoryIconKey: String,
    val daysLeft: Int,
    val isToday: Boolean,
    val ageOrYearNumber: Int?,
    val notes: String?,
    val giftIdeas: String?,
    val isFavourite: Boolean
)

fun EventEntity.toUi(category: CategoryEntity?, today: LocalDate = LocalDate.now()): EventUi {
    val days = DateCalculations.daysUntil(this, today) ?: Int.MAX_VALUE
    return EventUi(
        id = id,
        name = name,
        type = type,
        photoPath = photoPath,
        categoryName = category?.name ?: "Other",
        categoryColor = parseHexColor(category?.colorHex ?: "#507F88"),
        categoryIconKey = category?.iconKey ?: "default",
        daysLeft = days,
        isToday = days == 0,
        ageOrYearNumber = DateCalculations.upcomingAgeOrYearNumber(this, today),
        notes = notes,
        giftIdeas = giftIdeas,
        isFavourite = isFavourite
    )
}

fun parseHexColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF507F88))
