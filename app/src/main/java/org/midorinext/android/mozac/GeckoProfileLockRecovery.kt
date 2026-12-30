package org.midorinext.android.mozac

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.util.Log
import java.io.File

/**
 * Guards against un-unlinkable Gecko profile lock files (most commonly a dangling `lock` symlink
 * restored by a backup/migration tool without the app's SELinux MCS categories).
 *
 * When Gecko cannot `readlink`/`unlink` an existing `lock` symlink on startup, it retries for
 * ~5 seconds and then shuts down `GeckoRuntime`, causing `GeckoEngine` to crash the app on every
 * launch. Because the parent profile directory itself still carries the app's SELinux label, we
 * can preserve all user profile data by atomically moving every other entry into a fresh sibling
 * directory, quarantining the old directory holding only the stuck lock, and swapping the fresh
 * directory back into place before `GeckoRuntime.create()` runs.
 */
internal object GeckoProfileLockRecovery {
    private const val TAG = "GeckoProfileLock"
    internal const val MOZILLA_DIR_NAME = "mozilla"
    internal const val PROFILES_INI_NAME = "profiles.ini"
    internal const val RECOVERING_PREFIX = ".recovering-"
    internal const val QUARANTINE_DIR_NAME = ".quarantined-profiles"
    private val LOCK_ENTRY_NAMES = setOf("lock", ".parentlock")

    data class RecoveryReport(
        val removedStaleLocks: List<File> = emptyList(),
        val recoveredProfiles: List<File> = emptyList(),
        val failedProfiles: List<File> = emptyList(),
    )

    internal interface ProfileFileSystem {
        fun isDirectory(file: File): Boolean
        fun listNames(dir: File): List<String>?
        fun remove(file: File): Boolean
        fun rename(from: File, to: File): Boolean
        fun mkdirs(dir: File): Boolean
        fun readText(file: File): String?
    }

    private object AndroidProfileFileSystem : ProfileFileSystem {
        override fun isDirectory(file: File): Boolean = try {
            OsConstants.S_ISDIR(Os.lstat(file.path).st_mode)
        } catch (_: ErrnoException) {
            false
        }

        override fun listNames(dir: File): List<String>? = dir.list()?.toList()

        override fun remove(file: File): Boolean = try {
            Os.remove(file.path)
            true
        } catch (e: ErrnoException) {
            e.errno == OsConstants.ENOENT
        }

        override fun rename(from: File, to: File): Boolean = try {
            Os.rename(from.path, to.path)
            true
        } catch (_: ErrnoException) {
            false
        }

        override fun mkdirs(dir: File): Boolean = isDirectory(dir) || dir.mkdirs() || isDirectory(dir)

        override fun readText(file: File): String? = runCatching { file.readText() }.getOrNull()
    }

    fun recoverIfNeeded(
        filesDir: File,
        fs: ProfileFileSystem = AndroidProfileFileSystem,
        clock: () -> Long = System::currentTimeMillis,
        logger: (String) -> Unit = { message -> Log.w(TAG, message) },
    ): RecoveryReport {
        return runCatching {
            recoverProfiles(filesDir, fs, clock, logger)
        }.onFailure { error ->
            runCatching { logger("Profile lock check failed: ${error.message}") }
        }.getOrDefault(RecoveryReport())
    }

