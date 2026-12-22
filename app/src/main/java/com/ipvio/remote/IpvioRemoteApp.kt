package com.ipvio.remote

import android.app.Application
import com.ipvio.remote.data.PrefsStore

class IpvioRemoteApp : Application() {
    lateinit var prefs: PrefsStore
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsStore(this)
    }
}
