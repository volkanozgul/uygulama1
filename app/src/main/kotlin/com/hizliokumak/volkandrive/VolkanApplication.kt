package com.hizliokumak.volkandrive

import android.app.Application

class VolkanApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
