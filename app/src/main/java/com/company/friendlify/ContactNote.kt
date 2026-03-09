package com.company.friendlify

import java.util.UUID

data class ContactNote(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val communicationGoal: CommunicationGoal,
    val communicationFrequency: CommunicationFrequency,
    val closenessLevel: ClosenessLevel,
    val energyLevel: ContactLevel,
    val usefulnessLevel: ContactLevel,
    val nextMeetingNote: String? = null,
    val info: String = "",
    val lastMeetingNotes: List<String> = emptyList()
)

enum class CommunicationGoal(val id: Int, val stringId: Int) {
    MAINTAIN(1, R.string.maintain),
    DEVELOP(2, R.string.develop),
    RESTORE(3, R.string.restore),
    DISTANCE(4, R.string.distance)
}

data class CommunicationFrequency(
    val recommended: FrequencyPreset,
    val custom: FrequencyPreset? = null
) {
    fun actual(): FrequencyPreset {
        return custom ?: recommended
    }
}

data class FrequencyPreset(
    val daysInterval: Int
)

enum class ClosenessLevel(
    val value: Int,
    val stringId: Int
) {
    VERY_DISTANT(1, R.string.very_distant),
    DISTANT(2, R.string.distant),
    NEUTRAL(3, R.string.neutral),
    CLOSE(4, R.string.close),
    VERY_CLOSE(5, R.string.very_close)
}

enum class ContactLevel(
    val value: Int,
    val stringId: Int,
    val iconName: String
) {
    VERY_LOW(1, R.string.very_low, "level_1"),
    LOW(2, R.string.low, "level_2"),
    MEDIUM(3, R.string.medium, "level_3"),
    HIGH(4, R.string.high, "level_4"),
    VERY_HIGH(5, R.string.very_high, "level_5")
}