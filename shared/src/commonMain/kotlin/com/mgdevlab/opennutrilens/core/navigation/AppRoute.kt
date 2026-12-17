package com.mgdevlab.opennutrilens.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Diagnostics : AppRoute
}
