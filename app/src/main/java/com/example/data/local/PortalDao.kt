package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PortalDao {

    @Query("SELECT * FROM cached_students WHERE id = :studentId LIMIT 1")
    fun observeStudent(studentId: String): Flow<StudentEntity?>

    @Query("SELECT * FROM cached_students WHERE id = :studentId LIMIT 1")
    suspend fun getStudentOnce(studentId: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Query("SELECT * FROM cached_evidences WHERE alumnoId = :studentId ORDER BY timestamp DESC")
    fun observeEvidences(studentId: String): Flow<List<EvidenceEntity>>

    @Query("SELECT * FROM cached_evidences WHERE alumnoId = :studentId ORDER BY timestamp DESC")
    suspend fun getEvidencesOnce(studentId: String): List<EvidenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvidences(evidences: List<EvidenceEntity>)

    @Query("DELETE FROM cached_evidences WHERE alumnoId = :studentId")
    suspend fun deleteEvidencesForStudent(studentId: String)

    @Transaction
    suspend fun replaceStudentSnapshot(student: StudentEntity, evidences: List<EvidenceEntity>) {
        upsertStudent(student)
        deleteEvidencesForStudent(student.id)
        if (evidences.isNotEmpty()) {
            insertEvidences(evidences)
        }
    }

    @Query("SELECT * FROM pending_uploads WHERE alumnoId = :studentId ORDER BY createdAt DESC")
    fun observePendingUploads(studentId: String): Flow<List<PendingUploadEntity>>

    @Query("SELECT * FROM pending_uploads ORDER BY createdAt ASC")
    suspend fun getAllPendingUploadsOnce(): List<PendingUploadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingUpload(upload: PendingUploadEntity)

    @Query("DELETE FROM pending_uploads WHERE localId = :localId")
    suspend fun deletePendingUpload(localId: String)

    @Query("UPDATE pending_uploads SET retryCount = retryCount + 1, lastError = :error WHERE localId = :localId")
    suspend fun markPendingUploadFailed(localId: String, error: String)

    @Query("SELECT * FROM alert_notifications WHERE alumnoId = :studentId ORDER BY createdAt DESC")
    fun observeNotifications(studentId: String): Flow<List<AlertNotificationEntity>>

    @Query("SELECT COUNT(*) FROM alert_notifications WHERE alumnoId = :studentId AND isRead = 0")
    fun observeUnreadNotificationCount(studentId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotificationIfNew(notification: AlertNotificationEntity)

    @Query("UPDATE alert_notifications SET isRead = 1 WHERE alumnoId = :studentId")
    suspend fun markAllNotificationsRead(studentId: String)

    @Query("UPDATE alert_notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: String)

    @Query("DELETE FROM alert_notifications WHERE alumnoId = :studentId")
    suspend fun clearNotifications(studentId: String)
}
