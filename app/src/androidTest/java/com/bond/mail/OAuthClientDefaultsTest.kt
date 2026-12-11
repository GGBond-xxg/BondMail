package com.bond.mail

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.mail.data.auth.OAuthClientConfigStore
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID

/** Use isolated files; never replace the phone owner's real OAuth configuration. */
class OAuthClientDefaultsTest {
    private fun withStore(block: (OAuthClientConfigStore, File, Context) -> Unit) {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val files = File(target.cacheDir, "oauth-defaults-${UUID.randomUUID()}").apply { mkdirs() }
        val context = object : ContextWrapper(target) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = files
        }
        try {
            block(OAuthClientConfigStore(context), files, context)
        } finally {
            files.deleteRecursively()
        }
    }

    @Test fun freshInstallUsesBundledClientsForAllOAuthProviders() = withStore { store, _, _ ->
        for (provider in listOf("gmail", "outlook", "m365")) {
            val info = store.info(provider)
            assertTrue(provider, info.configured)
            assertFalse(provider, info.usesCustomConfiguration)
        }
        assertEquals(
            "174649301351-di1b79lu7lo0eo90oq4jnt3irqrpmrs2.apps.googleusercontent.com",
            store.googleClientId(),
        )
        assertNull(store.googleServerClientId())
        assertEquals(
            "bce11a3f-f9ad-425a-bc98-4e9e561e8ba9",
            JSONObject(store.microsoftConfigurationFile().readText()).getString("client_id"),
        )
    }

    @Test fun googleOverrideSurvivesReopenAndCanReturnToBundledClient() = withStore { store, _, target ->
        val customId = "custom-test.apps.googleusercontent.com"
        assertTrue(store.save("gmail", """{"installed":{"client_id":"$customId"}}""").usesCustomConfiguration)
        assertEquals(customId, store.googleClientId())
        val reopened = OAuthClientConfigStore(target)
        assertTrue(reopened.info("gmail").usesCustomConfiguration)
        assertEquals(customId, reopened.googleClientId())
        assertTrue(store.restoreDefault("gmail").configured)
        assertFalse(store.info("gmail").usesCustomConfiguration)
        val bundled = JSONObject(target.assets.open("oauth/gmail.json").bufferedReader().use { it.readText() })
        assertEquals(bundled.getJSONObject("installed").getString("client_id"), store.googleClientId())
    }

    @Test fun microsoftOverrideIsSharedWithM365AndRestoresBundledFile() = withStore { store, _, target ->
        val custom = JSONObject(target.assets.open("oauth/outlook.json").bufferedReader().use { it.readText() })
            .put("client_id", "00000000-0000-0000-0000-000000000001")
        store.save("m365", custom.toString())
        assertTrue(store.info("outlook").usesCustomConfiguration)
        assertTrue(store.microsoftConfigurationFile().name == "microsoft.json")
        store.restoreDefault("outlook")
        assertFalse(store.info("m365").usesCustomConfiguration)
        assertEquals("microsoft.builtin.json", store.microsoftConfigurationFile().name)
        assertEquals("bce11a3f-f9ad-425a-bc98-4e9e561e8ba9",
            JSONObject(store.microsoftConfigurationFile().readText()).getString("client_id"))
    }

    @Test fun corruptOverrideCanBeRecoveredWithoutTouchingOtherProvider() = withStore { store, files, _ ->
        store.save("gmail", """{"client_id":"custom-test.apps.googleusercontent.com"}""")
        val directory = File(files, "oauth_clients")
        File(directory, "microsoft.json").writeText("broken json")
        val invalid = store.info("outlook")
        assertFalse(invalid.configured)
        assertTrue(invalid.usesCustomConfiguration)
        assertNotNull(invalid.errorKey)
        assertTrue(store.restoreDefault("outlook").configured)
        assertTrue(store.info("gmail").usesCustomConfiguration)
        assertEquals("custom-test.apps.googleusercontent.com", store.googleClientId())
    }
}
