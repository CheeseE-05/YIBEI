package com.brewkin.beanbook.ui.card

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.ElementPlacement
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.data.RecipeCardConfig
import kotlin.math.min

/** 卡片元素 id（与持久化 key 一致）。 */
object CardElement {
    const val CATEGORY = "CATEGORY"
    const val META = "META"
    const val PRICE = "PRICE"
    const val ENGLISH = "ENGLISH"
    const val CHINESE = "CHINESE"
    const val INGREDIENTS = "INGREDIENTS"
    const val FLAVORS = "FLAVORS"
    const val KEYWORDS = "KEYWORDS"
    const val ILLUSTRATION = "ILLUSTRATION"

    val all = listOf(CATEGORY, META, PRICE, ENGLISH, CHINESE, INGREDIENTS, FLAVORS, KEYWORDS, ILLUSTRATION)
    val textOnes = listOf(CATEGORY, META, PRICE, ENGLISH, CHINESE, INGREDIENTS, FLAVORS, KEYWORDS)

    fun label(id: String): String = when (id) {
        CATEGORY -> "分类/产地"
        META -> "烘焙度/处理法"
        PRICE -> "价格"
        ENGLISH -> "英文名"
        CHINESE -> "中文名"
        INGREDIENTS -> "配料行"
        FLAVORS -> "风味参考"
        KEYWORDS -> "底部关键词"
        else -> "插画/图片"
    }
}

/** 文字样式（颜色/字体/字号在绘制时按这里解析）。 */
enum class CardTextStyle {
    CATEGORY, META, PRICE, ENGLISH, CHINESE, PRINT_TITLE, PRINT_NAME, PRINT_PRICE,
    INGREDIENTS_CN, INGREDIENTS_EN, FLAVOR_LABEL, FLAVOR_VALUES, FLAVOR_EN, KEYWORDS
}

data class CardTextLine(
    val text: String,
    val style: CardTextStyle,
    val fontSize: Float,
    val align: String
)

data class CardTextBlock(
    val lines: List<CardTextLine>,
    val lineGap: Float
) {
    fun height(): Float {
        if (lines.isEmpty()) return 0f
        var h = 0f
        lines.forEachIndexed { index, line ->
            h += line.fontSize
            if (index < lines.lastIndex) h += lineGap
        }
        return h
    }
}

data class CardLayoutResult(
    val width: Int,
    val height: Int,
    val portrait: Boolean,
    val boxes: Map<String, RectF>,
    val texts: Map<String, CardTextBlock>,
    val illustration: RectF?,
    val overlappingIds: Set<String>,
    val outOfBoundsIds: Set<String>
) {
    val hasCollision: Boolean get() = overlappingIds.isNotEmpty() || outOfBoundsIds.isNotEmpty()
    val visibleIds: List<String> get() = boxes.keys.toList()
}

/**
 * 卡片排版引擎（默认自动排版 + 手动归一化定位 + 碰撞检测）。
 *
 * - 默认排版按「测量后的真实文本高度」流式排布，画布/方向/文案变化会自动重排；
 * - 手动排版存归一化坐标（0..1），同一份数据同时适配社交/A6 打印尺寸；
 * - 每元素独立字号（pt，8–72；横/竖版分别保存）优先于 scale；
 * - 所有元素框用于渲染、点击选中与碰撞检测，文字/插画都限制在卡面内。
 */
object CardLayoutEngine {
    data class Resolved(val id: String, val text: String)

    fun orientationName(portrait: Boolean): String = if (portrait) "PORTRAIT" else "LANDSCAPE"

