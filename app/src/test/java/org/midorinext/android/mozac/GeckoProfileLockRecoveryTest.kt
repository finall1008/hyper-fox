package org.midorinext.android.mozac

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption

class GeckoProfileLockRecoveryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun noOpsWhenMozillaDirIsAbsentOrHealthy() {
        val filesDir = tempFolder.newFolder("files")
        val fs = FakeProfileFileSystem()

        val emptyReport = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, logger = {})
        assertTrue(emptyReport.removedStaleLocks.isEmpty())
        assertTrue(emptyReport.recoveredProfiles.isEmpty())

        val profileDir = File(filesDir, "mozilla/abcd1234.default").apply { mkdirs() }
        File(profileDir, "prefs.js").writeText("user_pref(\"test\", true);")

        val healthyReport = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, logger = {})
        assertTrue(healthyReport.removedStaleLocks.isEmpty())
        assertTrue(healthyReport.recoveredProfiles.isEmpty())
        assertEquals("user_pref(\"test\", true);", File(profileDir, "prefs.js").readText())
        assertFalse(File(filesDir, "mozilla/${GeckoProfileLockRecovery.QUARANTINE_DIR_NAME}").exists())
    }

    @Test
    fun removesRemovableStaleLockWithoutMigratingProfile() {
        val filesDir = tempFolder.newFolder("files")
        val profileDir = File(filesDir, "mozilla/abcd1234.default").apply { mkdirs() }
        val prefs = File(profileDir, "prefs.js").apply { writeText("prefs") }
        val lock = File(profileDir, "lock").apply { writeText("127.0.0.1:+9999") }
        val parentLock = File(profileDir, ".parentlock").apply { writeText("") }
        val fs = FakeProfileFileSystem()

        val report = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, logger = {})

        assertEquals(2, report.removedStaleLocks.size)
        assertTrue(report.recoveredProfiles.isEmpty())
        assertFalse(lock.exists())
        assertFalse(parentLock.exists())
        assertEquals("prefs", prefs.readText())
        assertFalse(File(filesDir, "mozilla/${GeckoProfileLockRecovery.QUARANTINE_DIR_NAME}").exists())
    }

    @Test
    fun migratesProfileWhenLockCannotBeUnlinkedDueToSelinuxDenial() {
        val filesDir = tempFolder.newFolder("files")
        val profileDir = File(filesDir, "mozilla/abcd1234.default").apply { mkdirs() }
        File(profileDir, "prefs.js").writeText("saved-prefs")
        val extensionsDir = File(profileDir, "extensions").apply { mkdirs() }
        File(extensionsDir, "ublock.xpi").writeText("addon-bytes")
        val stuckLock = File(profileDir, "lock").apply { writeText("dangling-target") }
        File(profileDir, ".parentlock").writeText("")

        val fs = FakeProfileFileSystem(
            unremovablePaths = setOf(stuckLock.normalizedPath()),
        )

        val report = GeckoProfileLockRecovery.recoverIfNeeded(
            filesDir = filesDir,
            fs = fs,
            clock = { 123456L },
            logger = {},
        )

        assertEquals(listOf(profileDir.canonicalFile), report.recoveredProfiles)
        assertTrue(report.failedProfiles.isEmpty())
        assertFalse(File(profileDir, "lock").exists())
        assertFalse(File(profileDir, ".parentlock").exists())
        assertEquals("saved-prefs", File(profileDir, "prefs.js").readText())
        assertEquals("addon-bytes", File(profileDir, "extensions/ublock.xpi").readText())

        val quarantined = File(filesDir, "mozilla/${GeckoProfileLockRecovery.QUARANTINE_DIR_NAME}/abcd1234.default-123456")
        assertTrue(quarantined.isDirectory)
        assertTrue(File(quarantined, "lock").exists())

        // Subsequent launch must not re-scan the quarantine directory or re-migrate.
        val secondReport = GeckoProfileLockRecovery.recoverIfNeeded(
            filesDir = filesDir,
            fs = fs,
            clock = { 234567L },
            logger = {},
        )
        assertTrue(secondReport.recoveredProfiles.isEmpty())
        assertTrue(secondReport.failedProfiles.isEmpty())
    }

    @Test
    fun detectsAndMigratesDanglingSymlinkWhereFileExistsIsFalse() {
        val filesDir = tempFolder.newFolder("files")
        val profileDir = File(filesDir, "mozilla/symlink.default").apply { mkdirs() }
        File(profileDir, "places.sqlite").writeText("history-db")
        val lockFile = File(profileDir, "lock")
        val createdSymlink = runCatching {
            Files.createSymbolicLink(lockFile.toPath(), File("127.0.0.1:+18150").toPath())
            true
        }.getOrDefault(false)
        if (!createdSymlink) {
            // Windows environments without Developer Mode / symlink privilege fall back to a file;
            // still exercise the exact listNames()-based path via unremovable regular entry.
            lockFile.writeText("127.0.0.1:+18150")
        } else {
            assertFalse("Dangling symlink should report File.exists() == false", lockFile.exists())
        }

        val fs = FakeProfileFileSystem(
            unremovablePaths = setOf(lockFile.normalizedPath()),
        )

        val report = GeckoProfileLockRecovery.recoverIfNeeded(
            filesDir = filesDir,
            fs = fs,
            clock = { 777L },
            logger = {},
        )

        assertEquals(listOf(profileDir.canonicalFile), report.recoveredProfiles)
        assertFalse(Files.exists(lockFile.toPath(), LinkOption.NOFOLLOW_LINKS))
        assertEquals("history-db", File(profileDir, "places.sqlite").readText())
    }

    @Test
    fun completesInterruptedRecoveryWhenOnlyStagingDirRemains() {
        val filesDir = tempFolder.newFolder("files")
        val mozillaDir = File(filesDir, "mozilla").apply { mkdirs() }
        val stagingDir = File(mozillaDir, "${GeckoProfileLockRecovery.RECOVERING_PREFIX}abcd1234.default").apply { mkdirs() }
        File(stagingDir, "prefs.js").writeText("recovered-prefs")
        val fs = FakeProfileFileSystem()

        val report = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, logger = {})

        val profileDir = File(mozillaDir, "abcd1234.default")
        assertEquals(listOf(profileDir.canonicalFile), report.recoveredProfiles)
        assertFalse(stagingDir.exists())
        assertEquals("recovered-prefs", File(profileDir, "prefs.js").readText())
    }

    @Test
    fun resumesInterruptedRecoveryWhenBothProfileAndStagingExist() {
        val filesDir = tempFolder.newFolder("files")
        val mozillaDir = File(filesDir, "mozilla").apply { mkdirs() }
        val profileDir = File(mozillaDir, "abcd1234.default").apply { mkdirs() }
        val stagingDir = File(mozillaDir, "${GeckoProfileLockRecovery.RECOVERING_PREFIX}abcd1234.default").apply { mkdirs() }
        File(stagingDir, "already-moved.sqlite").writeText("moved-first")
        File(profileDir, "remaining.js").writeText("moved-second")
        val stuckLock = File(profileDir, "lock").apply { writeText("locked") }

        val fs = FakeProfileFileSystem(unremovablePaths = setOf(stuckLock.normalizedPath()))

        val report = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, clock = { 999L }, logger = {})

        assertEquals(listOf(profileDir.canonicalFile), report.recoveredProfiles)
        assertFalse(stagingDir.exists())
        assertEquals("moved-first", File(profileDir, "already-moved.sqlite").readText())
        assertEquals("moved-second", File(profileDir, "remaining.js").readText())
        assertFalse(File(profileDir, "lock").exists())
    }

    @Test
    fun rollsBackMovedEntriesIfQuarantineRenameFails() {
        val filesDir = tempFolder.newFolder("files")
        val profileDir = File(filesDir, "mozilla/abcd1234.default").apply { mkdirs() }
        File(profileDir, "prefs.js").writeText("important-data")
        val stuckLock = File(profileDir, "lock").apply { writeText("locked") }

        val fs = FakeProfileFileSystem(
            unremovablePaths = setOf(stuckLock.normalizedPath()),
            unrenamablePaths = setOf(profileDir.normalizedPath()),
        )

        val report = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, clock = { 555L }, logger = {})

        assertTrue(report.recoveredProfiles.isEmpty())
        assertEquals(listOf(profileDir.canonicalFile), report.failedProfiles)
        assertEquals("important-data", File(profileDir, "prefs.js").readText())
        assertFalse(File(filesDir, "mozilla/${GeckoProfileLockRecovery.RECOVERING_PREFIX}abcd1234.default").exists())
    }

    @Test
    fun discoversCustomProfilePathFromProfilesIni() {
        val filesDir = tempFolder.newFolder("files")
        val mozillaDir = File(filesDir, "mozilla").apply { mkdirs() }
        File(mozillaDir, "profiles.ini").writeText(
            """
            [General]
            StartWithLastProfile=1

            [Profile0]
            Name=custom
            IsRelative=1
            Path=nested/custom.profile
            Default=1
            """.trimIndent(),
        )
        val nestedProfile = File(mozillaDir, "nested/custom.profile").apply { mkdirs() }
        File(nestedProfile, "cookies.sqlite").writeText("cookies")
        val stuckLock = File(nestedProfile, "lock").apply { writeText("locked") }

        val fs = FakeProfileFileSystem(unremovablePaths = setOf(stuckLock.normalizedPath()))

        val report = GeckoProfileLockRecovery.recoverIfNeeded(filesDir, fs, clock = { 888L }, logger = {})

        assertEquals(listOf(nestedProfile.canonicalFile), report.recoveredProfiles)
        assertEquals("cookies", File(nestedProfile, "cookies.sqlite").readText())
        assertFalse(File(nestedProfile, "lock").exists())
    }

    private class FakeProfileFileSystem(
        private val unremovablePaths: Set<String> = emptySet(),
        private val unrenamablePaths: Set<String> = emptySet(),
    ) : GeckoProfileLockRecovery.ProfileFileSystem {
        override fun isDirectory(file: File): Boolean =
            Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)

        override fun listNames(dir: File): List<String>? = dir.list()?.toList()

        override fun remove(file: File): Boolean {
            if (file.normalizedPath() in unremovablePaths) return false
            return runCatching {
                Files.deleteIfExists(file.toPath())
                true
            }.getOrDefault(false)
        }

        override fun rename(from: File, to: File): Boolean {
            if (from.normalizedPath() in unrenamablePaths) return false
            return runCatching {
                Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE)
                true
            }.recoverCatching {
                Files.move(from.toPath(), to.toPath())
                true
            }.getOrDefault(false)
        }

        override fun mkdirs(dir: File): Boolean = isDirectory(dir) || dir.mkdirs() || isDirectory(dir)

        override fun readText(file: File): String? = runCatching { file.readText() }.getOrNull()
    }
}

private fun File.normalizedPath(): String = toPath().toAbsolutePath().normalize().toString()
