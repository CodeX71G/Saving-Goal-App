package com.practice.goaltracker.data.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import com.practice.goaltracker.data.local.EntryEntity
import com.practice.goaltracker.data.local.GoalDatabase
import com.practice.goaltracker.data.local.GoalEntity
import com.practice.goaltracker.data.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** What a restore brought back. */
data class RestoreResult(val goals: Int, val entries: Int)

/**
 * Backup and restore as ONE JSON file: every goal and every deposit or withdrawal, with notes,
 * colours, order, pins and archive flags. The user picks where the file goes with the phone's
 * own file picker (Drive, Downloads, a pen drive). Restore merges: rows with the same id are
 * replaced, nothing else is deleted.
 */
class BackupManager(
    private val database: GoalDatabase,
    private val settings: SettingsRepository,
) {
    suspend fun backup(resolver: ContentResolver, uri: Uri) = withContext(Dispatchers.IO) {
        val goals = JSONArray()
        database.goalDao().getAllIncludingDeleted().forEach { g ->
            goals.put(
                JSONObject()
                    .put("id", g.id)
                    .put("name", g.name)
                    .put("targetMinor", g.targetMinor)
                    .put("startDate", g.startDate.toString())
                    .put("endDate", g.endDate.toString())
                    .put("jarTint", g.jarTint)
                    .put("completedAt", g.completedAt ?: JSONObject.NULL)
                    .put("createdAt", g.createdAt)
                    .put("updatedAt", g.updatedAt)
                    .put("deleted", g.deleted)
                    .put("note", g.note ?: JSONObject.NULL)
                    .put("sortOrder", g.sortOrder)
                    .put("pinned", g.pinned)
                    .put("archived", g.archived)
                    .put("noDeadline", g.noDeadline),
            )
        }
        val entries = JSONArray()
        database.entryDao().getAllIncludingDeleted().forEach { e ->
            entries.put(
                JSONObject()
                    .put("id", e.id)
                    .put("goalId", e.goalId)
                    .put("amountMinor", e.amountMinor)
                    .put("date", e.date.toString())
                    .put("note", e.note ?: JSONObject.NULL)
                    .put("createdAt", e.createdAt)
                    .put("updatedAt", e.updatedAt)
                    .put("deleted", e.deleted),
            )
        }
        val root = JSONObject()
            .put("app", APP_ID)
            .put("format", FORMAT)
            .put("exportedAt", System.currentTimeMillis())
            .put("currency", settings.settings.first().currencyCode)
            .put("goals", goals)
            .put("entries", entries)
        resolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { it.write(root.toString(2)) }
            ?: error("Cannot write the file")
    }

    suspend fun restore(resolver: ContentResolver, uri: Uri): RestoreResult = withContext(Dispatchers.IO) {
        val text = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Cannot read the file")
        val root = JSONObject(text)
        require(root.optString("app") == APP_ID) { "Not a Goal Tracker backup" }
        val goalsJson = root.getJSONArray("goals")
        val entriesJson = root.getJSONArray("entries")

        val goals = (0 until goalsJson.length()).map { i ->
            val o = goalsJson.getJSONObject(i)
            GoalEntity(
                id = o.getString("id"),
                name = o.getString("name"),
                targetMinor = o.getLong("targetMinor"),
                startDate = LocalDate.parse(o.getString("startDate")),
                endDate = LocalDate.parse(o.getString("endDate")),
                jarTint = o.getString("jarTint"),
                completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                createdAt = o.getLong("createdAt"),
                updatedAt = o.getLong("updatedAt"),
                deleted = o.optBoolean("deleted", false),
                note = if (o.isNull("note")) null else o.optString("note"),
                sortOrder = o.optLong("sortOrder", 0L),
                pinned = o.optBoolean("pinned", false),
                archived = o.optBoolean("archived", false),
                noDeadline = o.optBoolean("noDeadline", false),
            )
        }
        val entries = (0 until entriesJson.length()).map { i ->
            val o = entriesJson.getJSONObject(i)
            EntryEntity(
                id = o.getString("id"),
                goalId = o.getString("goalId"),
                amountMinor = o.getLong("amountMinor"),
                date = LocalDate.parse(o.getString("date")),
                note = if (o.isNull("note")) null else o.optString("note"),
                createdAt = o.getLong("createdAt"),
                updatedAt = o.getLong("updatedAt"),
                deleted = o.optBoolean("deleted", false),
            )
        }
        database.withTransaction {
            goals.forEach { database.goalDao().upsert(it) }
            entries.forEach { database.entryDao().upsert(it) }
        }
        RestoreResult(goals.count { !it.deleted }, entries.count { !it.deleted })
    }

    private companion object {
        const val APP_ID = "goal-tracker"
        const val FORMAT = 1
    }
}
