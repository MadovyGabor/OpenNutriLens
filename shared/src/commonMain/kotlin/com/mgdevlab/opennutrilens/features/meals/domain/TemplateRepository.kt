package com.mgdevlab.opennutrilens.features.meals.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for 1-tap offline meal templates and their ingredient line items.
 */
interface TemplateRepository {
    /** Emits all [SavedTemplate]s (with items) ordered by most recently used/updated. */
    fun observeTemplates(): Flow<List<SavedTemplate>>

    /** Returns a single [SavedTemplate] by [uuid], or `null` if not found. */
    suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError>

    /** Returns all [SavedTemplate]s (with items). */
    suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError>

    /** Inserts or updates [template] and its items atomically, recomputing totals when items exist. */
    suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError>

    /** Updates [SavedTemplate.lastUsedAtEpochMs] when a template is logged. */
    suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError>

    /** Deletes the template with [uuid] (cascading its items). */
    suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError>

    /** Deletes all templates and their items. */
    suspend fun clearAll(): OperationResult<Unit, MealError>
}