    fun resolveTexts(
        recipe: Recipe,
        config: RecipeCardConfig,
        bean: Bean?,
        price: Int?
    ): Map<String, CardTextLine> {
        val copy = config.copy
        // 配料：新拆分字段 → 旧合并字段 → 自动推导
        val legacyIngredients = copy.ingredients.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        val ingredientsCn = copy.ingredientsChinese.ifBlank {
            legacyIngredients.firstOrNull().orEmpty()
        }.ifBlank { autoIngredientsChinese(recipe) }
        val ingredientsEn = copy.ingredientsEnglish.ifBlank {
            legacyIngredients.drop(1).joinToString(" ").ifBlank { "" }
        }.ifBlank {
            listOf(autoIngredientsEnglish(recipe), bean?.name ?: recipe.beanName)
                .filter { it.isNotBlank() }.joinToString(" ｜ ")
        }

        // 风味   /   TASTING NOTES新拆分字段 → 旧合并字段 → 自动推导
        val legacyFlavors = copy.flavors.trim()
        val flavorsCn = copy.flavorsChinese.ifBlank { legacyFlavors }.ifBlank {
            autoFlavorKeywords(recipe, bean).joinToString("、")
        }
        val flavorsEn = copy.flavorsEnglish.ifBlank { autoFlavorEnglish(recipe, bean) }

        return mapOf(
            CardElement.CATEGORY to CardTextLine(
                copy.category.ifBlank { autoCategory(recipe) }.trim(),
                CardTextStyle.CATEGORY, 0f, "LEFT"
            ),
            CardElement.META to CardTextLine(
                copy.meta.ifBlank { autoMeta(bean) }.trim(),
                CardTextStyle.META, 0f, "RIGHT"
            ),
            CardElement.PRICE to CardTextLine(
                copy.price.ifBlank { price?.takeIf { it > 0 }?.let { "¥$it" } ?: "" }.trim(),
                CardTextStyle.PRICE, 0f, "RIGHT"
            ),
            CardElement.ENGLISH to CardTextLine(
                copy.englishName.ifBlank { autoEnglish(recipe, bean) }.trim(),
                CardTextStyle.ENGLISH, 0f, "LEFT"
            ),
            CardElement.CHINESE to CardTextLine(
                copy.chineseName.ifBlank { config.title.ifBlank { recipe.name } }.trim(),
                CardTextStyle.CHINESE, 0f, "LEFT"
            ),
            CardElement.INGREDIENTS to CardTextLine(
                "$ingredientsCn\n$ingredientsEn".trim(),
                CardTextStyle.INGREDIENTS_CN, 0f, "LEFT"
            ),
            CardElement.FLAVORS to CardTextLine(
                listOf(flavorsCn, flavorsEn).filter { it.isNotBlank() }.joinToString("\n"),
                CardTextStyle.FLAVOR_VALUES, 0f, "LEFT"
            ),
            CardElement.KEYWORDS to CardTextLine(
                copy.keywords.ifBlank {
                    autoFlavorKeywords(recipe, bean).take(3).joinToString("　")
                }.trim(),
                CardTextStyle.KEYWORDS, 0f, "CENTER"
            )
        )
    }

    /**
     * 每元素默认字号（设计点 pt）。与 iOS `promoDefaultFontSize` 完全同比例：
     * 设计高度 = 640 / 宽高比；u = 卡宽 / 640，渲染 px = pt * u。
     */
    fun defaultFontPt(id: String, width: Float, height: Float, cotton: Boolean = false): Float {
        if (width <= 0f) return 0f
        val designHeight = 640f * height / width
        if (cotton) return when (id) {
            CardElement.ENGLISH -> maxOf(20f, designHeight * .049f)
            CardElement.CHINESE -> maxOf(14f, designHeight * .033f)
            CardElement.PRICE -> maxOf(16f, designHeight * .042f)
            CardElement.CATEGORY, CardElement.KEYWORDS -> maxOf(11f, designHeight * .021f)
            CardElement.META -> maxOf(10f, designHeight * .018f)
            CardElement.INGREDIENTS, CardElement.FLAVORS -> maxOf(11f, designHeight * .02f)
            else -> 0f
        }
        return when (id) {
            CardElement.CATEGORY -> maxOf(designHeight * 0.019f, 10f)
            CardElement.META -> maxOf(designHeight * 0.016f, 9f)
            CardElement.PRICE -> designHeight * 0.029f
            CardElement.ENGLISH -> min(designHeight * 0.042f, 64f)
            CardElement.CHINESE -> designHeight * 0.055f
            CardElement.INGREDIENTS -> maxOf(designHeight * 0.019f, 11f)
            CardElement.FLAVORS -> maxOf(designHeight * 0.019f, 11f)
            CardElement.KEYWORDS -> maxOf(designHeight * 0.020f, 10f)
            else -> 0f
        }
    }

    /** 当前生效的独立字号（pt）；未设置时返回默认设计字号。 */
    fun effectiveFontPt(
        id: String,
        config: RecipeCardConfig,
        width: Float,
        height: Float
    ): Float {
        if (id == CardElement.ILLUSTRATION) return 0f
        val portrait = height > width
        val orientation = orientationName(portrait)
        config.fontSizes.forOrientation(orientation)[id]?.takeIf { it > 0f }?.let { return it.coerceIn(8f, 72f) }
        val manual = (if (portrait) config.portraitLayout else config.landscapeLayout)[id]
        manual?.fontSizePt?.takeIf { it > 0f }?.let { return it.coerceIn(8f, 72f) }
        return defaultFontPt(id, width, height, config.template == "LIGHT").coerceIn(8f, 72f)
    }

