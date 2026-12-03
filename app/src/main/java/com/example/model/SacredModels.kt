package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

enum class SacredDirection(
    val displayName: String,
    val element: String,
    val season: String,
    val gift: String,
    val description: String,
) {
    EAST(
        displayName = "East",
        element = "Fire & Dawn",
        season = "Spring",
        gift = "Renewal & Clarity",
        description = "Where the sun rises, inviting fresh intention, illumination, and gentle beginnings.",
    ),
    SOUTH(
        displayName = "South",
        element = "Water & Sun",
        season = "Summer",
        gift = "Growth & Compassion",
        description = "Warmth of heart, emotional flow, trust, and nurturing life in community.",
    ),
    WEST(
        displayName = "West",
        element = "Earth & Rain",
        season = "Autumn",
        gift = "Introspection & Release",
        description = "The quiet twilight of gratitude, letting go, and listening inward.",
    ),
    NORTH(
        displayName = "North",
        element = "Wind & Snow",
        season = "Winter",
        gift = "Wisdom & Endurance",
        description = "Clear stillness of the elders, resilience, and sacred memory.",
    ),
    CENTER(
        displayName = "Center",
        element = "Mother Earth & Sky",
        season = "All Seasons",
        gift = "Balance & Harmony",
        description = "Walking in balance between earth below, sky above, and the spirit within.",
    );

    companion object {
        fun fromRaw(raw: String?): SacredDirection =
            entries.firstOrNull { it.name == raw } ?: CENTER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val spiritFocus: String = "",
    val totalMeditationMinutes: Long = 0L,
    val sessionsCompleted: Long = 0L,
    val favoriteChantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val reflectionText: String = "",
    val direction: String = SacredDirection.CENTER.name,
    val wisdomPrompt: String? = null,
    val aiInsight: String? = null,
    val chantId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun sacredDirection(): SacredDirection = SacredDirection.fromRaw(direction)
}

@Keep
@IgnoreExtraProperties
data class MeditationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chantId: String = "",
    val chantTitle: String = "",
    val durationMinutes: Long = 5L,
    val direction: String = SacredDirection.CENTER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun sacredDirection(): SacredDirection = SacredDirection.fromRaw(direction)
}

data class ChantVerse(
    val vocable: String,
    val guidance: String,
    val breathCue: String,
)

data class GuidedChant(
    val id: String,
    val title: String,
    val subtitle: String,
    val direction: SacredDirection,
    val traditionContext: String,
    val defaultMinutes: Int,
    val drumBpm: Int,
    val doubleHeartbeat: Boolean,
    val droneHz: Float,
    val verses: List<ChantVerse>,
    val closingBlessing: String,
)

data class DailyWisdom(
    val id: String,
    val title: String,
    val teachingPrinciple: String,
    val direction: SacredDirection,
    val quote: String,
    val reflectionBody: String,
    val contemplationPrompt: String,
)

