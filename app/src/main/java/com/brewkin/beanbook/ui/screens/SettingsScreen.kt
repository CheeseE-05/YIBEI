package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.AppSymbol
import com.brewkin.beanbook.ui.components.Symbol

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import com.brewkin.beanbook.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brewkin.beanbook.BuildConfig
import com.brewkin.beanbook.data.AiCardService
import com.brewkin.beanbook.data.AiConfig
import com.brewkin.beanbook.data.AppState
import com.brewkin.beanbook.data.DatabaseImportMode
import com.brewkin.beanbook.data.ImageGenConfig
import com.brewkin.beanbook.data.ImageGenService
import com.brewkin.beanbook.data.ImageProvider
import com.brewkin.beanbook.data.ImageSizes
import com.brewkin.beanbook.data.SettingsStore
import com.brewkin.beanbook.data.VisionConfig
import com.brewkin.beanbook.data.TextProvider
import com.brewkin.beanbook.data.ThemeMode
import com.brewkin.beanbook.data.TransferOutcome
import com.brewkin.beanbook.ui.components.BackIcon
import com.brewkin.beanbook.ui.components.BrewTextField
import com.brewkin.beanbook.ui.components.CircleIconButton
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.SecondaryButton
import com.brewkin.beanbook.ui.components.GlassSegments
import com.brewkin.beanbook.ui.components.GlassOptionStrip
import com.brewkin.beanbook.ui.components.floatIn
import com.brewkin.beanbook.ui.components.SurfaceCard
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.components.readingWindow
import com.brewkin.beanbook.ui.components.rememberFormScroll
import com.brewkin.beanbook.ui.components.lens
import kotlinx.coroutines.launch

/**
 * 1.3 设置页：文案 API（OpenAI chat，内置 DeepSeek/OpenAI 预设）+ 插画生成 API（OpenAI 兼容
 * images/generations，内置智谱 BigModel / 硅基流动预设）+ 外观（跟随系统/浅色/深色）+
 * 数据与备份（从原数据页迁入）+ 关于/版本/隐私。
 */