    fun layout(
        recipe: Recipe,
        config: RecipeCardConfig,
        size: CardRenderer.CardSize,
        bean: Bean?,
        priceOverride: Int? = null
    ): CardLayoutResult {
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val portrait = h > w
        val price = priceOverride ?: recipe.price
        val resolved = resolveTexts(recipe, config, bean, price)
        val hidden = config.hidden.toSet()
        val manual = if (portrait) config.portraitLayout else config.landscapeLayout
        val customPts = config.fontSizes.forOrientation(orientationName(portrait))
        val mx = w / 640f * if (portrait) 42f else 36f
        val my = w / 640f * if (portrait) 37f else 25f

        fun scaleOf(id: String): Float = manual[id]?.scale ?: 1f
        /** 设计单位：iOS 以 640pt 宽卡面为基准，u = 卡宽 / 640。 */
        val u = w / 640f
        fun ptToPx(pt: Float): Float = pt * u
        val cotton = config.template == "LIGHT"
        fun defaultPx(id: String): Float = defaultFontPt(id, w, h, cotton) * u
        fun customFontPx(id: String): Float? {
            customPts[id]?.takeIf { it > 0f }?.let { return ptToPx(it.coerceIn(8f, 72f)) }
            manual[id]?.fontSizePt?.takeIf { it > 0f }?.let { return ptToPx(it.coerceIn(8f, 72f)) }
            return null
        }
        fun alignOf(id: String, fallback: String): String =
            manual[id]?.align?.takeIf { it != "AUTO" } ?: fallback

        val boxes = mutableMapOf<String, RectF>()
        val texts = mutableMapOf<String, CardTextBlock>()
        fun makeBlock(id: String, defaultAlign: String, maxWidth: Float): CardTextBlock? {
            if (id in hidden) return null
            val base = resolved[id] ?: return null
            if (base.text.isBlank()) return null
            val fontScale = scaleOf(id)
            val sizeOverride = customFontPx(id)
            val align = alignOf(id, defaultAlign)
            val lines = mutableListOf<CardTextLine>()
            when (id) {
                CardElement.CATEGORY -> {
                    val fs = sizeOverride ?: (defaultPx(id) * fontScale)
                    wrapLines(base.text, fs, maxWidth, CardTextStyle.CATEGORY, u).take(2).forEach {
                        lines.add(CardTextLine(it, CardTextStyle.CATEGORY, fs, align))
                    }
                    val origin = listOfNotNull(bean?.origin, bean?.region).filter { it.isNotBlank() }.joinToString(" · ")
                    if (origin.isNotEmpty()) {
                        wrapLines(origin, fs * .862f, maxWidth, CardTextStyle.META, u).take(2).forEach {
                            lines.add(CardTextLine(it, CardTextStyle.META, fs * .862f, align))
                        }
                    }
                }
                CardElement.META -> {
                    val parts = base.text.split("\n", ",", "，").filter { it.isNotBlank() }
                    val fs = sizeOverride ?: (defaultPx(CardElement.META) * fontScale)
                    parts.take(2).forEach { tag ->
                        val measured = paintFor(CardTextStyle.META, fs, false, u).measureText(tag)
                        lines.add(CardTextLine(tag, CardTextStyle.META, fs * min(1f, maxWidth / measured), align))
                    }
                }
                CardElement.INGREDIENTS -> {
                    val parts = base.text.split("\n").map { it.trim() }.filter { it.isNotBlank() }
                    val fs = sizeOverride ?: (defaultPx(CardElement.INGREDIENTS) * fontScale)
                    wrapLines(parts.firstOrNull().orEmpty(), fs, maxWidth, CardTextStyle.INGREDIENTS_CN, u).forEach {
                        lines.add(CardTextLine(it, CardTextStyle.INGREDIENTS_CN, fs, align))
                    }
                    val en = parts.drop(1).joinToString(" ").ifBlank { "" }
                    if (en.isNotBlank()) {
                        wrapLines(en, fs * 0.9f, maxWidth, CardTextStyle.INGREDIENTS_EN, u).forEach {
                            lines.add(CardTextLine(it, CardTextStyle.INGREDIENTS_EN, fs * 0.9f, align))
                        }
                    }
                }
                CardElement.FLAVORS -> {
                    val fs = sizeOverride ?: (defaultPx(CardElement.FLAVORS) * fontScale)
                    val parts = base.text.split("\n").map { it.trim() }.filter { it.isNotBlank() }
                    lines.add(CardTextLine("风味   /   TASTING NOTES", CardTextStyle.FLAVOR_LABEL, fs * 0.92f, align))
                    wrapLines(parts.firstOrNull().orEmpty(), fs, maxWidth, CardTextStyle.FLAVOR_VALUES, u).take(2).forEach {
                        lines.add(CardTextLine(it, CardTextStyle.FLAVOR_VALUES, fs, align))
                    }
                    val en = parts.drop(1).joinToString(" ").ifBlank { "" }
                    if (en.isNotBlank()) {
                        wrapLines(en, fs * 0.9f, maxWidth, CardTextStyle.FLAVOR_EN, u).take(2).forEach {
                            lines.add(CardTextLine(it, CardTextStyle.FLAVOR_EN, fs * 0.9f, align))
                        }
                    }
                }
                CardElement.KEYWORDS -> {
                    val fs = sizeOverride ?: (defaultPx(CardElement.KEYWORDS) * fontScale)
                    wrapLines(base.text, fs, maxWidth, CardTextStyle.KEYWORDS, u).take(2).forEach {
                        lines.add(CardTextLine(it, CardTextStyle.KEYWORDS, fs, align))
                    }
                }
                CardElement.ENGLISH, CardElement.CHINESE -> {
                    val fs = sizeOverride ?: (defaultPx(id) * fontScale)
                    // 与 iOS 参考一致：英文名/中文名最多两行；用户自定义字号时允许 3 行以完整显示。
                    val maxLines = if (sizeOverride != null) 3 else 2
                    val style = when {
                        cotton && id == CardElement.ENGLISH -> CardTextStyle.PRINT_TITLE
                        cotton -> CardTextStyle.PRINT_NAME
                        id == CardElement.ENGLISH -> CardTextStyle.ENGLISH
                        else -> CardTextStyle.CHINESE
                    }
                    var size = fs
                    var wrapped = wrapLines(base.text, size, maxWidth, style, u)
                    if (sizeOverride == null) {
                        while (wrapped.size > maxLines && size > fs * 0.45f) {
                            size *= 0.92f
                            wrapped = wrapLines(base.text, size, maxWidth, style, u)
                        }
                    }
                    wrapped.take(maxLines).forEach { lines.add(CardTextLine(it, style, size, align)) }
                }
                else -> {
                    val fs = sizeOverride ?: (defaultPx(id) * fontScale)
                    val style = when (id) {
                        CardElement.CATEGORY -> CardTextStyle.CATEGORY
                        CardElement.PRICE -> if (cotton) CardTextStyle.PRINT_PRICE else CardTextStyle.PRICE
                        else -> CardTextStyle.CATEGORY
                    }
                    wrapLines(base.text, fs, maxWidth).take(1).forEach {
                        lines.add(CardTextLine(it, style, fs, align))
                    }
                }
            }
            if (lines.isEmpty()) return null
            val primaryFs = lines.first().fontSize
            // 与 iOS 各元素 VStack spacing 对齐（单位 u）；英文名 lineSpacing -1u。
            val gap = when (id) {
                CardElement.CATEGORY, CardElement.META -> 2f * u
                CardElement.INGREDIENTS -> 2.5f * u
                CardElement.FLAVORS -> 3f * u
                CardElement.ENGLISH -> -1f * u
                else -> primaryFs * 0.22f
            }
            return CardTextBlock(lines, lineGap = gap)
        }

        // 预览、导出和拖动选区使用同一组矩形。横版右列放图和关键词。
        val inner = w - mx * 2
        val textWidth = if (portrait) inner else inner - 280 * u
        val artWidth = if (portrait) inner else 260 * u
        val align = if (portrait && !cotton) "CENTER" else "LEFT"
        val hasPrice = CardElement.PRICE !in hidden && !resolved[CardElement.PRICE]?.text.isNullOrBlank()
        val priceWidth = if (cotton) maxOf(textWidth * .19f, (customFontPx(CardElement.PRICE) ?: defaultPx(CardElement.PRICE)) * 2.4f) else inner * .46f
        val titleWidth = if (cotton) {
            val priceColumn = if (hasPrice) priceWidth + 10 * u else 0f
            minOf(textWidth * .79f, textWidth - priceColumn).coerceAtLeast(50 * u)
        } else textWidth
        val blocks = mapOf(
            CardElement.CATEGORY to makeBlock(CardElement.CATEGORY, "LEFT", inner * .5f),
            CardElement.META to makeBlock(CardElement.META, "RIGHT", inner * .46f),
            CardElement.PRICE to makeBlock(CardElement.PRICE, "RIGHT", priceWidth),
            CardElement.CHINESE to makeBlock(CardElement.CHINESE, align, titleWidth),
            CardElement.ENGLISH to makeBlock(CardElement.ENGLISH, align, titleWidth),
            CardElement.KEYWORDS to makeBlock(CardElement.KEYWORDS, "CENTER", artWidth),
            CardElement.INGREDIENTS to makeBlock(CardElement.INGREDIENTS, align, textWidth),
            CardElement.FLAVORS to makeBlock(CardElement.FLAVORS, align, textWidth)
        )
        fun heightOf(id: String) = blocks[id]?.height() ?: 0f
        fun put(id: String, x: Float, y: Float, width: Float): Float {
            val block = blocks[id] ?: return y
            boxes[id] = RectF(x, y, x + width, y + block.height())
            texts[id] = block
            return y + block.height()
        }
        val leftEnd = put(CardElement.CATEGORY, mx, my, inner * .5f)
        val rightEnd = put(CardElement.META, w - mx - inner * .46f, my, inner * .46f)
        val artLeft: Float
        val artTop: Float
        val side: Float
        if (cotton) {
            val hasHeader = heightOf(CardElement.CATEGORY) + heightOf(CardElement.META) > 0f
            val heading = maxOf(leftEnd, rightEnd) + (if (hasHeader) 25f else 14f) * u
            val priceEnd = put(CardElement.PRICE, mx + textWidth - priceWidth, heading, priceWidth)
            var top = put(CardElement.ENGLISH, mx, heading, titleWidth) + 5 * u
            top = maxOf(priceEnd, put(CardElement.CHINESE, mx, top, titleWidth))
            val room = h - my - top - heightOf(CardElement.INGREDIENTS) - heightOf(CardElement.FLAVORS)
            val keyHeight = heightOf(CardElement.KEYWORDS)
            val hasArt = CardElement.ILLUSTRATION !in hidden
            if (portrait) {
                side = if (hasArt) minOf(h * .405f, (room - keyHeight - 33 * u).coerceAtLeast(66 * u)) else 0f
                val gap = ((room - keyHeight - side) / 3f).coerceAtLeast(9 * u)
                artTop = put(CardElement.INGREDIENTS, mx, top + gap, textWidth) + gap
                artLeft = (w - side) / 2f
                val keyEnd = put(CardElement.KEYWORDS, mx, artTop + side, inner)
                put(CardElement.FLAVORS, mx, keyEnd + gap, textWidth)
            } else {
                val gap = (room / 2f).coerceAtLeast(7 * u)
                val ingredientsEnd = put(CardElement.INGREDIENTS, mx, top + gap, textWidth)
                put(CardElement.FLAVORS, mx, ingredientsEnd + gap, textWidth)
                side = if (hasArt) minOf(250 * u, h * .64f) else 0f
                artLeft = w - mx - (artWidth + side) / 2f
                artTop = (h - my + heading - side - keyHeight) / 2f
                put(CardElement.KEYWORDS, w - mx - artWidth, artTop + side, artWidth)
            }
        } else {
            val headerEnd = maxOf(leftEnd, put(CardElement.PRICE, w - mx - inner * .46f, rightEnd + 3 * u, inner * .46f))
            val titleHeight = heightOf(CardElement.CHINESE) + 5 * u + heightOf(CardElement.ENGLISH)
            val textHeight = titleHeight + heightOf(CardElement.INGREDIENTS) + heightOf(CardElement.FLAVORS)
            val artScale = when (config.template) { "LIME" -> .78f; "DARK" -> 1.02f; else -> 1f }
            val room = h - my - headerEnd
            val keyHeight = heightOf(CardElement.KEYWORDS)
            val targetSide = if (portrait) h * .355f else min(254 * u, h * .65f)
            val available = if (portrait) room - textHeight - keyHeight - 55 * u else room - keyHeight - 10 * u
            side = if (CardElement.ILLUSTRATION in hidden) 0f else min(targetSide * artScale, available.coerceAtLeast(66 * u))
            val gap = if (portrait) ((room - textHeight - side - keyHeight) / 5).coerceAtLeast(9 * u)
                      else ((room - textHeight) / 3).coerceAtLeast(7 * u)
            var cursor = headerEnd + gap
            val artFirst = portrait && config.template == "DARK"
            if (artFirst) cursor += side + gap
            cursor = put(CardElement.CHINESE, mx, cursor, textWidth) + 5 * u
            cursor = put(CardElement.ENGLISH, mx, cursor, textWidth) + gap
            artTop = when {
                !portrait -> headerEnd + (room - keyHeight - side - 10 * u) / 2
                artFirst -> headerEnd + gap
                else -> cursor
            }
            val artX = w - mx - artWidth
            artLeft = artX + (artWidth - side) / 2
            val keyTop = when {
                !portrait -> artTop + side + 10 * u
                artFirst -> cursor
                else -> artTop + side + gap
            }
            val keyEnd = put(CardElement.KEYWORDS, artX, keyTop, artWidth)
            if (portrait) cursor = keyEnd + gap
            cursor = put(CardElement.INGREDIENTS, mx, cursor, textWidth) + gap
            put(CardElement.FLAVORS, mx, cursor, textWidth)
        }
        val illBox = manual[CardElement.ILLUSTRATION]?.let { m ->
            val manualSide = (if (m.width > .01f) m.width * w else side) * m.scale
            RectF(m.x * w, m.y * h, m.x * w + manualSide, m.y * h + manualSide)
        } ?: RectF(artLeft, artTop, artLeft + side, artTop + side)
        if (CardElement.ILLUSTRATION !in hidden) boxes[CardElement.ILLUSTRATION] = illBox

        // 手动位置按宽高归一化保存，保留首次冻结的换行宽度。
        CardElement.textOnes.forEach { id ->
            val m = manual[id] ?: return@forEach
            val auto = blocks[id] ?: return@forEach
            val left = (m.x * w).coerceIn(0f, .95f * w)
            val top = (m.y * h).coerceIn(0f, .97f * h)
            val width = (if (m.width > .01f) m.width * w else (w - mx - left).coerceAtLeast(w * .18f)).coerceAtMost(w - left)
            val block = makeBlock(id, auto.lines.first().align, width) ?: return@forEach
            boxes[id] = RectF(left, top, left + width, top + block.height())
            texts[id] = block
        }

        // —— 越界 & 碰撞检测 ——
        val outOfBounds = mutableSetOf<String>()
        boxes.forEach { (id, rect) ->
            if (rect.left < -1f || rect.top < -1f || rect.right > w + 1f || rect.bottom > h + 1f) {
                outOfBounds.add(id)
            }
        }
        val overlapping = mutableSetOf<String>()
        val ids = boxes.keys.toList()
        for (i in ids.indices) {
            for (j in i + 1 until ids.size) {
                val a = boxes[ids[i]] ?: continue
                val b = boxes[ids[j]] ?: continue
                val pad = 1.5f
                if (a.left + pad < b.right - pad && b.left + pad < a.right - pad &&
                    a.top + pad < b.bottom - pad && b.top + pad < a.bottom - pad
                ) {
                    overlapping.add(ids[i])
                    overlapping.add(ids[j])
                }
            }
        }
        return CardLayoutResult(
            width = size.width,
            height = size.height,
            portrait = portrait,
            boxes = boxes,
            texts = texts,
            illustration = if (CardElement.ILLUSTRATION in hidden) null else illBox,
            overlappingIds = overlapping,
            outOfBoundsIds = outOfBounds
        )
    }

