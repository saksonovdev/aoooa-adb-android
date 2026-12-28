package com.aoooa.adb

import com.aoooa.adb.util.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlusVersionTest {
    private val version = requireNotNull(
        Regex("""(\d{4}\.\d{2}\.\d{2})-([1-9]\d?)\(v(.+)\)""").matchEntire(BuildConfig.VERSION_NAME)
    ) { "Unexpected ADB+ version: ${BuildConfig.VERSION_NAME}" }

    @Test fun dailyRevisionIsPresentInBothAndroidVersionFields() {
        assertEquals("com.github.saksonovdev.aoooa.adb", BuildConfig.APPLICATION_ID)
        val (date, revision) = version.destructured
        val expected = date.replace(".", "") + revision.padStart(2, '0')
        assertEquals(expected.toInt(), BuildConfig.VERSION_CODE)
        assertTrue(BuildConfig.VERSION_CODE > 202612281) // Last build without a revision suffix.
        assertTrue(BuildConfig.VERSION_CODE <= 2_100_000_000)
    }

    @Test fun upstreamReleasesDoNotPromptForAnIncompatibleApk() {
        val local = BuildConfig.VERSION_NAME
        val base = version.groupValues[3]

        val newer = "${base.substringBefore('.').toInt() + 1}.0.0"
        for (remote in listOf(base, newer)) {
            val remoteHash = "a".repeat(64)
            val localHash = "b".repeat(64)
            assertTrue(UpdateChecker.shouldTriggerUpdate(remote, base, remoteHash, localHash))
            assertFalse(UpdateChecker.shouldTriggerUpdate(remote, local, remoteHash, localHash))
            assertFalse(UpdateChecker.shouldTriggerUpdate(remote, local, null, null))
        }
    }
}
