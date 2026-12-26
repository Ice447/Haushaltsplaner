package de.haushaltsplaner.app

import android.app.Application
import de.haushaltsplaner.app.data.BudgetRepository
import de.haushaltsplaner.app.data.UserPreferencesStore
import de.haushaltsplaner.app.data.backup.WebDavAutoBackupScheduler
import de.haushaltsplaner.app.data.db.AppDatabase

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: BudgetRepository by lazy { BudgetRepository(database) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(application) }
}

class HaushaltsplanerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        WebDavAutoBackupScheduler.sync(this)
    }
}