    // —— 自动文案（与 iOS PromoCard.swift 的推导规则对齐） ——

    fun autoCategory(recipe: Recipe): String {
        val ids = recipe.layers.map { it.ingredientId }.toSet()
        return when {
            "matcha" in ids -> "抹茶拿铁"
            "coldbrew" in ids -> "冷萃咖啡"
            "soda" in ids || "sparkling" in ids -> "气泡特调"
            "espresso" in ids && ("milk" in ids || "oat" in ids || "coconut" in ids || "soy" in ids) ->
                if (ids.any { it in setOf("foam", "cheesefoam", "cream") }) "奶咖特调" else "意式拿铁"
            "espresso" in ids -> "意式浓缩"
            ids.any { it in setOf("water", "blacktea", "oolong") } -> "手冲咖啡"
            else -> "特调咖啡"
        }
    }

    fun autoCategoryEnglish(recipe: Recipe): String = when (autoCategory(recipe)) {
        "抹茶拿铁" -> "Matcha Latte"
        "冷萃咖啡" -> "Cold Brew"
        "气泡特调" -> "Sparkling Special"
        "意式拿铁" -> "Latte"
        "奶咖特调" -> "Signature Latte"
        "意式浓缩" -> "Espresso"
        "手冲咖啡" -> "Pour Over"
        else -> "Signature Drink"
    }

