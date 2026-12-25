package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.BrewArrival
import com.brewkin.beanbook.ui.components.floatIn
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.semantics.clearAndSetSemantics

import com.brewkin.beanbook.ui.components.AppSymbol
import com.brewkin.beanbook.ui.components.Symbol

import com.brewkin.beanbook.ui.components.GlassTextButton

import com.brewkin.beanbook.ui.components.GlassAlert
import com.brewkin.beanbook.ui.components.GlassMenu
import com.brewkin.beanbook.ui.components.GlassShape
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.brewkin.beanbook.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Modifier
import com.brewkin.beanbook.ui.components.frostPanel
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.data.status
import com.brewkin.beanbook.ui.components.BackIcon
import com.brewkin.beanbook.ui.components.ChevronRightIcon
import com.brewkin.beanbook.ui.components.CircleIconButton
import com.brewkin.beanbook.ui.components.CupDisplay
import com.brewkin.beanbook.ui.components.HyperBottomActionBar
import com.brewkin.beanbook.ui.components.actionClearance
import com.brewkin.beanbook.ui.components.MoreIcon
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.RatingBeans
import com.brewkin.beanbook.ui.components.SecondaryButton
import com.brewkin.beanbook.ui.components.SectionHeading
import com.brewkin.beanbook.ui.components.ShareIcon
import com.brewkin.beanbook.ui.components.SurfaceCard
import com.brewkin.beanbook.ui.components.TagPill
import com.brewkin.beanbook.ui.components.blendedColor
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.DMMono
import com.brewkin.beanbook.ui.theme.formatGrams
import com.brewkin.beanbook.ui.theme.hexColor
import com.brewkin.beanbook.ui.theme.ratingText
import com.brewkin.beanbook.ui.theme.toDateLabel
import com.brewkin.beanbook.ui.theme.toTimeLabel
import com.brewkin.beanbook.ui.components.readingWindow
import com.brewkin.beanbook.ui.components.lens
import java.util.Locale


