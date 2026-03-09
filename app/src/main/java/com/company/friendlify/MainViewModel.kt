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
        this._contacts = repository.observeContacts()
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
    }

    private var _contacts: StateFlow<List<ContactEntity>>
    val meetings: StateFlow<List<MeetingEntity>>
    val meetingParticipants: StateFlow<List<MeetingParticipantEntity>>

    fun getContacts(): StateFlow<List<ContactEntity>> {
        viewModelScope.launch {
            val contactsList = _contacts.first()

            contactsList.forEach { contact ->
                calculateAnalytics(contact.id) { closeness, energy, usefulness ->
                    contact.closenessLevel = closeness
                    contact.energyLevel = energy
                    contact.usefulnessLevel = usefulness
                }
            }
        }

        return _contacts
    }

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

    fun calculateAnalytics(
        contactId: Long,
        onResult: (ClosenessLevel, ContactLevel, ContactLevel) -> Unit
    ) {
        viewModelScope.launch {
            val closenessDeferred = async {
                calculateClosenessScore(contactId)
            }
            val energyDeferred = async {
                calculateEnergyScore(contactId)
            }
            val usefulnessDeferred = async {
                calculateUsefulnessScore(contactId)
            }
            val closeness = closenessDeferred.await()
            val energy = energyDeferred.await()
            val usefulness = usefulnessDeferred.await()

            onResult(closeness, energy, usefulness)
        }
    }

    fun calculateCloseness(contactId: Long, onResult: (ClosenessLevel) -> Unit) {
        viewModelScope.launch {
            val score = calculateClosenessScore(contactId)
            onResult(score)
        }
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

    fun calculateEnergy(contactId: Long, onResult: (ContactLevel) -> Unit) {
        viewModelScope.launch {
            val score = calculateEnergyScore(contactId)
            onResult(score)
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

    fun calculateUsefulness(contactId: Long, onResult: (ContactLevel) -> Unit) {
        viewModelScope.launch {
            val score = calculateUsefulnessScore(contactId)
            onResult(score)
        }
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