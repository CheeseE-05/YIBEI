package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.GlassSegments
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.ui.components.frostPanel
import com.brewkin.beanbook.ui.components.SlidersIcon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brewkin.beanbook.data.AppState
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.ui.components.ChevronRightIcon
import com.brewkin.beanbook.ui.components.CupIcon
import com.brewkin.beanbook.ui.components.DotSeparator
import com.brewkin.beanbook.ui.components.EmptyHint
import com.brewkin.beanbook.ui.components.CupDisplay
import com.brewkin.beanbook.ui.components.LocalBackdropHaze
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.RatingBeans
import com.brewkin.beanbook.ui.components.SectionHeading
import com.brewkin.beanbook.ui.components.SurfaceCard
import com.brewkin.beanbook.ui.components.blendedColor
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.DMMono
import com.brewkin.beanbook.ui.theme.dayPart
import com.brewkin.beanbook.ui.theme.monthTitle
import com.brewkin.beanbook.ui.theme.toLocalDate
import com.brewkin.beanbook.ui.theme.toTimeLabel
import java.time.LocalDate
import java.util.Locale

private enum class BookletFilter(val label: String) {
    ALL("全部"),
    MONTH("本月"),
    BEST("高分")
}

@Composable
fun BookletScreen(
    state: AppState,
    onOpenSettings: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenCard: (String) -> Unit,
    onMake: () -> Unit
) {
    var filterName by rememberSaveable { mutableStateOf(BookletFilter.ALL.name) }
    val filter = BookletFilter.valueOf(filterName)
    val now = LocalDate.now()
    val recipes = state.recipes
        .filter {
            when (filter) {
                BookletFilter.ALL -> true
                BookletFilter.MONTH -> it.createdAt.toLocalDate().let { d ->
                    d.year == now.year && d.monthValue == now.monthValue
                }
                BookletFilter.BEST -> it.rating >= 4
            }
        }
        .sortedByDescending { it.createdAt }
    val grouped = recipes.groupBy { it.createdAt.toLocalDate() }.toSortedMap(compareByDescending { it })
    val average = if (state.recipes.isEmpty()) 0.0 else state.recipes.map { it.rating }.average()
    val beanCount = state.recipes.mapNotNull { it.beanId }.distinct().size
    val monthCups = state.recipes.count {
        it.createdAt.toLocalDate().let { d ->
            d.year == now.year && d.monthValue == now.monthValue
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BrewColors.Paper)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("配方日记", style = MaterialTheme.typography.displayMedium, color = BrewColors.Ink)
                }
                Row(Modifier.frostPanel(30.dp).clickable(onClick = onOpenSettings)
                    .padding(horizontal = 15.dp).height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    SlidersIcon(Modifier.size(16.dp), BrewColors.Ink)
                    Spacer(Modifier.width(7.dp))
                    Text("设置与数据", style = MaterialTheme.typography.titleSmall, color = BrewColors.Ink)
                }
            }
        }
        item {
            val rating = if (average == 0.0) "—" else String.format(Locale.US, "%.1f", average)
            Row(Modifier.fillMaxWidth().frostPanel(24.dp,BrewColors.Peach).padding(vertical=14.dp)) {
                listOf("共计" to "${state.recipes.size} 杯", "本月" to "$monthCups 杯", "均分" to rating, "咖啡豆" to "$beanCount 支").forEach { (key,value) ->
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Text(value,fontWeight=FontWeight.SemiBold,color=BrewColors.Ink,fontSize=19.sp,maxLines=1)
                        Text(key,fontSize=11.sp,color=BrewColors.InkSoft)
                    }
                }
            }
        }
        item {
            GlassSegments(BookletFilter.entries, filter, { it.label }) { filterName = it.name }
        }
        if (recipes.isEmpty()) {
            item {
                EmptyHint(
                    title = if (state.recipes.isEmpty()) "日记还是空的" else "这个筛选下还没有",
                    body = if (state.recipes.isEmpty()) {
                        "每一杯按日期收录在这里。"
                    } else {
                        "换一个筛选条件，或者去调一杯新的。"
                    },
                    action = {
                        PrimaryButton("去调一杯", onMake, Modifier.width(160.dp))
                    }
                )
            }
        } else {
            grouped.forEach { (date, cups) ->
                item(key = "day-${date}") {
                    DayHeader(date = date, count = cups.size)
                }
                items(cups, key = { it.id }) { recipe ->
                    BookletRecipeCard(recipe, onClick = { onOpenRecipe(recipe.id) }, onCard = { onOpenCard(recipe.id) })
                }
            }
            item {
                BookletFooter()
            }
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            dayPart(date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()),
            fontSize=17.sp, fontWeight=FontWeight.SemiBold,
            color = BrewColors.InkSoft
        )
        Spacer(Modifier.width(7.dp))
        Text(
            "$count 杯",
            style = MaterialTheme.typography.labelSmall,
            color = BrewColors.MutedLight
        )
        Spacer(Modifier.width(10.dp))

    }
}

@Composable
private fun BookletRecipeCard(recipe: Recipe, onClick: () -> Unit, onCard: () -> Unit) {
    Column(Modifier.fillMaxWidth().frostPanel(28.dp, if (recipe.stirred) BrewColors.Peach else BrewColors.Sky).padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                RatingBeans(recipe.rating)
                Text(recipe.name,fontSize=21.sp,lineHeight=25.sp,fontWeight=FontWeight.Bold,color=BrewColors.Ink,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(recipe.beanName.ifBlank { "未记豆子" },fontSize=12.sp,lineHeight=16.sp,color=BrewColors.InkSoft)
                Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    Text("${recipe.totalGrams}g  ·  ${recipe.layers.size} 层",fontSize=13.sp,fontWeight=FontWeight.Medium,color=BrewColors.InkSoft)
                    recipe.price?.let { Text("¥$it",fontSize=13.sp,color=BrewColors.Forest) }
                }
                RatioRibbon(recipe)
                Text(recipe.layers.joinToString(" / ") { it.name },fontSize=12.sp,lineHeight=16.sp,color=BrewColors.InkSoft,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            CupDisplay(recipe.layers,recipe.stirred,Modifier.size(112.dp,140.dp),recipe.resolvedCapacity,recipe.glass)
        }
        if (recipe.notes.isNotBlank()) Text(recipe.notes, fontSize = 13.sp, lineHeight = 18.sp, color = BrewColors.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(recipe.createdAt.toTimeLabel(), Modifier.weight(1f), fontSize = 11.sp, color = BrewColors.Muted)
            Box(Modifier.frostPanel(18.dp).height(35.dp).clickable(onClick = onCard).padding(horizontal = 12.dp),contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.brewkin.beanbook.R.drawable.tasting_pass), null, Modifier.size(26.dp))
                    Text(" 制作随杯卡", fontSize = 12.sp, color = BrewColors.Ink)
                }
            }
        }
    }
}

@Composable
private fun BookletFooter() {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(36.dp).height(1.dp).background(BrewColors.Line))
        Text("一杯一杯，慢慢写厚。", Modifier.padding(top = 8.dp), fontSize = 11.sp, lineHeight = 14.sp, color = BrewColors.Muted)
        Overline("YIBEI · KEEP DRINKING SLOWLY")
    }
}
