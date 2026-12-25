package com.brewkin.beanbook.ui.screens

import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.data.*
import com.brewkin.beanbook.ui.components.*
import com.brewkin.beanbook.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun JournalHeader(title: String, back: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircleIconButton(onClick = back, description = "返回") { BackIcon(Modifier.size(18.dp), BrewColors.Ink) }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = BrewColors.Ink)
    }
}

@Composable
fun BookletScreen(
    state: AppState, choosing: Boolean = false, onAdd: () -> Unit,
    onManage: () -> Unit = {},
    onOpenRecipe: (String) -> Unit = {}, onOpenCard: (String) -> Unit = {}, onBrew: (Recipe) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf("全部") }
    var more by remember { mutableStateOf(false) }
    val thisMonth = if (filter == "本月新增") YearMonth.now() else null
    val recipes = remember(state.menu, filter, thisMonth) {
        when (filter) {
            "本月新增" -> state.menu.filter { YearMonth.from(it.createdAt.toLocalDate()) == thisMonth }
            "高分" -> state.menu.filter { it.rating >= 4 }
            else -> state.menu
        }
    }
    // At 1216 px / 3.5 density the previous 348 dp minimum missed by two pixels.
    // Keep both catalogues paired; trim margins before shrinking the tap targets.
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 360
    val gutter = if (compact) 14.dp else 20.dp
    LazyVerticalGrid(GridCells.Fixed(2), modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(gutter, 14.dp, gutter, 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.floatIn(0, lift = 12f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(if (choosing) "调一杯" else "菜单", Modifier.weight(1f),
                    style = MaterialTheme.typography.displayMedium, color = BrewColors.Ink)
                if (!choosing) Box {
                    CircleIconButton(onClick = { more = true }, description = "更多") { MoreIcon(Modifier.size(20.dp), BrewColors.Ink) }
                    GlassMenu(expanded = more, onDismissRequest = { more = false }) {
                        DropdownMenuItem(leadingIcon = { AppSymbol(Symbol.ListBullets, Modifier.size(19.dp)) }, text = { Text("管理菜单") }, onClick = { more = false; onManage() })
                    }
                }
                Row(Modifier.height(44.dp).lens(CircleShape, BrewColors.Ink, true)
                    .softClickable(onAdd).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlusIcon(Modifier.size(16.dp), BrewColors.PaperSoft)
                    Text(if (choosing) "自由创作" else "新增菜单", color = BrewColors.PaperSoft, fontSize = 14.sp)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(if (choosing) "选择一杯" else "常备配方  /  ${state.menu.size} 款", Modifier.floatIn(1, lift = 14f),
                color = BrewColors.InkSoft, fontSize = 14.sp)
        }
        if (!choosing) item(span = { GridItemSpan(maxLineSpan) }) {
            GlassSegments(listOf("全部","本月新增","高分"), filter, { it }, Modifier.fillMaxWidth().floatIn(2)) { filter = it }
        }
        if (recipes.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Text(if (state.menu.isNotEmpty()) "没有符合条件的配方。" else if (choosing) "从自由创作开始，完成后也会加入菜单。"
                else "点「新增菜单」，保存你的第一款配方。", Modifier.frostPanel().padding(24.dp), color = BrewColors.InkSoft)
        }
        itemsIndexed(recipes, key = { _, item -> item.id }) { index, item ->
            val flight = LocalCupFlight.current
            val frame = remember(item.id) { mutableStateOf(Rect.Zero) }
            fun make() {
                if (!frame.value.isEmpty) flight.departure = item.id to frame.value
                onBrew(item)
            }
            Column(Modifier.animateItem(fadeInSpec = null).floatIn(if (index < 6) 2 + index else 0,
                side = if (index % 2 == 0) -1f else 1f, lift = 38f).frostPanel(25.dp, if (item.stirred) BrewColors.Peach else BrewColors.Card).padding(if (compact) 10.dp else 13.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Column(Modifier.softClickable { if (choosing) make() else onOpenRecipe(item.id) },
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    CupDisplay(item.layers, item.stirred, Modifier.fillMaxWidth().height(130.dp)
                        .onGloballyPositioned { frame.value = it.boundsInRoot() },
                        item.resolvedCapacity, item.glass, item.latteArt)
                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BrewColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.fillMaxWidth()) {
                        Text(item.beanName.ifBlank { "不记豆子" }, Modifier.weight(1f, false), color = BrewColors.InkSoft,
                            fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (item.beanName.isNotBlank()) Text(" · ${item.beanGrams} g", color = BrewColors.InkSoft, fontSize = 12.sp, maxLines = 1)
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Text("${item.totalGrams} g", fontSize = 12.sp, color = BrewColors.Forest, maxLines = 1)
                        item.price?.let {
                            Text("¥$it", Modifier.weight(1f), fontSize = 12.sp, color = BrewColors.Forest,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (!choosing) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).height(44.dp).lens(CircleShape, BrewColors.Ink).softClickable { make() },
                        contentAlignment = Alignment.Center) { Text("制作", fontSize = 14.sp, color = BrewColors.PaperSoft) }
                    CircleIconButton(onClick = { onOpenCard(item.id) }, description = "制作随杯卡", size = 44.dp) {
                        AppSymbol(Symbol.Cards, Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ManageScreen(menu: List<Recipe>, back: () -> Unit, edit: (Recipe) -> Unit, delete: (String) -> Unit) {
    var removal by remember { mutableStateOf<Recipe?>(null) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { JournalHeader("管理菜单", back) }
        if (menu.isEmpty()) item { Text("菜单里还没有配方", color = BrewColors.Muted) }
        itemsIndexed(menu, key = { _, item -> item.id }) { index, item ->
            Row(Modifier.fillMaxWidth().animateItem().floatIn(if (index < 6) 1 + index else 0).frostPanel().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                Text("编辑", Modifier.clip(CircleShape).clickable { edit(item) }.padding(12.dp), color = BrewColors.Ink)
                Text("移除", Modifier.clip(CircleShape).clickable { removal = item }.padding(12.dp), color = BrewColors.RoseDeep)
            }
        }
    }
    removal?.let { item ->
        GlassAlert(onDismissRequest = { removal = null }, title = { Text("从菜单移除这款配方？") },
            text = { Text("咖啡记录、豆子记录和库存不变。") },
            confirmButton = { GlassTextButton(onClick = { delete(item.id); removal = null }) { Text("移除") } },
            dismissButton = { GlassTextButton(onClick = { removal = null }) { Text("取消") } })
    }
}

@Composable
fun HistoryScreen(records: List<Recipe>, beans: Boolean, back: () -> Unit, open: (String) -> Unit) {
    val today = LocalDate.now()
    var selected by rememberSaveable { mutableStateOf(today) }
    var month by rememberSaveable { mutableStateOf(false) }
    val days = remember(records, beans) {
        records.filter { !beans || (it.beanName.isNotBlank() && it.beanGrams > 0) }
            .sortedByDescending { it.createdAt }.groupBy { it.createdAt.toLocalDate() }
    }
    val first = if (month) selected.withDayOfMonth(1) else selected
    val start = first.minusDays(first.dayOfWeek.value - 1L)
    val weeks = if (month) (first.dayOfWeek.value - 1 + first.lengthOfMonth() + 6) / 7 else 1
    fun move(by: Long) {
        selected = minOf(today, if (month) selected.plusMonths(by) else selected.plusWeeks(by))
    }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { JournalHeader(if (beans) "豆子记录" else "咖啡记录", back) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppSymbol(Symbol.Back, Modifier.clickable { move(-1) }.padding(10.dp).size(15.dp), label = "上一页")
                Text("${selected.year} 年 ${selected.monthValue} 月", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrewColors.Ink)
                AppSymbol(Symbol.Next, Modifier.clickable(enabled = start.plusWeeks(1) <= today && (!month || YearMonth.from(selected) < YearMonth.now())) {
                    move(1)
                }.padding(10.dp).size(15.dp), label = "下一页")
                Spacer(Modifier.weight(1f))
                GlassSegments(listOf(false,true), month, { if (it) "月" else "周" }, Modifier.width(105.dp)) { month = it }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().floatIn(1).frostPanel(25.dp).padding(12.dp)) {
                Row { "一二三四五六日".forEach {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it.toString(), color = BrewColors.Muted, fontSize = 12.sp) }
                } }
                AnimatedContent(start to weeks, transitionSpec = {
                    val direction = if (targetState.first > initialState.first) 1 else -1
                    (fadeIn(tween(210)) + slideInHorizontally(tween(320)) { direction * it / 6 }) togetherWith
                        (fadeOut(tween(135)) + slideOutHorizontally(tween(200)) { -direction * it / 7 })
                }, label = "calendar page") { (page, rows) ->
                    Column {
                        repeat(rows) { week ->
                            Row(Modifier.padding(top = 5.dp)) {
                                repeat(7) { i ->
                                    val date = page.plusDays(week * 7L + i)
                                    val chosen = date == selected
                                    Column(Modifier.weight(1f).height(44.dp).clip(CircleShape)
                                        .background(if (chosen) Color(0xffdf6228) else Color.Transparent)
                                        .clickable(enabled = date <= today) { selected = date },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                                        Text(date.dayOfMonth.toString(), fontSize = 15.sp, color = when {
                                            chosen -> Color.White
                                            date > today -> BrewColors.Muted.copy(alpha = .4f)
                                            else -> BrewColors.Ink
                                        })
                                        Box(Modifier.size(5.dp).background(if (date !in days) Color.Transparent else if (chosen) Color.White else BrewColors.Lime, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${selected.monthValue} 月 ${selected.dayOfMonth} 日", Modifier.weight(1f), color = BrewColors.Ink,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("今天", Modifier.clickable { selected = today }.padding(9.dp), color = BrewColors.LimeDeep)
            }
        }
        if (selected !in days) item { Text("这一天还没有记录", Modifier.fillMaxWidth().frostPanel().padding(24.dp), color = BrewColors.Muted) }
        itemsIndexed(days[selected].orEmpty(), key = { _, item -> item.id }) { index, cup ->
            val inset = if (beans) 18.dp else 13.dp
            Row(Modifier.fillMaxWidth().floatIn(if (index < 5) 2 + index else 0).frostPanel().softClickable { open(cup.id) }.padding(inset),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                if (beans) {
                    Text(cup.beanName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                    Text("${cup.beanGrams} g", fontWeight = FontWeight.Bold, color = BrewColors.Ink, softWrap = false)
                } else {
                    CupDisplay(cup.layers, cup.stirred, Modifier.size(64.dp, 76.dp), cup.resolvedCapacity, cup.glass, cup.latteArt)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(cup.name, fontWeight = FontWeight.Bold, color = BrewColors.Ink)
                        Text(cup.layers.joinToString(" · ") { "${it.name} ${it.grams}g" }, fontSize = 12.sp, color = BrewColors.InkSoft)
                    }
                    Text(cup.createdAt.toTimeLabel(), color = BrewColors.Muted, fontSize = 11.sp)
                }
            }
        }
    }
}
