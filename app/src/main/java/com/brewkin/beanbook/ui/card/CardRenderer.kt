package com.brewkin.beanbook.ui.card

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.brewkin.beanbook.R
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.content.res.Resources
import com.brewkin.beanbook.ui.components.drawGlass
import android.graphics.RectF
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.GlassStyle
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.data.RecipeCardConfig
import kotlin.math.min

/**
 * 手绘特调咖啡「随杯卡」渲染器 v3（Android Canvas 本地渲染）。
 *
 * - 奶油纹理纸底 + 极细纸纹颗粒；只放这一杯单品内容；
 * - 版式由 [CardLayoutEngine] 统一计算（默认按测量文本高度流式排版；
 *   手动拖拽/缩放为归一化位置），渲染与编辑器共用同一套布局；
 * - 支持 AI 插画 / 相册抠图透明 PNG / 杯图 / 豆插画 / 相册原图；
 * - 社交 1200×675、1200×1600；A6 300dpi 1748×1240、1240×1748。
 */
object CardRenderer {
    const val WIDTH = 1200
    const val HEIGHT = 675


    val templates = listOf(
        CardTemplate("LIGHT", "棉纸", "暖白棉纹 · 手绘杯图"),
        CardTemplate("DARK", "黑卡", "深咖纸面 · 浅色反印"),
        CardTemplate("LIME", "留白", "素白细纹 · 轻排版")
    )


    val themeOptions = listOf(
        CardTheme("#A24C31", "陶土"),
        CardTheme("#A3CD39", "青柠"),
        CardTheme("#6B4A33", "咖啡"),
        CardTheme("#26231F", "墨色"),
        CardTheme("#D7BC62", "奶油"),
        CardTheme("#B77A6A", "玫瑰"),
        CardTheme("#6E8F9D", "天空"),
        CardTheme("#7E9C4F", "抹茶"),
        CardTheme("#C08A3E", "南瓜")
    )

    val orientations = listOf(
        Orientation("LANDSCAPE", "横版"),
        Orientation("PORTRAIT", "竖版")
    )

    const val EXPORT_SOCIAL = "SOCIAL"
    const val EXPORT_PRINT_A6 = "PRINT_A6"

    fun exportSizes() = listOf("SOCIAL" to "社交尺寸", "PRINT_A6" to "A6 打印 300dpi")

    fun exportCaption(exportSize: String): String =
        if (exportSize == EXPORT_PRINT_A6) "咖啡店随杯卡可打印" else "导出分享图"

    fun templateLabel(templateId: String): String =
        templates.firstOrNull { it.id == templateId }?.label ?: "棉纸"

    fun ratioLabel(orientation: String): String =
        if (orientation == "PORTRAIT") "竖版" else "横版"

    fun socialSize(orientation: String): CardSize =
        if (orientation == "PORTRAIT") CardSize("SOCIAL_PORTRAIT", "社交竖版", 1200, 1600)
        else CardSize("SOCIAL_LANDSCAPE", "社交横版", 1200, 675)

    fun printSize(orientation: String): CardSize =
        if (orientation == "PORTRAIT") CardSize("PRINT_A6_PORTRAIT", "A6 竖版打印", 1240, 1748)
        else CardSize("PRINT_A6_LANDSCAPE", "A6 横版打印", 1748, 1240)

    /** 按方向 + 导出尺寸取真实导出像素尺寸（WYSIWYG）。 */
    fun exportSize(orientation: String, exportSize: String): CardSize =
        if (exportSize == EXPORT_PRINT_A6) printSize(orientation) else socialSize(orientation)

    /** 预览缩略图尺寸：等比缩小到最大边 ~1000px，布局比例与导出完全一致。 */
    fun previewSize(orientation: String, exportSize: String): CardSize {
        val full = exportSize(orientation, exportSize)
        val scale = 1000f / maxOf(full.width, full.height)
        return CardSize(
            "PREVIEW",
            "预览",
            (full.width * scale).toInt().coerceAtLeast(2),
            (full.height * scale).toInt().coerceAtLeast(2)
        )
    }

    fun exportPixelText(orientation: String, exportSize: String): String {
        val size = exportSize(orientation, exportSize)
        return "${size.width}×${size.height} px"
    }