    fun processEnglish(process: String): String {
        val clean = process.trim()
        return when {
            clean.contains("水洗") -> "WASHED"
            clean.contains("日晒") || clean.contains("自然") -> "NATURAL"
            clean.contains("蜜") -> "HONEY"
            clean.contains("厌氧") -> "ANAEROBIC"
            clean.contains("湿刨") -> "WET HULLED"
            clean.contains("桶") -> "BARREL"
            clean.isBlank() -> "PROCESS"
            else -> clean.uppercase()
        }
    }

    fun autoMeta(bean: Bean?): String {
        if (bean == null) return ""
        val process = bean.process.trim()
        return if (process.isBlank()) {
            bean.roast.label
        } else {
            "${bean.roast.label}\n△$process ${processEnglish(process)}"
        }
    }

    private val FLAVOR_ENGLISH_MAP = mapOf(
        "茉莉" to "Jasmine", "柠檬" to "Lemon", "红茶感" to "Black Tea", "荔枝" to "Lychee",
        "白葡萄" to "White Grape", "焦糖" to "Caramel", "巧克力" to "Chocolate", "坚果" to "Nutty",
        "玫瑰" to "Rose", "桂花" to "Osmanthus", "蜂蜜" to "Honey", "杏子" to "Apricot",
        "西柚" to "Grapefruit", "柑橘" to "Citrus", "莓果" to "Berries", "香草" to "Vanilla",
        "抹茶" to "Matcha", "奶油" to "Cream", "黑巧" to "Dark Chocolate", "可可" to "Cocoa",
        "莓" to "Berry", "桃" to "Peach", "葡萄" to "Grape", "苹果" to "Apple", "乌龙" to "Oolong",
        "清爽" to "Refreshing", "均衡" to "Balanced", "浓郁" to "Rich",
        "微甜" to "Lightly Sweet", "甜感适中" to "Medium Sweet", "明显偏甜" to "Sweet"
    )

