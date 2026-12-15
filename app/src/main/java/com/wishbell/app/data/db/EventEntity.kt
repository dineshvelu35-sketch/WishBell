package com.wishbell.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wishbell.app.data.model.EventType
import com.wishbell.app.data.model.Recurrence

/**
 * A single birthday / anniversary / custom event.
 *
 * Dates are stored as plain month/day (+ optional year) rather than an epoch
 * timestamp so that recurring events are immune to timezone shifts: "June 9"
 * always means June 9 in whatever zone the device is currently in, which is
 * exactly what a birthday app's users expect.
 */
@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("eventMonth", "eventDay")]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    val name: String,
    val type: EventType,

    // Date of the occasion. eventYear is the *original* year (birth year /
    // anniversary start year); it is optional because many users don't want
    // to record an age. For a ONCE (non-recurring) custom event, eventYear
    // is mandatory and treated as the literal occurrence year.
    val eventMonth: Int,
    val eventDay: Int,
    val eventYear: Int? = null,

    val recurrence: Recurrence = Recurrence.YEARLY,

    // Reminder configuration
    val reminderDaysBefore: List<Int> = listOf(0),
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val remindersEnabled: Boolean = true,

    // Extras
    val notes: String? = null,
    val giftIdeas: String? = null,
    val isFavourite: Boolean = false,
    val categoryId: Long? = null,

    // Photo: path into this app's private storage (never a content:// URI,
    // so it survives picker revocation and backup/restore).
    val photoPath: String? = null,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),

    // Soft bookkeeping to stop duplicate notifications firing for the same
    // occurrence + offset if the device clock jumps around (DST, manual
    // time change) or both an exact alarm and the WorkManager safety-net
    // pass try to fire the same reminder. Keys look like "2027-03-02|7" and
    // the list is capped to the most recent entries (see EventDao).
    val notifiedOccurrenceKeys: List<String> = emptyList()
)
