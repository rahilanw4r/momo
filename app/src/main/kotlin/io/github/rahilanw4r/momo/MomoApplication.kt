package io.github.rahilanw4r.momo

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.rahilanw4r.momo.data.AgentRunner
import javax.inject.Inject

@HiltAndroidApp
class MomoApplication : Application() {

    @Inject
    lateinit var agentRunner: AgentRunner

    override fun onCreate() {
        super.onCreate()
        agentRunner.recoverOnStartup()
    }
}