    private val SWEET_WORDS = setOf("Refreshing", "Balanced", "Rich", "Lightly Sweet", "Medium Sweet", "Sweet")

    fun autoFlavorKeywords(recipe: Recipe, bean: Bean?): List<String> {
        val keywords = mutableListOf<String>()
        bean?.flavors?.filter { it.isNotBlank() }?.take(2)?.let { keywords.addAll(it) }
        if (recipe.mouthfeel.isNotBlank()) keywords.add(recipe.mouthfeel)
        if (recipe.sweetness.isNotBlank()) keywords.add(recipe.sweetness)
        return keywords.distinct().take(4)
    }

    fun autoFlavorEnglish(recipe: Recipe, bean: Bean?): String {
        val keywords = autoFlavorKeywords(recipe, bean)
        return keywords.mapNotNull { keyword ->
            FLAVOR_ENGLISH_MAP[keyword]
                ?: FLAVOR_ENGLISH_MAP.entries.firstOrNull { keyword.contains(it.key) }?.value
        }.joinToString(", ")
    }

    fun autoEnglish(recipe: Recipe, bean: Bean?): String {
        val flavorEnglish = autoFlavorKeywords(recipe, bean).mapNotNull { keyword ->
            val mapped = FLAVOR_ENGLISH_MAP[keyword]
                ?: FLAVOR_ENGLISH_MAP.entries.firstOrNull { keyword.contains(it.key) }?.value
            mapped?.takeIf { it !in SWEET_WORDS }
        }.take(2)
        val prefix = flavorEnglish.joinToString(" ")
        val category = autoCategoryEnglish(recipe)
        return if (prefix.isBlank()) category else "$prefix $category"
    }

