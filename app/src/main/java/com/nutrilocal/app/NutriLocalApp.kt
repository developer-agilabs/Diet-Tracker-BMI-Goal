package com.nutrilocal.app

import android.app.Application
import com.nutrilocal.app.data.DietRepository

class NutriLocalApp : Application() {
    lateinit var repository: DietRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DietRepository(this)
    }
}
