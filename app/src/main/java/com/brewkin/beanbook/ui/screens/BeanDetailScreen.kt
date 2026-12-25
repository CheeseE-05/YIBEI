package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.AppSymbol
import com.brewkin.beanbook.ui.components.Symbol

import com.brewkin.beanbook.ui.components.GlassTextButton

import com.brewkin.beanbook.ui.components.GlassAlert
import com.brewkin.beanbook.ui.components.SheetHost
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.brewkin.beanbook.ui.components.frostPanel
import com.brewkin.beanbook.ui.components.softClickable
import com.brewkin.beanbook.ui.components.floatIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.data.ageDays
import com.brewkin.beanbook.data.packSummary
import com.brewkin.beanbook.data.freezeStart
import com.brewkin.beanbook.data.BeanStatus
import com.brewkin.beanbook.data.ageHint
import com.brewkin.beanbook.data.status
import com.brewkin.beanbook.ui.components.BackIcon
import com.brewkin.beanbook.ui.components.BeanPlaceholder
import com.brewkin.beanbook.ui.components.GlassShape
import com.brewkin.beanbook.ui.components.CircleIconButton
import com.brewkin.beanbook.ui.components.actionClearance
import com.brewkin.beanbook.ui.components.DotSeparator
import com.brewkin.beanbook.ui.components.EditIcon
import com.brewkin.beanbook.ui.components.EmptyHint
import com.brewkin.beanbook.ui.components.HyperBottomActionBar
import com.brewkin.beanbook.ui.components.CupDisplay
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.RatingBeans
import com.brewkin.beanbook.ui.components.SecondaryButton
import com.brewkin.beanbook.ui.components.SectionHeading
import com.brewkin.beanbook.ui.components.StatusTag
import com.brewkin.beanbook.ui.components.SurfaceCard
import com.brewkin.beanbook.ui.components.TagPill
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.DMMono
import com.brewkin.beanbook.ui.theme.formatGrams
import com.brewkin.beanbook.ui.theme.hexColor
import com.brewkin.beanbook.ui.theme.originFlag
import com.brewkin.beanbook.ui.theme.toShortDate
import com.brewkin.beanbook.ui.theme.toTimeLabel
import com.brewkin.beanbook.ui.components.readingWindow
import com.brewkin.beanbook.ui.components.paperTone
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeanDetailScreen(
    bean: Bean,
    recipes: List<Recipe>,
    onStatus: (Bean) -> Unit,
    imageFile: File?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMake: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val changing = remember(bean.id) { mutableStateOf(false) }
    SheetHost(changing) { BeanPhaseSheet(bean, { changing.value = false }, onStatus) }
    val status = bean.status()
    val related = remember(recipes, bean.id) {
        recipes.filter { it.beanId == bean.id }.sortedByDescending { it.createdAt }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrewColors.Paper)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .readingWindow(hasActions = true),
            contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 28.dp + actionClearance()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    com.brewkin.beanbook.ui.components.BeanArtwork(bean, imageFile,
                        Modifier.fillMaxWidth().height(210.dp).floatIn(0, side = -.5f, lift = 36f).rotate(-6f), showStatus = false, bare = true)
                    Text(bean.name, Modifier.floatIn(1), style = MaterialTheme.typography.headlineMedium, fontSize = 29.sp, color = BrewColors.Ink)
                    Text("${originFlag(bean.origin)} ${bean.displayOrigin}   /   ${bean.roaster.ifBlank { "未记录烘焙商" }}   /   第 ${bean.ageDays()} 天", style = MaterialTheme.typography.bodyMedium, color = BrewColors.Muted)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        bean.flavors.ifEmpty { listOf(bean.process) }.forEach {
                            TagPill(it, background = BrewColors.Card, foreground = BrewColors.InkSoft, dotColor = BrewColors.Lime)
                        }
                    }
                    Column(Modifier.fillMaxWidth().floatIn(3).frostPanel(26.dp, bean.paperTone).softClickable { changing.value = true }.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatGrams(bean.remainingGrams), fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                            Text("  / ${formatGrams(bean.totalGrams)}", Modifier.weight(1f), fontSize = 13.sp, color = BrewColors.InkSoft)
                            StatusTag(status)
                        }
                        StockGauge(bean.remainingRatio())
                        Row {
                            Text(bean.ageHint(), Modifier.weight(1f), fontSize = 12.sp, color = BrewColors.InkSoft)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("切换状态", fontSize = 12.sp, color = BrewColors.LimeDeep)
                                AppSymbol(Symbol.Next, Modifier.padding(start = 4.dp).size(10.dp), BrewColors.LimeDeep)
                            }
                        }
                        Text(when (status) {
                            BeanStatus.FROZEN -> "${bean.freezeStart.toShortDate()} 冷冻 · ${bean.packSummary()}"
                            BeanStatus.ACTIVE -> "${bean.openedAt.toShortDate()} 开袋 · ${bean.storage.label}"
                            else -> bean.storage.label
                        }, fontSize = 12.sp, color = BrewColors.InkSoft)
                    }
                }
            }
            item {
                SurfaceCard(Modifier.fillMaxWidth().floatIn(4)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("豆子档案", fontSize = 18.sp, color = BrewColors.Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(13.dp))
                        Row {
                            DetailCell("烘焙度", bean.roast.label, Modifier.weight(1f))
                            DetailCell("处理法", bean.process, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))
                        Row {
                            DetailCell("产区", bean.region.ifBlank { "未记录" }, Modifier.weight(1f))
                            DetailCell("烘焙日", bean.roastDate.toShortDate(), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))
                        Row {
                            DetailCell("总克重", formatGrams(bean.totalGrams), Modifier.weight(1f))
                            DetailCell("剩余", formatGrams(bean.remainingGrams), Modifier.weight(1f))
                        }
                    }
                }
            }
            if (bean.note.isNotBlank()) {
                item {
                    Row(Modifier.fillMaxWidth().frostPanel(23.dp, BrewColors.LimeSoft).padding(16.dp)) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(54.dp)
                                .clip(CircleShape)
                                .background(BrewColors.Lime)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Overline("品鉴笔记")
                            Spacer(Modifier.height(5.dp))
                            Text(
                                bean.note,
                                style = MaterialTheme.typography.bodyLarge,
                                color = BrewColors.InkSoft
                            )
                        }
                    }
                }
            }
            item {
                SectionHeading(
                    title = "用这支豆调过",
                    overline = "CUPS WITH THIS BEAN"
                )
            }
            if (related.isEmpty()) {
                item {
                    EmptyHint(
                        title = "还没有用过这支豆",
                        body = "去调一杯，它会自动记到这支豆的名下。",
                        action = {
                            PrimaryButton("用这支豆调一杯", onMake, Modifier.width(200.dp))
                        }
                    )
                }
            } else {
                items(related.size) { index ->
                    val recipe = related[index]
                    BeanRecipeRow(recipe) { onOpenRecipe(recipe.id) }
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmDelete = true }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "删除这支豆子",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrewColors.Muted
                    )
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp).fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                onClick = onBack,
                description = "返回",
                background = Color.Transparent,
                border = null
            ) { BackIcon(Modifier.size(18.dp), BrewColors.Ink) }
            Text("豆子详情", Modifier.weight(1f).padding(start = 9.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BrewColors.Ink)
            CircleIconButton(
                onClick = onEdit,
                description = "编辑豆子",
                background = Color.Transparent,
                border = null
            ) { EditIcon(Modifier.size(18.dp), BrewColors.Ink) }
        }

        HyperBottomActionBar(
            modifier = Modifier.align(Alignment.BottomCenter).floatIn(5, lift = 39f)
        ) {
            SecondaryButton("编辑", onEdit, Modifier.weight(1f))
            PrimaryButton("调一杯", onMake, Modifier.weight(1.4f))
        }
    }

    if (confirmDelete) {
        GlassAlert(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这支豆子？", color = BrewColors.Ink) },
            text = {
                Text(
                    "豆子会从豆仓移除；已经调过的配方还会留在目录里。",
                    color = BrewColors.Muted
                )
            },
            confirmButton = {
                GlassTextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("删除", color = BrewColors.Brown) }
            },
            dismissButton = {
                GlassTextButton(onClick = { confirmDelete = false }) { Text("再想想", color = BrewColors.Muted) }
            }
        )
    }
}

@Composable
private fun DetailCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = BrewColors.Muted
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = BrewColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BeanRecipeRow(recipe: Recipe, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .frostPanel(24.dp),
        shape = GlassShape(24.dp),
        color = Color.Transparent,
        border = null
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 58.dp, height = 70.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BrewColors.PaperSoft),
                contentAlignment = Alignment.Center
            ) {
                CupDisplay(
                    recipe.layers,
                    recipe.stirred,
                    Modifier.fillMaxSize().padding(8.dp), recipe.resolvedCapacity, recipe.glass, recipe.latteArt
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = BrewColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        recipe.createdAt.toTimeLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = BrewColors.Muted
                    )
                    Spacer(Modifier.width(7.dp))
                    DotSeparator()
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "${recipe.totalGrams}g · ${recipe.layers.size} 层",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrewColors.Muted
                    )
                }
            }
            RatingBeans(recipe.rating, filledColor = BrewColors.Ink)
        }
    }
}
