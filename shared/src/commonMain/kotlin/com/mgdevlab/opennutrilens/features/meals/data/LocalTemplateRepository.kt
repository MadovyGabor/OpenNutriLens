package com.mgdevlab.opennutrilens.features.meals.data

import app.cash.sqldelight.coroutines.asFlow
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.database.Saved_templates
import com.mgdevlab.opennutrilens.core.database.Template_items
import com.mgdevlab.opennutrilens.core.database.Template_portions
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateItem
import com.mgdevlab.opennutrilens.features.meals.domain.TemplatePortion
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * SQLDelight-backed [TemplateRepository] storing 3NF templates (`saved_templates` +
 * `template_items`) using transactional `insertOrIgnore` + `UPDATE`.
 */
class LocalTemplateRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TemplateRepository {

    private val templateQueries = database.savedTemplatesQueries
    private val itemQueries = database.templateItemsQueries
    private val portionQueries = database.templatePortionsQueries

    override fun observeTemplates(): Flow<List<SavedTemplate>> =
        templateQueries.selectAll()
            .asFlow()
            .conflate()
            .map { query ->
                database.transactionWithResult {
                    val templates = query.executeAsList()
                    val itemsByTemplate = itemQueries.selectAll()
                        .executeAsList()
                        .groupBy { it.template_uuid }
                    val portionsByTemplate = portionQueries.selectAll()
                        .executeAsList()
                        .groupBy { it.template_uuid }
                    templates.map { template ->
                        template.toDomain(
                            items = itemsByTemplate[template.uuid].orEmpty().map { it.toDomain() },
                            portions = portionsByTemplate[template.uuid].orEmpty().map { it.toDomain() },
                        )
                    }
                }
            }
            .flowOn(ioDispatcher)
            .distinctUntilChanged()

    override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> =
        runRead {
            database.transactionWithResult {
                val template = templateQueries.selectByUuid(uuid).executeAsOneOrNull()
                    ?: return@transactionWithResult null
                val items = itemQueries.selectByTemplateUuid(uuid)
                    .executeAsList()
                    .map { it.toDomain() }
                val portions = portionQueries.selectByTemplateUuid(uuid)
                    .executeAsList()
                    .map { it.toDomain() }
                template.toDomain(items = items, portions = portions)
            }
        }

    override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> =
        runRead {
            database.transactionWithResult {
                val templates = templateQueries.selectAll().executeAsList()
                val itemsByTemplate = itemQueries.selectAll()
                    .executeAsList()
                    .groupBy { it.template_uuid }
                val portionsByTemplate = portionQueries.selectAll()
                    .executeAsList()
                    .groupBy { it.template_uuid }
                templates.map { template ->
                    template.toDomain(
                        items = itemsByTemplate[template.uuid].orEmpty().map { it.toDomain() },
                        portions = portionsByTemplate[template.uuid].orEmpty().map { it.toDomain() },
                    )
                }
            }
        }

