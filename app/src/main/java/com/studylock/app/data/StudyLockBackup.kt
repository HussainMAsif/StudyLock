package com.studylock.app.data

import android.content.Context
import androidx.room.withTransaction
import com.studylock.app.DailyGoalHoursKey
import com.studylock.app.studyLockPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned, encrypted JSON backup plus merge-only restore. No local row is deleted or overwritten.
 *
 * Format 2 stores every emergency-exit event; format 1 files (a single event) are still readable.
 * Sessions that were still open when exported are restored as STOPPED sessions closed at the export time,
 * so restoring an old backup can never resurrect a "running" timer that keeps counting for days.
 */
object StudyLockBackup {
    private const val FORMAT_VERSION = 2

    suspend fun export(context: Context, database: StudyLockDatabase, password: CharArray): ByteArray {
        val exportedAt = System.currentTimeMillis()
        val sessions = database.studySessionDao().getAllSessionsOnce()
        val goals = database.dailyGoalDao().getAll()
        val emergencyEvents = database.emergencyExitDao().getAll()
        val goalHours = context.studyLockPreferences.data.first()[DailyGoalHoursKey] ?: 8
        val root = JSONObject().put("formatVersion", FORMAT_VERSION).put("exportedAtMillis", exportedAt).put("dailyGoalHours", goalHours)
        root.put("sessions", JSONArray().apply { sessions.forEach { put(JSONObject()
            .put("id", it.id).put("start", it.startTimestamp).put("end", it.endTimestamp ?: JSONObject.NULL)
            .put("active", it.accumulatedActiveMillis).put("resume", it.lastResumeTimestamp ?: JSONObject.NULL).put("status", it.status.name)) } })
        root.put("goals", JSONArray().apply { goals.forEach { put(JSONObject()
            .put("start", it.cycleStartMillis).put("end", it.cycleEndMillis).put("goal", it.goalMillis).put("zone", it.zoneId)) } })
        root.put("emergencyExits", JSONArray().apply { emergencyEvents.forEach { put(JSONObject()
            .put("activated", it.activatedAtMillis).put("expires", it.expiresAtMillis).put("penalty", it.penaltyMillis)) } })
        val plain = root.toString().toByteArray(Charsets.UTF_8)
        return withContext(Dispatchers.Default) { BackupCrypto.encrypt(plain, password) }
    }

    suspend fun restore(database: StudyLockDatabase, encryptedFile: ByteArray, password: CharArray): RestoreSummary {
        val decrypted = withContext(Dispatchers.Default) { BackupCrypto.decrypt(encryptedFile, password) }
        val root = JSONObject(String(decrypted, Charsets.UTF_8))
        val version = root.optInt("formatVersion", -1)
        require(version == 1 || version == FORMAT_VERSION) { "Unsupported StudyLock backup version." }
        val exportedAt = root.optLong("exportedAtMillis", 0L)

        // Parse and validate the entire payload before any database writes.
        val sessionArray = root.getJSONArray("sessions")
        val importedSessions = (0 until sessionArray.length()).map { index ->
            val item = sessionArray.getJSONObject(index)
            val status = SessionStatus.valueOf(item.getString("status"))
            val start = item.getLong("start")
            val active = item.getLong("active").also { require(it >= 0L) { "Backup contains a negative study time." } }
            val resume = item.nullableLong("resume")
            val end = item.nullableLong("end")
            if (status == SessionStatus.STOPPED) {
                StudySessionEntity(startTimestamp = start, endTimestamp = end, accumulatedActiveMillis = active, status = SessionStatus.STOPPED)
            } else {
                val closedAt = maxOf(exportedAt, start)
                val folded = if (status == SessionStatus.RUNNING && resume != null) active + (closedAt - resume).coerceAtLeast(0L) else active
                StudySessionEntity(startTimestamp = start, endTimestamp = closedAt, accumulatedActiveMillis = folded, status = SessionStatus.STOPPED)
            }
        }
        val goalArray = root.getJSONArray("goals")
        val importedGoals = (0 until goalArray.length()).map { index ->
            val item = goalArray.getJSONObject(index)
            DailyGoalEntity(item.getLong("start"), item.getLong("end"), item.getLong("goal"), item.getString("zone")).also {
                require(it.cycleEndMillis > it.cycleStartMillis && it.goalMillis > 0L) { "Backup contains an invalid daily goal." }
                java.time.ZoneId.of(it.zoneId)
            }
        }
        val importedEmergency = buildList<EmergencyExitEntity> {
            root.optJSONArray("emergencyExits")?.let { array ->
                for (i in 0 until array.length()) add(array.getJSONObject(i).toEmergencyEntity())
            }
            root.optJSONObject("emergencyExit")?.let { add(it.toEmergencyEntity()) } // format 1
        }.onEach { require(it.expiresAtMillis > it.activatedAtMillis && it.penaltyMillis >= 0L) { "Backup contains an invalid emergency exit." } }

        val sessionDao = database.studySessionDao()
        var addedSessions = 0
        var addedGoals = 0
        var addedEmergency = 0
        database.withTransaction {
            val existingStarts = sessionDao.getAllSessionsOnce().map { it.startTimestamp }.toMutableSet()
            for (session in importedSessions) {
                if (existingStarts.add(session.startTimestamp)) { sessionDao.insert(session); addedSessions++ }
            }
            val goalDao = database.dailyGoalDao()
            val windows = goalDao.getAll().map { it.cycleStartMillis to it.cycleEndMillis }.toMutableList()
            for (goal in importedGoals) {
                // Keep cycles non-overlapping so one stretch of time can never be charged twice.
                val overlaps = windows.any { (start, end) -> goal.cycleStartMillis < end && goal.cycleEndMillis > start }
                if (!overlaps) { goalDao.insert(goal); windows += goal.cycleStartMillis to goal.cycleEndMillis; addedGoals++ }
            }
            val emergencyDao = database.emergencyExitDao()
            for (event in importedEmergency) {
                if (emergencyDao.countActivatedAt(event.activatedAtMillis) == 0) { emergencyDao.insert(event); addedEmergency++ }
            }
        }
        return RestoreSummary(addedSessions, addedGoals, addedEmergency, root.optInt("dailyGoalHours", 8))
    }

    private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else getLong(key)

    private fun JSONObject.toEmergencyEntity() =
        EmergencyExitEntity(activatedAtMillis = getLong("activated"), expiresAtMillis = getLong("expires"), penaltyMillis = getLong("penalty"))
}

/** [backupDailyGoalHours] is informational only: restore never changes the local goal setting. */
data class RestoreSummary(val sessionsAdded: Int, val dailyGoalsAdded: Int, val emergencyEventsAdded: Int, val backupDailyGoalHours: Int)
