package com.ltandev.chiakhoan.core

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Serializable enum class AllocationTarget { PEOPLE, CATEGORIES }
@Serializable enum class SplitMethod { EQUAL, PERCENT, FIXED }

@Serializable data class AllocationEntry(val label: String, val value: Long = 0)
@Serializable data class AllocationRequest(
    val title: String,
    val target: AllocationTarget,
    val method: SplitMethod,
    val totalDong: Long,
    // PERCENT values are integer basis points: 12.50% = 1250.
    // FIXED values are integer VND. EQUAL ignores the value field.
    val entries: List<AllocationEntry>,
)
@Serializable data class AllocatedShare(val label: String, val dong: Long, val roundedUp: Boolean = false)
@Serializable data class AllocationResult(val shares: List<AllocatedShare>, val unallocatedDong: Long) {
    val allocatedDong: Long get() = shares.sumOf { it.dong }
}

class AllocationException(message: String) : IllegalArgumentException(message)

object Money {
    const val MAX_DONG = 999_999_999_999L
    const val MAX_ENTRIES = 50

    fun parseDong(input: String): Long {
        val cleaned = input.trim()
        val valid = cleaned.matches(Regex("[0-9]+")) ||
            cleaned.matches(Regex("[1-9][0-9]{0,2}(\\.[0-9]{3})+"))
        if (!valid) throw AllocationException("Nhập số tiền nguyên, ví dụ 1000000 hoặc 1.000.000.")
        val value = cleaned.replace(".", "").toLongOrNull()
            ?: throw AllocationException("Số tiền quá lớn.")
        if (value !in 0..MAX_DONG) throw AllocationException("Số tiền tối đa là ${format(MAX_DONG)}.")
        return value
    }

    fun parsePercent(input: String): Long {
        val cleaned = input.trim()
        if (!cleaned.matches(Regex("[0-9]{1,3}([.,][0-9]{1,2})?"))) {
            throw AllocationException("Tỷ lệ cần từ 0 đến 100%, tối đa hai chữ số sau dấu phẩy.")
        }
        val value = BigDecimal(cleaned.replace(',', '.')).movePointRight(2).longValueExact()
        if (value !in 0..10_000) throw AllocationException("Tỷ lệ cần nằm trong khoảng 0–100%.")
        return value
    }

    fun format(dong: Long): String = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        .format(dong) + " ₫"

    fun percentInput(basisPoints: Long): String = BigDecimal.valueOf(basisPoints, 2)
        .stripTrailingZeros().toPlainString().replace('.', ',')
}

object AllocationEngine {
    fun calculate(request: AllocationRequest): AllocationResult {
        if (request.title.length > 80) throw AllocationException("Tên kế hoạch tối đa 80 ký tự.")
        if (request.totalDong !in 1..Money.MAX_DONG) throw AllocationException("Tổng tiền cần lớn hơn 0.")
        if (request.entries.size !in 1..Money.MAX_ENTRIES) {
            throw AllocationException("Mỗi lần chia cần từ 1 đến ${Money.MAX_ENTRIES} người hoặc khoản.")
        }
        val labels = request.entries.map { it.label.trim() }
        if (labels.any { it.isEmpty() || it.length > 40 }) {
            throw AllocationException("Mỗi tên cần từ 1 đến 40 ký tự.")
        }
        if (labels.map { it.lowercase(Locale.ROOT) }.distinct().size != labels.size) {
            throw AllocationException("Các tên đang trùng nhau. Hãy thêm ghi chú để phân biệt.")
        }
        return when (request.method) {
            SplitMethod.EQUAL -> {
                val base = request.totalDong / labels.size
                val remainder = (request.totalDong % labels.size).toInt()
                AllocationResult(labels.mapIndexed { i, label ->
                    AllocatedShare(label, base + if (i < remainder) 1 else 0, i < remainder)
                }, 0)
            }
            SplitMethod.FIXED -> {
                if (request.entries.any { it.value !in 0..Money.MAX_DONG }) {
                    throw AllocationException("Mỗi số tiền cần lớn hơn hoặc bằng 0.")
                }
                val sum = request.entries.sumOf { it.value }
                if (sum > request.totalDong) throw AllocationException(
                    "Đang vượt tổng tiền ${Money.format(sum - request.totalDong)}. Hãy giảm một khoản.")
                AllocationResult(request.entries.mapIndexed { i, entry ->
                    AllocatedShare(labels[i], entry.value)
                }, request.totalDong - sum)
            }
            SplitMethod.PERCENT -> {
                if (request.entries.any { it.value !in 0..10_000 }) {
                    throw AllocationException("Mỗi tỷ lệ cần nằm trong khoảng 0–100%.")
                }
                val sum = request.entries.sumOf { it.value }
                if (sum > 10_000) throw AllocationException("Tổng tỷ lệ đang vượt 100%. Hãy điều chỉnh lại.")
                // The unallocated share is an explicit bucket, so every đồng is conserved
                // even if the user's percentages add up to less than 100%.
                val weights = request.entries.map { it.value } + (10_000 - sum)
                val products = weights.map { request.totalDong * it }
                val floors = products.map { it / 10_000 }.toMutableList()
                val fractions = products.map { it % 10_000 }
                val left = (request.totalDong - floors.sum()).toInt()
                val order = weights.indices.sortedWith(compareByDescending<Int> { fractions[it] }.thenBy { it })
                val rounded = order.take(left).toSet()
                rounded.forEach { floors[it]++ }
                AllocationResult(labels.mapIndexed { i, label ->
                    AllocatedShare(label, floors[i], i in rounded)
                }, floors.last())
            }
        }.also { result ->
            check(result.allocatedDong + result.unallocatedDong == request.totalDong)
            check(result.shares.all { it.dong >= 0 } && result.unallocatedDong >= 0)
        }
    }
}
