package com.mgdevlab.opennutrilens.core.platform

/** Basic runtime platform metadata. */
data class PlatformInfo(
    val name: String,
    val isAndroid: Boolean,
    val appVersion: String = "1.0",
)

expect fun getPlatformInfo(): PlatformInfo
