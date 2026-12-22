package com.ltandev.chiakhoan.core

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.util.UUID

class HistoryTest {
    @get:Rule val temp = TemporaryFolder()
    private fun repo() = HistoryRepository(temp.root.toPath().resolve("private/history.json"))
    private fun record() = AllocationRecord.create(AllocationRequest("Tiền ăn", AllocationTarget.PEOPLE,
        SplitMethod.EQUAL, 1_000_000, listOf(AllocationEntry("An"), AllocationEntry("Bình"), AllocationEntry("Chi"))))

    @Test fun readingDoesNotCreateData() {
        val repository = repo()
        assertTrue(repository.load().isEmpty())
        assertFalse(Files.exists(repository.file.parent))
    }
    @Test fun saveReadDeduplicateAndDelete() {
        val repository = repo()
        val first = record()
        assertEquals(listOf(first), repository.save(first))
        assertEquals(listOf(first), repository.save(first))
        assertEquals(listOf(first), repository.load())
        assertTrue(repository.delete(first.id).isEmpty())
        assertFalse(Files.exists(repository.file))
    }
    @Test fun corruptHistoryIsNotOverwritten() {
        val repository = repo()
        Files.createDirectories(repository.file.parent)
        val damaged = "private damaged history".toByteArray()
        Files.write(repository.file, damaged)
        assertThrows(Exception::class.java) { repository.save(record()) }
        assertArrayEquals(damaged, Files.readAllBytes(repository.file))
        repository.clear()
        assertTrue(repository.load().isEmpty())
    }
    @Test fun historyLimitDoesNotSilentlyDropOldRecords() {
        val repository = repo()
        val first = record()
        repeat(HistoryRepository.LIMIT) { i -> repository.save(first.copy(id = UUID.randomUUID().toString(), createdAtMillis = 1000L + i)) }
        val original = Files.readAllBytes(repository.file)
        assertThrows(IllegalArgumentException::class.java) { repository.save(record()) }
        assertArrayEquals(original, Files.readAllBytes(repository.file))
        assertEquals(100, repository.load().size)
        assertEquals(1099L, repository.load().first().createdAtMillis)
    }
    @Test fun forgedResultCannotBeSaved() {
        val repository = repo()
        val record = record()
        assertThrows(IllegalArgumentException::class.java) {
            repository.save(record.copy(result = record.result.copy(unallocatedDong = 1)))
        }
        assertFalse(Files.exists(repository.file))
    }
    @Test fun clearMissingHistoryDoesNotCreateDirectories() {
        val repository = repo()
        repository.clear()
        assertFalse(Files.exists(repository.file.parent))
    }
}
