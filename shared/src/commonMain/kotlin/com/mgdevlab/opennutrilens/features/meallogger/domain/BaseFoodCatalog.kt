package com.mgdevlab.opennutrilens.features.meallogger.domain

/**
 * Pure domain contract for the built-in offline Central European staple food catalog.
 */
interface BaseFoodCatalog {
    fun getAll(): List<BaseFoodItem>
    fun getPopularDefaults(limit: Int = 12): List<BaseFoodItem>
}
