package com.example

import android.app.Application
import com.example.data.EyeComfortRepository
import com.example.system.NotificationHelper

class EyeComfortApp : Application() {
    lateinit var repository: EyeComfortRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        repository = EyeComfortRepository(this)
    }
}
