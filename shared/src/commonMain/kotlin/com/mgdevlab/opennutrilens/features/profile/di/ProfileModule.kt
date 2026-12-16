package com.mgdevlab.opennutrilens.features.profile.di

import com.mgdevlab.opennutrilens.features.profile.data.LocalProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import org.koin.core.module.Module
import org.koin.dsl.module

val profileModule: Module = module {
    single<ProfileRepository> { LocalProfileRepository(get()) }
}