@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    isMenu: Boolean,
    presenting: Boolean,
    endPresentation: () -> Unit,
    bean: Bean?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMakeCard: () -> Unit,
    onRepeat: () -> Unit,
    onOpenBean: (String) -> Unit,
    onShareFile: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var anchor by remember(recipe.id) { mutableStateOf(Rect.Zero) }
    val arrivingFromReceipt = remember(recipe.id) { presenting }
    DisposableEffect(recipe.id) { onDispose { endPresentation() } }
    var showMore by remember { mutableStateOf(false) }

    fun share() {
        val text = buildString {
            appendLine("「${recipe.name}」")
            appendLine("一杯 ${recipe.totalGrams}g、${recipe.layers.size} 层的咖啡。")
            if (recipe.beanName.isNotBlank()) appendLine("用豆：${recipe.beanName} · ${recipe.beanGrams}g")
            appendLine()
            recipe.layers.forEachIndexed { index, layer ->
                appendLine("${index + 1}. ${layer.name} ${layer.grams}g")
            }
            if (recipe.notes.isNotBlank()) {
                appendLine()
                appendLine(recipe.notes)
            }
            appendLine()
            appendLine("记录自「忆杯手记」")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, recipe.name)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "分享这一杯"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrewColors.Paper)
    ) {
        Box(Modifier.fillMaxSize().then(if (presenting) Modifier.clearAndSetSemantics {} else Modifier)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .readingWindow(hasActions = true),
            contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 28.dp + actionClearance()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(if (isMenu) "每杯配方" else "${recipe.createdAt.toDateLabel()}  ·  ${recipe.createdAt.toTimeLabel()}", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = BrewColors.InkSoft)
                        RatingBeans(recipe.rating, filledColor = BrewColors.Ink)
                        Text(ratingText(recipe.rating), style = MaterialTheme.typography.labelSmall, color = BrewColors.InkSoft)
                    }
                    CupDisplay(recipe.layers, recipe.stirred, Modifier.fillMaxWidth().height(222.dp)
                        .then(when {
                            presenting -> Modifier.onGloballyPositioned { anchor = it.boundsInRoot() }
                                .graphicsLayer { alpha = 0f }
                            arrivingFromReceipt -> Modifier
                            else -> Modifier.floatIn(0, lift = 16f)
                        }),
                        capacity = recipe.resolvedCapacity, glass = recipe.glass, art = recipe.latteArt)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recipe.price?.let { Text("¥$it", style = MaterialTheme.typography.titleSmall, color = BrewColors.Forest) }
                            Text(recipe.name, fontSize = 29.sp, style = MaterialTheme.typography.headlineMedium, color = BrewColors.Ink)
                            Row(Modifier.clickable(enabled = bean != null) { bean?.let { onOpenBean(it.id) } }, verticalAlignment = Alignment.CenterVertically) {
                                Text(recipe.beanName.ifBlank { "未记豆子" }, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodySmall, color = BrewColors.Muted)
                                if (bean != null) ChevronRightIcon(Modifier.size(12.dp), BrewColors.Muted)
                            }
                        }
                        Text("${recipe.totalGrams} g", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                    }
                    Column(Modifier.fillMaxWidth().floatIn(2).frostPanel(25.dp, BrewColors.Sky).padding(17.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            RecipeStat("${recipe.resolvedCapacity}g", "杯容量", Modifier.weight(1f))
                            RecipeStat("${recipe.beanGrams}g", "用豆", Modifier.weight(1f))
                            RecipeStat("${recipe.layers.size} 层", "层数", Modifier.weight(1f))
                            RecipeStat(String.format(Locale.US, "%.1f", recipe.rating.toDouble()), "评分", Modifier.weight(1f))
                        }
                        Box(Modifier.fillMaxWidth().height(4.dp).background(BrewColors.LineSoft, CircleShape)) {
                            Box(Modifier.fillMaxWidth((recipe.totalGrams.toFloat() / recipe.resolvedCapacity.coerceAtLeast(1)).coerceIn(0f, 1f))
                                .height(4.dp).background(BrewColors.LimeDeep, CircleShape))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        TagPill(recipe.mouthfeel, background = BrewColors.Card, dotColor = BrewColors.ButterDeep)
                        TagPill(recipe.sweetness, background = BrewColors.Card, dotColor = BrewColors.RoseDeep)
                        if (recipe.stirred) {
                            TagPill("已搅拌", background = BrewColors.Card, dotColor = BrewColors.LimeDeep)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().floatIn(3).frostPanel(26.dp, BrewColors.LimeSoft).clickable(onClick = onMakeCard)
                    .padding(horizontal = 15.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.tasting_pass), null, Modifier.size(55.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("制作随杯卡", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                        Text("AI 文案、插画与打印", fontSize = 12.sp, color = BrewColors.InkSoft)
                    }
                    Box(Modifier.size(34.dp).lens(CircleShape, raised = true), contentAlignment = Alignment.Center) {
                        AppSymbol(Symbol.Open, Modifier.size(16.dp))
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().floatIn(4).frostPanel(26.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("配方层次", Modifier.weight(1f), fontSize = 18.sp, color = BrewColors.Ink, fontWeight = FontWeight.Bold)
                        Text("${recipe.totalGrams} g", fontSize = 16.sp, color = BrewColors.Ink, fontWeight = FontWeight.Bold)
                    }
                    RatioRibbon(recipe)
                    recipe.layers.forEachIndexed { index, layer ->
                        val percent = layer.grams * 100 / recipe.totalGrams.coerceAtLeast(1)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text((index + 1).toString().padStart(2, '0'), fontSize = 11.sp, color = BrewColors.Muted)
                            Box(Modifier.size(12.dp).background(layer.colorHex.hexColor(), CircleShape))
                            Text(layer.name, Modifier.weight(1f), fontSize = 14.sp, color = BrewColors.Ink)
                            Text("${layer.grams}g", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                            Text("$percent%", Modifier.width(42.dp), fontSize = 12.sp, color = BrewColors.Muted, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                    }
                }
            }
            if (recipe.notes.isNotBlank()) {
                item {
                    SurfaceCard(Modifier.fillMaxWidth(), color = BrewColors.LimeSoft.copy(alpha = 0.55f), border = null) {
                        Column(Modifier.padding(18.dp)) {
                            Overline("品鉴笔记", color = BrewColors.Forest)
                            Spacer(Modifier.height(7.dp))
                            Text(
                                recipe.notes,
                                style = MaterialTheme.typography.bodyLarge,
                                color = BrewColors.InkSoft
                            )
                        }
                    }
                }
            }
            val beanForSection = bean
            if (beanForSection != null) {
                item {
                    SectionHeading("用到的豆子", overline = "THE BEAN")
                }
                item {
                    Surface(
                        onClick = { onOpenBean(beanForSection.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostPanel(22.dp),
                        shape = GlassShape(22.dp),
                        color = Color.Transparent,
                        border = null
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.brewkin.beanbook.ui.components.BeanPlaceholder(beanForSection, Modifier.size(50.dp, 56.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    beanForSection.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrewColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${beanForSection.origin} · ${beanForSection.roast.label} · ${beanForSection.process}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrewColors.Muted
                                )
                            }
                            Text(
                                formatGrams(beanForSection.remainingGrams),
                                style = MaterialTheme.typography.labelLarge,
                                color = BrewColors.Forest
                            )
                            Spacer(Modifier.width(3.dp))
                            ChevronRightIcon(Modifier.size(14.dp), BrewColors.MutedLight)
                        }
                    }
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmDelete = true }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "从目录删除这一杯",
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
            Text(if (isMenu) "菜单配方" else "配方详情", Modifier.weight(1f).padding(start = 9.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BrewColors.Ink)
            CircleIconButton(onClick = onEdit, description = "编辑配方", background = BrewColors.Lime, border = null) {
                com.brewkin.beanbook.ui.components.EditIcon(Modifier.size(18.dp), BrewColors.InkSolid)
            }
            Spacer(Modifier.width(6.dp))
            CircleIconButton(
                onClick = { share() },
                description = "分享这一杯",
                background = Color.Transparent,
                border = null
            ) { ShareIcon(Modifier.size(18.dp), BrewColors.Ink) }
            Spacer(Modifier.width(2.dp))
            Box {
                CircleIconButton(
                    onClick = { showMore = true },
                    description = "更多",
                    background = Color.Transparent,
                    border = null
                ) { MoreIcon(Modifier.size(18.dp), BrewColors.Ink) }
                GlassMenu(
                    expanded = showMore,
                    onDismissRequest = { showMore = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("编辑配方", color = BrewColors.InkSoft) },
                        onClick = {
                            showMore = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("制作随杯卡", color = BrewColors.InkSoft) },
                        onClick = {
                            showMore = false
                            onMakeCard()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("发送配方文件（离线）", color = BrewColors.InkSoft) },
                        onClick = {
                            showMore = false
                            onShareFile()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("删除这一杯", color = BrewColors.Brown) },
                        onClick = {
                            showMore = false
                            confirmDelete = true
                        }
                    )
                }
            }
        }

        HyperBottomActionBar(
            modifier = Modifier.align(Alignment.BottomCenter).floatIn(5, lift = 39f)
        ) {
            SecondaryButton("分享", { share() }, Modifier.weight(1f))
            SecondaryButton("编辑", onEdit, Modifier.weight(1f))
            PrimaryButton(if (isMenu) "制作这杯" else "再调一杯", onRepeat, Modifier.weight(1.5f))
        }
        }
        if (presenting) {
            if (anchor != Rect.Zero) BrewArrival(recipe, anchor, endPresentation)
            else com.brewkin.beanbook.ui.components.GlassBackdrop(Modifier.fillMaxSize())
        }
    }

    if (confirmDelete) {
        GlassAlert(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这一杯？", color = BrewColors.Ink) },
            text = { Text(if (isMenu) "只移除菜单配方，历史记录与库存不变。" else "删除这次记录，不影响菜单，已扣库存不退回。", color = BrewColors.Muted) },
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
private fun RecipeStat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(value, fontSize = if (value.length > 5) 14.sp else 17.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink, maxLines = 1)
        Text(label, fontSize = 11.sp, color = BrewColors.InkSoft)
    }
}

@Composable
internal fun RatioRibbon(recipe: Recipe, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(BrewColors.Ink.copy(alpha = .08f))
        .border(.8.dp, BrewColors.Ink.copy(alpha = .08f), CircleShape)) {
        recipe.layers.filter { it.grams > 0 }.forEach { layer ->
            Box(Modifier.weight(layer.grams.toFloat()).height(12.dp).padding(end = 1.dp)
                .background(layer.colorHex.hexColor(), RoundedCornerShape(3.dp)))
        }
    }
}