object SacredCatalog {
    val guidedChants: List<GuidedChant> = listOf(
        GuidedChant(
            id = "chant_dawn_cedar",
            title = "Dawn Cedar Greeting",
            subtitle = "Welcoming the first light with gratitude",
            direction = SacredDirection.EAST,
            traditionContext = "Inspired by sunrise gratitude practices honoring the Eastern doorway of renewal and clear breath.",
            defaultMinutes = 5,
            drumBpm = 60,
            doubleHeartbeat = false,
            droneHz = 146.83f, // D3
            verses = listOf(
                ChantVerse(
                    vocable = "Hey-ya, Hey-ya, Wi-ya Hey",
                    guidance = "Turn your awareness toward the rising sun and offer gratitude for a new breath of life.",
                    breathCue = "Inhale 4s • Exhale Chanting 6s",
                ),
                ChantVerse(
                    vocable = "Ho-ya, Hey-ya, Sun & Cedar",
                    guidance = "Feel cool morning air clearing heavy thoughts like cedar smoke rising into stillness.",
                    breathCue = "Inhale 4s • Hold 2s • Exhale 6s",
                ),
                ChantVerse(
                    vocable = "We-ya Hey-ya, Peace Within",
                    guidance = "Set one simple, honest intention for how you will walk gently today.",
                    breathCue = "Slow rhythmic breath",
                ),
            ),
            closingBlessing = "May your footsteps today be guided by clarity, kindness, and light.",
        ),
        GuidedChant(
            id = "chant_earth_heartbeat",
            title = "Heartbeat of Mother Earth",
            subtitle = "Grounding drum pulse for deep presence",
            direction = SacredDirection.CENTER,
            traditionContext = "Honoring the sacred hand drum as a reminder of the shared heartbeat connecting all living beings.",
            defaultMinutes = 10,
            drumBpm = 54,
            doubleHeartbeat = true,
            droneHz = 196.00f, // G3
            verses = listOf(
                ChantVerse(
                    vocable = "Tum-tum... Hey-ah, Hey-ah",
                    guidance = "Match your breathing to the steady double heartbeat of the frame drum beneath your feet.",
                    breathCue = "Inhale 5s • Exhale 5s",
                ),
                ChantVerse(
                    vocable = "Ma-ka, Mother Earth Holds Me",
                    guidance = "Release tension from your shoulders into the steady, patient soil below.",
                    breathCue = "Deep belly breath",
                ),
                ChantVerse(
                    vocable = "All My Relations • Mitakuye Oyasin",
                    guidance = "Remember your belonging with stone, root, water, wing, and sky.",
                    breathCue = "Gentle hum on exhale",
                ),
            ),
            closingBlessing = "You are held by the earth beneath you and witnessed by the sky above.",
        ),
        GuidedChant(
            id = "chant_river_blessing",
            title = "Southern River & Warmth",
            subtitle = "Flowing water cadence for emotional release",
            direction = SacredDirection.SOUTH,
            traditionContext = "Water is honored as life-giver and teacher of surrender, softness, and continual renewal.",
            defaultMinutes = 7,
            drumBpm = 58,
            doubleHeartbeat = false,
            droneHz = 220.00f, // A3
            verses = listOf(
                ChantVerse(
                    vocable = "Wa-ya, Wa-ya, Ni-bi Hey",
                    guidance = "Imagine cool spring water washing smoothly over rounded river stones.",
                    breathCue = "Inhale 4s • Smooth Exhale 7s",
                ),
                ChantVerse(
                    vocable = "Ya-hey, Ya-hey, Let It Flow",
                    guidance = "Allow unspoken grief or hurry to dissolve into the current without judgment.",
                    breathCue = "Soft jaw • Unhurried breath",
                ),
                ChantVerse(
                    vocable = "Warmth of Summer • Heart Open",
                    guidance = "Invite compassion for yourself and every creature sharing this watershed.",
                    breathCue = "Inhale warmth • Exhale peace",
                ),
            ),
            closingBlessing = "Like living water, may your spirit remain clear, generous, and unbound.",
        ),
        GuidedChant(
            id = "chant_twilight_sage",
            title = "Western Twilight & Sage",
            subtitle = "Evening unwinding and quiet reflection",
            direction = SacredDirection.WEST,
            traditionContext = "The Western doorway calls us inward at dusk to lay down burdens and give thanks for the day's lessons.",
            defaultMinutes = 8,
            drumBpm = 50,
            doubleHeartbeat = true,
            droneHz = 130.81f, // C3
            verses = listOf(
                ChantVerse(
                    vocable = "Ho-oh, Hey-oh, Evening Comes",
                    guidance = "Watch the amber horizon soften into indigo as the day completes its circle.",
                    breathCue = "Inhale 4s • Hold 3s • Exhale 7s",
                ),
                ChantVerse(
                    vocable = "A-hey, A-ho, Forgive & Release",
                    guidance = "Acknowledge moments of effort with humility, and release what no longer serves.",
                    breathCue = "Long sighing exhale",
                ),
                ChantVerse(
                    vocable = "Rest in Silence • Starlight Above",
                    guidance = "Let words fade into listening as the night sky opens.",
                    breathCue = "Quiet natural breath",
                ),
            ),
            closingBlessing = "Rest well in the shelter of evening; tomorrow is not yet asked of you.",
        ),
        GuidedChant(
            id = "chant_north_elder",
            title = "Northern Elder Stillness",
            subtitle = "Steadfast breath in winter quiet",
            direction = SacredDirection.NORTH,
            traditionContext = "Honoring the Northern direction of resilience, elders' memory, and clarity beneath quiet snow.",
            defaultMinutes = 10,
            drumBpm = 48,
            doubleHeartbeat = false,
            droneHz = 164.81f, // E3
            verses = listOf(
                ChantVerse(
                    vocable = "Hey-ne, Hey-ne, Stand Like Pine",
                    guidance = "Lengthen your spine like an ancient evergreen rooted deep beneath winter frost.",
                    breathCue = "Inhale 5s • Hold 3s • Exhale 6s",
                ),
                ChantVerse(
                    vocable = "Wi-ya Ho, Ancestors Walk Near",
                    guidance = "Feel quiet gratitude for the strength and endurance carried down through generations.",
                    breathCue = "Steady, grounded breath",
                ),
                ChantVerse(
                    vocable = "Still Mind • Clear Mountain Air",
                    guidance = "Rest in the spacious pause between each breath.",
                    breathCue = "Rest in the 2s pause",
                ),
            ),
            closingBlessing = "May quiet strength and elder patience steady your heart through every season.",
        ),
        GuidedChant(
            id = "chant_seven_teachings",
            title = "Seven Teachings Breath",
            subtitle = "Meditative cadence through Love, Respect & Truth",
            direction = SacredDirection.CENTER,
            traditionContext = "Inspired by the Seven Sacred Teachings: Love, Respect, Courage, Honesty, Wisdom, Humility, and Truth.",
            defaultMinutes = 7,
            drumBpm = 56,
            doubleHeartbeat = true,
            droneHz = 174.61f, // F3
            verses = listOf(
                ChantVerse(
                    vocable = "Love & Respect • Hey-ya Ho",
                    guidance = "Breathe in unconditional kindness; breathe out reverence for every living being.",
                    breathCue = "1 full breath per teaching",
                ),
                ChantVerse(
                    vocable = "Courage & Honesty • Stand True",
                    guidance = "Soften fear around the heart and honor what is real within you.",
                    breathCue = "Inhale 4s • Exhale 6s",
                ),
                ChantVerse(
                    vocable = "Wisdom, Humility & Truth • Walk Gently",
                    guidance = "Remember we are one small thread in a vast sacred tapestry.",
                    breathCue = "Calm rhythmic chant",
                ),
            ),
            closingBlessing = "To walk in these seven teachings is to walk in peace with all creation.",
        ),
    )

