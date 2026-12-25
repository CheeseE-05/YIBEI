package com.brewkin.beanbook.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import com.brewkin.beanbook.R
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.BeanStatus
import com.brewkin.beanbook.data.status
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.DMMono
import com.brewkin.beanbook.ui.theme.hexColor
import java.io.File

@Composable
fun Overline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = BrewColors.Muted
) {
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
}

@Composable
fun CircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String,
    background: Color = BrewColors.Card,
    tint: Color = BrewColors.Ink,
    size: Dp = 44.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .lens(CircleShape, if (background == Color.Transparent) BrewColors.Card else background, raised = true, edge = border, control = true)
            .softClickable(onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp).lens(CircleShape, if (enabled) BrewColors.Ink else BrewColors.LineSoft, true, control = true),
        shape = GlassCapsule,
        color = Color.Transparent,
        contentColor = if (enabled) BrewColors.PaperSoft else BrewColors.Muted,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp).lens(CircleShape, raised = true, control = true),
        shape = GlassCapsule,
        color = Color.Transparent,
        contentColor = BrewColors.Ink
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text,
                modifier = Modifier.padding(horizontal = 8.dp),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun TagPill(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = BrewColors.PaperSoft,
    foreground: Color = BrewColors.InkSoft,
    dotColor: Color? = null
) {
    Row(
        modifier = modifier
            .background(background, CircleShape)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = foreground, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmallChoice(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.lens(CircleShape, if (selected) BrewColors.LimeSoft else BrewColors.Card, true, control = true),
        shape = GlassCapsule,
        color = Color.Transparent
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) BrewColors.Forest else BrewColors.InkSoft
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChoiceFlow(
    options: List<String>,
    selected: String?,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            SmallChoice(option, option == selected, { onSelect(option) })
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.weight(1f)) {
            if (overline != null) Overline(overline, Modifier.padding(bottom = 3.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
        }
        if (action != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(action, style = MaterialTheme.typography.labelLarge, color = BrewColors.Muted)
                Spacer(Modifier.width(2.dp))
                ChevronRightIcon(Modifier.size(14.dp), BrewColors.Muted)
            }
        }
    }
}

@Composable
fun BrewTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minHeight: Dp = 30.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    maxLength: Int = 120,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BrewColors.Ink.copy(alpha = .055f), RoundedCornerShape(18.dp))
            .padding(horizontal = 15.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            style = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.sp
            ),
            color = BrewColors.Muted
        )
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= maxLength) onValueChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight.coerceAtLeast(22.dp)),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = BrewColors.Ink),
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            cursorBrush = SolidColor(BrewColors.LimeDeep),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = BrewColors.MutedLight
                        )
                    }
                    inner()
                }
            }
        )
    }
}

fun Modifier.lens(shape: Shape, color: Color = BrewColors.Card, raised: Boolean = false,
                  edge: BorderStroke? = null, control: Boolean = false): Modifier =
    glassPlate(shape, color, raised = raised, control = control)
        .then(if (edge != null) Modifier.border(edge, shape) else Modifier)

fun Modifier.frostPanel(radius: Dp = 23.dp, color: Color = BrewColors.Card,
                        edge: BorderStroke? = null): Modifier =
    lens(GlassShape(radius), color, raised = true, edge = edge)

// Form sections contain input connections and chip grids. Let lazy prefetch
// prepare the next section in idle frame time and retain the previous section
// for short reverse drags without composing the entire form up front.
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun rememberFormScroll(): LazyListState {
    val window = remember { LazyLayoutCacheWindow(ahead = 180.dp, behind = 120.dp) }
    return rememberLazyListState(cacheWindow = window)
}

// Keep the viewport behind floating controls. The clearance travels with the
// last list item instead of clipping the entire list above the buttons.
@Composable
fun Modifier.readingWindow(hasActions: Boolean): Modifier {
    val viewport = statusBarsPadding().padding(top = 62.dp)
    if (!hasActions) return viewport.navigationBarsPadding()
    val scene = LocalActionScene.current ?: return viewport
    return viewport.hazeSource(scene, zIndex = 1f)
}

