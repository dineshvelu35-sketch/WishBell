package com.wishbell.app.domain

import com.wishbell.app.data.model.EventType

/**
 * Purely offline wish-message templates. No network call is ever made to
 * fetch these; they ship inside the APK so "Send Wish" works with the phone
 * in airplane mode.
 */
object WishGenerator {

    fun wishesFor(name: String, type: EventType, age: Int? = null): List<String> = englishWishes(name, type, age)

    private fun englishWishes(name: String, type: EventType, age: Int?): List<String> = when (type) {
        EventType.BIRTHDAY -> listOfNotNull(
            "Happy Birthday, $name! Wishing you a year filled with joy, laughter, and all the things you love. 🎂",
            if (age != null) "Happy $age${ordinalSuffix(age)} Birthday, $name! Here's to another wonderful trip around the sun. 🎉"
            else "Happy Birthday, $name! May this new year of life bring you endless happiness.",
            "Sending you warm wishes on your special day, $name. Have a fantastic birthday!",
            "$name, may your birthday be as amazing as you are. Enjoy every moment!",
            "Wishing you good health, great happiness, and all your heart desires, $name. Happy Birthday!"
        )
        EventType.ANNIVERSARY -> listOf(
            "Happy Anniversary, $name! Wishing you many more years of love and happiness together.",
            "Congratulations on another beautiful year, $name! Here's to many more to come.",
            "Happy Anniversary! May your bond grow stronger with every passing year, $name.",
            "Wishing $name a day filled with love, laughter, and cherished memories. Happy Anniversary!"
        )
        EventType.CUSTOM -> listOf(
            "Thinking of you today, $name! Wishing you a wonderful celebration.",
            "Happy special day, $name! Hope it's filled with everything you love.",
            "Wishing you all the best today and always, $name!",
            "$name, hope today brings you joy and happy memories."
        )
    }

    private fun ordinalSuffix(n: Int): String {
        if (n % 100 in 11..13) return "th"
        return when (n % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
}
