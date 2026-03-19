package com.company.friendlify.database

import androidx.room.*
import kotlinx.coroutines.flow.*

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT COUNT(*) FROM contacts")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(contact: ContactEntity)

    @Delete
    suspend fun delete(contact: ContactEntity)
}

@Dao
interface MeetingDao {
    @Query("SELECT * FROM meetings ORDER BY dateTimeEpochMillis DESC")
    fun observeAll(): Flow<List<MeetingEntity>>

    @Query(
        """
    SELECT meetings.* 
    FROM meetings 
    INNER JOIN meeting_participants ON meetings.id = meeting_participants.meetingId 
    WHERE meeting_participants.contactId = :contactId 
    ORDER BY meetings.dateTimeEpochMillis DESC
"""
    )
    suspend fun getByContact(contactId: Long): List<MeetingEntity>

    @Query("SELECT COUNT(*) FROM meetings")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MeetingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(meeting: MeetingEntity) : Long

    @Delete
    suspend fun delete(meeting: MeetingEntity)
}

@Dao
interface MeetingParticipantDao {
    @Query("SELECT * FROM meeting_participants")
    fun observeAll(): Flow<List<MeetingParticipantEntity>>

    @Query("SELECT * FROM meeting_participants WHERE meetingId = :meetingId")
    suspend fun getByMeetingId(meetingId: Long): List<MeetingParticipantEntity>

    @Query("DELETE FROM meeting_participants WHERE meetingId = :meetingId")
    suspend fun deleteByMeetingId(meetingId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MeetingParticipantEntity>)
}