package com.company.friendlify

import com.company.friendlify.database.*
import kotlinx.coroutines.flow.*

class MainRepository(
    private val contactDao: ContactDao,
    private val meetingDao: MeetingDao,
    private val meetingParticipantDao: MeetingParticipantDao
) {
    fun observeContacts(): Flow<List<ContactEntity>> = contactDao.observeAll()
    fun observeMeetings(): Flow<List<MeetingEntity>> = meetingDao.observeAll()
    fun observeMeetingParticipants(): Flow<List<MeetingParticipantEntity>> =
        meetingParticipantDao.observeAll()

    suspend fun addContact(contact: ContactEntity) = contactDao.insertOrReplace(contact)
    suspend fun updateContact(contact: ContactEntity) = contactDao.insertOrReplace(contact)
    suspend fun deleteContact(contact: ContactEntity) = contactDao.delete(contact)
    suspend fun getMeetingParticipants(meetingId: Long): List<MeetingParticipantEntity> =
        meetingParticipantDao.getByMeetingId(meetingId)

    suspend fun getMeetings(contactId: Long): List<MeetingEntity> {
        return meetingDao.getByContact(contactId)
    }

    suspend fun saveMeeting(
        meeting: MeetingEntity,
        participants: List<MeetingParticipantEntity>
    ) {
        val meetingId = meetingDao.insertOrReplace(meeting)
        meetingParticipantDao.deleteByMeetingId(meetingId)

        if (participants.isNotEmpty()) {
            val fixedParticipants = participants.map { participant ->
                participant.copy(meetingId = meetingId)
            }

            meetingParticipantDao.insertAll(fixedParticipants)
        }
    }

    suspend fun deleteMeeting(meeting: MeetingEntity) {
        meetingParticipantDao.deleteByMeetingId(meeting.id)
        meetingDao.delete(meeting)
    }

    // todo: why?
    suspend fun preloadIfEmpty() {
        val contactsCount = contactDao.getCount()
        val meetingsCount = meetingDao.getCount()

        if (contactsCount > 0 || meetingsCount > 0) {
            return
        }
    }
}