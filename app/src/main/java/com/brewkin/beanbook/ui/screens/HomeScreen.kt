package com.brewkin.beanbook.ui.screens

import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.brewkin.beanbook.R
import com.brewkin.beanbook.data.*
import com.brewkin.beanbook.ui.components.*
import com.brewkin.beanbook.ui.theme.*
import java.time.LocalDate
import java.util.Locale
import java.io.File

@Composable
fun HomeScreen(
    state: AppState,
    imageFile: (Bean) -> File?,
    onOpenBean: (String) -> Unit,
    onOpenRecipe: (String) -> Unit,
    onSeeBeans: () -> Unit,
    onSeeBooklet: () -> Unit,
    onHistory: () -> Unit,
    onAddBean: () -> Unit,
    onMake: () -> Unit,
    onStats: () -> Unit
) {
    val recentBeans = remember(state.beans) { state.recentBeans(4) }
    val recentRecipes = remember(state.recipes) { state.recentRecipes(3) }
    val today = LocalDate.now()
    val monday = today.minusDays(today.dayOfWeek.value - 1L)
    val labels = "一二三四五六日"
    val counts = remember(state.recipes) { state.recipes.groupingBy { it.createdAt.toLocalDate() }.eachCount() }
    val average = remember(state.recipes) { state.recipes.map { it.rating }.average() }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 122.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Row(Modifier.floatIn(0, lift = 12f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("今天", fontWeight = FontWeight.Bold, color = BrewColors.Ink, fontSize = 32.sp, lineHeight = 39.sp)
                    Text("${today.monthValue}月${today.dayOfMonth}日 星期${labels[today.dayOfWeek.value-1]}", fontSize = 13.sp, color = BrewColors.Muted)
                }
                CircleIconButton(onClick = onAddBean, description = "添加豆子", size = 44.dp) { PlusIcon(Modifier.size(18.dp), BrewColors.Ink) }
                CircleIconButton(onClick = onStats, description = "查看统计", size = 44.dp) { ChartIcon(Modifier.size(19.dp), BrewColors.Ink) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().floatIn(1, lift = 17f).clickable(onClick = onStats)) {
                repeat(7) { i ->
                    val date = monday.plusDays(i.toLong())
                    val color = if (date == today) Color.White else BrewColors.Ink
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Column(Modifier.size(40.dp,64.dp).background(if (date == today) Color(0xFFEF692B) else Color.Transparent, CircleShape),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(labels[i].toString(), color = color.copy(alpha = .74f), fontSize = 11.sp, lineHeight = 16.sp)
                            Text("${date.dayOfMonth}", color = color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp)
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.size(5.dp).background(if (date !in counts) Color.Transparent else if (date == today) Color.White else BrewColors.Lime, CircleShape))
                        }
                    }
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(281.dp).floatIn(2, lift = 34f).softClickable(onMake), contentAlignment = Alignment.BottomCenter) {
                Image(painterResource(R.drawable.crema), null, Modifier.padding(bottom = 7.dp).size(274.dp))
                Box(Modifier.height(49.dp).lens(CircleShape, BrewColors.Ink, raised = true, control = true).padding(horizontal = 25.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("调一杯", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = BrewColors.PaperSoft)
                        AppSymbol(Symbol.Open, Modifier.size(14.dp), BrewColors.PaperSoft)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DayWidget("豆仓", formatGrams(state.totalRemaining()), "共 ${state.beans.size} 支", Modifier.weight(1f), true, null, onSeeBeans)
                DayWidget("菜单", "${state.menu.size} 款", if (average.isNaN()) "暂无评分" else String.format(Locale.CHINA,"均分 %.1f",average),
                    Modifier.weight(1f), false, recentRecipes.firstOrNull(), onSeeBooklet)
            }
        }
        item { DayHeading("最近调过", onHistory) }
        if (recentRecipes.isEmpty()) item {
            EmptyHint("还没有制作记录", "从菜单选一杯，或从自由创作开始。", action = { PrimaryButton("去调一杯", onMake, Modifier.width(160.dp)) })
        }
        itemsIndexed(recentRecipes) { index, recipe ->
            Row(Modifier.fillMaxWidth().floatIn(index + 5).clickable { onOpenRecipe(recipe.id) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                CupDisplay(recipe.layers, recipe.stirred, Modifier.size(50.dp,60.dp), recipe.resolvedCapacity, recipe.glass, recipe.latteArt)
                Column(Modifier.weight(1f)) {
                    Text(recipe.name, color = BrewColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("${recipe.beanName}  ·  ${recipe.totalGrams}g  ·  ${recipe.layers.size} 层", maxLines = 1, fontSize = 12.sp, color = BrewColors.Muted)
                    if (recipe.notes.isNotBlank()) Text(recipe.notes, maxLines = 1, fontSize = 11.sp, color = BrewColors.Muted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(recipe.createdAt.toTimeLabel(), color = BrewColors.Muted, fontSize = 11.sp)
                    RatingBeans(recipe.rating)
                }
            }
        }
        item { DayHeading("最近在用", onSeeBeans) }
        items(recentBeans) { bean ->
            Row(Modifier.fillMaxWidth().clickable { onOpenBean(bean.id) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                BeanArtwork(bean, imageFile(bean), Modifier.size(50.dp,62.dp), radius = 8.dp, showStatus = false, bare = true)
                Column(Modifier.weight(1f)) {
                    Text(bean.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = BrewColors.Ink)
                    Text("${bean.roaster.ifBlank { bean.process }} · ${bean.roast.short} · 第${bean.ageDays()}天", fontSize = 12.sp, maxLines = 1, color = BrewColors.Muted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    StatusTag(bean.status())
                    Text("${formatGrams(bean.remainingGrams)} / ${formatGrams(bean.totalGrams)}", color = BrewColors.Ink, fontSize = 11.sp)
                }
            }
        }
        item { SecondaryButton("＋  添加豆子", onAddBean, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun DayHeading(title: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().floatIn(4, lift = 14f).clickable(onClick = action).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BrewColors.Ink)
        Text("查看全部", fontSize = 13.sp, color = BrewColors.Muted)
        AppSymbol(Symbol.Next, Modifier.padding(start = 4.dp).size(11.dp), BrewColors.Muted)
    }
}

@Composable
private fun DayWidget(title: String, value: String, note: String, modifier: Modifier, beans: Boolean, recipe: Recipe?, action: () -> Unit) {
    Box(modifier.height(127.dp).floatIn(if (beans) 3 else 4, side = if (beans) -1f else 1f).frostPanel(25.dp, if (beans) BrewColors.Peach else BrewColors.Sky).softClickable(action)) {
        Column(Modifier.fillMaxSize().padding(15.dp)) {
            Row { Text(title, Modifier.weight(1f), color = BrewColors.Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); AppSymbol(Symbol.Open, Modifier.size(13.dp)) }
            Spacer(Modifier.weight(1f))
            Text(value, Modifier.padding(end = 40.dp), fontSize = if (value.length > 5) 16.sp else 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, color = BrewColors.Ink, maxLines = 1)
            Text(note, fontSize = 12.sp, color = BrewColors.InkSoft)
        }
        if (beans) Image(painterResource(R.drawable.beans_2), null, Modifier.align(Alignment.BottomEnd).padding(6.dp).size(60.dp,78.dp))
        else if (recipe != null) CupDisplay(recipe.layers, recipe.stirred, Modifier.align(Alignment.BottomEnd).padding(9.dp).size(52.dp,70.dp).rotate(9f), recipe.resolvedCapacity, recipe.glass, recipe.latteArt)
    }
}
