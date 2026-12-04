package com.bond.mail.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** One global, disposable body window. Drafts and unsent messages are never cache entries. */
internal const val MESSAGE_BODY_CACHE_LIMIT = 100
internal const val MAX_MESSAGE_BODY_CACHE_LIMIT = 10_000

@Entity(tableName = "message_body_cache_policy")
data class MessageBodyCachePolicy(@PrimaryKey val id: Int = 1, val maxBodies: Int = MESSAGE_BODY_CACHE_LIMIT)

internal const val BODY_CACHE_LIMIT_EXPRESSION =
    "COALESCE((SELECT maxBodies FROM message_body_cache_policy WHERE id = 1), 100)"

@Entity(
    tableName = "message_body_cache_access",
    foreignKeys = [ForeignKey(entity = MessageEntity::class, parentColumns = ["id"],
        childColumns = ["messageId"], onDelete = ForeignKey.CASCADE)],
)
data class MessageBodyCacheAccess(
    @PrimaryKey val messageId: String,
    val lastAccessedAt: Long,
)

internal const val SEED_BODY_CACHE_SQL = """
    INSERT OR IGNORE INTO message_body_cache_access(messageId, lastAccessedAt)
    SELECT id, receivedAt FROM messages
    WHERE deliveryState = 'REMOTE' AND folderType != 'DRAFTS' AND bodyLoaded = 1
"""

internal const val EVICT_BODY_CACHE_SQL = """
    UPDATE messages SET bodyText = '', bodyHtml = NULL, bodyLoaded = 0,
        bodyParserVersion = 0, htmlContentHash = NULL
    WHERE id IN (
        SELECT m.id FROM messages m
        LEFT JOIN message_body_cache_access a ON a.messageId = m.id
        WHERE m.deliveryState = 'REMOTE' AND m.folderType != 'DRAFTS' AND m.bodyLoaded = 1
        ORDER BY COALESCE(a.lastAccessedAt, m.receivedAt) DESC, m.receivedAt DESC, m.id DESC
        LIMIT -1 OFFSET $BODY_CACHE_LIMIT_EXPRESSION
    )
"""

internal const val PRUNE_BODY_CACHE_ACCESS_SQL = """
    DELETE FROM message_body_cache_access WHERE messageId NOT IN (
        SELECT id FROM messages WHERE deliveryState = 'REMOTE' AND folderType != 'DRAFTS' AND bodyLoaded = 1
    )
"""

val MESSAGE_BODY_CACHE_MIGRATION = object : Migration(13, 14) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("""CREATE TABLE IF NOT EXISTS message_body_cache_access (
            messageId TEXT NOT NULL, lastAccessedAt INTEGER NOT NULL, PRIMARY KEY(messageId),
            FOREIGN KEY(messageId) REFERENCES messages(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
        // Legacy mail has no access history; retain its newest bodies on this first upgrade.
        database.execSQL(SEED_BODY_CACHE_SQL)
        // Version 14 predates the configurable policy table.
        database.execSQL(EVICT_BODY_CACHE_SQL.replace(BODY_CACHE_LIMIT_EXPRESSION, MESSAGE_BODY_CACHE_LIMIT.toString()))
        database.execSQL(PRUNE_BODY_CACHE_ACCESS_SQL)
    }
}

val MESSAGE_BODY_CACHE_POLICY_MIGRATION = object : Migration(14, 15) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("""CREATE TABLE IF NOT EXISTS message_body_cache_policy (
            id INTEGER NOT NULL, maxBodies INTEGER NOT NULL, PRIMARY KEY(id))""")
    }
}
