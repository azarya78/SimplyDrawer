package com.simplydrawer.app

import android.app.Application
import com.simplydrawer.app.data.AppRepository
import com.simplydrawer.app.data.PreferencesRepository

class SimplyDrawerApp : Application() {

    lateinit var appRepository: AppRepository
        private set

    lateinit var prefsRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        appRepository = AppRepository(this)
        prefsRepository = PreferencesRepository(this)
    }
}
