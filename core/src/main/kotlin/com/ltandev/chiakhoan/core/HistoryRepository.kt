package com.ltandev.chiakhoan.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.UUID

@Serializable data class AllocationRecord(
    val id: String,
    val createdAtMillis: Long,
    val request: AllocationRequest,
    val result: AllocationResult,
) {
    companion object {
        fun create(request: AllocationRequest) = AllocationRecord(
            UUID.randomUUID().toString(), System.currentTimeMillis(), request,
            AllocationEngine.calculate(request),
        )
    }
}
@Serializable private data class Archive(val version: Int = 1, val records: List<AllocationRecord>)

/** Local-only persistence. Reads never create files; save/delete are explicit. */
class HistoryRepository(val file: Path) {
    companion object { const val LIMIT = 100; const val MAX_BYTES = 2_000_000L }
    private val json = Json { encodeDefaults = true }

    @Synchronized fun load(): List<AllocationRecord> {
        if (!Files.exists(file)) return emptyList()
        require(Files.size(file) <= MAX_BYTES) { "Dữ liệu lịch sử vượt giới hạn." }
        val archive = json.decodeFromString<Archive>(String(Files.readAllBytes(file), Charsets.UTF_8))
        require(archive.version == 1) { "Phiên bản dữ liệu chưa được hỗ trợ." }
        require(archive.records.size <= LIMIT)
        require(archive.records.map { it.id }.distinct().size == archive.records.size)
        archive.records.forEach { record ->
            require(UUID.fromString(record.id).toString() == record.id)
            require(record.createdAtMillis > 0)
            require(record.request.entries.all { it.label == it.label.trim() })
            require(AllocationEngine.calculate(record.request) == record.result)
        }
        return archive.records.sortedByDescending { it.createdAtMillis }
    }

    @Synchronized fun save(record: AllocationRecord): List<AllocationRecord> {
        require(AllocationEngine.calculate(record.request) == record.result)
        require(record.request.entries.all { it.label == it.label.trim() })
        require(UUID.fromString(record.id).toString() == record.id && record.createdAtMillis > 0)
        val existing = load() // Corrupt data must not be silently overwritten.
        require(existing.any { it.id == record.id } || existing.size < LIMIT) {
            "Lịch sử đã đủ $LIMIT bản. Hãy xóa một bản trước khi lưu thêm."
        }
        val updated = (existing.filterNot { it.id == record.id } + record).sortedByDescending { it.createdAtMillis }
        write(updated)
        return updated
    }

    @Synchronized fun delete(id: String): List<AllocationRecord> {
        val updated = load().filterNot { it.id == id }
        if (updated.isEmpty()) clear() else write(updated)
        return updated
    }

    @Synchronized fun clear() { Files.deleteIfExists(file) }

    private fun write(records: List<AllocationRecord>) {
        val bytes = json.encodeToString(Archive(records = records)).toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "Dữ liệu lịch sử vượt giới hạn." }
        Files.createDirectories(file.parent)
        val temp = Files.createTempFile(file.parent, "allocation-", ".tmp")
        try {
            FileOutputStream(temp.toFile()).use { stream -> stream.write(bytes); stream.fd.sync() }
            try { Files.move(temp, file, ATOMIC_MOVE, REPLACE_EXISTING) }
            catch (_: AtomicMoveNotSupportedException) { Files.move(temp, file, REPLACE_EXISTING) }
        } finally { Files.deleteIfExists(temp) }
    }
}
