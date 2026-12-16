package com.mgdevlab.opennutrilens.core.platform

/** Basic runtime platform metadata. */
data class PlatformInfo(
    val name: String,
    val isAndroid: Boolean,
)

expect fun getPlatformInfo(): PlatformInfo
