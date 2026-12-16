package com.mgdevlab.opennutrilens.features.meals.di

import com.mgdevlab.opennutrilens.features.meals.data.LocalMealRepository
import com.mgdevlab.opennutrilens.features.meals.data.LocalTemplateRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import org.koin.core.module.Module
import org.koin.dsl.module

val mealsModule: Module = module {
    single<MealRepository> { LocalMealRepository(get(), get()) }
    single<TemplateRepository> { LocalTemplateRepository(get()) }
}
