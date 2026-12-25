package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.floatIn
import com.brewkin.beanbook.ui.components.fromMenu
import com.brewkin.beanbook.ui.components.cupPulse
import androidx.compose.foundation.lazy.itemsIndexed

import com.brewkin.beanbook.ui.components.AppSymbol
import com.brewkin.beanbook.ui.components.Symbol

import com.brewkin.beanbook.ui.components.GlassTextButton

import com.brewkin.beanbook.ui.components.GlassAlert
import com.brewkin.beanbook.ui.components.GlassSheet
import com.brewkin.beanbook.ui.components.GlassSegments
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.brewkin.beanbook.ui.components.rememberSelectionMotion
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.ContentScale
import com.brewkin.beanbook.ui.components.frostPanel
import com.brewkin.beanbook.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.brewkin.beanbook.ui.components.GlassSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.brewkin.beanbook.ui.components.lens
import com.brewkin.beanbook.BrewMode
import com.brewkin.beanbook.data.stockCost
import com.brewkin.beanbook.data.bagSize
import com.brewkin.beanbook.data.BeanStatus
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.MakerDraft
import com.brewkin.beanbook.data.AppState
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.cupRange
import com.brewkin.beanbook.data.GlassStyle
import androidx.compose.ui.semantics.selected
import com.brewkin.beanbook.data.CustomIngredient
import com.brewkin.beanbook.data.IngredientKind
import com.brewkin.beanbook.data.IngredientSpec
import com.brewkin.beanbook.data.Ingredients
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.data.RecipeLayer
import com.brewkin.beanbook.data.ageDays
import com.brewkin.beanbook.data.status
import com.brewkin.beanbook.ui.components.BeanArtwork
import com.brewkin.beanbook.ui.components.BeanIcon
import com.brewkin.beanbook.ui.components.BrewTextField
import com.brewkin.beanbook.ui.components.CheckIcon
import com.brewkin.beanbook.ui.components.ChevronRightIcon
import com.brewkin.beanbook.ui.components.CircleIconButton
import com.brewkin.beanbook.ui.components.CloseIcon
import com.brewkin.beanbook.ui.components.DotSeparator
import com.brewkin.beanbook.ui.components.EditIcon
import com.brewkin.beanbook.ui.components.CupDisplay
import com.brewkin.beanbook.ui.components.SheetHost
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PlusIcon
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.RatingBeans
import com.brewkin.beanbook.ui.components.SecondaryButton
import com.brewkin.beanbook.ui.components.SmallChoice
import com.brewkin.beanbook.ui.components.StirIcon
import com.brewkin.beanbook.ui.components.TrashIcon
import com.brewkin.beanbook.ui.components.UndoIcon
import com.brewkin.beanbook.ui.components.blendedColor
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.DMMono
import com.brewkin.beanbook.ui.theme.formatGrams
import com.brewkin.beanbook.ui.theme.hexColor
import com.brewkin.beanbook.ui.theme.ratingText
import com.brewkin.beanbook.ui.theme.toShortDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakerScreen(
    onDose: (Int) -> Unit, onLeave: () -> Unit, onArt: (String?) -> Unit,
    state: AppState,
    draft: MakerDraft,
    editingRecipe: Recipe?,
    imageFile: (Bean) -> File?,
    onPour: (IngredientSpec, Int) -> Int,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onStir: () -> Unit,
    onSelectBean: (String?) -> Unit,
    onCup: (Int, GlassStyle) -> Unit,
    onAddCustom: (String, String, IngredientKind) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onEditLayer: (Int, Int) -> Unit,
    onRemoveLayer: (Int) -> Unit,
    onSave: (
        name: String,
        beanId: String?,
        rating: Int,
        notes: String,
        mouthfeel: String,
        sweetness: String,
        beanGrams: Int,
        price: Int?,
        onSaved: (String) -> Unit
    ) -> Unit,
    onOpenRecipe: (String) -> Unit
) {
    val selectedBean = state.beanById(draft.beanId)
    val allIngredients = remember(state.customIngredients) {
        state.customIngredients.map { it.toSpec() } + Ingredients.builtIn
    }
    val showCapacity = rememberSaveable { mutableStateOf(false) }
    var showBeanPicker by rememberSaveable { mutableStateOf(false) }
    var showSaveSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomSheet by rememberSaveable { mutableStateOf(false) }
    var doseText by rememberSaveable { mutableStateOf<String?>(null) }
    doseText?.let { text ->
        GlassAlert(onDismissRequest = { doseText = null }, title = { Text("每杯用豆量 · g") },
            text = {
                Column {
                    BrewTextField(value = text, onValueChange = { doseText = it.filter(Char::isDigit).take(3) },
                        label = "克数", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    if (selectedBean?.status() == BeanStatus.FROZEN)
                        Text("每袋 ${selectedBean.bagSize} g，制作时按整袋扣库。")
                }
            },
            confirmButton = { GlassTextButton(enabled = (text.toIntOrNull() ?: 0) in 1..999,
                onClick = { onDose(text.toInt()); doseText = null }) { Text("确定") } },
            dismissButton = { GlassTextButton(onClick = { doseText = null }) { Text("取消") } })
    }
    var artOpen by remember { mutableStateOf(false) }
    if (artOpen) LatteStudio(draft.artwork, draft.source?.latteArt, draft.source != null,
        close = { artOpen = false }, apply = { onArt(it); artOpen = false })
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var editingLayer by rememberSaveable { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val layerToEdit = editingLayer?.let { draft.layers.getOrNull(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrewColors.Paper)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = if (draft.mode == BrewMode.MENU || editingRecipe != null) 10.dp else 76.dp)
        ) {
            val adding = draft.mode == BrewMode.MENU
            val editing = editingRecipe != null
            val ready = draft.layers.isNotEmpty()
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(when { adding -> "新增菜单"; editing -> "编辑配方"; else -> "调一杯" },
                        fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, color = BrewColors.Ink)
                    Text(when {
                        adding -> "仅存配方，不扣库存"
                        editing -> editingRecipe.name
                        draft.mode == BrewMode.BOTH -> "记录并加入菜单"
                        else -> draft.source?.name.orEmpty()
                    }, Modifier.weight(1f), fontSize = 13.sp, lineHeight = 18.sp, color = BrewColors.InkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                }
                Row(Modifier.fillMaxWidth().floatIn(1), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BenchAction(if (editing || adding) "取消" else "重选", Modifier.weight(1f), onClick = onLeave)
                    BenchAction("${draft.glass.title} ${draft.capacity}g", Modifier.weight(1.65f), trailing = Symbol.Down,
                        onClick = { showCapacity.value = true })
                    BenchAction(if (editing || adding) "保存" else "记录", Modifier.weight(1f),
                        primary = true, enabled = ready, onClick = { showSaveSheet = true })
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val compact = maxHeight < 510.dp
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)) {
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                        val short = maxHeight < 227.dp
                        val massWidth = minOf(86.dp,maxWidth*.216f)
                        val margin = if (draft.glass == GlassStyle.LATTE) 192.dp else 168.dp
                        CupDisplay(draft.layers, draft.stirred, Modifier.offset(x=14.dp).size((maxWidth-margin).coerceAtLeast(0.dp),minOf(maxHeight,330.dp))
                            .fromMenu(draft.source?.id, when (draft.glass) {
                                GlassStyle.LATTE -> 1.2f
                                GlassStyle.HIGHBALL -> .71f
                                GlassStyle.TULIP -> .775f
                            }).cupPulse(Triple(draft.glass, draft.stirred, draft.layers.size)),draft.capacity,draft.glass,draft.artwork)
                        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.width(massWidth).floatIn(1, side = -.6f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                Text("净重 / g",fontSize=12.sp,color=BrewColors.InkSoft)
                                Text("${draft.totalGrams}",fontSize=if(draft.totalGrams>=1000) 26.sp else 39.sp,lineHeight=45.sp,
                                    fontWeight=FontWeight.SemiBold,maxLines=1,color=BrewColors.Ink)
                                Box(Modifier.fillMaxWidth().height(5.dp).background(BrewColors.LineSoft,CircleShape)) {
                                    Box(Modifier.fillMaxWidth((draft.totalGrams.toFloat()/draft.capacity.coerceAtLeast(1)).coerceIn(0f,1f)).fillMaxHeight().background(BrewColors.LimeDeep,CircleShape))
                                }
                                Text(if(draft.remaining==0) "已满" else "可加 ${draft.remaining}g",fontSize=11.sp,maxLines=1,color=BrewColors.InkSoft)
                            }
                            Spacer(Modifier.weight(1f))
                            Column(Modifier.floatIn(2, side = 1f).lens(CircleShape,raised=true).padding(5.dp),verticalArrangement=Arrangement.spacedBy(if(short) 5.dp else 10.dp)) {
                                listOf("撤销",if(draft.stirred) "分层" else "搅拌","清空").forEachIndexed { i,title ->
                                    Column(Modifier.size(46.dp,if(short) 44.dp else 50.dp).clip(CircleShape)
                                        .clickable(enabled=i!=2 || draft.layers.isNotEmpty()) {
                                            when(i) {0 -> onUndo(); 1 -> onStir(); else -> showClearConfirm=true}
                                        }.semantics { contentDescription=title },horizontalAlignment=Alignment.CenterHorizontally,
                                        verticalArrangement=Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                                        when(i) {0 -> UndoIcon(Modifier.size(17.dp),BrewColors.Ink); 1 -> StirIcon(Modifier.size(17.dp),BrewColors.Ink); else -> TrashIcon(Modifier.size(17.dp),BrewColors.Ink)}
                                        if(!short) Text(title,fontSize=10.sp,lineHeight=13.sp,color=BrewColors.Ink)
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).padding(start = 20.dp).floatIn(2, lift = 12f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${draft.layers.size} 层", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                        if (draft.layers.isEmpty()) {
                            Text("按住原料倒入，轻点分层可调克重", Modifier.padding(horizontal = 12.dp),
                                fontSize = 12.sp, color = BrewColors.InkSoft)
                        } else LazyRow(
                            Modifier.weight(1f).height(56.dp),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(draft.layers.size, key = { draft.layers.lastIndex - it }) { reverseIndex ->
                                val index = draft.layers.lastIndex - reverseIndex
                                val layer = draft.layers[index]
                                Box(Modifier.height(56.dp).animateItem(placementSpec = null), contentAlignment = Alignment.Center) {
                                    Row(
                                        Modifier.height(38.dp).lens(CircleShape, raised = true)
                                            .clickable { editingLayer = index }.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(10.dp).background(layer.colorHex.hexColor(), CircleShape))
                                        Text(layer.name, fontSize = 13.sp, color = BrewColors.Ink)
                                        Text("${layer.grams}g", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrewColors.Ink)
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().floatIn(3).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.weight(1f).height(48.dp).frostPanel(24.dp).clickable { showBeanPicker = true }
                            .padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedBean == null) Image(painterResource(R.drawable.beans_2), null, Modifier.size(34.dp, 40.dp))
                            else BeanArtwork(selectedBean, imageFile(selectedBean), Modifier.size(34.dp,40.dp), radius = 5.dp, showStatus = false, bare = true)
                            Column(Modifier.weight(1f)) {
                                Text(selectedBean?.name ?: "选择咖啡豆", fontSize = 14.sp, lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium, color = BrewColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (selectedBean != null) Text("余 ${formatGrams(selectedBean.remainingGrams)}" +
                                    if (selectedBean.status() == BeanStatus.FROZEN) " · ${selectedBean.bagSize}g / 袋" else "",
                                    color = BrewColors.Muted, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
                            }
                            AppSymbol(Symbol.Down, Modifier.size(13.dp))
                        }
                        if (selectedBean != null) BenchAction("${draft.dose} g", trailing = Symbol.Down, modifier =
                            Modifier.width(94.dp).semantics { contentDescription = "每杯用豆量" },
                            onClick = { doseText = draft.dose.toString() })
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(44.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("原料", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = BrewColors.Ink)
                        if (draft.canDraw) {
                            Spacer(Modifier.weight(1f))
                            BenchAction("手动拉花", Modifier.size(94.dp, 40.dp), onClick = { artOpen = true })
                        } else Text("按住倒入，松手即停", fontSize = 11.sp, color = BrewColors.Muted,
                            modifier = Modifier.weight(1f), maxLines = 1)
                        BenchAction("自定义", Modifier.size(94.dp, 40.dp), leading = Symbol.Plus, onClick = { showCustomSheet = true })
                    }
                    LazyRow(Modifier.padding(bottom = 7.dp), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(allIngredients, key = { _, item -> item.id }) { i, ingredient ->
                            Box(Modifier.floatIn(if (i < 5) 3 + i else 0, side = .45f)) { IngredientCard(ingredient,onPour) }
                        }
                        item { AddCustomCard { showCustomSheet = true } }
                    }
                }
            }
        }
    }

    SheetHost(showCapacity) {
        CapacitySheet(draft, editingRecipe != null, { showCapacity.value = false }) { grams, glass ->
            onCup(grams, glass)
            showCapacity.value = false
        }
    }
    if (showBeanPicker) {
        BeanPickerSheet(
            state = state,
            selectedBeanId = draft.beanId,
            imageFile = imageFile,
            onSelect = {
                onSelectBean(it)
                showBeanPicker = false
            },
            onDismiss = { showBeanPicker = false }
        )
    }
    if (showCustomSheet) {
        CustomIngredientSheet(
            existing = state.customIngredients,
            onDelete = onDeleteCustom,
            onAdd = { name, color, kind ->
                onAddCustom(name, color, kind)
                showCustomSheet = false
            },
            onDismiss = { showCustomSheet = false }
        )
    }
    if (showSaveSheet) {
        SaveCupSheet(
            draft = draft,
            state = state,
            editing = editingRecipe,
            saving = saving,
            onDismiss = { if (!saving) showSaveSheet = false },
            onSave = { name, beanId, rating, notes, mouthfeel, sweetness, grams, price ->
                if (saving) return@SaveCupSheet
                saving = true
                onSave(name, beanId, rating, notes, mouthfeel, sweetness, grams, price) { id ->
                    if (id.isEmpty()) {
                        saving = false
                        android.widget.Toast.makeText(appContext, "保存失败，请检查库存及存储空间。", android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        showSaveSheet = false
                        onOpenRecipe(id)
                    }
                }
            }
        )
    }
    if (layerToEdit != null) {
        val index = editingLayer
        LayerEditSheet(
            layer = layerToEdit,
            maxGrams = layerToEdit.grams + draft.remaining,
            onDismiss = { editingLayer = null },
            onRemove = {
                if (index != null) onRemoveLayer(index)
                editingLayer = null
            },
            onApply = { grams ->
                if (index != null) onEditLayer(index, grams)
                editingLayer = null
            }
        )
    }
    if (showClearConfirm) {
        GlassAlert(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("倒掉这一杯？", color = BrewColors.Ink) },
            text = { Text("杯里的层次会清空，豆子和材料不会受影响。", color = BrewColors.Muted) },
            confirmButton = {
                GlassTextButton(onClick = {
                    showClearConfirm = false
                    onClear()
                }) { Text("倒掉", color = BrewColors.Brown) }
            },
            dismissButton = {
                GlassTextButton(onClick = { showClearConfirm = false }) { Text("再留一下", color = BrewColors.Muted) }
            }
        )
    }
}

private fun vessel(id: String): Int? = when (id) {
        "espresso" -> R.drawable.pour_espresso
        "coldbrew" -> R.drawable.pour_coldbrew
        "water" -> R.drawable.pour_water
        "matcha" -> R.drawable.pour_matcha
        "blacktea" -> R.drawable.pour_blacktea
        "oolong" -> R.drawable.pour_oolong
        "milk" -> R.drawable.pour_milk
        "oat" -> R.drawable.pour_oat
        "coconut" -> R.drawable.pour_coconut
        "soy" -> R.drawable.pour_soy
        "foam" -> R.drawable.pour_foam
        "cheesefoam" -> R.drawable.pour_cheesefoam
        "cream" -> R.drawable.pour_cream
        "caramel" -> R.drawable.pour_caramel
        "vanilla" -> R.drawable.pour_vanilla
        "choc" -> R.drawable.pour_choc
        "osmanthus" -> R.drawable.pour_osmanthus
        "condensed" -> R.drawable.pour_condensed
        "brownsugar" -> R.drawable.pour_brownsugar
        "hazelnut" -> R.drawable.pour_hazelnut
        "honey" -> R.drawable.pour_honey
        "passion" -> R.drawable.pour_passion
        "lemon" -> R.drawable.pour_lemon
        "mango" -> R.drawable.pour_mango
        "strawberry" -> R.drawable.pour_strawberry
        "ice" -> R.drawable.pour_ice
        "soda" -> R.drawable.pour_soda
        else -> null
    }

@Composable
private fun IngredientCard(
    spec: IngredientSpec,
    onPour: (IngredientSpec, Int) -> Int
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val contact = rememberSelectionMotion(1, 0)
    val color = spec.colorHex.hexColor()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(80.dp, 94.dp)
            .graphicsLayer { scaleX = 1f - .06f * contact.lift.value; scaleY = scaleX }
            .frostPanel(20.dp, if (contact.preview >= 0) BrewColors.LimeSoft else BrewColors.Card)
            .pointerInput(spec.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    contact.press()
                    var started = false
                    var cancelled = false
                    val pourJob = scope.launch {
                        // A short delay separates a tap from a tray swipe.
                        delay(150)
                        if (!cancelled) {
                            started = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPour(spec, (spec.rate / 2).coerceAtLeast(8))
                            while (isActive) {
                                delay(115)
                                if (onPour(spec, (spec.rate / 12).coerceAtLeast(2)) == 0) break
                            }
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                            if (!change.pressed) {
                                if (!started) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPour(spec, (spec.rate / 2).coerceAtLeast(8))
                                }
                                break
                            }
                        }
                    } finally {
                        cancelled = true
                        pourJob.cancel()
                        contact.release()
                    }
                }
            }
            .padding(vertical = 3.dp, horizontal = 4.dp)
            .semantics {
                contentDescription = "倒入${spec.name}"
                onClick(label = "倒入${spec.name}") {
                    onPour(spec, (spec.rate / 2).coerceAtLeast(8))
                    true
                }
            }
    ) {
        val asset = vessel(spec.id)
        if (asset != null) Image(painterResource(asset), null, Modifier.size(48.dp))
        else AppSymbol(Symbol.Drop, Modifier.size(48.dp).padding(7.dp), color)
        Text(spec.name, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = BrewColors.Ink, maxLines = 1)
        Text(if (spec.isCustom) "自定义" else "约${spec.rate}g/s", fontSize = 10.sp, lineHeight = 15.sp, color = BrewColors.Muted)
    }
}

