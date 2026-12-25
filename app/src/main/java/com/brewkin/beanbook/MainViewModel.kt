package com.brewkin.beanbook

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.brewkin.beanbook.data.AppState
import com.brewkin.beanbook.data.BeanStatus
import com.brewkin.beanbook.data.bagSize
import com.brewkin.beanbook.data.status
import com.brewkin.beanbook.data.stockCost
import com.brewkin.beanbook.data.BackupManager
import com.brewkin.beanbook.data.Bean
import com.brewkin.beanbook.data.BeanRepository
import com.brewkin.beanbook.data.CUP_CAPACITY
import com.brewkin.beanbook.data.cupRange
import com.brewkin.beanbook.data.GlassStyle
import com.brewkin.beanbook.data.CustomIngredient
import com.brewkin.beanbook.data.DatabaseImportMode
import com.brewkin.beanbook.data.IngredientSpec
import com.brewkin.beanbook.data.Recipe
import com.brewkin.beanbook.data.RecipeCardConfig
import com.brewkin.beanbook.data.RecipeLayer
import com.brewkin.beanbook.data.SettingsStore
import com.brewkin.beanbook.data.TransferOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class BrewMode { CHOOSE, MENU, BREW, BOTH, EDIT }

data class MakerDraft(
    val mode: BrewMode = BrewMode.CHOOSE,
    val source: Recipe? = null,
    val dose: Int = 15,
    val latteArt: String? = null,
    val layers: List<RecipeLayer> = emptyList(),
    val beanId: String? = null,
    val stirred: Boolean = false,
    val capacity: Int = CUP_CAPACITY,
    val glass: GlassStyle = GlassStyle.TULIP
) {
    val canDraw get() = glass == GlassStyle.LATTE && layers.any { it.kind == com.brewkin.beanbook.data.IngredientKind.FOAM }
    val artwork get() = latteArt.takeIf { canDraw }
    val totalGrams: Int get() = layers.sumOf { it.grams }
    val remaining: Int get() = (capacity - totalGrams).coerceAtLeast(0)
    val isEmpty: Boolean get() = layers.isEmpty()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BeanRepository(application)

    /** 1.3 设置：AI 配置 + 外观模式（SharedPreferences 持久化）。 */
    val settings = SettingsStore(application)

    val state: StateFlow<AppState> = repository.state

    private val cupPrefs = application.getSharedPreferences("maker", android.content.Context.MODE_PRIVATE)
    private fun preferredCapacity() = cupPrefs.getInt("cupCapacityGrams", CUP_CAPACITY)
        .takeIf { it in cupRange } ?: CUP_CAPACITY

    private fun preferredGlass() = GlassStyle.from(cupPrefs.getString("glassStyle", null))

    private val _draft = MutableStateFlow(
        MakerDraft(capacity = preferredCapacity(), glass = preferredGlass())
    )
    val draft: StateFlow<MakerDraft> = _draft.asStateFlow()

    /** 当前正在编辑的配方；非 null 时 Maker 处于「修改配方」态，保存会更新它而不是新增。 */
    private val _editingRecipe = MutableStateFlow<Recipe?>(null)
    val editingRecipe: StateFlow<Recipe?> = _editingRecipe.asStateFlow()

    fun beanImageFile(path: String?) = repository.beanImageFile(path)

    fun saveBeanImage(bitmap: android.graphics.Bitmap) = repository.saveBeanImage(bitmap)

    fun pour(spec: IngredientSpec, requested: Int): Int {
        val current = _draft.value
        val allowed = current.remaining
        if (allowed <= 0 || requested <= 0) return 0
        val amount = requested.coerceAtMost(allowed)
        val last = current.layers.lastOrNull()
        val layers = if (last != null && last.ingredientId == spec.id) {
            current.layers.dropLast(1) + last.copy(grams = last.grams + amount)
        } else {
            current.layers + RecipeLayer(
                ingredientId = spec.id,
                name = spec.name,
                colorHex = spec.colorHex,
                kind = spec.kind,
                grams = amount,
                alpha = spec.alpha
            )
        }
        _draft.value = current.copy(layers = layers, stirred = false)
        return amount
    }

    fun undo() {
        _draft.update { draft ->
            if (draft.layers.isEmpty()) draft else draft.copy(layers = draft.layers.dropLast(1), stirred = false)
        }
    }

    fun clearCup() {
        _draft.update { it.copy(layers = emptyList(), stirred = false, latteArt = null) }
    }

    fun toggleStir() {
        _draft.update { it.copy(stirred = !it.stirred) }
    }

    fun setCup(grams: Int, glass: GlassStyle) {
        if (grams !in cupRange || grams < _draft.value.totalGrams) return
        _draft.update { it.copy(capacity = grams, glass = glass) }
        if (_editingRecipe.value == null && _draft.value.mode != BrewMode.BREW) {
            cupPrefs.edit().putInt("cupCapacityGrams", grams).putString("glassStyle", glass.id).apply()
        }
    }

    fun setDose(grams: Int) {
        if (grams in 1..999) _draft.update { it.copy(dose = grams) }
    }

    fun selectBean(beanId: String?) {
        _draft.update { it.copy(beanId = beanId, dose = it.dose.takeIf { n -> n > 0 } ?: 15) }
    }

    fun editLayer(index: Int, grams: Int) {
        _draft.update { draft ->
            if (index !in draft.layers.indices) return@update draft
            val others = draft.layers.sumOf { it.grams } - draft.layers[index].grams
            val clamped = grams.coerceIn(1, (draft.capacity - others).coerceAtLeast(1))
            val layers = draft.layers.toMutableList()
            layers[index] = layers[index].copy(grams = clamped)
            draft.copy(layers = layers, stirred = false)
        }
    }

    fun removeLayer(index: Int) {
        _draft.update { draft ->
            if (index !in draft.layers.indices) draft
            else draft.copy(layers = draft.layers.filterIndexed { i, _ -> i != index }, stirred = false)
        }
    }

    fun setArt(value: String?) { _draft.update { it.copy(latteArt = value) } }

    fun startCup(mode: BrewMode, recipe: Recipe? = null, bean: Bean? = null) {
        _editingRecipe.value = recipe.takeIf { mode == BrewMode.EDIT }
        val selected = if (recipe != null) recipe.beanId else if (mode != BrewMode.CHOOSE)
            state.value.recentBeans(1).firstOrNull()?.id else null
        _draft.value = MakerDraft(mode = mode, source = recipe, latteArt = recipe?.latteArt,
            dose = recipe?.beanGrams?.takeIf { it > 0 || bean == null } ?: 15,
            layers = recipe?.layers.orEmpty(), beanId = bean?.id ?: selected,
            stirred = recipe?.stirred ?: false, capacity = recipe?.resolvedCapacity ?: preferredCapacity(),
            glass = recipe?.glass ?: preferredGlass())
    }

    fun loadIntoMaker(recipe: Recipe) = startCup(BrewMode.BREW, recipe)
    fun beginEditRecipe(recipe: Recipe) = startCup(BrewMode.EDIT, recipe)
    fun cancelEditRecipe() = startCup(BrewMode.CHOOSE)
    fun previewBeanForMaker(bean: Bean) = startCup(BrewMode.CHOOSE, bean = bean)

    fun addBean(bean: Bean, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.update { it.copy(beans = listOf(bean) + it.beans) }
            onDone?.invoke()
        }
    }

    fun saveBean(bean: Bean, newImage: android.graphics.Bitmap?, onDone: (Bean) -> Unit) {
        val previous = state.value.beanById(bean.id)
        viewModelScope.launch {
            val path = if (newImage != null) {
                withContext(Dispatchers.IO) { repository.saveBeanImage(newImage) } ?: bean.imagePath
            } else bean.imagePath
            val finalBean = bean.copy(imagePath = path)
            repository.update { state ->
                val beans = if (previous == null) {
                    listOf(finalBean) + state.beans
                } else {
                    state.beans.map { if (it.id == finalBean.id) finalBean else it }
                }
                state.copy(beans = beans)
            }
            if (previous?.imagePath != null && previous.imagePath != path) {
                repository.deleteBeanImage(previous.imagePath)
            }
            onDone(finalBean)
        }
    }

    fun updateBean(bean: Bean, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.update { state ->
                state.copy(beans = state.beans.map { if (it.id == bean.id) bean else it })
            }
            onDone?.invoke()
        }
    }

    fun deleteBean(beanId: String) {
        val bean = state.value.beanById(beanId) ?: return
        viewModelScope.launch {
            repository.update { state -> state.copy(beans = state.beans.filterNot { it.id == beanId }) }
            repository.deleteBeanImage(bean.imagePath)
            if (_draft.value.beanId == beanId) {
                _draft.update { it.copy(beanId = null) }
            }
        }
    }

    fun addCustomIngredient(name: String, colorHex: String, kind: com.brewkin.beanbook.data.IngredientKind) {
        val ingredient = CustomIngredient(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim(),
            colorHex = colorHex,
            kind = kind
        )
        if (ingredient.name.isBlank()) return
        viewModelScope.launch {
            repository.update { it.copy(customIngredients = it.customIngredients + ingredient) }
        }
    }

    fun deleteCustomIngredient(id: String) {
        viewModelScope.launch {
            repository.update { it.copy(customIngredients = it.customIngredients.filterNot { item -> item.id == id }) }
        }
    }

    fun saveRecipe(
        name: String,
        beanId: String?,
        rating: Int,
        notes: String,
        mouthfeel: String,
        sweetness: String,
        beanGrams: Int,
        price: Int?,
        onSaved: (String) -> Unit
    ) {
        val cup = _draft.value
        val layers = cup.layers
        if (layers.isEmpty()) return
        if (cup.mode !in listOf(BrewMode.MENU, BrewMode.BREW, BrewMode.BOTH)) return
        val bean = state.value.beanById(beanId)
        val recipe = Recipe(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { layers.lastOrNull()?.name?.let { "一杯$it" } ?: "今日特调" },
            beanId = bean?.id,
            beanName = bean?.name ?: "",
            layers = layers,
            rating = rating.coerceIn(1, 5),
            notes = notes.trim(),
            mouthfeel = mouthfeel,
            sweetness = sweetness,
            beanGrams = beanGrams.coerceAtLeast(0),
            stirred = _draft.value.stirred,
            cupCapacity = _draft.value.capacity,
            glassStyle = _draft.value.glass.id,
            latteArt = _draft.value.artwork,
            createdAt = System.currentTimeMillis(),
            price = price?.takeIf { it > 0 }
        )
        viewModelScope.launch {
            var accepted = false
            try {
                repository.update { state ->
                    val stock = state.beanById(beanId)
                    var next = state
                    if (cup.mode != BrewMode.MENU) {
                        if (beanId != null && (stock == null || beanGrams <= 0 || beanGrams > stock.remainingGrams))
                            return@update state
                        val cost = stock?.stockCost(beanGrams)
                        val record = recipe.copy(stockGrams = cost,
                            frozenPack = stock?.takeIf { it.status() == BeanStatus.FROZEN }?.bagSize)
                        next = state.copy(recipes = listOf(record) + state.recipes,
                            beans = state.beans.map {
                                if (it.id != beanId) it else it.copy(remainingGrams = it.remainingGrams - (cost ?: 0.0),
                                    lastUsedAt = record.createdAt)
                            })
                    }
                    if (cup.mode != BrewMode.BREW) {
                        val item = if (cup.mode == BrewMode.BOTH) recipe.copy(id = UUID.randomUUID().toString()) else recipe
                        next = next.copy(menu = listOf(item) + state.menu)
                    }
                    accepted = true
                    next
                }
            } catch (_: java.io.IOException) {
                onSaved("")
                return@launch
            }
            if (!accepted) { onSaved(""); return@launch }
            if (_draft.value === cup) startCup(BrewMode.CHOOSE)
            onSaved(recipe.id)
        }
    }

    fun deleteRecipe(id: String) {
        viewModelScope.launch {
            repository.update { state -> state.copy(recipes = state.recipes.filterNot { it.id == id }, menu = state.menu.filterNot { it.id == id }) }
            // 正在编辑的这一杯被删掉时，退回编辑前的草稿，避免之后保存到不存在的配方上。
            if (_editingRecipe.value?.id == id) cancelEditRecipe()
        }
    }

    /** 用同一 id 覆盖原配方（编辑保存），并回调以便页面跳转/刷新。 */
    /** 1.3：只更新配方菜单价格（卡片编辑器/列表快捷修改）。 */
    fun updateRecipePrice(recipeId: String, price: Int?) {
        viewModelScope.launch {
            repository.update { state ->
                state.changeRecipe(recipeId) { it.copy(price = price?.takeIf { p -> p > 0 }) }
            }
        }
    }

    /** 1.3：把随杯卡配置写回配方（旧数据 card=null，序列化兼容）。 */
    fun updateRecipeCard(recipeId: String, card: RecipeCardConfig) {
        viewModelScope.launch {
            repository.update { state ->
                state.changeRecipe(recipeId) { it.copy(card = card) }
            }
        }
    }

    /** 把相册选择的封面图存进 App 私有目录，返回可持久化的相对路径。 */
    fun saveCardCoverImage(bitmap: android.graphics.Bitmap, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(getApplication<Application>().filesDir, "card_images").apply { mkdirs() }
                    val file = File(dir, "card_${UUID.randomUUID()}.png")
                    file.outputStream().use { out ->
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    }
                    "card_images/${file.name}"
                }.getOrNull()
            }
            onDone(path)
        }
    }

    fun cardCoverImageFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val file = File(getApplication<Application>().filesDir, path)
        return file.takeIf { it.exists() }
    }

    fun updateRecipe(recipe: Recipe, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.update { state ->
                state.changeRecipe(recipe.id) { recipe }
            }
            onDone?.invoke()
        }
    }

    /**
     * Maker 编辑态保存：保留原配方的 id 与 createdAt，只覆盖这一次改过的内容。
     * 不做「再扣一次豆仓克数」——编辑配方不应重复扣豆。
     */
    fun saveEditedRecipe(
        name: String,
        beanId: String?,
        rating: Int,
        notes: String,
        mouthfeel: String,
        sweetness: String,
        beanGrams: Int,
        price: Int?,
        onSaved: (String) -> Unit
    ) {
        val original = _editingRecipe.value ?: return
        val layers = _draft.value.layers
        if (layers.isEmpty()) return
        val bean = state.value.beanById(beanId)
        val updated = original.copy(
            name = name.trim().ifBlank { original.name },
            beanId = bean?.id,
            beanName = bean?.name ?: "",
            layers = layers,
            rating = rating.coerceIn(1, 5),
            notes = notes.trim(),
            mouthfeel = mouthfeel,
            sweetness = sweetness,
            beanGrams = beanGrams.coerceAtLeast(0),
            stirred = _draft.value.stirred,
            cupCapacity = _draft.value.capacity,
            glassStyle = _draft.value.glass.id,
            latteArt = _draft.value.artwork,
            price = price?.takeIf { it > 0 }
        )
        updateRecipe(updated) {
            startCup(BrewMode.CHOOSE)
            onSaved(updated.id)
        }
    }

    fun exportDatabase(uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { BackupManager.exportDatabase(getApplication(), state.value, uri) }
            onResult(result)
        }
    }

    fun importDatabase(
        uri: Uri,
        mode: DatabaseImportMode,
        onResult: (Result<TransferOutcome>) -> Unit
    ) {
        viewModelScope.launch {
            val result = runCatching {
                val (next, outcome) = BackupManager.importDatabase(getApplication(), uri, state.value, mode)
                repository.update { next }
                startCup(BrewMode.CHOOSE)
                outcome
            }
            onResult(result)
        }
    }

    fun importRecipeFile(uri: Uri, onResult: (Result<TransferOutcome>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val (next, outcome) = BackupManager.importRecipeShare(getApplication(), uri, state.value)
                repository.update { next }
                startCup(BrewMode.CHOOSE)
                outcome
            }
            onResult(result)
        }
    }

    fun createRecipeShareFile(recipeId: String, onResult: (Result<File>) -> Unit) {
        val recipe = state.value.recipeById(recipeId)
        if (recipe == null) {
            onResult(Result.failure(IllegalArgumentException("找不到这杯配方。")))
            return
        }
        val bean = state.value.beanById(recipe.beanId)
        viewModelScope.launch {
            val result = runCatching {
                BackupManager.createRecipeShareFile(
                    getApplication(),
                    recipe,
                    bean,
                    state.value.customIngredients
                )
            }
            onResult(result)
        }
    }


}
