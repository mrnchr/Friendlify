package com.company.friendlify

import androidx.lifecycle.*
import com.company.friendlify.database.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.*

class MainViewModel : ViewModel {
    val repository: MainRepository

    constructor(repository: MainRepository) : super() {
        this.repository = repository
        this.contacts = repository.observeContacts()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        this.meetings = repository.observeMeetings()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
        this.meetingParticipants = repository.observeMeetingParticipants()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        this.contactsUI =
            combine(
                contacts,
                meetings,
                meetingParticipants
            ) { contacts, meetings, participants ->
                Triple(contacts, meetings, participants)
            }.mapLatest { (contacts, meetings, participants) ->
                coroutineScope {
                    contacts.map { contact ->
                        async {
                            val analizedInfo = calculateAnalytics(contactId = contact.id)
                            ContactUI(
                                contact,
                                analizedInfo.first,
                                analizedInfo.second,
                                analizedInfo.third
                            )
                        }
                    }.awaitAll()
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    val contactsUI: StateFlow<List<ContactUI>>
    private val contacts: StateFlow<List<ContactEntity>>
    val meetings: StateFlow<List<MeetingEntity>>
    val meetingParticipants: StateFlow<List<MeetingParticipantEntity>>

    fun addContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.addContact(contact)
        }
    }

    fun updateContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.updateContact(contact)
        }
    }

    fun deleteContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
        }
    }

    suspend fun getMeetingParticipants(meetingId: Long): List<MeetingParticipantEntity> {
        return repository.getMeetingParticipants(meetingId)
    }

    suspend fun getMeetings(contactId: Long): List<MeetingEntity> {
        return repository.getMeetings(contactId)
    }

    fun saveMeeting(
        meeting: MeetingEntity,
        participants: List<MeetingParticipantEntity>
    ) {
        viewModelScope.launch {
            repository.saveMeeting(meeting, participants)
        }
    }

    fun deleteMeeting(meeting: MeetingEntity) {
        viewModelScope.launch {
            repository.deleteMeeting(meeting)
        }
    }

    suspend fun calculateAnalytics(
        contactId: Long
    ): Triple<ClosenessLevel, ContactLevel, ContactLevel> = coroutineScope {
        val closenessDeferred = async {
            calculateClosenessScore(contactId)
        }
        val energyDeferred = async {
            calculateEnergyScore(contactId)
        }
        val usefulnessDeferred = async {
            calculateUsefulnessScore(contactId)
        }

        Triple(
            closenessDeferred.await(),
            energyDeferred.await(),
            usefulnessDeferred.await()
        )
    }

    suspend fun calculateClosenessScore(contactId: Long): ClosenessLevel {
        val lambda = 0.12
        val nowMillis = System.currentTimeMillis()
        val contactMeetings = getMeetings(contactId)
        var totalScore = 0.0

        for (meeting in contactMeetings) {
            val participants = getMeetingParticipants(meeting.id)
            val currentParticipant =
                participants.firstOrNull { it.contactId == contactId } ?: continue
            val closenessDelta = currentParticipant.closenessDelta.toDouble()
            val durationMinutes = currentParticipant.interactionDurationMinutes
            val durationFactor = min(ln(1 + durationMinutes / 30.0), 3.0)
            val ageMonths = calculateAgeInMonths(
                meetingTimeMillis = meeting.dateTimeEpochMillis,
                nowMillis = nowMillis
            )
            val decayFactor = exp(-lambda * ageMonths)
            val impact = closenessDelta * durationFactor * decayFactor
            totalScore += impact
        }

        return mapScoreToClosenessLevel(totalScore)
    }

    private fun calculateAgeInMonths(
        meetingTimeMillis: Long,
        nowMillis: Long
    ): Double {
        val diffMillis = (nowMillis - meetingTimeMillis).coerceAtLeast(0L)
        val millisInMonth = 30.0 * 24.0 * 60.0 * 60.0 * 1000.0
        return diffMillis / millisInMonth
    }

    private fun mapScoreToClosenessLevel(score: Double): ClosenessLevel {
        return when {
            score < 0.0 -> ClosenessLevel.VERY_DISTANT
            score < 3.0 -> ClosenessLevel.DISTANT
            score < 8.0 -> ClosenessLevel.NEUTRAL
            score < 15.0 -> ClosenessLevel.CLOSE
            else -> ClosenessLevel.VERY_CLOSE
        }
    }

    suspend fun calculateEnergyScore(contactId: Long): ContactLevel {
        val lambda = 0.12
        val nowMillis = System.currentTimeMillis()
        val meetings = getMeetings(contactId)
        var weightedSum = 0.0
        var totalWeight = 0.0

        for (meeting in meetings) {
            val participants = getMeetingParticipants(meeting.id)
            val participant = participants.firstOrNull { it.contactId == contactId } ?: continue
            val energyValue = participant.energyLevelId.toDouble()
            val durationFactor =
                (participant.interactionDurationMinutes / 60.0)
                    .coerceAtLeast(0.0)
                    .coerceAtMost(2.0)
            val diffMillis = (nowMillis - meeting.dateTimeEpochMillis).coerceAtLeast(0L)
            val ageMonths = diffMillis / (30.0 * 24.0 * 60.0 * 60.0 * 1000.0)
            val decayFactor = exp(-lambda * ageMonths)
            val weight = durationFactor * decayFactor

            weightedSum += energyValue * weight
            totalWeight += weight
        }

        return mapScoreToContactLevel(if (totalWeight == 0.0) 0.0 else weightedSum / totalWeight)
    }

    suspend fun calculateUsefulnessScore(contactId: Long): ContactLevel {
        val lambda = 0.12
        val nowMillis = System.currentTimeMillis()
        val meetings = getMeetings(contactId)
        var weightedSum = 0.0
        var totalWeight = 0.0

        for (meeting in meetings) {
            val participants = getMeetingParticipants(meeting.id)
            val participant = participants.firstOrNull { it.contactId == contactId } ?: continue
            val usefulnessValue = participant.usefulnessLevelId.toDouble()
            val durationFactor =
                (participant.interactionDurationMinutes / 60.0)
                    .coerceAtLeast(0.0)
                    .coerceAtMost(6.0)
            val diffMillis = (nowMillis - meeting.dateTimeEpochMillis).coerceAtLeast(0L)
            val ageMonths = diffMillis / (30.0 * 24.0 * 60.0 * 60.0 * 1000.0)
            val decayFactor = exp(-lambda * ageMonths)
            val weight = durationFactor * decayFactor

            weightedSum += usefulnessValue * weight
            totalWeight += weight
        }

        return mapScoreToContactLevel(if (totalWeight == 0.0) 0.0 else weightedSum / totalWeight)
    }

    private fun mapScoreToContactLevel(score: Double): ContactLevel {
        return when {
            score < -1 -> ContactLevel.VERY_LOW
            score < 0 -> ContactLevel.LOW
            score < 1 -> ContactLevel.MEDIUM
            score < 2 -> ContactLevel.HIGH
            else -> ContactLevel.VERY_HIGH
        }
    }
}

class MainViewModelFactory(
    private val repository: MainRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(repository) as T
    }
}

data class ContactUI(
    val entity: ContactEntity = ContactEntity(name = ""),
    val closenessLevel: ClosenessLevel = ClosenessLevel.NEUTRAL,
    val energyLevel: ContactLevel = ContactLevel.MEDIUM,
    val usefulnessLevel: ContactLevel = ContactLevel.MEDIUM
) {
    val id: Long
        get() = entity.id
    val name: String
        get() = entity.name
    val goalId: Int
        get() = entity.goalId
    val frequencyNum: Int
        get() = entity.frequencyNum
    val frequencySize: Int
        get() = entity.frequencySize
    val frequencyType: Int
        get() = entity.frequencyType
    val nextMeetingNote: String
        get() = entity.nextMeetingNote
    val info: String
        get() = entity.info
}