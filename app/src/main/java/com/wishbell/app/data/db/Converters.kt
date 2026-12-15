package com.wishbell.app.data.db

import androidx.room.TypeConverter
import com.wishbell.app.data.model.EventType
import com.wishbell.app.data.model.Recurrence

class Converters {

    @TypeConverter
    fun fromEventType(value: EventType): String = value.name

    @TypeConverter
    fun toEventType(value: String): EventType =
        runCatching { EventType.valueOf(value) }.getOrDefault(EventType.CUSTOM)

    @TypeConverter
    fun fromRecurrence(value: Recurrence): String = value.name

    @TypeConverter
    fun toRecurrence(value: String): Recurrence =
        runCatching { Recurrence.valueOf(value) }.getOrDefault(Recurrence.YEARLY)

    @TypeConverter
    fun fromIntList(value: List<Int>): String = value.joinToString(",")

    @TypeConverter
    fun toIntList(value: String): List<Int> =
        if (value.isBlank()) emptyList()
        else value.split(",").mapNotNull { it.trim().toIntOrNull() }

    // Keys use "|" internally (e.g. "2027-03-02|7") and never contain ",",
    // so a simple comma join/split is a safe, dependency-free encoding.
    @TypeConverter
    fun fromStringList(value: List<String>): String = value.joinToString(",")

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
