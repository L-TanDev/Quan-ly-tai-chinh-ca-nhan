@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.ltandev.chiakhoan

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltandev.chiakhoan.core.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SplitMethod.title: String get() = when (this) {
    SplitMethod.EQUAL -> "Chia đều"; SplitMethod.PERCENT -> "Tỷ lệ %"; SplitMethod.FIXED -> "Cố định"
}
private val AllocationTarget.title: String get() = if (this == AllocationTarget.PEOPLE) "Theo người" else "Theo khoản"
private fun dateLabel(millis: Long) = SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).format(Date(millis))

@Composable fun ChiaKhoanApp(model: FinanceViewModel) {
    var deleting by remember { mutableStateOf<AllocationRecord?>(null) }
    BackHandler(enabled = model.page != Page.EDIT) { model.back() }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Chia Khoản", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    if (model.page in listOf(Page.RESULT, Page.DETAIL, Page.INFO)) {
                        IconButton(onClick = { model.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
                    }
                },
                actions = {
                    if (model.page != Page.INFO) IconButton(onClick = { model.navigate(Page.INFO) }) {
                        Icon(Icons.Default.Info, "Thông tin và riêng tư")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = model.page in listOf(Page.EDIT, Page.RESULT),
                    onClick = { model.navigate(Page.EDIT) }, icon = { Icon(Icons.Default.Add, null) }, label = { Text("Chia mới") })
                NavigationBarItem(selected = model.page in listOf(Page.HISTORY, Page.DETAIL),
                    onClick = { model.navigate(Page.HISTORY) }, icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("Lịch sử") })
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (model.page) {
                Page.EDIT -> EditScreen(model)
                Page.HISTORY -> HistoryScreen(model) { deleting = it }
                Page.INFO -> InfoScreen(model)
                Page.RESULT, Page.DETAIL -> model.activeRecord?.let { record ->
                    ResultScreen(record, model, onDelete = { deleting = record })
                }
            }
        }
    }
    deleting?.let { record ->
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text("Xóa bản chia này?") },
            text = { Text("“${record.request.title}” sẽ bị xóa khỏi lịch sử trên thiết bị này. Thao tác không thể hoàn tác.") },
            confirmButton = { TextButton(onClick = { deleting = null; model.delete(record) }, enabled = !model.busy) { Text("Xóa") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Giữ lại") } })
    }
}