    private fun recoverProfiles(
        filesDir: File,
        fs: ProfileFileSystem,
        clock: () -> Long,
        logger: (String) -> Unit,
    ): RecoveryReport {
        val mozillaDir = File(filesDir, MOZILLA_DIR_NAME)
        if (!fs.isDirectory(mozillaDir)) {
            return RecoveryReport()
        }

        val removedStaleLocks = mutableListOf<File>()
        val recoveredProfiles = mutableListOf<File>()
        val failedProfiles = mutableListOf<File>()

        for (profileDir in discoverCandidateProfileDirs(filesDir, mozillaDir, fs)) {
            val parentDir = profileDir.parentFile ?: continue
            val stagingDir = File(parentDir, RECOVERING_PREFIX + profileDir.name)
            val hasProfileDir = fs.isDirectory(profileDir)
            val hasStagingDir = fs.isDirectory(stagingDir)

            if (!hasProfileDir && hasStagingDir) {
                if (fs.rename(stagingDir, profileDir)) {
                    logger("Completed interrupted profile recovery for ${profileDir.name}")
                    recoveredProfiles += profileDir
                } else {
                    logger("Failed to promote staging directory for ${profileDir.name}")
                    failedProfiles += profileDir
                }
                continue
            }

            if (hasProfileDir && hasStagingDir) {
                logger("Resuming interrupted profile recovery for ${profileDir.name}")
                if (migrateProfileDirectory(profileDir, stagingDir, parentDir, fs, clock, logger)) {
                    recoveredProfiles += profileDir
                } else {
                    failedProfiles += profileDir
                }
                continue
            }

            if (!hasProfileDir) {
                continue
            }

            val entries = fs.listNames(profileDir) ?: continue
            val presentLocks = entries.filter { it in LOCK_ENTRY_NAMES }
            if (presentLocks.isEmpty()) {
                continue
            }

            var hasUnremovableLock = false
            for (lockName in presentLocks) {
                val lockFile = File(profileDir, lockName)
                if (fs.remove(lockFile)) {
                    removedStaleLocks += lockFile
                } else {
                    hasUnremovableLock = true
                }
            }

            if (hasUnremovableLock) {
                logger("Detected unremovable Gecko lock in ${profileDir.name}; migrating profile directory")
                if (migrateProfileDirectory(profileDir, stagingDir, parentDir, fs, clock, logger)) {
                    recoveredProfiles += profileDir
                } else {
                    failedProfiles += profileDir
                }
            }
        }

        return RecoveryReport(
            removedStaleLocks = removedStaleLocks,
            recoveredProfiles = recoveredProfiles,
            failedProfiles = failedProfiles,
        )
    }

    private fun discoverCandidateProfileDirs(
        filesDir: File,
        mozillaDir: File,
        fs: ProfileFileSystem,
    ): Set<File> {
        val candidates = LinkedHashSet<File>()
        val canonicalFilesDir = runCatching { filesDir.canonicalFile }.getOrNull()
        val canonicalMozillaDir = runCatching { mozillaDir.canonicalFile }.getOrNull()

        val iniText = fs.readText(File(mozillaDir, PROFILES_INI_NAME))
        if (iniText != null) {
            for (dir in parseProfilesIni(iniText, mozillaDir)) {
                val canonicalDir = runCatching { dir.canonicalFile }.getOrNull() ?: continue
                if (canonicalFilesDir != null && isSafeProfileCandidate(canonicalDir, canonicalFilesDir, canonicalMozillaDir)) {
                    candidates += canonicalDir
                }
            }
        }

        for (entryName in fs.listNames(mozillaDir).orEmpty()) {
            when {
                entryName.startsWith(RECOVERING_PREFIX) -> {
                    val targetName = entryName.removePrefix(RECOVERING_PREFIX)
                    if (targetName.isNotEmpty() && !targetName.startsWith(".")) {
                        val target = File(mozillaDir, targetName)
                        candidates += runCatching { target.canonicalFile }.getOrDefault(target)
                    }
                }
                !entryName.startsWith(".") -> {
                    val child = File(mozillaDir, entryName)
                    if (fs.isDirectory(child)) {
                        candidates += runCatching { child.canonicalFile }.getOrDefault(child)
                    }
                }
            }
        }

        return candidates
    }

    private fun isSafeProfileCandidate(
        candidate: File,
        canonicalFilesDir: File,
        canonicalMozillaDir: File?,
    ): Boolean {
        if (candidate.name.startsWith(".")) return false
        if (candidate == canonicalFilesDir || candidate == canonicalMozillaDir) return false
        return candidate.path.startsWith(canonicalFilesDir.path + File.separator)
    }

