package com.wishbell.app.domain

import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.model.EventType

/**
 * Purely offline wish-message templates. No network call is ever made to
 * fetch these; they ship inside the APK so "Send Wish" works with the phone
 * in airplane mode.
 */
object WishGenerator {

    fun wishesFor(name: String, type: EventType, language: AppLanguage, age: Int? = null): List<String> {
        return when (language) {
            AppLanguage.ENGLISH -> englishWishes(name, type, age)
            AppLanguage.TAMIL -> tamilWishes(name, type, age)
        }
    }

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

    private fun tamilWishes(name: String, type: EventType, age: Int?): List<String> = when (type) {
        EventType.BIRTHDAY -> listOf(
            "இனிய பிறந்தநாள் வாழ்த்துக்கள், $name! உங்கள் வாழ்வில் மகிழ்ச்சியும் அமைதியும் நிறைந்திருக்க வாழ்த்துகிறேன். 🎂",
            "$name, பிறந்தநாள் நல்வாழ்த்துக்கள்! இந்த புத்தாண்டு உங்களுக்கு நல்ல ஆரோக்கியமும் வெற்றியும் தரட்டும்.",
            "அன்பே $name, உங்கள் சிறப்பு நாளில் என் இதயம் நிறைந்த வாழ்த்துக்கள்!",
            "இனிய பிறந்தநாள் நல்வாழ்த்துக்கள் $name! எப்போதும் மகிழ்ச்சியாக இருங்கள்."
        )
        EventType.ANNIVERSARY -> listOf(
            "இனிய திருமண நாள் வாழ்த்துக்கள், $name! அன்பும் மகிழ்ச்சியும் நிறைந்த இன்னும் பல ஆண்டுகள் வாழ்த்துகிறேன்.",
            "$name, உங்கள் அழகான பயணத்திற்கு வாழ்த்துக்கள்! எப்போதும் சந்தோஷமாக இருங்கள்.",
            "நல்வாழ்த்துக்கள் $name! உங்கள் அன்பு இன்னும் வலுவாகட்டும்."
        )
        EventType.CUSTOM -> listOf(
            "இன்று உங்களை நினைக்கிறேன், $name! சிறப்பான நாளாக அமையட்டும்.",
            "$name, இனிய நல்வாழ்த்துக்கள்! மகிழ்ச்சி நிறைந்த நாளாக இருக்கட்டும்.",
            "எல்லா நல்லதும் நடக்கட்டும், $name!"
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
