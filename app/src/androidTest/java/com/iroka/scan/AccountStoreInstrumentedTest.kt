package com.iroka.scan

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.iroka.scan.account.AccountStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountStoreInstrumentedTest {
    @Test
    fun localRegistrationLoginProfileAndPassphraseLifecycle() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("iroka_scan_account_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
        val store = AccountStore(context)

        val created = store.register(
            "Offline Tester",
            "offline-${System.currentTimeMillis()}@example.test",
            "correct horse battery".toCharArray(),
        ).getOrThrow()
        assertEquals("Offline Tester", created.displayName)
        assertTrue(store.hasAccount())
        assertEquals(created.email, store.currentProfile()?.email)
        val storedRecord = context.getSharedPreferences("iroka_scan_account_v1", Context.MODE_PRIVATE)
            .getString("encrypted_account_record", "").orEmpty()
        assertFalse(storedRecord.contains("correct horse battery"))
        assertFalse(store.login(created.email, "incorrect passphrase".toCharArray()).isSuccess)

        assertTrue(store.logout().isSuccess)
        assertNull(store.currentProfile())

        val signedIn = store.login(created.email, "correct horse battery".toCharArray()).getOrThrow()
        assertEquals(created.email, signedIn.email)

        val updated = store.updateProfile("Updated Tester", created.email).getOrThrow()
        assertEquals("Updated Tester", updated.displayName)

        assertTrue(store.changePassword(
            "correct horse battery".toCharArray(),
            "a new secure passphrase".toCharArray(),
        ).isSuccess)
        assertTrue(store.logout().isSuccess)
        assertFalse(store.currentProfile() != null)

        assertEquals(
            "Updated Tester",
            store.login(created.email, "a new secure passphrase".toCharArray()).getOrThrow().displayName,
        )
        assertTrue(store.logout().isSuccess)
        context.getSharedPreferences("iroka_scan_account_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }
}