    fun autoIngredientsChinese(recipe: Recipe): String {
        val names = recipe.layers.map { it.name }.filter { it.isNotBlank() }
        return if (names.isEmpty()) "咖啡" else names.joinToString(" + ")
    }

    private val INGREDIENT_ENGLISH_MAP = mapOf(
        "espresso" to "Espresso", "coldbrew" to "Cold Brew", "water" to "Hot Water", "matcha" to "Matcha",
        "blacktea" to "Black Tea", "oolong" to "Oolong Tea", "milk" to "Milk", "oat" to "Oat Milk",
        "coconut" to "Coconut Milk", "soy" to "Soy Milk", "foam" to "Milk Foam", "cheesefoam" to "Cheese Foam",
        "cream" to "Cream", "caramel" to "Caramel Syrup", "vanilla" to "Vanilla Syrup", "choc" to "Chocolate",
        "osmanthus" to "Osmanthus Syrup", "condensed" to "Condensed Milk", "brownsugar" to "Brown Sugar",
        "hazelnut" to "Hazelnut Syrup", "honey" to "Honey", "passion" to "Passion Fruit", "lemon" to "Lemon",
        "mango" to "Mango", "strawberry" to "Strawberry", "ice" to "Ice", "soda" to "Sparkling Water",
        "sparkling" to "Sparkling Water"
    )

    fun autoIngredientsEnglish(recipe: Recipe): String {
        val names = recipe.layers.mapNotNull { layer ->
            INGREDIENT_ENGLISH_MAP[layer.ingredientId] ?: layer.name.takeIf { it.isNotBlank() }
        }
        return if (names.isEmpty()) "Coffee" else names.joinToString(" + ")
    }

    /** 兼容旧调用：自动风味关键词列表。 */
    fun autoFlavors(recipe: Recipe, config: RecipeCardConfig, bean: Bean?): List<String> =
        autoFlavorKeywords(recipe, bean)

    /** 兼容旧调用：自动英文名（不区分豆子风味）。 */
    fun autoEnglish(recipe: Recipe): String = autoEnglish(recipe, null)

    fun layerEnglish(id: String): String? = INGREDIENT_ENGLISH_MAP[id]

