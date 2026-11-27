package com.daunpos.app

import android.app.Application
import com.daunpos.app.data.DaunPOSRepository
import com.daunpos.app.data.SettingsStore
import com.daunpos.app.data.local.BusinessDatabaseManager

class DaunPOSApplication : Application() {

    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
    val databaseManager: BusinessDatabaseManager by lazy { BusinessDatabaseManager(this) }
    val repository: DaunPOSRepository by lazy {
        DaunPOSRepository(databaseManager, settingsStore)
    }
}
