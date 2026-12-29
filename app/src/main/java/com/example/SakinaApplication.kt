package com.example

import android.app.Application
import com.example.data.repository.SakinaRepository

class SakinaApplication : Application() {
    lateinit var repository: SakinaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = SakinaRepository(this)
    }
}
