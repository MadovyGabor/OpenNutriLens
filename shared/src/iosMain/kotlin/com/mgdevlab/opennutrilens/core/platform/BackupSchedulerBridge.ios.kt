package com.mgdevlab.opennutrilens.core.platform

import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency

class IosBackupSchedulerBridge : BackupSchedulerBridge {
    override suspend fun syncSchedule(frequency: AutoBackupFrequency) = Unit
}
