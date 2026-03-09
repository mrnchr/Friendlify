package com.company.friendlify.database

import androidx.room.*
import com.company.friendlify.ClosenessLevel
import com.company.friendlify.ContactLevel
import com.company.friendlify.R

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val goalId: Int = 1,
    val frequencyNum: Int = 0,
    val frequencySize: Int = 0,
    val frequencyType: Int = 0,
    val nextMeetingNote: String = "",
    val info: String = ""
) {
    @Ignore
    var closenessLevel: ClosenessLevel = ClosenessLevel.NEUTRAL
    @Ignore
    var energyLevel: ContactLevel = ContactLevel.MEDIUM
    @Ignore
    var usefulnessLevel: ContactLevel = ContactLevel.MEDIUM
}

enum class FrequencyType(val id: Int, val pluralStringId: Int) {
    WEEK(1, R.plurals.frequency_week),
    MONTH(2, R.plurals.frequency_month)
}

@Entity(tableName = "meetings")
data class MeetingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val dateTimeEpochMillis: Long,
    val note: String
)

@Entity(
    tableName = "meeting_participants",
    primaryKeys = ["meetingId", "contactId"]
)
data class MeetingParticipantEntity(
    val meetingId: Long,
    val contactId: Long,
    val closenessDelta: Int,
    val interactionDurationMinutes: Int,
    val energyLevelId: Int,
    val usefulnessLevelId: Int,
    val note: String
)