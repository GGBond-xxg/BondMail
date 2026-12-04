package com.bond.mail

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.mail.data.db.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class MessageBodyCacheTest {
    @Test fun changingLimitPrunesImmediatelyAndControlsFutureWritesWithoutResettingOnClear() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MailDatabase::class.java).build()
        try {
            val dao=db.messageDao()
            assertEquals(100,dao.bodyCacheLimit())
            dao.upsertAll((1..120).map { message(it) })
            dao.setBodyCacheLimit(25)
            assertEquals(25,cached(db))
            assertEquals(120,count(db,"SELECT COUNT(*) FROM messages"))
            dao.upsertAll((121..170).map { message(it) })
            assertEquals(25,cached(db))
            dao.setBodyCacheLimit(200)
            assertEquals("Raising the limit must not download old bodies",25,cached(db))
            dao.clearBodyCache()
            assertEquals(200,dao.bodyCacheLimit())
            for (invalid in listOf(0,-1,10001)) {
                try { dao.setBodyCacheLimit(invalid); fail("Invalid cache limit accepted") }
                catch (_: IllegalArgumentException) { }
            }
            assertEquals(200,dao.bodyCacheLimit())
        } finally { db.close() }
    }

    @Test fun chosenLimitSurvivesDatabaseReopen() = runBlocking {
        val name="cache-policy-${java.util.UUID.randomUUID()}.db"
        var db=Room.databaseBuilder(context,MailDatabase::class.java,name).build()
        try {
            db.messageDao().setBodyCacheLimit(12)
            db.close()
            db=Room.databaseBuilder(context,MailDatabase::class.java,name).build()
            assertEquals(12,db.messageDao().bodyCacheLimit())
            db.messageDao().upsertAll((1..30).map { message(it) })
            assertEquals(12,cached(db))
        } finally { db.close();context.deleteDatabase(name) }
    }
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun message(i: Int, folder: String = "INBOX", state: String = "REMOTE") = MessageEntity(
        id = "mail-$i", accountId = "account-${i % 3}", folderType = folder, remoteFolder = folder,
        remoteUid = i.toLong(), senderName = "Sender", senderAddress = "sender@example.test",
        subject = "Mail $i", preview = "Preserved preview", bodyText = "Body $i", bodyHtml = "<p>Body $i</p>",
        bodyParserVersion = 9, receivedAt = i.toLong(), unread = true, starred = true, hasAttachments = true,
        attachmentsJson = "[{\"id\":\"attachment-$i\"}]", htmlContentHash = "hash-$i", deliveryState = state,
    )

    private fun count(db: MailDatabase, sql: String): Int = db.openHelper.readableDatabase.query(sql).use {
        assertTrue(it.moveToFirst()); it.getInt(0)
    }
    private fun cached(db: MailDatabase) = count(db,
        "SELECT COUNT(*) FROM messages WHERE deliveryState='REMOTE' AND folderType!='DRAFTS' AND bodyLoaded=1")

    @Test fun batchWritesKeepOneHundredAcrossAccountsWithoutDeletingMailOrLocalDrafts() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MailDatabase::class.java).build()
        try {
            val dao = db.messageDao()
            dao.upsertAll((1..120).map { message(it) } +
                (121..125).map { message(it, folder = "DRAFTS") } +
                (126..130).map { message(it, state = "QUEUED") })
            assertEquals(100, cached(db))
            assertEquals(130, count(db, "SELECT COUNT(*) FROM messages"))
            for (i in 1..130) {
                val row = dao.byId("mail-$i")!!
                if (i <= 20) {
                    assertFalse(row.bodyLoaded); assertEquals("", row.bodyText); assertNull(row.bodyHtml)
                    assertEquals(0, row.bodyParserVersion); assertNull(row.htmlContentHash)
                    assertEquals("Preserved preview", row.preview)
                    assertTrue(row.unread); assertTrue(row.starred)
                    assertEquals(message(i).attachmentsJson, row.attachmentsJson)
                } else assertEquals(message(i).bodyText, row.bodyText)
            }
            assertEquals(100, count(db, "SELECT COUNT(*) FROM message_body_cache_access"))
        } finally { db.close() }
    }

    @Test fun readingPromotesOldMailWhileMetadataUpdatesDoNotAndEvictedMailCanReload() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MailDatabase::class.java).build()
        try {
            val dao = db.messageDao()
            dao.upsertAll((1..100).map { message(it) })
            dao.touchBodyCache("mail-1", System.currentTimeMillis() + 10_000)
            dao.upsert(message(2).copy(unread = false))
            dao.upsert(message(101))
            assertTrue(dao.byId("mail-1")!!.bodyLoaded)
            assertFalse("Metadata updates must not promote an old cache entry", dao.byId("mail-2")!!.bodyLoaded)
            assertFalse(dao.byId("mail-2")!!.unread)
            dao.upsert(message(2).copy(bodyText = "Reloaded from server"))
            assertEquals("Reloaded from server", dao.byId("mail-2")!!.bodyText)
            assertFalse(dao.byId("mail-3")!!.bodyLoaded)
            assertEquals(100, cached(db))
            dao.clearBodyCache()
            assertEquals(0, cached(db))
            assertEquals(0, count(db, "SELECT COUNT(*) FROM message_body_cache_access"))
            dao.upsert(message(2))
            assertTrue(dao.byId("mail-2")!!.bodyLoaded)
            dao.deleteById("mail-2")
            assertEquals(0, count(db, "SELECT COUNT(*) FROM message_body_cache_access"))
        } finally { db.close() }
    }

    @Test fun concurrentDownloadsCannotExceedTheGlobalLimit() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MailDatabase::class.java).build()
        try {
            coroutineScope { (1..140).map { i -> async(Dispatchers.IO) { db.messageDao().upsert(message(i)) } }.awaitAll() }
            assertEquals(100, cached(db))
            assertEquals(140, count(db, "SELECT COUNT(*) FROM messages"))
            assertEquals(100, count(db, "SELECT COUNT(*) FROM message_body_cache_access"))
        } finally { db.close() }
    }

    @Test fun versionThirteenUpgradePrunesLegacyBodiesAndPreservesDraftsAndMetadata() = runBlocking {
        val name = "body-cache-migration-${java.util.UUID.randomUUID()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name).callback(object : SupportSQLiteOpenHelper.Callback(13) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    InstrumentationRegistry.getInstrumentation().context.assets.open("schema-v11.sql")
                        .bufferedReader().use { it.readText() }.split(';').filter(String::isNotBlank).forEach(db::execSQL)
                    PRODUCTIVITY_MIGRATION.migrate(db); HTML_OUTBOX_MIGRATION.migrate(db)
                    for (i in 1..122) db.execSQL("""INSERT INTO messages
                        (id,accountId,folderType,remoteFolder,remoteUid,senderName,senderAddress,recipients,cc,subject,
                         preview,bodyText,bodyHtml,receivedAt,unread,starred,hasAttachments,remoteImageAllowed,deliveryState)
                        VALUES (?, 'test', ?, 'INBOX', ?, 'Sender', 'sender@example.test', '', '', 'Subject',
                                'Preview', 'Keep body', '<p>Keep HTML</p>', ?, 1, 1, 0, 0, ?)""",
                        arrayOf<Any>("legacy-$i", if (i == 121) "DRAFTS" else "INBOX", i, i,
                            if (i == 122) "QUEUED" else "REMOTE"))
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build())
        var migrated: MailDatabase? = null
        try {
            helper.writableDatabase; helper.close()
            val db = Room.databaseBuilder(context, MailDatabase::class.java, name)
                .addMigrations(MESSAGE_BODY_CACHE_MIGRATION, MESSAGE_BODY_CACHE_POLICY_MIGRATION).build().also { migrated = it }
            assertEquals(100, cached(db))
            assertEquals(122, count(db, "SELECT COUNT(*) FROM messages"))
            assertFalse(db.messageDao().byId("legacy-20")!!.bodyLoaded)
            assertTrue(db.messageDao().byId("legacy-21")!!.bodyLoaded)
            assertEquals("Keep body", db.messageDao().byId("legacy-121")!!.bodyText)
            assertEquals("Keep body", db.messageDao().byId("legacy-122")!!.bodyText)
            assertTrue(db.messageDao().byId("legacy-1")!!.starred)
        } finally { helper.close(); migrated?.close(); context.deleteDatabase(name) }
    }

    /** Explicit device check, without exporting private bodies or changing read flags. */
    @Test fun auditInstalledCacheWhenExplicitlyRequested() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("auditBodyCache") == "true")
        val container = (context.applicationContext as MailApplication).container
        container.repository.preloadStartupSnapshot()
        val db = container.database
        assertTrue(cached(db) <= db.messageDao().bodyCacheLimit())
        InstrumentationRegistry.getInstrumentation().sendStatus(0, android.os.Bundle().apply {
            putString("stream", "\nInstalled cache: ${cached(db)} bodies, " +
                "${count(db, "SELECT COUNT(*) FROM messages")} message rows\n")
        })
    }
}
