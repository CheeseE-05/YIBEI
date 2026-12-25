package com.brewkin.beanbook.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import com.brewkin.beanbook.ui.components.lens
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.brewkin.beanbook.ui.components.*
import com.brewkin.beanbook.ui.theme.BrewColors
import kotlinx.coroutines.delay

@Composable
internal fun LatteStudio(initial: String?, original: String?, canRestore: Boolean, close: () -> Unit, apply: (String?) -> Unit) {
    val surface = remember { FoamSurface(initial) }
    var image by remember { mutableStateOf(surface.bitmap().asImageBitmap()) }
    var tool by remember { mutableIntStateOf(0) }
    var flow by remember { mutableFloatStateOf(1f) }
    var point by remember { mutableStateOf<Offset?>(null) }
    var playing by remember { mutableStateOf(false) }
    var heldHigh by remember { mutableStateOf(false) }
    var cutting by remember { mutableStateOf(false) }
    fun paint(p: Offset) {
        if (point == null) surface.snapshot()
        surface.pour(point ?: p, p, if (heldHigh) 1 else tool, flow)
        point = p
        image = surface.bitmap().asImageBitmap()
    }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        surface.reset()
        var previous = Offset(160f, 103f)
        try {
            for (i in 1..196) {
                cutting = i > 140
                val f = i / 140f
                val x = 160 + (79 - 73*f) * kotlin.math.sin(f * Math.PI.toFloat() * 12)
                val next = if (cutting) Offset(160f, 264f - (i-140)*4f) else Offset(x, 103 + f*161)
                surface.pour(previous, next, if (cutting) 1 else 0, 1f)
                previous = next
                if (i % 2 == 0) {
                    point = next
                    image = surface.bitmap().asImageBitmap()
                    delay(55)
                }
            }
        } finally { point = null; playing = false; cutting = false }
    }
    LaunchedEffect(point, tool, playing, heldHigh) {
        while (!playing && !heldHigh && point != null && tool == 0) {
            delay(55)
            point?.let { paint(it) }
        }
    }
    Dialog(close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp)) {
            GlassPanel(32f) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(21.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        JournalHeader("手动拉花", close)
                        Spacer(Modifier.weight(1f))
                        PrimaryButton("完成", { apply(surface.encode()) }, Modifier.size(88.dp, 44.dp), enabled = !playing)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (!playing) "贴近铺白，抬高切纹" else if (cutting) "抬高收尾，穿过叶心" else "左右摆动，逐渐收窄",
                            Modifier.weight(1f), color = BrewColors.InkSoft, fontSize = 14.sp)
                        Text(if (playing) "停止示范" else "叶形示范", Modifier.clickable { playing = !playing }.padding(8.dp),
                            color = BrewColors.LimeDeep, fontSize = 14.sp)
                    }
                    Image(image, "拉花杯面", Modifier.padding(horizontal = 9.dp).widthIn(max = 390.dp).fillMaxWidth().aspectRatio(1f)
                        .shadow(14.dp, CircleShape).background(Color(0xfffff9ef)).padding(12.dp).clip(CircleShape)
                        .drawWithContent {
                            drawContent()
                            point?.let { drawCircle(Color.White, 9.dp.toPx(), it * (size.width / 320f), style = Stroke(1.5.dp.toPx())) }
                        }.pointerInput(tool, flow, playing) {
                            if (playing) return@pointerInput
                            awaitEachGesture {
                                val first = awaitFirstDown()
                                var change = first
                                try {
                                    while (change.pressed) {
                                        val pos = change.position * (320f / size.width) - Offset(0f, 12f)
                                        if ((pos - Offset(160f, 160f)).getDistance() > 160f) break
                                        change.consume()
                                        paint(pos)
                                        change = awaitPointerEvent().changes.singleOrNull { it.id == first.id } ?: break
                                    }
                                } finally { point = null }
                            }
                        })
                    Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        GlassSegments(listOf(0,1,2), tool, { listOf("低位铺奶","高位切纹","拉花针")[it] }) { tool = it }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("流量", color = BrewColors.Ink)
                            GlassSlider(flow, { flow = it }, Modifier.weight(1f).padding(horizontal = 10.dp),
                                enabled = tool != 2, valueRange = .55f..1.65f)
                            Text("${(flow*100).toInt()}%", color = BrewColors.Ink)
                        }
                        Box(Modifier.fillMaxWidth().height(46.dp).lens(CircleShape, if (heldHigh) BrewColors.Lime else BrewColors.Card, control = true)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    down.consume()
                                    heldHigh = true
                                    try {
                                        while (true) {
                                            val next = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                            if (!next.pressed) break
                                            next.consume()
                                        }
                                    } finally { heldHigh = false }
                                }
                            }, contentAlignment = Alignment.Center) {
                            Text("按住抬高 · 另一只手继续倒奶", color = BrewColors.Ink, fontSize = 14.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            GlassTextButton(enabled = !playing, onClick = { surface.undo(); image = surface.bitmap().asImageBitmap() }) { Text("撤销",color=BrewColors.Ink) }
                            GlassTextButton(enabled = !playing, onClick = { surface.reset(); image = surface.bitmap().asImageBitmap() }) { Text("重新拉花",color=BrewColors.Ink) }
                            GlassTextButton(enabled = !playing, onClick = { apply(original) }) { Text(if (canRestore) "用默认拉花" else "自动拉花",color=BrewColors.Forest) }
                        }
                    }
                }
            }
        }
    }
}