@Composable
private fun AddCustomCard(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(76.dp)
            .lens(RoundedCornerShape(18.dp),BrewColors.LimeSoft)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Box(
            Modifier
                .size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            PlusIcon(Modifier.size(18.dp), BrewColors.Forest)
        }
        Spacer(Modifier.height(6.dp))
        Text("新原料", style = MaterialTheme.typography.bodySmall, color = BrewColors.Forest)
        Spacer(Modifier.height(2.dp))
        Text("自选颜色", style = MaterialTheme.typography.labelSmall, color = BrewColors.Muted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BeanPickerSheet(
    state: AppState,
    selectedBeanId: String?,
    imageFile: (Bean) -> File?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    GlassSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Text("这杯用了什么豆？", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "标了豆，这杯才会记到它的名下，也会从豆仓扣掉克数。",
                style = MaterialTheme.typography.bodySmall,
                color = BrewColors.Muted
            )
            Spacer(Modifier.height(16.dp))
            Row {
                SmallChoice("不记豆子", selectedBeanId == null, { onSelect(null) })
            }
            Spacer(Modifier.height(12.dp))
            state.beans.sortedByDescending { it.lastUsedAt }.forEach { bean ->
                val selected = bean.id == selectedBeanId
                Surface(
                    onClick = { onSelect(bean.id) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    color = if (selected) BrewColors.Lime.copy(alpha = .15f) else Color.Transparent,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BeanArtwork(
                            bean = bean,
                            imageFile = imageFile(bean),
                            modifier = Modifier.size(60.dp),
                            radius = 15.dp,
                            showStatus = false, bare = true
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(bean.name, style = MaterialTheme.typography.titleMedium, color = BrewColors.Ink)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${bean.origin} · ${bean.roast.label} · 第${bean.ageDays()}天",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrewColors.Muted
                            )
                        }
                        Text(
                            formatGrams(bean.remainingGrams),
                            style = MaterialTheme.typography.labelLarge,
                            color = BrewColors.Forest
                        )
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            CheckIcon(Modifier.size(16.dp), BrewColors.Forest)
                        }
                    }
                }
            }
            if (state.beans.isEmpty()) {
                Text(
                    "豆仓还没有豆子，也可以先调一杯，保存为一杯不记豆的配方。",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrewColors.Muted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CustomIngredientSheet(
    existing: List<CustomIngredient>,
    onDelete: (String) -> Unit,
    onAdd: (String, String, IngredientKind) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf(Ingredients.palette.first()) }
    var kind by rememberSaveable { mutableStateOf(IngredientKind.LIQUID.name) }
    GlassSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 90.dp)
        ) {
            Text("自定义原料", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "给它一个名字和颜色。倒法、克数调整、保存方式，都和托盘里的材料一样。",
                style = MaterialTheme.typography.bodySmall,
                color = BrewColors.Muted
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(color.hexColor()),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(22.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.5f, size.height * 0.1f)
                            cubicTo(size.width * 0.9f, size.height * 0.45f, size.width * 0.86f, size.height * 0.86f, size.width * 0.5f, size.height * 0.92f)
                            cubicTo(size.width * 0.14f, size.height * 0.86f, size.width * 0.1f, size.height * 0.45f, size.width * 0.5f, size.height * 0.1f)
                        }
                        drawPath(path, Color.White.copy(alpha = 0.5f), style = Stroke(1.dp.toPx()))
                    }
                }
                Spacer(Modifier.width(12.dp))
                BrewTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "材料名",
                    placeholder = "如 海盐奶盖 / 自制桂花蜜",
                    modifier = Modifier.weight(1f),
                    maxLength = 14
                )
            }
            Spacer(Modifier.height(16.dp))
            Overline("选择成品色")
            Spacer(Modifier.height(9.dp))
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Ingredients.palette.forEach { hex ->
                    val selected = color == hex
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(hex.hexColor())
                            .border(
                                if (selected) 3.dp else 1.dp,
                                if (selected) BrewColors.Ink else BrewColors.LineSoft,
                                CircleShape
                            )
                            .clickable { color = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            CheckIcon(Modifier.size(15.dp), Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Overline("质地")
            Spacer(Modifier.height(8.dp))
            GlassSegments(IngredientKind.entries.map { it.name }, kind,
                { IngredientKind.valueOf(it).label }) { kind = it }
            if (existing.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Overline("已有的自定义材料")
                Spacer(Modifier.height(4.dp))
                existing.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(item.colorHex.hexColor())
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            item.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrewColors.InkSoft
                        )
                        CircleIconButton(
                            onClick = { onDelete(item.id) },
                            description = "删除 ${item.name}",
                            size = 32.dp,
                            background = BrewColors.PaperSoft
                        ) {
                            CloseIcon(Modifier.size(13.dp), BrewColors.Muted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                "加入托盘",
                onClick = {
                    if (name.isNotBlank()) onAdd(name.trim(), color, IngredientKind.valueOf(kind))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveCupSheet(
    draft: MakerDraft,
    state: AppState,
    editing: Recipe?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int, String, String, String, Int, Int?) -> Unit
) {
    val suggested = suggestedName(draft.layers)
    val source = draft.source
    var name by rememberSaveable { mutableStateOf(source?.name ?: suggested) }
    var beanId by rememberSaveable { mutableStateOf(draft.beanId) }
    var rating by rememberSaveable { mutableStateOf(source?.rating ?: 4) }
    var mouthfeel by rememberSaveable { mutableStateOf(source?.mouthfeel ?: "均衡") }
    var sweetness by rememberSaveable { mutableStateOf(source?.sweetness ?: "甜感适中") }
    var gramsText by rememberSaveable { mutableStateOf(draft.dose.toString()) }
    var priceText by rememberSaveable { mutableStateOf(source?.price?.takeIf { it > 0 }?.toString() ?: "") }
    var notes by rememberSaveable { mutableStateOf(source?.notes ?: "") }
    var showBeanList by remember { mutableStateOf(false) }
    val selectedBean = state.beanById(beanId)
    val consumes = draft.mode == BrewMode.BOTH || draft.mode == BrewMode.BREW
    val entered = gramsText.toIntOrNull() ?: 0
    val doseError = when {
        beanId == null -> null
        selectedBean == null -> "这支豆子已移除，请重新选豆或选择不记豆子。"
        entered !in 1..999 -> "每杯用豆量请填写 1 至 999 克。"
        consumes && entered > selectedBean.remainingGrams -> "豆子余量不足，请调整用量或换一支豆。"
        else -> null
    }
    GlassSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.93f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(onClick = onDismiss, description = "取消", size = 44.dp) {
                    CloseIcon(Modifier.size(17.dp), BrewColors.Ink)
                }
                Spacer(Modifier.weight(1f))
                val ready = !saving && name.isNotBlank() && doseError == null
                Box(Modifier.height(44.dp).lens(CircleShape, if (ready) BrewColors.Ink else BrewColors.LineSoft, true, control = true)
                    .clickable(enabled = ready) {
                        val grams = if (selectedBean == null) 0 else entered
                        val price = priceText.toIntOrNull()?.takeIf { it > 0 }
                        onSave(name, beanId, rating, notes, mouthfeel, sweetness, grams, price)
                    }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(when {
                        saving -> "正在保存…"
                        editing != null -> "保存修改"
                        draft.mode == BrewMode.MENU -> "存入菜单"
                        draft.mode == BrewMode.BOTH -> "记录并加入菜单"
                        else -> "确认记录"
                    }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (ready) BrewColors.PaperSoft else BrewColors.Muted)
                }
            }
            doseError?.let { Text(it, Modifier.padding(horizontal = 20.dp), color = BrewColors.RoseDeep, fontSize = 12.sp) }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${draft.layers.sumOf { it.grams }} g  ·  ${draft.layers.size} 层", color = BrewColors.InkSoft, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (editing != null) "编辑配方" else if (draft.mode == BrewMode.MENU) "菜单配方" else "记录这一杯",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BrewColors.Ink
                    )
                }
                Box(
                    modifier = Modifier.size(width = 76.dp, height = 76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CupDisplay(draft.layers, draft.stirred, Modifier.fillMaxSize().padding(8.dp), draft.capacity, draft.glass, draft.artwork)
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth()) {
            BrewTextField(
                value = name,
                onValueChange = { name = it },
                label = "配方名称",
                placeholder = "给这一杯起个名字",
                maxLength = 30
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                onClick = { showBeanList = !showBeanList },
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().background(BrewColors.Ink.copy(alpha = .055f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "用豆",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrewColors.Muted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            selectedBean?.name ?: "不记豆子",
                            style = MaterialTheme.typography.bodyLarge,
                            color = BrewColors.Ink
                        )
                    }
                    ChevronRightIcon(Modifier.size(15.dp), BrewColors.Muted)
                }
            }
            }
            if (showBeanList) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SmallChoice("不记豆子", beanId == null, { beanId = null })
                    state.beans.forEach { bean ->
                        SmallChoice(bean.name, beanId == bean.id, { beanId = bean.id })
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("给这杯打个分", style = MaterialTheme.typography.titleSmall, color = BrewColors.InkSoft)
                    Spacer(Modifier.height(2.dp))
                    Text(ratingText(rating), style = MaterialTheme.typography.bodySmall, color = BrewColors.Muted)
                }
                RatingBeans(
                    rating = rating,
                    filledColor = BrewColors.Ink,
                    onRating = { rating = it }
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("口感", style = MaterialTheme.typography.titleSmall, color = BrewColors.InkSoft)
            Spacer(Modifier.height(7.dp))
            GlassSegments(listOf("清爽", "均衡", "浓郁"), mouthfeel, { it }) { mouthfeel = it }
            Spacer(Modifier.height(12.dp))
            Text("甜度", style = MaterialTheme.typography.titleSmall, color = BrewColors.InkSoft)
            Spacer(Modifier.height(7.dp))
            GlassSegments(listOf("微甜", "甜感适中", "明显偏甜"), sweetness, { it }) { sweetness = it }
            if (selectedBean != null) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("用豆克数", style = MaterialTheme.typography.titleSmall, color = BrewColors.InkSoft)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (!consumes) "只保存配方参数，不扣库存" else
                                "剩余 ${formatGrams(selectedBean.remainingGrams)} · " +
                                    (if (selectedBean.status() == BeanStatus.FROZEN) "${selectedBean.bagSize}g / 袋 · " else "") +
                                    "扣库 ${formatGrams(selectedBean.stockCost(entered))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrewColors.Muted
                        )
                    }
                    BrewTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = "g",
                        modifier = Modifier.width(82.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            BrewTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(4) },
                label = "单杯价格 ¥（可留空）",
                placeholder = "如 36",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Spacer(Modifier.height(12.dp))
            BrewTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "品鉴笔记",
                placeholder = "这一杯的香气、口感和下次想改的地方。",
                singleLine = false,
                minHeight = 62.dp,
                maxLength = 300
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${draft.totalGrams}g · ${draft.layers.size} 层",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrewColors.Muted
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (editing != null) "保存后会更新原配方" else "配方存在本机",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrewColors.MutedLight
                )
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayerEditSheet(
    layer: RecipeLayer,
    maxGrams: Int,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onApply: (Int) -> Unit
) {
    var grams by remember(layer, maxGrams) {
        mutableFloatStateOf(layer.grams.toFloat().coerceIn(1f, maxGrams.coerceAtLeast(1).toFloat()))
    }
    GlassSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 72.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(layer.colorHex.hexColor())
                )
                Spacer(Modifier.width(8.dp))
                Text(layer.name, style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
                Spacer(Modifier.weight(1f))
                Text(
                    "${grams.roundToInt()} g",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMMono),
                    color = BrewColors.Ink
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "这层原料最多可用 ${maxGrams}g。",
                style = MaterialTheme.typography.bodySmall,
                color = BrewColors.Muted
            )
            Spacer(Modifier.height(8.dp))
            if (maxGrams > 1) {
                GlassSlider(
                    value = grams,
                    onValueChange = { grams = it },
                    valueRange = 1f..maxGrams.toFloat()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("1g", style = MaterialTheme.typography.labelSmall, color = BrewColors.Muted)
                    Spacer(Modifier.weight(1f))
                    Text("${maxGrams}g", style = MaterialTheme.typography.labelSmall, color = BrewColors.Muted)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onRemove,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.height(52.dp).lens(CircleShape, control = true)
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrashIcon(Modifier.size(15.dp), BrewColors.Brown)
                        Spacer(Modifier.width(6.dp))
                        Text("删除", color = BrewColors.Brown, style = MaterialTheme.typography.labelLarge)
                    }
                }
                PrimaryButton(
                    "完成",
                    { onApply(grams.roundToInt()) },
                    Modifier.weight(1f)
                )
            }
        }
    }
}