    /** 兼容旧调用：按 config.orientation 选择社交尺寸渲染。 */
    fun render(
        resources: Resources,
        recipe: Recipe,
        config: RecipeCardConfig,
        coverBitmap: Bitmap? = null,
        beanBitmap: Bitmap? = null,
        illustrationBitmap: Bitmap? = null,
        importedBitmap: Bitmap? = null,
        size: CardSize = socialSize(config.orientation),
        bean: Bean? = null,
        priceOverride: Int? = null
    ): Bitmap {
        val layout = CardLayoutEngine.layout(recipe, config, size, bean, priceOverride)
        val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val dark = config.template == "DARK"
        val theme = parseColor(config.themeColorHex) ?: Color.parseColor("#A24C31")
        fun printChannel(value: Int) = (if (dark) value * .54f + 117f else value * .82f).toInt()
        val accent = Color.rgb(printChannel(Color.red(theme)), printChannel(Color.green(theme)), printChannel(Color.blue(theme)))
        drawBackground(canvas, w, h, config.template, resources)

        val cotton = config.template == "LIGHT"
        if (cotton) {
            val edge = listOfNotNull(layout.boxes[CardElement.CATEGORY], layout.boxes[CardElement.META]).maxOfOrNull { it.bottom }
            if (edge != null && edge < h * .19f) {
                val u = w / 640f
                val mx = (if (layout.portrait) 42f else 36f) * u
                canvas.drawRect(mx, edge + 10f * u, w - mx, edge + 11.35f * u, Paint().apply { color = 0xBF2A2723.toInt() })
            }
        }
        // 插画（在文字之前绘制；默认排版保证不重叠，手动画布上有碰撞检测）
        val illustration = when (config.coverKind) {
            "ILLUSTRATION" -> illustrationBitmap
            "IMPORTED" -> importedBitmap
            "GALLERY" -> coverBitmap
            "BEAN" -> beanBitmap
            else -> null
        }
        layout.illustration?.let { box ->
            if (CardElement.ILLUSTRATION !in config.hidden) {
                val rect = box
                val artwork = if (cotton && config.coverKind == "CUP" && recipe.latteArt == null) cottonCup(recipe) else null
                if (illustration != null) {
                    drawArtwork(canvas, illustration, rect, config.illustrationShadow)
                } else if (artwork != null) {
                    val image = BitmapFactory.decodeResource(resources, artwork)
                    drawArtwork(canvas, image, rect, false)
                    image.recycle()
                } else {
                    drawGlass(canvas, rect, resources, recipe.layers, recipe.stirred, recipe.resolvedCapacity, recipe.glass,
                        pattern = com.brewkin.beanbook.ui.components.decodeFoam(recipe.latteArt))
                }
            }
        }

        // 文本元素
        CardElement.textOnes.forEach { id ->
            val block = layout.texts[id] ?: return@forEach
            val box = layout.boxes[id] ?: return@forEach
            var y = box.top
            block.lines.forEach { line ->
                val paint = CardLayoutEngine.paintFor(line.style, line.fontSize, dark, w / 640f)
                when (line.style) {
                    CardTextStyle.ENGLISH, CardTextStyle.FLAVOR_LABEL, CardTextStyle.KEYWORDS -> paint.color = accent
                    else -> Unit
                }
                y += line.fontSize * 0.86f
                val x = when (line.align) {
                    "CENTER" -> box.centerX() - paint.measureText(line.text) / 2f
                    "RIGHT" -> box.right - paint.measureText(line.text)
                    else -> box.left
                }
                canvas.drawText(line.text, x, y, paint)
                y += line.fontSize * 0.14f + block.lineGap
            }
        }

        return bitmap
    }

    private fun cottonCup(recipe: Recipe): Int? {
        val ids = recipe.layers.map { it.ingredientId }.toSet()
        if ("espresso" !in ids && "coldbrew" !in ids) return null
        val milky = ids.any { it in setOf("milk", "oat", "coconut", "soy", "foam", "cream") }
        return when (recipe.glass) {
            GlassStyle.LATTE -> if (milky) R.drawable.ink_latte else R.drawable.ink_ceramic
            GlassStyle.TULIP -> if (milky) R.drawable.ink_tulip_milk else R.drawable.ink_tulip
            GlassStyle.HIGHBALL -> if (milky) R.drawable.ink_highball_milk else R.drawable.ink_highball
        }
    }

    private fun drawBackground(canvas: Canvas, w: Float, h: Float, template: String, resources: Resources) {
        canvas.drawColor(Color.parseColor(when (template) {
            "DARK" -> "#252321"
            "LIME" -> "#FFFFFE"
            else -> "#FEF7E8"
        }))
        val stock = BitmapFactory.decodeResource(resources, R.drawable.cotton_stock)
        val side = maxOf(w, h)
        val dest = RectF((w - side) / 2, (h - side) / 2, (w + side) / 2, (h + side) / 2)
        canvas.drawBitmap(stock, null, dest, Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = when (template) { "LIME" -> 14; "LIGHT" -> 42; else -> 33 }
        })
        stock.recycle()
    }

    private fun drawArtwork(canvas: Canvas, bitmap: Bitmap, rect: RectF, shadow: Boolean) {
        val scale = min(rect.width() / bitmap.width, rect.height() / bitmap.height)
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val dx = rect.left + (rect.width() - dw) / 2f
        val dy = rect.top + (rect.height() - dh) / 2f
        if (shadow && bitmap.hasAlpha()) {
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(26, 60, 45, 25)
                maskFilter = android.graphics.BlurMaskFilter(
                    maxOf(8f, rect.width() * 0.035f),
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            canvas.drawOval(
                RectF(dx + dw * 0.18f, dy + dh * 0.86f, dx + dw * 0.82f, dy + dh * 0.95f),
                shadow
            )
        }
        canvas.drawBitmap(bitmap, null, RectF(dx, dy, dx + dw, dy + dh), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun parseColor(raw: String?): Int? = runCatching {
        Color.parseColor("#" + (raw ?: "A24C31").removePrefix("#"))
    }.getOrNull()

    data class CardTemplate(val id: String, val label: String, val caption: String = "")
    data class CardTheme(val hex: String, val label: String)
    data class Orientation(val id: String, val label: String)
    data class CardSize(val id: String, val label: String, val width: Int, val height: Int) {
        val isPrint: Boolean get() = id.startsWith("PRINT")
        val isPortrait: Boolean get() = height > width
    }
}
