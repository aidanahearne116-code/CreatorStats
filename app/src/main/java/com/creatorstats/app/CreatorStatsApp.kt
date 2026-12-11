package com.creatorstats.app

import android.app.Application
import com.creatorstats.app.data.Repository

class CreatorStatsApp : Application() {
    lateinit var repository: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = Repository(this)
    }
}