@Composable private fun EditScreen(model: FinanceViewModel) {
    val draft = model.draft
    val focus = LocalFocusManager.current
    val preview = model.preview()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
            Text("Một khoản tiền,\nnhiều cách chia.", style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Text("Chọn cách phù hợp với kế hoạch của bạn.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Số tiền cần chia", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = draft.total,
                onValueChange = { input -> model.updateDraft { it.copy(total = input.take(32)) } },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("0") }, suffix = { Text("VND") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                supportingText = {
                    Text(runCatching { Money.format(Money.parseDong(draft.total)) }.getOrDefault("Ví dụ: 1000000 hoặc 1.000.000"))
                })
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Bạn muốn chia cho", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                AllocationTarget.entries.forEachIndexed { i, target ->
                    SegmentedButton(selected = model.target == target, onClick = { model.chooseTarget(target) },
                        shape = SegmentedButtonDefaults.itemShape(i, AllocationTarget.entries.size), label = { Text(target.title) })
                }
            }
        }
        OutlinedTextField(value = draft.title, onValueChange = { input -> model.updateDraft { it.copy(title = input.take(80)) } },
            label = { Text("Tên kế hoạch, nếu muốn") }, placeholder = { Text(if (model.target == AllocationTarget.PEOPLE) "Ví dụ: Bữa tối cuối tuần" else "Ví dụ: Ngân sách tháng này") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Cách chia", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SplitMethod.entries.forEachIndexed { i, method ->
                    SegmentedButton(selected = draft.method == method,
                        onClick = { model.updateDraft { it.copy(method = method) } },
                        shape = SegmentedButtonDefaults.itemShape(i, SplitMethod.entries.size), label = { Text(method.title) })
                }
            }
            Text(when (draft.method) {
                SplitMethod.EQUAL -> "Chia gần bằng nhau đến từng đồng. Phần lẻ ưu tiên theo thứ tự danh sách."
                SplitMethod.PERCENT -> "Tự đặt tỷ lệ, tối đa hai số lẻ. Tổng dưới 100% sẽ còn một phần chưa phân bổ."
                SplitMethod.FIXED -> "Nhập số tiền cho mỗi mục. Phần còn lại được giữ riêng để bạn quyết định."
            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (model.target == AllocationTarget.PEOPLE) "Những người cùng chia" else "Các khoản phân bổ",
                style = MaterialTheme.typography.titleMedium)
            draft.rows.forEachIndexed { index, row ->
                key(row.id) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = row.label,
                            onValueChange = { input -> model.updateRow(row.id) { it.copy(label = input.take(40)) } },
                            label = { Text("Tên ${index + 1}") }, singleLine = true, modifier = Modifier.weight(1f))
                        if (draft.method != SplitMethod.EQUAL) {
                            OutlinedTextField(value = if (draft.method == SplitMethod.PERCENT) row.percent else row.fixed,
                                onValueChange = { input -> model.updateRow(row.id) {
                                    if (draft.method == SplitMethod.PERCENT) it.copy(percent = input.take(7)) else it.copy(fixed = input.take(32))
                                } },
                                label = { Text(if (draft.method == SplitMethod.PERCENT) "%" else "VND") },
                                keyboardOptions = KeyboardOptions(keyboardType = if (draft.method == SplitMethod.PERCENT) KeyboardType.Decimal else KeyboardType.Number),
                                modifier = Modifier.weight(0.85f), singleLine = true)
                        }
                        IconButton(onClick = { model.removeRow(row.id) }, enabled = draft.rows.size > 1) {
                            Icon(Icons.Default.Delete, "Xóa ${row.label.ifBlank { "mục ${index + 1}" }}")
                        }
                    }
                }
            }
            if (draft.method == SplitMethod.PERCENT) {
                val total = runCatching { draft.rows.sumOf { Money.parsePercent(it.percent) } }.getOrNull()
                if (total != null) Text("Tổng tỷ lệ: ${Money.percentInput(total)}%",
                    color = if (total > 10_000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = { model.addRow() }, enabled = draft.rows.size < Money.MAX_ENTRIES) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp))
                Text(if (model.target == AllocationTarget.PEOPLE) "Thêm người" else "Thêm khoản")
            }
        }
        preview?.let {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Dự tính", style = MaterialTheme.typography.labelLarge)
                    Text("Đã phân bổ ${Money.format(it.allocatedDong)}", fontWeight = FontWeight.SemiBold)
                    if (it.unallocatedDong > 0) Text("Còn lại ${Money.format(it.unallocatedDong)}")
                }
            }
        }
        model.formError?.let { ErrorNote(it) }
        Button(onClick = { focus.clearFocus(); model.calculate() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("Xem kết quả chia")
        }
        Text("Các con số trên là kế hoạch phân bổ. Chỉ lưu vào lịch sử khi bạn chọn lưu kết quả.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable private fun ResultScreen(record: AllocationRecord, model: FinanceViewModel, onDelete: () -> Unit) {
    val context = LocalContext.current
    val saved = model.records.any { it.id == record.id }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (model.page == Page.DETAIL) "BẢN ĐÃ LƯU" else "KẾT QUẢ CHIA", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Text(record.request.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text(Money.format(record.request.totalDong), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("${record.request.target.title} · ${record.request.method.title}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            record.result.shares.forEach { share ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Text(share.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(12.dp))
                        Text(Money.format(share.dong), fontWeight = FontWeight.SemiBold)
                    }
                    LinearProgressIndicator(progress = { (share.dong.toFloat() / record.request.totalDong).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp))
                    if (share.roundedUp) Text("Đã cộng 1 ₫ phần lẻ", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Đã phân bổ"); Text(Money.format(record.result.allocatedDong), fontWeight = FontWeight.SemiBold)
        }
        if (record.result.unallocatedDong > 0) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chưa phân bổ", style = MaterialTheme.typography.titleMedium)
                    Text(Money.format(record.result.unallocatedDong), style = MaterialTheme.typography.headlineSmall)
                    Text("Khoản này vẫn để riêng. Bạn có thể chỉnh cách chia hoặc giữ lại kế hoạch hiện tại.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else Text("Đã phân bổ hết, tổng khớp với số tiền bạn nhập.", color = MaterialTheme.colorScheme.primary)
        if (record.request.method != SplitMethod.FIXED) Text(
            "Làm tròn đến từng đồng. Chia đều ưu tiên theo thứ tự danh sách; tỷ lệ % ưu tiên phần lẻ lớn hơn, khi bằng nhau theo thứ tự danh sách.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        model.storageError?.let { ErrorNote(it) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { model.save(record) }, enabled = !saved && !model.busy && !model.unreadableHistory,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(if (saved) "Đã lưu trên thiết bị" else "Lưu kết quả trên thiết bị")
            }
            OutlinedButton(onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard.setPrimaryClip(ClipData.newPlainText("Kết quả Chia Khoản", copyText(record)))
                Toast.makeText(context, "Đã chép kết quả", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("Chép kết quả") }
            TextButton(onClick = { if (saved) model.reuse(record) else model.navigate(Page.EDIT) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (saved) "Dùng lại cách chia này" else "Chỉnh cách chia")
            }
            if (saved) TextButton(onClick = onDelete, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Xóa bản đã lưu", color = MaterialTheme.colorScheme.error)
            }
        }
        Text(dateLabel(record.createdAtMillis), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun HistoryScreen(model: FinanceViewModel, onDelete: (AllocationRecord) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Những lần đã chia", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text("${model.records.size} / ${HistoryRepository.LIMIT} bản trên thiết bị này. Chỉ những kết quả bạn chọn lưu mới xuất hiện ở đây.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        model.storageError?.let { ErrorNote(it) }
        if (model.records.isEmpty() && !model.busy && !model.unreadableHistory) {
            Spacer(Modifier.height(24.dp))
            Text("Chưa có bản chia nào.", style = MaterialTheme.typography.titleLarge)
            Text("Bạn có thể lưu sau khi xem kết quả.")
            Button(onClick = { model.navigate(Page.EDIT) }) { Text("Chia khoản đầu tiên") }
        }
        model.records.forEach { record ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { model.open(record) }, modifier = Modifier.weight(1f)) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(record.request.title, style = MaterialTheme.typography.titleMedium)
                        Text(Money.format(record.request.totalDong), fontWeight = FontWeight.SemiBold)
                        Text("${record.request.target.title} · ${dateLabel(record.createdAtMillis)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { onDelete(record) }, enabled = !model.busy) {
                    Icon(Icons.Default.Delete, "Xóa ${record.request.title}")
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable private fun InfoScreen(model: FinanceViewModel) {
    var clearConfirmation by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Rõ từng khoản,\nchủ động từng lần chia.", style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() })
        Text("Chia Khoản · 0.1.0", style = MaterialTheme.typography.labelLarge)
        Text("App tính cách chia một khoản tiền theo lựa chọn của bạn. Các kết quả là kế hoạch phân bổ; tiền thực tế vẫn do bạn quản lý.")
        HorizontalDivider()
        Text("Dữ liệu trên thiết bị", style = MaterialTheme.typography.titleLarge)
        Text("App chạy ngoại tuyến. Bản nháp chỉ ở trong bộ nhớ trong lúc app còn chạy; lịch sử chỉ được ghi khi bạn chọn lưu kết quả.")
        Text("Lịch sử được giữ trong vùng dữ liệu riêng của app, tối đa 100 bản. App đã cấu hình loại lịch sử khỏi sao lưu và chuyển dữ liệu hệ thống. Bản này chưa đồng bộ giữa các thiết bị.")
        Text("Nút Chép kết quả đưa nội dung vào clipboard hệ thống. Xóa lịch sử không thu hồi những bản bạn đã chép hoặc gửi sang nơi khác.")
        Text("Mỗi lần chia hỗ trợ tối đa 50 mục, số tiền nguyên VND đến ${Money.format(Money.MAX_DONG)}. Tỷ lệ có tối đa hai chữ số sau dấu phẩy.")
        model.storageError?.let { ErrorNote(it) }
        OutlinedButton(onClick = { clearConfirmation = true }, enabled = !model.busy && (model.records.isNotEmpty() || model.unreadableHistory)) {
            Text(if (model.unreadableHistory) "Xóa lịch sử lỗi và bắt đầu lại" else "Xóa toàn bộ lịch sử", color = MaterialTheme.colorScheme.error)
        }
    }
    if (clearConfirmation) AlertDialog(onDismissRequest = { clearConfirmation = false },
        title = { Text("Xóa toàn bộ lịch sử?") },
        text = { Text("Lịch sử lưu trên thiết bị này sẽ bị xóa và không thể hoàn tác. Các nội dung đã chép sang nơi khác vẫn còn.") },
        confirmButton = { TextButton(onClick = { clearConfirmation = false; model.clearHistory() }) { Text("Xóa toàn bộ") } },
        dismissButton = { TextButton(onClick = { clearConfirmation = false }) { Text("Giữ lại") } })
}

@Composable private fun ErrorNote(text: String) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
        Text(text, Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

private fun copyText(record: AllocationRecord) = buildString {
    appendLine(record.request.title)
    appendLine("Tổng: ${Money.format(record.request.totalDong)}")
    appendLine("${record.request.target.title} · ${record.request.method.title}")
    record.result.shares.forEach { appendLine("${it.label}: ${Money.format(it.dong)}") }
    if (record.result.unallocatedDong > 0) appendLine("Chưa phân bổ: ${Money.format(record.result.unallocatedDong)}")
    append("Kế hoạch được tính bằng Chia Khoản.")
}
