package com.aoooa.adb

import com.aoooa.adb.util.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlusVersionTest {
    @Test fun upstreamReleasesDoNotPromptForAnIncompatibleApk() {
        assertEquals("com.github.saksonovdev.aoooa.adb", BuildConfig.APPLICATION_ID)
        val local = BuildConfig.VERSION_NAME
        val version = requireNotNull(Regex("""(\d{4}\.\d{2}\.\d{2})(?:\.([2-9]))?\(v(.+)\)""").matchEntire(local))
        val (date, revision, base) = version.destructured
        val code = date.replace(".", "") + revision.ifEmpty { "1" }
        assertEquals(code.toInt(), BuildConfig.VERSION_CODE)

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