    // —— 测量 ——
    /** iOS 卡面字体映射：价格/英文名/中文名 serif，其余系统无衬线（medium/regular）。 */
    private fun typefaceFor(style: CardTextStyle): Typeface {
        if (style == CardTextStyle.PRINT_TITLE || style == CardTextStyle.PRINT_PRICE) return Typeface.DEFAULT_BOLD
        if (style == CardTextStyle.PRINT_NAME) return Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val serif = style == CardTextStyle.PRICE ||
            style == CardTextStyle.ENGLISH || style == CardTextStyle.CHINESE
        val medium = when (style) {
            CardTextStyle.CATEGORY, CardTextStyle.PRICE, CardTextStyle.CHINESE,
            CardTextStyle.INGREDIENTS_CN, CardTextStyle.FLAVOR_LABEL, CardTextStyle.KEYWORDS -> true
            else -> false
        }
        if (style == CardTextStyle.ENGLISH) return Typeface.create("serif", Typeface.ITALIC)
        return if (serif) {
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                val base = Typeface.create("serif", Typeface.NORMAL)
                Typeface.create(base, if (style == CardTextStyle.CHINESE) 600 else if (medium) 500 else 400, false)
            } else {
                Typeface.create("serif", if (medium) Typeface.BOLD else Typeface.NORMAL)
            }
        } else {
            Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        }
    }

    /** iOS 卡面各元素 tracking（设计点 pt，乘以 u 后再按字号换算成 em）。 */
    private fun trackingPt(style: CardTextStyle): Float = when (style) {
        CardTextStyle.CATEGORY -> 1.4f
        CardTextStyle.META -> 0.4f
        CardTextStyle.FLAVOR_LABEL -> 1.0f
        CardTextStyle.KEYWORDS -> 2.6f
        CardTextStyle.ENGLISH, CardTextStyle.PRINT_TITLE -> -0.25f
        CardTextStyle.PRINT_NAME -> .8f
        CardTextStyle.CHINESE -> 3f
        else -> 0f
    }

    fun paintFor(style: CardTextStyle, fontSize: Float, dark: Boolean, u: Float = 0f): Paint {
        val ink = if (dark) android.graphics.Color.parseColor("#F1EDE4") else android.graphics.Color.parseColor("#2A2620")
        val muted = if (dark) android.graphics.Color.parseColor("#B3AC9F") else android.graphics.Color.parseColor("#7A7365")
        val color = when (style) {
            CardTextStyle.CATEGORY -> withAlpha(ink, 0.86f)
            CardTextStyle.META -> withAlpha(muted, 0.95f)
            CardTextStyle.PRICE, CardTextStyle.PRINT_PRICE, CardTextStyle.PRINT_TITLE, CardTextStyle.PRINT_NAME -> ink
            CardTextStyle.ENGLISH -> ink
            CardTextStyle.CHINESE -> ink
            CardTextStyle.INGREDIENTS_CN -> withAlpha(ink, 0.74f)
            CardTextStyle.INGREDIENTS_EN -> withAlpha(muted, 0.92f)
            CardTextStyle.FLAVOR_LABEL -> withAlpha(ink, 0.66f)
            CardTextStyle.FLAVOR_VALUES -> withAlpha(ink, 0.90f)
            CardTextStyle.FLAVOR_EN -> withAlpha(muted, 0.92f)
            CardTextStyle.KEYWORDS -> withAlpha(ink, 0.78f)
        }
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = fontSize
            typeface = typefaceFor(style)
            if (android.os.Build.VERSION.SDK_INT < 28 && style == CardTextStyle.PRICE) {
                isFakeBoldText = true
            }
            val tracking = trackingPt(style)
            if (tracking != 0f && u > 0f && fontSize > 0f) {
                letterSpacing = tracking * u / fontSize
            }
        }
    }

    fun wrapLines(
        text: String,
        fontSize: Float,
        maxWidth: Float,
        style: CardTextStyle? = null,
        u: Float = 0f
    ): List<String> {
        val paint = if (style != null) {
            paintFor(style, fontSize, false, u)
        } else {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = fontSize }
        }
        val result = mutableListOf<String>()
        text.split("\n").forEach { paragraph ->
            if (paragraph.isBlank()) return@forEach
            val tokens = tokenizeForWrap(paragraph)
            val builder = StringBuilder()
            tokens.forEach { token ->
                if (builder.isEmpty() && token.isBlank()) return@forEach
                val candidate = builder.toString() + token
                if (paint.measureText(candidate.trimEnd()) > maxWidth) {
                    if (builder.isNotEmpty()) result.add(builder.toString().trimEnd())
                    builder.clear()
                    if (token.isBlank()) return@forEach
                    // 单个 token 比整行还宽时按字符拆开，避免溢出。
                    if (paint.measureText(token.trimEnd()) > maxWidth) {
                        token.forEach { ch ->
                            val next = builder.toString() + ch
                            if (paint.measureText(next) > maxWidth && builder.isNotEmpty()) {
                                result.add(builder.toString())
                                builder.clear()
                                builder.append(ch)
                            } else builder.append(ch)
                        }
                    } else {
                        builder.append(token)
                    }
                } else builder.append(token)
            }
            if (builder.isNotEmpty()) result.add(builder.toString().trimEnd())
        }
        return result
    }

    fun measureBlockHeight(block: CardTextBlock): Float = block.height()

    /** 中英混排换行：CJK 逐字、拉丁按词（含尾随空格），保证英文名不会从单词中间断开。 */
    private fun tokenizeForWrap(paragraph: String): List<String> {
        val tokens = mutableListOf<String>()
        val word = StringBuilder()
        fun flushWord() {
            if (word.isNotEmpty()) {
                tokens.add(word.toString())
                word.clear()
            }
        }
        paragraph.forEach { ch ->
            when {
                ch.isWhitespace() -> {
                    flushWord()
                    tokens.add(" ")
                }
                isCjk(ch) || ch in "，。、；：！？（）【】「」" -> {
                    flushWord()
                    tokens.add(ch.toString())
                }
                else -> word.append(ch)
            }
        }
        flushWord()
        return tokens
    }

    private fun isCjk(ch: Char): Boolean =
        ch.code in 0x4E00..0x9FFF || ch.code in 0x3400..0x4DBF || ch.code in 0x3000..0x303F

    private fun withAlpha(color: Int, alpha: Float): Int = android.graphics.Color.argb(
        (alpha.coerceIn(0f, 1f) * 255).toInt(),
        android.graphics.Color.red(color),
        android.graphics.Color.green(color),
        android.graphics.Color.blue(color)
    )
}