    val dailyWisdoms: List<DailyWisdom> = listOf(
        DailyWisdom(
            id = "wisdom_humility",
            title = "Walking Gently with Humility",
            teachingPrinciple = "Seven Teachings • Humility",
            direction = SacredDirection.WEST,
            quote = "Humility is not thinking less of yourself; it is remembering that we are equal kin to the cedar, the river, and the wren.",
            reflectionBody = "When we step outside and notice how effortlessly the earth sustains countless lives, hurried pride softens into awe. True humility frees us from having to prove our worth and invites us to listen with open hands.",
            contemplationPrompt = "Where in your life today can you trade self-pressure for gentle curiosity and gratitude?",
        ),
        DailyWisdom(
            id = "wisdom_dawn",
            title = "Every Sunrise Is an Unwritten Song",
            teachingPrinciple = "Eastern Doorway • Renewal",
            direction = SacredDirection.EAST,
            quote = "Before the day asks anything of you, greet the morning light as an old friend who remembers your spirit.",
            reflectionBody = "The East reminds us that yesterday's heaviness need not dictate today's breath. Taking even three unhurried breaths at dawn realigns the heart before words and tasks begin.",
            contemplationPrompt = "What burden from yesterday are you ready to lay down before stepping into today?",
        ),
        DailyWisdom(
            id = "wisdom_water",
            title = "Water Teaches Strength Without Force",
            teachingPrinciple = "Southern Teaching • Flow",
            direction = SacredDirection.SOUTH,
            quote = "Water does not argue with the boulder; it sings around it, shapes it patiently, and nourishes every root along the bank.",
            reflectionBody = "When obstacles arise, rigid resistance often exhausts our spirit. Patience and persistence—soft yet unwavering—move through stone over time.",
            contemplationPrompt = "What situation in your life invites patience and adaptability rather than force?",
        ),
        DailyWisdom(
            id = "wisdom_courage",
            title = "The Courage of an Open Heart",
            teachingPrinciple = "Seven Teachings • Courage",
            direction = SacredDirection.SOUTH,
            quote = "Courage is not the absence of trembling; it is facing the storm with honesty while keeping your heart unhardened.",
            reflectionBody = "It takes deep bravery to remain tender, truthful, and kind in difficult seasons. Quiet courage grows each time we choose integrity over fear.",
            contemplationPrompt = "What truthful step feels small yet meaningful for you to take with courage this week?",
        ),
        DailyWisdom(
            id = "wisdom_stillness",
            title = "Listening Beneath the Wind",
            teachingPrinciple = "Northern Doorway • Wisdom",
            direction = SacredDirection.NORTH,
            quote = "Speak less than you listen, and listen not only to voices, but to the silence that holds them.",
            reflectionBody = "Wisdom rarely shouts. Like winter snow muffling the forest floor, intentional stillness lets deeper truths rise gently to the surface of awareness.",
            contemplationPrompt = "What quiet truth have you been too busy to hear lately?",
        ),
        DailyWisdom(
            id = "wisdom_relations",
            title = "All Our Relations",
            teachingPrinciple = "Sacred Circle • Belonging",
            direction = SacredDirection.CENTER,
            quote = "We do not inherit the earth as owners; we belong to a living circle of breath shared with wind, tree, and star.",
            reflectionBody = "Loneliness eases when we remember we are woven into a living world. Offering simple thanks for water, food, and shelter restores our sense of kinship.",
            contemplationPrompt = "Name three gifts from the natural world that sustained you today and how you can honor them.",
        ),
        DailyWisdom(
            id = "wisdom_truth",
            title = "Living in Truth & Integrity",
            teachingPrinciple = "Seven Teachings • Truth",
            direction = SacredDirection.CENTER,
            quote = "To know truth is to align what you feel in your spirit, speak with your voice, and practice with your hands.",
            reflectionBody = "Harmony arises when our inner values and outer actions walk the same path. Even small acts of sincerity restore peace within the soul.",
            contemplationPrompt = "How can your words and actions reflect your deepest values a little more closely today?",
        ),
    )

    fun wisdomForToday(): DailyWisdom {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return dailyWisdoms[dayOfYear % dailyWisdoms.size]
    }
}
