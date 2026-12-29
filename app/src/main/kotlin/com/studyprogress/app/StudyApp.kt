package com.studyprogress.app

import android.app.Application
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import com.studyprogress.app.data.SheetApi
import com.studyprogress.app.data.StudyRepository
import com.studyprogress.app.data.SyncWorker
import com.studyprogress.app.widget.TodayWidget

class StudyApp : Application() {
    private val store by preferencesDataStore("study")

    val repository by lazy {
        StudyRepository(
            store = store,
            api = SheetApi(),
            scheduleSync = { SyncWorker.sendSoon(this) },
            onDataChanged = { TodayWidget().updateAll(this) },
        )
    }

    override fun onCreate() {
        super.onCreate()
        SyncWorker.refreshHourly(this)
    }
}