@Composable
internal fun actionClearance(height: Dp = 70.dp): Dp =
    height + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    color: Color = BrewColors.CardPure,
    radius: Dp = 23.dp,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.frostPanel(radius, color, border)) {
        CompositionLocalProvider(LocalInsideSurface provides true) { content() }
    }
}

@Composable
fun StatusTag(status: BeanStatus, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(status.bgHex.hexColor(), CircleShape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(status.inkHex.hexColor().copy(alpha = 0.75f))
        )
        Spacer(Modifier.width(5.dp))
        Text(
            status.label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
            color = status.inkHex.hexColor()
        )
    }
}

@Composable
fun BeanArtwork(
    bean: Bean,
    imageFile: File?,
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    showStatus: Boolean = true,
    bare: Boolean = false
) {
    val status = bean.status()
    Box(
        modifier = modifier
            .then(if (bare) Modifier.clip(GlassShape(radius)) else Modifier.glassPlate(GlassShape(radius),status.bgHex.hexColor())),
        contentAlignment = Alignment.Center
    ) {
        if (imageFile != null) {
            androidx.compose.foundation.Image(
                painter = coil.compose.rememberAsyncImagePainter(imageFile),
                contentDescription = "${bean.name} 豆子照片",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        } else {
            BeanPlaceholder(bean, Modifier.fillMaxSize().padding(if (bare) 0.dp else 12.dp))
        }
        if (showStatus) {
            StatusTag(status, Modifier.align(Alignment.TopStart).padding(10.dp))
        }
    }
}

@Composable
fun BeanPlaceholder(bean: Bean, modifier: Modifier = Modifier) {
    val image = when (bean.roast) {
        com.brewkin.beanbook.data.Roast.LIGHT -> R.drawable.beans_0
        com.brewkin.beanbook.data.Roast.MEDIUM_LIGHT -> R.drawable.beans_1
        com.brewkin.beanbook.data.Roast.MEDIUM -> R.drawable.beans_2
        com.brewkin.beanbook.data.Roast.MEDIUM_DARK -> R.drawable.beans_3
        com.brewkin.beanbook.data.Roast.DARK -> R.drawable.beans_4
    }
    androidx.compose.foundation.Image(painterResource(image), null, modifier)
}

@Composable
fun RatingBeans(
    rating: Int,
    modifier: Modifier = Modifier,
    filledColor: Color = BrewColors.Ink,
    onRating: ((Int) -> Unit)? = null
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..5) {
            Box(
                modifier = if (onRating != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onRating(i) }
                } else Modifier
            ) {
                if (onRating != null) AppSymbol(if (i <= rating) Symbol.LeafFill else Symbol.Leaf,
                    Modifier.size(20.dp), filledColor, "$i 分")
                else BeanRatingGlyph(
                    modifier = Modifier.size(17.dp),
                    color = filledColor,
                    filled = i <= rating
                )
            }
        }
    }
}

@Composable
fun DotSeparator(color: Color = BrewColors.MutedLight) {
    Box(
        Modifier
            .size(3.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun MetaRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) { content() }
}

// The glass plate already supplies contact light. A second platform ripple
// would keep issuing RenderThread frames during the destination transition.
fun Modifier.softClickable(onClick: () -> Unit): Modifier = clickable(
    interactionSource = null,
    indication = null,
    onClick = onClick
)

@Composable
fun EmptyHint(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(BrewColors.PaperSoft),
            contentAlignment = Alignment.Center
        ) {
            BeanIcon(Modifier.size(32.dp), BrewColors.Muted)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = BrewColors.Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = BrewColors.Muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

val Bean.paperTone: Color get() = when (roast) {
    com.brewkin.beanbook.data.Roast.LIGHT -> BrewColors.Sky
    com.brewkin.beanbook.data.Roast.MEDIUM_LIGHT -> BrewColors.LimeSoft
    com.brewkin.beanbook.data.Roast.MEDIUM -> BrewColors.Butter
    com.brewkin.beanbook.data.Roast.MEDIUM_DARK -> BrewColors.Rose
    com.brewkin.beanbook.data.Roast.DARK -> BrewColors.Peach
}