    internal fun parseProfilesIni(iniContent: String, mozillaDir: File): List<File> {
        val result = mutableListOf<File>()
        var currentPath: String? = null
        var currentIsRelative = true

        fun flushSection() {
            val path = currentPath?.takeIf { it.isNotBlank() }
            if (path != null) {
                result += if (currentIsRelative) File(mozillaDir, path) else File(path)
            }
            currentPath = null
            currentIsRelative = true
        }

        for (rawLine in iniContent.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) continue
            if (line.startsWith("[") && line.endsWith("]")) {
                flushSection()
                continue
            }
            val eqIndex = line.indexOf('=')
            if (eqIndex <= 0) continue
            val key = line.substring(0, eqIndex).trim()
            val value = line.substring(eqIndex + 1).trim()
            when {
                key.equals("Path", ignoreCase = true) -> currentPath = value
                key.equals("IsRelative", ignoreCase = true) -> currentIsRelative = value != "0"
            }
        }
        flushSection()
        return result
    }

    private fun migrateProfileDirectory(
        profileDir: File,
        stagingDir: File,
        parentDir: File,
        fs: ProfileFileSystem,
        clock: () -> Long,
        logger: (String) -> Unit,
    ): Boolean {
        if (!fs.mkdirs(stagingDir)) {
            logger("Unable to create recovery staging directory for ${profileDir.name}")
            return false
        }

        val alreadyInStaging = fs.listNames(stagingDir)?.toMutableSet() ?: mutableSetOf()
        val entries = fs.listNames(profileDir) ?: return false
        val movedInThisAttempt = mutableListOf<String>()

        for (entryName in entries) {
            if (entryName in LOCK_ENTRY_NAMES || entryName in alreadyInStaging) {
                continue
            }
            val source = File(profileDir, entryName)
            val destination = File(stagingDir, entryName)
            if (fs.rename(source, destination)) {
                movedInThisAttempt += entryName
                alreadyInStaging += entryName
            } else {
                logger("Skipped unmovable entry '$entryName' while recovering ${profileDir.name}")
            }
        }

        val quarantineRoot = File(parentDir, QUARANTINE_DIR_NAME)
        if (!fs.mkdirs(quarantineRoot)) {
            rollback(profileDir, stagingDir, movedInThisAttempt, fs)
            logger("Unable to create quarantine directory for ${profileDir.name}")
            return false
        }

        val quarantineDir = allocateQuarantineDir(quarantineRoot, profileDir.name, clock, fs)
        if (!fs.rename(profileDir, quarantineDir)) {
            rollback(profileDir, stagingDir, movedInThisAttempt, fs)
            logger("Unable to quarantine locked profile directory ${profileDir.name}")
            return false
        }

        if (!fs.rename(stagingDir, profileDir)) {
            logger("Quarantined ${profileDir.name} but failed to promote staging directory")
            return false
        }

        logger("Recovered Gecko profile ${profileDir.name} (quarantined stuck lock in ${quarantineDir.name})")
        return true
    }

    private fun allocateQuarantineDir(
        quarantineRoot: File,
        profileName: String,
        clock: () -> Long,
        fs: ProfileFileSystem,
    ): File {
        val baseName = "$profileName-${clock()}"
        var candidate = File(quarantineRoot, baseName)
        var suffix = 1
        while (fs.isDirectory(candidate)) {
            candidate = File(quarantineRoot, "$baseName-$suffix")
            suffix++
        }
        return candidate
    }

    private fun rollback(
        profileDir: File,
        stagingDir: File,
        movedEntries: List<String>,
        fs: ProfileFileSystem,
    ) {
        for (entryName in movedEntries) {
            fs.rename(File(stagingDir, entryName), File(profileDir, entryName))
        }
        if (fs.listNames(stagingDir)?.isEmpty() == true) {
            fs.remove(stagingDir)
        }
    }
}
