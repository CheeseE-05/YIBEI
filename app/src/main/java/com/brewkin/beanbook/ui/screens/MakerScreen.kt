package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.GlassSegments
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.brewkin.beanbook.ui.components.QuickAction
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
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
    shortcut: QuickAction?, onShortcutHandled: () -> Unit,
    state: AppState,
    draft: MakerDraft,
    editingRecipe: Recipe?,
    imageFile: (Bean) -> File?,
    onCancelEdit: () -> Unit,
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
    var showCapacity by rememberSaveable { mutableStateOf(false) }
    var showBeanPicker by rememberSaveable { mutableStateOf(false) }
    var showSaveSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomSheet by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(shortcut) {
        when (shortcut) {
            QuickAction.CAPACITY -> showCapacity = true
            QuickAction.BEANS -> showBeanPicker = true
            QuickAction.INGREDIENT -> showCustomSheet = true
            else -> return@LaunchedEffect
        }
        onShortcutHandled()
    }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var editingLayer by rememberSaveable { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }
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
                .padding(bottom = 76.dp)
        ) {
            val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 365
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "调一杯",
                        maxLines = 1,
                        style = MaterialTheme.typography.displayMedium,
                        fontSize = if (narrow) 23.sp else MaterialTheme.typography.displayMedium.fontSize,
                        color = BrewColors.Ink
                    )
                }
                Box(Modifier.height(40.dp).frostPanel(20.dp).clickable { showCapacity = true }.padding(horizontal = if (narrow) 7.dp else 12.dp),
                    contentAlignment = Alignment.Center) {
                    Text("${draft.glass.title} ${draft.capacity}g  ⌄", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = BrewColors.Ink, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = { if (draft.layers.isNotEmpty()) showSaveSheet = true },
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.height(40.dp).lens(CircleShape, if (draft.layers.isEmpty()) BrewColors.LineSoft else BrewColors.Ink, true)
                ) {
                    Row(
                        Modifier.padding(horizontal = if (narrow) 9.dp else 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CheckIcon(
                            Modifier.size(14.dp),
                            if (draft.layers.isEmpty()) BrewColors.Muted else BrewColors.PaperSoft
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (editingRecipe != null) "保存修改" else "保存",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (draft.layers.isEmpty()) BrewColors.Muted else BrewColors.PaperSoft
                        )
                    }
                }
            }

            if (editingRecipe != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, top = 8.dp)
                        .height(46.dp).frostPanel(21.dp, BrewColors.LimeSoft),
                    shape = RoundedCornerShape(21.dp), color = Color.Transparent
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(29.dp).background(BrewColors.Lime, CircleShape), contentAlignment = Alignment.Center) {
                            EditIcon(Modifier.size(14.dp), BrewColors.InkSolid)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("正在修改配方 · ${editingRecipe.name}", fontSize = 12.sp, lineHeight = 16.sp,
                                color = BrewColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("保存后更新原配方，不会新增一杯", fontSize = 10.sp, lineHeight = 13.sp,
                                color = BrewColors.Forest, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "取消编辑",
                            modifier = Modifier
                                .lens(CircleShape, BrewColors.Card, true)
                                .clickable(onClick = onCancelEdit)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = BrewColors.Ink
                        )
                    }
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val compact = maxHeight < 510.dp
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)) {
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                        val short = maxHeight < 227.dp
                        val massWidth = minOf(86.dp,maxWidth*.216f)
                        val margin = if (draft.glass == GlassStyle.LATTE) 192.dp else 168.dp
                        CupDisplay(draft.layers, draft.stirred, Modifier.offset(x=14.dp).size((maxWidth-margin).coerceAtLeast(0.dp),minOf(maxHeight,330.dp)),draft.capacity,draft.glass)
                        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.width(massWidth),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                Text("净重 / g",fontSize=12.sp,color=BrewColors.InkSoft)
                                Text("${draft.totalGrams}",fontSize=if(draft.totalGrams>=1000) 26.sp else 39.sp,lineHeight=45.sp,
                                    fontWeight=FontWeight.SemiBold,maxLines=1,color=BrewColors.Ink)
                                Box(Modifier.fillMaxWidth().height(5.dp).background(BrewColors.LineSoft,CircleShape)) {
                                    Box(Modifier.fillMaxWidth((draft.totalGrams.toFloat()/draft.capacity.coerceAtLeast(1)).coerceIn(0f,1f)).fillMaxHeight().background(BrewColors.LimeDeep,CircleShape))
                                }
                                Text(if(draft.remaining==0) "已满" else "可加 ${draft.remaining}g",fontSize=11.sp,maxLines=1,color=BrewColors.InkSoft)
                            }
                            Spacer(Modifier.weight(1f))
                            Column(Modifier.lens(CircleShape,raised=true).padding(5.dp),verticalArrangement=Arrangement.spacedBy(if(short) 0.dp else 10.dp)) {
                                listOf("撤销",if(draft.stirred) "分层" else "搅拌","清空").forEachIndexed { i,title ->
                                    Column(Modifier.size(44.dp,if(short) 42.dp else 51.dp).clip(CircleShape)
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
                    Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Text("${draft.layers.size} 层",fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=BrewColors.Ink)
                        if(draft.layers.isEmpty()) Text("按住原料倒入，轻点分层可调克重",fontSize=12.sp,color=BrewColors.InkSoft)
                        else LazyRow(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            items(draft.layers.indices.reversed().toList()) { index ->
                                val layer = draft.layers[index]
                                Row(Modifier.height(38.dp).lens(CircleShape,raised=true).clickable { editingLayer=index }.padding(horizontal=12.dp),
                                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(10.dp).background(layer.colorHex.hexColor(),CircleShape))
                                    Text(layer.name,fontSize=13.sp,color=BrewColors.Ink)
                                    Text("${layer.grams}g",fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=BrewColors.Ink)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(48.dp).frostPanel(26.dp)
                        .clickable { showBeanPicker = true }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (selectedBean == null) Image(painterResource(R.drawable.beans_2), null, Modifier.size(34.dp, 40.dp))
                        else BeanArtwork(selectedBean, imageFile(selectedBean), Modifier.size(34.dp,40.dp), radius = 5.dp, showStatus = false, bare = true)
                        Text(selectedBean?.name ?: "选择咖啡豆", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = BrewColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (selectedBean != null) Text("余 ${com.brewkin.beanbook.ui.theme.formatGrams(selectedBean.remainingGrams)}", color = BrewColors.Muted, fontSize = 12.sp)
                        ChevronRightIcon(Modifier.size(12.dp), BrewColors.Ink)
                    }
                    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp).height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("原料", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = BrewColors.Ink)
                        Text("   按住倒入，松手即停", fontSize = 11.sp, color = BrewColors.Muted, modifier = Modifier.weight(1f))
                        Text("＋ 自定义", Modifier.lens(CircleShape, BrewColors.LimeSoft, true).clickable { showCustomSheet = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp, color = BrewColors.Forest)
                    }
                    LazyRow(Modifier.padding(bottom = 7.dp), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allIngredients) { ingredient -> IngredientCard(ingredient,onPour) }
                        item { AddCustomCard { showCustomSheet = true } }
                    }
                }
            }
        }
    }

    if (showCapacity) {
        CapacitySheet(draft, editingRecipe != null, { showCapacity = false }) { grams, glass ->
            onCup(grams, glass)
            showCapacity = false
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
                saving = true
                onSave(name, beanId, rating, notes, mouthfeel, sweetness, grams, price) { id ->
                    saving = false
                    showSaveSheet = false
                    onOpenRecipe(id)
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
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = BrewColors.Card.copy(alpha = 1f),
            title = { Text("倒掉这一杯？", color = BrewColors.Ink) },
            text = { Text("杯里的层次会清空，豆子和材料不会受影响。", color = BrewColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    onClear()
                }) { Text("倒掉", color = BrewColors.Brown) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("再留一下", color = BrewColors.Muted) }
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
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(120), label = "pressScale")
    val color = spec.colorHex.hexColor()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(80.dp, 94.dp)
            .scale(scale)
            .frostPanel(20.dp, if (pressed) BrewColors.LimeSoft else BrewColors.Card)
            .pointerInput(spec.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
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
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            cancelled = true
                            pourJob.cancel()
                            break
                        }
                        if (!change.pressed) {
                            if (!started && !cancelled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPour(spec, (spec.rate / 2).coerceAtLeast(8))
                            }
                            pourJob.cancel()
                            break
                        }
                    }
                    pressed = false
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
        else Box(Modifier.size(48.dp).padding(7.dp).background(color, RoundedCornerShape(10.dp)))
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
            .clip(RoundedCornerShape(18.dp))
            .lens(RoundedCornerShape(18.dp),BrewColors.LimeSoft)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .lens(CircleShape, BrewColors.Card, true),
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BrewColors.Paper.copy(alpha = 1f),
        dragHandle = { SheetHandle() }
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
                    color = if (selected) BrewColors.LimeSoft else BrewColors.PaperSoft,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BeanArtwork(
                            bean = bean,
                            imageFile = imageFile(bean),
                            modifier = Modifier.size(60.dp),
                            radius = 15.dp,
                            showStatus = false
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BrewColors.Paper.copy(alpha = 1f),
        dragHandle = { SheetHandle() }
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
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                IngredientKind.entries.forEach { entry ->
                    SmallChoice(entry.label, kind == entry.name, { kind = entry.name })
                }
            }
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
    var name by remember(editing?.id, suggested) { mutableStateOf(editing?.name ?: suggested) }
    var beanId by remember(editing?.id, draft.beanId) { mutableStateOf(editing?.beanId ?: draft.beanId) }
    var rating by remember(editing?.id) { mutableStateOf(editing?.rating ?: 4) }
    var mouthfeel by remember(editing?.id) { mutableStateOf(editing?.mouthfeel ?: "均衡") }
    var sweetness by remember(editing?.id) { mutableStateOf(editing?.sweetness ?: "甜感适中") }
    var gramsText by remember(editing?.id) { mutableStateOf(editing?.beanGrams?.toString() ?: "15") }
    var priceText by remember(editing?.id) {
        mutableStateOf(editing?.price?.takeIf { it > 0 }?.toString() ?: "")
    }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var showBeanList by remember { mutableStateOf(false) }
    var gramsInitialized by remember(editing?.id) { mutableStateOf(false) }
    var lastBeanId by remember(editing?.id) { mutableStateOf<String?>(null) }
    val selectedBean = state.beanById(beanId)
    LaunchedEffect(beanId) {
        // 编辑态保留原配方的用豆克数；只有用户换了豆子才重新按余量预填，避免打开就被覆盖。
        val keepEditedGrams = editing != null && !gramsInitialized
        if (keepEditedGrams) {
            gramsInitialized = true
            lastBeanId = beanId
        } else if (beanId != lastBeanId) {
            gramsInitialized = true
            lastBeanId = beanId
            gramsText = if (selectedBean == null) "0"
            else selectedBean.remainingGrams.toInt().coerceAtMost(15).toString()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BrewColors.Paper.copy(alpha = 1f),
        dragHandle = { SheetHandle() }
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
                val ready = !saving && name.isNotBlank()
                Box(Modifier.height(44.dp).lens(CircleShape, if (ready) BrewColors.Ink else BrewColors.LineSoft, true)
                    .clickable(enabled = ready) {
                        val entered = gramsText.toIntOrNull() ?: 0
                        val max = selectedBean?.remainingGrams?.toInt() ?: Int.MAX_VALUE
                        val grams = if (selectedBean == null) 0 else entered.coerceIn(0, max)
                        val price = priceText.toIntOrNull()?.takeIf { it > 0 }
                        onSave(name, beanId, rating, notes, mouthfeel, sweetness, grams, price)
                    }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(when {
                        saving -> "正在保存…"
                        editing != null -> "保存修改"
                        else -> "存入日记"
                    }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (ready) BrewColors.PaperSoft else BrewColors.Muted)
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            ) {
            Row(Modifier.fillMaxWidth().frostPanel(23.dp, BrewColors.Peach).padding(horizontal = 17.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${draft.layers.sumOf { it.grams }} g  ·  ${draft.layers.size} 层", color = BrewColors.InkSoft, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (editing != null) "编辑配方" else "新配方",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BrewColors.Ink
                    )
                }
                Box(
                    modifier = Modifier.size(width = 76.dp, height = 76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CupDisplay(draft.layers, draft.stirred, Modifier.fillMaxSize().padding(8.dp), draft.capacity, draft.glass)
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().frostPanel(25.dp).padding(12.dp)) {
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
                modifier = Modifier.fillMaxWidth().lens(RoundedCornerShape(18.dp), BrewColors.PaperSoft.copy(alpha = .55f))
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
                            if (editing != null) {
                                "剩余 ${formatGrams(selectedBean.remainingGrams)}，修改配方不会重复扣豆"
                            } else {
                                "剩余 ${formatGrams(selectedBean.remainingGrams)}，会从豆仓扣除"
                            },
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BrewColors.Paper.copy(alpha = 1f),
        dragHandle = { SheetHandle() }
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
                Slider(
                    value = grams,
                    onValueChange = { grams = it },
                    valueRange = 1f..maxGrams.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = BrewColors.Ink,
                        activeTrackColor = BrewColors.Lime,
                        inactiveTrackColor = BrewColors.LineSoft
                    )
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
                    color = BrewColors.PaperSoft,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BrewColors.LineSoft)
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

@Composable
private fun SheetHandle() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 10.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(BrewColors.Line)
    )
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
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = BrewColors.Paper.copy(alpha = 1f), dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        val backdrop = painterResource(if (BrewColors.isDark) R.drawable.mist_night else R.drawable.mist_day)
        Column(Modifier.fillMaxWidth()
            .drawBehind { with(backdrop) { draw(size) } }
            .imePadding().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(34.dp, 4.dp).background(BrewColors.Muted.copy(alpha = .45f), CircleShape))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("杯型与容量", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 23.sp, color = BrewColors.Ink)
                CircleIconButton(onClick = dismiss, description = "取消", size = 36.dp) { CloseIcon(Modifier.size(16.dp), BrewColors.Ink) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassStyle.entries.forEach { style ->
                    val active = glass == style
                    val shape = RoundedCornerShape(19.dp)
                    Box(Modifier.weight(1f).lens(shape, if (active) BrewColors.LimeSoft else BrewColors.Card, true)
                        .semantics { selected = active }
                        .clickable { glass = style }) {
                        Column(Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            CupDisplay(draft.layers, draft.stirred, Modifier.fillMaxWidth().height(80.dp),
                                if (valid) grams else capacity, style)
                            Text(style.title, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, color = BrewColors.Ink)
                        }
                        if (active) com.brewkin.beanbook.ui.components.CheckCircleIcon(
                            Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp), BrewColors.LimeDeep, BrewColors.PaperSoft)
                    }
                }
            }
            listOf(180,250,350,420,500,600).chunked(3).forEach { choices ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { value ->
                        Box(Modifier.weight(1f).height(43.dp).lens(CircleShape, if (value == grams) BrewColors.Ink else BrewColors.Card, true)
                            .clickable(enabled = value >= filled) { input = value.toString() }, contentAlignment = Alignment.Center) {
                            Text("$value g", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                color = when { value < filled -> BrewColors.Muted.copy(alpha = .42f); value == grams -> BrewColors.PaperSoft; else -> BrewColors.Ink })
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(54.dp).frostPanel(17.dp).padding(horizontal = 17.dp),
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
