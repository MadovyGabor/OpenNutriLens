package com.mgdevlab.opennutrilens.core.platform

import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency

/** Platform bridge for scheduling/cancelling periodic background auto-backups. */
interface BackupSchedulerBridge {
    suspend fun syncSchedule(frequency: AutoBackupFrequency)
}
