package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BankSourcesTest {
    private val sms = "com.google.android.apps.messaging"

    @Test fun onlySmsAppAndChosenAppsAreRead() {
        assertTrue(BankSources.allowed(sms, sms, emptyList(), false, false))
        assertTrue(BankSources.allowed("tj.bank.app", sms, listOf("tj.bank.app"), false, false))
        // Реклама, игры и всё прочее не читаются.
        assertFalse(BankSources.allowed("com.shop.ads", sms, listOf("tj.bank.app"), false, false))
        assertFalse(BankSources.allowed("com.game", null, emptyList(), false, false))
    }

    @Test fun messengersAreNeverRead() {
        assertFalse(BankSources.allowed("org.telegram.messenger", sms, listOf("org.telegram.messenger"), true, true))
        assertFalse(BankSources.allowed("com.whatsapp", "com.whatsapp", emptyList(), false, false))
    }

    @Test fun readAllOpensEverythingExceptMessengers() {
        assertTrue(BankSources.allowed("com.shop.ads", sms, emptyList(), true, false))
    }

    @Test fun shellOnlyInTestBuilds() {
        assertTrue(BankSources.allowed(BankSources.SHELL, sms, emptyList(), false, true))
        assertFalse(BankSources.allowed(BankSources.SHELL, sms, emptyList(), false, false))
    }

    @Test fun listRoundTrip() {
        assertEquals(listOf("a.b", "c.d"), BankSources.parse(" a.b, ,c.d,a.b"))
        assertEquals("a.b,c.d", BankSources.format(listOf("a.b", "c.d", "a.b")))
    }
}