private fun suggestedName(layers: List<RecipeLayer>): String {
    if (layers.isEmpty()) return "今日特调"
    val ids = layers.map { it.ingredientId }.toSet()
    return when {
        ids.contains("matcha") && ids.contains("milk") -> "抹茶拿铁"
        ids.contains("oat") && ids.contains("espresso") -> "燕麦拿铁"
        ids.contains("osmanthus") && ids.contains("espresso") -> "桂花拿铁"
        ids.contains("coldbrew") && ids.contains("soda") -> "冷萃气泡"
        ids.contains("milk") && ids.contains("espresso") && !ids.contains("foam") -> "Dirty"
        ids.contains("espresso") && ids.contains("milk") && ids.contains("foam") -> "经典拿铁"
        ids.contains("sparkling") || ids.contains("soda") -> "气泡特调"
        else -> layers.lastOrNull()?.name?.let { "${it}特调" } ?: "今日特调"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CapacitySheet(draft: MakerDraft, editing: Boolean, dismiss: () -> Unit, apply: (Int, GlassStyle) -> Unit) {
    val capacity = draft.capacity
    val filled = draft.totalGrams
    var glass by rememberSaveable { mutableStateOf(draft.glass) }
    var input by rememberSaveable { mutableStateOf(capacity.toString()) }
    val grams = input.toIntOrNull() ?: 0
    val valid = grams in cupRange && grams >= filled
    GlassSheet(onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth()
            .imePadding().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("杯型与容量", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 23.sp, color = BrewColors.Ink)
                CircleIconButton(onClick = dismiss, description = "取消", size = 36.dp) { CloseIcon(Modifier.size(16.dp), BrewColors.Ink) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassStyle.entries.forEach { style ->
                    CupDisplay(draft.layers, draft.stirred,
                        Modifier.weight(1f).height(84.dp).clickable { glass = style }.graphicsLayer(),
                        if (valid) grams else capacity, style, preview = true)
                }
            }
            GlassSegments(GlassStyle.entries, glass, { it.title }) { glass = it }
            listOf(180,250,350,420,500,600).chunked(3).forEach { choices ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { value ->
                        Box(Modifier.weight(1f).height(43.dp).lens(CircleShape, if (value == grams) BrewColors.Ink else BrewColors.Card, true, control = true)
                            .clickable(enabled = value >= filled) { input = value.toString() }, contentAlignment = Alignment.Center) {
                            Text("$value g", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                color = when { value < filled -> BrewColors.Muted.copy(alpha = .42f); value == grams -> BrewColors.PaperSoft; else -> BrewColors.Ink })
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(54.dp).background(BrewColors.Ink.copy(alpha = .055f), RoundedCornerShape(17.dp)).padding(horizontal = 17.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("自定义", fontSize = 15.sp, color = BrewColors.Ink)
                BasicTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch in '0'..'9' }.take(5) },
                    modifier = Modifier.weight(1f).semantics { contentDescription = "自定义杯容量，单位克" },
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = BrewColors.Ink, fontSize = 19.sp,
                        textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(BrewColors.LimeDeep),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                    decorationBox = { field ->
                        Box(Modifier.height(48.dp), contentAlignment = Alignment.CenterEnd) {
                            if (input.isEmpty()) Text("30–2000", color = BrewColors.Muted)
                            field()
                        }
                    }
                )
                Text("g", color = BrewColors.Muted, fontSize = 16.sp)
            }
            Text(when {
                grams !in cupRange -> "请输入 30 至 2000 克之间的整数。"
                grams < filled -> "杯中已有 ${filled}g，请先减少原料。"
                else -> "杯中已有 ${filled}g，还可加 ${grams-filled}g。" + if (editing) "保存后仅更新此配方。" else "下次调配沿用此杯。"
            }, color = if (valid) BrewColors.InkSoft else BrewColors.LimeDeep, fontSize = 12.sp)
            PrimaryButton("确定", { if (valid) apply(grams, glass) }, Modifier.fillMaxWidth(), enabled = valid)
        }
    }
}

@Composable
private fun BenchAction(
    label: String, modifier: Modifier, primary: Boolean = false, leading: Symbol? = null, trailing: Symbol? = null,
    enabled: Boolean = true, onClick: () -> Unit
) {
    val color = when { !enabled -> BrewColors.LineSoft; primary -> BrewColors.Ink; else -> BrewColors.Card }
    val ink = when { !enabled -> BrewColors.Muted; primary -> BrewColors.PaperSoft; else -> BrewColors.Ink }
    Box(modifier.height(48.dp).lens(CircleShape, color, raised = true, control = true)
        .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (leading != null) AppSymbol(leading, Modifier.size(14.dp), ink)
            Text(label, color = ink, fontSize = if (trailing != null) 13.sp else 14.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
            if (trailing != null) AppSymbol(trailing, Modifier.size(10.dp), ink)
        }
    }
}