@Composable
fun SettingsScreen(
    state: AppState,
    settings: SettingsStore,
    onBack: () -> Unit,
    onExportDatabase: (Uri, (Result<Unit>) -> Unit) -> Unit,
    onImportDatabase: (Uri, DatabaseImportMode, (Result<TransferOutcome>) -> Unit) -> Unit,
    onImportRecipe: (Uri, (Result<TransferOutcome>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val aiConfig by settings.aiConfig.collectAsStateWithLifecycle()
    val imageConfig by settings.imageConfig.collectAsStateWithLifecycle()
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val sections = rememberFormScroll()
    var showExplanations by rememberSaveable { mutableStateOf(false) }

    var textProvider by remember(aiConfig) { mutableStateOf(TextProvider.CUSTOM) }
    var baseUrl by remember(aiConfig) { mutableStateOf(aiConfig.baseUrl) }
    var apiKey by remember(aiConfig) { mutableStateOf(aiConfig.apiKey) }
    var model by remember(aiConfig) { mutableStateOf(aiConfig.model) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }

    var imageProvider by remember(imageConfig) { mutableStateOf(imageConfig.provider) }
    var imageBaseUrl by remember(imageConfig) { mutableStateOf(imageConfig.baseUrl) }
    var imageApiKey by remember(imageConfig) { mutableStateOf(imageConfig.apiKey) }
    var imageModel by remember(imageConfig) { mutableStateOf(imageConfig.model) }
    var imageSize by remember(imageConfig) { mutableStateOf(imageConfig.size) }
    var showImageKey by remember { mutableStateOf(false) }
    var testingImage by remember { mutableStateOf(false) }
    var testBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageStatus by remember { mutableStateOf<String?>(null) }
    var imageStatusError by remember { mutableStateOf(false) }

    fun currentTextConfig() = AiConfig(baseUrl = baseUrl, apiKey = apiKey, model = model)
    fun currentImageConfig() = ImageGenConfig(
        provider = imageProvider,
        baseUrl = imageBaseUrl,
        apiKey = imageApiKey,
        model = imageModel,
        size = imageSize
    )

    fun showStatus(text: String, error: Boolean) {
        statusText = text
        statusError = error
    }

    fun showImageStatus(text: String, error: Boolean) {
        imageStatus = text
        imageStatusError = error
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrewColors.Paper)
    ) {
        LazyColumn(
            state = sections,
            modifier = Modifier
                .fillMaxSize()
                .readingWindow(hasActions = false),
            contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().floatIn(0, lift = 12f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.dock_maker), null,
                        Modifier.size(53.dp).background(Color(0xFFE9682D),RoundedCornerShape(16.dp)).padding(10.dp))
                    Column {
                        Text("忆杯手记", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
                        if (showExplanations) {
                            Text("外观、数据备份与 AI 服务。设置仅保存在本机。", fontSize = 11.sp, color = BrewColors.Muted)
                        }
                    }
                }
            }
            item {
                val shortcuts = listOf("数据备份" to 3, "AI 服务" to 4, "关于" to 7)
                GlassOptionStrip(shortcuts.map { it.first }, -1, { index ->
                    scope.launch { sections.animateScrollToItem(shortcuts[index].second) }
                }, modifier = Modifier.fillMaxWidth().floatIn(1)) { index, _ ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(shortcuts[index].first, color = BrewColors.Ink, fontSize = 13.sp)
                        AppSymbol(Symbol.ArrowDown, Modifier.size(11.dp))
                    }
                }
            }
            item {
                SurfaceCard(Modifier.fillMaxWidth().floatIn(2), color = BrewColors.Peach) {
                    Column(Modifier.padding(16.dp)) {
                        SettingCaption(Symbol.Appearance, "APPEARANCE")
                        Text("外观", style = MaterialTheme.typography.titleLarge, color = BrewColors.Ink)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ThemeMode.all.forEach { mode ->
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { settings.setThemeMode(mode) },
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(Modifier.fillMaxWidth().height(69.dp).clip(RoundedCornerShape(14.dp))) {
                                        if (mode != ThemeMode.DARK) AppearancePreview(false, Modifier.weight(1f))
                                        if (mode != ThemeMode.LIGHT) AppearancePreview(true, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        GlassSegments(ThemeMode.all, themeMode, ThemeMode::label) { settings.setThemeMode(it) }
                    }
                }
            }

            item {
                Column(Modifier.fillMaxWidth().floatIn(3)) {
                    DataTransferSection(
                        state = state,
                        onExportDatabase = onExportDatabase,
                        onImportDatabase = onImportDatabase,
                        onImportRecipe = onImportRecipe,
                        showExplanations = showExplanations
                    )
                }
            }

            // —— 文案 API ——
            item {
                SurfaceCard(Modifier.fillMaxWidth().floatIn(4), color = BrewColors.Card) {
                    Column(Modifier.padding(18.dp)) {
                        SettingCaption(Symbol.TextBubble, "CHAT · 可选")
                        Spacer(Modifier.height(6.dp))
                        Text("文案 API", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
                        if (showExplanations) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "生成随杯卡的英文名、标题和标签。支持 OpenAI 兼容接口，也可以手动填写。",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrewColors.Muted
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        GlassSegments(TextProvider.all, textProvider, TextProvider::label) { provider ->
                            textProvider = provider
                            TextProvider.defaults(provider).let { (base, mdl) ->
                                if (base.isNotBlank()) {
                                    baseUrl = base
                                    model = mdl
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BrewTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = "Base URL",
                            placeholder = "https://api.deepseek.com/v1",
                            maxLength = 200
                        )
                        Spacer(Modifier.height(9.dp))
                        BrewTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = "API Key",
                            placeholder = "sk-...",
                            maxLength = 200,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (showKey) "隐藏 Key" else "显示 Key",
                            modifier = Modifier
                                .clip(CircleShape)
                                .androidxClickable { showKey = !showKey }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = BrewColors.Brown
                        )
                        Spacer(Modifier.height(4.dp))
                        BrewTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = "模型名",
                            placeholder = "deepseek-chat",
                            maxLength = 80
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "保存配置",
                                onClick = {
                                    settings.saveAiConfig(currentTextConfig())
                                    showStatus("文案 API 配置已保存", false)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = if (testing) "测试中…" else "测试连接",
                                onClick = {
                                    if (testing) return@SecondaryButton
                                    settings.saveAiConfig(currentTextConfig())
                                    testing = true
                                    statusText = null
                                    scope.launch {
                                        val result = AiCardService.testConnection(currentTextConfig())
                                        testing = false
                                        result.onSuccess { reply -> showStatus(reply, false) }
                                            .onFailure { err -> showStatus("连接失败：${err.message}", true) }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !testing
                            )
                        }
                        if (testing) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = BrewColors.LimeDeep)
                                Spacer(Modifier.width(8.dp))
                                Text("正在连接文案 API…", style = MaterialTheme.typography.bodySmall, color = BrewColors.Muted)
                            }
                        }
                        statusText?.let { status ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusError) BrewColors.RoseDeep else BrewColors.Forest
                            )
                        }
                    }
                }
            }

            // —— 插画生成 API ——
            item {
                SurfaceCard(Modifier.fillMaxWidth().floatIn(5), color = BrewColors.Card) {
                    Column(Modifier.padding(18.dp)) {
                        SettingCaption(Symbol.Photo, "AI IMAGE · IMAGES/GENERATIONS")
                        Spacer(Modifier.height(6.dp))
                        Text("插画生成 API", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
                        if (showExplanations) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "OpenAI 兼容 images/generations，用于生成随杯卡的手绘水彩咖啡插画。默认预设「智谱 BigModel · GLM-Image」，官方价约 0.1 元/次（Key 需自填）。",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrewColors.Muted
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        GlassSegments(ImageProvider.all, imageProvider, { if (it == ImageProvider.ZHIPU) "智谱" else ImageProvider.label(it) }) { provider ->
                            imageProvider = provider
                            ImageProvider.defaults(provider).let { (base, mdl) ->
                                imageBaseUrl = base
                                imageModel = mdl
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BrewTextField(
                            value = imageBaseUrl,
                            onValueChange = { imageBaseUrl = it },
                            label = "Base URL",
                            placeholder = "https://open.bigmodel.cn/api/paas/v4",
                            maxLength = 200
                        )
                        Spacer(Modifier.height(9.dp))
                        BrewTextField(
                            value = imageApiKey,
                            onValueChange = { imageApiKey = it },
                            label = "API Key",
                            placeholder = "插画服务的 Key",
                            maxLength = 200,
                            visualTransformation = if (showImageKey) VisualTransformation.None else PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (showImageKey) "隐藏 Key" else "显示 Key",
                            modifier = Modifier
                                .clip(CircleShape)
                                .androidxClickable { showImageKey = !showImageKey }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = BrewColors.Brown
                        )
                        Spacer(Modifier.height(4.dp))
                        BrewTextField(
                            value = imageModel,
                            onValueChange = { imageModel = it },
                            label = "插画模型",
                            placeholder = "glm-image",
                            maxLength = 80
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("插画尺寸", style = MaterialTheme.typography.titleSmall, color = BrewColors.InkSoft)
                        Spacer(Modifier.height(6.dp))
                        GlassSegments(ImageSizes.presets.take(2).map { it.first }, imageSize,
                            { size -> "$size · ${ImageSizes.presets.first { it.first == size }.second}" }) { imageSize = it }
                        Spacer(Modifier.height(6.dp))
                        GlassSegments(ImageSizes.presets.drop(2).map { it.first }, imageSize,
                            { size -> "$size · ${ImageSizes.presets.first { it.first == size }.second}" }) { imageSize = it }
                        Spacer(Modifier.height(8.dp))
                        BrewTextField(
                            value = if (imageSize in ImageSizes.presetValues) "" else imageSize,
                            onValueChange = { imageSize = it },
                            label = "自定义尺寸（可留空）",
                            placeholder = "如 1024x1440（512–2048，32 的倍数）",
                            maxLength = 20
                        )
                        val sizeError = ImageSizes.validate(imageSize)
                        if (imageSize.isNotBlank() && imageSize !in ImageSizes.presetValues && sizeError != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(sizeError, style = MaterialTheme.typography.bodySmall, color = BrewColors.RoseDeep)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "保存配置",
                                onClick = {
                                    ImageSizes.validate(currentImageConfig().size)?.let {
                                        showImageStatus("尺寸不合法：$it", true)
                                        return@PrimaryButton
                                    }
                                    settings.saveImageConfig(currentImageConfig())
                                    showImageStatus("插画 API 配置已保存", false)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = if (testingImage) "出图中…" else "测试出图",
                                onClick = {
                                    if (testingImage) return@SecondaryButton
                                    if (imageApiKey.isBlank()) {
                                        showImageStatus("请先填写插画 API Key", true)
                                        return@SecondaryButton
                                    }
                                    ImageSizes.validate(currentImageConfig().size)?.let {
                                        showImageStatus("尺寸不合法：$it", true)
                                        return@SecondaryButton
                                    }
                                    settings.saveImageConfig(currentImageConfig())
                                    testingImage = true
                                    testBitmap = null
                                    imageStatus = null
                                    scope.launch {
                                        val result = ImageGenService.generate(
                                            currentImageConfig(),
                                            "a simple hand-painted watercolor illustration of a coffee cup on cream paper, centered, no text, no letters"
                                        )
                                        testingImage = false
                                        result.onSuccess { bitmap ->
                                            testBitmap = bitmap
                                            showImageStatus("出图成功：${bitmap.width}×${bitmap.height}", false)
                                        }.onFailure { err ->
                                            showImageStatus("出图失败：${err.message}", true)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !testingImage
                            )
                        }
                        if (showExplanations) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "提示：「测试出图」会真实请求一次 images/generations，消耗一次 API 额度（智谱 CogView-3-Flash 有免费额度）。真实智谱返回 url，App 会自动下载；第三方网关的 b64_json 也支持。",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrewColors.MutedLight
                            )
                        }
                        if (testingImage) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = BrewColors.LimeDeep)
                                Spacer(Modifier.width(8.dp))
                                Text("正在请求 images/generations…", style = MaterialTheme.typography.bodySmall, color = BrewColors.Muted)
                            }
                        }
                        testBitmap?.let { bitmap ->
                            Spacer(Modifier.height(12.dp))
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "测试出图",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        imageStatus?.let { status ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (imageStatusError) BrewColors.RoseDeep else BrewColors.Forest
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "恢复默认（智谱 GLM-Image）",
                            modifier = Modifier
                                .clip(CircleShape)
                                .androidxClickable {
                                    settings.resetImageConfig()
                                    showImageStatus("已恢复默认插画配置（智谱 GLM-Image）", false)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = BrewColors.Muted
                        )
                    }
                }
            }

            // —— 图片理解 API（实物图 → 插画 prompt）——
            item { VisionApiSection(settings, 6, showExplanations) }

            // —— 关于 ——
            item {
                SurfaceCard(Modifier.fillMaxWidth().floatIn(7), color = BrewColors.Card) {
                    Column(Modifier.padding(18.dp)) {
                        SettingCaption(Symbol.Info, "ABOUT")
                        Spacer(Modifier.height(6.dp))
                        Text("忆杯手记 YIBEI", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "版本 ${BuildConfig.VERSION_NAME}（build ${BuildConfig.VERSION_CODE}）",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrewColors.Muted
                        )
                        Spacer(Modifier.height(12.dp))
                        SettingCaption(Symbol.Profile, "开发者")
                        Spacer(Modifier.height(2.dp))
                        Text("芝士鸡cheeseE", style = MaterialTheme.typography.bodyMedium, color = BrewColors.Ink)
                        Spacer(Modifier.height(10.dp))
                        SettingCaption(Symbol.Play, "开发者主页")
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "B 站：space.bilibili.com/397554088",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrewColors.LimeDeep,
                            modifier = Modifier.androidxClickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://space.bilibili.com/397554088"))
                                    )
                                }
                            }
                        )
                        if (showExplanations) {
                            Spacer(Modifier.height(12.dp))
                            SettingCaption(Symbol.Shield, "隐私说明")
                            Text(
                                "豆子、配方、照片与所有设置都只保存在本机；App 不会上传任何数据。只有在设置里主动点击测试连接/测试出图，或在卡片里点击 AI 生成时，才会把描述与配置发送到你填写的 AI 服务。",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrewColors.InkSoft
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "一杯一杯，慢慢写厚。 · YIBEI",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrewColors.MutedLight
                            )
                        }
                    }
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
            Spacer(Modifier.width(8.dp))
            Text("设置与数据", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
            Box(Modifier.height(44.dp).lens(CircleShape, control = true)
                .clickable(role = androidx.compose.ui.semantics.Role.Button) { showExplanations = !showExplanations }
                .padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(if (showExplanations) "隐藏说明" else "显示说明",
                    style = MaterialTheme.typography.labelLarge, color = BrewColors.Ink)
            }
        }
    }
}

@Composable
private fun VisionApiSection(settings: SettingsStore, order: Int, showExplanations: Boolean) {
    val config by settings.visionConfig.collectAsStateWithLifecycle()
    var baseUrl by remember(config) { mutableStateOf(config.baseUrl) }
    var apiKey by remember(config) { mutableStateOf(config.apiKey) }
    var model by remember(config) { mutableStateOf(config.model) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    SurfaceCard(Modifier.fillMaxWidth().floatIn(order), color = BrewColors.Card) {
        Column(Modifier.padding(18.dp)) {
            SettingCaption(Symbol.Viewfinder, "VISION · CHAT + IMAGE_URL")
            Spacer(Modifier.height(6.dp))
            Text("图片理解 API", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
            if (showExplanations) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "用于「从实物图生成」：让视觉模型看照片，描述主体/杯型/层次/配料/颜色，生成插画 prompt。" +
                        "默认智谱 GLM-4V-Flash（Key 需自填），Key 只存本机。",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrewColors.Muted
                )
            }
            Spacer(Modifier.height(14.dp))
            BrewTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = "Base URL",
                placeholder = "https://open.bigmodel.cn/api/paas/v4",
                maxLength = 120
            )
            Spacer(Modifier.height(9.dp))
            BrewTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = "API Key",
                placeholder = "图片理解服务的 Key",
                maxLength = 200
            )
            Spacer(Modifier.height(9.dp))
            BrewTextField(
                value = model,
                onValueChange = { model = it },
                label = "图片理解模型",
                placeholder = "glm-4v-flash",
                maxLength = 80
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = "保存配置",
                    onClick = {
                        settings.saveVisionConfig(VisionConfig(baseUrl, apiKey, model))
                        status = "图片理解 API 配置已保存"
                        statusError = false
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = if (busy) "测试中…" else "测试连接",
                    onClick = {
                        busy = true
                        status = null
                        scope.launch {
                            val result = AiCardService.testConnection(
                                AiConfig(baseUrl, apiKey, model)
                            )
                            busy = false
                            result.onSuccess {
                                status = it
                                statusError = false
                            }.onFailure {
                                status = it.message ?: "连接失败"
                                statusError = true
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !busy
                )
            }
            status?.let { message ->
                Spacer(Modifier.height(10.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusError) BrewColors.RoseDeep else BrewColors.Forest
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "恢复默认（智谱 glm-4v-flash）",
                modifier = Modifier
                    .clip(CircleShape)
                    .androidxClickable {
                        settings.resetVisionConfig()
                        status = "已恢复默认图片理解配置（智谱 glm-4v-flash）"
                        statusError = false
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = BrewColors.Muted
            )
        }
    }
}

/** 局部 clickable 别名。 */
private fun Modifier.androidxClickable(onClick: () -> Unit): Modifier = clickable(onClick = onClick)

@Composable
private fun AppearancePreview(dark: Boolean, modifier: Modifier) {
    val ink = if (dark) Color.White else Color.Black
    Box(modifier.height(69.dp), contentAlignment = Alignment.Center) {
        Image(painterResource(if (dark) R.drawable.dawn_night else R.drawable.dawn_day), null,
            Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(23.dp, 4.dp).background(ink, CircleShape))
            Box(Modifier.fillMaxWidth().height(21.dp).background(Color.White.copy(alpha = if (dark) .23f else .85f), RoundedCornerShape(6.dp)))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.weight(1f).height(8.dp).background(Color.White.copy(alpha = .66f), CircleShape))
                Box(Modifier.size(9.dp).background(ink, CircleShape))
            }
        }
    }
}

@Composable
private fun SettingCaption(icon: Symbol, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppSymbol(icon, Modifier.size(18.dp), BrewColors.InkSoft)
        Overline(text)
    }
}
