package com.sigmamusic.app

import android.app.Application
import com.sigmamusic.app.player.MusicPlayerManager

class SigmaMusicApp : Application() {
    lateinit var playerManager: MusicPlayerManager
        private set

    override fun onCreate() {
        super.onCreate()
        playerManager = MusicPlayerManager(this)
    }
}
