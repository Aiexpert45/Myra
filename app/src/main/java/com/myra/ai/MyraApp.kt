package com.myra.ai

import android.app.Application
import com.myra.ai.data.MyraDatabase
import com.myra.ai.data.SettingsStore

class MyraApp : Application() {
    lateinit var db: MyraDatabase
        private set
    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        db = MyraDatabase.build(this)
        settingsStore = SettingsStore(this)
        Reminders.createChannel(this)
    }
}
