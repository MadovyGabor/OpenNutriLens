package com.mgdevlab.opennutrilens.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object SetupHome : AppRoute

    @Serializable
    data object Diagnostics : AppRoute
}
