package com.mgdevlab.opennutrilens.core.platform

import platform.UIKit.UIDevice

actual fun getPlatformInfo(): PlatformInfo =
    PlatformInfo(
        name = "${UIDevice.currentDevice.systemName()} ${UIDevice.currentDevice.systemVersion}",
        isAndroid = false,
    )
