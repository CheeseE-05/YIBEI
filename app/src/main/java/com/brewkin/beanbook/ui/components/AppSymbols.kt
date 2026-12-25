package com.brewkin.beanbook.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.brewkin.beanbook.ui.theme.BrewColors

// Original Android paths on a 24-unit grid, mapped to the actions in the Swift views.
// The shared dock artwork remains separate from these monochrome toolbar symbols.
internal enum class Symbol(outline: String = "", solid: String = "", val weight: Float = 1.85f) {
    Calendar("M5.5 3.5H18.5Q21.5 3.5 21.5 6.5V18.5Q21.5 21.5 18.5 21.5H5.5Q2.5 21.5 2.5 18.5V6.5Q2.5 3.5 5.5 3.5Z M3 8H21 M7 12H7.7 M11.6 12H12.3 M16.2 12H17 M7 16.5H7.7 M11.6 16.5H12.3 M16.2 16.5H17"),
    Leaf("M2.4 21.4C5.6 16 9.2 12 15.4 8.9 M5.3 17C1.8 9.6 7.8 5.8 13.3 5.2Q18.8 4.7 21.2 2.6C21.6 11.7 19.8 23.3 8.5 18.6"),
    LeafFill(solid="M1.6 21.2Q3 18.8 4.5 17C.7 9.2 7.3 5.1 13.4 4.6Q18.3 4.2 21.9 1.9C22.2 12 19.4 23.3 7.2 18.7Q11.4 12.8 16.6 8.4Q9.7 11.8 3.1 22Z"),
    Cycle("M4.2 10A8.2 8.2 0 0 1 19.7 9.2 M19.8 14A8.2 8.2 0 0 1 4.3 14.8", "M15.4 8.6L21.5 5.8L21.2 11.6Z M8.6 15.4L2.5 18.2L2.8 12.4Z"),
    ListBullets("M8 5.2H21 M8 12H21 M8 18.8H21 M3 5.2H3.6 M3 12H3.6 M3 18.8H3.6", weight = 2.05f),
    Gear("M10.5 2H13.5L14.2 4.6L15.9 5.3L18.2 4L20 5.8L18.7 8.1L19.4 9.8L22 10.5V13.5L19.4 14.2L18.7 15.9L20 18.2L18.2 20L15.9 18.7L14.2 19.4L13.5 22H10.5L9.8 19.4L8.1 18.7L5.8 20L4 18.2L5.3 15.9L4.6 14.2L2 13.5V10.5L4.6 9.8L5.3 8.1L4 5.8L5.8 4L8.1 5.3L9.8 4.6Z M8.4 12A3.6 3.6 0 1 1 15.6 12A3.6 3.6 0 1 1 8.4 12Z", weight = 1.65f),
    Plus("M12 3.5V20.5 M3.5 12H20.5", weight = 2.25f),
    Close("M5 5L19 19 M5 19L19 5", weight = 2.35f),
    Back("M16.3 2.8L7.1 12L16.3 21.2", weight = 2.7f),
    Next("M7.7 2.8L16.9 12L7.7 21.2", weight = 2.7f),
    Down("M3 7.5L12 16.5L21 7.5", weight = 2.6f),
    ArrowDown("M12 2V22 M4 14L12 22L20 14", weight = 2.25f),
    Open("M4 20L20 4 M5 4H20V19", weight = 2.35f),
    Undo("M9 3L2.8 9.2L9 15.4 M3.5 9.2H14C18.9 9.2 21 11.7 21 16V20", weight = 2.1f),
    Check("M3.2 12.9L9.4 19L20.9 4.7", weight = 2.65f),
    Chart(solid="M2 14Q2 13 3 13H6Q7 13 7 14V20Q7 21 6 21H3Q2 21 2 20Z M9.5 4Q9.5 3 10.5 3H13.5Q14.5 3 14.5 4V20Q14.5 21 13.5 21H10.5Q9.5 21 9.5 20Z M17 9Q17 8 18 8H21Q22 8 22 9V20Q22 21 21 21H18Q17 21 17 20Z"),
    Cards("M7.5 6.5V5.3Q7.5 3.5 9.3 3.5H20Q22 3.5 22 5.5V14Q22 16 20 16H19 M4 8.5H15Q17 8.5 17 10.5V18.5Q17 20.5 15 20.5H4Q2 20.5 2 18.5V10.5Q2 8.5 4 8.5Z"),
    Share("M8.2 8.6H6Q4 8.6 4 10.6V20Q4 22 6 22H18Q20 22 20 20V10.6Q20 8.6 18 8.6H15.8 M12 15V1.5 M7.8 5.8L12 1.5L16.2 5.8"),
    Save("M8.2 5H6Q4 5 4 7V19Q4 21 6 21H18Q20 21 20 19V7Q20 5 18 5H15.8 M12 1.7V15.6 M7.8 11.4L12 15.6L16.2 11.4"),
    Camera("M5 6.5H7L8.7 4H15.3L17 6.5H19Q22 6.5 22 9.5V17Q22 20 19 20H5Q2 20 2 17V9.5Q2 6.5 5 6.5Z M8 13A4 4 0 1 1 16 13A4 4 0 1 1 8 13Z M18.5 9.5H18.6"),
    Photo("M5 4H19Q22 4 22 7V17Q22 20 19 20H5Q2 20 2 17V7Q2 4 5 4Z M2.6 17L8.2 11.6L12.2 15.3L17 10.3L22 15 M6.6 8.6H7.5"),
    Wand(solid="M14 4C15.2 10.9 15.9 12 22.9 13C16 14.2 15.1 15.2 14 22.4C12.9 15.2 12 14.2 5.1 13C12.1 12 12.9 10.9 14 4Z M5.5 1Q6.2 5.3 10 6Q6.2 6.7 5.5 11Q4.8 6.7 1 6Q4.8 5.3 5.5 1Z M4.1 15Q4.7 17.9 7.5 18.4Q4.6 19 4.1 22Q3.6 19 .7 18.4Q3.5 17.9 4.1 15Z"),
    Brush("M7.7 14.2L16.9 3.7Q20.1 .4 21.6 2.7Q22.8 4.2 20.2 6.8L10.1 16.8 M11 10.6L13.7 13.3 M10 16.6C10.8 21.6 5.5 22.5 1.8 21.4C5 20.1 2.7 14.5 7.7 14.2Z"),
    Sliders("M2 5H5 M10 5H22 M5 5A2.5 2.5 0 1 0 10 5A2.5 2.5 0 1 0 5 5Z M2 12H14 M19 12H22 M14 12A2.5 2.5 0 1 0 19 12A2.5 2.5 0 1 0 14 12Z M2 19H7 M12 19H22 M7 19A2.5 2.5 0 1 0 12 19A2.5 2.5 0 1 0 7 19Z", weight = 1.7f),
    Cup("M2.6 5.5H17V12C17 21 2.6 21 2.6 12Z M17 7H19Q22 7 22 10Q22 13.5 17 13.5 M2 21H18.2"),
    Drop(solid="M12 1C10 5 4.2 10.7 4.2 15A7.8 7.8 0 1 0 19.8 15C19.8 10.7 14 5 12 1Z"),
    Appearance("M2 12A10 10 0 1 0 22 12A10 10 0 1 0 2 12Z", "M12 2A10 10 0 0 0 12 22Z"),
    Drive("M2 13L5 5Q5.5 4 7 4H17Q18.5 4 19 5L22 13V18Q22 20 20 20H4Q2 20 2 18Z M2.5 13H21.5 M16.5 16.5H17.5"),
    Info("M2 12A10 10 0 1 0 22 12A10 10 0 1 0 2 12Z M12 7V7.4 M10.8 11H12V17H13.2 M10.8 17H12"),
    TextBubble("M6 3.5H18Q22 3.5 22 7.5V14Q22 18 18 18H11L6.3 21.4V18Q2 18 2 14V7.5Q2 3.5 6 3.5Z M7 8.8H17 M7 12.8H13"),
    Viewfinder("M2 9V6Q2 2 6 2H9 M15 2H18Q22 2 22 6V9 M22 15V18Q22 22 18 22H15 M9 22H6Q2 22 2 18V15 M11.7 12H12.3"),
    Profile("M2 12A10 10 0 1 0 22 12A10 10 0 1 0 2 12Z M5.7 19.2C6.1 13.8 17.9 13.8 18.3 19.2 M9 9A3 3 0 1 0 15 9A3 3 0 1 0 9 9Z"),
    Shield("M12 2L21 5.7V11Q21 18 12 22Q3 18 3 11V5.7Z M10 11V9A2 2 0 1 1 14 9V11", "M8.8 10.8H15.2V15.7H8.8Z"),
    Play("M5 4.5H19Q22 4.5 22 7.5V16.5Q22 19.5 19 19.5H5Q2 19.5 2 16.5V7.5Q2 4.5 5 4.5Z", "M10 8L16 12L10 16Z"),
    Help("M2 12A10 10 0 1 0 22 12A10 10 0 1 0 2 12Z M8.9 9C9 5.4 15.3 5.4 15.3 9C15.3 11.8 12 11.7 12 14 M12 17.2V17.4");

    val line = outline.takeIf(String::isNotEmpty)?.let { PathParser().parsePathString(it).toPath() }
    val fill = solid.takeIf(String::isNotEmpty)?.let { PathParser().parsePathString(it).toPath() }
}

@Composable
internal fun AppSymbol(symbol: Symbol, modifier: Modifier, color: Color = BrewColors.Ink, label: String? = null) {
    Canvas(if (label == null) modifier else modifier.semantics { contentDescription = label }) {
        val scale = size.minDimension / 24f
        withTransform({
            translate((size.width - size.minDimension) / 2, (size.height - size.minDimension) / 2)
            scale(scale, scale, Offset.Zero)
        }) {
            symbol.fill?.let { drawPath(it, color) }
            symbol.line?.let { drawPath(it, color, style = Stroke(symbol.weight, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}
