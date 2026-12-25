package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.floatIn
import androidx.compose.foundation.lazy.itemsIndexed

import com.brewkin.beanbook.ui.components.AppSymbol
import com.brewkin.beanbook.ui.components.Symbol

import com.brewkin.beanbook.ui.components.GlassSegments
import androidx.compose.foundation.background
import com.brewkin.beanbook.ui.components.lens
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.data.AppState
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.BeanStatus
import com.brewkin.beanbook.data.ageDays
import com.brewkin.beanbook.data.status
import com.brewkin.beanbook.ui.components.BeanArtwork
import com.brewkin.beanbook.ui.components.EmptyHint
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PlusIcon
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.StatusTag
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.formatGrams
import com.brewkin.beanbook.ui.theme.originFlag
import java.io.File
import com.brewkin.beanbook.ui.components.paperTone
import com.brewkin.beanbook.ui.components.frostPanel
import com.brewkin.beanbook.ui.components.softClickable
import com.brewkin.beanbook.ui.components.ChevronRightIcon
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.brewkin.beanbook.R

private enum class BeanFilter(val label: String) {
    ALL("全部"),
    ACTIVE("冲煮中"),
    RESTING("养豆中"),
    FROZEN("冷冻")
}

@Composable
fun BeansScreen(
    state: AppState,
    imageFile: (Bean) -> File?,
    onAddBean: () -> Unit,
    onOpenBean: (String) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf(BeanFilter.ALL.name) }
    val filter = BeanFilter.valueOf(selectedFilter)
    val filtered = state.beans
        .filter { bean ->
            when (filter) {
                BeanFilter.ALL -> true
                BeanFilter.ACTIVE -> bean.status() == BeanStatus.ACTIVE
                BeanFilter.RESTING -> bean.status() == BeanStatus.RESTING
                BeanFilter.FROZEN -> bean.status() == BeanStatus.FROZEN
            }
        }
        .sortedWith(compareByDescending<Bean> { it.lastUsedAt }.thenByDescending { it.createdAt })

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BrewColors.Paper)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            Row(Modifier.floatIn(0, lift = 12f), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "豆仓",
                        style = MaterialTheme.typography.displayMedium,
                        color = BrewColors.Ink
                    )
                    Text("共 ${state.beans.size} 支咖啡豆  ·  剩余 ${formatGrams(state.totalRemaining())}", fontSize = 14.sp, color = BrewColors.InkSoft)
                }
                Row(Modifier.height(41.dp).lens(CircleShape, BrewColors.Ink, true)
                    .softClickable(onAddBean).semantics { contentDescription = "添加豆子" }
                    .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlusIcon(Modifier.size(16.dp), BrewColors.PaperSoft)
                    Text(" 添加", color = BrewColors.PaperSoft, fontSize = 14.sp)
                }
            }
        }
        item {
            GlassSegments(BeanFilter.entries, filter, { it.label }, Modifier.fillMaxWidth().floatIn(1)) { selectedFilter = it.name }
        }
        if (state.beans.isEmpty()) {
            item {
                EmptyHint(
                    title = "收下第一支豆子",
                    modifier = Modifier.floatIn(2),
                    body = "拍豆袋照片自动抠图；豆名、烘焙度、克重可稍后补。",
                    action = {
                        PrimaryButton("添加豆子", onAddBean, Modifier.width(170.dp))
                    }
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                EmptyHint(
                    title = "这里暂时没有豆子",
                    modifier = Modifier.floatIn(2),
                    body = "换一个筛选条件，或者再收一支新豆。",
                )
            }
        } else {
            itemsIndexed(filtered, key={ _, bean -> bean.id }) { index, bean ->
                BeanShelfCard(bean, imageFile(bean), Modifier.fillMaxWidth().animateItem(fadeInSpec = null)
                    .floatIn(if (index < 5) 2 + index else 0, side = .35f, lift = 34f)) { onOpenBean(bean.id) }
            }
            item {
                BeanShelfNote()
            }
        }
    }
}

@Composable
private fun BeanShelfCard(
    bean: Bean,
    imageFile: File?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(modifier.frostPanel(27.dp,bean.paperTone).softClickable(onClick).padding(17.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        BeanArtwork(bean,imageFile,Modifier.size(92.dp,135.dp).rotate(-7f),showStatus=false,bare=true)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                StatusTag(bean.status())
                Text("第 ${bean.ageDays()} 天",fontSize=11.sp,color=BrewColors.InkSoft)
            }
            Text(bean.name,fontSize=18.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.4).sp,color=BrewColors.Ink,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text("${originFlag(bean.origin)} ${bean.displayOrigin} · ${bean.roast.label}",fontSize=12.sp,lineHeight=16.sp,color=BrewColors.InkSoft)
            Text("${bean.roaster.ifBlank { "未记录烘焙商" }} · ${bean.process}",fontSize=12.sp,lineHeight=16.sp,color=BrewColors.InkSoft)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(formatGrams(bean.remainingGrams),fontSize=19.sp,fontWeight=FontWeight.SemiBold,color=BrewColors.Ink)
                Text(" / ${formatGrams(bean.totalGrams)}",Modifier.weight(1f),fontSize=12.sp,color=BrewColors.InkSoft)
                AppSymbol(Symbol.Open, Modifier.size(13.dp), BrewColors.InkSoft)
            }
            Box(Modifier.fillMaxWidth().height(5.dp).background(BrewColors.LineSoft,CircleShape)) {
                Box(Modifier.fillMaxWidth(bean.remainingRatio().coerceIn(0f,1f)).height(5.dp).background(BrewColors.LimeDeep,CircleShape))
            }
        }
    }
}

@Composable
internal fun StockGauge(ratio: Float) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(18.dp)) {
        val step = size.width / 30f
        repeat(30) { i ->
            val h = size.height * if (i % 5 == 0) 1f else .64f
            drawLine(if (i < ratio * 30) BrewColors.Lime else BrewColors.Ink.copy(alpha = .15f),
                androidx.compose.ui.geometry.Offset((i+.28f)*step, (size.height-h)/2),
                androidx.compose.ui.geometry.Offset((i+.28f)*step, (size.height+h)/2),
                step*.56f, androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
private fun BeanShelfNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .floatIn(4)
            .frostPanel(18.dp)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(BrewColors.Lime)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            "照片会自动抠图。轻点咖啡豆，调整余量、切换状态和查看记录。",
            style = MaterialTheme.typography.bodySmall,
            color = BrewColors.Muted
        )
    }
}
