package com.ltandev.chiakhoan

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ltandev.chiakhoan.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class Page { EDIT, RESULT, HISTORY, DETAIL, INFO }
data class DraftRow(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val percent: String = "",
    val fixed: String = "",
)
data class Draft(
    val title: String = "",
    val total: String = "",
    val method: SplitMethod = SplitMethod.EQUAL,
    val rows: List<DraftRow>,
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HistoryRepository(application.filesDir.toPath().resolve("history/v1.json"))
    private var people by mutableStateOf(Draft(rows = listOf(
        DraftRow(label = "Người 1", percent = "50"), DraftRow(label = "Người 2", percent = "50"))))
    private var categories by mutableStateOf(Draft(rows = listOf(
        DraftRow(label = "Sinh hoạt", percent = "50"), DraftRow(label = "Tiết kiệm", percent = "30"),
        DraftRow(label = "Cá nhân", percent = "20"))))
    var target by mutableStateOf(AllocationTarget.PEOPLE); private set
    val draft: Draft get() = if (target == AllocationTarget.PEOPLE) people else categories
    var page by mutableStateOf(Page.EDIT); private set
    var records by mutableStateOf<List<AllocationRecord>>(emptyList()); private set
    var activeRecord by mutableStateOf<AllocationRecord?>(null); private set
    var formError by mutableStateOf<String?>(null); private set
    var storageError by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(true); private set
    var unreadableHistory by mutableStateOf(false); private set

    init {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.load() } }
                .onSuccess { records = it }
                .onFailure {
                    unreadableHistory = true
                    storageError = "Chưa đọc được lịch sử. Dữ liệu cũ vẫn được giữ nguyên; app sẽ không ghi đè."
                }
            busy = false
        }
    }

    fun navigate(next: Page) { page = next }
    fun back() { page = if (page == Page.DETAIL) Page.HISTORY else Page.EDIT }
    fun chooseTarget(value: AllocationTarget) { target = value; formError = null }
    fun updateDraft(transform: (Draft) -> Draft) {
        if (target == AllocationTarget.PEOPLE) people = transform(people) else categories = transform(categories)
        formError = null
    }
    fun updateRow(id: String, transform: (DraftRow) -> DraftRow) = updateDraft {
        it.copy(rows = it.rows.map { row -> if (row.id == id) transform(row) else row })
    }
    fun addRow() {
        if (draft.rows.size >= Money.MAX_ENTRIES) return
        val prefix = if (target == AllocationTarget.PEOPLE) "Người" else "Khoản"
        var suffix = draft.rows.size + 1
        while (draft.rows.any { it.label.equals("$prefix $suffix", ignoreCase = true) }) suffix++
        updateDraft { it.copy(rows = it.rows + DraftRow(label = "$prefix $suffix")) }
    }
    fun removeRow(id: String) {
        if (draft.rows.size > 1) updateDraft { it.copy(rows = it.rows.filterNot { row -> row.id == id }) }
    }
    fun request(): AllocationRequest {
        val current = draft
        return AllocationRequest(
            current.title.trim().ifEmpty { if (target == AllocationTarget.PEOPLE) "Chia tiền theo người" else "Phân bổ ngân sách" },
            target, current.method, Money.parseDong(current.total), current.rows.map { row ->
                val value = try {
                    when (current.method) {
                        SplitMethod.EQUAL -> 0L
                        SplitMethod.PERCENT -> Money.parsePercent(row.percent)
                        SplitMethod.FIXED -> Money.parseDong(row.fixed)
                    }
                } catch (error: AllocationException) {
                    throw AllocationException("${row.label.ifBlank { "Một mục" }}: ${error.message}")
                }
                AllocationEntry(row.label.trim(), value)
            },
        )
    }
    fun preview(): AllocationResult? = runCatching { AllocationEngine.calculate(request()) }.getOrNull()
    fun calculate() {
        try {
            activeRecord = AllocationRecord.create(request())
            formError = null
            page = Page.RESULT
        } catch (error: AllocationException) { formError = error.message }
    }
    fun open(record: AllocationRecord) { activeRecord = record; page = Page.DETAIL }
    fun reuse(record: AllocationRecord) {
        target = record.request.target
        updateDraft { Draft(record.request.title, record.request.totalDong.toString(), record.request.method,
            record.request.entries.map { entry -> DraftRow(label = entry.label,
                percent = if (record.request.method == SplitMethod.PERCENT) Money.percentInput(entry.value) else "",
                fixed = if (record.request.method == SplitMethod.FIXED) entry.value.toString() else "") }) }
        page = Page.EDIT
    }
    fun save(record: AllocationRecord) = store { repository.save(record) }
    fun delete(record: AllocationRecord) = store {
        repository.delete(record.id)
    }
    fun clearHistory() = store { repository.clear(); emptyList() }

    private fun store(operation: () -> List<AllocationRecord>) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { operation() } }
                .onSuccess { updated ->
                    records = updated
                    unreadableHistory = false
                    storageError = null
                    if (page == Page.DETAIL && records.none { it.id == activeRecord?.id }) page = Page.HISTORY
                }
                .onFailure { error -> storageError = when {
                    unreadableHistory -> "Chưa thể ghi lịch sử do dữ liệu cũ bị lỗi. Bạn có thể chép kết quả để giữ lại."
                    error is IllegalArgumentException && error.message?.startsWith("Lịch sử đã đủ") == true -> error.message
                    else -> "Chưa hoàn tất thao tác lưu trữ. Dữ liệu hiện có vẫn được giữ nguyên."
                } }
            busy = false
        }
    }
}
