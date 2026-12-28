package com.developer.agilabs.nutrilocal.app

import android.app.Application
import com.developer.agilabs.nutrilocal.app.data.DietRepository

class NutriLocalApp : Application() {
    lateinit var repository: DietRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DietRepository(this)
    }
}
