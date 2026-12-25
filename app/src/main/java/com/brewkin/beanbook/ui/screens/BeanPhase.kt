package com.brewkin.beanbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.data.*
import com.brewkin.beanbook.ui.components.*
import com.brewkin.beanbook.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal class PhaseEdit(bean: Bean?) {
    var phase by mutableStateOf(bean?.status() ?: BeanStatus.RESTING)
    var place by mutableStateOf(if (bean?.storage == Storage.FRIDGE) Storage.FRIDGE else Storage.ROOM)
    var date by mutableLongStateOf(when (phase) {
        BeanStatus.FROZEN -> bean!!.freezeStart
        BeanStatus.ACTIVE -> bean!!.openedAt
        else -> System.currentTimeMillis()
    })
    var pack by mutableStateOf((bean?.bagSize ?: 18).toString())
    fun error(bean: Bean?, roast: Long): String? {
        val earliest = maxOf(roast, bean?.thawedAt ?: 0L,
            if (bean?.status() == BeanStatus.FROZEN && phase != BeanStatus.FROZEN) bean.freezeStart else 0L)
        return when {
            roast.toLocalDate() > LocalDate.now() -> "烘焙日期不能晚于今天。"
            phase == BeanStatus.FROZEN && (pack.toIntOrNull() ?: 0) !in 1..999 -> "每袋请填写 1 至 999 克。"
            phase != BeanStatus.RESTING && date.toLocalDate() !in earliest.toLocalDate()..LocalDate.now() ->
                "日期请选在 ${earliest.toShortDate()} 至今天之间。"
            else -> null
        }
    }
    fun applyTo(bean: Bean) = bean.withStatus(phase, date, pack.toIntOrNull() ?: 18, place)
}

@Composable
internal fun rememberPhase(bean: Bean?) = rememberSaveable(bean?.id, saver = listSaver<PhaseEdit, Any>(
    save = { listOf(it.phase.name, it.place.name, it.date, it.pack) },
    restore = { values -> PhaseEdit(bean).apply {
        phase = BeanStatus.valueOf(values[0] as String)
        place = Storage.valueOf(values[1] as String)
        date = values[2] as Long
        pack = values[3] as String
    } }
)) { PhaseEdit(bean) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhaseFields(edit: PhaseEdit, bean: Bean?, roast: Long, remaining: Double, openDate: (() -> Unit)? = null) {
    var showDate by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("豆子状态", fontSize = 14.sp, color = BrewColors.Ink)
        GlassSegments(BeanStatus.entries, edit.phase, { it.label }) {
            if (edit.phase != it) {
                edit.phase = it
                edit.date = if (bean?.status() == it) PhaseEdit(bean).date else System.currentTimeMillis()
            }
        }
        if (edit.phase != BeanStatus.RESTING) {
            Row(Modifier.fillMaxWidth().clickable { if (openDate != null) openDate() else showDate = true }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (edit.phase == BeanStatus.FROZEN) "开始冷冻日" else "开袋冲煮日",
                    Modifier.weight(1f), fontSize = 14.sp, color = BrewColors.Ink)
                Text(edit.date.toLocalDate().toString(), color = BrewColors.LimeDeep, fontSize = 14.sp)
                AppSymbol(Symbol.Next, Modifier.padding(start = 6.dp).size(11.dp), BrewColors.LimeDeep)
            }
        }
        if (edit.phase == BeanStatus.FROZEN) {
            BrewTextField(value = edit.pack, onValueChange = { edit.pack = it.filter(Char::isDigit).take(3) },
                label = "每袋克数 · g", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            val grams = edit.pack.toIntOrNull() ?: 0
            if (grams in 1..999) {
                val preview = Bean("", "", remainingGrams = remaining.coerceAtLeast(0.0), packGrams = grams)
                Text(preview.packSummary(), fontSize = 14.sp, color = BrewColors.LimeDeep)
            }
            Text("冷冻期间暂停计算豆龄。每次按整袋扣库，最后不足一袋的余量单独分装。",
                color = BrewColors.Muted, fontSize = 12.sp)
        } else {
            GlassSegments(listOf(Storage.ROOM, Storage.FRIDGE), edit.place, { it.label }) { edit.place = it }
        }
        edit.error(bean, roast)?.let { Text(it, color = BrewColors.RoseDeep, fontSize = 13.sp) }
    }
    if (showDate) PhaseDate(edit) { showDate = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhaseDate(edit: PhaseEdit, close: () -> Unit) {
    val picker = rememberDatePickerState(edit.date.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    GlassDateDialog(picker, onDismissRequest = { close() }, confirmButton = {
        GlassTextButton(onClick = {
            picker.selectedDateMillis?.let {
                edit.date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            close()
        }) { Text("确定") }
    }, dismissButton = { GlassTextButton(onClick = { close() }) { Text("取消") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BeanPhaseSheet(bean: Bean, close: () -> Unit, save: (Bean) -> Unit) {
    val edit = rememberPhase(bean)
    var choosingDate by rememberSaveable(bean.id) { mutableStateOf(false) }
    if (choosingDate) {
        PhaseDate(edit) { choosingDate = false }
        return
    }
    GlassSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            JournalHeader(bean.name, close)
            Text("烘焙日 ${bean.roastDate.toShortDate()} · 余 ${formatGrams(bean.remainingGrams)}",
                fontSize = 14.sp, color = BrewColors.InkSoft)
            PhaseFields(edit, bean, bean.roastDate, bean.remainingGrams) { choosingDate = true }
            PrimaryButton("确认状态", { save(edit.applyTo(bean)); close() }, Modifier.fillMaxWidth(),
                enabled = edit.error(bean, bean.roastDate) == null)
        }
    }
}

@Composable
fun StatusListScreen(beans: List<Bean>, back: () -> Unit, save: (Bean) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { JournalHeader("切换豆子状态", back) }
        if (beans.isEmpty()) item { Text("请先在豆仓新增豆子。", color = BrewColors.Muted) }
        items(beans, key = { it.id }) { bean ->
            Row(Modifier.fillMaxWidth().frostPanel().clickable { selected = bean.id }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeanArtwork(bean, null, Modifier.size(52.dp, 62.dp), showStatus = false, bare = true)
                Column(Modifier.weight(1f)) {
                    Text(bean.name, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                    Text(bean.ageHint(), fontSize = 12.sp, color = BrewColors.InkSoft)
                }
                StatusTag(bean.status())
            }
        }
    }
    beans.firstOrNull { it.id == selected }?.let { BeanPhaseSheet(it, { selected = null }, save) }
}