    override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> {
        if (!isValidTemplate(template)) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }
        val normalized = template.withRecomputedTotals()
        return runWrite {
            database.transaction {
                templateQueries.insertOrIgnore(
                    uuid = normalized.uuid,
                    name = normalized.name,
                    default_meal_slot = normalized.defaultMealSlot.name,
                    total_grams = normalized.totalGrams,
                    total_calories_kcal = normalized.totalCaloriesKcal,
                    total_protein_g = normalized.totalProteinG,
                    total_carbs_g = normalized.totalCarbsG,
                    total_fat_g = normalized.totalFatG,
                    created_at_epoch_ms = normalized.createdAtEpochMs,
                    updated_at_epoch_ms = normalized.updatedAtEpochMs,
                    last_used_at_epoch_ms = normalized.lastUsedAtEpochMs,
                    is_liquid = if (normalized.isLiquid) 1L else 0L,
                )
                templateQueries.updateByUuid(
                    name = normalized.name,
                    default_meal_slot = normalized.defaultMealSlot.name,
                    total_grams = normalized.totalGrams,
                    total_calories_kcal = normalized.totalCaloriesKcal,
                    total_protein_g = normalized.totalProteinG,
                    total_carbs_g = normalized.totalCarbsG,
                    total_fat_g = normalized.totalFatG,
                    created_at_epoch_ms = normalized.createdAtEpochMs,
                    updated_at_epoch_ms = normalized.updatedAtEpochMs,
                    last_used_at_epoch_ms = normalized.lastUsedAtEpochMs,
                    is_liquid = if (normalized.isLiquid) 1L else 0L,
                    uuid = normalized.uuid,
                )
                itemQueries.deleteByTemplateUuid(normalized.uuid)
                normalized.items.forEachIndexed { index, item ->
                    itemQueries.insertItem(
                        uuid = item.uuid,
                        template_uuid = normalized.uuid,
                        name = item.name,
                        grams = item.grams,
                        calories_kcal = item.caloriesKcal,
                        protein_g = item.proteinG,
                        carbs_g = item.carbsG,
                        fat_g = item.fatG,
                        is_hidden_fat = if (item.isHiddenFat) 1L else 0L,
                        is_macro_overridden = if (item.isMacroOverridden) 1L else 0L,
                        sort_order = if (item.sortOrder != 0) item.sortOrder.toLong() else index.toLong(),
                    )
                }
                portionQueries.deleteByTemplateUuid(normalized.uuid)
                normalized.portions.forEachIndexed { index, portion ->
                    portionQueries.insertPortion(
                        uuid = portion.uuid,
                        template_uuid = normalized.uuid,
                        label = portion.label,
                        grams = portion.grams,
                        sort_order = if (portion.sortOrder != 0) portion.sortOrder.toLong() else index.toLong(),
                    )
                }
            }
        }
    }

    override suspend fun markTemplateUsed(
        uuid: String,
        usedAtEpochMs: Long,
    ): OperationResult<Unit, MealError> = withContext(ioDispatcher) {
        try {
            val found = database.transactionWithResult {
                val existing = templateQueries.selectByUuid(uuid).executeAsOneOrNull()
                if (existing == null) {
                    false
                } else {
                    templateQueries.markUsed(last_used_at_epoch_ms = usedAtEpochMs, uuid = uuid)
                    true
                }
            }
            if (found) {
                OperationResult.Success(Unit)
            } else {
                OperationResult.Error(MealError.NOT_FOUND)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            OperationResult.Error(MealError.WRITE_FAILED)
        }
    }

    override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> = runWrite {
        templateQueries.deleteByUuid(uuid)
    }

    override suspend fun clearAll(): OperationResult<Unit, MealError> = runWrite {
        templateQueries.deleteAll()
    }

    private fun isValidTemplate(template: SavedTemplate): Boolean {
        if (template.uuid.isBlank() || template.name.isBlank()) return false
        if (
            template.totalGrams < 0.0 ||
            template.totalCaloriesKcal < 0.0 ||
            template.totalProteinG < 0.0 ||
            template.totalCarbsG < 0.0 ||
            template.totalFatG < 0.0
        ) {
            return false
        }
        val itemsValid = template.items.all { item ->
            item.uuid.isNotBlank() &&
                item.name.isNotBlank() &&
                item.grams >= 0.0 &&
                item.caloriesKcal >= 0.0 &&
                item.proteinG >= 0.0 &&
                item.carbsG >= 0.0 &&
                item.fatG >= 0.0
        }
        val portionsValid = template.portions.all { portion ->
            portion.uuid.isNotBlank() &&
                portion.label.isNotBlank() &&
                portion.grams.isFinite() &&
                portion.grams > 0.0
        }
        return itemsValid && portionsValid
    }

    private suspend fun <T> runRead(block: () -> T): OperationResult<T, MealError> =
        withContext(ioDispatcher) {
            try {
                OperationResult.Success(block())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.READ_FAILED)
            }
        }

    private suspend fun runWrite(block: () -> Unit): OperationResult<Unit, MealError> =
        withContext(ioDispatcher) {
            try {
                block()
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.WRITE_FAILED)
            }
        }

    private fun Saved_templates.toDomain(
        items: List<TemplateItem>,
        portions: List<TemplatePortion>,
    ): SavedTemplate = SavedTemplate(
        uuid = uuid,
        name = name,
        defaultMealSlot = enumValueOrDefault(default_meal_slot, MealSlot.SNACK),
        totalGrams = total_grams,
        totalCaloriesKcal = total_calories_kcal,
        totalProteinG = total_protein_g,
        totalCarbsG = total_carbs_g,
        totalFatG = total_fat_g,
        createdAtEpochMs = created_at_epoch_ms,
        updatedAtEpochMs = updated_at_epoch_ms,
        lastUsedAtEpochMs = last_used_at_epoch_ms,
        isLiquid = is_liquid != 0L,
        items = items,
        portions = portions,
    )

    private fun Template_portions.toDomain(): TemplatePortion = TemplatePortion(
        uuid = uuid,
        label = label,
        grams = grams,
        sortOrder = sort_order.toInt(),
    )

    private fun Template_items.toDomain(): TemplateItem = TemplateItem(
        uuid = uuid,
        name = name,
        grams = grams,
        caloriesKcal = calories_kcal,
        proteinG = protein_g,
        carbsG = carbs_g,
        fatG = fat_g,
        isHiddenFat = is_hidden_fat != 0L,
        isMacroOverridden = is_macro_overridden != 0L,
        sortOrder = sort_order.toInt(),
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
