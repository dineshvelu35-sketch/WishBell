package com.wishbell.app.data.model

/** What kind of occasion this event represents. */
enum class EventType {
    BIRTHDAY,
    ANNIVERSARY,
    CUSTOM
}

/** How often the event repeats. */
enum class Recurrence {
    ONCE,
    MONTHLY,
    YEARLY
}

/** How many days before the event a reminder should fire (0 = on the day). */
enum class ReminderOffset(val days: Int) {
    ON_DAY(0),
    ONE_DAY_BEFORE(1),
    THREE_DAYS_BEFORE(3),
    SEVEN_DAYS_BEFORE(7),
    CUSTOM(-1)
}

/** App-wide theme choice. */
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

/** Supported in-app languages (English, Tamil). */
enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    TAMIL("ta")
}
